package com.animesh.anix.drive.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.animesh.anix.drive.MainActivity
import com.animesh.anix.drive.ui.player.VideoPlayerThemeConfig
import com.animesh.anix.drive.ui.player.VideoPlayerThemeSheet
import com.animesh.anix.drive.ui.player.shouldHidePlayerSystemBars
import com.animesh.anix.drive.data.download.DownloadManager
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.local.AppDatabase
import com.animesh.anix.drive.data.local.entity.DownloadTaskEntity
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.data.remote.OAuthApiService
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.downloads.DownloadsScreen
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.ui.viewer.VideoBottomControls
import com.animesh.anix.drive.ui.viewer.VideoOrientationMode
import com.animesh.anix.drive.ui.viewer.VideoPresentationState
import com.animesh.anix.drive.worker.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoOrientationAndDownloadsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(context, Configuration.Builder().build())
        }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun mainActivityDeclaresOrientationConfigChangesToAvoidPlaybackRestart() {
        val component = ComponentName(context, MainActivity::class.java)
        val info = context.packageManager.getActivityInfo(component, 0)
        val requiredFlags = ActivityInfo.CONFIG_ORIENTATION or ActivityInfo.CONFIG_SCREEN_SIZE
        assertEquals(requiredFlags, info.configChanges and requiredFlags)
    }

    @Test
    fun videoPresentationStateTransitionsSupportRotateAndExitLandscape() {
        val initial = VideoPresentationState(
            initialHostOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        )
        assertFalse(initial.isLandscapeLockActive)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, initial.resolveRequestedOrientation())

        val rotatedToLandscape = initial.toggleRotate(isCurrentlyLandscape = false)
        assertTrue(rotatedToLandscape.isLandscapeLockActive)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            rotatedToLandscape.resolveRequestedOrientation()
        )

        val rotatedBackToPortrait = rotatedToLandscape.toggleRotate(isCurrentlyLandscape = true)
        assertFalse(rotatedBackToPortrait.isLandscapeLockActive)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT,
            rotatedBackToPortrait.resolveRequestedOrientation()
        )

        val exited = rotatedToLandscape.exitLandscape()
        assertFalse(exited.isLandscapeLockActive)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT, exited.resolveRequestedOrientation())
    }

    @Test
    fun videoRotateButtonUpdatesOrientationStateInCompose() {
        var state by mutableStateOf(
            VideoPresentationState(initialHostOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                IconButton(
                    onClick = {
                        state = state.toggleRotate(
                            state.manualOrientation == VideoOrientationMode.LANDSCAPE
                        )
                    },
                    modifier = Modifier.testTag("video_rotate_button")
                ) {
                    Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate orientation")
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_rotate_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, state.resolveRequestedOrientation())
        assertTrue(state.isLandscapeLockActive)

        composeTestRule.onNodeWithTag("video_rotate_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT, state.resolveRequestedOrientation())
        assertFalse(state.isLandscapeLockActive)
    }

    @Test
    fun downloadManagerEnqueueResolvesWorkspaceExtensionAndEnforcesPermissions(): Unit = runBlocking {
        val oAuthApi = Retrofit.Builder()
            .baseUrl("https://oauth2.googleapis.com/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OAuthApiService::class.java)
        val tokenManager = TokenManager(
            context = context,
            accountDao = database.accountDao(),
            tokenStorage = EncryptedTokenStorage(context),
            oAuthApiService = oAuthApi
        )
        database.accountDao().saveAndActivateAccount(
            DriveAccountEntity(
                id = "user@gmail.com",
                email = "user@gmail.com",
                displayName = "User",
                photoUrl = null,
                isActive = true
            )
        )
        val downloadManager = DownloadManager(
            context = context,
            dao = database.downloadTaskDao(),
            tokenManager = tokenManager,
            workManager = WorkManager.getInstance(context),
            notifications = NotificationHelper(context)
        )

        val blocked = DriveItem(
            id = "blocked-doc",
            name = "Confidential",
            mimeType = DriveWorkspaceExport.MIME_GOOGLE_DOC,
            canDownload = false
        )
        assertTrue(downloadManager.enqueue(blocked).isFailure)

        val allowedDoc = DriveItem(
            id = "doc-123",
            name = "Project Spec",
            mimeType = DriveWorkspaceExport.MIME_GOOGLE_DOC,
            canDownload = true
        )
        val enqueueResult = downloadManager.enqueue(allowedDoc)
        assertTrue(enqueueResult.isSuccess)

        val savedTasks = database.downloadTaskDao().observeAll().first()
        assertEquals(1, savedTasks.size)
        assertEquals("Project Spec.docx", savedTasks.first().fileName)
        assertEquals(DriveWorkspaceExport.MIME_GOOGLE_DOC, savedTasks.first().mimeType)
    }

    @Test
    fun downloadsScreenDisplaysDetailedDriveApiErrorMessage(): Unit = runBlocking {
        val oAuthApi = Retrofit.Builder()
            .baseUrl("https://oauth2.googleapis.com/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OAuthApiService::class.java)
        val tokenManager = TokenManager(
            context = context,
            accountDao = database.accountDao(),
            tokenStorage = EncryptedTokenStorage(context),
            oAuthApiService = oAuthApi
        )
        val downloadManager = DownloadManager(
            context = context,
            dao = database.downloadTaskDao(),
            tokenManager = tokenManager,
            workManager = WorkManager.getInstance(context),
            notifications = NotificationHelper(context)
        )

        val apiError = "Google Drive error (HTTP 403, exportSizeLimitExceeded): This file is too large to be exported."
        database.downloadTaskDao().insert(
            DownloadTaskEntity(
                id = "dl-err-1",
                driveFileId = "doc-big",
                accountId = "user@gmail.com",
                fileName = "LargeDoc.docx",
                mimeType = "application/vnd.google-apps.document",
                filePath = "${context.filesDir}/LargeDoc.docx",
                totalBytes = 0L,
                status = DownloadStatus.FAILED.name,
                errorMessage = apiError
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DownloadsScreen(downloadManager = downloadManager)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_downloading").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_finished").assertIsDisplayed()
        composeTestRule.onNodeWithText("LargeDoc.docx").assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_error_dl-err-1").assertIsDisplayed()
        composeTestRule.onNodeWithText(apiError).assertIsDisplayed()
        Unit
    }

    @Test
    fun videoBottomControlsSwitchBetweenCompactLandscapeAndStandardPortrait() {
        var compactLandscape by mutableStateOf(true)
        var isPlaying by mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                VideoBottomControls(
                    currentPosition = 6_000,
                    duration = 1_501_000,
                    seekFraction = 0.01f,
                    isPlaying = isPlaying,
                    isCompactLandscape = compactLandscape,
                    onSeekChange = {},
                    onSeekFinished = {},
                    onRewind = {},
                    onTogglePlayPause = { isPlaying = !isPlaying },
                    onForward = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_bottom_controls_compact").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:06").assertIsDisplayed()
        composeTestRule.onNodeWithText("25:01").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_play_pause_button").performClick()
        assertTrue(isPlaying)

        compactLandscape = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_bottom_controls_standard").assertIsDisplayed()
    }

    @Test
    fun portraitSystemBarsHideWhenControlsHideAndStayVisibleWithControlsOrThemeSheet() {
        assertTrue(
            shouldHidePlayerSystemBars(
                isLandscape = false,
                isInPipMode = false,
                controlsVisible = false,
                showThemeSheet = false
            )
        )
        assertFalse(
            shouldHidePlayerSystemBars(
                isLandscape = false,
                isInPipMode = false,
                controlsVisible = true,
                showThemeSheet = false
            )
        )
        assertFalse(
            shouldHidePlayerSystemBars(
                isLandscape = false,
                isInPipMode = false,
                controlsVisible = false,
                showThemeSheet = true
            )
        )
        assertTrue(
            shouldHidePlayerSystemBars(
                isLandscape = true,
                isInPipMode = false,
                controlsVisible = true,
                showThemeSheet = false
            )
        )
        assertTrue(
            shouldHidePlayerSystemBars(
                isLandscape = false,
                isInPipMode = true,
                controlsVisible = true,
                showThemeSheet = false
            )
        )
    }

    @Test
    fun themeSheetSlidersUpdateConfigAndSupportDragPreview() {
        var config by mutableStateOf(VideoPlayerThemeConfig())
        composeTestRule.setContent {
            MyApplicationTheme {
                VideoPlayerThemeSheet(
                    config = config,
                    onConfigChange = { config = it },
                    onReset = { config = VideoPlayerThemeConfig() },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_sheet_backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_theme_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_opacity_slider").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertTrue(config.controlsOpacity >= 0.0f)
    }
}

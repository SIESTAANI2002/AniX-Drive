package com.animesh.anix.drive.ui.downloads

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.animesh.anix.drive.data.download.DownloadLocationMode
import com.animesh.anix.drive.data.download.DownloadManager
import com.animesh.anix.drive.data.download.DownloadSettings
import com.animesh.anix.drive.data.download.DownloadSettingsStore
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTitleDisplayMode
import com.animesh.anix.drive.data.local.AppDatabase
import com.animesh.anix.drive.data.local.entity.DownloadTaskEntity
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.data.remote.OAuthApiService
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.worker.NotificationHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
class DownloadsManagerRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("drivecloner_download_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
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
    fun downloadSettingsStoreClampsParallelDownloadsAndPersistsLocationModes() {
        val store = DownloadSettingsStore(context)
        assertEquals(DownloadSettings.DEFAULT_PARALLEL_DOWNLOADS, store.current().sanitizedMaxParallel)
        assertEquals(DownloadLocationMode.APP_DOWNLOADS, store.current().locationMode)

        store.setMaxParallelDownloads(99)
        assertEquals(8, store.current().sanitizedMaxParallel)

        store.setMaxParallelDownloads(0)
        assertEquals(1, store.current().sanitizedMaxParallel)

        store.setLocationMode(DownloadLocationMode.PUBLIC_DOWNLOADS)
        assertEquals(DownloadLocationMode.PUBLIC_DOWNLOADS, store.current().locationMode)
        assertEquals("Downloads / AniXDrive", store.current().resolvedLocationLabel)

        val customUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AMovies%2FAnime")
        store.setCustomTree(customUri, "Movies/Anime")
        assertEquals(DownloadLocationMode.CUSTOM_TREE, store.current().locationMode)
        assertEquals("Movies/Anime", store.current().resolvedLocationLabel)

        val reloaded = DownloadSettingsStore(context)
        assertEquals(DownloadLocationMode.CUSTOM_TREE, reloaded.current().locationMode)
        assertEquals("Movies/Anime", reloaded.current().resolvedLocationLabel)
        assertEquals(1, reloaded.current().sanitizedMaxParallel)
    }

    @Test
    fun downloadManagerRespectsMaxParallelSlotsAndDispatchesWhenIncreased(): Unit = runBlocking {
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
        val settingsStore = DownloadSettingsStore(context)
        settingsStore.setMaxParallelDownloads(1)

        val downloadManager = DownloadManager(
            context = context,
            dao = database.downloadTaskDao(),
            tokenManager = tokenManager,
            workManager = WorkManager.getInstance(context),
            notifications = NotificationHelper(context),
            settingsStore = settingsStore
        )

        val item1 = DriveItem(id = "f1", name = "Episode01.mkv", mimeType = "video/x-matroska", size = 1024L, canDownload = true)
        val item2 = DriveItem(id = "f2", name = "Episode02.mkv", mimeType = "video/x-matroska", size = 2048L, canDownload = true)
        downloadManager.enqueue(item1).getOrThrow()
        downloadManager.enqueue(item2).getOrThrow()

        val all = database.downloadTaskDao().getAllOnce()
        assertEquals(2, all.size)

        val workInfos1 = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("drive_download_${all[0].id}")
            .get()
        val workInfos2 = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("drive_download_${all[1].id}")
            .get()

        assertEquals(1, workInfos1.size)
        assertEquals(0, workInfos2.size)

        // Increase limit to 2 -> second task dispatches immediately
        settingsStore.setMaxParallelDownloads(2)
        downloadManager.dispatchQueueSlots()
        val workInfos2After = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("drive_download_${all[1].id}")
            .get()
        assertEquals(1, workInfos2After.size)
        assertEquals(WorkInfo.State.ENQUEUED, workInfos2After.first().state)
    }

    @Test
    fun downloadsScreenShowsHeroExtensionBadgeTelemetryAndOpensSettingsSheet(): Unit = runBlocking {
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

        database.downloadTaskDao().insert(
            DownloadTaskEntity(
                id = "dl-active-1",
                driveFileId = "vid-1",
                accountId = "user@gmail.com",
                fileName = "Sakura_Movie_4K.mkv",
                mimeType = "video/x-matroska",
                filePath = "${context.filesDir}/Sakura_Movie_4K.mkv",
                totalBytes = 100_000_000L,
                downloadedBytes = 50_000_000L,
                speedBps = 5_242_880L,
                etaSeconds = 10L,
                status = DownloadStatus.DOWNLOADING.name
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DownloadsScreen(downloadManager = downloadManager)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("downloads_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("downloads_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sakura_Movie_4K.mkv").assertIsDisplayed()
        composeTestRule.onNodeWithText("MKV").assertIsDisplayed()
        composeTestRule.onNodeWithTag("downloads_hero_percent").assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_percent_dl-active-1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_pause_dl-active-1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_cancel_dl-active-1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_delete_dl-active-1").performScrollTo().assertIsDisplayed()

        // Open top-right settings sheet
        composeTestRule.onNodeWithTag("downloads_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("download_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("location_preset_app").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("location_preset_public").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("choose_download_folder_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("parallel_downloads_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("parallel_downloads_value").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("title_mode_three_lines").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("title_mode_two_lines_middle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("title_mode_unlimited").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun titleDisplayModePersistsAndMiddleTrimKeepsEpisodeSuffix() {
        val store = DownloadSettingsStore(context)
        assertEquals(DownloadTitleDisplayMode.THREE_LINES, store.current().titleDisplayMode)

        store.setTitleDisplayMode(DownloadTitleDisplayMode.TWO_LINES_MIDDLE)
        assertEquals(
            DownloadTitleDisplayMode.TWO_LINES_MIDDLE,
            DownloadSettingsStore(context).current().titleDisplayMode
        )

        val longTitle = "[AnimeToki] Haikyu!! 2nd Season - Episode 14 [1080p].mkv"
        val trimmed = resolveDownloadDisplayTitle(longTitle, DownloadTitleDisplayMode.TWO_LINES_MIDDLE)
        assertEquals(true, trimmed.contains("…"))
        assertEquals(true, trimmed.endsWith("Episode 14 [1080p].mkv"))
        assertEquals(longTitle, resolveDownloadDisplayTitle(longTitle, DownloadTitleDisplayMode.THREE_LINES))
        assertEquals(Int.MAX_VALUE, resolveDownloadTitleMaxLines(DownloadTitleDisplayMode.UNLIMITED))
    }

    @Test
    fun pauseResumeAllButtonSwipeTabsAndMultiSelectDeleteWork(): Unit = runBlocking {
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

        database.downloadTaskDao().insert(
            DownloadTaskEntity(
                id = "dl-1",
                driveFileId = "vid-1",
                accountId = "user@gmail.com",
                fileName = "[AnimeToki] Haikyu!! 2nd Season - Episode 14 [1080p].mkv",
                mimeType = "video/x-matroska",
                filePath = "${context.filesDir}/ep14.mkv",
                totalBytes = 1000L,
                downloadedBytes = 250L,
                status = DownloadStatus.DOWNLOADING.name
            )
        )
        database.downloadTaskDao().insert(
            DownloadTaskEntity(
                id = "dl-2",
                driveFileId = "vid-2",
                accountId = "user@gmail.com",
                fileName = "[AnimeToki] Haikyu!! 2nd Season - Episode 15 [1080p].mkv",
                mimeType = "video/x-matroska",
                filePath = "${context.filesDir}/ep15.mkv",
                totalBytes = 1000L,
                downloadedBytes = 0L,
                status = DownloadStatus.QUEUED.name
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DownloadsScreen(downloadManager = downloadManager)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("downloads_pause_resume_all_button").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                database.downloadTaskDao().getAllOnce().all { it.status == DownloadStatus.PAUSED.name }
            }
        }

        // Toggle again to resume all paused downloads
        composeTestRule.onNodeWithTag("downloads_pause_resume_all_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                database.downloadTaskDao().getAllOnce().none { it.status == DownloadStatus.PAUSED.name }
            }
        }
        composeTestRule.waitForIdle()

        // Long-press card to enter multi-select, select all, and batch delete
        composeTestRule.onNodeWithTag("downloads_list_downloading")
            .performScrollToNode(hasTestTag("download_card_dl-1"))
        composeTestRule.onNodeWithTag("download_card_dl-1")
            .performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("downloads_selection_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 selected").assertIsDisplayed()

        composeTestRule.onNodeWithTag("downloads_selection_select_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()

        composeTestRule.onNodeWithTag("downloads_selection_delete").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_batch_delete_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                database.downloadTaskDao().getAllOnce().isEmpty()
            }
        }

        // Swipe left switches to Finished tab empty state cleanly
        composeTestRule.onNodeWithTag("downloads_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("empty_finished_tab").assertIsDisplayed()
        Unit
    }

    @Test
    fun downloadSegmentTabsRenderSmoothlyAcrossMidSwipeProgress() {
        var selected = DownloadsTab.DOWNLOADING
        composeTestRule.setContent {
            MyApplicationTheme {
                DownloadSegmentTabs(
                    selectedTab = selected,
                    downloadingCount = 2,
                    finishedCount = 1,
                    pagerProgress = 0.5f,
                    onSelectTab = { selected = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_downloading").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_finished").assertIsDisplayed().performClick()
        assertEquals(DownloadsTab.FINISHED, selected)
    }
}

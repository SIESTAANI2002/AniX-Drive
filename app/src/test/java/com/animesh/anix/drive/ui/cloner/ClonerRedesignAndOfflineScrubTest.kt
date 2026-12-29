package com.animesh.anix.drive.ui.cloner

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.data.util.DailyQuotaInfo
import com.animesh.anix.drive.data.util.DailyQuotaManager
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.CloneBatchDialog
import com.animesh.anix.drive.ui.components.CloneDialog
import com.animesh.anix.drive.ui.player.VideoPlaybackManager
import com.animesh.anix.drive.ui.player.VideoPlaybackStatus
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClonerRedesignAndOfflineScrubTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("drive_daily_quota", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun dailyQuotaManagerSupportsCustomGbAndUnlimitedModes() {
        val manager = DailyQuotaManager(context)
        manager.setActiveAccount("acc_target", "target@drive.com")

        val initial = manager.getQuotaInfo("acc_target", "target@drive.com")
        assertFalse(initial.isUnlimited)
        assertEquals(750L, initial.limitGb)
        assertEquals(DailyQuotaManager.DAILY_LIMIT_BYTES, initial.limitBytes)

        // Custom 100 GB limit
        val customInfo = manager.setCustomDailyLimitGb(100L)
        assertFalse(customInfo.isUnlimited)
        assertEquals(100L, customInfo.limitGb)
        assertTrue(manager.canClone("acc_target", 90L * DailyQuotaManager.BYTES_PER_GB))
        assertFalse(manager.canClone("acc_target", 120L * DailyQuotaManager.BYTES_PER_GB))

        // Persist across re-instantiation
        val reloaded = DailyQuotaManager(context)
        assertEquals(100L * DailyQuotaManager.BYTES_PER_GB, reloaded.getConfiguredDailyLimitBytes())

        // Unlimited mode
        val unlimitedInfo = reloaded.setUnlimitedDailyLimit()
        assertTrue(unlimitedInfo.isUnlimited)
        assertTrue(reloaded.isUnlimitedEnabled())
        assertEquals("Unlimited", unlimitedInfo.formattedLimit)
        assertEquals("Unlimited", unlimitedInfo.formattedRemaining)
        assertTrue(reloaded.canClone("acc_target", 50_000L * DailyQuotaManager.BYTES_PER_GB))

        // Reset to default 750 GB
        val resetInfo = reloaded.resetDailyLimitToDefault()
        assertFalse(resetInfo.isUnlimited)
        assertEquals(750L, resetInfo.limitGb)
    }

    @Test
    fun dailyQuotaCardRendersUnlimitedAndStandardStatesCleanly() {
        val standardQuota = DailyQuotaInfo(
            usedBytes = 50L * DailyQuotaInfo.BYTES_PER_GB,
            limitBytes = 250L * DailyQuotaInfo.BYTES_PER_GB,
            dateString = "20261217",
            accountId = "a1",
            accountEmail = "user@gmail.com"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                DailyQuotaCard(dailyQuota = standardQuota, activeAccountEmail = "user@gmail.com")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_daily_quota").assertIsDisplayed()
        composeTestRule.onNodeWithText("20% Used").assertIsDisplayed()
    }

    @Test
    fun dailyQuotaCardDisplaysUnlimitedLabelsWhenUnlimitedEnabled() {
        val unlimitedQuota = DailyQuotaInfo(
            usedBytes = 12L * DailyQuotaInfo.BYTES_PER_GB,
            limitBytes = DailyQuotaManager.UNLIMITED_LIMIT_BYTES,
            dateString = "20261217",
            accountId = "a1",
            accountEmail = "user@gmail.com"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                DailyQuotaCard(dailyQuota = unlimitedQuota, activeAccountEmail = "user@gmail.com")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Unlimited").assertIsDisplayed()
        composeTestRule.onNodeWithText("No daily cap").assertIsDisplayed()
    }

    @Test
    fun cloneLimitSettingsSheetTogglesUnlimitedAndSavesCustomGb() {
        var savedUnlimited: Boolean? = null
        var savedCustomGb: Long? = null
        var resetCalled = false

        val initialQuota = DailyQuotaInfo(
            usedBytes = 10L * DailyQuotaInfo.BYTES_PER_GB,
            limitBytes = 750L * DailyQuotaInfo.BYTES_PER_GB,
            dateString = "20261217",
            accountId = "a1",
            accountEmail = "driveb@gmail.com"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                CloneLimitSettingsSheet(
                    dailyQuota = initialQuota,
                    activeAccountEmail = "driveb@gmail.com",
                    onSaveLimit = { unlimited, customGb ->
                        savedUnlimited = unlimited
                        savedCustomGb = customGb
                    },
                    onResetToday = { resetCalled = true },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("clone_limit_settings_sheet").assertIsDisplayed()

        // Enter custom 500 GB and save
        composeTestRule.onNodeWithTag("input_custom_clone_limit_gb").performScrollTo()
        composeTestRule.onNodeWithTag("input_custom_clone_limit_gb").performTextClearance()
        composeTestRule.onNodeWithTag("input_custom_clone_limit_gb").performTextInput("500")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_reset_today_quota").performScrollTo().performClick()
        assertTrue(resetCalled)

        composeTestRule.onNodeWithTag("btn_save_clone_limit").performScrollTo().performClick()
        assertEquals(false, savedUnlimited)
        assertEquals(500L, savedCustomGb)

        // Toggle Unlimited on and save
        composeTestRule.onNodeWithTag("switch_unlimited_clone_limit").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_save_clone_limit").performScrollTo().performClick()
        assertEquals(true, savedUnlimited)
    }

    @Test
    fun cloneDialogSupportsTabsNestedFolderDrillingInlineCreateAndConfirm() {
        val sourceAccount = DriveAccount(
            id = "src_acc",
            email = "source@gmail.com",
            displayName = "Source Drive",
            photoUrl = null,
            isActive = true
        )
        val targetAccount = DriveAccount(
            id = "dst_acc",
            email = "dest@gmail.com",
            displayName = "Dest Drive",
            photoUrl = null,
            isActive = false
        )
        val sourceFile = DriveItem(
            id = "vid_1",
            name = "1027.mp4",
            mimeType = "video/mp4",
            size = 157_286_400L
        )
        val rootFolders = listOf(
            DriveItem(
                id = "folder_anime",
                name = "Anime Collection",
                mimeType = "application/vnd.google-apps.folder"
            )
        )

        val loadedCalls = mutableListOf<Triple<CloneDestinationTab, String, String?>>()
        var createdRequest: Triple<String, String, String?>? = null
        var confirmedFolderId: String? = null
        var confirmedFolderName: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                CloneDialog(
                    sourceItem = sourceFile,
                    sourceAccount = sourceAccount,
                    allAccounts = listOf(sourceAccount, targetAccount),
                    availableFolders = rootFolders,
                    isLoadingFolders = false,
                    onLoadFolders = { _, parentId, tab, sharedDriveId, _ ->
                        loadedCalls.add(Triple(tab, parentId, sharedDriveId))
                    },
                    onCreateFolder = { _, name, parentId, sharedDriveId ->
                        createdRequest = Triple(name, parentId, sharedDriveId)
                        Result.success(
                            DriveItem(
                                id = "created_nested_folder",
                                name = name,
                                mimeType = "application/vnd.google-apps.folder",
                                parentId = parentId,
                                driveId = sharedDriveId
                            )
                        )
                    },
                    getQuotaInfo = { id ->
                        DailyQuotaInfo(
                            usedBytes = 0L,
                            limitBytes = DailyQuotaManager.UNLIMITED_LIMIT_BYTES,
                            dateString = "20261217",
                            accountId = id
                        )
                    },
                    onConfirmClone = { _, folderId, folderName, _ ->
                        confirmedFolderId = folderId
                        confirmedFolderName = folderName
                    },
                    onDismiss = {},
                    onNavigateToAccounts = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloner_modal_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cloner_account_dst_acc").assertIsDisplayed()
        composeTestRule.waitUntil(3_000L) {
            loadedCalls.any { it.first == CloneDestinationTab.MY_DRIVE && it.second == "root" }
        }

        // Switch to Shared drives tab & Starred tab, then back to My Drive
        composeTestRule.onNodeWithTag("cloner_content_list")
            .performScrollToNode(hasTestTag("cloner_tab_SHARED_DRIVES"))
        composeTestRule.onNodeWithTag("cloner_tab_SHARED_DRIVES").performClick()
        composeTestRule.waitUntil(3_000L) {
            loadedCalls.any { it.first == CloneDestinationTab.SHARED_DRIVES }
        }

        composeTestRule.onNodeWithTag("cloner_tab_STARRED").performClick()
        composeTestRule.waitUntil(3_000L) {
            loadedCalls.any { it.first == CloneDestinationTab.STARRED }
        }

        composeTestRule.onNodeWithTag("cloner_tab_MY_DRIVE").performClick()
        composeTestRule.waitForIdle()

        // Drill into "Anime Collection" folder
        composeTestRule.onNodeWithTag("cloner_content_list")
            .performScrollToNode(hasTestTag("cloner_folder_row_folder_anime"))
        composeTestRule.onNodeWithTag("cloner_folder_row_folder_anime").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloner_content_list")
            .performScrollToNode(hasTestTag("cloner_breadcrumb_bar"))
        composeTestRule.onNodeWithTag("cloner_breadcrumb_bar")
            .performScrollToNode(hasTestTag("cloner_breadcrumb_1"))
        composeTestRule.onNodeWithTag("cloner_breadcrumb_1").assertIsDisplayed()
        composeTestRule.waitUntil(3_000L) {
            loadedCalls.any { it.second == "folder_anime" }
        }

        // Create nested folder inside "Anime Collection"
        composeTestRule.onNodeWithTag("cloner_content_list")
            .performScrollToNode(hasTestTag("btn_cloner_new_folder"))
        composeTestRule.onNodeWithTag("btn_cloner_new_folder").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_cloner_new_folder_name").performTextInput("Season 02")
        composeTestRule.onNodeWithTag("btn_confirm_cloner_new_folder").performClick()
        composeTestRule.waitUntil(3_000L) {
            createdRequest != null
        }

        assertEquals(Triple("Season 02", "folder_anime", null), createdRequest)
        composeTestRule.onNodeWithTag("cloner_breadcrumb_bar")
            .performScrollToNode(hasTestTag("cloner_breadcrumb_2"))
        composeTestRule.onNodeWithTag("cloner_breadcrumb_2").assertIsDisplayed()

        // Confirm clone into newly created nested folder
        composeTestRule.onNodeWithTag("btn_confirm_clone").performClick()
        assertEquals("created_nested_folder", confirmedFolderId)
        assertEquals("Season 02", confirmedFolderName)
    }

    @Test
    fun offlineVideoScrubbingMethodsAreSafeAndTrackLocalOfflineFlag() {
        val status = VideoPlaybackStatus(isLocalOffline = true, isBuffering = false)
        assertTrue(status.isLocalOffline)
        assertFalse(status.isBuffering)

        // Calling scrubbing lifecycle helpers when no player is attached must not throw
        VideoPlaybackManager.beginScrub(isLocalOffline = true)
        VideoPlaybackManager.scrubTo(12_000L)
        VideoPlaybackManager.endScrub(12_000L)
        VideoPlaybackManager.seekBy(-600L, exactReverseStep = true)
    }

    @Test
    fun cloneBatchDialog_syncModeAllowsSingleActiveGoogleDriveAndPrioritizesCurrent() {
        val activeGoogle = DriveAccount(
            id = "acc_active",
            email = "active@gmail.com",
            displayName = "Active Drive",
            photoUrl = null,
            isActive = true
        )
        val offlineSource = DriveAccount(
            id = "history_local_source",
            email = "Offline Device Storage",
            displayName = "History Selection",
            photoUrl = null,
            isActive = false
        )
        val localFile = DriveItem(
            id = "offline:1",
            name = "GRID Sheet -ALL.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            size = 1_600_000L
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                CloneBatchDialog(
                    sourceItems = listOf(localFile),
                    sourceAccount = offlineSource,
                    allAccounts = listOf(activeGoogle),
                    availableFolders = emptyList(),
                    isLoadingFolders = false,
                    onLoadFolders = { _, _, _, _, _ -> },
                    allowSameAccount = true,
                    skipDailyQuotaCheck = true,
                    activeAccountId = activeGoogle.id,
                    titleOverride = "Sync to Google Drive",
                    confirmLabelOverride = "Sync Here",
                    onConfirmClone = { _, _, _, _ -> },
                    onDismiss = {},
                    onNavigateToAccounts = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloner_account_acc_active").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sync Here").assertIsDisplayed()
    }

    @Test
    fun cloneBatchDialog_syncModeShowsWorkerReadOnlyPromptWhenOnlyWorkerConnected() {
        val workerOnly = DriveAccount(
            id = "worker_1",
            email = "files.workers.dev",
            displayName = "Main Worker",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://files.workers.dev"
        )
        val localFile = DriveItem(
            id = "offline:1",
            name = "GRID Sheet -ALL.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            size = 1_600_000L
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                CloneBatchDialog(
                    sourceItems = listOf(localFile),
                    sourceAccount = workerOnly,
                    allAccounts = listOf(workerOnly),
                    availableFolders = emptyList(),
                    isLoadingFolders = false,
                    onLoadFolders = { _, _, _, _, _ -> },
                    allowSameAccount = true,
                    skipDailyQuotaCheck = true,
                    activeAccountId = workerOnly.id,
                    titleOverride = "Sync to Google Drive",
                    onConfirmClone = { _, _, _, _ -> },
                    onDismiss = {},
                    onNavigateToAccounts = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sign in to Google Drive").assertIsDisplayed()
        composeTestRule.onNodeWithText("Open Accounts").assertIsDisplayed()
    }
}

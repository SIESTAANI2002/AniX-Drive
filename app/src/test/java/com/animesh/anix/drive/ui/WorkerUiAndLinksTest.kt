package com.animesh.anix.drive.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.DriveItemActionsBottomSheet
import com.animesh.anix.drive.ui.components.LocalWorkerDomains
import com.animesh.anix.drive.ui.components.WorkerLinkGeneratorSheet
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkerUiAndLinksTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val threeDomains = listOf(
        DriveAccount(
            id = "w1",
            email = "cdn1.animetoki.workers.dev",
            displayName = "Worker Library 1",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cdn1.animetoki.workers.dev",
            workerRootPrefix = "/0:",
            workerLastNodeIndex = 0,
            hasWorkerAdminKey = true
        ),
        DriveAccount(
            id = "w2",
            email = "cdn2.animetoki.workers.dev",
            displayName = "Worker Library 2",
            photoUrl = null,
            isActive = false,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cdn2.animetoki.workers.dev",
            workerRootPrefix = "/1:",
            workerLastNodeIndex = 1
        ),
        DriveAccount(
            id = "w3",
            email = "cdn3.animetoki.workers.dev",
            displayName = "Worker Library 3",
            photoUrl = null,
            isActive = false,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cdn3.animetoki.workers.dev",
            workerRootPrefix = "/0:",
            workerLastNodeIndex = 2
        )
    )

    @Test
    fun workerLinkGeneratorSheet_switchesAcrossThreeDomainsAndTogglesTimeTokenWithoutLeakingAdmin() {
        val driveVideo = DriveItem(
            id = "drive_vid_101",
            name = "Frieren_01.mkv",
            mimeType = "video/x-matroska",
            size = 1024L * 1024L * 350L,
            canDownload = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                WorkerLinkGeneratorSheet(
                    item = driveVideo,
                    workerDomains = threeDomains,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("worker_domain_pick_w1").assertIsDisplayed()
        composeRule.onNodeWithTag("worker_domain_pick_w2").assertIsDisplayed()
        composeRule.onNodeWithTag("worker_domain_pick_w3").assertIsDisplayed()

        // Select 2nd domain and enable ?t= anti-leech token
        composeRule.onNodeWithTag("worker_domain_pick_w2").performClick()
        composeRule.onNodeWithTag("switch_worker_time_token").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_copy_worker_stream_link").performScrollTo().performClick()

        val clipboard = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()

        assertTrue(copied.startsWith("https://cdn2.animetoki.workers.dev/?a=download"))
        assertTrue(copied.contains("id=drive_vid_101"))
        assertTrue(copied.contains("n=1"))
        assertTrue(copied.contains("mode=stream"))
        assertTrue(copied.contains("&t="))
        assertFalse(copied.contains("admin="))
    }

    @Test
    fun workerLinkGeneratorSheet_rendersFolderLinkForWorkerFolder() {
        val workerFolder = DriveItem(
            id = "wf_1",
            name = "Anime",
            mimeType = "application/vnd.google-apps.folder",
            workerId = "w1",
            workerPath = "/QW5pbWU=/",
            workerNodeIndex = 0,
            workerBaseUrl = "https://cdn1.animetoki.workers.dev",
            canCopy = false,
            canMove = false,
            canRename = false,
            canDelete = false,
            canShare = false,
            canAddChildren = false
        )

        composeRule.setContent {
            MyApplicationTheme {
                WorkerLinkGeneratorSheet(
                    item = workerFolder,
                    workerDomains = threeDomains,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Folder Link").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_copy_worker_folder_link").performScrollTo().performClick()

        val clipboard = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertEqualsUrlPrefix("https://cdn1.animetoki.workers.dev/QW5pbWU=/", copied)
        assertFalse(copied.contains("admin="))
    }

    @Test
    fun driveItemActionsBottomSheet_showsWorkerReadOnlyActionsAndHidesDriveMutations() {
        val workerVideo = DriveItem(
            id = "w_vid_1",
            name = "Movie.mp4",
            mimeType = "video/mp4",
            size = 2048L,
            canDownload = true,
            canCopy = false,
            canMove = false,
            canRename = false,
            canDelete = false,
            canShare = false,
            canAddChildren = false,
            workerId = "w1",
            workerPath = "/0:/",
            workerNodeIndex = 0,
            workerBaseUrl = "https://cdn1.animetoki.workers.dev"
        )

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalWorkerDomains provides threeDomains) {
                    DriveItemActionsBottomSheet(
                        item = workerVideo,
                        onDismiss = {},
                        onClone = {},
                        onRename = {},
                        onTrash = {},
                        onMove = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("action_copy_worker_stream_w_vid_1").assertIsDisplayed()
        composeRule.onNodeWithTag("action_copy_worker_download_w_vid_1").assertIsDisplayed()
        composeRule.onNodeWithTag("action_worker_link_options_w_vid_1").assertIsDisplayed()
        composeRule.onNodeWithText("Move to Trash").assertDoesNotExist()
        composeRule.onNodeWithText("Rename").assertDoesNotExist()
        composeRule.onNodeWithText("Cross-Account Clone File...").assertDoesNotExist()
    }

    @Test
    fun driveItemActionsBottomSheet_showsGenerateWorkerLinkOnDriveFileWhenDomainsExist() {
        val driveFile = DriveItem(
            id = "drive_file_88",
            name = "Backup.zip",
            mimeType = "application/zip",
            size = 4096L,
            canDownload = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalWorkerDomains provides threeDomains) {
                    DriveItemActionsBottomSheet(
                        item = driveFile,
                        onDismiss = {},
                        onClone = {},
                        onRename = {},
                        onTrash = {},
                        onMove = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("action_generate_worker_link_drive_file_88")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Cross-Account Clone File...")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun workerLinkGeneratorSheet_copiesCleanRootlessPathLinkWithoutZeroPrefix() {
        val workerFile = DriveItem(
            id = "wf_file_9",
            name = "anime.mkv",
            mimeType = "video/x-matroska",
            size = 1024L * 1024L * 120L,
            canDownload = true,
            canCopy = false,
            canMove = false,
            canRename = false,
            canDelete = false,
            canShare = false,
            canAddChildren = false,
            workerId = "w1",
            workerPath = "/${com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol.encodeUtf8Base64("Anime")}/",
            workerNodeIndex = 1,
            workerBaseUrl = "https://cdn1.animetoki.workers.dev"
        )

        composeRule.setContent {
            MyApplicationTheme {
                WorkerLinkGeneratorSheet(
                    item = workerFile,
                    workerDomains = threeDomains,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("btn_copy_worker_clean_path_link")
            .performScrollTo()
            .performClick()

        val clipboard = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertEqualsUrlPrefix("https://cdn1.animetoki.workers.dev/Anime/anime.mkv?n=1", copied)
        assertFalse(copied.contains("/0:"))
        assertFalse(copied.contains("admin="))
    }

    @Test
    fun addEditWorkerDialog_rendersAndSwitchesRootsWithoutNestedScrollCrash() {
        var savedRoot = ""
        var savedUrl = ""
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.accounts.AddEditWorkerDialog(
                    existingWorker = null,
                    testState = com.animesh.anix.drive.ui.accounts.WorkerConnectionTestState(),
                    onTestConnection = { _, _, _, _, _, _, _ -> },
                    onSave = { _, url, root, _, _, _, _, _, _, _, _ ->
                        savedUrl = url
                        savedRoot = root
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("input_worker_url").assertIsDisplayed()
        composeRule.onNodeWithTag("chip_worker_root_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_toggle_worker_auth_fields").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_worker_node_user").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_worker_admin_key").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workerUnlockDialog_acceptsNodeCredentialsAndAdminKey() {
        var capturedAdmin: String? = null
        var capturedUser: String? = null
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.explorer.WorkerUnlockAdminKeyDialog(
                    workerName = "AnimeToki",
                    workerHost = "cloud.animetoki.com",
                    onConfirm = { admin, user, _ ->
                        capturedAdmin = admin
                        capturedUser = user
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("input_unlock_node_user").assertIsDisplayed()
        composeRule.onNodeWithTag("input_unlock_node_pass").assertIsDisplayed()
        composeRule.onNodeWithTag("input_unlock_admin_key").assertIsDisplayed()
    }

    @Test
    fun formatCompactStorageQuota_formatsGbTbAndMbCleanly() {
        assertTrue(com.animesh.anix.drive.domain.model.formatCompactStorageQuota(0L) == "Unlimited")
        assertTrue(com.animesh.anix.drive.domain.model.formatCompactStorageQuota(15L * 1024L * 1024L * 1024L) == "15GB")
        assertTrue(com.animesh.anix.drive.domain.model.formatCompactStorageQuota(2048L * 1024L * 1024L * 1024L) == "2TB")
        assertTrue(com.animesh.anix.drive.domain.model.formatCompactStorageQuota(5120L * 1024L * 1024L * 1024L) == "5TB")
        assertTrue(com.animesh.anix.drive.domain.model.formatCompactStorageQuota(512L * 1024L * 1024L) == "512MB")
    }

    @Test
    fun topHeader_showsCloudflareLogoForWorkerAndHidesSubfolderProfileAndSmallBadges() {
        val driveAcc = DriveAccount(
            id = "g1",
            email = "user@gmail.com",
            displayName = "Alex",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = 5L * 1024L * 1024L * 1024L * 1024L, // 5 TB
            usedQuotaBytes = 1L * 1024L * 1024L * 1024L * 1024L
        )
        val mergedWorkers = DriveAccount.allWorkersVirtual(threeDomains)
        val showWorker = androidx.compose.runtime.mutableStateOf(false)
        val homeWorkerBytes = androidx.compose.runtime.mutableStateOf(50L * 1024L) // 50 KB <= 100 KB
        val folderWorkerBytes = androidx.compose.runtime.mutableStateOf(100L * 1024L) // Exact 100 KB boundary

        composeRule.setContent {
            MyApplicationTheme {
                if (showWorker.value) {
                    androidx.compose.foundation.layout.Column {
                        com.animesh.anix.drive.ui.components.GoogleDriveTopHeader(
                            activeAccount = mergedWorkers,
                            workerLoadedTotalBytes = homeWorkerBytes.value,
                            onMenuClick = {},
                            onProfileClick = {},
                            onSearchClick = {}
                        )
                        com.animesh.anix.drive.ui.components.GoogleDriveSubfolderTopBar(
                            folderName = "Anime",
                            onBackClick = {},
                            searchQuery = "",
                            onSearchQueryChange = {},
                            onMoreOptionsClick = {},
                            isWorkerActive = true,
                            workerLoadedTotalBytes = folderWorkerBytes.value
                        )
                    }
                } else {
                    com.animesh.anix.drive.ui.components.GoogleDriveTopHeader(
                        activeAccount = driveAcc,
                        storageUsageBytes = driveAcc.usedQuotaBytes,
                        storageLimitBytes = driveAcc.totalQuotaBytes,
                        onMenuClick = {},
                        onProfileClick = {},
                        onSearchClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("home_storage_gauge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_storage_total_label", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("5TB", useUnmergedTree = true).assertIsDisplayed()

        // Below / equal 100 KB: Worker badges stay hidden, home logo still shows, subfolder logo never exists
        composeRule.runOnUiThread { showWorker.value = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_cloudflare_logo", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_worker_badge", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("subfolder_worker_badge", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("subfolder_worker_avatar", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("subfolder_cloudflare_logo", useUnmergedTree = true).assertDoesNotExist()

        // Above 100 KB: both badges show, subfolder profile avatar still absent
        composeRule.runOnUiThread {
            homeWorkerBytes.value = 2L * 1024L * 1024L * 1024L
            folderWorkerBytes.value = 3L * 1024L * 1024L * 1024L * 1024L
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_worker_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_worker_size_label", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("subfolder_worker_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("subfolder_worker_size_label", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("subfolder_worker_avatar", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("subfolder_cloudflare_logo", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun connectGoogleAccountDialog_unifiesButtonsAndSupportsBrowserClientIdSetup() {
        var deviceClicked = 0
        var capturedBrowserClientId: String? = null
        var capturedBrowserSecret: String? = null
        var capturedMode: com.animesh.anix.drive.data.remote.InAppOAuthClientType? = null
        val configState = androidx.compose.runtime.mutableStateOf(
            com.animesh.anix.drive.data.remote.SavedOAuthClientConfig()
        )

        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.accounts.ConnectGoogleAccountDialog(
                    oauthClientConfig = configState.value,
                    isBrowserOAuthPending = false,
                    onDeviceSignInClick = { deviceClicked++ },
                    onBrowserOAuthClick = { id, secret, mode ->
                        capturedBrowserClientId = id
                        capturedBrowserSecret = secret
                        capturedMode = mode
                    },
                    onDirectTokenSave = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        // Single primary Sign in with Google button; duplicate device picker removed
        composeRule.onNodeWithTag("btn_primary_google_signin", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sign in with Google", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("btn_system_account_picker", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Choose from Device Accounts", useUnmergedTree = true).assertDoesNotExist()

        // Expand In-App Browser Login & configure Desktop Client ID + Secret
        composeRule.onNodeWithTag("row_toggle_browser_oauth_setup", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("input_oauth_client_id", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("1234567890-testclient.apps.googleusercontent.com")
        composeRule.onNodeWithTag("input_oauth_client_secret", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("GOCSPX-secret")
        composeRule.onNodeWithTag("btn_save_and_browser_signin", useUnmergedTree = true)
            .performScrollTo()
            .performClick()

        assertTrue(capturedBrowserClientId == "1234567890-testclient.apps.googleusercontent.com")
        assertTrue(capturedBrowserSecret == "GOCSPX-secret")
        assertTrue(capturedMode == com.animesh.anix.drive.data.remote.InAppOAuthClientType.DESKTOP)

        // Direct token section remains accessible
        composeRule.onNodeWithTag("row_toggle_direct_token", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Save Direct Token", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // When Client ID is already saved: primary button switches to Browser (App-Only) + quiet fallback link
        composeRule.runOnUiThread {
            configState.value = com.animesh.anix.drive.data.remote.SavedOAuthClientConfig(
                clientId = "1234567890-testclient.apps.googleusercontent.com",
                clientSecret = "GOCSPX-secret",
                clientType = com.animesh.anix.drive.data.remote.InAppOAuthClientType.DESKTOP
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sign in with Browser (App-Only)", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("btn_device_account_fallback", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        assertTrue(deviceClicked == 1)
    }

    @Test
    fun workerAccountsCards_andSwitcherDialog_supportAllWorkersMergedMode() {
        var clickedMergedCard = false
        var selectedFromSwitcher: DriveAccount? = null
        val driveAcc = DriveAccount(
            id = "g1",
            email = "user@gmail.com",
            displayName = "Alex",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = 15L * 1024L * 1024L * 1024L
        )
        composeRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Column {
                    com.animesh.anix.drive.ui.accounts.AllWorkersMergedCard(
                        workers = threeDomains,
                        isActive = false,
                        onSelect = { clickedMergedCard = true }
                    )
                    com.animesh.anix.drive.ui.accounts.WorkerAccountCard(
                        account = threeDomains[1],
                        isActive = false,
                        onSelect = {},
                        onEdit = {},
                        onRefresh = {},
                        onDelete = {}
                    )
                    com.animesh.anix.drive.ui.components.DriveAccountSwitcherDialog(
                        activeAccount = driveAcc,
                        allAccounts = listOf(driveAcc) + threeDomains,
                        onSelectAccount = { selectedFromSwitcher = it },
                        onManageAccountsClick = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Tap to use", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("card_all_workers_merged").performClick()
        assertTrue(clickedMergedCard)

        composeRule.onNodeWithTag("switcher_all_workers_item").performClick()
        assertTrue(selectedFromSwitcher?.isAllWorkersMode == true)
    }

    @Test
    fun folderFilterHintSession_playsSlideHintEveryFolderOpen() {
        com.animesh.anix.drive.ui.components.FolderFilterHintSession.resetForTesting()
        val folderKey = androidx.compose.runtime.mutableStateOf("folder_a")
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.components.GoogleDriveSortAndViewToggleRow(
                    currentSortOption = com.animesh.anix.drive.ui.explorer.SortOption.NAME,
                    onSortOptionChange = {},
                    isGridView = false,
                    onGridViewChange = {},
                    inlineFilter = com.animesh.anix.drive.ui.explorer.FileCategoryFilter.ALL,
                    onInlineFilterSelected = {},
                    filterHintTriggerKey = folderKey.value
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(1200)
        composeRule.waitForIdle()
        assertTrue(com.animesh.anix.drive.ui.components.FolderFilterHintSession.hasPlayedSlideHint)

        com.animesh.anix.drive.ui.components.FolderFilterHintSession.resetForTesting()
        composeRule.runOnUiThread { folderKey.value = "folder_b" }
        composeRule.mainClock.advanceTimeBy(1200)
        composeRule.waitForIdle()
        assertTrue(com.animesh.anix.drive.ui.components.FolderFilterHintSession.hasPlayedSlideHint)
        com.animesh.anix.drive.ui.components.FolderFilterHintSession.resetForTesting()
    }

    @Test
    fun workerSearchCompositeKeys_renderDuplicateIdsWithoutCrashing() {
        val dupItems = listOf(
            DriveItem(
                id = "shared_file_id",
                name = "Episode 01 [Worker 1].mkv",
                mimeType = "video/x-matroska",
                size = 500_000_000L,
                workerId = "w1",
                workerNodeIndex = 0
            ),
            DriveItem(
                id = "shared_file_id",
                name = "Episode 01 [Worker 2].mkv",
                mimeType = "video/x-matroska",
                size = 500_000_000L,
                workerId = "w2",
                workerNodeIndex = 1
            )
        )
        composeRule.setContent {
            MyApplicationTheme {
                LazyColumn {
                    itemsIndexed(
                        items = dupItems,
                        key = { index, item ->
                            "${item.workerId.orEmpty()}_${item.workerNodeIndex ?: -1}_${item.id}_$index"
                        }
                    ) { _, item ->
                        androidx.compose.material3.Text(item.name)
                    }
                }
            }
        }
        composeRule.onNodeWithText("Episode 01 [Worker 1].mkv").assertIsDisplayed()
        composeRule.onNodeWithText("Episode 01 [Worker 2].mkv").assertIsDisplayed()
    }

    @Test
    fun workerQuickCloneCardAndPopup_captureAndSubmitLink() {
        val showPopup = androidx.compose.runtime.mutableStateOf(false)
        val linkText = androidx.compose.runtime.mutableStateOf("")
        var submittedLink: String? = null

        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.cloner.WorkerQuickCloneCard(
                    googleAccountCount = 2,
                    onOpenPopupClick = { showPopup.value = true }
                )
                if (showPopup.value) {
                    com.animesh.anix.drive.ui.cloner.WorkerQuickClonePopupDialog(
                        linkInput = linkText.value,
                        onLinkInputChange = { linkText.value = it },
                        isResolving = false,
                        errorMessage = null,
                        googleAccountCount = 2,
                        onResolveClick = { submittedLink = linkText.value },
                        onNavigateToAccounts = {},
                        onDismiss = { showPopup.value = false }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_worker_quick_clone").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_open_quick_clone_popup").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dialog_worker_quick_clone", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("input_quick_clone_link", useUnmergedTree = true)
            .performTextInput("https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWxYz")
        composeRule.onNodeWithTag("btn_fetch_quick_clone", useUnmergedTree = true).performClick()
        assertTrue(submittedLink == "https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWxYz")
    }

    @Test
    fun devInfoAndError10Dialog_displayLiveApkSigningFingerprintsInsteadOfStaleSha1() {
        val fingerprints = com.animesh.anix.drive.data.util.AppSigningFingerprints(
            packageName = "com.animesh.anix.drive",
            sha1 = com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1,
            sha256 = com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA256
        )
        val showError10 = androidx.compose.runtime.mutableStateOf(false)

        composeRule.setContent {
            MyApplicationTheme {
                if (showError10.value) {
                    com.animesh.anix.drive.ui.accounts.DeveloperError10Dialog(
                        signingFingerprints = fingerprints,
                        onOpenCloudConsole = {},
                        onTryDevicePicker = {},
                        onManualToken = {},
                        onDismiss = {}
                    )
                } else {
                    com.animesh.anix.drive.ui.accounts.ConnectGoogleAccountDialog(
                        signingFingerprints = fingerprints,
                        onDeviceSignInClick = {},
                        onDirectTokenSave = { _, _, _, _ -> },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("row_toggle_dev_sha1", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("dev_info_package_name", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("dev_info_sha1", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("com.animesh.anix.drive", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText(com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1, useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("39:D5:D2:A9:93:04:38:6E:7E:96:41:D6:CD:88:1F:BA:8F:C7:EF:84", useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("10:E2:2A:85:53:EC:47:C1:75:7B:E2:72:07:80:26:10:66:55:68:70", useUnmergedTree = true)
            .assertDoesNotExist()

        composeRule.runOnUiThread { showError10.value = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("error10_package_name", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("error10_sha1", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("com.animesh.anix.drive", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText(com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1, useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("error10_sha256", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun inAppGoogleAuthDialog_rendersIsolatedSessionControlsAndPrivateTabFallback() {
        var dismissed = false
        val session = com.animesh.anix.drive.ui.accounts.ActiveBrowserAuthSession(
            authUrl = "https://accounts.google.com/o/oauth2/v2/auth?state=test_state",
            clientId = "123456-test.apps.googleusercontent.com",
            clientSecret = "GOCSPX-secret",
            clientType = com.animesh.anix.drive.data.remote.InAppOAuthClientType.DESKTOP,
            redirectUri = "http://127.0.0.1:45678/oauth2redirect",
            codeVerifier = "verifier_123",
            expectedState = "test_state"
        )

        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.accounts.InAppGoogleAuthDialog(
                    session = session,
                    onRedirectIntercepted = {},
                    onFallbackToManualToken = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("dialog_inapp_google_auth", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("In-App Google Sign-In", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Isolated session • Not saved to Chrome or phone", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("btn_ephemeral_custom_tab", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("btn_refresh_inapp_auth", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("btn_close_inapp_auth", useUnmergedTree = true).performClick()
        assertTrue(dismissed)
    }

    @Test
    fun connectDriveSheet_displaysMethodCardsWithoutShareGuide() {
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.accounts.ConnectGoogleAccountDialog(
                    onDeviceSignInClick = {},
                    onDirectTokenSave = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("sheet_connect_google_drive", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("card_method_device_account", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("card_method_inapp_client", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("card_method_direct_token", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("row_toggle_browser_oauth_setup", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithText("How Desktop Client Works (Recommended to Share)", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("chip_oauth_type_android", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithText("How Android Client Works", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    private fun assertEqualsUrlPrefix(expected: String, actual: String) {
        assertTrue("Expected '$actual' to equal '$expected'", actual == expected)
    }
}

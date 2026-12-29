package com.animesh.anix.drive.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.data.cache.CacheCleanupManager
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.data.download.LARGE_EXTERNAL_DOWNLOAD_THRESHOLD_BYTES
import com.animesh.anix.drive.data.download.isApkFile
import com.animesh.anix.drive.data.download.shouldRouteExternalOpenThroughDownloads
import com.animesh.anix.drive.data.remote.model.PermissionDto
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.formatDriveStorageBytes
import com.animesh.anix.drive.ui.accounts.AccountCard
import com.animesh.anix.drive.ui.accounts.AccountsStudioHeroCard
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.components.DownloadCardActions
import com.animesh.anix.drive.ui.components.DriveFileGridItem
import com.animesh.anix.drive.ui.components.DriveFileListItem
import com.animesh.anix.drive.ui.components.FileInfoBottomSheet
import com.animesh.anix.drive.ui.components.GoogleDriveSharedDrivesActionRow
import com.animesh.anix.drive.ui.components.LocalActiveDownloadsMap
import com.animesh.anix.drive.ui.components.LocalCompletedDownloadsMap
import com.animesh.anix.drive.ui.components.LocalDownloadCardActions
import com.animesh.anix.drive.ui.components.NewFolderDialog
import com.animesh.anix.drive.ui.components.StorageManageDialog
import com.animesh.anix.drive.ui.components.ThemeChooserDialog
import com.animesh.anix.drive.ui.explorer.DriveTab
import com.animesh.anix.drive.ui.explorer.ExplorerUiState
import androidx.compose.ui.graphics.Color
import com.animesh.anix.drive.ui.theme.AmoledBackground
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.ui.theme.SoftDarkBackground
import com.animesh.anix.drive.ui.theme.ThemeAppearanceMode
import com.animesh.anix.drive.ui.theme.ThemeManager
import com.animesh.anix.drive.ui.theme.previewThemeSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExplorerStabilityAndStudioUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sharedDriveOrgResolver_ignoresGoogleGroupsAndConsumerDomains() {
        assertTrue(DriveRepository.isNonWorkspaceOrGroupDomain("googlegroups.com"))
        assertTrue(DriveRepository.isNonWorkspaceOrGroupDomain("groups.google.com"))
        assertTrue(DriveRepository.isNonWorkspaceOrGroupDomain("myorg.googlegroups.com"))
        assertTrue(DriveRepository.isNonWorkspaceOrGroupDomain("gmail.com"))
        assertFalse(DriveRepository.isNonWorkspaceOrGroupDomain("acme.edu"))

        // Only a Google Group + gmail account -> should return null instead of "GOOGLE GROUP"
        val groupOnlyPerms = listOf(
            PermissionDto(
                id = "p1",
                type = "group",
                role = "organizer",
                emailAddress = "team-editors@googlegroups.com",
                displayName = "Google Group Editors",
                domain = "googlegroups.com"
            ),
            PermissionDto(
                id = "p2",
                type = "user",
                role = "fileOrganizer",
                emailAddress = "creator@gmail.com",
                domain = "gmail.com"
            )
        )
        assertNull(
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "creator@gmail.com",
                permissions = groupOnlyPerms
            )
        )
        assertNull(DriveRepository.formatDomainNameToOrg("googlegroups.com"))
    }

    @Test
    fun sharedDriveOrgResolver_usesRealWorkspaceDomainWhenPresent() {
        val workspacePerms = listOf(
            PermissionDto(
                id = "p_group",
                type = "group",
                role = "reader",
                emailAddress = "students@googlegroups.com",
                displayName = "Students Google Group",
                domain = "googlegroups.com"
            ),
            PermissionDto(
                id = "p_domain",
                type = "domain",
                role = "reader",
                displayName = "Acme University",
                domain = "acme.edu"
            )
        )
        assertEquals(
            "ACME UNIVERSITY",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "alice@gmail.com",
                permissions = workspacePerms
            )
        )

        val userDomainPerms = listOf(
            PermissionDto(
                id = "p_group",
                type = "group",
                role = "organizer",
                emailAddress = "members@googlegroups.com",
                displayName = "Google Group",
                domain = "googlegroups.com"
            ),
            PermissionDto(
                id = "p_user",
                type = "user",
                role = "organizer",
                emailAddress = "lead@stanford.edu",
                domain = "stanford.edu"
            )
        )
        assertEquals(
            "STANFORD UNIVERSITY",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "alice@gmail.com",
                permissions = userDomainPerms
            )
        )
    }

    @Test
    fun explorerUiState_keepsHomeItemsIsolatedFromSearchResults() {
        val homeDoc = DriveItem(id = "home_1", name = "MyHomeFile.pdf", mimeType = "application/pdf")
        val searchHit = DriveItem(id = "search_1", name = "SearchResult.mp4", mimeType = "video/mp4")

        val stateWithSearch = ExplorerUiState(
            items = listOf(homeDoc),
            rawItems = listOf(homeDoc),
            selectedTab = DriveTab.MY_DRIVE,
            searchQuery = "SearchResult",
            searchResults = listOf(searchHit),
            isSearching = false
        )

        assertEquals(listOf(homeDoc), stateWithSearch.items)
        assertEquals(listOf(searchHit), stateWithSearch.searchResults)
        assertFalse(stateWithSearch.items.any { it.id == "search_1" })
    }

    @Test
    fun accountsStudioHeroAndCards_displaySummaryGaugeAndSwitchActiveAccount() {
        val acc1 = DriveAccount(
            id = "acc-1",
            email = "personal@gmail.com",
            displayName = "Personal User",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = 15L * 1024 * 1024 * 1024,
            usedQuotaBytes = 5L * 1024 * 1024 * 1024
        )
        val acc2 = DriveAccount(
            id = "acc-2",
            email = "lead@acme.edu",
            displayName = "Workspace Lead",
            photoUrl = null,
            isActive = false,
            totalQuotaBytes = 100L * 1024 * 1024 * 1024,
            usedQuotaBytes = 25L * 1024 * 1024 * 1024
        )
        var selectedId: String? = null

        composeRule.setContent {
            MyApplicationTheme {
                AccountsStudioHeroCard(
                    accounts = listOf(acc1, acc2),
                    activeAccount = acc1
                )
                AccountCard(
                    account = acc2,
                    isActive = false,
                    onSelect = { selectedId = acc2.id },
                    onRefresh = {},
                    onDelete = {}
                )
            }
        }

        composeRule.onNodeWithTag("card_global_storage_overview").assertIsDisplayed()
        composeRule.onNodeWithText("Clone Ready").assertIsDisplayed()
        composeRule.onNodeWithTag("account_card_acc-2").performClick()
        assertEquals("acc-2", selectedId)
    }

    @Test
    fun animatedStudioDialogAndNewFolderDialog_renderAndConfirmCleanly() {
        var createdFolderName: String? = null
        var dismissed = false

        composeRule.setContent {
            MyApplicationTheme {
                var showCustom by remember { mutableStateOf(true) }
                if (showCustom) {
                    AnimatedStudioDialog(
                        onDismissRequest = {
                            showCustom = false
                            dismissed = true
                        },
                        title = { androidx.compose.material3.Text("Studio Popup") },
                        text = { androidx.compose.material3.Text("Ready to continue") },
                        confirmButton = {
                            androidx.compose.material3.Button(onClick = { showCustom = false }) {
                                androidx.compose.material3.Text("Continue")
                            }
                        }
                    )
                } else {
                    NewFolderDialog(
                        onConfirm = { createdFolderName = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Studio Popup").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("New Folder").assertIsDisplayed()
        composeRule.onNodeWithTag("input_new_folder_name").performTextInput("Vacation 2026")
        composeRule.onNodeWithTag("btn_confirm_new_folder").performClick()
        assertEquals("Vacation 2026", createdFolderName)
        assertFalse(dismissed)
    }

    @Test
    fun allThemeModes_produceOpaqueCardColorsAndDistinctIconPacksAcrossFiles() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val curatedModes = listOf(
            AppThemeMode.COBALT_MERIDIAN,
            AppThemeMode.TERRACOTTA_CLAY,
            AppThemeMode.SAFFRON_OCHRE,
            AppThemeMode.VIRIDIAN_MOSS,
            AppThemeMode.AMETHYST_DUSK,
            AppThemeMode.TITANIUM_SLATE
        )
        val specs = curatedModes.map { mode ->
            previewThemeSpec(
                mode = mode,
                isSystemDark = false,
                context = context,
                appearanceMode = ThemeAppearanceMode.LIGHT,
                isAmoledBlack = false
            )
        }

        // Every single theme must keep elevated/selected surfaces 100% opaque to avoid shadow box bleed-through
        specs.forEach { preview ->
            val spec = preview.designSpec
            assertEquals("selectedCardColor must be opaque for ${preview.mode}", 1f, spec.selectedCardColor.alpha, 0.001f)
            assertEquals("lastOpenedCardColor must be opaque for ${preview.mode}", 1f, spec.lastOpenedCardColor.alpha, 0.001f)
            assertEquals("activeAccountCardColor must be opaque for ${preview.mode}", 1f, spec.activeAccountCardColor.alpha, 0.001f)
            assertEquals("selectionBarColor must be opaque for ${preview.mode}", 1f, spec.selectionBarColor.alpha, 0.001f)
            assertEquals("unselectedCardColor must be opaque for ${preview.mode}", 1f, spec.unselectedCardColor.alpha, 0.001f)
            assertEquals("heroGradientStart must be opaque for ${preview.mode}", 1f, spec.heroGradientStart.alpha, 0.001f)
            assertEquals("heroGradientEnd must be opaque for ${preview.mode}", 1f, spec.heroGradientEnd.alpha, 0.001f)
        }

        // Verify unique full-spectrum folder colors, shapes, and distinct file/folder/media icons across all 6 curated themes
        assertEquals(6, specs.map { it.designSpec.folderColor }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.iconContainerShape }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.folderIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.videoIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.audioIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.imageIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.docIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.sheetIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.slideIcon }.distinct().size)
        assertEquals(6, specs.map { it.designSpec.apkIcon }.distinct().size)
    }

    @Test
    fun selectedFileRowsAndActiveAccountCard_renderCleanlyAcrossThemes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        ThemeManager.init(context)
        ThemeManager.setThemeMode(AppThemeMode.VIRIDIAN_MOSS)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.LIGHT)
        ThemeManager.setAmoledBlack(false)

        val activeAccount = DriveAccount(
            id = "active-1",
            email = "help@animesakura.co",
            displayName = "Ani Animesh",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = 5120L * 1024 * 1024 * 1024,
            usedQuotaBytes = 2594L * 1024 * 1024 * 1024
        )
        val selectedVideo = DriveItem(
            id = "vid-1",
            name = "[AnimeToki] Episode 03.mkv",
            mimeType = "video/x-matroska",
            size = 143L * 1024 * 1024
        )
        val folderItem = DriveItem(
            id = "dir-1",
            name = "Season 01",
            mimeType = "application/vnd.google-apps.folder"
        )

        composeRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Column {
                    AccountCard(
                        account = activeAccount,
                        isActive = true,
                        onRefresh = {},
                        onDelete = {}
                    )
                    DriveFileListItem(
                        item = selectedVideo,
                        isSelected = true,
                        isSelectionMode = true,
                        onClick = {},
                        onCloneClick = {},
                        onRenameClick = {},
                        onTrashClick = {}
                    )
                    DriveFileGridItem(
                        item = folderItem,
                        isSelected = true,
                        isSelectionMode = true,
                        onClick = {},
                        onCloneClick = {},
                        onRenameClick = {},
                        onTrashClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("account_card_active-1").assertIsDisplayed()
        composeRule.onNodeWithTag("file_item_vid-1").assertIsDisplayed()
        composeRule.onNodeWithTag("file_grid_item_dir-1").assertIsDisplayed()
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.SYSTEM)
    }

    @Test
    fun themeChooserDialog_switchesAppearanceModeAmoledAndCuratedPalette() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        ThemeManager.init(context)
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.LIGHT)
        ThemeManager.setAmoledBlack(false)
        var dismissed = false

        composeRule.setContent {
            MyApplicationTheme {
                ThemeChooserDialog(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithText("Theme Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_mode_DARK").performClick()
        assertEquals(ThemeAppearanceMode.DARK, ThemeManager.appearanceMode.value)

        composeRule.onNodeWithTag("amoled_toggle_row").performClick()
        assertTrue(ThemeManager.isAmoledBlack.value)

        composeRule.onNodeWithTag("theme_option_TERRACOTTA_CLAY").performScrollTo().performClick()
        assertEquals(AppThemeMode.TERRACOTTA_CLAY, ThemeManager.themeMode.value)

        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitUntil(3_000) { dismissed }
        assertTrue(dismissed)

        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.SYSTEM)
        ThemeManager.setAmoledBlack(false)
    }

    @Test
    fun allCuratedThemes_adaptAcrossLightNeutralSoftDarkAndPureAmoledBlack() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val curatedModes = listOf(
            AppThemeMode.COBALT_MERIDIAN,
            AppThemeMode.TERRACOTTA_CLAY,
            AppThemeMode.SAFFRON_OCHRE,
            AppThemeMode.VIRIDIAN_MOSS,
            AppThemeMode.AMETHYST_DUSK,
            AppThemeMode.TITANIUM_SLATE,
            AppThemeMode.CRIMSON_VERMILION,
            AppThemeMode.CERULEAN_LAGOON,
            AppThemeMode.MINT_CELADON,
            AppThemeMode.COPPER_SIENNA,
            AppThemeMode.NEON_BERRY,
            AppThemeMode.DESERT_CORAL
        )

        val borderWidths = mutableSetOf<androidx.compose.ui.unit.Dp>()
        curatedModes.forEach { mode ->
            val lightSpec = previewThemeSpec(
                mode = mode,
                isSystemDark = false,
                context = context,
                appearanceMode = ThemeAppearanceMode.LIGHT,
                isAmoledBlack = false
            )
            val softDarkSpec = previewThemeSpec(
                mode = mode,
                isSystemDark = true,
                context = context,
                appearanceMode = ThemeAppearanceMode.DARK,
                isAmoledBlack = false
            )
            val amoledSpec = previewThemeSpec(
                mode = mode,
                isSystemDark = true,
                context = context,
                appearanceMode = ThemeAppearanceMode.DARK,
                isAmoledBlack = true
            )

            assertFalse(lightSpec.designSpec.isDark)
            assertTrue(softDarkSpec.designSpec.isDark)
            assertFalse(softDarkSpec.designSpec.isAmoled)
            assertTrue(amoledSpec.designSpec.isDark)
            assertTrue(amoledSpec.designSpec.isAmoled)

            // Eye-safe neutral charcoal dark & true #000000 AMOLED on both background and surface (bottom bar, drawer, sheets)
            assertEquals(SoftDarkBackground, softDarkSpec.colorScheme.background)
            assertEquals(AmoledBackground, amoledSpec.colorScheme.background)
            assertEquals(AmoledBackground, amoledSpec.colorScheme.surface)
            assertNotEquals(lightSpec.colorScheme.background, softDarkSpec.colorScheme.background)
            assertEquals(1f, softDarkSpec.designSpec.selectedCardColor.alpha, 0.001f)
            assertEquals(1f, amoledSpec.designSpec.selectedCardColor.alpha, 0.001f)
            borderWidths.add(lightSpec.designSpec.cardBorderWidth)
        }
        assertTrue("Expected distinct card border styles across palettes, got $borderWidths", borderWidths.size >= 5)
        assertEquals(
            0.dp,
            previewThemeSpec(AppThemeMode.CERULEAN_LAGOON, false, context, ThemeAppearanceMode.LIGHT, false)
                .designSpec.cardBorderWidth
        )
        assertEquals(
            1.8.dp,
            previewThemeSpec(AppThemeMode.CRIMSON_VERMILION, false, context, ThemeAppearanceMode.LIGHT, false)
                .designSpec.cardBorderWidth
        )
    }

    @Test
    fun storageFormatterUsesTbForLargePools_andAccountCardOmitsDomainLabel() {
        val fiveTbBytes = 5L * 1024L * 1024L * 1024L * 1024L
        val halfUsedBytes = (2.5 * 1024.0 * 1024.0 * 1024.0 * 1024.0).toLong()

        assertEquals("5.0 TB", formatDriveStorageBytes(fiveTbBytes))
        assertEquals("15.0 GB", formatDriveStorageBytes(15L * 1024 * 1024 * 1024))

        val workspaceAccount = DriveAccount(
            id = "ws-1",
            email = "help@animesakura.co",
            displayName = "Ani Animesh",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = fiveTbBytes,
            usedQuotaBytes = halfUsedBytes
        )
        val personalAccount = DriveAccount(
            id = "gm-1",
            email = "animetoki26@gmail.com",
            displayName = "AnimeToki",
            photoUrl = null,
            isActive = false,
            totalQuotaBytes = 15L * 1024 * 1024 * 1024,
            usedQuotaBytes = 5L * 1024 * 1024 * 1024
        )
        assertEquals("2.5 TB of 5.0 TB used", workspaceAccount.formattedQuota)

        composeRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Column {
                    AccountsStudioHeroCard(
                        accounts = listOf(workspaceAccount, personalAccount),
                        activeAccount = workspaceAccount
                    )
                    AccountCard(
                        account = workspaceAccount,
                        isActive = true,
                        onRefresh = {},
                        onDelete = {}
                    )
                    AccountCard(
                        account = personalAccount,
                        isActive = false,
                        onRefresh = {},
                        onDelete = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Personal Drive").assertDoesNotExist()
        composeRule.onNodeWithText("animesakura.co").assertDoesNotExist()
        composeRule.onNodeWithText("2.5 TB of 5.0 TB used").assertIsDisplayed()
    }

    @Test
    fun externalOpen200MbRoutingAndApkDetection_workAsExpected() {
        val below200Mb = 199L * 1024L * 1024L
        val exact200Mb = LARGE_EXTERNAL_DOWNLOAD_THRESHOLD_BYTES
        val fiveGb = 5L * 1024L * 1024L * 1024L

        assertFalse(shouldRouteExternalOpenThroughDownloads(below200Mb))
        assertTrue(shouldRouteExternalOpenThroughDownloads(exact200Mb))
        assertTrue(shouldRouteExternalOpenThroughDownloads(fiveGb))

        val apkItem = DriveItem(
            id = "apk-1",
            name = "DriveInstaller_v2.apk",
            mimeType = "application/vnd.android.package-archive",
            size = 45L * 1024 * 1024
        )
        val rarItem = DriveItem(
            id = "rar-1",
            name = "Archive.rar",
            mimeType = "application/x-rar-compressed",
            size = fiveGb
        )
        assertTrue(apkItem.isApkFile())
        assertFalse(rarItem.isApkFile())
    }

    @Test
    fun fileCards_displayInlineDownloadBarWithPauseCancelAndOfflineBadge() {
        val downloadingFile = DriveItem(
            id = "file-dl-1",
            name = "Windows_Image.rar",
            mimeType = "application/x-rar-compressed",
            size = 1000L
        )
        val completedFile = DriveItem(
            id = "file-dl-2",
            name = "Episode_01.mkv",
            mimeType = "video/x-matroska",
            size = 2000L
        )
        val activeTask = DownloadTask(
            id = "task-1",
            driveFileId = "file-dl-1",
            accountId = "user@gmail.com",
            fileName = "Windows_Image.rar",
            mimeType = "application/x-rar-compressed",
            filePath = "/tmp/Windows_Image.rar",
            downloadedBytes = 450L,
            totalBytes = 1000L,
            speedBps = 100L,
            etaSeconds = 5L,
            status = DownloadStatus.DOWNLOADING,
            errorMessage = null,
            createdAt = 1L,
            updatedAt = 2L
        )
        val completedTask = activeTask.copy(
            id = "task-2",
            driveFileId = "file-dl-2",
            fileName = "Episode_01.mkv",
            downloadedBytes = 2000L,
            totalBytes = 2000L,
            status = DownloadStatus.COMPLETED
        )

        var pausedTaskId: String? = null
        var resumedTaskId: String? = null
        var cancelDeletedTaskId: String? = null

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(
                    LocalActiveDownloadsMap provides mapOf("file-dl-1" to activeTask),
                    LocalCompletedDownloadsMap provides mapOf("file-dl-2" to completedTask),
                    LocalDownloadCardActions provides DownloadCardActions(
                        onPause = { pausedTaskId = it },
                        onResume = { resumedTaskId = it },
                        onCancelDelete = { cancelDeletedTaskId = it }
                    )
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        DriveFileListItem(
                            item = downloadingFile,
                            onClick = {},
                            onCloneClick = {},
                            onRenameClick = {},
                            onTrashClick = {}
                        )
                        DriveFileGridItem(
                            item = completedFile,
                            onClick = {},
                            onCloneClick = {},
                            onRenameClick = {},
                            onTrashClick = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("file_download_ring_file-dl-1", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("file_download_bar_file-dl-1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("file_download_pause_resume_file-dl-1", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals("task-1", pausedTaskId)
        assertNull(resumedTaskId)

        composeRule.onNodeWithTag("file_download_cancel_file-dl-1", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals("task-1", cancelDeletedTaskId)

        composeRule.onNodeWithTag("file_offline_badge_file-dl-2", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun storageManageDialog_rendersCleanlyWithoutInfiniteScrollCrash() {
        val account = DriveAccount(
            id = "acc-1",
            email = "help@animesakura.co",
            displayName = "Ani Animesh",
            photoUrl = null,
            isActive = true,
            totalQuotaBytes = 5L * 1024 * 1024 * 1024 * 1024,
            usedQuotaBytes = 2L * 1024 * 1024 * 1024 * 1024
        )
        var dismissed = false

        composeRule.setContent {
            MyApplicationTheme {
                StorageManageDialog(
                    account = account,
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithText("Storage Management").assertIsDisplayed()
        composeRule.onNodeWithText("Get More Google Drive Storage").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun sharedDrivesActionRow_togglesListGridAndHiddenSharedDrivesMenu() {
        var isGrid = false
        var showHidden = false

        composeRule.setContent {
            MyApplicationTheme {
                var gridState by remember { mutableStateOf(false) }
                var hiddenState by remember { mutableStateOf(false) }
                GoogleDriveSharedDrivesActionRow(
                    isGridView = gridState,
                    onGridViewChange = {
                        gridState = it
                        isGrid = it
                    },
                    showHiddenSharedDrives = hiddenState,
                    onToggleHiddenSharedDrives = {
                        hiddenState = it
                        showHidden = it
                    }
                )
            }
        }

        composeRule.onNodeWithTag("shared_drives_grid_view_btn").performClick()
        assertTrue(isGrid)
        composeRule.onNodeWithTag("shared_drives_list_view_btn").performClick()
        assertFalse(isGrid)

        composeRule.onNodeWithTag("shared_drives_more_menu").assertDoesNotExist()
        composeRule.onNodeWithTag("shared_drives_hidden_toggle").assertIsDisplayed().performClick()
        assertTrue(showHidden)
        composeRule.onNodeWithTag("hidden_shared_drives_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("hidden_shared_drives_badge").performClick()
        assertFalse(showHidden)
    }

    @Test
    fun fileInfoBottomSheet_displaysOrganizationOwnerForSharedDriveItems() {
        val sharedDriveRoot = DriveItem(
            id = "0A_TestSharedDrive123",
            name = "100 GB Shared Drive",
            mimeType = "application/vnd.google-apps.folder",
            isSharedDriveRoot = true,
            isSharedDriveItem = true,
            sharedDriveOrgName = "ACME UNIVERSITY",
            sharedDriveStorageText = "92.9 GB"
        )

        composeRule.setContent {
            MyApplicationTheme {
                FileInfoBottomSheet(
                    item = sharedDriveRoot,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("ACME UNIVERSITY (Organization)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cacheCleanupManager_deletesFilesOlderThan24HoursAndKeepsRecentOnes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewerDir = File(context.cacheDir, "viewer_cache/test_item").apply { mkdirs() }
        val imgCacheDir = File(context.cacheDir, "image_cache").apply { mkdirs() }

        val now = System.currentTimeMillis()
        val staleFile = File(viewerDir, "old_preview.jpg").apply {
            writeText("stale-bytes")
            setLastModified(now - CacheCleanupManager.CACHE_MAX_AGE_MILLIS - 60_000L)
        }
        val staleImg = File(imgCacheDir, "old_thumb.bin").apply {
            writeText("stale-img")
            setLastModified(now - CacheCleanupManager.CACHE_MAX_AGE_MILLIS - 120_000L)
        }
        val freshFile = File(viewerDir, "fresh_preview.pdf").apply {
            writeText("fresh-bytes")
            setLastModified(now - 60_000L)
        }

        val report = CacheCleanupManager.cleanExpiredCaches(context, nowMillis = now)

        assertFalse("Stale viewer cache file should be deleted", staleFile.exists())
        assertFalse("Stale image cache file should be deleted", staleImg.exists())
        assertTrue("Recent viewer cache file should remain", freshFile.exists())
        assertTrue("Should reclaim stale files", report.deletedFiles >= 2)
    }

    @Test
    fun sharedDriveOrgResolver_prefersExternalCollegeOverViewerWorkspaceAndFileContributors() {
        // Viewer is help@animesakura.co, external university organizer & group are present -> must return CVM UNIVERSITY
        val mixedPerms = listOf(
            PermissionDto(
                id = "p_viewer",
                type = "user",
                role = "organizer",
                emailAddress = "help@animesakura.co",
                domain = "animesakura.co"
            ),
            PermissionDto(
                id = "p_group",
                type = "group",
                role = "reader",
                emailAddress = "anime@googlegroups.com",
                domain = "googlegroups.com"
            ),
            PermissionDto(
                id = "p_college",
                type = "user",
                role = "organizer",
                emailAddress = "admin@cvmu.edu.in",
                domain = "cvmu.edu.in"
            )
        )
        assertEquals(
            "CVM UNIVERSITY",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "help@animesakura.co",
                permissions = mixedPerms
            )
        )

        // When permissions on driveId are empty/403, must NOT fall back to ANIMESAKURA
        assertNull(
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "help@animesakura.co",
                permissions = emptyList()
            )
        )

        // When permissions are empty/403 but files inside drive have contributor emails -> resolve college org
        assertEquals(
            "STANFORD UNIVERSITY",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "help@animesakura.co",
                permissions = emptyList(),
                fallbackEmails = listOf("help@animesakura.co", "faculty@stanford.edu")
            )
        )

        // When group permission omits domain/email but carries college displayName -> resolve university name
        assertEquals(
            "RAITHIN AN UISCE N S",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "help@animesakura.co",
                permissions = listOf(
                    PermissionDto(
                        id = "g-1",
                        type = "group",
                        role = "reader",
                        displayName = "Raithin An Uisce N S",
                        emailAddress = null
                    )
                )
            )
        )

        // When permissions are redacted and only file owner displayName exposes college/university name -> resolve it
        assertEquals(
            "DELHI TECHNOLOGICAL UNIVERSITY",
            DriveRepository.resolveSharedDriveOrgName(
                accountEmail = "help@animesakura.co",
                permissions = emptyList(),
                fallbackEmails = emptyList(),
                fallbackDisplayNames = listOf("Delhi Technological University")
            )
        )
    }

    @Test
    fun sharedDriveCards_omitGbFromSubtitleAndShowUsedFreeTooltipOnRingTap() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sharedDrive = DriveItem(
            id = "0A_CollegeDrive99",
            name = "AnimeToki - DL",
            mimeType = "application/vnd.google-apps.folder",
            isSharedDriveRoot = true,
            isSharedDriveItem = true,
            sharedDriveGroupsCount = 4,
            sharedDrivePeopleCount = 11,
            sharedDriveOrgName = "CVM UNIVERSITY",
            sharedDriveStorageText = "92.9 GB",
            sharedDriveTotalSizeBytes = 92_900_000_000L,
            sharedDriveQuotaBytes = 100L * 1024 * 1024 * 1024
        )

        assertEquals("4 groups • 11 people • CVM UNIVERSITY", sharedDrive.sharedDriveSubtitle)
        assertFalse(sharedDrive.sharedDriveSubtitle.contains("GB"))

        ThemeManager.init(context)
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.LIGHT)
        composeRule.setContent {
            MyApplicationTheme {
                DriveFileListItem(
                    item = sharedDrive,
                    onClick = {},
                    onCloneClick = {},
                    onRenameClick = {},
                    onTrashClick = {}
                )
            }
        }

        composeRule.onNodeWithText("4 groups • 11 people • CVM UNIVERSITY", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("shared_drive_storage_ring_0A_CollegeDrive99", useUnmergedTree = true).assertIsDisplayed()

        // Tap ring button to reveal Used & Free GB tooltip
        composeRule.onNodeWithTag("shared_drive_ring_button_0A_CollegeDrive99", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shared_drive_storage_tooltip_0A_CollegeDrive99").assertIsDisplayed()
        composeRule.onNodeWithText("Used: ${sharedDrive.sharedDriveUsedText} • Free: ${sharedDrive.sharedDriveFreeText}")
            .assertIsDisplayed()

        // Switch theme to square icon shape (Titanium Slate) + AMOLED Dark and verify ring remains displayed
        composeRule.runOnUiThread {
            ThemeManager.setThemeMode(AppThemeMode.TITANIUM_SLATE)
            ThemeManager.setAppearanceMode(ThemeAppearanceMode.DARK)
            ThemeManager.setAmoledBlack(true)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shared_drive_storage_ring_0A_CollegeDrive99", useUnmergedTree = true).assertIsDisplayed()
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.SYSTEM)
        ThemeManager.setAmoledBlack(false)
    }

    @Test
    fun searchHeaderIntro_playsOnlyOncePerLaunchSession() {
        com.animesh.anix.drive.ui.components.SearchHeaderAnimSession.resetForTesting()
        var mountCount by androidx.compose.runtime.mutableStateOf(0)
        composeRule.setContent {
            MyApplicationTheme {
                if (mountCount == 0) {
                    com.animesh.anix.drive.ui.components.GoogleDriveTopHeader(
                        activeAccount = null,
                        onMenuClick = {},
                        onSearchClick = {},
                        onProfileClick = {}
                    )
                } else {
                    com.animesh.anix.drive.ui.components.GoogleDriveTopHeader(
                        activeAccount = null,
                        onMenuClick = {},
                        onSearchClick = {},
                        onProfileClick = {}
                    )
                }
            }
        }
        composeRule.onNodeWithText("Google Drive", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(com.animesh.anix.drive.ui.components.SearchHeaderAnimSession.hasPlayedIntro)

        // Simulate leaving Explorer and returning (remounting header)
        composeRule.runOnUiThread { mountCount = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search in Drive", useUnmergedTree = true).assertIsDisplayed()
        com.animesh.anix.drive.ui.components.SearchHeaderAnimSession.resetForTesting()
    }

    @Test
    fun sortAndViewToggleRow_togglesFullNamesForFoldersAndFilesInListAndGrid() {
        val longFolder = DriveItem(
            id = "folder-long-1",
            name = "University Computer Science Semester Six Complete Video Lectures Archive 2026",
            mimeType = "application/vnd.google-apps.folder"
        )
        val longFile = DriveItem(
            id = "file-long-1",
            name = "Operating Systems Deadlock Prevention Detailed Lecture Notes Final Version.pdf",
            mimeType = "application/pdf",
            size = 4_200_000L
        )
        var toggleCount = 0

        composeRule.setContent {
            MyApplicationTheme {
                var showFull by remember { mutableStateOf(false) }
                var isGrid by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Column {
                    com.animesh.anix.drive.ui.components.GoogleDriveSortAndViewToggleRow(
                        currentSortOption = com.animesh.anix.drive.ui.explorer.SortOption.NAME,
                        onSortOptionChange = {},
                        isGridView = isGrid,
                        onGridViewChange = { isGrid = it },
                        showFullNames = showFull,
                        onToggleShowFullNames = {
                            showFull = !showFull
                            toggleCount++
                        }
                    )
                    if (isGrid) {
                        DriveFileGridItem(
                            item = longFolder,
                            showFullNames = showFull,
                            onClick = {},
                            onCloneClick = {},
                            onRenameClick = {},
                            onTrashClick = {}
                        )
                    } else {
                        DriveFileListItem(
                            item = longFile,
                            showFullNames = showFull,
                            onClick = {},
                            onCloneClick = {},
                            onRenameClick = {},
                            onTrashClick = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("btn_toggle_full_names").assertIsDisplayed().performClick()
        assertEquals(1, toggleCount)
        composeRule.onNodeWithContentDescription("Show compact names", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(longFile.name, useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Grid view", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(longFolder.name, useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("btn_toggle_full_names").performClick()
        assertEquals(2, toggleCount)
        composeRule.onNodeWithContentDescription("Show full names", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun subfolderTopBar_preservesSearchInputWhenQueryIsNonEmpty() {
        var currentQuery = "Lecture"
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.components.GoogleDriveSubfolderTopBar(
                    folderName = "CS101",
                    onBackClick = {},
                    searchQuery = currentQuery,
                    onSearchQueryChange = { currentQuery = it }
                )
            }
        }

        composeRule.onNodeWithText("Lecture", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear search", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertEquals("", currentQuery)
    }

    @Test
    fun sharedDriveSummaryChipsRow_computesStatsAndTogglesHiddenDrives() {
        val drives = listOf(
            DriveItem(
                id = "0A_Drive1",
                name = "AnimeToki - DL",
                mimeType = "application/vnd.google-apps.folder",
                isSharedDriveRoot = true,
                sharedDriveOrgName = "CVM University",
                sharedDriveTotalSizeBytes = 50L * 1024 * 1024 * 1024,
                sharedDriveQuotaBytes = 100L * 1024 * 1024 * 1024
            ),
            DriveItem(
                id = "0A_Drive2",
                name = "Archive",
                mimeType = "application/vnd.google-apps.folder",
                isSharedDriveRoot = true,
                sharedDriveOrgName = "cvm university",
                sharedDriveTotalSizeBytes = 30L * 1024 * 1024 * 1024,
                sharedDriveQuotaBytes = 100L * 1024 * 1024 * 1024
            ),
            DriveItem(
                id = "0A_Drive3",
                name = "Media Vault",
                mimeType = "application/vnd.google-apps.folder",
                isSharedDriveRoot = true,
                sharedDriveOrgName = "Stanford University",
                sharedDriveTotalSizeBytes = 20L * 1024 * 1024 * 1024,
                sharedDriveQuotaBytes = 50L * 1024 * 1024 * 1024
            )
        )
        val summary = com.animesh.anix.drive.ui.components.SharedDriveSummaryChipData.fromItems(drives)
        assertEquals(3, summary.drivesCount)
        assertEquals(2, summary.orgCount)
        assertEquals(100L * 1024 * 1024 * 1024, summary.totalUsedBytes)
        assertEquals(250L * 1024 * 1024 * 1024, summary.totalQuotaBytes)
        assertEquals(150L * 1024 * 1024 * 1024, summary.totalFreeBytes)
        assertEquals(0.4f, summary.usageProgress, 0.01f)

        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.components.SharedDriveSummaryChipsRow(
                    summary = summary,
                    showHiddenSharedDrives = false
                )
            }
        }

        composeRule.onNodeWithTag("shared_drives_summary_row").assertIsDisplayed()
        composeRule.onNodeWithText("3 Shared Drives", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("150.0 GB free / 250.0 GB", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("shared_drives_storage_progress", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun manifest_omitsRequestInstallPackagesPermission() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        @Suppress("DEPRECATION")
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "REQUEST_INSTALL_PACKAGES must not be present to avoid Play Protect warnings",
            permissions.contains(android.Manifest.permission.REQUEST_INSTALL_PACKAGES)
        )
    }

    @Test
    fun sortAndViewToggleRow_displaysInlineSwipeableFilterChipsBetweenSortAndViewToggles() {
        var selectedFilter = com.animesh.anix.drive.ui.explorer.FileCategoryFilter.ALL
        composeRule.setContent {
            MyApplicationTheme {
                com.animesh.anix.drive.ui.components.GoogleDriveSortAndViewToggleRow(
                    currentSortOption = com.animesh.anix.drive.ui.explorer.SortOption.NAME,
                    onSortOptionChange = {},
                    isGridView = false,
                    onGridViewChange = {},
                    showFullNames = false,
                    onToggleShowFullNames = {},
                    inlineFilter = selectedFilter,
                    onInlineFilterSelected = { selectedFilter = it }
                )
            }
        }

        composeRule.onNodeWithTag("inline_folder_filter_row").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Videos", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("inline_folder_filter_VIDEOS").performClick()
        assertEquals(com.animesh.anix.drive.ui.explorer.FileCategoryFilter.VIDEOS, selectedFilter)
        composeRule.onNodeWithTag("btn_toggle_full_names").assertIsDisplayed()
    }
}


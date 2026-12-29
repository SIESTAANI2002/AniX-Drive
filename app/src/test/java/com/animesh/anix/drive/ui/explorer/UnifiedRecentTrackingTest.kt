package com.animesh.anix.drive.ui.explorer

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.data.local.AppDatabase
import com.animesh.anix.drive.data.local.entity.RecentSourceKind
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import com.animesh.anix.drive.data.repository.RecentHistoryRepository
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnifiedRecentTrackingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: RecentHistoryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RecentHistoryRepository(db.recentViewDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun recentHistoryRepository_tracksOfflineDriveAndWorkerAndRetainsOfflineCacheFallback() = runBlocking {
        val localTemp = File(context.cacheDir, "unit_report.xlsx").apply {
            writeText("sample-xlsx-content")
        }
        val localUri = Uri.fromFile(localTemp).toString()

        repository.recordLocalFile(
            uriString = localUri,
            displayName = "unit_report.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            sizeBytes = localTemp.length(),
            isFromDownloads = true
        )
        // Revisit same offline file increments viewCount instead of duplicating
        repository.recordLocalFile(
            uriString = localUri,
            displayName = "unit_report.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            sizeBytes = localTemp.length(),
            isFromDownloads = true
        )

        val driveAcc = DriveAccount(
            id = "acc_1",
            email = "alice@gmail.com",
            displayName = "Alice",
            photoUrl = null,
            isActive = true
        )
        repository.recordDriveOrWorkerItem(
            item = DriveItem(
                id = "doc_1",
                name = "Architecture.docx",
                mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                size = 55_000L
            ),
            activeAccount = driveAcc
        )

        val workerAcc = DriveAccount(
            id = "wrk_1",
            email = "cdn1.example.workers.dev",
            displayName = "Worker 1",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cdn1.example.workers.dev",
            workerSelectedNodeIndex = 2
        )
        repository.recordDriveOrWorkerItem(
            item = DriveItem(
                id = "cad_1",
                name = "floorplan.dxf",
                mimeType = "image/vnd.dxf",
                size = 180_000L,
                workerId = "wrk_1",
                workerBaseUrl = "https://cdn1.example.workers.dev",
                workerNodeIndex = 2
            ),
            activeAccount = workerAcc
        )

        val all = repository.getAllOnce()
        assertEquals(3, all.size)

        val offline = all.first { it.parsedSourceKind == RecentSourceKind.OFFLINE }
        assertEquals(2, offline.viewCount)
        assertEquals("Offline · Downloads", offline.originBadgeLabel)
        assertNotNull(offline.fallbackCachePath)

        // Even if original file disappears, retained fallback snapshot keeps History file openable
        localTemp.delete()
        val resolvedUri = RecentHistoryRepository.resolveOpenableLocalSource(context, offline)
        assertNotNull(resolvedUri)

        // Reopening by entryKey touches existing row without duplicating
        repository.touchEntryViewed(offline.entryKey)
        val afterTouch = repository.getAllOnce().first { it.entryKey == offline.entryKey }
        assertEquals(3, afterTouch.viewCount)

        val drive = all.first { it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE }
        assertEquals("alice@gmail.com", drive.driveFilterKey)

        val worker = all.first { it.parsedSourceKind == RecentSourceKind.WORKER_NODE }
        assertEquals("cdn1.example.workers.dev · Node 2", worker.workerFilterKey)

        repository.removeEntry(offline.entryKey)
        assertEquals(2, repository.getAllOnce().size)

        repository.clearAll()
        assertTrue(repository.getAllOnce().isEmpty())
    }

    @Test
    fun historyScreen_filtersByOfflineDriveAccountWorkerNodeAndSorts() {
        val sampleEntries = listOf(
            RecentViewEntity(
                entryKey = "offline:1",
                sourceKind = RecentSourceKind.OFFLINE.name,
                fileName = "alpha_budget.xlsx",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                fileExtension = "xlsx",
                fileCategory = DriveFileType.SPREADSHEET.name,
                sizeBytes = 10_000L,
                lastViewedAtMs = 3_000L,
                localUri = "content://downloads/alpha_budget.xlsx",
                isFromDownloads = true
            ),
            RecentViewEntity(
                entryKey = "drive:a1:f1",
                sourceKind = RecentSourceKind.GOOGLE_DRIVE.name,
                fileName = "beta_main.py",
                mimeType = "text/x-python",
                fileExtension = "py",
                fileCategory = DriveFileType.CODE.name,
                sizeBytes = 4_000L,
                lastViewedAtMs = 2_000L,
                driveFileId = "f1",
                driveAccountId = "a1",
                driveAccountEmail = "work@gmail.com"
            ),
            RecentViewEntity(
                entryKey = "worker:w1:c1",
                sourceKind = RecentSourceKind.WORKER_NODE.name,
                fileName = "gamma_blueprint.dxf",
                mimeType = "image/vnd.dxf",
                fileExtension = "dxf",
                fileCategory = DriveFileType.CAD.name,
                sizeBytes = 250_000L,
                lastViewedAtMs = 1_000L,
                driveFileId = "c1",
                workerId = "w1",
                workerLabel = "files.workers.dev",
                workerNodeIndex = 1
            )
        )

        var openedKey: String? = null
        composeRule.setContent {
            MyApplicationTheme {
                HistoryScreen(
                    historyEntries = sampleEntries,
                    onOpenEntry = { openedKey = it.entryKey },
                    onRemoveEntry = {},
                    onClearAllHistory = {},
                    onBack = {}
                )
            }
        }

        // All 3 accessible
        composeRule.onNodeWithTag("history_screen_root").assertIsDisplayed()
        composeRule.onNodeWithText("alpha_budget.xlsx").assertIsDisplayed()
        composeRule.onNodeWithText("beta_main.py").assertIsDisplayed()
        composeRule.onNodeWithTag("history_entries_list").performScrollToNode(hasText("gamma_blueprint.dxf"))
        composeRule.onNodeWithText("gamma_blueprint.dxf").assertIsDisplayed()

        // Filter to Offline only
        composeRule.onNodeWithTag("history_filter_offline").performClick()
        composeRule.onNodeWithText("alpha_budget.xlsx").assertIsDisplayed()
        composeRule.onNodeWithTag("history_entry_drive:a1:f1").assertDoesNotExist()
        composeRule.onNodeWithTag("history_entry_worker:w1:c1").assertDoesNotExist()

        // Filter to Online Drive and pick account sub-chip
        composeRule.onNodeWithTag("history_filter_drive").performClick()
        composeRule.onNodeWithTag("history_subfilter_drive_work@gmail.com").assertIsDisplayed()
        composeRule.onNodeWithText("beta_main.py").assertIsDisplayed()
        composeRule.onNodeWithTag("history_entry_offline:1").assertDoesNotExist()

        // Filter to Worker Node and tap card
        composeRule.onNodeWithTag("history_filter_worker").performClick()
        composeRule.onNodeWithTag("history_subfilter_worker_files.workers.dev · Node 1").assertIsDisplayed()
        composeRule.onNodeWithText("gamma_blueprint.dxf").performClick()
        assertEquals("worker:w1:c1", openedKey)
    }

    @Test
    fun googleDriveRecentScreen_displaysRestoredDriveActivityList() {
        val driveItems = listOf(
            DriveItem(
                id = "gd_1",
                name = "Quarterly_Sheet.xlsx",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                size = 42_000L,
                modifiedTime = "2026-12-20T10:00:00Z"
            ),
            DriveItem(
                id = "gd_2",
                name = "Site_Drawing.dwg",
                mimeType = "application/acad",
                size = 180_000L,
                modifiedTime = "2026-12-19T14:30:00Z"
            )
        )

        var clickedId: String? = null
        composeRule.setContent {
            MyApplicationTheme {
                GoogleDriveRecentScreen(
                    recentItems = driveItems,
                    isLoading = false,
                    onRefresh = {},
                    onItemClick = { clickedId = it.id },
                    onCloneClick = {},
                    onMoveClick = {},
                    onAddShortcutClick = {},
                    onToggleStar = {},
                    onRenameClick = {},
                    onTrashClick = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("drive_recent_screen_root").assertIsDisplayed()
        composeRule.onNodeWithText("Quarterly_Sheet.xlsx").assertIsDisplayed()
        composeRule.onNodeWithText("Site_Drawing.dwg").assertIsDisplayed()

        composeRule.onNodeWithText("Quarterly_Sheet.xlsx").performClick()
        assertEquals("gd_1", clickedId)
    }

    @Test
    fun historyScreen_supportsFullNameToggleMultiSelectBatchActionsAndSyncMenu() {
        val entries = listOf(
            RecentViewEntity(
                entryKey = "offline:1",
                sourceKind = RecentSourceKind.OFFLINE.name,
                fileName = "Very_Long_Highway_Alignment_Cross_Section_Final_Rev3.dwg",
                mimeType = "application/acad",
                fileExtension = "dwg",
                fileCategory = DriveFileType.CAD.name,
                sizeBytes = 2048L,
                localUri = "content://media/external/file/1"
            ),
            RecentViewEntity(
                entryKey = "drive:acc1:f2",
                sourceKind = RecentSourceKind.GOOGLE_DRIVE.name,
                fileName = "Bridge_Levels_Master.xlsx",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                fileExtension = "xlsx",
                fileCategory = DriveFileType.SPREADSHEET.name,
                sizeBytes = 4096L,
                driveFileId = "f2",
                driveAccountId = "acc1",
                driveAccountEmail = "eng@gmail.com"
            )
        )

        var syncedKeys: List<String> = emptyList()
        var deletedKeys: List<String> = emptyList()

        composeRule.setContent {
            MyApplicationTheme {
                HistoryScreen(
                    historyEntries = entries,
                    onOpenEntry = {},
                    onRemoveEntry = {},
                    onRemoveEntries = { list -> deletedKeys = list.map { it.entryKey } },
                    onClearAllHistory = {},
                    onSyncToDrive = { list -> syncedKeys = list.map { it.entryKey } },
                    showBackButton = false
                )
            }
        }

        // Toggle Full Filename button right before List/Grid toggle
        composeRule.onNodeWithTag("history_full_names_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("history_view_list_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("history_view_grid_btn").assertIsDisplayed()

        // 3-dot Sync to Google Drive action
        composeRule.onNodeWithTag("history_entry_menu_offline:1").performClick()
        composeRule.onNodeWithText("Sync to Google Drive").assertIsDisplayed().performClick()
        assertEquals(listOf("offline:1"), syncedKeys)

        // Long-press multi-select -> Select All -> Sync Selected & Delete Selected
        composeRule.onNodeWithTag("history_entry_offline:1").performTouchInput { longClick() }
        composeRule.onNodeWithTag("history_selection_sync_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("history_select_all_btn").performClick()
        composeRule.onNodeWithTag("history_selection_sync_btn").performClick()
        assertEquals(setOf("offline:1", "drive:acc1:f2"), syncedKeys.toSet())

        composeRule.onNodeWithTag("history_entry_offline:1").performTouchInput { longClick() }
        composeRule.onNodeWithTag("history_selection_delete_btn").performClick()
        composeRule.onNodeWithTag("history_batch_delete_confirm_btn").performClick()
        assertEquals(listOf("offline:1"), deletedKeys)
    }
}

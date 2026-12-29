package com.animesh.anix.drive.ui.explorer

import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.canDownloadAsSelection
import com.animesh.anix.drive.ui.cloner.ClonerViewModel
import com.animesh.anix.drive.ui.components.BreadcrumbBar
import com.animesh.anix.drive.ui.components.CloneBatchDialog
import com.animesh.anix.drive.ui.components.CloneDialog
import com.animesh.anix.drive.ui.components.CloneFromLinkDialog
import com.animesh.anix.drive.ui.components.DriveItemActionsBottomSheet
import com.animesh.anix.drive.ui.components.DriveAccountSwitcherDialog
import com.animesh.anix.drive.ui.components.DriveFileGridItem
import com.animesh.anix.drive.ui.components.DriveFileListItem
import com.animesh.anix.drive.ui.components.DriveStorageQuotaBar
import com.animesh.anix.drive.ui.components.FileInfoBottomSheet
import com.animesh.anix.drive.ui.components.GoogleDriveLeftDrawerContent
import com.animesh.anix.drive.ui.components.GoogleDriveSearchCapsule
import com.animesh.anix.drive.ui.components.GoogleDriveSharedDrivesActionRow
import com.animesh.anix.drive.ui.components.GoogleDriveSortAndViewToggleRow
import com.animesh.anix.drive.ui.components.GoogleDriveSubfolderTopBar
import com.animesh.anix.drive.ui.components.GoogleDriveTopHeader
import com.animesh.anix.drive.ui.components.StorageManagementBottomSheet
import com.animesh.anix.drive.ui.components.ManageAccessBottomSheet
import com.animesh.anix.drive.ui.components.NewFolderDialog
import com.animesh.anix.drive.ui.components.RecycleBinDialog
import com.animesh.anix.drive.ui.components.SmartSpeedDialFab
import com.animesh.anix.drive.ui.components.StorageManageDialog
import com.animesh.anix.drive.ui.components.ThemeChooserDialog
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import com.animesh.anix.drive.ui.components.QuickFilterChipsRow
import com.animesh.anix.drive.ui.components.SharedDriveSummaryChipData
import com.animesh.anix.drive.ui.components.SharedDriveSummaryChipsRow
import com.animesh.anix.drive.ui.components.RenameDialog
import com.animesh.anix.drive.ui.components.ShareBottomSheet
import com.animesh.anix.drive.ui.components.GoogleDriveDestinationPickerDialog
import com.animesh.anix.drive.ui.components.DestinationPickerMode
import com.animesh.anix.drive.data.upload.UploadStatus
import com.animesh.anix.drive.data.upload.UploadTask
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.components.InFolderUploadItemCard
import com.animesh.anix.drive.ui.explorer.GoogleDriveUploadsScreen

enum class ExplorerSubScreen {
    DRIVE,
    RECENT,
    HISTORY,
    BIN,
    STARRED,
    UPLOADS,
    SEARCH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(
    explorerViewModel: ExplorerViewModel,
    clonerViewModel: ClonerViewModel,
    onNavigateToAccounts: () -> Unit,
    onNavigateToTasks: () -> Unit = {},
    currentSubScreen: ExplorerSubScreen = ExplorerSubScreen.DRIVE,
    onSubScreenChange: (ExplorerSubScreen) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by explorerViewModel.uiState.collectAsState()
    val activeAccount by explorerViewModel.activeAccount.collectAsState()
    val allAccounts by clonerViewModel.accounts.collectAsState()
    val clonerUiState by clonerViewModel.uiState.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var itemToRename by remember { mutableStateOf<DriveItem?>(null) }
    var itemToTrash by remember { mutableStateOf<DriveItem?>(null) }
    var itemForManageAccess by remember { mutableStateOf<DriveItem?>(null) }
    var itemForShare by remember { mutableStateOf<DriveItem?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showBatchCloneDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showInfoBottomSheet by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }
    var showAccountSwitcherDialog by remember { mutableStateOf(false) }
    var showStorageManagementDialog by remember { mutableStateOf(false) }
    var showCloneFromLinkDialog by remember { mutableStateOf(false) }
    var showWorkerUnlockDialog by remember { mutableStateOf(false) }
    var showStorageManageDialog by remember { mutableStateOf(false) }
    var showThemeChooserDialog by remember { mutableStateOf(false) }

    var isFabVisible by remember { mutableStateOf(true) }
    var rootTopHeaderHeightPx by remember { mutableIntStateOf(0) }
    var rootSubHeaderHeightPx by remember { mutableIntStateOf(0) }
    var rootTopHeaderOffsetPx by remember { mutableFloatStateOf(0f) }
    var rootSubHeaderOffsetPx by remember { mutableFloatStateOf(0f) }

    val nestedScrollConnection = remember(uiState.isSelectionMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (uiState.isSelectionMode) {
                    return Offset.Zero
                }
                val delta = available.y
                if (delta == 0f) return Offset.Zero

                var remaining = delta
                var totalConsumed = 0f

                if (delta < 0f) {
                    if (isFabVisible && delta < -10f) isFabVisible = false
                    if (isFabExpanded && delta < -6f) isFabExpanded = false

                    if (rootTopHeaderHeightPx > 0) {
                        val minTop = -rootTopHeaderHeightPx.toFloat()
                        val prevTop = rootTopHeaderOffsetPx
                        val nextTop = (prevTop + remaining).coerceIn(minTop, 0f)
                        val consumedTop = nextTop - prevTop
                        if (consumedTop != 0f) {
                            rootTopHeaderOffsetPx = nextTop
                            remaining -= consumedTop
                            totalConsumed += consumedTop
                        }
                    }

                    if (remaining < 0f && rootSubHeaderHeightPx > 0) {
                        val minSub = -rootSubHeaderHeightPx.toFloat()
                        val prevSub = rootSubHeaderOffsetPx
                        val nextSub = (prevSub + remaining).coerceIn(minSub, 0f)
                        val consumedSub = nextSub - prevSub
                        if (consumedSub != 0f) {
                            rootSubHeaderOffsetPx = nextSub
                            totalConsumed += consumedSub
                        }
                    }
                } else {
                    if (!isFabVisible && delta > 6f) isFabVisible = true

                    if (rootSubHeaderHeightPx > 0) {
                        val minSub = -rootSubHeaderHeightPx.toFloat()
                        val prevSub = rootSubHeaderOffsetPx
                        val nextSub = (prevSub + remaining).coerceIn(minSub, 0f)
                        val consumedSub = nextSub - prevSub
                        if (consumedSub != 0f) {
                            rootSubHeaderOffsetPx = nextSub
                            remaining -= consumedSub
                            totalConsumed += consumedSub
                        }
                    }

                    if (remaining > 0f && rootTopHeaderHeightPx > 0) {
                        val minTop = -rootTopHeaderHeightPx.toFloat()
                        val prevTop = rootTopHeaderOffsetPx
                        val nextTop = (prevTop + remaining).coerceIn(minTop, 0f)
                        val consumedTop = nextTop - prevTop
                        if (consumedTop != 0f) {
                            rootTopHeaderOffsetPx = nextTop
                            totalConsumed += consumedTop
                        }
                    }
                }

                return if (totalConsumed != 0f) Offset(0f, totalConsumed) else Offset.Zero
            }
        }
    }

    LaunchedEffect(uiState.isSelectionMode) {
        if (uiState.isSelectionMode) {
            rootTopHeaderOffsetPx = 0f
            isFabVisible = true
        }
    }

    // Reset header offsets only when entering or exiting a folder, never when swiping between Home tabs
    LaunchedEffect(uiState.breadcrumbs.size, uiState.breadcrumbs.lastOrNull()?.id) {
        rootTopHeaderOffsetPx = 0f
        rootSubHeaderOffsetPx = 0f
        isFabVisible = true
    }

    val trashedItems by explorerViewModel.trashedItems.collectAsState()
    val isLoadingTrash by explorerViewModel.isLoadingTrash.collectAsState()
    val trashDrives by explorerViewModel.trashDrives.collectAsState()
    val selectedTrashDriveId by explorerViewModel.selectedTrashDriveId.collectAsState()
    val selectedTrashItemIds by explorerViewModel.selectedTrashItemIds.collectAsState()
    val trashFeedbackMessage by explorerViewModel.trashFeedbackMessage.collectAsState()
    val mainFeedbackMessage by explorerViewModel.mainFeedbackMessage.collectAsState()
    val recentItems by explorerViewModel.recentItems.collectAsState()
    val unifiedRecentEntries by explorerViewModel.unifiedRecentEntries.collectAsState()
    val isLoadingRecent by explorerViewModel.isLoadingRecent.collectAsState()
    val starredItems by explorerViewModel.starredItems.collectAsState()
    val isLoadingStarred by explorerViewModel.isLoadingStarred.collectAsState()

    val uploadTasks by explorerViewModel.uploadTasks.collectAsState()
    val maxConcurrentUploads by explorerViewModel.maxConcurrentUploads.collectAsState()

    var destinationPickerMode by remember { mutableStateOf<DestinationPickerMode?>(null) }
    var itemForDestinationPicker by remember { mutableStateOf<DriveItem?>(null) }
    var itemsForDestinationPicker by remember { mutableStateOf<List<DriveItem>>(emptyList()) }
    var itemsForBatchClone by remember { mutableStateOf<List<DriveItem>>(emptyList()) }
    var itemsToDelete by remember { mutableStateOf<List<DriveItem>>(emptyList()) }
    var itemForActionBottomSheet by remember { mutableStateOf<DriveItem?>(null) }

    var pendingUrisForUploadDestination by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var preselectedUploadFolderInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    val uploadMultipleFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            explorerViewModel.enqueueUploads(uris)
        }
    }

    val uploadToPreselectedFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        val folderInfo = preselectedUploadFolderInfo
        preselectedUploadFolderInfo = null
        if (uris.isNotEmpty() && folderInfo != null) {
            explorerViewModel.enqueueUploads(uris, folderInfo.first, folderInfo.second)
        }
    }

    val uploadFromUploadsPageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingUrisForUploadDestination = uris
            destinationPickerMode = DestinationPickerMode.UPLOAD
            itemForDestinationPicker = DriveItem(
                id = "pending_upload_${System.currentTimeMillis()}",
                name = if (uris.size == 1) "1 file" else "${uris.size} files",
                mimeType = "application/octet-stream"
            )
        }
    }

    val isWorkerActive = activeAccount?.isCloudflareWorker == true
    val currentFolderItem = uiState.breadcrumbs.lastOrNull()?.item
    val isAtSharedDrivesRoot = uiState.selectedTab == DriveTab.SHARED_DRIVES && uiState.breadcrumbs.size == 1
    val isAtSharedWithMeRoot = uiState.selectedTab == DriveTab.SHARED_WITH_ME && uiState.breadcrumbs.size == 1
    val canCreateInCurrentFolder = when {
        isWorkerActive -> false
        isAtSharedDrivesRoot -> false
        isAtSharedWithMeRoot -> false
        currentFolderItem != null -> currentFolderItem.canAddChildren
        else -> true
    }

    val inFolderUploads = remember(uploadTasks, explorerViewModel.currentFolderId) {
        uploadTasks.filter {
            it.targetFolderId == explorerViewModel.currentFolderId &&
            it.status != UploadStatus.COMPLETED &&
            it.status != UploadStatus.CANCELLED
        }
    }

    val tabs = listOf(DriveTab.MY_DRIVE, DriveTab.SHARED_DRIVES, DriveTab.SHARED_WITH_ME)
    val selectedTabIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)
    
    val pagerState = rememberPagerState(
        pageCount = { tabs.size },
        initialPage = selectedTabIndex
    )

    var programmaticScrollTarget by remember { mutableStateOf<Int?>(null) }

    // Sync tabs to pager
    LaunchedEffect(uiState.selectedTab) {
        val targetPage = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)
        if (pagerState.currentPage != targetPage || pagerState.targetPage != targetPage) {
            programmaticScrollTarget = targetPage
            try {
                pagerState.animateScrollToPage(targetPage)
            } finally {
                programmaticScrollTarget = null
            }
        }
    }

    // Sync pager to tabs only after user swipe/settle completes
    LaunchedEffect(pagerState) {
        snapshotFlow {
            Triple(pagerState.settledPage, pagerState.targetPage, pagerState.isScrollInProgress)
        }
            .distinctUntilChanged()
            .collect { (settled, target, isScrolling) ->
                if (!isScrolling && settled == target && programmaticScrollTarget == null) {
                    val currentTab = tabs[settled]
                    if (uiState.selectedTab != currentTab) {
                        explorerViewModel.selectTab(currentTab)
                    }
                }
            }
    }

    BackHandler(enabled = currentSubScreen != ExplorerSubScreen.DRIVE) {
        if (currentSubScreen == ExplorerSubScreen.SEARCH) {
            explorerViewModel.clearSearchAndRestoreHome()
        }
        onSubScreenChange(ExplorerSubScreen.DRIVE)
    }
    BackHandler(enabled = currentSubScreen == ExplorerSubScreen.DRIVE && (uiState.isSelectionMode || uiState.breadcrumbs.size > 1)) {
        explorerViewModel.navigateBack()
    }

    // Connect cloner messages to mainFeedbackMessage
    LaunchedEffect(clonerUiState.statusMessage, clonerUiState.errorMessage) {
        clonerUiState.statusMessage?.let {
            explorerViewModel.showMainFeedback(it)
            explorerViewModel.invalidateCacheOnMutation()
            clonerViewModel.clearMessages()
        }
        clonerUiState.errorMessage?.let {
            explorerViewModel.showMainFeedback(it)
            clonerViewModel.clearMessages()
        }
    }

    val activeFeedback = mainFeedbackMessage ?: uiState.errorMessage ?: uiState.successMessage
    LaunchedEffect(activeFeedback) {
        if (!activeFeedback.isNullOrBlank()) {
            delay(4000)
            explorerViewModel.clearMainFeedback()
            explorerViewModel.clearMessages()
        }
    }

    // Root Box to host Sub-screens and global Floating Feedback Card
    Box(modifier = modifier.fillMaxSize()) {
        // Sub-screens with Slide Animation
        AnimatedContent(
        targetState = currentSubScreen,
        transitionSpec = {
            if (targetState != ExplorerSubScreen.DRIVE && initialState == ExplorerSubScreen.DRIVE) {
                slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }) togetherWith slideOutHorizontally(targetOffsetX = { fullWidth -> -fullWidth })
            } else if (targetState == ExplorerSubScreen.DRIVE && initialState != ExplorerSubScreen.DRIVE) {
                slideInHorizontally(initialOffsetX = { fullWidth -> -fullWidth }) togetherWith slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth })
            } else {
                fadeIn() togetherWith fadeOut()
            }
        },
        label = "SubScreen Transition"
    ) { screen ->
        when (screen) {
            ExplorerSubScreen.SEARCH -> {
                GoogleDriveSearchScreen(
                    explorerViewModel = explorerViewModel,
                    allAccounts = allAccounts,
                    onBack = { 
                        explorerViewModel.clearSearchAndRestoreHome()
                        onSubScreenChange(ExplorerSubScreen.DRIVE) 
                    },
                    onItemClick = { item ->
                        if (item.isFolder) {
                            explorerViewModel.clearSearchAndRestoreHome()
                            onSubScreenChange(ExplorerSubScreen.DRIVE)
                            explorerViewModel.openFolder(item)
                        } else {
                            explorerViewModel.openFileViewer(item)
                        }
                    }
                )
            }
            ExplorerSubScreen.BIN -> {
                GoogleDriveBinScreen(
                    trashedItems = trashedItems,
                    isLoading = isLoadingTrash,
                    activeAccount = activeAccount,
                    allAccounts = allAccounts,
                    trashDrives = trashDrives,
                    selectedTrashDriveId = selectedTrashDriveId,
                    onSwitchTrashDrive = { id -> explorerViewModel.switchTrashDrive(id) },
                    onRefresh = { explorerViewModel.loadTrashedItems() },
                    onRestore = { item -> explorerViewModel.restoreItem(item) },
                    onDeleteForever = { item -> explorerViewModel.permanentlyDeleteItem(item) },
                    onEmptyTrash = { explorerViewModel.emptyTrash() },
                    isSelectionMode = selectedTrashItemIds.isNotEmpty(),
                    selectedItemIds = selectedTrashItemIds,
                    onToggleSelect = { id -> explorerViewModel.toggleTrashItemSelection(id) },
                    onStartSelection = { id -> explorerViewModel.startTrashSelection(id) },
                    onClearSelection = { explorerViewModel.clearTrashSelection() },
                    onSelectAll = { explorerViewModel.selectAllTrash() },
                    onDeleteSelected = { explorerViewModel.deleteSelectedFromTrash() },
                    onRestoreSelected = { explorerViewModel.restoreSelectedFromTrash() },
                    onItemInfo = { item ->
                        explorerViewModel.showItemInfo(item)
                        showInfoBottomSheet = true 
                    },
                    trashFeedbackMessage = trashFeedbackMessage,
                    onClearTrashFeedback = { explorerViewModel.clearTrashFeedback() },
                    onBack = { 
                        if (selectedTrashItemIds.isNotEmpty()) {
                            explorerViewModel.clearTrashSelection()
                        } else {
                            onSubScreenChange(ExplorerSubScreen.DRIVE) 
                        }
                    }
                )
            }
            ExplorerSubScreen.RECENT -> {
                GoogleDriveRecentScreen(
                    recentItems = recentItems,
                    isLoading = isLoadingRecent,
                    onRefresh = { explorerViewModel.loadRecentItems() },
                    onItemClick = { item ->
                        if (item.isFolder) {
                            onSubScreenChange(ExplorerSubScreen.DRIVE)
                            explorerViewModel.openFolder(item)
                        } else {
                            explorerViewModel.openFileViewer(item)
                        }
                    },
                    onCloneClick = { explorerViewModel.selectItemForClone(it) },
                    onMoveClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.MOVE
                    },
                    onCopyClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.COPY
                    },
                    onAddShortcutClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.ADD_SHORTCUT
                    },
                    onToggleStar = { explorerViewModel.toggleStar(it) },
                    onRenameClick = { itemToRename = it },
                    onTrashClick = { explorerViewModel.trashItem(it) },
                    onShare = { item -> itemForShare = item },
                    onManageAccess = { item -> itemForManageAccess = item },
                    onItemInfo = { item ->
                        explorerViewModel.showItemInfo(item)
                        showInfoBottomSheet = true
                    },
                    onMoveMultiple = { items ->
                        itemsForDestinationPicker = items
                        itemForDestinationPicker = items.firstOrNull()
                        destinationPickerMode = DestinationPickerMode.MOVE
                    },
                    onCloneMultiple = { items ->
                        itemsForBatchClone = items
                        showBatchCloneDialog = true
                    },
                    onDeleteMultiple = { items ->
                        itemsToDelete = items
                        showDeleteConfirmDialog = true
                    },
                    onBack = { onSubScreenChange(ExplorerSubScreen.DRIVE) }
                )
            }
            ExplorerSubScreen.HISTORY -> {
                HistoryScreen(
                    historyEntries = unifiedRecentEntries,
                    onOpenEntry = { entry ->
                        openRecentHistoryEntry(
                            context = context,
                            entry = entry,
                            onTouchHistoryEntry = { explorerViewModel.touchHistoryEntry(it) },
                            onOpenCloudEntry = { explorerViewModel.openRecentEntry(it) }
                        )
                    },
                    onRemoveEntry = { entry -> explorerViewModel.removeRecentEntry(entry.entryKey) },
                    onRemoveEntries = { list -> explorerViewModel.removeRecentEntries(list.map { it.entryKey }) },
                    onClearAllHistory = { explorerViewModel.clearRecentHistory() },
                    onShareDriveItem = { item -> itemForShare = item },
                    onCloneDriveItem = { item -> explorerViewModel.selectItemForClone(item) },
                    onBack = { onSubScreenChange(ExplorerSubScreen.DRIVE) }
                )
            }
            ExplorerSubScreen.STARRED -> {
                GoogleDriveStarredScreen(
                    starredItems = starredItems,
                    isLoading = isLoadingStarred,
                    onRefresh = { explorerViewModel.loadStarredItems() },
                    onItemClick = { item ->
                        if (item.isFolder) {
                            onSubScreenChange(ExplorerSubScreen.DRIVE)
                            explorerViewModel.openFolder(item)
                        } else {
                            explorerViewModel.openFileViewer(item)
                        }
                    },
                    onCloneClick = { explorerViewModel.selectItemForClone(it) },
                    onMoveClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.MOVE
                    },
                    onCopyClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.COPY
                    },
                    onAddShortcutClick = {
                        itemForDestinationPicker = it
                        destinationPickerMode = DestinationPickerMode.ADD_SHORTCUT
                    },
                    onToggleStar = { explorerViewModel.toggleStar(it) },
                    onRenameClick = { itemToRename = it },
                    onTrashClick = { explorerViewModel.trashItem(it) },
                    onShare = { item -> itemForShare = item },
                    onManageAccess = { item -> itemForManageAccess = item },
                    onItemInfo = { item ->
                        explorerViewModel.showItemInfo(item)
                        showInfoBottomSheet = true
                    },
                    onMoveMultiple = { items ->
                        itemsForDestinationPicker = items
                        itemForDestinationPicker = items.firstOrNull()
                        destinationPickerMode = DestinationPickerMode.MOVE
                    },
                    onCloneMultiple = { items ->
                        itemsForBatchClone = items
                        showBatchCloneDialog = true
                    },
                    onDeleteMultiple = { items ->
                        itemsToDelete = items
                        showDeleteConfirmDialog = true
                    },
                    onBack = { onSubScreenChange(ExplorerSubScreen.DRIVE) }
                )
            }
            ExplorerSubScreen.UPLOADS -> {
                GoogleDriveUploadsScreen(
                    tasks = uploadTasks,
                    maxConcurrent = maxConcurrentUploads,
                    onSetMaxConcurrent = { count -> explorerViewModel.setMaxConcurrentUploads(count) },
                    onPause = { id -> explorerViewModel.pauseUpload(id) },
                    onResume = { id -> explorerViewModel.resumeUpload(id) },
                    onCancel = { id -> explorerViewModel.cancelUpload(id) },
                    onRetry = { id -> explorerViewModel.retryUpload(id) },
                    onPauseAll = { explorerViewModel.pauseAllUploads() },
                    onResumeAll = { explorerViewModel.resumeAllUploads() },
                    onClearCompleted = { explorerViewModel.clearCompletedUploads() },
                    onPickFilesToUpload = { uploadFromUploadsPageLauncher.launch("*/*") },
                    onPickPhotosAndVideos = { uploadFromUploadsPageLauncher.launch("image/*") },
                    onPickDocuments = { uploadFromUploadsPageLauncher.launch("application/*") },
                    onChooseFolderFirst = {
                        pendingUrisForUploadDestination = emptyList()
                        preselectedUploadFolderInfo = null
                        destinationPickerMode = DestinationPickerMode.UPLOAD
                        itemForDestinationPicker = DriveItem(
                            id = "select_destination_first_${System.currentTimeMillis()}",
                            name = "Select Destination Folder",
                            mimeType = "application/octet-stream"
                        )
                    },
                    onBack = { onSubScreenChange(ExplorerSubScreen.DRIVE) }
                )
            }
            ExplorerSubScreen.DRIVE -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {},
                    floatingActionButton = {
                        if (canCreateInCurrentFolder && activeAccount != null && !uiState.isSelectionMode) {
                            AnimatedVisibility(
                                visible = isFabVisible || isFabExpanded,
                                enter = scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                                exit = scaleOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                            ) {
                                SmartSpeedDialFab(
                                    isExpanded = isFabExpanded,
                                    onToggleExpand = { isFabExpanded = !isFabExpanded },
                                    onUploadClick = {
                                        isFabExpanded = false
                                        uploadMultipleFilesLauncher.launch("*/*")
                                    },
                                    onNewFolderClick = {
                                        isFabExpanded = false
                                        showNewFolderDialog = true
                                    },
                                    onCloneFromLinkClick = {
                                        isFabExpanded = false
                                        showCloneFromLinkDialog = true
                                    },
                                    onMultiSelectClick = {
                                        isFabExpanded = false
                                        if (uiState.items.isNotEmpty()) {
                                            explorerViewModel.startSelection(uiState.items.first().id)
                                        } else {
                                            Toast.makeText(context, "No items to select in this folder", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = uiState.breadcrumbs.size to (if (uiState.breadcrumbs.size > 1) uiState.breadcrumbs.last().id else "root"),
                            transitionSpec = {
                                val isOpeningDeeper = targetState.first > initialState.first
                                if (isOpeningDeeper) {
                                    // Opening folder: smooth slide in from right to left
                                    (slideInHorizontally(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) { fullWidth -> fullWidth } + fadeIn(animationSpec = tween(240)))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)) { fullWidth -> -fullWidth / 3 } + fadeOut(animationSpec = tween(200))
                                        )
                                } else {
                                    // Navigating back: smooth slide from left to right
                                    (slideInHorizontally(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) { fullWidth -> -fullWidth / 3 } + fadeIn(animationSpec = tween(240)))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)) { fullWidth -> fullWidth } + fadeOut(animationSpec = tween(200))
                                        )
                                }
                            },
                            label = "DrivePageTransition",
                            modifier = Modifier.fillMaxSize()
                        ) { (_, targetNavId) ->
                            if (targetNavId == "root") {
                                // --- 1. ROOT VIEW (My Drive, Shared drives, Shared) ---
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 2.dp)
                                ) {
                                    val selectedItems = remember(uiState.items, uiState.selectedItemIds) {
                                        uiState.items.filter { it.id in uiState.selectedItemIds }
                                    }
                                    val isAllSelected = uiState.items.isNotEmpty() && uiState.selectedItemIds.containsAll(uiState.items.map { it.id })
                                    val canMoveSelected = selectedItems.isNotEmpty() && selectedItems.all { !it.isWorkerItem && it.canMove && !it.isSharedDriveRoot }
                                    val canCloneSelected = selectedItems.isNotEmpty() && selectedItems.all { !it.isWorkerItem && !it.isSharedDriveRoot && (it.isFolder || it.canCopy) }
                                    val canDeleteSelected = selectedItems.isNotEmpty() && selectedItems.all { !it.isWorkerItem && it.canDelete && !it.isSharedDriveRoot }
                                    val canDownloadSelected = selectedItems.canDownloadAsSelection()

                                    Layout(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clipToBounds()
                                            .nestedScroll(nestedScrollConnection),
                                        content = {
                                            // Child 0: Top Search Header / Contextual Selection Bar
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.background)
                                                    .height(56.dp)
                                                    .padding(top = 2.dp, bottom = 2.dp)
                                            ) {
                                            androidx.compose.animation.AnimatedContent(
                                                targetState = uiState.isSelectionMode,
                                                transitionSpec = {
                                                    if (targetState) {
                                                        // Entering selection mode: Selection bar slides down from top, search bar fades out
                                                        (slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -it } + fadeIn(animationSpec = tween(180)))
                                                            .togetherWith(fadeOut(animationSpec = tween(120)))
                                                            .using(SizeTransform(clip = false))
                                                    } else {
                                                        // Exiting selection mode: Selection bar slides back UP, search bar fades in in-place
                                                        fadeIn(animationSpec = tween(180))
                                                            .togetherWith(slideOutVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { -it } + fadeOut(animationSpec = tween(160)))
                                                            .using(SizeTransform(clip = false))
                                                    }
                                                },
                                                label = "RootTopHeaderSelectionCrossfade"
                                            ) { inSelection ->
                                                if (inSelection) {
                                                    ContextualSelectionBar(
                                                        selectedCount = uiState.selectedCount,
                                                        isAllSelected = isAllSelected,
                                                        canMoveSelected = canMoveSelected,
                                                        canCloneSelected = canCloneSelected,
                                                        canDeleteSelected = canDeleteSelected,
                                                        canDownloadSelected = canDownloadSelected,
                                                        selectedItems = selectedItems,
                                                        onClearSelection = { explorerViewModel.clearSelection() },
                                                        onToggleSelectAll = {
                                                            if (isAllSelected) explorerViewModel.clearSelection()
                                                            else explorerViewModel.selectAll()
                                                        },
                                                        onMoveClick = {
                                                            itemsForDestinationPicker = selectedItems
                                                            itemForDestinationPicker = selectedItems.firstOrNull()
                                                            destinationPickerMode = DestinationPickerMode.MOVE
                                                        },
                                                        onCloneClick = { showBatchCloneDialog = true },
                                                        onDeleteClick = { showDeleteConfirmDialog = true },
                                                        modifier = Modifier.fillMaxWidth().height(52.dp)
                                                    )
                                                } else {
                                                    GoogleDriveTopHeader(
                                                        activeAccount = activeAccount,
                                                        storageUsageBytes = uiState.storageUsageBytes,
                                                        storageLimitBytes = uiState.storageLimitBytes,
                                                        workerLoadedTotalBytes = uiState.workerLoadedTotalBytes,
                                                        onMenuClick = onOpenDrawer,
                                                        onProfileClick = { showAccountSwitcherDialog = true },
                                                        onSearchClick = { onSubScreenChange(ExplorerSubScreen.SEARCH) },
                                                        onStorageClick = { if (!isWorkerActive) showStorageManagementDialog = true },
                                                        modifier = Modifier.fillMaxWidth().height(52.dp)
                                                    )
                                                }
                                            }
                                            }

                                            // Child 1: Pinned Personal & Shared Drives Tabs (hidden when browsing Cloudflare Worker)
                                            Surface(
                                                color = MaterialTheme.colorScheme.background,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (!isWorkerActive) {
                                                    TabRow(
                                                        selectedTabIndex = pagerState.currentPage,
                                                        containerColor = Color.Transparent,
                                                        contentColor = MaterialTheme.colorScheme.primary,
                                                        indicator = { tabPositions ->
                                                            TabRowDefaults.SecondaryIndicator(
                                                                modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                                                color = MaterialTheme.colorScheme.primary,
                                                                height = 3.dp
                                                            )
                                                        },
                                                        divider = {
                                                            HorizontalDivider(
                                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                                thickness = 0.8.dp
                                                            )
                                                        },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        tabs.forEachIndexed { index, tab ->
                                                            val isSelected = pagerState.currentPage == index
                                                            val tabTitle = when (tab) {
                                                                DriveTab.MY_DRIVE -> "My Drive"
                                                                DriveTab.SHARED_DRIVES -> "Shared drives"
                                                                DriveTab.SHARED_WITH_ME -> "Shared"
                                                            }
                                                            Tab(
                                                                selected = isSelected,
                                                                onClick = { explorerViewModel.selectTab(tab) },
                                                                text = {
                                                                    Text(
                                                                        text = tabTitle,
                                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                        fontSize = 14.sp,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Child 2: Collapsing sub-toolbar below Tabs (Shared Drives summary/actions or Sort + Filter Chips)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.background)
                                            ) {
                                                AnimatedContent(
                                                    targetState = uiState.selectedTab == DriveTab.SHARED_DRIVES,
                                                    transitionSpec = {
                                                        (fadeIn(animationSpec = tween(220, delayMillis = 50, easing = FastOutSlowInEasing)) +
                                                            slideInVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { if (targetState) -it / 4 else it / 4 })
                                                            .togetherWith(
                                                                fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                                                                    slideOutVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { if (targetState) it / 4 else -it / 4 }
                                                            )
                                                            .using(
                                                                SizeTransform(clip = true) { _, _ ->
                                                                    tween(durationMillis = 280, easing = FastOutSlowInEasing)
                                                                }
                                                            )
                                                    },
                                                    label = "ExplorerTabToolbarTransition"
                                                ) { isSharedDrivesTab ->
                                                    if (isSharedDrivesTab) {
                                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            GoogleDriveSharedDrivesActionRow(
                                                                isGridView = uiState.isGridView,
                                                                onGridViewChange = { if (uiState.isGridView != it) explorerViewModel.toggleViewMode() },
                                                                showHiddenSharedDrives = uiState.showHiddenSharedDrives,
                                                                onToggleHiddenSharedDrives = { explorerViewModel.setShowHiddenSharedDrives(it) },
                                                                showFullNames = uiState.showFullNames,
                                                                onToggleShowFullNames = { explorerViewModel.toggleShowFullNames() }
                                                            )
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            val sharedDriveSource = remember(uiState.tabRootItems, uiState.items, uiState.rawItems) {
                                                                val cached = uiState.tabRootItems[DriveTab.SHARED_DRIVES]
                                                                when {
                                                                    !cached.isNullOrEmpty() -> cached
                                                                    uiState.rawItems.isNotEmpty() -> uiState.rawItems
                                                                    else -> uiState.items
                                                                }
                                                            }
                                                            val sharedDriveSummary = remember(sharedDriveSource) {
                                                                SharedDriveSummaryChipData.fromItems(sharedDriveSource)
                                                            }
                                                            SharedDriveSummaryChipsRow(
                                                                summary = sharedDriveSummary,
                                                                showHiddenSharedDrives = uiState.showHiddenSharedDrives
                                                            )
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                        }
                                                    } else {
                                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                            Spacer(modifier = Modifier.height(4.dp))

                                                            GoogleDriveSortAndViewToggleRow(
                                                                currentSortOption = uiState.sortOption,
                                                                onSortOptionChange = { explorerViewModel.setSortOption(it) },
                                                                isGridView = uiState.isGridView,
                                                                onGridViewChange = { if (uiState.isGridView != it) explorerViewModel.toggleViewMode() },
                                                                showFullNames = uiState.showFullNames,
                                                                onToggleShowFullNames = { explorerViewModel.toggleShowFullNames() }
                                                            )

                                                            Spacer(modifier = Modifier.height(4.dp))

                                                            QuickFilterChipsRow(
                                                                activeFilter = uiState.activeFilter,
                                                                onFilterSelected = { explorerViewModel.setCategoryFilter(it) }
                                                            )

                                                            if (isWorkerActive && activeAccount != null) {
                                                                WorkerNodeAndRootBar(
                                                                    account = activeAccount!!,
                                                                    onSelectNode = { explorerViewModel.selectWorkerNodeFilter(it) },
                                                                    onSelectRoot = { explorerViewModel.selectWorkerRootPrefix(it) },
                                                                    onRescanNodes = { explorerViewModel.rescanWorkerNodes() }
                                                                )
                                                            }

                                                            Spacer(modifier = Modifier.height(4.dp))
                                                        }
                                                    }
                                                }
                                            }

                                            // Child 3: Main content (Move/Copy banner + Empty/Loading/HorizontalPager)
                                            Column(modifier = Modifier.fillMaxSize()) {
                                    if (uiState.isMoveMode || uiState.isCopyMode) {
                                        val item = uiState.itemToMoveOrCopy
                                        val actionName = if (uiState.isMoveMode) "Move" else "Copy"
                                        
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Select Destination",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = "$actionName '${item?.name}'",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                
                                                IconButton(onClick = { explorerViewModel.cancelMoveOrCopy() }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Cancel",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (activeAccount == null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(24.dp)
                                            ) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(64.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Default.CloudOff,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(36.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text(
                                                    text = "No Active Account",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Connect a Google Drive account or Cloudflare Index Worker to browse and download files.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Button(onClick = onNavigateToAccounts) {
                                                    Text("Go to Accounts")
                                                }
                                            }
                                        }
                                    } else {
                                        HorizontalPager(
                                            state = pagerState,
                                            userScrollEnabled = !isWorkerActive,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        ) { page ->
                                            val tab = tabs[page]
                                            val isCurrentTab = tab == uiState.selectedTab

                                            if (!isCurrentTab) {
                                                val cachedTabItems = uiState.tabRootItems[tab]
                                                if (!cachedTabItems.isNullOrEmpty()) {
                                                    Box(modifier = Modifier.fillMaxSize()) {
                                                        DriveFileListOrGrid(
                                                            items = cachedTabItems,
                                                            isGridView = uiState.isGridView,
                                                            showFullNames = uiState.showFullNames,
                                                            selectedItemIds = emptySet(),
                                                            lastOpenedItemId = null,
                                                            isSelectionMode = false,
                                                            isSharedWithMeTab = tab == DriveTab.SHARED_WITH_ME,
                                                            onItemClick = {},
                                                            onLongClick = {},
                                                            onToggleSelect = {},
                                                            onManageAccessClick = {},
                                                            onShareClick = {},
                                                            onOpenViewerClick = {},
                                                            onCloneClick = {},
                                                            onRenameClick = {},
                                                            onTrashClick = {},
                                                            onMoveClick = {},
                                                            onAddShortcutClick = {},
                                                            onToggleStarClick = {},
                                                            onCopyClick = {},
                                                            onInfoClick = {}
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(32.dp),
                                                            strokeWidth = 2.5.dp,
                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                        )
                                                    }
                                                }
                                            } else {
                                                val rootContentState = when {
                                                    uiState.isLoading && !uiState.isRefreshing -> 0
                                                    uiState.items.isEmpty() && inFolderUploads.isEmpty() -> 1
                                                    else -> 2
                                                }
                                                Crossfade(
                                                    targetState = rootContentState,
                                                    animationSpec = tween(durationMillis = 220),
                                                    label = "RootContentCrossfade"
                                                ) { state ->
                                                    when (state) {
                                                        0 -> Box(
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                                                Spacer(modifier = Modifier.height(12.dp))
                                                                Text(text = "Loading files...", style = MaterialTheme.typography.bodyMedium)
                                                            }
                                                        }
                                                        1 -> PullToRefreshBox(
                                                            isRefreshing = uiState.isRefreshing,
                                                            onRefresh = { explorerViewModel.refreshCurrentFolder() },
                                                            modifier = Modifier.fillMaxSize()
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.fillMaxSize(),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (uiState.isWorkerUnlockRequired) {
                                                                    WorkerAdminUnlockBanner(
                                                                        message = uiState.workerUnlockMessage ?: "Admin key required to unlock this Cloudflare Worker folder.",
                                                                        onUnlockClick = { showWorkerUnlockDialog = true },
                                                                        onOpenAccountsClick = onNavigateToAccounts
                                                                    )
                                                                } else {
                                                                    Column(
                                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                                        modifier = Modifier.padding(24.dp)
                                                                    ) {
                                                                        val emptyText = when {
                                                                            uiState.searchQuery.isNotEmpty() -> "No files match '${uiState.searchQuery}'"
                                                                            uiState.selectedTab == DriveTab.SHARED_DRIVES && uiState.showHiddenSharedDrives -> "No hidden Shared Drives found"
                                                                            uiState.selectedTab == DriveTab.SHARED_DRIVES -> "No Shared Drives found.\nShared Drives (Team Drives) are available with Google Workspace accounts."
                                                                            uiState.selectedTab == DriveTab.SHARED_WITH_ME -> "No files shared with you"
                                                                            else -> "Folder is empty"
                                                                        }
                                                                        Text(
                                                                            text = emptyText,
                                                                            style = MaterialTheme.typography.bodyLarge,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            textAlign = TextAlign.Center
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        else -> PullToRefreshBox(
                                                            isRefreshing = uiState.isRefreshing,
                                                            onRefresh = { explorerViewModel.refreshCurrentFolder() },
                                                            modifier = Modifier.fillMaxSize()
                                                        ) {
                                                    Column(modifier = Modifier.fillMaxSize()) {
                                                        if (inFolderUploads.isNotEmpty()) {
                                                            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
                                                                inFolderUploads.forEach { task ->
                                                                    InFolderUploadItemCard(
                                                                        task = task,
                                                                        onPause = { explorerViewModel.pauseUpload(it) },
                                                                        onResume = { explorerViewModel.resumeUpload(it) },
                                                                        onCancel = { explorerViewModel.cancelUpload(it) },
                                                                        onRetry = { explorerViewModel.retryUpload(it) }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        if (uiState.items.isNotEmpty()) {
                                                            Box(modifier = Modifier.weight(1f)) {
                                                                DriveFileListOrGrid(
                                                        items = uiState.items,
                                                        isGridView = uiState.isGridView,
                                                        showFullNames = uiState.showFullNames,
                                                        selectedItemIds = uiState.selectedItemIds,
                                                        lastOpenedItemId = uiState.lastOpenedItemId,
                                                        isSelectionMode = uiState.isSelectionMode,
                                                        isSharedWithMeTab = uiState.selectedTab == DriveTab.SHARED_WITH_ME,
                                                        onItemClick = { item ->
                                                            if (uiState.isSelectionMode) {
                                                                explorerViewModel.toggleItemSelection(item.id)
                                                            } else if (item.isFolder) {
                                                                explorerViewModel.openFolder(item)
                                                            } else {
                                                                explorerViewModel.openFileViewer(item)
                                                            }
                                                        },
                                                        onLongClick = { explorerViewModel.startSelection(it.id) },
                                                        onToggleSelect = { explorerViewModel.toggleItemSelection(it.id) },
                                                        onManageAccessClick = { itemForManageAccess = it },
                                                        onShareClick = { itemForShare = it },
                                                        onOpenViewerClick = {
                                                            explorerViewModel.openFileViewer(it)
                                                        },
                                                        onCloneClick = { explorerViewModel.selectItemForClone(it) },
                                                        onRenameClick = { itemToRename = it },
                                                        onTrashClick = { itemToTrash = it },
                                                        onMoveClick = {
                                                            itemForDestinationPicker = it
                                                            destinationPickerMode = DestinationPickerMode.MOVE
                                                        },
                                                        onAddShortcutClick = {
                                                            itemForDestinationPicker = it
                                                            destinationPickerMode = DestinationPickerMode.ADD_SHORTCUT
                                                        },
                                                        onToggleStarClick = { explorerViewModel.toggleStar(it) },
                                                        onCopyClick = {
                                                            itemForDestinationPicker = it
                                                            destinationPickerMode = DestinationPickerMode.COPY
                                                        },
                                                        onInfoClick = { 
                                                            explorerViewModel.showItemInfo(it)
                                                            showInfoBottomSheet = true 
                                                        },
                                                        hasMore = isWorkerActive && !uiState.workerNextPageToken.isNullOrBlank(),
                                                        isLoadingMore = uiState.isLoadingMore,
                                                        onLoadMore = { explorerViewModel.loadNextWorkerPage() }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                                    ) { measurables, constraints ->
                                        val topPlaceable = measurables[0].measure(
                                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                                        )
                                        val tabPlaceable = measurables[1].measure(
                                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                                        )
                                        val subPlaceable = measurables[2].measure(
                                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                                        )

                                        if (rootTopHeaderHeightPx != topPlaceable.height) {
                                            rootTopHeaderHeightPx = topPlaceable.height
                                        }
                                        if (rootSubHeaderHeightPx != subPlaceable.height) {
                                            rootSubHeaderHeightPx = subPlaceable.height
                                        }

                                        val clampedTopOffset = if (uiState.isSelectionMode) {
                                            0f
                                        } else {
                                            rootTopHeaderOffsetPx.coerceIn(-topPlaceable.height.toFloat(), 0f)
                                        }
                                        if (clampedTopOffset != rootTopHeaderOffsetPx) {
                                            rootTopHeaderOffsetPx = clampedTopOffset
                                        }

                                        val clampedSubOffset = rootSubHeaderOffsetPx.coerceIn(-subPlaceable.height.toFloat(), 0f)
                                        if (clampedSubOffset != rootSubHeaderOffsetPx) {
                                            rootSubHeaderOffsetPx = clampedSubOffset
                                        }

                                        val topY = clampedTopOffset.roundToInt()
                                        val tabY = (topPlaceable.height + topY).coerceAtLeast(0)
                                        val subY = tabY + tabPlaceable.height + clampedSubOffset.roundToInt()
                                        val contentTop = (subY + subPlaceable.height)
                                            .coerceAtLeast(tabY + tabPlaceable.height)
                                            .coerceAtMost(constraints.maxHeight)
                                        val contentHeight = (constraints.maxHeight - contentTop).coerceAtLeast(0)

                                        val contentPlaceable = measurables[3].measure(
                                            constraints.copy(minHeight = contentHeight, maxHeight = contentHeight)
                                        )

                                        layout(constraints.maxWidth, constraints.maxHeight) {
                                            contentPlaceable.placeRelative(0, contentTop)
                                            subPlaceable.placeRelative(0, subY)
                                            topPlaceable.placeRelative(0, topY)
                                            tabPlaceable.placeRelative(0, tabY)
                                        }
                                    }

                                    // Move/Copy action button at the bottom
                                    if (uiState.isMoveMode || uiState.isCopyMode) {
                                        val actionName = if (uiState.isMoveMode) "Move" else "Copy"
                                        val buttonIcon = if (uiState.isMoveMode) Icons.Default.ArrowForward else Icons.Default.ContentCopy
                                        
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                if (uiState.isMoveMode) {
                                                    explorerViewModel.executeMoveHere()
                                                } else {
                                                    explorerViewModel.executeCopyHere()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(56.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = !uiState.isActionInProgress
                                        ) {
                                            if (uiState.isActionInProgress) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(24.dp),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text("Processing...")
                                            } else {
                                                Icon(imageVector = buttonIcon, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("$actionName Here")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            } else {
                                // --- 2. SUBFOLDER VIEW (pixel-by-pixel scroll-linked header, zero forced pop-down) ---
                                var subfolderHeaderHeightPx by remember(targetNavId) { mutableIntStateOf(0) }
                                var subfolderHeaderOffsetPx by remember(targetNavId) { mutableFloatStateOf(0f) }

                                LaunchedEffect(uiState.isSelectionMode) {
                                    if (uiState.isSelectionMode) {
                                        subfolderHeaderOffsetPx = 0f
                                    }
                                }

                                val subfolderNestedScrollConnection = remember(uiState.isSelectionMode, targetNavId) {
                                    object : NestedScrollConnection {
                                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                            if (uiState.isSelectionMode || subfolderHeaderHeightPx <= 0) {
                                                return Offset.Zero
                                            }
                                            val delta = available.y
                                            if (delta == 0f) return Offset.Zero
                                            val maxOffset = -subfolderHeaderHeightPx.toFloat()
                                            val prev = subfolderHeaderOffsetPx
                                            val next = (prev + delta).coerceIn(maxOffset, 0f)
                                            val consumedY = next - prev
                                            if (consumedY != 0f) {
                                                subfolderHeaderOffsetPx = next
                                                if (delta < -6f && isFabExpanded) {
                                                    isFabExpanded = false
                                                }
                                                return Offset(0f, consumedY)
                                            }
                                            return Offset.Zero
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 2.dp)
                                ) {
                                    val subfolderSelectedItems = remember(uiState.items, uiState.selectedItemIds) {
                                        uiState.items.filter { it.id in uiState.selectedItemIds }
                                    }
                                    val isSubfolderAllSelected = uiState.items.isNotEmpty() && uiState.selectedItemIds.containsAll(uiState.items.map { it.id })
                                    val canMoveSubfolderSelected = subfolderSelectedItems.isNotEmpty() && subfolderSelectedItems.all { !it.isWorkerItem && it.canMove && !it.isSharedDriveRoot }
                                    val canCloneSubfolderSelected = subfolderSelectedItems.isNotEmpty() && subfolderSelectedItems.all { !it.isWorkerItem && !it.isSharedDriveRoot && (it.isFolder || it.canCopy) }
                                    val canDeleteSubfolderSelected = subfolderSelectedItems.isNotEmpty() && subfolderSelectedItems.all { !it.isWorkerItem && it.canDelete && !it.isSharedDriveRoot }
                                    val canDownloadSubfolderSelected = subfolderSelectedItems.canDownloadAsSelection()

                                    Layout(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clipToBounds()
                                            .nestedScroll(subfolderNestedScrollConnection),
                                        content = {
                                            // Child 0: Continuous scroll-linked header
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(58.dp)
                                                        .padding(top = 2.dp, bottom = 2.dp)
                                                ) {
                                                    androidx.compose.animation.AnimatedContent(
                                                        targetState = uiState.isSelectionMode,
                                                        transitionSpec = {
                                                            if (targetState) {
                                                                (slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -it } + fadeIn(animationSpec = tween(180)))
                                                                    .togetherWith(fadeOut(animationSpec = tween(120)))
                                                                    .using(SizeTransform(clip = false))
                                                            } else {
                                                                fadeIn(animationSpec = tween(180))
                                                                    .togetherWith(slideOutVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { -it } + fadeOut(animationSpec = tween(160)))
                                                                    .using(SizeTransform(clip = false))
                                                            }
                                                        },
                                                        label = "SubfolderTopHeaderSelectionCrossfade"
                                                    ) { inSelection ->
                                                        if (inSelection) {
                                                            ContextualSelectionBar(
                                                                selectedCount = uiState.selectedCount,
                                                                isAllSelected = isSubfolderAllSelected,
                                                                canMoveSelected = canMoveSubfolderSelected,
                                                                canCloneSelected = canCloneSubfolderSelected,
                                                                canDeleteSelected = canDeleteSubfolderSelected,
                                                                canDownloadSelected = canDownloadSubfolderSelected,
                                                                selectedItems = subfolderSelectedItems,
                                                                onClearSelection = { explorerViewModel.clearSelection() },
                                                                onToggleSelectAll = {
                                                                    if (isSubfolderAllSelected) explorerViewModel.clearSelection()
                                                                    else explorerViewModel.selectAll()
                                                                },
                                                                onMoveClick = {
                                                                    itemsForDestinationPicker = subfolderSelectedItems
                                                                    itemForDestinationPicker = subfolderSelectedItems.firstOrNull()
                                                                    destinationPickerMode = DestinationPickerMode.MOVE
                                                                },
                                                                onCloneClick = { showBatchCloneDialog = true },
                                                                onDeleteClick = { showDeleteConfirmDialog = true },
                                                                modifier = Modifier.fillMaxWidth().height(52.dp)
                                                            )
                                                        } else {
                                                            GoogleDriveSubfolderTopBar(
                                                                folderName = uiState.breadcrumbs.lastOrNull()?.name ?: "Folder",
                                                                onBackClick = { explorerViewModel.navigateBack() },
                                                                searchQuery = uiState.inFolderSearchQuery,
                                                                onSearchQueryChange = { explorerViewModel.onInFolderSearchQueryChange(it) },
                                                                isWorkerActive = isWorkerActive,
                                                                workerLoadedTotalBytes = uiState.workerLoadedTotalBytes,
                                                                onMoreOptionsClick = {
                                                                    val currentBreadcrumb = uiState.breadcrumbs.lastOrNull()
                                                                    val folderId = currentBreadcrumb?.id ?: explorerViewModel.currentFolderId
                                                                    val folderName = currentBreadcrumb?.name ?: "Folder"
                                                                    val currentFolderItem = currentBreadcrumb?.item ?: DriveItem(
                                                                        id = if (isWorkerActive) "worker_${activeAccount?.id}_${folderId}" else folderId,
                                                                        name = folderName,
                                                                        mimeType = "application/vnd.google-apps.folder",
                                                                        size = 0L,
                                                                        modifiedTime = null,
                                                                        createdTime = null,
                                                                        parentId = if (uiState.breadcrumbs.size > 1) uiState.breadcrumbs[uiState.breadcrumbs.size - 2].id else "root",
                                                                        parentName = if (uiState.breadcrumbs.size > 1) uiState.breadcrumbs[uiState.breadcrumbs.size - 2].name else "My Drive",
                                                                        isSharedDriveRoot = !isWorkerActive && (folderId.startsWith("0A") && folderId.length >= 18),
                                                                        isSharedDriveItem = !isWorkerActive && (uiState.selectedTab == DriveTab.SHARED_DRIVES || folderId.startsWith("0A")),
                                                                        isSharedWithMeItem = !isWorkerActive && uiState.selectedTab == DriveTab.SHARED_WITH_ME,
                                                                        isOwnedByMe = !isWorkerActive && uiState.selectedTab == DriveTab.MY_DRIVE,
                                                                        workerId = activeAccount?.id?.takeIf { isWorkerActive },
                                                                        workerBaseUrl = activeAccount?.workerBaseUrl?.takeIf { isWorkerActive },
                                                                        workerPath = folderId.takeIf { isWorkerActive }
                                                                    )
                                                                    itemForActionBottomSheet = currentFolderItem
                                                                },
                                                                modifier = Modifier.fillMaxWidth().height(54.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (uiState.isSearchingInFolder && !uiState.isSelectionMode) {
                                                    LinearProgressIndicator(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(2.dp)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .testTag("in_folder_search_progress"),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                    )
                                                }

                                                if (!uiState.isSelectionMode) {
                                                    Spacer(modifier = Modifier.height(2.dp))

                                                    GoogleDriveSortAndViewToggleRow(
                                                        currentSortOption = uiState.sortOption,
                                                        onSortOptionChange = { explorerViewModel.setSortOption(it) },
                                                        isGridView = uiState.isGridView,
                                                        onGridViewChange = { if (uiState.isGridView != it) explorerViewModel.toggleViewMode() },
                                                        showFullNames = uiState.showFullNames,
                                                        onToggleShowFullNames = { explorerViewModel.toggleShowFullNames() },
                                                        inlineFilter = uiState.activeFilter,
                                                        onInlineFilterSelected = { explorerViewModel.setCategoryFilter(it) },
                                                        filterHintTriggerKey = targetNavId
                                                    )

                                                    Spacer(modifier = Modifier.height(4.dp))
                                                }
                                            }

                                            // Child 1: Optional Move/Copy banner + PullToRefresh file list/grid
                                            Column(modifier = Modifier.fillMaxSize()) {
                                                // Move / Copy Destination Banner
                                                if (uiState.isMoveMode || uiState.isCopyMode) {
                                                    val item = uiState.itemToMoveOrCopy
                                                    val actionName = if (uiState.isMoveMode) "Move" else "Copy"
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = "Select Destination",
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                                )
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = "$actionName '${item?.name}'",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            IconButton(onClick = { explorerViewModel.cancelMoveOrCopy() }) {
                                                                Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                                            }
                                                        }
                                                    }
                                                }

                                                // Subfolder items with smooth Crossfade
                                                PullToRefreshBox(
                                                    isRefreshing = uiState.isRefreshing,
                                                    onRefresh = { explorerViewModel.refreshCurrentFolder() },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .weight(1f)
                                                ) {
                                                    val contentState = when {
                                                        uiState.isLoading && !uiState.isRefreshing -> 0
                                                        uiState.items.isEmpty() && inFolderUploads.isEmpty() -> 1
                                                        else -> 2
                                                    }
                                                    Crossfade(
                                            targetState = contentState,
                                            animationSpec = tween(durationMillis = 220),
                                            label = "SubfolderContentCrossfade"
                                        ) { state ->
                                            when (state) {
                                                0 -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                                }
                                                1 -> Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (uiState.isWorkerUnlockRequired) {
                                                        WorkerAdminUnlockBanner(
                                                            message = uiState.workerUnlockMessage ?: "Admin key required to unlock this Cloudflare Worker folder.",
                                                            onUnlockClick = { showWorkerUnlockDialog = true },
                                                            onOpenAccountsClick = onNavigateToAccounts
                                                        )
                                                    } else {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                                            if (uiState.isSearchingInFolder) {
                                                                CircularProgressIndicator(
                                                                    modifier = Modifier.size(28.dp),
                                                                    strokeWidth = 2.5.dp,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                                Spacer(modifier = Modifier.height(10.dp))
                                                            }
                                                            Text(
                                                                text = when {
                                                                    uiState.isSearchingInFolder -> "Searching subfolders for '${uiState.inFolderSearchQuery}'…"
                                                                    uiState.inFolderSearchQuery.isNotEmpty() -> "No files match '${uiState.inFolderSearchQuery}'"
                                                                    else -> "Folder is empty"
                                                                },
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                textAlign = TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                }
                                                else -> {
                                            Column(modifier = Modifier.fillMaxSize()) {
                                                if (inFolderUploads.isNotEmpty()) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
                                                        inFolderUploads.forEach { task ->
                                                            InFolderUploadItemCard(
                                                                task = task,
                                                                onPause = { explorerViewModel.pauseUpload(it) },
                                                                onResume = { explorerViewModel.resumeUpload(it) },
                                                                onCancel = { explorerViewModel.cancelUpload(it) },
                                                                onRetry = { explorerViewModel.retryUpload(it) }
                                                            )
                                                        }
                                                    }
                                                }
                                                if (uiState.items.isNotEmpty()) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        DriveFileListOrGrid(
                                                            items = uiState.items,
                                                            isGridView = uiState.isGridView,
                                                            showFullNames = uiState.showFullNames,
                                                            selectedItemIds = uiState.selectedItemIds,
                                                            lastOpenedItemId = uiState.lastOpenedItemId,
                                                            isSelectionMode = uiState.isSelectionMode,
                                                            isSharedWithMeTab = false,
                                                            onItemClick = { item ->
                                                                if (uiState.isSelectionMode) {
                                                                    explorerViewModel.toggleItemSelection(item.id)
                                                                } else if (item.isFolder) {
                                                                    explorerViewModel.openFolder(item)
                                                                } else {
                                                                    explorerViewModel.openFileViewer(item)
                                                                }
                                                            },
                                                            onLongClick = { explorerViewModel.startSelection(it.id) },
                                                            onToggleSelect = { explorerViewModel.toggleItemSelection(it.id) },
                                                            onManageAccessClick = { itemForManageAccess = it },
                                                            onShareClick = { itemForShare = it },
                                                            onOpenViewerClick = { explorerViewModel.openFileViewer(it) },
                                                            onCloneClick = { explorerViewModel.selectItemForClone(it) },
                                                            onRenameClick = { itemToRename = it },
                                                            onTrashClick = { itemToTrash = it },
                                                            onMoveClick = {
                                                                itemForDestinationPicker = it
                                                                destinationPickerMode = DestinationPickerMode.MOVE
                                                            },
                                                            onAddShortcutClick = {
                                                                itemForDestinationPicker = it
                                                                destinationPickerMode = DestinationPickerMode.ADD_SHORTCUT
                                                            },
                                                            onToggleStarClick = { explorerViewModel.toggleStar(it) },
                                                            onCopyClick = {
                                                                itemForDestinationPicker = it
                                                                destinationPickerMode = DestinationPickerMode.COPY
                                                            },
                                                            onInfoClick = {
                                                                explorerViewModel.showItemInfo(it)
                                                                showInfoBottomSheet = true
                                                            },
                                                            hasMore = isWorkerActive && !uiState.workerNextPageToken.isNullOrBlank(),
                                                            isLoadingMore = uiState.isLoadingMore,
                                                            onLoadMore = { explorerViewModel.loadNextWorkerPage() }
                                                        )
                                                    }
                                                }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    ) { measurables, constraints ->
                                        val headerMeasurable = measurables[0]
                                        val contentMeasurable = measurables[1]
                                        val headerPlaceable = headerMeasurable.measure(
                                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                                        )
                                        if (subfolderHeaderHeightPx != headerPlaceable.height) {
                                            subfolderHeaderHeightPx = headerPlaceable.height
                                        }
                                        val minOffset = -headerPlaceable.height.toFloat()
                                        val clampedOffset = subfolderHeaderOffsetPx.coerceIn(minOffset, 0f)
                                        if (clampedOffset != subfolderHeaderOffsetPx) {
                                            subfolderHeaderOffsetPx = clampedOffset
                                        }
                                        val headerY = clampedOffset.roundToInt()
                                        val contentTop = (headerPlaceable.height + headerY).coerceIn(0, constraints.maxHeight)
                                        val contentHeight = (constraints.maxHeight - contentTop).coerceAtLeast(0)
                                        val contentPlaceable = contentMeasurable.measure(
                                            constraints.copy(minHeight = 0, maxHeight = contentHeight)
                                        )
                                        layout(constraints.maxWidth, constraints.maxHeight) {
                                            contentPlaceable.placeRelative(0, contentTop)
                                            headerPlaceable.placeRelative(0, headerY)
                                        }
                                    }

                                    // Move/Copy action button at the bottom
                                    if (uiState.isMoveMode || uiState.isCopyMode) {
                                        val actionName = if (uiState.isMoveMode) "Move" else "Copy"
                                        val buttonIcon = if (uiState.isMoveMode) Icons.Default.ArrowForward else Icons.Default.ContentCopy
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                if (uiState.isMoveMode) explorerViewModel.executeMoveHere() else explorerViewModel.executeCopyHere()
                                            },
                                            modifier = Modifier.fillMaxWidth().height(56.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = !uiState.isActionInProgress
                                        ) {
                                            if (uiState.isActionInProgress) {
                                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text("Processing...")
                                            } else {
                                                Icon(imageVector = buttonIcon, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("$actionName Here")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }

        // Tap-outside Backdrop to dismiss FAB automatically
        if (isFabExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isFabExpanded = false
                    }
            )
        }
    }
    }
    }
    }
    }

    // Global Floating Bottom Feedback Card Popup - Visible on ALL sub-screens (DRIVE, RECENT, STARRED, BIN, UPLOADS)
    AnimatedVisibility(
        visible = !activeFeedback.isNullOrBlank(),
        enter = scaleIn(
            initialScale = 0.90f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        ) + slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(animationSpec = tween(180)),
        exit = scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(130)
        ) + slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(animationSpec = tween(130)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = if (uiState.isSelectionMode || activeAccount == null) 16.dp else 84.dp
            )
    ) {
        val message = activeFeedback.orEmpty()
        val isError = message.contains("fail", ignoreCase = true) || message.contains("error", ignoreCase = true) || message.contains("404") || message.contains("denied", ignoreCase = true) || message.contains("restricted", ignoreCase = true)
        val isSuccess = !isError && (message.contains("success", ignoreCase = true) || message.contains("created", ignoreCase = true) || message.contains("copied", ignoreCase = true) || message.contains("restored", ignoreCase = true) || message.contains("moved", ignoreCase = true) || message.contains("renamed", ignoreCase = true))

        val containerColor = when {
            isError -> MaterialTheme.colorScheme.errorContainer
            isSuccess -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.inverseSurface
        }
        val contentColor = when {
            isError -> MaterialTheme.colorScheme.onErrorContainer
            isSuccess -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.inverseOnSurface
        }
        val iconTint = when {
            isError -> MaterialTheme.colorScheme.error
            isSuccess -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.inversePrimary
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("main_feedback_popup")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            ) {
                val iconVector = when {
                    isError -> Icons.Default.Warning
                    isSuccess -> Icons.Default.CheckCircle
                    else -> Icons.Default.Info
                }

                Surface(
                    shape = CircleShape,
                    color = iconTint.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        explorerViewModel.clearMainFeedback()
                        explorerViewModel.clearMessages()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = contentColor.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
    }

    // Single File Clone Sheet with Nested Browsing, Folder Creation, Shared Drives/Starred & Live Quota Check
    uiState.selectedItemForClone?.let { item ->
        val resolvedSourceAccount = if (item.isFromLinkOrId && activeAccount?.isCloudflareWorker == true) {
            uiState.selectedCloneSourceAccount
                ?: allAccounts.firstOrNull { it.isGoogleAccount }
                ?: activeAccount
        } else {
            activeAccount
        }
        resolvedSourceAccount?.let { sourceAcc ->
            CloneDialog(
                sourceItem = item,
                sourceAccount = sourceAcc,
                allAccounts = allAccounts,
                availableFolders = clonerUiState.availableDestinationFolders,
                isLoadingFolders = clonerUiState.isLoadingFolders,
                isCreatingFolder = clonerUiState.isCreatingFolder,
                folderErrorMessage = clonerUiState.folderErrorMessage,
                onLoadFolders = { targetAccId, parentFolderId, tab, sharedDriveId, accEmail ->
                    clonerViewModel.loadDestinationFolders(
                        targetAccountId = targetAccId,
                        parentFolderId = parentFolderId,
                        tab = tab,
                        sharedDriveId = sharedDriveId,
                        accountEmail = accEmail
                    )
                },
                onCreateFolder = { targetAccId, folderName, parentFolderId, sharedDriveId ->
                    clonerViewModel.createDestinationFolder(
                        targetAccountId = targetAccId,
                        name = folderName,
                        parentFolderId = parentFolderId,
                        sharedDriveId = sharedDriveId
                    )
                },
                onCalculateSize = { items ->
                    explorerViewModel.calculateTotalSize(items)
                },
                getRemainingQuotaBytes = { accId -> clonerViewModel.getRemainingDailyQuotaBytes(accId) },
                getQuotaInfo = { accId -> clonerViewModel.getDailyQuotaInfo(accId) },
                onConfirmClone = { targetAccount, folderId, folderName, totalBytes ->
                    clonerViewModel.startServerSideClone(
                        sourceAccount = sourceAcc,
                        targetAccount = targetAccount,
                        sourceItem = item,
                        targetFolderId = folderId,
                        targetFolderName = folderName,
                        knownTotalBytes = totalBytes,
                        skipSourcePermissionGrant = item.isFromLinkOrId || sourceAcc.id == targetAccount.id
                    )
                    explorerViewModel.selectItemForClone(null)
                },
                onDismiss = { explorerViewModel.selectItemForClone(null) },
                onNavigateToAccounts = onNavigateToAccounts
            )
        }
    }

    // Multi-Selection Batch Clone Sheet with Nested Browsing, Folder Creation, Shared Drives/Starred & Live Quota Check
    if (showBatchCloneDialog) {
        val selectedItems = if (itemsForBatchClone.isNotEmpty()) itemsForBatchClone else explorerViewModel.getSelectedItems()
        activeAccount?.let { sourceAcc ->
            CloneBatchDialog(
                sourceItems = selectedItems,
                sourceAccount = sourceAcc,
                allAccounts = allAccounts,
                availableFolders = clonerUiState.availableDestinationFolders,
                isLoadingFolders = clonerUiState.isLoadingFolders,
                isCreatingFolder = clonerUiState.isCreatingFolder,
                folderErrorMessage = clonerUiState.folderErrorMessage,
                onLoadFolders = { targetAccId, parentFolderId, tab, sharedDriveId, accEmail ->
                    clonerViewModel.loadDestinationFolders(
                        targetAccountId = targetAccId,
                        parentFolderId = parentFolderId,
                        tab = tab,
                        sharedDriveId = sharedDriveId,
                        accountEmail = accEmail
                    )
                },
                onCreateFolder = { targetAccId, folderName, parentFolderId, sharedDriveId ->
                    clonerViewModel.createDestinationFolder(
                        targetAccountId = targetAccId,
                        name = folderName,
                        parentFolderId = parentFolderId,
                        sharedDriveId = sharedDriveId
                    )
                },
                onCalculateSize = { items ->
                    explorerViewModel.calculateTotalSize(items)
                },
                getRemainingQuotaBytes = { accId -> clonerViewModel.getRemainingDailyQuotaBytes(accId) },
                getQuotaInfo = { accId -> clonerViewModel.getDailyQuotaInfo(accId) },
                onConfirmClone = { targetAccount, folderId, folderName, totalBytes ->
                    clonerViewModel.startBatchClone(
                        sourceAccount = sourceAcc,
                        targetAccount = targetAccount,
                        items = selectedItems,
                        targetFolderId = folderId,
                        targetFolderName = folderName,
                        knownTotalBytes = totalBytes
                    )
                    explorerViewModel.clearSelection()
                    showBatchCloneDialog = false
                    itemsForBatchClone = emptyList()
                    explorerViewModel.loadRecentItems()
                    explorerViewModel.loadStarredItems()
                },
                onDismiss = {
                    showBatchCloneDialog = false
                    itemsForBatchClone = emptyList()
                },
                onNavigateToAccounts = onNavigateToAccounts
            )
        }
    }

    // Multi-Selection Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        val targetsToDelete = if (itemsToDelete.isNotEmpty()) itemsToDelete else explorerViewModel.getSelectedItems()
        val count = targetsToDelete.size
        AnimatedStudioDialog(
            onDismissRequest = {
                showDeleteConfirmDialog = false
                itemsToDelete = emptyList()
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Move to Trash?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to move $count selected item(s) to the trash in ${activeAccount?.email}?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        if (itemsToDelete.isNotEmpty()) {
                            explorerViewModel.deleteMultipleItems(itemsToDelete)
                            itemsToDelete = emptyList()
                        } else {
                            explorerViewModel.deleteSelected()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Move to Trash")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    showDeleteConfirmDialog = false
                    itemsToDelete = emptyList()
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Single item Delete Confirmation Dialog
    if (itemToTrash != null) {
        AnimatedStudioDialog(
            onDismissRequest = { itemToTrash = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Move to Trash?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to move '${itemToTrash!!.name}' to the trash?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        explorerViewModel.trashItem(itemToTrash!!)
                        itemToTrash = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Move to Trash")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { itemToTrash = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        NewFolderDialog(
            onConfirm = { name ->
                explorerViewModel.createFolder(name)
                showNewFolderDialog = false
            },
            onDismiss = { showNewFolderDialog = false }
        )
    }

    // Rename Dialog
    itemToRename?.let { item ->
        RenameDialog(
            currentName = item.name,
            onConfirm = { newName ->
                explorerViewModel.renameItem(item, newName)
                itemToRename = null
            },
            onDismiss = { itemToRename = null }
        )
    }

    // Share Modal Bottom Sheet
    itemForShare?.let { item ->
        ShareBottomSheet(
            item = item,
            driveRepository = explorerViewModel.driveRepository,
            onDismiss = { itemForShare = null },
            onOpenManageAccess = {
                itemForShare = null
                itemForManageAccess = item
            },
            onPermissionsUpdated = {
                explorerViewModel.refreshCurrentFolder()
            }
        )
    }

    // Manage Access Modal Bottom Sheet
    itemForManageAccess?.let { item ->
        ManageAccessBottomSheet(
            item = item,
            driveRepository = explorerViewModel.driveRepository,
            onDismiss = { itemForManageAccess = null },
            onPermissionsUpdated = {
                explorerViewModel.refreshCurrentFolder()
            }
        )
    }

    // File Information Modal Bottom Sheet
    if (showInfoBottomSheet && uiState.itemForInfo != null) {
        FileInfoBottomSheet(
            item = uiState.itemForInfo!!,
            permissions = uiState.itemInfoPermissions,
            activities = uiState.itemInfoActivities,
            isLoadingActivities = uiState.isLoadingActivities,
            onDismiss = { showInfoBottomSheet = false },
            onOpenViewer = if (!uiState.itemForInfo!!.isFolder) {
                { explorerViewModel.openFileViewer(uiState.itemForInfo!!) }
            } else null,
            onManageAccess = {
                val current = uiState.itemForInfo
                showInfoBottomSheet = false
                itemForManageAccess = current
            },
            onNavigateToFolder = { folderId, folderName ->
                showInfoBottomSheet = false
                onSubScreenChange(ExplorerSubScreen.DRIVE)
                explorerViewModel.navigateToFolder(folderId, folderName)
            },
            onOpenFileEntry = { fileId, fileName, mimeType ->
                showInfoBottomSheet = false
                explorerViewModel.openFileEntry(fileId, fileName, mimeType)
            }
        )
    }

    // Google Drive Account Switcher Dialog
    if (showAccountSwitcherDialog) {
        DriveAccountSwitcherDialog(
            activeAccount = activeAccount,
            allAccounts = allAccounts,
            onSelectAccount = { account ->
                explorerViewModel.switchActiveAccount(account.id)
            },
            onAddAccountClick = {
                showAccountSwitcherDialog = false
                onNavigateToAccounts()
            },
            onAddWorkerClick = onNavigateToAccounts,
            onManageAccountsClick = onNavigateToAccounts,
            onDismiss = { showAccountSwitcherDialog = false }
        )
    }

    if (showWorkerUnlockDialog && activeAccount?.isCloudflareWorker == true) {
        WorkerUnlockAdminKeyDialog(
            workerName = activeAccount?.displayName ?: "Cloudflare Worker",
            workerHost = activeAccount?.workerHostLabel.orEmpty(),
            onConfirm = { adminKey, nodeUser, nodePass ->
                showWorkerUnlockDialog = false
                explorerViewModel.unlockActiveWorker(
                    adminKey = adminKey,
                    nodeUsername = nodeUser,
                    nodePassword = nodePass
                )
            },
            onDismiss = { showWorkerUnlockDialog = false }
        )
    }

    val largeFiles by explorerViewModel.largeFiles.collectAsState()
    val isLoadingLargeFiles by explorerViewModel.isLoadingLargeFiles.collectAsState()

    if (showStorageManagementDialog) {
        StorageManagementBottomSheet(
            storageUsageBytes = uiState.storageUsageBytes,
            storageLimitBytes = uiState.storageLimitBytes,
            storageUsageInDriveBytes = uiState.storageUsageInDriveBytes,
            storageUsageInDriveTrashBytes = uiState.storageUsageInDriveTrashBytes,
            largeFiles = largeFiles,
            isLoadingLargeFiles = isLoadingLargeFiles,
            onLoadLargeFiles = { explorerViewModel.loadLargeFiles() },
            onDeleteFilesPermanently = { ids, callback ->
                explorerViewModel.deleteFilesPermanently(ids, callback)
            },
            onEmptyTrashClick = { explorerViewModel.emptyTrash() },
            onDismiss = { showStorageManagementDialog = false }
        )
    }

    // Clone from Google Drive Link or File/Folder ID Dialog
    if (showCloneFromLinkDialog) {
        CloneFromLinkDialog(
            onConfirm = { urlOrId ->
                showCloneFromLinkDialog = false
                Toast.makeText(context, "Searching Drive item...", Toast.LENGTH_SHORT).show()
                explorerViewModel.fetchItemFromLinkOrId(urlOrId) { result ->
                    if (result.isSuccess) {
                        val item = result.getOrNull()
                        if (item != null) {
                            explorerViewModel.selectItemForClone(item)
                        } else {
                            Toast.makeText(context, "Item not found", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val err = result.exceptionOrNull()?.message ?: "Could not find file/folder with this Link/ID"
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = { showCloneFromLinkDialog = false }
        )
    }

    // Storage Manage Dialog
    if (showStorageManageDialog) {
        StorageManageDialog(
            account = activeAccount,
            onDismiss = { showStorageManageDialog = false }
        )
    }

    // Theme Chooser Dialog
    if (showThemeChooserDialog) {
        ThemeChooserDialog(
            onDismiss = { showThemeChooserDialog = false }
        )
    }

    // Google Drive Destination Picker Dialog (Move, Copy, or Add to Shortcut)
    if (destinationPickerMode != null && (itemForDestinationPicker != null || itemsForDestinationPicker.isNotEmpty())) {
        val targets = if (itemsForDestinationPicker.isNotEmpty()) itemsForDestinationPicker else listOfNotNull(itemForDestinationPicker)
        GoogleDriveDestinationPickerDialog(
            mode = destinationPickerMode!!,
            targetItem = targets.firstOrNull(),
            targetItems = targets,
            currentLocationFolderId = uiState.currentFolderId,
            driveRepository = explorerViewModel.driveRepository,
            onConfirm = { targetFolderId, targetFolderName ->
                val mode = destinationPickerMode!!
                destinationPickerMode = null
                itemForDestinationPicker = null
                val batchItems = itemsForDestinationPicker
                itemsForDestinationPicker = emptyList()
                when (mode) {
                    DestinationPickerMode.MOVE -> {
                        if (batchItems.isNotEmpty()) {
                            explorerViewModel.moveMultipleItems(batchItems, targetFolderId, targetFolderName)
                        } else if (targets.isNotEmpty()) {
                            explorerViewModel.moveItemDirectly(targets.first(), targetFolderId, targetFolderName)
                        }
                    }
                    DestinationPickerMode.COPY -> {
                        if (targets.isNotEmpty()) {
                            explorerViewModel.copyItemDirectly(targets.first(), targetFolderId, targetFolderName)
                        }
                    }
                    DestinationPickerMode.ADD_SHORTCUT -> {
                        if (targets.isNotEmpty()) {
                            explorerViewModel.createShortcutDirectly(targets.first(), targetFolderId, targetFolderName)
                        }
                    }
                    DestinationPickerMode.UPLOAD -> {
                        val uris = pendingUrisForUploadDestination
                        pendingUrisForUploadDestination = emptyList()
                        if (uris.isNotEmpty()) {
                            explorerViewModel.enqueueUploads(uris, targetFolderId, targetFolderName)
                        } else {
                            preselectedUploadFolderInfo = Pair(targetFolderId, targetFolderName)
                            uploadToPreselectedFolderLauncher.launch("*/*")
                        }
                    }
                }
            },
            onDismiss = {
                destinationPickerMode = null
                itemForDestinationPicker = null
                itemsForDestinationPicker = emptyList()
                pendingUrisForUploadDestination = emptyList()
                preselectedUploadFolderInfo = null
            }
        )
    }

    if (itemForActionBottomSheet != null) {
        val item = itemForActionBottomSheet!!
        DriveItemActionsBottomSheet(
            item = item,
            onDismiss = { itemForActionBottomSheet = null },
            onClone = { explorerViewModel.selectItemForClone(item) },
            onRename = { itemToRename = item },
            onTrash = { itemToTrash = item },
            onMove = { 
                itemForDestinationPicker = item
                destinationPickerMode = DestinationPickerMode.MOVE
            },
            onCopy = { 
                itemForDestinationPicker = item
                destinationPickerMode = DestinationPickerMode.COPY
            },
            onShare = { itemForShare = item },
            onManageAccess = { itemForManageAccess = item },
            onInfo = { 
                itemForActionBottomSheet = null
                explorerViewModel.showItemInfo(item)
                showInfoBottomSheet = true 
            },
            onOpenViewer = { explorerViewModel.openFileViewer(item) },
            onToggleStar = { explorerViewModel.toggleStar(item) },
            onAddShortcut = { 
                itemForDestinationPicker = item
                destinationPickerMode = DestinationPickerMode.ADD_SHORTCUT
            }
        )
    }
}

@Composable
fun ActiveAccountHeader(
    activeAccount: DriveAccount?,
    accountCount: Int,
    onSwitchClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSwitchClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                shape = CircleShape,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (activeAccount != null) {
                        val initial = activeAccount.displayName.ifBlank { activeAccount.email }.take(1).uppercase()
                        Text(
                            text = if (initial.isNotBlank()) initial else "?",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "No account",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeAccount?.displayName ?: "No Account Connected",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activeAccount?.email ?: "Tap to switch or add accounts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "$accountCount Drives",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
internal fun ContextualSelectionBar(
    selectedCount: Int,
    isAllSelected: Boolean,
    canMoveSelected: Boolean,
    canCloneSelected: Boolean,
    canDeleteSelected: Boolean,
    canDownloadSelected: Boolean,
    selectedItems: List<DriveItem>,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onMoveClick: () -> Unit,
    onCloneClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studio = LocalStudioDesign.current
    Surface(
        color = studio.selectionBarColor,
        shape = RoundedCornerShape(studio.cardCornerRadius),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClearSelection) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear selection",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )

            // 1. Select All / Deselect All Toggle Icon
            IconButton(onClick = onToggleSelectAll) {
                Icon(
                    imageVector = if (isAllSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                    contentDescription = if (isAllSelected) "Deselect all" else "Select all",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // 2. Move Button
            IconButton(
                onClick = {
                    if (canMoveSelected) onMoveClick()
                    else Toast.makeText(context, "Cannot move: Permission not available for some selected items", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .alpha(if (canMoveSelected) 1f else 0.35f)
                    .testTag("btn_move_selected")
            ) {
                Icon(
                    imageVector = Icons.Default.DriveFileMove,
                    contentDescription = "Move selected",
                    tint = if (canMoveSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.38f)
                )
            }

            if (canDownloadSelected) {
                IconButton(
                    onClick = {
                        val app = context.applicationContext as com.animesh.anix.drive.AniXDriveApp
                        app.container.downloadManager.enqueueAllInBackground(selectedItems)
                        onClearSelection()
                    },
                    modifier = Modifier.testTag("btn_download_selected")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download selected",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 3. Clone Button
            IconButton(
                onClick = {
                    if (canCloneSelected) onCloneClick()
                    else Toast.makeText(context, "Cannot clone: Copy permission not available for some selected items", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .alpha(if (canCloneSelected) 1f else 0.35f)
                    .testTag("btn_clone_selected")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = "Clone selected",
                    tint = if (canCloneSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.38f)
                )
            }

            // 4. Delete Button
            IconButton(
                onClick = {
                    if (canDeleteSelected) onDeleteClick()
                    else Toast.makeText(context, "Cannot delete: You don't have permission to delete some selected items", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .alpha(if (canDeleteSelected) 1f else 0.35f)
                    .testTag("btn_delete_selected")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete selected",
                    tint = if (canDeleteSelected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.38f)
                )
            }
        }
    }
}

@Composable
internal fun DriveFileListOrGrid(
    items: List<DriveItem>,
    isGridView: Boolean,
    selectedItemIds: Set<String>,
    lastOpenedItemId: String? = null,
    isSelectionMode: Boolean,
    isSharedWithMeTab: Boolean,
    onItemClick: (DriveItem) -> Unit,
    showFullNames: Boolean = false,
    onLongClick: (DriveItem) -> Unit = {},
    onToggleSelect: (DriveItem) -> Unit = {},
    onManageAccessClick: (DriveItem) -> Unit = {},
    onShareClick: (DriveItem) -> Unit = {},
    onOpenViewerClick: (DriveItem) -> Unit = {},
    onCloneClick: (DriveItem) -> Unit = {},
    onRenameClick: (DriveItem) -> Unit = {},
    onTrashClick: (DriveItem) -> Unit = {},
    onMoveClick: (DriveItem) -> Unit = {},
    onCopyClick: (DriveItem) -> Unit = {},
    onInfoClick: (DriveItem) -> Unit = {},
    onToggleStarClick: (DriveItem) -> Unit = {},
    onAddShortcutClick: (DriveItem) -> Unit = {},
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { "${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}" }) { item ->
                DriveFileGridItem(
                    item = item,
                    isSelected = selectedItemIds.contains(item.id),
                    isLastOpened = item.id == lastOpenedItemId,
                    isSelectionMode = isSelectionMode,
                    isSharedWithMeTab = isSharedWithMeTab,
                    showFullNames = showFullNames,
                    onLongClick = { onLongClick(item) },
                    onToggleSelect = { onToggleSelect(item) },
                    onManageAccessClick = { onManageAccessClick(item) },
                    onShareClick = { onShareClick(item) },
                    onOpenViewerClick = { onOpenViewerClick(item) },
                    onClick = { onItemClick(item) },
                    onCloneClick = { onCloneClick(item) },
                    onRenameClick = { onRenameClick(item) },
                    onTrashClick = { onTrashClick(item) },
                    onMoveClick = { onMoveClick(item) },
                    onCopyClick = { onCopyClick(item) },
                    onInfoClick = { onInfoClick(item) },
                    onToggleStarClick = { onToggleStarClick(item) },
                    onAddShortcutClick = { onAddShortcutClick(item) }
                )
            }
            if (hasMore) {
                item(span = { GridItemSpan(2) }) {
                    WorkerLoadMoreFooter(
                        isLoadingMore = isLoadingMore,
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(items, key = { "${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}" }) { item ->
                DriveFileListItem(
                    item = item,
                    isSelected = selectedItemIds.contains(item.id),
                    isLastOpened = item.id == lastOpenedItemId,
                    isSelectionMode = isSelectionMode,
                    isSharedWithMeTab = isSharedWithMeTab,
                    showFullNames = showFullNames,
                    onManageAccessClick = { onManageAccessClick(item) },
                    onShareClick = { onShareClick(item) },
                    onLongClick = { onLongClick(item) },
                    onToggleSelect = { onToggleSelect(item) },
                    onOpenViewerClick = { onOpenViewerClick(item) },
                    onClick = { onItemClick(item) },
                    onCloneClick = { onCloneClick(item) },
                    onRenameClick = { onRenameClick(item) },
                    onTrashClick = { onTrashClick(item) },
                    onMoveClick = { onMoveClick(item) },
                    onCopyClick = { onCopyClick(item) },
                    onInfoClick = { onInfoClick(item) },
                    onToggleStarClick = { onToggleStarClick(item) },
                    onAddShortcutClick = { onAddShortcutClick(item) }
                )
            }
            if (hasMore) {
                item {
                    WorkerLoadMoreFooter(
                        isLoadingMore = isLoadingMore,
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkerLoadMoreFooter(
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp)
    ) {
        OutlinedButton(
            onClick = onLoadMore,
            enabled = !isLoadingMore,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_worker_load_more")
        ) {
            if (isLoadingMore) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Loading next page...")
            } else {
                Text("Load More Files")
            }
        }
    }
}

@Composable
internal fun WorkerNodeAndRootBar(
    account: DriveAccount,
    onSelectNode: (Int?) -> Unit,
    onSelectRoot: (String) -> Unit,
    onRescanNodes: () -> Unit
) {
    if (account.isAllWorkersMode) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("worker_node_root_bar"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = true,
                    onClick = {},
                    label = {
                        Text(
                            text = if (account.workerDiscoveredNodes.isNotEmpty()) {
                                "All Workers • ${account.workerDiscoveredNodes.size} Nodes"
                            } else {
                                "All Workers • Merged"
                            },
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chip_all_workers_merged_summary")
                )
            }
            item {
                IconButton(
                    onClick = onRescanNodes,
                    modifier = Modifier.testTag("btn_rescan_worker_nodes")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Rescan Worker nodes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        return
    }
    val rootOptions = remember(account.workerRootPrefix) {
        val base = listOf("/0:", "/1:", "/2:")
        if (account.workerRootPrefix !in base) base + account.workerRootPrefix else base
    }
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("worker_node_root_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!account.workerIsDirectBackend && account.workerDiscoveredNodes.isNotEmpty()) {
            item {
                FilterChip(
                    selected = account.workerSelectedNodeIndex == null,
                    onClick = { onSelectNode(null) },
                    label = {
                        Text(
                            text = if (account.workerDiscoveredNodes.size > 1) {
                                "All Nodes (${account.workerDiscoveredNodes.size})"
                            } else {
                                "All Nodes"
                            },
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chip_worker_node_all")
                )
            }
            items(account.workerDiscoveredNodes) { nodeIdx ->
                FilterChip(
                    selected = account.workerSelectedNodeIndex == nodeIdx,
                    onClick = { onSelectNode(nodeIdx) },
                    label = { Text("Node #$nodeIdx", maxLines = 1) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chip_worker_node_$nodeIdx")
                )
            }
        }

        items(rootOptions) { root ->
            FilterChip(
                selected = account.workerRootPrefix == root,
                onClick = { onSelectRoot(root) },
                label = { Text(root, maxLines = 1) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chip_explorer_root_${root.trim('/')}")
            )
        }

        if (!account.workerIsDirectBackend) {
            item {
                IconButton(
                    onClick = onRescanNodes,
                    modifier = Modifier.testTag("btn_rescan_worker_nodes")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Rescan Worker nodes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun WorkerAdminUnlockBanner(
    message: String,
    onUnlockClick: () -> Unit,
    onOpenAccountsClick: () -> Unit
) {
    val studio = LocalStudioDesign.current
    Card(
        shape = RoundedCornerShape(studio.cardCornerRadius + 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .testTag("worker_unlock_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Protected Worker Folder",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onUnlockClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_unlock_worker")
            ) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unlock Protected Access")
            }
            Spacer(modifier = Modifier.height(6.dp))
            androidx.compose.material3.TextButton(
                onClick = onOpenAccountsClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(imageVector = Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Domain Settings")
            }
        }
    }
}

@Composable
internal fun WorkerUnlockAdminKeyDialog(
    workerName: String,
    workerHost: String,
    onConfirm: (adminKey: String?, nodeUser: String?, nodePass: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var nodeUsername by remember { mutableStateOf("") }
    var nodePassword by remember { mutableStateOf("") }
    var showNodePass by remember { mutableStateOf(false) }
    var adminKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    val canSubmit = nodeUsername.isNotBlank() || nodePassword.isNotBlank() || adminKey.isNotBlank()

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Unlock $workerName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter node folder Username & Password (for backend restricted folders) and/or an Admin key for ${workerHost.ifBlank { workerName }}. Saved encrypted on this device and never included in shared links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nodeUsername,
                    onValueChange = { nodeUsername = it },
                    label = { Text("Node Username (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_unlock_node_user")
                )
                OutlinedTextField(
                    value = nodePassword,
                    onValueChange = { nodePassword = it },
                    label = { Text("Node Password (Optional)") },
                    singleLine = true,
                    visualTransformation = if (showNodePass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showNodePass = !showNodePass }) {
                            Icon(
                                imageVector = if (showNodePass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showNodePass) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_unlock_node_pass")
                )
                OutlinedTextField(
                    value = adminKey,
                    onValueChange = { adminKey = it },
                    label = { Text("Proxy Admin Key (Optional)") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showKey) "Hide Admin key" else "Show Admin key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_unlock_admin_key")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        adminKey.ifBlank { null },
                        nodeUsername.ifBlank { null },
                        nodePassword.ifBlank { null }
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_confirm_unlock_worker")
            ) {
                Text("Unlock & Reload")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}


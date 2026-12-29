package com.animesh.anix.drive

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.animesh.anix.drive.data.download.ApkInstaller
import com.animesh.anix.drive.data.download.DownloadFeedbackEvent
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTargetStorage
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.data.download.shouldRouteExternalOpenThroughDownloads
import com.animesh.anix.drive.domain.model.TaskStatus
import com.animesh.anix.drive.ui.accounts.AccountsScreen
import com.animesh.anix.drive.ui.accounts.AccountsViewModel
import com.animesh.anix.drive.ui.cloner.ClonerTasksScreen
import com.animesh.anix.drive.ui.cloner.ClonerViewModel
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.components.DownloadCardActions
import com.animesh.anix.drive.ui.components.GoogleDriveLeftDrawerContent
import com.animesh.anix.drive.ui.components.LocalActiveDownloadsMap
import com.animesh.anix.drive.ui.components.LocalCompletedDownloadsMap
import com.animesh.anix.drive.ui.components.LocalDownloadCardActions
import com.animesh.anix.drive.ui.components.LocalWorkerDomains
import com.animesh.anix.drive.ui.components.StorageManageDialog
import com.animesh.anix.drive.ui.components.StudioSnackbarHost
import com.animesh.anix.drive.ui.components.ThemeChooserDialog
import com.animesh.anix.drive.ui.explorer.ExplorerScreen
import com.animesh.anix.drive.ui.explorer.ExplorerSubScreen
import com.animesh.anix.drive.ui.explorer.ExplorerViewModel
import com.animesh.anix.drive.ui.explorer.LastOpenedMarkerStore
import com.animesh.anix.drive.ui.downloads.DownloadsScreen
import com.animesh.anix.drive.ui.player.VideoLaunchOrigin
import com.animesh.anix.drive.ui.player.VideoPlayerActivity
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.ui.viewer.FileViewerOverlay
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import com.animesh.anix.drive.data.local.entity.RecentSourceKind
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import com.animesh.anix.drive.data.repository.RecentHistoryRepository
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.CloneBatchDialog
import com.animesh.anix.drive.ui.components.ManageAccessBottomSheet
import com.animesh.anix.drive.ui.components.ShareBottomSheet
import com.animesh.anix.drive.ui.explorer.HistoryScreen
import com.animesh.anix.drive.ui.explorer.openRecentHistoryEntry
import com.animesh.anix.drive.ui.viewer.ViewerDocumentSource
import com.animesh.anix.drive.ui.viewer.ViewerSourceLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    EXPLORER,
    TRANSFERS,
    ACCOUNTS,
    DOWNLOADS,
    HISTORY
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_DOWNLOADS = "open_downloads"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.animesh.anix.drive.data.remote.InAppOAuthCoordinator.dispatchRedirectUri(intent?.dataString)

        setContent {
            MyApplicationTheme {
                val studio = LocalStudioDesign.current
                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    androidx.compose.runtime.SideEffect {
                        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !studio.isDark
                        controller.isAppearanceLightNavigationBars = !studio.isDark
                    }
                }
                val app = application as AniXDriveApp
                val container = app.container

                val accountsViewModel: AccountsViewModel = viewModel(
                    factory = AccountsViewModel.Factory(container.authRepository)
                )

                val lastOpenedMarkerStore = remember { LastOpenedMarkerStore(app) }
                val explorerUiPrefs = remember {
                    app.getSharedPreferences(ExplorerViewModel.PREFS_NAME, android.content.Context.MODE_PRIVATE)
                }
                val explorerViewModel: ExplorerViewModel = viewModel(
                    factory = ExplorerViewModel.Factory(
                        container.driveRepository,
                        container.authRepository,
                        container.uploadManager,
                        lastOpenedMarkerStore,
                        explorerUiPrefs,
                        container.recentHistoryRepository
                    )
                )

                val clonerViewModel: ClonerViewModel = viewModel(
                    factory = ClonerViewModel.Factory(
                        container.clonerRepository,
                        container.authRepository,
                        container.driveRepository,
                        container.dailyQuotaManager,
                        container
                    )
                )

                MainAppScreen(
                    accountsViewModel = accountsViewModel,
                    explorerViewModel = explorerViewModel,
                    clonerViewModel = clonerViewModel,
                    downloadManager = container.downloadManager,
                    uploadManager = container.uploadManager,
                    initialScreen = if (intent.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false)) {
                        AppScreen.DOWNLOADS
                    } else {
                        AppScreen.EXPLORER
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        com.animesh.anix.drive.data.remote.InAppOAuthCoordinator.dispatchRedirectUri(intent.dataString)
    }
}

@Composable
fun MainAppScreen(
    accountsViewModel: AccountsViewModel,
    explorerViewModel: ExplorerViewModel,
    clonerViewModel: ClonerViewModel,
    downloadManager: com.animesh.anix.drive.data.download.DownloadManager,
    uploadManager: com.animesh.anix.drive.data.upload.UploadManager? = null,
    initialScreen: AppScreen = AppScreen.EXPLORER
) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(initialScreen) }
    var currentSubScreen by remember { mutableStateOf(ExplorerSubScreen.DRIVE) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val activeAccount by explorerViewModel.activeAccount.collectAsState()
    val allAccounts by accountsViewModel.accounts.collectAsState()
    val clonerAccounts by clonerViewModel.accounts.collectAsState()
    val mergedAccounts = remember(allAccounts, clonerAccounts, activeAccount) {
        (allAccounts + clonerAccounts + listOfNotNull(activeAccount))
            .filter { !it.isAllWorkersMode }
            .distinctBy { it.id }
    }
    val clonerUiState by clonerViewModel.uiState.collectAsState()
    val unifiedRecentEntries by explorerViewModel.unifiedRecentEntries.collectAsState()
    var historyEntriesPendingSync by remember { mutableStateOf<List<RecentViewEntity>?>(null) }
    var historyShareItem by remember { mutableStateOf<DriveItem?>(null) }
    var historyManageAccessItem by remember { mutableStateOf<DriveItem?>(null) }
    val workerDomains = remember(allAccounts) {
        allAccounts.filter { it.isCloudflareWorker }
    }
    val explorerUiState by explorerViewModel.uiState.collectAsState()
    var showStorageManageDialog by remember { mutableStateOf(false) }
    var showThemeChooserDialog by remember { mutableStateOf(false) }

    val videoPlayerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val cloneItemId = result.data?.getStringExtra(VideoPlayerActivity.EXTRA_CLONE_ITEM_ID)
            if (!cloneItemId.isNullOrBlank()) {
                explorerViewModel.requestCloneById(cloneItemId)
            }
        }
    }

    val downloadTasks by downloadManager.tasks.collectAsState()
    val activeDownloadsMap = remember(downloadTasks) {
        downloadTasks
            .filter {
                it.status == DownloadStatus.DOWNLOADING ||
                    it.status == DownloadStatus.QUEUED ||
                    it.status == DownloadStatus.PAUSED
            }
            .associateBy { it.driveFileId }
    }
    val completedDownloadsMap by produceState<Map<String, DownloadTask>>(
        initialValue = emptyMap(),
        key1 = downloadTasks
    ) {
        value = withContext(Dispatchers.IO) {
            downloadTasks
                .asSequence()
                .filter {
                    it.status == DownloadStatus.COMPLETED &&
                        DownloadTargetStorage.targetExists(context, it.filePath)
                }
                .sortedByDescending { it.updatedAt }
                .distinctBy { it.driveFileId }
                .associateBy { it.driveFileId }
        }
    }
    val downloadCardActions = remember(downloadManager, coroutineScope) {
        DownloadCardActions(
            onPause = { id -> coroutineScope.launch { downloadManager.pause(id) } },
            onResume = { id -> coroutineScope.launch { downloadManager.resume(id) } },
            onCancelDelete = { id -> coroutineScope.launch { downloadManager.delete(id) } }
        )
    }

    LaunchedEffect(explorerUiState.videoPlaylistToPlay) {
        val request = explorerUiState.videoPlaylistToPlay ?: return@LaunchedEffect
        val downloadsSnapshot = downloadTasks
        explorerViewModel.consumeVideoPlaybackRequest()
        // Run resolution and activity launch in coroutineScope so clearing videoPlaylistToPlay
        // above cannot cancel the launch mid-flight (which caused intermittent dropped taps).
        coroutineScope.launch {
            val offlineResolvedEntries = if (downloadsSnapshot.none { it.status == DownloadStatus.COMPLETED }) {
                request.entries
            } else {
                withContext(Dispatchers.IO) {
                    val completedByDriveId = downloadsSnapshot
                        .asSequence()
                        .filter {
                            it.status == DownloadStatus.COMPLETED &&
                                DownloadTargetStorage.targetExists(context, it.filePath)
                        }
                        .sortedByDescending { it.updatedAt }
                        .distinctBy { it.driveFileId }
                        .associateBy { it.driveFileId }

                    request.entries.map { entry ->
                        val offlineTask = completedByDriveId[entry.targetOrSelfId] ?: completedByDriveId[entry.id]
                        val offlineUri = offlineTask?.let { task ->
                            runCatching { DownloadTargetStorage.toOpenableUri(context, task.filePath) }.getOrNull()
                        }
                        if (offlineUri != null) {
                            entry.copy(
                                localUriString = offlineUri.toString(),
                                isDriveItem = false,
                                launchOrigin = VideoLaunchOrigin.DOWNLOADS
                            )
                        } else {
                            entry
                        }
                    }
                }
            }
            VideoPlayerActivity.launch(
                context = context,
                entries = offlineResolvedEntries,
                startIndex = request.currentIndex,
                launcher = videoPlayerLauncher,
                skipRecentRecord = true
            )
        }
    }

    LaunchedEffect(downloadManager) {
        downloadManager.feedbackEvents.collect { event ->
            when (event) {
                is DownloadFeedbackEvent.Started -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "View",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        currentScreen = AppScreen.DOWNLOADS
                    }
                }
                is DownloadFeedbackEvent.Failed -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Long
                    )
                }
                is DownloadFeedbackEvent.ReadyToOpen -> {
                    val uri = runCatching {
                        DownloadTargetStorage.toOpenableUri(context, event.task.filePath)
                    }.getOrNull()
                    if (uri != null) {
                        if (event.isApkInstall) {
                            Toast.makeText(
                                context,
                                "${event.task.fileName} saved in Downloads. Open it from your phone's Files app.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            ApkInstaller.openExternalUri(
                                context = context,
                                uri = uri,
                                fileName = event.task.fileName,
                                mimeType = event.task.mimeType
                            )
                        }
                    }
                }
            }
        }
    }

    // Intercept back: if in BIN or RECENT, return to DRIVE!
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }
    BackHandler(enabled = currentScreen == AppScreen.EXPLORER && currentSubScreen != ExplorerSubScreen.DRIVE) {
        if (currentSubScreen == ExplorerSubScreen.SEARCH) {
            explorerViewModel.clearSearchAndRestoreHome()
        }
        currentSubScreen = ExplorerSubScreen.DRIVE
    }

    // Request notification permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* granted / denied handled gracefully */ }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val tasks by clonerViewModel.tasks.collectAsState()
    val activeRunningTransfers = remember(tasks) {
        tasks.count { it.status == TaskStatus.RUNNING }
    }

    val uploadTasks by explorerViewModel.uploadTasks.collectAsState()
    val activeUploadsCount = remember(uploadTasks) {
        uploadTasks.count { it.status == com.animesh.anix.drive.data.upload.UploadStatus.UPLOADING || it.status == com.animesh.anix.drive.data.upload.UploadStatus.QUEUED }
    }

    CompositionLocalProvider(
        LocalActiveDownloadsMap provides activeDownloadsMap,
        LocalCompletedDownloadsMap provides completedDownloadsMap,
        LocalDownloadCardActions provides downloadCardActions,
        LocalWorkerDomains provides workerDomains
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = explorerUiState.itemToView == null &&
                currentScreen == AppScreen.EXPLORER &&
                currentSubScreen == ExplorerSubScreen.DRIVE &&
                explorerUiState.breadcrumbs.size == 1,
        drawerContent = {
            GoogleDriveLeftDrawerContent(
                activeAccount = activeAccount,
                onRecentClick = {
                    currentScreen = AppScreen.EXPLORER
                    currentSubScreen = ExplorerSubScreen.RECENT
                    explorerViewModel.loadRecentItems()
                },
                onStarredClick = {
                    currentScreen = AppScreen.EXPLORER
                    currentSubScreen = ExplorerSubScreen.STARRED
                    explorerViewModel.loadStarredItems()
                },
                onUploadsClick = {
                    currentScreen = AppScreen.EXPLORER
                    currentSubScreen = ExplorerSubScreen.UPLOADS
                },
                activeUploadsCount = activeUploadsCount,
                onRecycleBinClick = {
                    currentScreen = AppScreen.EXPLORER
                    currentSubScreen = ExplorerSubScreen.BIN
                    explorerViewModel.loadTrashedItems()
                },
                onStorageManageClick = {
                    showStorageManageDialog = true
                },
                onThemeClick = {
                    showThemeChooserDialog = true
                },
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.systemBars,
            snackbarHost = { StudioSnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                // When in Bin or Recent screen, hide the bottom bar as in Google Drive!
                if (currentScreen != AppScreen.EXPLORER || currentSubScreen == ExplorerSubScreen.DRIVE) {
                    val studio = com.animesh.anix.drive.ui.theme.LocalStudioDesign.current
                    val isAmoledBar = studio.isDark && studio.isAmoled
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (isAmoledBar) {
                            androidx.compose.material3.HorizontalDivider(
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        NavigationBar(
                            containerColor = if (isAmoledBar) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (isAmoledBar) 0.dp else 4.dp,
                            modifier = Modifier.testTag("main_bottom_nav_bar")
                        ) {
                        NavigationBarItem(
                            selected = currentScreen == AppScreen.EXPLORER,
                            onClick = {
                                if (currentScreen == AppScreen.EXPLORER && currentSubScreen == ExplorerSubScreen.DRIVE) {
                                    explorerViewModel.navigateToBreadcrumb(0)
                                } else if (currentSubScreen == ExplorerSubScreen.SEARCH) {
                                    explorerViewModel.clearSearchAndRestoreHome()
                                }
                                currentScreen = AppScreen.EXPLORER
                                currentSubScreen = ExplorerSubScreen.DRIVE
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == AppScreen.EXPLORER) Icons.Filled.Folder else Icons.Outlined.Folder,
                                    contentDescription = "File Explorer",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = { Text("Explorer") },
                            modifier = Modifier.testTag("nav_explorer")
                        )

                        NavigationBarItem(
                            selected = currentScreen == AppScreen.TRANSFERS,
                            onClick = { currentScreen = AppScreen.TRANSFERS },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (activeRunningTransfers > 0) {
                                            Badge {
                                                Text("$activeRunningTransfers")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentScreen == AppScreen.TRANSFERS) Icons.Filled.CloudSync else Icons.Outlined.CloudSync,
                                        contentDescription = "Transfers & Clones",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            },
                            label = { Text("Transfers") },
                            modifier = Modifier.testTag("nav_transfers")
                        )

                        NavigationBarItem(
                            selected = currentScreen == AppScreen.ACCOUNTS,
                            onClick = { currentScreen = AppScreen.ACCOUNTS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == AppScreen.ACCOUNTS) Icons.Filled.ManageAccounts else Icons.Outlined.ManageAccounts,
                                    contentDescription = "Drive Accounts",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = { Text("Accounts") },
                            modifier = Modifier.testTag("nav_accounts")
                        )

                        NavigationBarItem(
                            selected = currentScreen == AppScreen.DOWNLOADS,
                            onClick = { currentScreen = AppScreen.DOWNLOADS },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == AppScreen.DOWNLOADS) Icons.Filled.Download else Icons.Outlined.Download,
                                    contentDescription = "Downloads",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = { Text("Downloads", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("nav_downloads")
                        )

                        NavigationBarItem(
                            selected = currentScreen == AppScreen.HISTORY,
                            onClick = { currentScreen = AppScreen.HISTORY },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == AppScreen.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                                    contentDescription = "History",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = { Text("History", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("nav_history")
                        )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if ((currentScreen == AppScreen.EXPLORER && currentSubScreen != ExplorerSubScreen.DRIVE) || currentScreen == AppScreen.HISTORY) 0.dp else innerPadding.calculateTopPadding(),
                        bottom = if (currentScreen == AppScreen.EXPLORER && currentSubScreen != ExplorerSubScreen.DRIVE) 0.dp else innerPadding.calculateBottomPadding()
                    )
            ) {
                when (currentScreen) {
                    AppScreen.EXPLORER -> {
                        ExplorerScreen(
                            explorerViewModel = explorerViewModel,
                            clonerViewModel = clonerViewModel,
                            onNavigateToAccounts = { currentScreen = AppScreen.ACCOUNTS },
                            onNavigateToTasks = { currentScreen = AppScreen.TRANSFERS },
                            currentSubScreen = currentSubScreen,
                            onSubScreenChange = { currentSubScreen = it },
                            onOpenDrawer = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppScreen.TRANSFERS -> {
                        ClonerTasksScreen(
                            viewModel = clonerViewModel,
                            onNavigateToAccounts = { currentScreen = AppScreen.ACCOUNTS }
                        )
                    }
                    AppScreen.ACCOUNTS -> {
                        AccountsScreen(
                            viewModel = accountsViewModel
                        )
                    }
                    AppScreen.DOWNLOADS -> {
                        DownloadsScreen(downloadManager = downloadManager)
                    }
                    AppScreen.HISTORY -> {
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
                            onRemoveEntries = { entries -> explorerViewModel.removeRecentEntries(entries.map { it.entryKey }) },
                            onClearAllHistory = { explorerViewModel.clearRecentHistory() },
                            onShareDriveItem = { item -> historyShareItem = item },
                            onCloneDriveItem = { item ->
                                val match = unifiedRecentEntries.firstOrNull {
                                    it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE && it.driveFileId == item.id
                                }
                                if (match != null) {
                                    historyEntriesPendingSync = listOf(match)
                                } else {
                                    explorerViewModel.selectItemForClone(item)
                                    currentScreen = AppScreen.EXPLORER
                                }
                            },
                            onSyncToDrive = { entries ->
                                if (entries.isNotEmpty()) {
                                    historyEntriesPendingSync = entries
                                }
                            },
                            showBackButton = false
                        )
                    }
                }
            }
        }
    }

        historyEntriesPendingSync?.let { pendingEntries ->
            val syncItems = remember(pendingEntries) { pendingEntries.map { it.toDriveItem() } }
            val syntheticSourceAccount = remember(pendingEntries, mergedAccounts, activeAccount) {
                val firstDriveAccId = pendingEntries.firstOrNull {
                    it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE
                }?.driveAccountId
                mergedAccounts.firstOrNull { it.id == firstDriveAccId }
                    ?: activeAccount?.takeIf { it.isGoogleAccount }
                    ?: DriveAccount(
                        id = "history_local_source",
                        email = if (pendingEntries.all { it.parsedSourceKind == RecentSourceKind.OFFLINE }) {
                            "Offline Device Storage"
                        } else {
                            "AniX Drive History"
                        },
                        displayName = "History Selection",
                        photoUrl = null,
                        isActive = false
                    )
            }
            val onlyNonDrive = pendingEntries.none { it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE }
            CloneBatchDialog(
                sourceItems = syncItems,
                sourceAccount = syntheticSourceAccount,
                allAccounts = mergedAccounts,
                availableFolders = clonerUiState.availableDestinationFolders,
                isLoadingFolders = clonerUiState.isLoadingFolders,
                isCreatingFolder = clonerUiState.isCreatingFolder,
                folderErrorMessage = clonerUiState.folderErrorMessage,
                onLoadFolders = { targetAccountId, parentFolderId, tab, sharedDriveId, accountEmail ->
                    clonerViewModel.loadDestinationFolders(
                        targetAccountId = targetAccountId,
                        parentFolderId = parentFolderId,
                        tab = tab,
                        sharedDriveId = sharedDriveId,
                        accountEmail = accountEmail
                    )
                },
                onCreateFolder = { targetAccountId, folderName, parentFolderId, sharedDriveId ->
                    clonerViewModel.createDestinationFolder(
                        targetAccountId = targetAccountId,
                        name = folderName,
                        parentFolderId = parentFolderId,
                        sharedDriveId = sharedDriveId
                    )
                },
                getRemainingQuotaBytes = { accId -> clonerViewModel.getRemainingDailyQuotaBytes(accId) },
                getQuotaInfo = { accId -> clonerViewModel.getDailyQuotaInfo(accId) },
                allowSameAccount = true,
                skipDailyQuotaCheck = onlyNonDrive,
                activeAccountId = activeAccount?.takeIf { !it.isAllWorkersMode }?.id,
                titleOverride = if (pendingEntries.size > 1) {
                    "Sync ${pendingEntries.size} Items to Drive"
                } else {
                    "Sync to Google Drive"
                },
                subtitleOverride = "Choose target Google Drive account & destination folder",
                confirmLabelOverride = if (pendingEntries.size > 1) {
                    "Sync ${pendingEntries.size} Here"
                } else {
                    "Sync Here"
                },
                onConfirmClone = { targetAccount, folderId, folderName, _ ->
                    historyEntriesPendingSync = null
                    coroutineScope.launch {
                        val localOrWorkerUris = mutableListOf<android.net.Uri>()
                        var unavailableCount = 0
                        withContext(Dispatchers.IO) {
                            pendingEntries.forEach { entry ->
                                when (entry.parsedSourceKind) {
                                    RecentSourceKind.OFFLINE -> {
                                        val resolved = RecentHistoryRepository.resolveOpenableLocalSource(context, entry)
                                        if (resolved != null) localOrWorkerUris += resolved.first else unavailableCount++
                                    }
                                    RecentSourceKind.WORKER_NODE -> {
                                        val cached = ViewerSourceLoader.loadToCacheFile(
                                            context = context,
                                            source = ViewerDocumentSource.DriveSource(entry.toDriveItem()),
                                            driveRepository = explorerViewModel.driveRepository
                                        ).getOrNull()
                                        val uri = cached?.takeIf { it.exists() }?.let { file ->
                                            runCatching {
                                                FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                            }.getOrNull()
                                        }
                                        if (uri != null) localOrWorkerUris += uri else unavailableCount++
                                    }
                                    RecentSourceKind.GOOGLE_DRIVE -> Unit
                                }
                            }
                        }
                        if (localOrWorkerUris.isNotEmpty() && uploadManager != null) {
                            uploadManager.enqueueUploads(
                                uris = localOrWorkerUris,
                                targetFolderId = folderId,
                                targetFolderName = folderName,
                                targetAccountId = targetAccount.id,
                                targetAccountEmail = targetAccount.email
                            )
                        }

                        val driveEntries = pendingEntries.filter { it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE }
                        driveEntries.groupBy { it.driveAccountId }.forEach { (srcAccId, group) ->
                            val srcAcc = allAccounts.firstOrNull { it.id == srcAccId }
                                ?: activeAccount?.takeIf { it.isGoogleAccount }
                                ?: targetAccount
                            clonerViewModel.startBatchClone(
                                sourceAccount = srcAcc,
                                targetAccount = targetAccount,
                                items = group.map { it.toDriveItem() },
                                targetFolderId = folderId,
                                targetFolderName = folderName
                            )
                        }

                        val queuedCount = localOrWorkerUris.size + driveEntries.size
                        val feedback = buildString {
                            if (queuedCount > 0) {
                                append("Syncing $queuedCount item(s) to ${targetAccount.email} / $folderName")
                            }
                            if (unavailableCount > 0) {
                                if (isNotEmpty()) append(" • ")
                                append("$unavailableCount offline file(s) unavailable")
                            }
                        }
                        if (feedback.isNotEmpty()) {
                            Toast.makeText(context, feedback, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onDismiss = { historyEntriesPendingSync = null },
                onNavigateToAccounts = {
                    historyEntriesPendingSync = null
                    currentScreen = AppScreen.ACCOUNTS
                }
            )
        }

        historyShareItem?.let { item ->
            ShareBottomSheet(
                item = item,
                driveRepository = explorerViewModel.driveRepository,
                onDismiss = { historyShareItem = null },
                onOpenManageAccess = {
                    historyShareItem = null
                    historyManageAccessItem = item
                }
            )
        }

        historyManageAccessItem?.let { item ->
            ManageAccessBottomSheet(
                item = item,
                driveRepository = explorerViewModel.driveRepository,
                onDismiss = { historyManageAccessItem = null }
            )
        }

        if (showStorageManageDialog) {
            StorageManageDialog(
                account = activeAccount,
                onDismiss = { showStorageManageDialog = false }
            )
        }

        if (showThemeChooserDialog) {
            ThemeChooserDialog(
                onDismiss = { showThemeChooserDialog = false }
            )
        }

        var lastPresentedViewerItem by remember { mutableStateOf<com.animesh.anix.drive.domain.model.DriveItem?>(null) }
        val activeViewerItem = explorerUiState.itemToView
        if (activeViewerItem != null) {
            lastPresentedViewerItem = activeViewerItem
        }

        AnimatedVisibility(
            visible = activeViewerItem != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
                targetOffsetY = { it }
            ) + fadeOut(animationSpec = tween(durationMillis = 180))
        ) {
            lastPresentedViewerItem?.let { fileItem ->
                FileViewerOverlay(
                    item = fileItem,
                    driveRepository = explorerViewModel.driveRepository,
                    onDismiss = { explorerViewModel.closeFileViewer() },
                    onCloneClick = { explorerViewModel.selectItemForClone(it) }
                )
            }
        }

        val apkItem = explorerUiState.pendingApkInstallItem
        if (apkItem != null) {
            var isPreparingSmallApk by remember(apkItem.id) { mutableStateOf(false) }
            val studio = LocalStudioDesign.current
            val usesDownloadsManager = shouldRouteExternalOpenThroughDownloads(apkItem.size)
            val completedApkTask = completedDownloadsMap[apkItem.targetOrSelfId]
                ?: completedDownloadsMap[apkItem.id]
            val offlineApkUri = remember(completedApkTask?.filePath) {
                completedApkTask?.let { task ->
                    runCatching { DownloadTargetStorage.toOpenableUri(context, task.filePath) }.getOrNull()
                }
            }
            val isOfflineReady = offlineApkUri != null
            AnimatedStudioDialog(
                onDismissRequest = {
                    if (!isPreparingSmallApk) explorerViewModel.dismissApkInstallPrompt()
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = studio.iconContainerShape,
                            color = studio.apkColor.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Android,
                                    contentDescription = null,
                                    tint = studio.apkColor,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isOfflineReady) "APK Ready in Downloads" else "Download APK to Device?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = apkItem.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (apkItem.formattedSize.isNotBlank()) {
                            Text(
                                text = "Package size: ${apkItem.formattedSize}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = when {
                                isOfflineReady -> "Already saved in Downloads. Share the file or open it from your device's Files app."
                                else -> "Download this APK into your Downloads folder so you can access or open it from your device's Files app."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isPreparingSmallApk) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Downloading APK...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isPreparingSmallApk && (isOfflineReady || apkItem.canDownload),
                        onClick = {
                            if (offlineApkUri != null) {
                                explorerViewModel.dismissApkInstallPrompt()
                                ApkInstaller.shareFile(context, offlineApkUri, apkItem.name)
                            } else {
                                downloadManager.enqueueInBackground(apkItem)
                                explorerViewModel.dismissApkInstallPrompt()
                            }
                        },
                        modifier = Modifier.testTag("confirm_install_apk_button")
                    ) {
                        Text(if (isOfflineReady) "Share APK" else "Download APK")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            enabled = !isPreparingSmallApk,
                            onClick = { explorerViewModel.dismissApkInstallPrompt() }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
    }
}

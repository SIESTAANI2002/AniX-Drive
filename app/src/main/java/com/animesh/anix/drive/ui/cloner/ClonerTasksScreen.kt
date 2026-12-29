package com.animesh.anix.drive.ui.cloner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.components.CloneDialog
import com.animesh.anix.drive.ui.components.CloneLogsDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animesh.anix.drive.data.util.DailyQuotaInfo
import com.animesh.anix.drive.domain.model.CloneTask
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.TaskStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClonerTasksScreen(
    viewModel: ClonerViewModel,
    onNavigateToAccounts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.tasks.collectAsState()
    val dailyQuota by viewModel.dailyQuota.collectAsState()
    val activeAccount by viewModel.activeAccount.collectAsState()
    val allAccounts by viewModel.accounts.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val googleAccounts = remember(allAccounts) { allAccounts.filter { it.isGoogleAccount } }
    val isWorkerActive = activeAccount?.isCloudflareWorker == true

    var taskToRevertDelete by remember { mutableStateOf<CloneTask?>(null) }
    var taskToShowFailedFiles by remember { mutableStateOf<CloneTask?>(null) }
    var taskToShowLogs by remember { mutableStateOf<CloneTask?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showQuickClonePopup by remember { mutableStateOf(false) }
    var quickCloneLinkInput by remember { mutableStateOf("") }

    LaunchedEffect(uiState.resolvedQuickCloneItem) {
        if (uiState.resolvedQuickCloneItem != null) {
            showQuickClonePopup = false
        }
    }

    if (showQuickClonePopup) {
        WorkerQuickClonePopupDialog(
            linkInput = quickCloneLinkInput,
            onLinkInputChange = {
                quickCloneLinkInput = it
                if (uiState.quickCloneErrorMessage != null) {
                    viewModel.clearQuickCloneError()
                }
            },
            isResolving = uiState.isResolvingQuickLink,
            errorMessage = uiState.quickCloneErrorMessage,
            googleAccountCount = googleAccounts.size,
            onResolveClick = { viewModel.resolveDriveLinkForQuickClone(quickCloneLinkInput) },
            onNavigateToAccounts = {
                showQuickClonePopup = false
                onNavigateToAccounts()
            },
            onDismiss = {
                showQuickClonePopup = false
                viewModel.clearQuickCloneError()
            }
        )
    }

    uiState.resolvedQuickCloneItem?.let { resolvedItem ->
        val sourceAcc = uiState.resolvedQuickCloneSourceAccount ?: googleAccounts.firstOrNull() ?: activeAccount
        if (sourceAcc != null) {
            CloneDialog(
                sourceItem = resolvedItem,
                sourceAccount = sourceAcc,
                allAccounts = allAccounts,
                availableFolders = uiState.availableDestinationFolders,
                isLoadingFolders = uiState.isLoadingFolders,
                isCreatingFolder = uiState.isCreatingFolder,
                folderErrorMessage = uiState.folderErrorMessage,
                onLoadFolders = { targetAccId, parentFolderId, tab, sharedDriveId, accEmail ->
                    viewModel.loadDestinationFolders(
                        targetAccountId = targetAccId,
                        parentFolderId = parentFolderId,
                        tab = tab,
                        sharedDriveId = sharedDriveId,
                        accountEmail = accEmail
                    )
                },
                onCreateFolder = { targetAccId, folderName, parentFolderId, sharedDriveId ->
                    viewModel.createDestinationFolder(
                        targetAccountId = targetAccId,
                        name = folderName,
                        parentFolderId = parentFolderId,
                        sharedDriveId = sharedDriveId
                    )
                },
                onCalculateSize = { items ->
                    viewModel.calculateQuickCloneItemSize(items)
                },
                getRemainingQuotaBytes = { accId -> viewModel.getRemainingDailyQuotaBytes(accId) },
                getQuotaInfo = { accId -> viewModel.getDailyQuotaInfo(accId) },
                onConfirmClone = { targetAccount, folderId, folderName, totalBytes ->
                    viewModel.startServerSideClone(
                        sourceAccount = sourceAcc,
                        targetAccount = targetAccount,
                        sourceItem = resolvedItem,
                        targetFolderId = folderId,
                        targetFolderName = folderName,
                        knownTotalBytes = totalBytes,
                        skipSourcePermissionGrant = true
                    )
                    viewModel.clearQuickCloneItem()
                    quickCloneLinkInput = ""
                },
                onDismiss = { viewModel.clearQuickCloneItem() },
                onNavigateToAccounts = {
                    viewModel.clearQuickCloneItem()
                    onNavigateToAccounts()
                }
            )
        }
    }

    if (showSettingsSheet) {
        CloneLimitSettingsSheet(
            dailyQuota = dailyQuota,
            activeAccountEmail = activeAccount?.email,
            onSaveLimit = { unlimited, customGb ->
                viewModel.updateDailyCloneLimit(unlimited = unlimited, customGb = customGb)
                showSettingsSheet = false
            },
            onResetToday = {
                viewModel.resetTodayDailyQuota()
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    // Real-Time Cloning Logs Dialog (Logcat Style)
    taskToShowLogs?.let { task ->
        CloneLogsDialog(
            task = task,
            onDismissRequest = { taskToShowLogs = null }
        )
    }

    // Failed Files Detail Dialog
    taskToShowFailedFiles?.let { task ->
        val failedFiles = task.failedFiles
        AnimatedStudioDialog(
            onDismissRequest = { taskToShowFailedFiles = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Failed Files (${failedFiles.size})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "The following files could not be cloned to Drive B:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        failedFiles.forEach { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "📁 Folder: ${item.folderPath}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.size > 0L) {
                                        Text(
                                            text = "Size: ${formatBytes(item.size)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.errorMessage.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Reason: ${item.errorMessage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { taskToShowFailedFiles = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Requirement 5: Cancel & Permanent Delete Dialog
    taskToRevertDelete?.let { task ->
        AnimatedStudioDialog(
            onDismissRequest = { taskToRevertDelete = null },
            title = {
                Text(text = "Delete from Drive B?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Are you sure? This will permanently delete the partially cloned files from your Google Drive (${task.targetAccountEmail}).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTaskAndRevertDrive(task.id)
                        taskToRevertDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete from Drive B")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { taskToRevertDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val activeTasks = tasks.filter { it.status == TaskStatus.RUNNING || it.status == TaskStatus.PENDING }
    val completedTasks = tasks.filter { it.status == TaskStatus.COMPLETED || it.status == TaskStatus.FAILED || it.status == TaskStatus.CANCELLED }
    
    // Auto-open Completed tab if no active tasks are present when opening the screen
    val initialPage = if (activeTasks.isEmpty() && completedTasks.isNotEmpty()) 1 else 0
    val pagerState = rememberPagerState(
        pageCount = { 2 },
        initialPage = initialPage
    )

    // Sync tabs to pager
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        // Pager logic synced properly
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transfers",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real-time server-side drive copies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pagerState.currentPage == 1 && completedTasks.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { viewModel.clearCompleted() },
                            modifier = Modifier.testTag("btn_clear_completed")
                        ) {
                            Icon(imageVector = Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("btn_transfer_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Transfer & Clone Limit Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tabs for Active / Completed
            val coroutineScope = rememberCoroutineScope()
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    text = { Text("Active (${activeTasks.size})", fontWeight = if (pagerState.currentPage == 0) FontWeight.Bold else FontWeight.Medium) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    text = { Text("Completed (${completedTasks.size})", fontWeight = if (pagerState.currentPage == 1) FontWeight.Bold else FontWeight.Medium) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Worker Active: Quick Clone Drive Link Card | Google Drive Active: Daily Clone Quota Card
            if (isWorkerActive) {
                WorkerQuickCloneCard(
                    googleAccountCount = googleAccounts.size,
                    onOpenPopupClick = { showQuickClonePopup = true }
                )
            } else {
                DailyQuotaCard(dailyQuota = dailyQuota, activeAccountEmail = activeAccount?.email)
            }

            val feedbackText = uiState.errorMessage ?: uiState.statusMessage
            if (!feedbackText.isNullOrBlank()) {
                val isErrorBanner = uiState.errorMessage != null
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = if (isErrorBanner) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = feedbackText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isErrorBanner) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { viewModel.clearMessages() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss message",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageTasks = if (page == 0) activeTasks else completedTasks

                if (pageTasks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                                        imageVector = if (page == 0) Icons.Default.CloudSync else Icons.Default.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (page == 0) "No Active Transfers" else "No Completed Transfers",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (page == 0) "To clone a file or folder from Drive A to Drive B, go to the File Explorer, tap the three dots or long press on any item, and select 'Clone to Another Drive'." else "Completed, failed, and cancelled transfers will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pageTasks, key = { it.id }) { task ->
                            TransferTaskCard(
                                task = task,
                                onRetry = { viewModel.retryTask(task) },
                                onCancel = { viewModel.cancelTask(task.id) },
                                onDelete = {
                                    if (task.status == TaskStatus.CANCELLED) {
                                        taskToRevertDelete = task
                                    } else {
                                        viewModel.deleteTask(task.id)
                                    }
                                },
                                onShowFailedFiles = { taskToShowFailedFiles = task },
                                onShowLogs = { taskToShowLogs = task }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerQuickCloneCard(
    googleAccountCount: Int,
    onOpenPopupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_worker_quick_clone"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Quick Clone Drive Link",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (googleAccountCount > 0) {
                                "Paste a Google Drive link to clone into $googleAccountCount logged-in Drive account(s)"
                            } else {
                                "Sign in to a Google Drive account to clone shared Drive links"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenPopupClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_quick_clone_popup")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paste Link", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun WorkerQuickClonePopupDialog(
    linkInput: String,
    onLinkInputChange: (String) -> Unit,
    isResolving: Boolean,
    errorMessage: String?,
    googleAccountCount: Int,
    onResolveClick: () -> Unit,
    onNavigateToAccounts: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Clone Drive Link",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_worker_quick_clone"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste any Google Drive file/folder URL or ID. After fetching info, choose which logged-in Google Drive account and folder to clone into.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = onLinkInputChange,
                    label = { Text("Google Drive link or ID") },
                    placeholder = { Text("https://drive.google.com/drive/folders/...") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipText = clipboardManager.getText()?.text.orEmpty()
                                if (clipText.isNotBlank()) {
                                    onLinkInputChange(clipText)
                                }
                            },
                            modifier = Modifier.testTag("btn_paste_clipboard_link")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste from clipboard",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quick_clone_link")
                )

                if (googleAccountCount <= 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Connect a Google Drive account first.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onNavigateToAccounts,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Accounts")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "$googleAccountCount Google Drive account(s) available for destination.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("text_quick_clone_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResolveClick,
                enabled = !isResolving && linkInput.isNotBlank() && googleAccountCount > 0,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_fetch_quick_clone")
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isResolving) "Fetching..." else "Fetch & Clone")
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

@Composable
fun DailyQuotaCard(dailyQuota: DailyQuotaInfo, activeAccountEmail: String?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_daily_quota"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Daily Clone Quota",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val emailLabel = activeAccountEmail ?: dailyQuota.accountEmail ?: "Active Account"
                        Text(
                            text = emailLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = when {
                        dailyQuota.isUnlimited -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        dailyQuota.usedPercent > 0.85f -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (dailyQuota.isUnlimited) "Unlimited" else "${(dailyQuota.usedPercent * 100).toInt()}% Used",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!dailyQuota.isUnlimited && dailyQuota.usedPercent > 0.85f) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!dailyQuota.isUnlimited) {
                LinearProgressIndicator(
                    progress = { dailyQuota.usedPercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (dailyQuota.usedPercent > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (dailyQuota.isUnlimited) {
                        "${dailyQuota.formattedUsed} cloned today"
                    } else {
                        "${dailyQuota.formattedUsed} / ${dailyQuota.formattedLimit} Used"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (dailyQuota.isUnlimited) "No daily cap" else "${dailyQuota.formattedRemaining} remaining today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CloneLimitSettingsSheet(
    dailyQuota: DailyQuotaInfo,
    activeAccountEmail: String?,
    onSaveLimit: (unlimited: Boolean, customGb: Long?) -> Unit,
    onResetToday: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isUnlimited by remember(dailyQuota.limitBytes) { mutableStateOf(dailyQuota.isUnlimited) }
    var customGbInput by remember(dailyQuota.limitBytes) {
        mutableStateOf((dailyQuota.limitGb ?: 750L).toString())
    }
    val parsedGb = customGbInput.trim().toLongOrNull()
    val isValidCustom = isUnlimited || (parsedGb != null && parsedGb in 1L..100_000L)
    val presetGbs = listOf(100L, 250L, 500L, 750L, 1024L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("clone_limit_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Clone Limit Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Configure daily server-side copy quota",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Settings"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Unlimited Daily Clone Toggle Card
            Surface(
                color = if (isUnlimited) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isUnlimited) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isUnlimited = !isUnlimited }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AllInclusive,
                            contentDescription = null,
                            tint = if (isUnlimited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Unlimited Daily Clone",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Remove the local 750 GB daily cap enforcement",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isUnlimited,
                        onCheckedChange = { isUnlimited = it },
                        modifier = Modifier.testTag("switch_unlimited_clone_limit")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom Daily Limit Presets & Input
            Text(
                text = "Custom Daily Limit (GB)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                presetGbs.forEach { preset ->
                    val selected = !isUnlimited && parsedGb == preset
                    val label = if (preset == 1024L) "1 TB" else "$preset GB"
                    FilterChip(
                        selected = selected,
                        enabled = !isUnlimited,
                        onClick = {
                            isUnlimited = false
                            customGbInput = preset.toString()
                        },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("chip_limit_${preset}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = customGbInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(6)
                    customGbInput = filtered
                },
                enabled = !isUnlimited,
                label = { Text("Daily limit in GB") },
                suffix = { Text("GB") },
                singleLine = true,
                isError = !isUnlimited && !isValidCustom,
                supportingText = {
                    val hint = when {
                        isUnlimited -> "Unlimited mode enabled — custom cap is paused"
                        !isValidCustom -> "Enter a valid number between 1 and 100,000 GB"
                        else -> "Effective cap: ${DailyQuotaInfo.formatBytes((parsedGb ?: 750L) * DailyQuotaInfo.BYTES_PER_GB)} per day"
                    }
                    Text(hint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_custom_clone_limit_gb")
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            // Today's counter reset card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Used Today (${activeAccountEmail ?: dailyQuota.accountEmail ?: "Active"})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${dailyQuota.formattedUsed} tracked locally today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onResetToday,
                    modifier = Modifier.testTag("btn_reset_today_quota")
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Counter")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSaveLimit(isUnlimited, parsedGb) },
                    enabled = isValidCustom,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("btn_save_clone_limit")
                ) {
                    Text(if (isUnlimited) "Save Unlimited" else "Save ${parsedGb ?: 750} GB")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun TransferTaskCard(
    task: CloneTask,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onShowFailedFiles: () -> Unit = {},
    onShowLogs: () -> Unit = {}
) {
    val displayProgress = if (task.status == TaskStatus.COMPLETED) 1f else (task.progressPercent / 100f).coerceIn(0f, 1f)
    val displayPercent = if (task.status == TaskStatus.COMPLETED) 100 else task.progressPercent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_card_${task.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (task.isFolder) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.sourceFileName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Destination: ${task.targetFolderName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                StatusBadge(status = task.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cross-Account Direction Badge: Drive A -> Drive B
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = task.sourceAccountEmail.substringBefore("@"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "to",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = task.targetAccountEmail.substringBefore("@"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar and Step Details (Requirement 3: Separate "Action" and "File Name" in UI)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.currentAction.isNotBlank()) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when (task.currentAction.lowercase()) {
                                "cloning" -> MaterialTheme.colorScheme.primaryContainer
                                "skipping" -> MaterialTheme.colorScheme.tertiaryContainer
                                "completed" -> Color(0xFFE8F5E9)
                                "failed" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = task.currentAction.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (task.currentAction.lowercase()) {
                                    "cloning" -> MaterialTheme.colorScheme.onPrimaryContainer
                                    "skipping" -> MaterialTheme.colorScheme.onTertiaryContainer
                                    "completed" -> Color(0xFF2E7D32)
                                    "failed" -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = task.currentFile.ifBlank { task.currentStepMessage },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = task.currentStepMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$displayPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when (task.status) {
                        TaskStatus.COMPLETED -> Color(0xFF2E7D32)
                        TaskStatus.FAILED -> MaterialTheme.colorScheme.error
                        TaskStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { displayProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = when (task.status) {
                    TaskStatus.COMPLETED -> Color(0xFF34A853)
                    TaskStatus.FAILED -> MaterialTheme.colorScheme.error
                    TaskStatus.CANCELLED -> MaterialTheme.colorScheme.outline
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Live Speed, Total Size & ETA info row (Requirement 4: Show Total Time Taken upon completion)
            val showStats = task.totalBytes > 0L || task.transferSpeed.isNotBlank() || task.status == TaskStatus.RUNNING || task.status == TaskStatus.COMPLETED
            if (showStats) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Size display
                    if (task.totalBytes > 0L) {
                        val sizeText = if (task.status == TaskStatus.COMPLETED) {
                            "Total Size: ${formatBytes(task.totalBytes)}"
                        } else if (task.copiedBytes > 0L) {
                            "${formatBytes(task.copiedBytes)} / ${formatBytes(task.totalBytes)}"
                        } else {
                            "Total Size: ${formatBytes(task.totalBytes)}"
                        }
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (task.isFolder) "Folder transfer" else "File transfer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Requirement 4: When COMPLETED, display "Time taken: 03m 45s" instead of ETA
                    if (task.status == TaskStatus.COMPLETED) {
                        val timeTakenText = if (task.completedAt != null && task.completedAt > task.createdAt) {
                            val durationMs = task.completedAt - task.createdAt
                            val totalSec = durationMs / 1000
                            val mins = totalSec / 60
                            val secs = totalSec % 60
                            val hrs = mins / 60
                            if (hrs > 0) {
                                String.format(Locale.US, "Time taken: %02dh %02dm %02ds", hrs, mins % 60, secs)
                            } else {
                                String.format(Locale.US, "Time taken: %02dm %02ds", mins, secs)
                            }
                        } else if (task.etaFormatted.isNotBlank() && task.etaFormatted.startsWith("Time taken")) {
                            task.etaFormatted
                        } else {
                            "Time taken: < 1s"
                        }

                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = timeTakenText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    } else {
                        // Live Transfer Speed & ETA badge: "Speed: 45 MB/s | ETA: 05:20"
                        val displaySpeed = when {
                            task.transferSpeed.isNotBlank() -> task.transferSpeed
                            task.status == TaskStatus.RUNNING -> "Calculating..."
                            else -> ""
                        }

                        if (displaySpeed.isNotBlank()) {
                            val speedFormatted = if (displaySpeed.startsWith("Speed:")) displaySpeed else "Speed: $displaySpeed"
                            val speedAndEtaText = if (task.etaFormatted.isNotBlank() && task.status == TaskStatus.RUNNING && task.etaFormatted != "--") {
                                "$speedFormatted | ETA: ${task.etaFormatted}"
                            } else {
                                speedFormatted
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = speedAndEtaText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Failed Files Details Banner (if any files failed during this clone)
            val failedFiles = task.failedFiles
            if (failedFiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onShowFailedFiles() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${failedFiles.size} file(s) failed in this clone",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "View Files →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Error info if failed
            task.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Error: $error",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Timestamp and Actions (Cancel, Retry, Delete, View Failed Files)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val formattedTime = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(task.createdAt))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Real-Time Logcat-style Logs button
                    OutlinedButton(
                        onClick = onShowLogs,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("btn_logs_${task.id}")
                    ) {
                        Icon(imageVector = Icons.Default.Terminal, contentDescription = "Logs", modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Logs", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))

                    if (task.failedFiles.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onShowFailedFiles,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = "View Failed", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View Failed", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // Requirement 3: Cancel Task button for RUNNING or PENDING tasks
                    if (task.status == TaskStatus.RUNNING || task.status == TaskStatus.PENDING) {
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(28.dp)
                                .testTag("btn_cancel_${task.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    if (task.status == TaskStatus.FAILED || task.status == TaskStatus.CANCELLED) {
                        IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Retry", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (task.status != TaskStatus.RUNNING) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: TaskStatus) {
    val (label, bg, fg) = when (status) {
        TaskStatus.RUNNING -> Triple("CLONING", MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), MaterialTheme.colorScheme.primary)
        TaskStatus.COMPLETED -> Triple("COPIED (100%)", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        TaskStatus.FAILED -> Triple("FAILED", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        TaskStatus.CANCELLED -> Triple("CANCELLED", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        TaskStatus.PENDING -> Triple("QUEUED", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status == TaskStatus.RUNNING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = fg
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return String.format(Locale.US, "%.1f %s", value, units[digitGroups.coerceIn(0, units.size - 1)])
}

package com.animesh.anix.drive.ui.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import com.animesh.anix.drive.ui.viewer.FileViewerActivity
import com.animesh.anix.drive.ui.viewer.ViewerDocumentSource
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animesh.anix.drive.data.download.DownloadManager
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTargetStorage
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.ui.player.VideoLaunchOrigin
import com.animesh.anix.drive.ui.player.VideoPlayerActivity
import com.animesh.anix.drive.ui.player.VideoPlaylistBuilder
import com.animesh.anix.drive.ui.player.VideoPlaylistEntry
import kotlinx.coroutines.launch
import java.util.Locale

enum class DownloadsTab {
    DOWNLOADING,
    FINISHED
}

internal fun resolveInitialDownloadsTab(tasks: List<DownloadTask>): DownloadsTab {
    val hasDownloadingItems = tasks.any { it.status != DownloadStatus.COMPLETED }
    return if (hasDownloadingItems) DownloadsTab.DOWNLOADING else DownloadsTab.FINISHED
}

@Composable
fun DownloadsScreen(downloadManager: DownloadManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasks by downloadManager.tasks.collectAsState()
    val settings by downloadManager.settings.collectAsState()

    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    var pendingBatchDelete by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var selectedTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            val displayName = DownloadTargetStorage.extractFolderDisplayName(context, treeUri)
            downloadManager.updateCustomFolder(treeUri, displayName)
            Toast.makeText(
                context,
                "Download folder set to $displayName",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val downloadingTasks = remember(tasks) {
        tasks.filter { it.status != DownloadStatus.COMPLETED }
    }
    val finishedTasks = remember(tasks) {
        tasks.filter { it.status == DownloadStatus.COMPLETED }
    }

    val initialTab = remember { resolveInitialDownloadsTab(tasks) }
    val pagerState = rememberPagerState(
        initialPage = initialTab.ordinal,
        pageCount = { DownloadsTab.entries.size }
    )
    var userSelectedTab by remember { mutableStateOf(false) }
    val selectedTab = if (pagerState.currentPage == 0) {
        DownloadsTab.DOWNLOADING
    } else {
        DownloadsTab.FINISHED
    }

    // Track user-initiated horizontal swipes so background queue updates don't override user's tab
    LaunchedEffect(pagerState.isScrollInProgress) {
        if (pagerState.isScrollInProgress) {
            userSelectedTab = true
        }
    }

    LaunchedEffect(downloadingTasks.isNotEmpty()) {
        if (!userSelectedTab) {
            val targetPage = if (downloadingTasks.isNotEmpty()) {
                DownloadsTab.DOWNLOADING.ordinal
            } else {
                DownloadsTab.FINISHED.ordinal
            }
            if (pagerState.currentPage != targetPage) {
                pagerState.scrollToPage(targetPage)
            }
        }
    }

    // Clear stale IDs if tasks are removed, and reset selection when switching pages
    LaunchedEffect(tasks) {
        val existingIds = tasks.mapTo(HashSet(tasks.size)) { it.id }
        val filtered = selectedTaskIds.filterTo(HashSet()) { it in existingIds }
        if (filtered.size != selectedTaskIds.size) {
            selectedTaskIds = filtered
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (selectedTaskIds.isNotEmpty()) {
            selectedTaskIds = emptySet()
        }
    }

    val inSelectionMode = selectedTaskIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedTaskIds = emptySet()
    }

    val hasActiveOrQueued = remember(downloadingTasks) {
        downloadingTasks.any {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
        }
    }
    val hasResumable = remember(downloadingTasks) {
        downloadingTasks.any {
            it.status == DownloadStatus.PAUSED ||
                it.status == DownloadStatus.FAILED ||
                it.status == DownloadStatus.CANCELLED
        }
    }
    val canToggleAll = hasActiveOrQueued || hasResumable

    fun performAction(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (exception: Exception) {
                Toast.makeText(
                    context,
                    exception.localizedMessage ?: "Download action failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun toggleTaskSelection(taskId: String) {
        selectedTaskIds = if (taskId in selectedTaskIds) {
            selectedTaskIds - taskId
        } else {
            selectedTaskIds + taskId
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(top = 8.dp)
        ) {
            if (inSelectionMode) {
                val activeTabTaskIds = remember(selectedTab, downloadingTasks, finishedTasks) {
                    val list = if (selectedTab == DownloadsTab.DOWNLOADING) {
                        downloadingTasks
                    } else {
                        finishedTasks
                    }
                    list.map { it.id }.toSet()
                }
                val allInTabSelected = activeTabTaskIds.isNotEmpty() &&
                    activeTabTaskIds.all { it in selectedTaskIds }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("downloads_selection_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        HeaderCircleButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Exit multi-select",
                            onClick = { selectedTaskIds = emptySet() },
                            testTag = "downloads_selection_close"
                        )
                        Column {
                            Text(
                                text = "${selectedTaskIds.size} selected",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("downloads_selection_count")
                            )
                            Text(
                                text = "Tap items to toggle selection",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HeaderCircleButton(
                            icon = Icons.Default.SelectAll,
                            contentDescription = if (allInTabSelected) "Deselect all" else "Select all",
                            containerColor = if (allInTabSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                            },
                            iconTint = if (allInTabSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            onClick = {
                                selectedTaskIds = if (allInTabSelected) {
                                    emptySet()
                                } else {
                                    activeTabTaskIds
                                }
                            },
                            testTag = "downloads_selection_select_all"
                        )
                        HeaderCircleButton(
                            icon = Icons.Default.DeleteOutline,
                            contentDescription = "Delete selected downloads",
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            iconTint = MaterialTheme.colorScheme.error,
                            onClick = { pendingBatchDelete = true },
                            testTag = "downloads_selection_delete"
                        )
                    }
                }
            } else {
                // Top Header with Pause/Resume All + Settings Icon in Top-Right Corner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Downloads",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${settings.resolvedLocationLabel}  •  ${settings.sanitizedMaxParallel}x parallel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HeaderCircleButton(
                            icon = if (hasActiveOrQueued) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (hasActiveOrQueued) {
                                "Pause all downloads"
                            } else {
                                "Resume all downloads"
                            },
                            enabled = canToggleAll,
                            onClick = {
                                if (hasActiveOrQueued) {
                                    performAction { downloadManager.pauseAll() }
                                } else if (hasResumable) {
                                    performAction { downloadManager.resumeAll() }
                                }
                            },
                            testTag = "downloads_pause_resume_all_button"
                        )

                        HeaderCircleButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Download settings",
                            onClick = { showSettingsSheet = true },
                            testTag = "downloads_settings_button"
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            val pagerProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, 1f)

            DownloadSegmentTabs(
                selectedTab = selectedTab,
                downloadingCount = downloadingTasks.size,
                finishedCount = finishedTasks.size,
                pagerProgress = pagerProgress,
                onSelectTab = { tab ->
                    userSelectedTab = true
                    scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(4.dp))

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("downloads_pager")
            ) { pageIndex ->
                val pageTab = if (pageIndex == 0) DownloadsTab.DOWNLOADING else DownloadsTab.FINISHED
                val pageTasks = if (pageTab == DownloadsTab.DOWNLOADING) {
                    downloadingTasks
                } else {
                    finishedTasks
                }

                if (pageTasks.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        DownloadsHeroSummaryCard(
                            downloadingTasks = downloadingTasks,
                            finishedTasks = finishedTasks,
                            settings = settings,
                            onOpenSettings = { showSettingsSheet = true },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                        DownloadsEmptyState(
                            selectedTab = pageTab,
                            locationLabel = settings.resolvedLocationLabel,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag(
                                    if (pageTab == DownloadsTab.DOWNLOADING) {
                                        "empty_downloading_tab"
                                    } else {
                                        "empty_finished_tab"
                                    }
                                )
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("downloads_list_${pageTab.name.lowercase(Locale.ROOT)}")
                    ) {
                        item(key = "downloads_hero_header") {
                            DownloadsHeroSummaryCard(
                                downloadingTasks = downloadingTasks,
                                finishedTasks = finishedTasks,
                                settings = settings,
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }
                        items(pageTasks, key = { it.id }) { task ->
                            val isSelected = task.id in selectedTaskIds
                            if (pageTab == DownloadsTab.DOWNLOADING) {
                                DownloadingTaskCard(
                                    task = task,
                                    titleDisplayMode = settings.titleDisplayMode,
                                    inSelectionMode = inSelectionMode,
                                    isSelected = isSelected,
                                    onToggleSelect = { toggleTaskSelection(task.id) },
                                    onLongPress = { selectedTaskIds = selectedTaskIds + task.id },
                                    onPause = { performAction { downloadManager.pause(task.id) } },
                                    onResume = { performAction { downloadManager.resume(task.id) } },
                                    onCancel = { performAction { downloadManager.cancel(task.id) } },
                                    onDelete = { pendingDelete = task }
                                )
                            } else {
                                FinishedDownloadCard(
                                    task = task,
                                    isVideo = isVideoDownloadTask(task),
                                    titleDisplayMode = settings.titleDisplayMode,
                                    inSelectionMode = inSelectionMode,
                                    isSelected = isSelected,
                                    onToggleSelect = { toggleTaskSelection(task.id) },
                                    onLongPress = { selectedTaskIds = selectedTaskIds + task.id },
                                    onOpen = {
                                        if (isVideoDownloadTask(task)) {
                                            openDownloadedVideoInPlayer(context, task, finishedTasks)
                                        } else {
                                            openDownloadedFile(context, task)
                                        }
                                    },
                                    onDelete = { pendingDelete = task }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        DownloadSettingsBottomSheet(
            settings = settings,
            onDismiss = { showSettingsSheet = false },
            onSelectLocationMode = { mode ->
                downloadManager.updateLocationMode(mode)
            },
            onLaunchFolderPicker = {
                folderPickerLauncher.launch(null)
            },
            onParallelCountChange = { count ->
                downloadManager.updateMaxParallelDownloads(count)
            },
            onTitleDisplayModeChange = { mode ->
                downloadManager.updateTitleDisplayMode(mode)
            }
        )
    }

    pendingDelete?.let { task ->
        AnimatedStudioDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete downloaded file?") },
            text = { Text("\"${task.fileName}\" and its download history will be deleted from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        performAction { downloadManager.delete(task.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingBatchDelete) {
        val count = selectedTaskIds.size
        AnimatedStudioDialog(
            onDismissRequest = { pendingBatchDelete = false },
            title = { Text("Delete $count selected ${if (count == 1) "item" else "items"}?") },
            text = {
                Text("Selected files and their download records will be deleted from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToDelete = selectedTaskIds.toList()
                        pendingBatchDelete = false
                        selectedTaskIds = emptySet()
                        performAction { downloadManager.deleteAll(idsToDelete) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_batch_delete_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingBatchDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
    iconTint: Color = MaterialTheme.colorScheme.onSurface
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.42f)
            .testTag(testTag)
    ) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun DownloadsEmptyState(
    selectedTab: DownloadsTab,
    locationLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (selectedTab == DownloadsTab.DOWNLOADING) {
                        Icons.Default.Download
                    } else {
                        Icons.Default.CheckCircle
                    },
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (selectedTab == DownloadsTab.DOWNLOADING) {
                "No active downloads"
            } else {
                "No finished downloads yet"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (selectedTab == DownloadsTab.DOWNLOADING) {
                "Choose Download from a Drive file's menu to start one. New downloads save to $locationLabel."
            } else {
                "Completed downloads will appear here ready to play or open."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun isVideoDownloadTask(task: DownloadTask): Boolean {
    return task.mimeType.startsWith("video/", ignoreCase = true) ||
        VideoPlaylistBuilder.isVideoExtension(task.fileExtension)
}

private fun openDownloadedVideoInPlayer(
    context: Context,
    clickedTask: DownloadTask,
    finishedTasks: List<DownloadTask>
) {
    if (!DownloadTargetStorage.targetExists(context, clickedTask.filePath)) {
        Toast.makeText(context, "Downloaded file is missing.", Toast.LENGTH_LONG).show()
        return
    }
    try {
        val videoTasks = finishedTasks.filter {
            isVideoDownloadTask(it) && DownloadTargetStorage.targetExists(context, it.filePath)
        }
        val entries = videoTasks.mapNotNull { task ->
            runCatching {
                val uri = DownloadTargetStorage.toOpenableUri(context, task.filePath)
                val mimeType = MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(task.fileExtension)
                    ?: task.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                    ?: "video/*"
                VideoPlaylistEntry(
                    id = task.id,
                    targetOrSelfId = task.id,
                    name = task.fileName,
                    mimeType = mimeType,
                    size = task.totalBytes.coerceAtLeast(
                        DownloadTargetStorage.getCurrentSize(context, task.filePath)
                    ),
                    canDownload = false,
                    localUriString = uri.toString(),
                    isDriveItem = false,
                    launchOrigin = VideoLaunchOrigin.DOWNLOADS
                )
            }.getOrNull()
        }
        if (entries.isEmpty()) {
            openDownloadedFile(context, clickedTask)
            return
        }
        val startIndex = entries.indexOfFirst { it.id == clickedTask.id }.coerceAtLeast(0)
        VideoPlayerActivity.launch(
            context = context,
            entries = entries,
            startIndex = startIndex
        )
    } catch (exception: IllegalArgumentException) {
        Toast.makeText(context, exception.localizedMessage ?: "Could not open video.", Toast.LENGTH_LONG).show()
    }
}

private fun openDownloadedFile(context: Context, task: DownloadTask) {
    if (!DownloadTargetStorage.targetExists(context, task.filePath)) {
        Toast.makeText(context, "Downloaded file is missing.", Toast.LENGTH_LONG).show()
        return
    }
    try {
        val uri = DownloadTargetStorage.toOpenableUri(context, task.filePath)
        if (task.fileExtension.equals("apk", ignoreCase = true) ||
            task.mimeType.equals(com.animesh.anix.drive.data.download.ApkInstaller.APK_MIME_TYPE, ignoreCase = true)
        ) {
            Toast.makeText(
                context,
                "${task.fileName} is saved in Downloads. Open it from your device's Files app.",
                Toast.LENGTH_LONG
            ).show()
            com.animesh.anix.drive.data.download.ApkInstaller.shareFile(context, uri, task.fileName)
            return
        }
        val mimeType = ViewerDocumentSource.fallbackMimeTypeForExtension(task.fileExtension)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(task.fileExtension)
            ?: task.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: "*/*"
        FileViewerActivity.launchLocalUri(
            context = context,
            uri = uri,
            mimeType = mimeType,
            displayName = task.fileName,
            sizeBytes = task.totalBytes.coerceAtLeast(
                DownloadTargetStorage.getCurrentSize(context, task.filePath)
            ),
            fromDownloads = true
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app is available to open this file.", Toast.LENGTH_LONG).show()
    } catch (exception: IllegalArgumentException) {
        Toast.makeText(context, exception.localizedMessage ?: "Could not open this file.", Toast.LENGTH_LONG).show()
    }
}

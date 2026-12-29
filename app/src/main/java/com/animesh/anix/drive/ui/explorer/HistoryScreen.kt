package com.animesh.anix.drive.ui.explorer

import android.content.Context
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.local.entity.RecentSourceKind
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import com.animesh.anix.drive.data.repository.RecentHistoryRepository
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.getItemIconAndColor
import com.animesh.anix.drive.ui.player.VideoLaunchOrigin
import com.animesh.anix.drive.ui.player.VideoPlayerActivity
import com.animesh.anix.drive.ui.player.VideoPlaylistEntry
import com.animesh.anix.drive.ui.viewer.FileViewerActivity
import com.animesh.anix.drive.ui.viewer.ViewerBrandResolver

enum class RecentSourceFilter(val label: String) {
    ALL("All"),
    OFFLINE("Offline"),
    ONLINE_DRIVE("Online Drive"),
    WORKER_NODE("Worker Node")
}

enum class RecentSortField(val label: String) {
    LAST_VIEWED("Last viewed"),
    NAME("Name"),
    SIZE("Size"),
    FILE_TYPE("File type")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyEntries: List<RecentViewEntity>,
    onOpenEntry: (RecentViewEntity) -> Unit,
    onRemoveEntry: (RecentViewEntity) -> Unit,
    onClearAllHistory: () -> Unit,
    onShareDriveItem: (DriveItem) -> Unit = {},
    onCloneDriveItem: (DriveItem) -> Unit = {},
    onSyncToDrive: ((List<RecentViewEntity>) -> Unit)? = null,
    onRemoveEntries: ((List<RecentViewEntity>) -> Unit)? = null,
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var sourceFilter by remember { mutableStateOf(RecentSourceFilter.ALL) }
    var selectedDriveFilter by remember { mutableStateOf<String?>(null) }
    var selectedWorkerFilter by remember { mutableStateOf<String?>(null) }
    var selectedTypeFilter by remember { mutableStateOf<DriveFileType?>(null) }

    var sortField by remember { mutableStateOf(RecentSortField.LAST_VIEWED) }
    var sortDescending by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(false) }
    var showFullNames by remember { mutableStateOf(false) }
    var selectedEntryKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val availableKeySet = remember(historyEntries) { historyEntries.map { it.entryKey }.toSet() }
    LaunchedEffect(availableKeySet) {
        val pruned = selectedEntryKeys.intersect(availableKeySet)
        if (pruned.size != selectedEntryKeys.size) {
            selectedEntryKeys = pruned
        }
    }
    val isSelectionMode = selectedEntryKeys.isNotEmpty()

    BackHandler(enabled = isSelectionMode || isSearchActive || showBackButton) {
        if (isSelectionMode) {
            selectedEntryKeys = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            onBack()
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            kotlinx.coroutines.delay(120)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val offlineCount = remember(historyEntries) {
        historyEntries.count { it.parsedSourceKind == RecentSourceKind.OFFLINE }
    }
    val driveCount = remember(historyEntries) {
        historyEntries.count { it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE }
    }
    val workerCount = remember(historyEntries) {
        historyEntries.count { it.parsedSourceKind == RecentSourceKind.WORKER_NODE }
    }

    val distinctDriveAccounts = remember(historyEntries) {
        historyEntries.mapNotNull { it.driveFilterKey }.distinct().sorted()
    }
    val distinctWorkerNodes = remember(historyEntries) {
        historyEntries.mapNotNull { it.workerFilterKey }.distinct().sorted()
    }
    val availableFileTypes = remember(historyEntries) {
        historyEntries.map { it.parsedFileType }
            .distinct()
            .sortedBy { fileTypeFilterLabel(it) }
    }

    val filteredEntries = remember(
        historyEntries,
        searchQuery,
        sourceFilter,
        selectedDriveFilter,
        selectedWorkerFilter,
        selectedTypeFilter,
        sortField,
        sortDescending
    ) {
        var list = historyEntries
        when (sourceFilter) {
            RecentSourceFilter.ALL -> Unit
            RecentSourceFilter.OFFLINE -> {
                list = list.filter { it.parsedSourceKind == RecentSourceKind.OFFLINE }
            }
            RecentSourceFilter.ONLINE_DRIVE -> {
                list = list.filter { it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE }
            }
            RecentSourceFilter.WORKER_NODE -> {
                list = list.filter { it.parsedSourceKind == RecentSourceKind.WORKER_NODE }
            }
        }
        if (selectedDriveFilter != null && (sourceFilter == RecentSourceFilter.ALL || sourceFilter == RecentSourceFilter.ONLINE_DRIVE)) {
            list = list.filter {
                it.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE && it.driveFilterKey == selectedDriveFilter
            }
        }
        if (selectedWorkerFilter != null && (sourceFilter == RecentSourceFilter.ALL || sourceFilter == RecentSourceFilter.WORKER_NODE)) {
            list = list.filter {
                it.parsedSourceKind == RecentSourceKind.WORKER_NODE && it.workerFilterKey == selectedWorkerFilter
            }
        }
        if (selectedTypeFilter != null) {
            list = list.filter { it.parsedFileType == selectedTypeFilter }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            list = list.filter {
                it.fileName.contains(q, ignoreCase = true) ||
                    it.originBadgeLabel.contains(q, ignoreCase = true) ||
                    it.fileExtension.contains(q, ignoreCase = true)
            }
        }
        when (sortField) {
            RecentSortField.LAST_VIEWED -> {
                if (sortDescending) list.sortedByDescending { it.lastViewedAtMs }
                else list.sortedBy { it.lastViewedAtMs }
            }
            RecentSortField.NAME -> {
                if (sortDescending) list.sortedByDescending { it.fileName.lowercase() }
                else list.sortedBy { it.fileName.lowercase() }
            }
            RecentSortField.SIZE -> {
                if (sortDescending) list.sortedByDescending { it.sizeBytes }
                else list.sortedBy { it.sizeBytes }
            }
            RecentSortField.FILE_TYPE -> {
                if (sortDescending) {
                    list.sortedWith(
                        compareByDescending<RecentViewEntity> { it.parsedFileType.name }
                            .thenBy { it.fileExtension }
                            .thenByDescending { it.lastViewedAtMs }
                    )
                } else {
                    list.sortedWith(
                        compareBy<RecentViewEntity> { it.parsedFileType.name }
                            .thenBy { it.fileExtension }
                            .thenByDescending { it.lastViewedAtMs }
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen_root"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                title = {
                    if (isSearchActive) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search history offline & cloud files",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("history_search_input")
                        )
                    } else if (isSelectionMode) {
                        Column {
                            Text(
                                text = "${selectedEntryKeys.size} selected",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap files to select/unselect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column {
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (historyEntries.isNotEmpty()) {
                                Text(
                                    text = "${historyEntries.size} viewed across Offline, Drive & Worker",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = { selectedEntryKeys = emptySet() },
                            modifier = Modifier.testTag("history_selection_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear selection",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (isSearchActive || showBackButton) {
                        IconButton(
                            onClick = {
                                if (isSearchActive) {
                                    isSearchActive = false
                                    searchQuery = ""
                                } else {
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("history_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        val visibleKeys = filteredEntries.map { it.entryKey }.toSet()
                        val allVisibleSelected = visibleKeys.isNotEmpty() && visibleKeys.all { it in selectedEntryKeys }
                        IconButton(
                            onClick = {
                                selectedEntryKeys = if (allVisibleSelected) {
                                    selectedEntryKeys - visibleKeys
                                } else {
                                    selectedEntryKeys + visibleKeys
                                }
                            },
                            modifier = Modifier.testTag("history_select_all_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = if (allVisibleSelected) "Unselect all" else "Select all",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (onSyncToDrive != null) {
                            IconButton(
                                onClick = {
                                    val chosen = historyEntries.filter { it.entryKey in selectedEntryKeys }
                                    if (chosen.isNotEmpty()) {
                                        selectedEntryKeys = emptySet()
                                        onSyncToDrive(chosen)
                                    }
                                },
                                modifier = Modifier.testTag("history_selection_sync_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = "Sync selected to Google Drive",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showBatchDeleteConfirm = true },
                            modifier = Modifier.testTag("history_selection_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete selected from History",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (isSearchActive) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = { isSearchActive = true },
                            modifier = Modifier.testTag("history_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search history",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (historyEntries.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.testTag("history_clear_all_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Clear history",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val selected = sourceFilter == RecentSourceFilter.ALL &&
                        selectedDriveFilter == null &&
                        selectedWorkerFilter == null
                    FilterChip(
                        selected = selected,
                        onClick = {
                            sourceFilter = RecentSourceFilter.ALL
                            selectedDriveFilter = null
                            selectedWorkerFilter = null
                        },
                        label = { Text("All (${historyEntries.size})") },
                        modifier = Modifier.testTag("history_filter_all")
                    )
                }
                item {
                    FilterChip(
                        selected = sourceFilter == RecentSourceFilter.OFFLINE,
                        onClick = {
                            sourceFilter = RecentSourceFilter.OFFLINE
                            selectedDriveFilter = null
                            selectedWorkerFilter = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Offline ($offlineCount)") },
                        modifier = Modifier.testTag("history_filter_offline")
                    )
                }
                item {
                    FilterChip(
                        selected = sourceFilter == RecentSourceFilter.ONLINE_DRIVE,
                        onClick = {
                            sourceFilter = RecentSourceFilter.ONLINE_DRIVE
                            selectedWorkerFilter = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Online Drive ($driveCount)") },
                        modifier = Modifier.testTag("history_filter_drive")
                    )
                }
                item {
                    FilterChip(
                        selected = sourceFilter == RecentSourceFilter.WORKER_NODE,
                        onClick = {
                            sourceFilter = RecentSourceFilter.WORKER_NODE
                            selectedDriveFilter = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Worker Node ($workerCount)") },
                        modifier = Modifier.testTag("history_filter_worker")
                    )
                }
            }

            val showDriveSubChips = distinctDriveAccounts.isNotEmpty() &&
                (sourceFilter == RecentSourceFilter.ALL || sourceFilter == RecentSourceFilter.ONLINE_DRIVE)
            val showWorkerSubChips = distinctWorkerNodes.isNotEmpty() &&
                (sourceFilter == RecentSourceFilter.ALL || sourceFilter == RecentSourceFilter.WORKER_NODE)

            if (showDriveSubChips || showWorkerSubChips || availableFileTypes.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showDriveSubChips) {
                        items(distinctDriveAccounts, key = { "drive_$it" }) { accountEmail ->
                            val isSelected = selectedDriveFilter == accountEmail
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        selectedDriveFilter = null
                                    } else {
                                        sourceFilter = RecentSourceFilter.ONLINE_DRIVE
                                        selectedWorkerFilter = null
                                        selectedDriveFilter = accountEmail
                                    }
                                },
                                label = {
                                    Text(
                                        text = accountEmail,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("history_subfilter_drive_$accountEmail")
                            )
                        }
                    }

                    if (showWorkerSubChips) {
                        items(distinctWorkerNodes, key = { "worker_$it" }) { workerNodeKey ->
                            val isSelected = selectedWorkerFilter == workerNodeKey
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        selectedWorkerFilter = null
                                    } else {
                                        sourceFilter = RecentSourceFilter.WORKER_NODE
                                        selectedDriveFilter = null
                                        selectedWorkerFilter = workerNodeKey
                                    }
                                },
                                label = {
                                    Text(
                                        text = workerNodeKey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier.testTag("history_subfilter_worker_$workerNodeKey")
                            )
                        }
                    }

                    if (availableFileTypes.size > 1) {
                        items(availableFileTypes, key = { "type_${it.name}" }) { fileType ->
                            val isSelected = selectedTypeFilter == fileType
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTypeFilter = if (isSelected) null else fileType
                                },
                                label = { Text(fileTypeFilterLabel(fileType)) },
                                modifier = Modifier.testTag("history_type_${fileType.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .testTag("history_sort_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = sortField.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            HistorySortMenuItem(
                                label = RecentSortField.LAST_VIEWED.label,
                                icon = Icons.Default.Schedule,
                                selected = sortField == RecentSortField.LAST_VIEWED,
                                onClick = {
                                    sortField = RecentSortField.LAST_VIEWED
                                    sortDescending = true
                                    showSortMenu = false
                                }
                            )
                            HistorySortMenuItem(
                                label = RecentSortField.NAME.label,
                                icon = Icons.Default.SortByAlpha,
                                selected = sortField == RecentSortField.NAME,
                                onClick = {
                                    sortField = RecentSortField.NAME
                                    sortDescending = false
                                    showSortMenu = false
                                }
                            )
                            HistorySortMenuItem(
                                label = RecentSortField.SIZE.label,
                                icon = Icons.Default.Storage,
                                selected = sortField == RecentSortField.SIZE,
                                onClick = {
                                    sortField = RecentSortField.SIZE
                                    sortDescending = true
                                    showSortMenu = false
                                }
                            )
                            HistorySortMenuItem(
                                label = RecentSortField.FILE_TYPE.label,
                                icon = Icons.Default.Category,
                                selected = sortField == RecentSortField.FILE_TYPE,
                                onClick = {
                                    sortField = RecentSortField.FILE_TYPE
                                    sortDescending = false
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = { sortDescending = !sortDescending },
                        modifier = Modifier.testTag("history_sort_direction_btn")
                    ) {
                        Icon(
                            imageVector = if (sortDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = if (sortDescending) "Descending" else "Ascending",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { showFullNames = !showFullNames },
                        shape = RoundedCornerShape(16.dp),
                        color = if (showFullNames) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .width(40.dp)
                            .testTag("history_full_names_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showFullNames) Icons.AutoMirrored.Filled.WrapText else Icons.AutoMirrored.Filled.ShortText,
                                contentDescription = if (showFullNames) "Show compact names" else "Show full names",
                                tint = if (showFullNames) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isGridView = false },
                        shape = RoundedCornerShape(20.dp),
                        color = if (!isGridView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .width(48.dp)
                            .testTag("history_view_list_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FormatListBulleted,
                                contentDescription = "List view",
                                tint = if (!isGridView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isGridView = true },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isGridView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .width(48.dp)
                            .testTag("history_view_grid_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = "Grid view",
                                tint = if (isGridView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (historyEntries.isEmpty()) {
                                "No viewed files in History yet"
                            } else {
                                "No matching files for active filters"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (historyEntries.isEmpty()) {
                                "Files you open from your phone (Offline), Google Drive, or Worker Nodes are remembered here for instant reopening."
                            } else {
                                "Try clearing search or switching the source/account filter chips."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    items(filteredEntries, key = { it.entryKey }) { entry ->
                        val isSelected = entry.entryKey in selectedEntryKeys
                        HistoryEntryGridCard(
                            entry = entry,
                            showFullNames = showFullNames,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedEntryKeys = if (isSelected) {
                                        selectedEntryKeys - entry.entryKey
                                    } else {
                                        selectedEntryKeys + entry.entryKey
                                    }
                                } else {
                                    onOpenEntry(entry)
                                }
                            },
                            onLongClick = {
                                selectedEntryKeys = if (isSelected) {
                                    selectedEntryKeys - entry.entryKey
                                } else {
                                    selectedEntryKeys + entry.entryKey
                                }
                            },
                            onOpenDirect = { onOpenEntry(entry) },
                            onRemove = { onRemoveEntry(entry) },
                            onShareDriveItem = onShareDriveItem,
                            onCloneDriveItem = onCloneDriveItem,
                            onSyncToDrive = onSyncToDrive?.let { syncFn -> { syncFn(listOf(entry)) } }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .testTag("history_entries_list")
                ) {
                    items(filteredEntries, key = { it.entryKey }) { entry ->
                        val isSelected = entry.entryKey in selectedEntryKeys
                        HistoryEntryListCard(
                            entry = entry,
                            showFullNames = showFullNames,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedEntryKeys = if (isSelected) {
                                        selectedEntryKeys - entry.entryKey
                                    } else {
                                        selectedEntryKeys + entry.entryKey
                                    }
                                } else {
                                    onOpenEntry(entry)
                                }
                            },
                            onLongClick = {
                                selectedEntryKeys = if (isSelected) {
                                    selectedEntryKeys - entry.entryKey
                                } else {
                                    selectedEntryKeys + entry.entryKey
                                }
                            },
                            onOpenDirect = { onOpenEntry(entry) },
                            onRemove = { onRemoveEntry(entry) },
                            onShareDriveItem = onShareDriveItem,
                            onCloneDriveItem = onCloneDriveItem,
                            onSyncToDrive = onSyncToDrive?.let { syncFn -> { syncFn(listOf(entry)) } }
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear view history?") },
            text = {
                Text("This clears your viewed History list inside AniX Drive across Offline, Drive, and Worker sources. Your actual files will not be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        selectedEntryKeys = emptySet()
                        onClearAllHistory()
                    },
                    modifier = Modifier.testTag("history_clear_confirm_btn")
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBatchDeleteConfirm && selectedEntryKeys.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Remove ${selectedEntryKeys.size} from History?") },
            text = {
                Text("Selected entries will be removed from your History list. Original files on your device or Drive will remain untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toRemove = historyEntries.filter { it.entryKey in selectedEntryKeys }
                        showBatchDeleteConfirm = false
                        selectedEntryKeys = emptySet()
                        if (toRemove.isNotEmpty()) {
                            if (onRemoveEntries != null) {
                                onRemoveEntries(toRemove)
                            } else {
                                toRemove.forEach(onRemoveEntry)
                            }
                        }
                    },
                    modifier = Modifier.testTag("history_batch_delete_confirm_btn")
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HistorySortMenuItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        },
        onClick = onClick
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryEntryListCard(
    entry: RecentViewEntity,
    showFullNames: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDirect: () -> Unit,
    onRemove: () -> Unit,
    onShareDriveItem: (DriveItem) -> Unit,
    onCloneDriveItem: (DriveItem) -> Unit,
    onSyncToDrive: (() -> Unit)?
) {
    val driveItem = remember(entry) { entry.toDriveItem() }
    val (icon, tint) = getItemIconAndColor(driveItem)
    val brandTitle = remember(entry) {
        ViewerBrandResolver.resolve(
            fileType = entry.parsedFileType,
            extension = entry.fileExtension,
            mimeType = entry.mimeType
        ).brandTitle
    }
    val timeText = remember(entry.lastViewedAtMs) {
        DateUtils.getRelativeTimeSpanString(
            entry.lastViewedAtMs,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("history_entry_${entry.entryKey}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.14f))
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = entry.fileName,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (showFullNames) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OriginSourcePill(entry = entry)
                    Text(
                        text = brandTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = buildString {
                        append(timeText)
                        if (entry.sizeBytes > 0L) {
                            append(" · ")
                            append(entry.formattedSize)
                        }
                        if (entry.viewCount > 1) {
                            append(" · ")
                            append("${entry.viewCount}x opened")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("history_entry_menu_${entry.entryKey}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More actions for ${entry.fileName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HistoryEntryActionsMenu(
                    expanded = menuExpanded,
                    entry = entry,
                    driveItem = driveItem,
                    onDismiss = { menuExpanded = false },
                    onOpen = {
                        menuExpanded = false
                        onOpenDirect()
                    },
                    onSyncToDrive = onSyncToDrive?.let { fn ->
                        {
                            menuExpanded = false
                            fn()
                        }
                    },
                    onShareDriveItem = {
                        menuExpanded = false
                        onShareDriveItem(it)
                    },
                    onCloneDriveItem = {
                        menuExpanded = false
                        onCloneDriveItem(it)
                    },
                    onRemove = {
                        menuExpanded = false
                        onRemove()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryEntryGridCard(
    entry: RecentViewEntity,
    showFullNames: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDirect: () -> Unit,
    onRemove: () -> Unit,
    onShareDriveItem: (DriveItem) -> Unit,
    onCloneDriveItem: (DriveItem) -> Unit,
    onSyncToDrive: (() -> Unit)?
) {
    val driveItem = remember(entry) { entry.toDriveItem() }
    val (icon, tint) = getItemIconAndColor(driveItem)
    val timeText = remember(entry.lastViewedAtMs) {
        DateUtils.getRelativeTimeSpanString(
            entry.lastViewedAtMs,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("history_entry_${entry.entryKey}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.14f))
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = entry.fileName,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HistoryEntryActionsMenu(
                        expanded = menuExpanded,
                        entry = entry,
                        driveItem = driveItem,
                        onDismiss = { menuExpanded = false },
                        onOpen = {
                            menuExpanded = false
                            onOpenDirect()
                        },
                        onSyncToDrive = onSyncToDrive?.let { fn ->
                            {
                                menuExpanded = false
                                fn()
                            }
                        },
                        onShareDriveItem = {
                            menuExpanded = false
                            onShareDriveItem(it)
                        },
                        onCloneDriveItem = {
                            menuExpanded = false
                            onCloneDriveItem(it)
                        },
                        onRemove = {
                            menuExpanded = false
                            onRemove()
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entry.fileName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (showFullNames) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            OriginSourcePill(entry = entry)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (entry.sizeBytes > 0L) "$timeText · ${entry.formattedSize}" else timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OriginSourcePill(entry: RecentViewEntity) {
    val (bgColor, fgColor) = when (entry.parsedSourceKind) {
        RecentSourceKind.OFFLINE ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        RecentSourceKind.GOOGLE_DRIVE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        RecentSourceKind.WORKER_NODE ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = entry.originBadgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun HistoryEntryActionsMenu(
    expanded: Boolean,
    entry: RecentViewEntity,
    driveItem: DriveItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onSyncToDrive: (() -> Unit)?,
    onShareDriveItem: (DriveItem) -> Unit,
    onCloneDriveItem: (DriveItem) -> Unit,
    onRemove: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Open") },
            leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) },
            onClick = onOpen
        )
        if (onSyncToDrive != null) {
            DropdownMenuItem(
                text = { Text("Sync to Google Drive") },
                leadingIcon = { Icon(Icons.Default.CloudSync, contentDescription = null) },
                onClick = onSyncToDrive
            )
        }
        if (entry.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE) {
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                onClick = { onShareDriveItem(driveItem) }
            )
            if (driveItem.canCopy) {
                DropdownMenuItem(
                    text = { Text("Clone to Drive") },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                    onClick = { onCloneDriveItem(driveItem) }
                )
            }
        }
        DropdownMenuItem(
            text = { Text("Remove from History") },
            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
            onClick = onRemove
        )
    }
}

fun openRecentHistoryEntry(
    context: Context,
    entry: RecentViewEntity,
    onTouchHistoryEntry: (String) -> Unit,
    onOpenCloudEntry: (RecentViewEntity) -> Unit
) {
    if (entry.parsedSourceKind == RecentSourceKind.OFFLINE) {
        val resolved = RecentHistoryRepository.resolveOpenableLocalSource(context, entry)
        if (resolved == null) {
            Toast.makeText(
                context,
                "Offline file could not be reopened (file moved or permission expired).",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val (resolvedUri, fromDownloads) = resolved
        if (entry.parsedFileType == DriveFileType.VIDEO) {
            onTouchHistoryEntry(entry.entryKey)
            val videoEntry = VideoPlaylistEntry(
                id = entry.entryKey,
                targetOrSelfId = entry.entryKey,
                name = entry.fileName,
                mimeType = entry.mimeType.ifBlank { "video/*" },
                size = entry.sizeBytes,
                canDownload = false,
                localUriString = resolvedUri.toString(),
                isDriveItem = false,
                launchOrigin = if (fromDownloads) {
                    VideoLaunchOrigin.DOWNLOADS
                } else {
                    VideoLaunchOrigin.EXTERNAL_FILE
                }
            )
            VideoPlayerActivity.launch(
                context = context,
                entries = listOf(videoEntry),
                startIndex = 0,
                skipRecentRecord = true
            )
        } else {
            runCatching {
                FileViewerActivity.launchLocalUri(
                    context = context,
                    uri = resolvedUri,
                    mimeType = entry.mimeType,
                    displayName = entry.fileName,
                    sizeBytes = entry.sizeBytes,
                    fromDownloads = fromDownloads,
                    historyEntryKey = entry.entryKey
                )
            }.onFailure {
                Toast.makeText(
                    context,
                    "Could not reopen offline file.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    } else {
        onOpenCloudEntry(entry)
    }
}

private fun fileTypeFilterLabel(type: DriveFileType): String = when (type) {
    DriveFileType.SPREADSHEET -> "Excel / Sheet"
    DriveFileType.DOCUMENT -> "Word / Doc"
    DriveFileType.CODE -> "Code / Text"
    DriveFileType.CAD -> "CAD"
    DriveFileType.PDF -> "PDF"
    DriveFileType.PRESENTATION -> "Slides"
    DriveFileType.IMAGE -> "Images"
    DriveFileType.VIDEO -> "Videos"
    DriveFileType.AUDIO -> "Audio"
    DriveFileType.ARCHIVE -> "Archives"
    DriveFileType.FOLDER -> "Folders"
    DriveFileType.OTHER -> "Other"
}

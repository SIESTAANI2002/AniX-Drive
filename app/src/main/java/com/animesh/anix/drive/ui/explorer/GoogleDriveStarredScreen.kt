package com.animesh.anix.drive.ui.explorer

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.canDownloadAsSelection
import com.animesh.anix.drive.ui.components.DriveItemActionsBottomSheet

/**
 * Dedicated Google Drive Starred Screen:
 * Displays all files and folders added to Starred.
 * User can perform all operations (Open folder, View file, Clone, Share, Move, Unstar, etc.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleDriveStarredScreen(
    starredItems: List<DriveItem>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onItemClick: (DriveItem) -> Unit,
    onCloneClick: (DriveItem) -> Unit,
    onMoveClick: (DriveItem) -> Unit,
    onCopyClick: (DriveItem) -> Unit = {},
    onAddShortcutClick: (DriveItem) -> Unit,
    onToggleStar: (DriveItem) -> Unit,
    onRenameClick: (DriveItem) -> Unit,
    onTrashClick: (DriveItem) -> Unit,
    onItemInfo: (DriveItem) -> Unit = {},
    onShare: (DriveItem) -> Unit = {},
    onManageAccess: (DriveItem) -> Unit = {},
    onMoveMultiple: (List<DriveItem>) -> Unit = {},
    onCloneMultiple: (List<DriveItem>) -> Unit = {},
    onDeleteMultiple: (List<DriveItem>) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedItemIds.isNotEmpty()

    var isGridView by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(SortOption.NAME) }
    var sortDescending by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            kotlinx.coroutines.delay(120)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    var itemForActionsSheet by remember { mutableStateOf<DriveItem?>(null) }

    BackHandler(enabled = true) {
        if (isSelectionMode) {
            selectedItemIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            onBack()
        }
    }

    val filteredItems = remember(starredItems, searchQuery, sortOption, sortDescending) {
        var list = starredItems
        if (searchQuery.isNotBlank()) {
            list = list.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
        when (sortOption) {
            SortOption.NAME -> {
                if (sortDescending) list.sortedByDescending { it.name.lowercase() }
                else list.sortedBy { it.name.lowercase() }
            }
            SortOption.DATE_MODIFIED -> {
                if (sortDescending) list.sortedByDescending { it.modifiedTime ?: it.createdTime ?: "" }
                else list.sortedBy { it.modifiedTime ?: it.createdTime ?: "" }
            }
            SortOption.SIZE -> {
                if (sortDescending) list.sortedByDescending { it.size }
                else list.sortedBy { it.size }
            }
        }
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                val selectedItems = remember(filteredItems, selectedItemIds) {
                    filteredItems.filter { it.id in selectedItemIds }
                }
                val isAllSelected = filteredItems.isNotEmpty() && selectedItemIds.containsAll(filteredItems.map { it.id })
                val canMoveSelected = selectedItems.isNotEmpty() && selectedItems.all { it.canMove && !it.isSharedDriveRoot }
                val canCloneSelected = selectedItems.isNotEmpty() && selectedItems.all { !it.isSharedDriveRoot && (it.isFolder || it.canCopy) }
                val canDeleteSelected = selectedItems.isNotEmpty() && selectedItems.all { it.canDelete && !it.isSharedDriveRoot }
                val canDownloadSelected = selectedItems.canDownloadAsSelection()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    ContextualSelectionBar(
                        selectedCount = selectedItemIds.size,
                        isAllSelected = isAllSelected,
                        canMoveSelected = canMoveSelected,
                        canCloneSelected = canCloneSelected,
                        canDeleteSelected = canDeleteSelected,
                        canDownloadSelected = canDownloadSelected,
                        selectedItems = selectedItems,
                        onClearSelection = { selectedItemIds = emptySet() },
                        onToggleSelectAll = {
                            if (isAllSelected) selectedItemIds = emptySet()
                            else selectedItemIds = filteredItems.map { it.id }.toSet()
                        },
                        onMoveClick = {
                            onMoveMultiple(selectedItems)
                            selectedItemIds = emptySet()
                        },
                        onCloneClick = {
                            onCloneMultiple(selectedItems)
                            selectedItemIds = emptySet()
                        },
                        onDeleteClick = {
                            onDeleteMultiple(selectedItems)
                            selectedItemIds = emptySet()
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            if (isSearchActive) {
                                isSearchActive = false
                                searchQuery = ""
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("btn_starred_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = "Starred",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { isSearchActive = !isSearchActive },
                        modifier = Modifier.testTag("btn_starred_search")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search starred",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("btn_starred_overflow")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Refresh") },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onRefresh()
                                }
                            )
                        }
                    }
                }

                if (isSearchActive) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search in Starred") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .focusRequester(searchFocusRequester)
                    )
                }

                // Sort & View Toggle Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    // Left: Sort Option Pill + Dropdown Menu
                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = when (sortOption) {
                                        SortOption.NAME -> "Name"
                                        SortOption.DATE_MODIFIED -> "Date modified"
                                        SortOption.SIZE -> "Size"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable { sortDescending = !sortDescending }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (sortDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                            contentDescription = "Sort direction",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Name") },
                                leadingIcon = {
                                    Icon(Icons.Default.SortByAlpha, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (sortOption == SortOption.NAME) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    if (sortOption == SortOption.NAME) {
                                        sortDescending = !sortDescending
                                    } else {
                                        sortOption = SortOption.NAME
                                        sortDescending = false
                                    }
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Date modified") },
                                leadingIcon = {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (sortOption == SortOption.DATE_MODIFIED) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    if (sortOption == SortOption.DATE_MODIFIED) {
                                        sortDescending = !sortDescending
                                    } else {
                                        sortOption = SortOption.DATE_MODIFIED
                                        sortDescending = true
                                    }
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("File size") },
                                leadingIcon = {
                                    Icon(Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (sortOption == SortOption.SIZE) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    if (sortOption == SortOption.SIZE) {
                                        sortDescending = !sortDescending
                                    } else {
                                        sortOption = SortOption.SIZE
                                        sortDescending = true
                                    }
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    // Right: View Toggle Pill (List / Grid)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (!isGridView) Color(0xFF3F51B5) else Color.Transparent,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { isGridView = false }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ViewList,
                                        contentDescription = "List view",
                                        tint = if (!isGridView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isGridView) Color(0xFF3F51B5) else Color.Transparent,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { isGridView = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = "Grid view",
                                        tint = if (isGridView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isLoading && starredItems.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading && starredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No starred items match '$searchQuery'" else "No starred files",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add stars to things you want to easily find later. Tap 3-dots on any folder or file and choose 'Add to starred'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                DriveFileListOrGrid(
                    items = filteredItems,
                    isGridView = isGridView,
                    selectedItemIds = selectedItemIds,
                    isSelectionMode = isSelectionMode,
                    isSharedWithMeTab = false,
                    onItemClick = { item ->
                        if (isSelectionMode) {
                            selectedItemIds = if (item.id in selectedItemIds) selectedItemIds - item.id else selectedItemIds + item.id
                        } else {
                            onItemClick(item)
                        }
                    },
                    onLongClick = { item ->
                        selectedItemIds = setOf(item.id)
                    },
                    onToggleSelect = { item ->
                        selectedItemIds = if (item.id in selectedItemIds) selectedItemIds - item.id else selectedItemIds + item.id
                    },
                    onCloneClick = onCloneClick,
                    onRenameClick = onRenameClick,
                    onTrashClick = onTrashClick,
                    onMoveClick = onMoveClick,
                    onCopyClick = onCopyClick,
                    onOpenViewerClick = onItemClick,
                    onShareClick = onShare,
                    onManageAccessClick = onManageAccess,
                    onInfoClick = onItemInfo,
                    onToggleStarClick = onToggleStar,
                    onAddShortcutClick = onAddShortcutClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                )
            }
        }
    }

    itemForActionsSheet?.let { item ->
        DriveItemActionsBottomSheet(
            item = item,
            onDismiss = { itemForActionsSheet = null },
            onClone = { onCloneClick(item) },
            onRename = { onRenameClick(item) },
            onTrash = { onTrashClick(item) },
            onMove = { onMoveClick(item) },
            onCopy = { onCopyClick(item) },
            onOpenViewer = { onItemClick(item) },
            onToggleStar = { onToggleStar(item) },
            onAddShortcut = { onAddShortcutClick(item) },
            onShare = {
                itemForActionsSheet = null
                onShare(item)
            },
            onManageAccess = {
                itemForActionsSheet = null
                onManageAccess(item)
            },
            onInfo = {
                itemForActionsSheet = null
                onItemInfo(item)
            }
        )
    }
}

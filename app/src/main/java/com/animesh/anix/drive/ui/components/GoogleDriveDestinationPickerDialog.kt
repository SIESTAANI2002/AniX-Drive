package com.animesh.anix.drive.ui.components

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.animesh.anix.drive.data.repository.DriveFolderTab
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

enum class DestinationPickerMode {
    MOVE,
    COPY,
    ADD_SHORTCUT,
    UPLOAD
}

data class DestinationBreadcrumb(
    val id: String,
    val name: String,
    val canAddChildren: Boolean = true
)

/**
 * Full-screen Google Drive Destination Picker Dialog matching Google Drive Android app:
 * - Top: Close [✕], Title ("Move", "Copy", "Add shortcut to Drive"), [+ Folder], [Search]
 * - Tabs: My Drive, [Shared drives if allowed], Shared with me, Starred (Computers removed)
 * - Sort & View row: Name ↑, connected List/Grid toggle pills
 * - Folder list: Folder icon with shortcut badge / shared badge, Name, Subtitle ("Modified xx" or "Shortcut")
 * - Bottom: Cancel, Move / Copy / Add action button with enabled/disabled state colors
 */
@Composable
fun GoogleDriveDestinationPickerDialog(
    mode: DestinationPickerMode,
    targetItem: DriveItem? = null,
    targetItems: List<DriveItem> = emptyList(),
    currentLocationFolderId: String? = null,
    driveRepository: DriveRepository,
    onConfirm: (targetFolderId: String, targetFolderName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allTargetItems = remember(targetItem, targetItems) {
        if (targetItems.isNotEmpty()) targetItems else listOfNotNull(targetItem)
    }
    val targetItemIds = remember(allTargetItems) { allTargetItems.map { it.id }.toSet() }

    // Determine available destination tabs:
    // Rule:
    // 1. Remove "Computers" tab completely.
    // 2. Folders cannot be moved to Shared Drives -> hide "Shared drives" if ANY folder is selected to move.
    // 3. If only files are selected (no folders), "Shared drives" is shown and files can be moved!
    // 4. For Copy and Add Shortcut, "Shared drives" is always available.
    val hasFolderInSelection = allTargetItems.any { it.isFolder }
    val hideSharedDrivesForMove = mode == DestinationPickerMode.MOVE && hasFolderInSelection
    val availableTabs = remember(mode, hideSharedDrivesForMove) {
        if (hideSharedDrivesForMove) {
            listOf("My Drive", "Shared with me", "Starred")
        } else {
            listOf("My Drive", "Shared drives", "Shared with me", "Starred")
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val currentTabName = availableTabs.getOrElse(selectedTabIndex) { availableTabs.first() }

    // Navigation inside destinations
    val breadcrumbs = remember { mutableStateListOf(DestinationBreadcrumb("root", currentTabName)) }
    val currentFolderId = breadcrumbs.last().id
    val currentFolderName = breadcrumbs.last().name

    LaunchedEffect(availableTabs) {
        if (selectedTabIndex !in availableTabs.indices) {
            selectedTabIndex = 0
            breadcrumbs.clear()
            breadcrumbs.add(DestinationBreadcrumb("root", availableTabs[0]))
        }
    }

    var isGridView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            delay(120)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    var items by remember { mutableStateOf<List<DriveItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    var showNewFolderDialog by remember { mutableStateOf(false) }

    // Reload items on tab change or folder navigation
    fun loadDestinationItems() {
        scope.launch {
            isLoading = true
            val repoTab = when (currentTabName) {
                "Shared drives" -> DriveFolderTab.SHARED_DRIVES
                "Shared with me" -> DriveFolderTab.SHARED_WITH_ME
                else -> DriveFolderTab.MY_DRIVE
            }

            val result = if (currentTabName == "Starred" && currentFolderId == "root") {
                driveRepository.listStarredFiles()
            } else {
                driveRepository.listFiles(
                    folderId = currentFolderId,
                    tab = repoTab
                )
            }

            if (result.isSuccess) {
                // Filter to show only folders and folder shortcuts, excluding the items being moved themselves!
                val allFetched = result.getOrNull().orEmpty()
                val foldersOnly = allFetched.filter {
                    (it.isFolder || it.isFolderShortcut || it.isSharedDriveRoot) && it.id !in targetItemIds
                }
                items = foldersOnly
            } else {
                items = emptyList()
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTabIndex, breadcrumbs.size, currentFolderId) {
        loadDestinationItems()
    }

    // Switch tabs
    fun onTabSelect(index: Int) {
        if (selectedTabIndex != index && index in availableTabs.indices) {
            selectedTabIndex = index
            breadcrumbs.clear()
            breadcrumbs.add(DestinationBreadcrumb("root", availableTabs[index]))
        }
    }

    val pagerState = rememberPagerState(
        pageCount = { availableTabs.size },
        initialPage = selectedTabIndex
    )
    var programmaticScrollTarget by remember { mutableStateOf<Int?>(null) }

    // Sync tabs to pager without triggering bounce-back updates during animation
    LaunchedEffect(selectedTabIndex) {
        if (pagerState.currentPage != selectedTabIndex) {
            programmaticScrollTarget = selectedTabIndex
            try {
                pagerState.animateScrollToPage(selectedTabIndex)
            } finally {
                if (programmaticScrollTarget == selectedTabIndex) {
                    programmaticScrollTarget = null
                }
            }
        }
    }

    // Sync user swipe from pager to tabs once scrolling settles
    LaunchedEffect(pagerState) {
        snapshotFlow {
            Triple(pagerState.settledPage, pagerState.targetPage, pagerState.isScrollInProgress)
        }
            .distinctUntilChanged()
            .collect { (settled, target, scrolling) ->
                if (!scrolling && settled == target && programmaticScrollTarget == null) {
                    if (selectedTabIndex != settled) {
                        onTabSelect(settled)
                    }
                }
            }
    }

    val isDarkTheme = isSystemInDarkTheme()

    val actionButtonText = when (mode) {
        DestinationPickerMode.MOVE -> "Move"
        DestinationPickerMode.COPY -> "Copy"
        DestinationPickerMode.ADD_SHORTCUT -> "Add"
        DestinationPickerMode.UPLOAD -> "Upload here"
    }

    // Calculate disabled/enabled rules based on Google Drive specifications:
    // 1. Virtual roots (Shared drives root, Shared with me root or Starred root) cannot directly receive items
    val isVirtualRoot = (currentTabName == "Shared drives" || currentTabName == "Shared with me" || currentTabName == "Starred") && currentFolderId == "root"
    // 2. Cannot move or copy an item into itself
    val isSelf = mode != DestinationPickerMode.UPLOAD && currentFolderId in targetItemIds
    // 3. Cannot move an item to the exact same location it currently lives in
    val isSameParent = allTargetItems.isNotEmpty() && allTargetItems.all { it.parentId != null && currentFolderId == it.parentId }
    val isSameCurrentFolder = currentLocationFolderId != null && currentFolderId == currentLocationFolderId
    val isBothMyDriveRoot = allTargetItems.isNotEmpty() && allTargetItems.all { (it.parentId == null || it.parentId == "root") && !it.isSharedDriveItem } &&
            currentFolderId == "root" &&
            currentTabName == "My Drive"
    val isSameLocationForMove = mode == DestinationPickerMode.MOVE && (isSameParent || isSameCurrentFolder || isBothMyDriveRoot)
    
    // 4. Must have permission to add children to the destination folder
    val canAddChildrenToDestination = breadcrumbs.last().canAddChildren

    val isActionEnabled = !isSubmitting && !isVirtualRoot && !isSelf && !isSameLocationForMove && canAddChildrenToDestination

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items else items.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        val window = remember(view) {
            var parent = view.parent
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    return@remember parent.window
                }
                parent = parent.parent
            }
            var ctx = view.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) return@remember ctx.window
                ctx = ctx.baseContext
            }
            null
        }

        SideEffect {
            window?.let { win ->
                win.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                win.setDimAmount(0f)
                win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                WindowCompat.setDecorFitsSystemWindows(win, false)
                win.statusBarColor = android.graphics.Color.TRANSPARENT
                win.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    win.isStatusBarContrastEnforced = false
                    win.isNavigationBarContrastEnforced = false
                }
                val insetsController = WindowCompat.getInsetsController(win, win.decorView)
                insetsController.isAppearanceLightStatusBars = !isDarkTheme
                insetsController.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }

        StudioAnimatedDialogContent(initialScale = 0.96f) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface
            ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                    // 1. Top Bar: ✕  Title  [+ Folder]  [🔍]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("btn_destination_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        val headerTitle = when (mode) {
                            DestinationPickerMode.MOVE -> "Move"
                            DestinationPickerMode.COPY -> "Copy"
                            DestinationPickerMode.ADD_SHORTCUT -> "Add shortcut to Drive"
                            DestinationPickerMode.UPLOAD -> "Upload to"
                        }
                        val countText = if (allTargetItems.size > 1) " (${allTargetItems.size})" else ""
                        Text(
                            text = "$headerTitle$countText",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Create New Folder icon
                        if (!isVirtualRoot && canAddChildrenToDestination) {
                            IconButton(
                                onClick = { showNewFolderDialog = true },
                                modifier = Modifier.testTag("btn_destination_new_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "New folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Search icon
                        IconButton(
                            onClick = { isSearchActive = !isSearchActive },
                            modifier = Modifier.testTag("btn_destination_search")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Search Bar overlay
                    if (isSearchActive) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search folders") },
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
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .focusRequester(searchFocusRequester)
                        )
                    }

                    // 2. Tabs Row: My Drive, [Shared drives], Computers, Shared with me, Starred
                    // When inside subfolder (breadcrumbs.size > 1), show Subfolder Navigation pill instead of tabs!
                    if (breadcrumbs.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.clickable {
                                    breadcrumbs.removeAt(breadcrumbs.lastIndex)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = currentFolderName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        ScrollableTabRow(
                            selectedTabIndex = selectedTabIndex,
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.primary,
                            edgePadding = 16.dp,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                    color = MaterialTheme.colorScheme.primary,
                                    height = 3.dp
                                )
                            },
                            divider = {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    thickness = 0.8.dp
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            availableTabs.forEachIndexed { index, title ->
                                val isSelected = selectedTabIndex == index
                                Tab(
                                    selected = isSelected,
                                    onClick = { onTabSelect(index) },
                                    text = {
                                        Text(
                                            text = title,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 3. Sort & View Toggle Row: Name ↑  [List / Grid]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Name",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Ascending",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Connected List / Grid Toggle Pills (matching screenshots)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(modifier = Modifier.padding(2.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (!isGridView) Color(0xFF3F51B5) else Color.Transparent,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable { isGridView = false }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ViewList,
                                            contentDescription = "List view",
                                            tint = if (!isGridView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isGridView) Color(0xFF3F51B5) else Color.Transparent,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable { isGridView = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = "Grid view",
                                            tint = if (isGridView) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp
                ) {
                    val density = LocalDensity.current
                    val realNavBarBottom = remember(context, density) {
                        var act: Activity? = null
                        var ctx = context
                        while (ctx is ContextWrapper) {
                            if (ctx is Activity) {
                                act = ctx
                                break
                            }
                            ctx = ctx.baseContext
                        }
                        val insets = act?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
                        val navBarsPx = insets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
                        val gesturesPx = insets?.getInsets(WindowInsetsCompat.Type.systemGestures())?.bottom ?: 0
                        val maxPx = maxOf(navBarsPx, gesturesPx)
                        if (maxPx > 0) {
                            with(density) { maxPx.toDp() }
                        } else {
                            48.dp
                        }
                    }

                    val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val systemBottom = maxOf(composeNavBottom, realNavBarBottom)
                    val effectiveBottomPadding = maxOf(systemBottom, 36.dp) + 16.dp

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = effectiveBottomPadding)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (isVirtualRoot) {
                                    Text(
                                        text = "Select a folder below",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (isSameLocationForMove) {
                                    Text(
                                        text = "Item is already here",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("btn_destination_cancel")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Button(
                                    onClick = {
                                        isSubmitting = true
                                        onConfirm(currentFolderId, currentFolderName)
                                    },
                                    enabled = isActionEnabled,
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF324869),
                                        disabledContainerColor = if (isDarkTheme) Color(0xFF2B303A) else Color(0xFFE2E3E8)
                                    ),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("btn_destination_action")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    } else {
                                        Text(
                                            text = actionButtonText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActionEnabled) Color.White else if (isDarkTheme) Color(0xFF8E919A) else Color(0xFF74777F)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) { page ->
                val isCurrentTab = page == selectedTabIndex

                if (!isCurrentTab) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else if (filteredItems.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "No folders match '$searchQuery'" else "No folders in this location",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (!isVirtualRoot && canAddChildrenToDestination) {
                                        Button(onClick = { showNewFolderDialog = true }) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Create folder here")
                                        }
                                    }
                                }
                            }
                        } else if (isGridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp)
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    DriveFileGridItem(
                                        item = item,
                                        onClick = {
                                            if (item.canAddChildren) {
                                                breadcrumbs.add(DestinationBreadcrumb(item.targetOrSelfId, item.name, item.canAddChildren))
                                            } else {
                                                Toast.makeText(context, "You don't have permission to move items into '${item.name}'", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onCloneClick = {},
                                        onRenameClick = {},
                                        onTrashClick = {},
                                        showTrailingIcon = false,
                                        isSharedWithMeTab = currentTabName == "Shared with me",
                                        enabled = item.canAddChildren,
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp)
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    DriveFileListItem(
                                        item = item,
                                        onClick = {
                                            if (item.canAddChildren) {
                                                breadcrumbs.add(DestinationBreadcrumb(item.targetOrSelfId, item.name, item.canAddChildren))
                                            } else {
                                                Toast.makeText(context, "You don't have permission to move items into '${item.name}'", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onCloneClick = {},
                                        onRenameClick = {},
                                        onTrashClick = {},
                                        showTrailingIcon = false,
                                        isSharedWithMeTab = currentTabName == "Shared with me",
                                        enabled = item.canAddChildren,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // In-dialog Create New Folder Modal
            if (showNewFolderDialog) {
                NewFolderDialog(
                    onConfirm = { folderName ->
                        scope.launch {
                            val res = driveRepository.createFolder(
                                name = folderName,
                                parentFolderId = if (currentFolderId == "root") "root" else currentFolderId
                            )
                            if (res.isSuccess) {
                                Toast.makeText(context, "Folder '$folderName' created", Toast.LENGTH_SHORT).show()
                                loadDestinationItems()
                            } else {
                                Toast.makeText(context, "Failed to create folder", Toast.LENGTH_SHORT).show()
                            }
                            showNewFolderDialog = false
                        }
                    },
                    onDismiss = { showNewFolderDialog = false }
                )
            }
        }
        }
    }
}
}


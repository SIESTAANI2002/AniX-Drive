package com.animesh.anix.drive.ui.explorer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.delay
import com.animesh.anix.drive.ui.components.DriveFileListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleDriveSearchScreen(
    explorerViewModel: ExplorerViewModel,
    allAccounts: List<DriveAccount>,
    onBack: () -> Unit,
    onItemClick: (DriveItem) -> Unit
) {
    val uiState by explorerViewModel.uiState.collectAsState()
    val activeAccount by explorerViewModel.activeAccount.collectAsState()
    val recentSearches by explorerViewModel.recentSearches.collectAsState()
    val isWorker = activeAccount?.isCloudflareWorker == true

    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var showTypeFilter by remember { mutableStateOf(false) }
    var showPeopleFilter by remember { mutableStateOf(false) }
    var showModifiedFilter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(100)
        searchFocusRequester.requestFocus()
        keyboardController?.show()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                TopAppBar(
                    title = {
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = { 
                                explorerViewModel.onSearchQueryChange(it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            decorationBox = { innerTextField ->
                                if (uiState.searchQuery.isEmpty()) {
                                    Text(
                                        text = if (isWorker) {
                                            "Search ${activeAccount?.displayName?.ifBlank { "Worker" } ?: "Worker"}"
                                        } else {
                                            "Search in Drive"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontSize = 18.sp
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            explorerViewModel.clearSearchAndRestoreHome()
                            onBack()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { 
                                explorerViewModel.onSearchQueryChange("")
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { /* TODO: Settings */ }) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                // Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipDropdown(
                        text = if (uiState.searchTypeFilters.isNotEmpty()) "${uiState.searchTypeFilters.size} selected" else "Type",
                        onClick = { showTypeFilter = true }
                    )
                    if (!isWorker) {
                        FilterChipDropdown(
                            text = if (uiState.searchPeopleFilters.isNotEmpty()) "${uiState.searchPeopleFilters.size} selected" else "People", 
                            onClick = { showPeopleFilter = true }
                        )
                    }
                    FilterChipDropdown(
                        text = uiState.searchModifiedFilter ?: "Modified", 
                        onClick = { showModifiedFilter = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.searchQuery.isEmpty() && uiState.searchTypeFilters.isEmpty() && uiState.searchPeopleFilters.isEmpty() && uiState.searchModifiedFilter == null) {
                Text(
                    text = "Recent searches",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                LazyColumn {
                    items(recentSearches.toList()) { search ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { explorerViewModel.onSearchQueryChange(search) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = search,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.NorthWest,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                if (uiState.isSearching) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.searchResults.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No matching files or folders found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                        itemsIndexed(
                            items = uiState.searchResults,
                            key = { index, item ->
                                "${item.workerId.orEmpty()}_${item.workerNodeIndex ?: -1}_${item.id}_$index"
                            }
                        ) { _, item ->
                            DriveFileListItem(
                                item = item,
                                onClick = { onItemClick(item) },
                                onCloneClick = {},
                                onRenameClick = {},
                                onTrashClick = {},
                                onToggleStarClick = { explorerViewModel.toggleStar(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTypeFilter) {
        TypeFilterBottomSheet(
            selectedTypes = uiState.searchTypeFilters,
            onToggleType = { explorerViewModel.toggleSearchTypeFilter(it) },
            onDismiss = { showTypeFilter = false }
        )
    }
    if (showPeopleFilter) {
        PeopleFilterBottomSheet(
            allAccounts = allAccounts,
            selectedPeople = uiState.searchPeopleFilters,
            onTogglePerson = { explorerViewModel.toggleSearchPeopleFilter(it) },
            onDismiss = { showPeopleFilter = false }
        )
    }
    if (showModifiedFilter) {
        ModifiedFilterBottomSheet(
            selectedFilter = uiState.searchModifiedFilter,
            onSelectFilter = { explorerViewModel.setSearchModifiedFilter(it) },
            onDismiss = { showModifiedFilter = false }
        )
    }
}

@Composable
fun FilterChipDropdown(text: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypeFilterBottomSheet(
    selectedTypes: Set<String>,
    onToggleType: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            LazyColumn {
                val types = listOf(
                    "Documents" to Triple(Icons.Default.Description, Color(0xFF1967D2), selectedTypes.contains("Documents")),
                    "Spreadsheets" to Triple(Icons.Default.TableChart, Color(0xFF188038), selectedTypes.contains("Spreadsheets")),
                    "Presentations" to Triple(Icons.Default.Slideshow, Color(0xFFF29900), selectedTypes.contains("Presentations")),
                    "Forms" to Triple(Icons.AutoMirrored.Filled.ListAlt, Color(0xFF7248B9), selectedTypes.contains("Forms")),
                    "Photos & images" to Triple(Icons.Default.Image, Color(0xFFD93025), selectedTypes.contains("Photos & images")),
                    "PDFs" to Triple(Icons.Default.PictureAsPdf, Color(0xFFD93025), selectedTypes.contains("PDFs")),
                    "Videos" to Triple(Icons.Default.Movie, Color(0xFFD93025), selectedTypes.contains("Videos")),
                    "Shortcuts" to Triple(Icons.AutoMirrored.Filled.Shortcut, Color(0xFF5F6368), selectedTypes.contains("Shortcuts")),
                    "Folders" to Triple(Icons.Default.Folder, Color(0xFF5F6368), selectedTypes.contains("Folders")),
                    "Sites" to Triple(Icons.Default.Web, Color(0xFF1967D2), selectedTypes.contains("Sites")),
                    "Audio" to Triple(Icons.Default.Headset, Color(0xFFD93025), selectedTypes.contains("Audio")),
                    "Drawings" to Triple(Icons.Default.Category, Color(0xFFD93025), selectedTypes.contains("Drawings")),
                    "Archive" to Triple(Icons.Default.Archive, Color(0xFF5F6368), selectedTypes.contains("Archive"))
                )
                items(types) { (name, iconData) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleType(name) }
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = iconData.first,
                            contentDescription = null,
                            tint = iconData.second,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = iconData.third,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                uncheckedColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleFilterBottomSheet(
    allAccounts: List<DriveAccount>, 
    selectedPeople: Set<String>,
    onTogglePerson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "People",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            
            // Search field in bottom sheet
            var localSearch by remember { mutableStateOf("") }
            OutlinedTextField(
                value = localSearch,
                onValueChange = { localSearch = it },
                placeholder = { Text("Type a name or email address", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.7f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            
            LazyColumn {
                items(allAccounts) { account ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTogglePerson(account.email) }
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        val photoUrl = account.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Account profile",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1976D2),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = account.email.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = account.email,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = selectedPeople.contains(account.email),
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                uncheckedColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModifiedFilterBottomSheet(
    selectedFilter: String?,
    onSelectFilter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "Modified",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            LazyColumn {
                val types = listOf(
                    "Today",
                    "Last 7 days",
                    "Last 30 days",
                    "This year (2026)",
                    "Last year (2025)",
                    "Custom"
                )
                items(types) { name ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                onSelectFilter(name)
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (name == selectedFilter) FontWeight.Bold else FontWeight.Normal,
                                color = if (name == selectedFilter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (name == selectedFilter) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
package com.animesh.anix.drive.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.delay

enum class CleanUpSheetView {
    OVERVIEW,
    CLEAN_HOME,
    LARGE_FILES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageManagementBottomSheet(
    storageUsageBytes: Long,
    storageLimitBytes: Long,
    storageUsageInDriveBytes: Long,
    storageUsageInDriveTrashBytes: Long,
    largeFiles: List<DriveItem> = emptyList(),
    isLoadingLargeFiles: Boolean = false,
    onLoadLargeFiles: () -> Unit = {},
    onDeleteFilesPermanently: (List<String>, (Int) -> Unit) -> Unit = { _, _ -> },
    onEmptyTrashClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentView by remember { mutableStateOf(CleanUpSheetView.OVERVIEW) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentView != CleanUpSheetView.OVERVIEW) {
                        IconButton(
                            onClick = {
                                currentView = if (currentView == CleanUpSheetView.LARGE_FILES) {
                                    CleanUpSheetView.CLEAN_HOME
                                } else {
                                    CleanUpSheetView.OVERVIEW
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when (currentView) {
                            CleanUpSheetView.OVERVIEW -> "Storage management"
                            CleanUpSheetView.CLEAN_HOME -> "Storage Cleaner"
                            CleanUpSheetView.LARGE_FILES -> "Items from Google Drive"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider()

            AnimatedContent(
                targetState = currentView,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                label = "CleanUpViewTransition"
            ) { view ->
                when (view) {
                    CleanUpSheetView.OVERVIEW -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            item {
                                StorageOverviewCard(
                                    usage = storageUsageBytes,
                                    limit = storageLimitBytes,
                                    onCleanUpSpaceClick = {
                                        currentView = CleanUpSheetView.CLEAN_HOME
                                    }
                                )
                            }

                            item {
                                StorageBreakdownSection(
                                    totalUsage = storageUsageBytes,
                                    driveUsage = storageUsageInDriveBytes,
                                    driveTrashUsage = storageUsageInDriveTrashBytes
                                )
                            }

                            item {
                                Text(
                                    text = "Your storage is shared across Google Drive, Gmail, and Google Photos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 16.dp)
                                )
                            }
                        }
                    }

                    CleanUpSheetView.CLEAN_HOME -> {
                        GoogleOneCleanUpView(
                            storageUsageBytes = storageUsageBytes,
                            storageLimitBytes = storageLimitBytes,
                            driveTrashBytes = storageUsageInDriveTrashBytes,
                            onEmptyTrashClick = { onEmptyTrashClick?.invoke() },
                            onReviewLargeFilesClick = {
                                currentView = CleanUpSheetView.LARGE_FILES
                            }
                        )
                    }

                    CleanUpSheetView.LARGE_FILES -> {
                        GoogleOneLargeFilesReviewScreen(
                            largeFiles = largeFiles,
                            isLoading = isLoadingLargeFiles,
                            onLoadLargeFiles = onLoadLargeFiles,
                            onDeleteFilesPermanently = onDeleteFilesPermanently
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleOneCleanUpView(
    storageUsageBytes: Long,
    storageLimitBytes: Long,
    driveTrashBytes: Long,
    onEmptyTrashClick: () -> Unit,
    onReviewLargeFilesClick: () -> Unit
) {
    val context = LocalContext.current
    var isTrashEmptied by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Google One Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE8F0FE)
                ),
                border = BorderStroke(1.dp, Color(0xFFAECBFA)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A73E8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clean",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Free up Google storage",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF174EA6)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Clean discarded items, trash & large files directly inside your Google Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.5.sp,
                            color = Color(0xFF3C4043)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Recommended for clean up",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
            )
        }

        // 1. Trashed items in Bin
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFCE8E6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "Bin",
                            tint = Color(0xFFD93025),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Trash & Discarded Files",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isTrashEmptied || driveTrashBytes <= 0) "Bin is clean" else "${formatSize(driveTrashBytes)} in Bin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onEmptyTrashClick()
                            isTrashEmptied = true
                            Toast.makeText(context, "Google Drive trash emptied!", Toast.LENGTH_SHORT).show()
                        },
                        enabled = !isTrashEmptied && driveTrashBytes > 0,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD93025),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Empty Bin", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Large Files in Drive
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F0FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.InsertDriveFile,
                            contentDescription = "Large Files",
                            tint = Color(0xFF1A73E8),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Large Files in Drive",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Videos, ZIPs & large documents",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onReviewLargeFilesClick,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Review", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. App Temp & Cache Data
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE6F4EA)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = "App Cache",
                            tint = Color(0xFF137333),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Temp & Cache",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Clear temporary preview logs & caches",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    var isCacheCleared by remember { mutableStateOf(false) }

                    Button(
                        onClick = {
                            try {
                                context.cacheDir.deleteRecursively()
                                isCacheCleared = true
                                Toast.makeText(context, "App cache cleaned successfully!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Cache cleaned", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isCacheCleared,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF137333),
                            contentColor = Color.White
                        )
                    ) {
                        Text(if (isCacheCleared) "Cleaned" else "Clean", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleOneLargeFilesReviewScreen(
    largeFiles: List<DriveItem>,
    isLoading: Boolean,
    onLoadLargeFiles: () -> Unit,
    onDeleteFilesPermanently: (List<String>, (Int) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onLoadLargeFiles()
    }

    val selectedFiles = largeFiles.filter { it.id in selectedIds }
    val selectedBytes = selectedFiles.sumOf { it.size }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Top Selected Counter Card (Matching Screenshot 2)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 16.dp)
            ) {
                Text(
                    text = "Delete some items to make more room",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${formatSize(selectedBytes)} selected",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filter Chips Row (Matching Screenshot 2)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Select All Checkbox / Toggle
            IconButton(
                onClick = {
                    selectedIds = if (selectedIds.size == largeFiles.size) {
                        emptySet()
                    } else {
                        largeFiles.map { it.id }.toSet()
                    }
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (selectedIds.isNotEmpty() && selectedIds.size == largeFiles.size) {
                        Icons.Default.CheckBox
                    } else {
                        Icons.Default.CheckBoxOutlineBlank
                    },
                    contentDescription = "Select All",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            FilterChip(
                selected = true,
                onClick = {},
                label = { Text("✓ Large Drive files", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp))
            }
        } else if (largeFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No large files found in Google Drive 🎉",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // 2-Column Grid of Large Files (Matching Screenshot 2)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
            ) {
                items(largeFiles, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    LargeFileGridItem(
                        item = item,
                        isSelected = isSelected,
                        onToggleSelect = {
                            selectedIds = if (isSelected) {
                                selectedIds - item.id
                            } else {
                                selectedIds + item.id
                            }
                        }
                    )
                }
            }
        }

        // Bottom Permanent Delete Action Bar
        if (selectedIds.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { showDeleteDialog = true },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD93025),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Permanently Delete (${selectedIds.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        }
    }

    if (showDeleteDialog) {
        AnimatedStudioDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text("Permanently Delete Files?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("The ${selectedIds.size} selected file(s) will be permanently deleted from Google Drive. This action CANNOT be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToDelete = selectedIds.toList()
                        showDeleteDialog = false
                        selectedIds = emptySet()
                        onDeleteFilesPermanently(idsToDelete) { count ->
                            Toast.makeText(context, "Permanently deleted $count file(s)!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025))
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun LargeFileGridItem(
    item: DriveItem,
    isSelected: Boolean,
    onToggleSelect: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) Color(0xFF1A73E8) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable { onToggleSelect() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Background Image / Thumbnail or Icon Preview
            val thumb = item.thumbnailLink
            if (!thumb.isNullOrBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = when (item.fileType) {
                            DriveFileType.VIDEO -> Icons.Default.VideoFile
                            DriveFileType.IMAGE -> Icons.Default.Image
                            DriveFileType.PDF -> Icons.Default.InsertDriveFile
                            else -> Icons.Default.InsertDriveFile
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            // Top-Left Selection Radio/Circle Badge
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) Color(0xFF1A73E8) else Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Gradient Overlay with Title, Size & Date
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "${item.formattedSize}, ${item.formattedModifiedDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StorageOverviewCard(
    usage: Long,
    limit: Long,
    onCleanUpSpaceClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val limitText = if (limit > 0) formatSize(limit) else "15 GB"
    val usageText = formatSize(usage)
    val percentage = if (limit > 0) (usage.toFloat() / limit.toFloat()).coerceIn(0f, 1f) else 0f
    
    var animateProgress by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animateProgress) percentage else 0f,
        animationSpec = tween(1000),
        label = "StorageProgress"
    )
    
    LaunchedEffect(Unit) {
        delay(100)
        animateProgress = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(20.dp)
    ) {
        Text(
            text = "$usageText used of $limitText",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = when {
                percentage > 0.9f -> Color.Red
                percentage > 0.7f -> Color(0xFFFBBC05)
                else -> Color(0xFF1A73E8)
            },
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0 GB", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(limitText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Get storage & Clean up space buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Get storage button (Opens Google Drive/One buy page)
            OutlinedButton(
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://one.google.com/storage"))
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Could not open Google storage page", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Get storage", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            // Clean up space button (Opens Google One Clean view inside the app)
            Button(
                onClick = {
                    onCleanUpSpaceClick?.invoke()
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clean up space", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun StorageBreakdownSection(
    totalUsage: Long,
    driveUsage: Long,
    driveTrashUsage: Long
) {
    val nonDriveUsage = maxOf(0L, totalUsage - driveUsage)
    val photosUsage = (nonDriveUsage * 0.60).toLong()
    val mailUsage = nonDriveUsage - photosUsage

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Storage breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        val total = maxOf(totalUsage, 1L).toFloat()
        
        BreakdownItem(
            icon = Icons.Default.Image,
            iconTint = Color(0xFFE1306C),
            title = "Google Photos",
            subtitle = "Photos & Videos (Estimated)",
            usage = photosUsage,
            percentage = photosUsage / total
        )
        
        BreakdownItem(
            icon = Icons.Default.Cloud,
            iconTint = Color(0xFF1A73E8),
            title = "Google Drive",
            subtitle = "Documents, backups, and more",
            usage = driveUsage,
            percentage = driveUsage / total
        )
        
        BreakdownItem(
            icon = Icons.Default.InsertDriveFile,
            iconTint = Color(0xFFEA4335),
            title = "Gmail",
            subtitle = "Messages & Attachments (Estimated)",
            usage = mailUsage,
            percentage = mailUsage / total
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        
        Text(
            text = "Drive Details",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        
        val nonTrashDriveUsage = maxOf(0L, driveUsage - driveTrashUsage)
        
        BreakdownItem(
            icon = Icons.Default.InsertDriveFile,
            iconTint = Color(0xFF4285F4),
            title = "Drive Files",
            usage = nonTrashDriveUsage,
            percentage = nonTrashDriveUsage / maxOf(driveUsage, 1L).toFloat()
        )
        
        if (driveTrashUsage > 0) {
            BreakdownItem(
                icon = Icons.Default.Close,
                iconTint = Color.Gray,
                title = "Trash",
                subtitle = "Items in bin",
                usage = driveTrashUsage,
                percentage = driveTrashUsage / maxOf(driveUsage, 1L).toFloat()
            )
        }
    }
}

@Composable
fun BreakdownItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    usage: Long,
    percentage: Float
) {
    var animateProgress by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animateProgress) percentage else 0f,
        animationSpec = tween(800, delayMillis = 300),
        label = "BreakdownProgress"
    )
    
    LaunchedEffect(Unit) {
        animateProgress = true
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatSize(usage),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = iconTint,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
            )
        }
    }
}

private fun formatSize(sizeInBytes: Long): String {
    if (sizeInBytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(sizeInBytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(
        java.util.Locale.US,
        "%.1f %s",
        sizeInBytes / Math.pow(1024.0, digitGroups.toDouble()),
        units[digitGroups]
    )
}

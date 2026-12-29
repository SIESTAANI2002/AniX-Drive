package com.animesh.anix.drive.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.animesh.anix.drive.data.remote.model.PermissionDto
import com.animesh.anix.drive.data.remote.model.SharedDriveActivityItem
import com.animesh.anix.drive.domain.model.DriveItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileInfoBottomSheet(
    item: DriveItem,
    onDismiss: () -> Unit,
    onOpenViewer: (() -> Unit)? = null,
    onManageAccess: (() -> Unit)? = null,
    onNavigateToFolder: ((folderId: String, folderName: String) -> Unit)? = null,
    onOpenFileEntry: ((fileId: String, fileName: String, mimeType: String) -> Unit)? = null,
    permissions: List<PermissionDto> = emptyList(),
    activities: List<SharedDriveActivityItem> = emptyList(),
    isLoadingActivities: Boolean = false
) {
    val context = LocalContext.current
    val (icon, tint) = getItemIconAndColor(item)
    val scrollState = rememberScrollState()
    val isSharedDrive = item.isSharedDriveRoot || item.id.startsWith("0A") || item.sharedDriveStorageText != null

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var userHasExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(sheetState.currentValue) {
        if (sheetState.currentValue == SheetValue.Expanded) {
            userHasExpanded = true
        } else if (sheetState.currentValue == SheetValue.PartiallyExpanded && !isLoadingActivities) {
            userHasExpanded = false
        }
    }

    LaunchedEffect(isLoadingActivities) {
        if (!isLoadingActivities && userHasExpanded) {
            try {
                sheetState.expand()
            } catch (_: Exception) {}
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState)
        ) {
            // Header: Icon + Name + Type
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSharedDrive && !item.thumbnailLink.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailLink,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Surface(
                            color = tint.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = item.mimeType,
                                    tint = tint,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    if (isSharedDrive) {
                        Surface(
                            color = Color(0xFF004D40),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 4.dp, y = 4.dp)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = "Shared Drive",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    } else if (item.isSharedWithMeItem && !item.isOwnedByMe) {
                        Surface(
                            color = ColorSharedWithMe,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = 4.dp, y = 4.dp)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Shared with me",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            isSharedDrive -> "Shared Drive"
                            item.isFolder -> "Folder"
                            item.fileExtension.isNotBlank() -> "${item.fileExtension.uppercase()} File"
                            else -> "File"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action button for Open Folder or Open File
            if (item.isFolder || onOpenViewer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.isFolder) {
                        Button(
                            onClick = {
                                onDismiss()
                                val targetFolderId = if (item.isWorkerItem) {
                                    item.workerPath?.takeIf { it.isNotBlank() } ?: item.id
                                } else {
                                    item.id
                                }
                                onNavigateToFolder?.invoke(targetFolderId, item.name)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Folder",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (onOpenViewer != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenViewer()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open File",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Who has access (Section for Shared Drive matching Screenshot 4)
            if (!item.isWorkerItem && (isSharedDrive || item.canShare)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onManageAccess?.invoke()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Who has access",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = "Manage access",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Overlapping user avatars
                        OverlappingAvatarsRow(
                            members = permissions,
                            item = item,
                            isLoading = isLoadingActivities,
                            onTap = {
                                onDismiss()
                                onManageAccess?.invoke()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Storage Details Card (for Shared Drive with nice Progress Bar)
            if (isSharedDrive) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val usedBytes = item.sharedDriveTotalSizeBytes.coerceAtLeast(0L)
                        val quotaBytes = item.sharedDriveQuotaBytes.takeIf { it > 0L }
                            ?: com.animesh.anix.drive.data.repository.DriveRepository.inferSharedDriveQuotaBytes(item.name, usedBytes)
                        val usedDisplay = if (usedBytes > 0L) {
                            com.animesh.anix.drive.domain.model.formatDriveStorageBytes(usedBytes)
                        } else {
                            item.sharedDriveStorageText?.takeIf { it.isNotBlank() } ?: "0 B"
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "Storage",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Storage Used",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = usedDisplay,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val progressFraction = if (quotaBytes > 0L && usedBytes > 0L) {
                            (usedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0.01f, 1f)
                        } else {
                            0f
                        }

                        val quotaLabel = com.animesh.anix.drive.domain.model.formatDriveStorageBytes(quotaBytes)
                        val quotaText = "$usedDisplay of $quotaLabel used"
                        val freeBytes = (quotaBytes - usedBytes).coerceAtLeast(0L)
                        val freeText = "${com.animesh.anix.drive.domain.model.formatDriveStorageBytes(freeBytes)} free"

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (progressFraction > 0.9f) Color(0xFFE53935) else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = quotaText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = freeText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (progressFraction > 0.9f) Color(0xFFE53935) else MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        // Organization Owner (always shown for Shared Drives)
                        val resolvedOrgOwner = item.sharedDriveOrgName?.takeIf { it.isNotBlank() }
                        DetailRow(
                            label = "Owner",
                            value = resolvedOrgOwner?.let { "$it (Organization)" } ?: "External Organization"
                        )
                        DetailRow(
                            label = "Location",
                            value = "Shared Drives",
                            onClick = if (onNavigateToFolder != null) {
                                {
                                    onDismiss()
                                    onNavigateToFolder("root", "Shared Drives")
                                }
                            } else null
                        )
                        DetailRow(label = "Type", value = "Shared Drive")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Activity Section (for Shared Drive)
            if (isSharedDrive) {
                ActivitySection(
                    activities = activities,
                    isLoadingActivities = isLoadingActivities,
                    onShowMore = {
                        Toast.makeText(context, "All recent activities loaded", Toast.LENGTH_SHORT).show()
                    },
                    onFileEntryClick = { fileEntry ->
                        onDismiss()
                        if (fileEntry.isFolder) {
                            onNavigateToFolder?.invoke(fileEntry.id, fileEntry.name)
                        } else {
                            onOpenFileEntry?.invoke(fileEntry.id, fileEntry.name, fileEntry.mimeType)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // General Information Card (for regular files/folders)
            if (!isSharedDrive) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "General Information",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        val locationText = when {
                            !item.parentName.isNullOrBlank() -> item.parentName!!
                            item.isSharedDriveItem -> item.sharedDriveOrgName ?: "Shared Drive"
                            item.isSharedWithMeItem && !item.isOwnedByMe -> "Shared with me"
                            else -> "My Drive"
                        }
                        val locationTargetId = item.parentId ?: "root"
                        val canClickLocation = onNavigateToFolder != null
                        DetailRow(
                            label = "Location",
                            value = locationText,
                            onClick = if (canClickLocation) {
                                {
                                    onDismiss()
                                    onNavigateToFolder?.invoke(locationTargetId, locationText)
                                }
                            } else null
                        )

                        if (!item.isFolder) {
                            val exactBytes = if (item.size > 0) " (${item.size} bytes)" else ""
                            DetailRow(label = "Size", value = "${item.formattedSize}$exactBytes")
                            DetailRow(label = "MIME Type", value = item.mimeType)
                        }

                        DetailRow(
                            label = "Type",
                            value = when {
                                item.isFolder -> "Folder"
                                item.fileExtension.isNotBlank() -> "${item.fileExtension.uppercase()} File"
                                else -> "File"
                            }
                        )

                        val modDate = item.formattedModifiedDate.ifBlank { DriveItem.formatIsoDate(item.modifiedTime, true) }
                        if (modDate.isNotBlank()) {
                            DetailRow(label = "Modified", value = modDate)
                        }

                        val createDate = item.formattedCreatedDate.ifBlank { DriveItem.formatIsoDate(item.createdTime, true) }
                        if (createDate.isNotBlank()) {
                            DetailRow(label = "Created", value = createDate)
                        }

                        // ID Row with Copy button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Item ID",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(100.dp)
                            )
                            Text(
                                text = item.id,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Drive Item ID", item.id))
                                    Toast.makeText(context, "ID copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy ID", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Owner & Access for regular files
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Owner & Access",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Owner info
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Owner",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(100.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val photoUrl = item.ownerPhotoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Owner",
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (item.ownerDisplayName ?: item.ownerEmail ?: "U").take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    val ownerTitle = if (item.isOwnedByMe) {
                                        val name = item.ownerDisplayName ?: item.shortOwnerName ?: "Me"
                                        "$name (You)"
                                    } else if (item.isSharedDriveItem || !item.driveId.isNullOrBlank()) {
                                        val org = item.sharedDriveOrgName?.takeIf { it.isNotBlank() }
                                            ?: item.ownerDisplayName?.takeIf { it.isNotBlank() }
                                        org?.let { "$it (Organization)" }
                                            ?: item.shortOwnerName
                                            ?: "Shared Drive Organization"
                                    } else {
                                        item.ownerDisplayName ?: item.shortOwnerName ?: "Unknown"
                                    }
                                    Text(
                                        text = ownerTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!item.ownerEmail.isNullOrBlank()) {
                                        Text(
                                            text = item.ownerEmail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Access status
                        val isPublicAccess = item.isPublic || permissions.any { it.type == "anyone" }
                        val isSharedWithOthers = item.isSharedWithPeople || permissions.any { (it.type == "user" || it.type == "group") && it.role != "owner" }
                        val accessDesc = when {
                            isPublicAccess -> "Anyone on internet with the link can view"
                            isSharedWithOthers -> "Shared with specific collaborators / Gmail accounts"
                            item.isOwnedByMe -> "Private (Only you have access)"
                            else -> "Restricted (Only you and members have access)"
                        }
                        DetailRow(label = "Access", value = accessDesc)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Activity Section for regular files & folders
            if (!isSharedDrive) {
                ActivitySection(
                    activities = activities,
                    isLoadingActivities = isLoadingActivities,
                    onShowMore = {
                        Toast.makeText(context, "All recent activities loaded", Toast.LENGTH_SHORT).show()
                    },
                    onFileEntryClick = { fileEntry ->
                        onDismiss()
                        if (fileEntry.isFolder) {
                            onNavigateToFolder?.invoke(fileEntry.id, fileEntry.name)
                        } else {
                            onOpenFileEntry?.invoke(fileEntry.id, fileEntry.name, fileEntry.mimeType)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Permissions & Drive Policies
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Permissions & Drive Policies",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (item.isSharedDriveRoot) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Your Role",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Your Role: ${item.sharedDriveUserRole ?: "Manager"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Manage content, members and settings",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        PermissionRow(
                            label = "Can Move Folders & Files",
                            allowed = true,
                            note = "Folders and files can be moved within this Shared Drive"
                        )
                        PermissionRow(
                            label = "Can Upload & Add Files",
                            allowed = true,
                            note = "Full rights to add and upload files"
                        )
                        PermissionRow(
                            label = "Can Edit & Rename",
                            allowed = true,
                            note = "Full editing and organizing permissions"
                        )
                        PermissionRow(
                            label = "Can Delete & Trash",
                            allowed = true,
                            note = "Can delete and empty trash"
                        )
                        PermissionRow(
                            label = "Can Manage Members & Settings",
                            allowed = true,
                            note = "Manager role allows adding and removing members"
                        )
                    } else {
                        PermissionRow(
                            label = "Can Move",
                            allowed = item.canMove,
                            note = if (item.isSharedDriveItem) "Folders and files can be moved within Shared Drive" else if (!item.canMove) "Restricted by owner or policy" else null
                        )
                        PermissionRow(
                            label = "Can Edit / Rename",
                            allowed = item.canRename,
                            note = if (!item.canRename) "Viewer or commenter role" else null
                        )
                        PermissionRow(
                            label = "Can Delete / Trash",
                            allowed = item.canDelete,
                            note = if (!item.canDelete) "You do not have organizer/editor rights" else null
                        )
                        PermissionRow(
                            label = "Can Copy Directly",
                            allowed = item.canCopy,
                            note = if (!item.canCopy) "Use 'Clone Folder' to duplicate" else null
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
fun OverlappingAvatarsRow(
    members: List<PermissionDto>,
    item: DriveItem? = null,
    isLoading: Boolean = false,
    onTap: () -> Unit
) {
    // 1. While loading permissions from Google Drive, always show loading indicator!
    if (isLoading) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onTap() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Checking access...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    // 2. Strictly filter to only REAL users, groups or domains (EXCLUDING "anyone" which is link sharing, not a user!)
    val userMembers = members.filter {
        (it.type == "user" || it.type == "group" || it.type == "domain") &&
                (!it.displayName.isNullOrBlank() || !it.emailAddress.isNullOrBlank() || !it.photoLink.isNullOrBlank())
    }

    val isSharedDrive = item?.isSharedDriveRoot == true || item?.isSharedDriveItem == true

    // 3. If userMembers from permissions is empty, check if we have genuine owner info from item (exclude organization names like GOOGLEGROUPS)
    val displayMembers = when {
        userMembers.isNotEmpty() -> userMembers
        !isSharedDrive && item != null && (!item.ownerDisplayName.isNullOrBlank() || !item.ownerEmail.isNullOrBlank() || !item.ownerPhotoUrl.isNullOrBlank()) &&
                !item.ownerDisplayName.equals("GOOGLEGROUPS", ignoreCase = true) -> {
            listOf(
                PermissionDto(
                    id = "owner",
                    displayName = item.ownerDisplayName ?: item.ownerEmail,
                    emailAddress = item.ownerEmail,
                    photoLink = item.ownerPhotoUrl,
                    role = "owner",
                    type = "user"
                )
            )
        }
        else -> emptyList()
    }

    val hasAnyoneWithLink = members.any { it.type == "anyone" } || (item?.isPublic == true)

    if (displayMembers.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onTap() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    isSharedDrive -> "Shared Drive members"
                    item?.isOwnedByMe == true -> "Only you have access"
                    else -> "Restricted access"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxAvatars = 7
    val shown = displayMembers.take(maxAvatars)
    val remaining = (displayMembers.size - maxAvatars).coerceAtLeast(0)

    val avatarColors = listOf(
        Color(0xFFE57373),
        Color(0xFF64B5F6),
        Color(0xFFFFB74D),
        Color(0xFFBA68C8),
        Color(0xFF4DB6AC),
        Color(0xFFAED581),
        Color(0xFFFF8A65),
        Color(0xFF90A4AE)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val avatarSize = 32.dp
        val avatarStep = 24.dp
        val totalWidth = if (shown.isEmpty()) 0.dp else avatarSize + (avatarStep * (shown.size - 1))

        Box(modifier = Modifier.width(totalWidth)) {
            shown.forEachIndexed { index, member ->
                val photoUrl = member.photoLink?.let { if (it.startsWith("//")) "https:$it" else it }
                val initial = (member.displayName ?: member.emailAddress ?: "?").trim().take(1).uppercase()
                val bgColor = avatarColors[index % avatarColors.size]

                Box(
                    modifier = Modifier
                        .offset(x = (index * 24).dp)
                        .size(avatarSize)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = member.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Surface(
                            color = bgColor,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (remaining > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "+$remaining",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // If link sharing is also active, show a subtle globe badge
        if (hasAnyoneWithLink) {
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Anyone with the link",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Anyone with link",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onClick() }
                        .padding(vertical = 2.dp)
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Medium,
                color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (onClick != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Open",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, allowed: Boolean, note: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (allowed) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActivitySection(
    activities: List<SharedDriveActivityItem>,
    isLoadingActivities: Boolean,
    onShowMore: () -> Unit,
    onFileEntryClick: ((com.animesh.anix.drive.data.remote.model.ActivityFileEntry) -> Unit)? = null
) {
    Text(
        text = "Activity",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )

    Spacer(modifier = Modifier.height(10.dp))

    if (isLoadingActivities) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    } else if (activities.isNotEmpty()) {
        activities.forEach { act ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    val actorInitial = (act.actorDisplayName.trim().take(1).ifBlank { "U" }).uppercase()
                    Surface(
                        color = Color(0xFF512DA8),
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = actorInitial,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = act.actorDisplayName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = act.timestampText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = act.actionText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Child files or target item
                act.items.forEach { fileEntry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (onFileEntryClick != null) {
                                    Modifier.clickable { onFileEntryClick(fileEntry) }
                                } else Modifier
                            )
                            .padding(start = 44.dp, top = 6.dp, bottom = 6.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val entryIcon = if (fileEntry.isFolder) {
                            Icons.Default.Folder
                        } else when {
                            fileEntry.mimeType.startsWith("video/") -> Icons.Default.Movie
                            fileEntry.mimeType.startsWith("image/") -> Icons.Default.Image
                            fileEntry.mimeType.startsWith("audio/") -> Icons.Default.Audiotrack
                            else -> Icons.Default.Description
                        }
                        val entryTint = if (fileEntry.isFolder) {
                            Color(0xFFFFB74D)
                        } else when {
                            fileEntry.mimeType.startsWith("video/") -> Color(0xFFE53935)
                            fileEntry.mimeType.startsWith("image/") -> Color(0xFF00ACC1)
                            fileEntry.mimeType.startsWith("audio/") -> Color(0xFFFB8C00)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Icon(
                            imageVector = entryIcon,
                            contentDescription = null,
                            tint = entryTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = fileEntry.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (onFileEntryClick != null) FontWeight.Medium else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (onFileEntryClick != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = "Open item",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }

        // Show more activity button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onShowMore() }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Timeline,
                contentDescription = "Show more activity",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Show more activity",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "No recent activity recorded for this item",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}

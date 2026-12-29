package com.animesh.anix.drive.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.data.download.isApkFile
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.domain.model.DriveItem

/**
 * Authentic Google Drive Item Actions BottomSheet (matching official 3-dots sheet):
 * Displays Google Drive actions or clean read-only Cloudflare Index Worker actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveItemActionsBottomSheet(
    item: DriveItem,
    onDismiss: () -> Unit,
    onClone: () -> Unit,
    onRename: () -> Unit,
    onTrash: () -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit = {},
    onShare: () -> Unit = {},
    onManageAccess: () -> Unit = {},
    onInfo: () -> Unit = {},
    onOpenViewer: () -> Unit = {},
    onToggleStar: () -> Unit = {},
    onAddShortcut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val workerDomains = LocalWorkerDomains.current
    var showWorkerLinkSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (icon, tint) = getItemIconAndColor(item)
    val isStarred = item.starred

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp),
                shape = RoundedCornerShape(2.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            ) {}
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Header: Icon + Name + Subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Surface(
                    color = tint.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subtitle = if (item.isWorkerItem) {
                        val host = item.workerBaseUrl?.removePrefix("https://").orEmpty().ifBlank { "Cloudflare Worker" }
                        if (item.isFolder) {
                            "Worker folder • $host"
                        } else {
                            listOfNotNull(
                                item.formattedSize.ifBlank { null },
                                host
                            ).joinToString(" • ")
                        }
                    } else if (item.isFolder) {
                        "Google Drive folder"
                    } else {
                        listOfNotNull(
                            item.formattedSize.ifBlank { null },
                            item.formattedModifiedDate.ifBlank { item.formattedCreatedDate }.ifBlank { null }
                        ).joinToString(" • ")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            // 2. Open in Viewer & Download (files only)
            if (!item.isFolder && !item.isSharedDriveRoot) {
                DriveActionRow(
                    icon = Icons.Default.Visibility,
                    title = if (item.isApkFile()) "Open Package Details" else "Open in File Viewer",
                    onClick = {
                        onDismiss()
                        onOpenViewer()
                    }
                )
                if (item.canDownload) {
                    DriveActionRow(
                        icon = Icons.Default.Download,
                        title = "Download",
                        testTag = "action_download_${item.id}",
                        onClick = {
                            onDismiss()
                            val app = context.applicationContext as AniXDriveApp
                            app.container.downloadManager.enqueueInBackground(item)
                        }
                    )
                }
            }

            if (item.isWorkerItem) {
                val workerBase = item.workerBaseUrl.orEmpty()
                if (workerBase.isNotBlank()) {
                    if (!item.isFolder) {
                        DriveActionRow(
                            icon = Icons.Default.PlayArrow,
                            title = "Copy Stream Link",
                            iconTint = MaterialTheme.colorScheme.primary,
                            badge = "STREAM",
                            testTag = "action_copy_worker_stream_${item.id}",
                            onClick = {
                                val url = CloudflareWorkerProtocol.buildFileActionUrl(
                                    baseUrl = workerBase,
                                    fileId = item.targetOrSelfId,
                                    fileName = item.name,
                                    nodeIndex = item.workerNodeIndex,
                                    streamMode = true,
                                    includeTimeToken = false
                                )
                                copyWorkerLinkToClipboard(context, "Worker Stream Link", url, "Stream link copied")
                                onDismiss()
                            }
                        )
                        DriveActionRow(
                            icon = Icons.Default.Link,
                            title = "Copy Download Link",
                            testTag = "action_copy_worker_download_${item.id}",
                            onClick = {
                                val url = CloudflareWorkerProtocol.buildFileActionUrl(
                                    baseUrl = workerBase,
                                    fileId = item.targetOrSelfId,
                                    fileName = item.name,
                                    nodeIndex = item.workerNodeIndex,
                                    streamMode = false,
                                    includeTimeToken = false
                                )
                                copyWorkerLinkToClipboard(context, "Worker Download Link", url, "Download link copied")
                                onDismiss()
                            }
                        )
                        DriveActionRow(
                            icon = Icons.Default.Public,
                            title = "Copy Clean Path Link",
                            testTag = "action_copy_worker_clean_${item.id}",
                            onClick = {
                                val segments = CloudflareWorkerProtocol.extractReadableFolderSegments(item.workerPath)
                                val url = CloudflareWorkerProtocol.buildRootlessPathUrl(
                                    baseUrl = workerBase,
                                    folderSegments = segments,
                                    fileName = item.name,
                                    nodeIndex = item.workerNodeIndex,
                                    includeTimeToken = false
                                )
                                copyWorkerLinkToClipboard(context, "Worker Clean Path Link", url, "Clean path link copied")
                                onDismiss()
                            }
                        )
                    } else {
                        DriveActionRow(
                            icon = Icons.Default.Link,
                            title = "Copy Folder Link",
                            testTag = "action_copy_worker_folder_${item.id}",
                            onClick = {
                                copyDriveItemLink(context, item)
                                onDismiss()
                            }
                        )
                    }

                    DriveActionRow(
                        icon = Icons.Default.Tune,
                        title = "Link Options & 2h ?t= Token...",
                        badge = "CF",
                        testTag = "action_worker_link_options_${item.id}",
                        onClick = { showWorkerLinkSheet = true }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            } else {
                // 3. Share
                if (item.canShare && !item.isSharedDriveRoot) {
                    DriveActionRow(
                        icon = Icons.Default.Share,
                        title = "Share",
                        onClick = {
                            onDismiss()
                            onShare()
                        }
                    )
                }

                // 4. Manage Access
                if (item.canShare) {
                    DriveActionRow(
                        icon = Icons.Default.ManageAccounts,
                        title = if (item.isSharedDriveRoot) "Manage Members" else "Manage access",
                        onClick = {
                            onDismiss()
                            onManageAccess()
                        }
                    )
                }

                // 5. Add to Starred
                DriveActionRow(
                    icon = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                    title = if (isStarred) "Remove from starred" else "Add to starred",
                    iconTint = if (isStarred) Color(0xFFFBBC04) else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        onDismiss()
                        onToggleStar()
                    }
                )

                // 6. Copy link
                DriveActionRow(
                    icon = Icons.Default.Link,
                    title = "Copy link",
                    onClick = {
                        copyDriveItemLink(context, item)
                        onDismiss()
                    }
                )

                // 6b. Generate Worker Link (when 1+ Cloudflare Worker domains are configured)
                if (workerDomains.isNotEmpty() && !item.isSharedDriveRoot) {
                    DriveActionRow(
                        icon = Icons.Default.Public,
                        title = "Generate Worker Link...",
                        iconTint = MaterialTheme.colorScheme.primary,
                        badge = "CF",
                        testTag = "action_generate_worker_link_${item.id}",
                        onClick = { showWorkerLinkSheet = true }
                    )
                }

                // 7. ⭐ CROSS-ACCOUNT SERVER-SIDE CLONE
                DriveActionRow(
                    icon = Icons.Default.CloudSync,
                    title = if (item.isFolder) "Cross-Account Clone Folder..." else "Cross-Account Clone File...",
                    iconTint = MaterialTheme.colorScheme.primary,
                    badge = "CLONE",
                    testTag = "action_clone_${item.id}",
                    onClick = {
                        onDismiss()
                        onClone()
                    }
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                // 8. Move
                if (!item.isSharedDriveRoot && item.canMove) {
                    DriveActionRow(
                        icon = Icons.Default.DriveFileMove,
                        title = "Move",
                        onClick = {
                            onDismiss()
                            onMove()
                        }
                    )
                }

                // 9. Make a copy (Google Drive standard file copy)
                if (!item.isFolder && !item.isSharedDriveRoot && item.canCopy) {
                    DriveActionRow(
                        icon = Icons.Default.ContentCopy,
                        title = "Make a copy",
                        onClick = {
                            onDismiss()
                            onCopy()
                        }
                    )
                }

                // 10. Rename
                if (item.canRename) {
                    DriveActionRow(
                        icon = Icons.Default.Edit,
                        title = "Rename",
                        onClick = {
                            onDismiss()
                            onRename()
                        }
                    )
                }

                // 11. Folder colour (if folder)
                if (item.isFolder) {
                    DriveActionRow(
                        icon = Icons.Default.Palette,
                        title = "Folder colour",
                        onClick = {
                            Toast.makeText(context, "Folder colour is set to standard Drive grey", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // 12. Add shortcut to Drive
                DriveActionRow(
                    icon = Icons.Default.AddLocationAlt,
                    title = "Add shortcut to Drive",
                    onClick = {
                        onDismiss()
                        onAddShortcut()
                    }
                )

                // 13. Details & activity (View information)
                DriveActionRow(
                    icon = Icons.Default.Info,
                    title = "Details & activity",
                    onClick = {
                        onDismiss()
                        onInfo()
                    }
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                // 14. Move to Trash / Remove
                if (!item.isSharedDriveRoot && item.canDelete) {
                    DriveActionRow(
                        icon = Icons.Default.Delete,
                        title = "Move to Trash",
                        iconTint = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        onClick = {
                            onDismiss()
                            onTrash()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showWorkerLinkSheet) {
        WorkerLinkGeneratorSheet(
            item = item,
            workerDomains = workerDomains,
            onDismiss = {
                showWorkerLinkSheet = false
                onDismiss()
            }
        )
    }
}

@Composable
private fun DriveActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    badge: String? = null,
    testTag: String? = null
) {
    val rowModifier = if (testTag != null) {
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 20.dp, vertical = 13.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = rowModifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(18.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (badge != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

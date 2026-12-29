package com.animesh.anix.drive.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.theme.LocalStudioDesign

/**
 * Provides configured Cloudflare Index Worker domains across Explorer, Recent, Starred, and Search
 * so both Worker items and Google Drive items can generate clean Worker links.
 */
val LocalWorkerDomains = compositionLocalOf<List<DriveAccount>> { emptyList() }

internal fun copyWorkerLinkToClipboard(
    context: Context,
    label: String,
    url: String,
    toastMessage: String = "Worker link copied to clipboard"
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

internal fun shareWorkerLink(context: Context, title: String, url: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, url)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share Worker Link"))
    }
}

internal fun buildWorkerLinkForDomain(
    item: DriveItem,
    domain: DriveAccount,
    streamMode: Boolean,
    includeTimeToken: Boolean
): String? {
    val baseUrl = domain.workerBaseUrl?.takeIf { it.isNotBlank() }
        ?: item.workerBaseUrl?.takeIf { it.isNotBlank() }
        ?: return null

    if (item.isFolder) {
        return if (item.isWorkerItem && !item.workerPath.isNullOrBlank()) {
            CloudflareWorkerProtocol.buildShareableFolderUrlFromPath(
                baseUrl = baseUrl,
                folderPath = item.workerPath,
                includeTimeToken = includeTimeToken
            )
        } else {
            CloudflareWorkerProtocol.buildShareableFolderUrl(
                baseUrl = baseUrl,
                rootPrefix = domain.workerRootPrefix,
                folderNames = listOf(item.name),
                includeTimeToken = includeTimeToken
            )
        }
    }

    val targetId = item.targetOrSelfId
    val nodeIdx = if (item.isWorkerItem) {
        item.workerNodeIndex ?: domain.workerLastNodeIndex
    } else {
        domain.workerLastNodeIndex
    }
    return CloudflareWorkerProtocol.buildFileActionUrl(
        baseUrl = baseUrl,
        fileId = targetId,
        fileName = item.name,
        nodeIndex = nodeIdx,
        streamMode = streamMode,
        includeTimeToken = includeTimeToken
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerLinkGeneratorSheet(
    item: DriveItem,
    workerDomains: List<DriveAccount>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studio = LocalStudioDesign.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val matchingDomain = remember(item, workerDomains) {
        if (item.isWorkerItem) {
            workerDomains.firstOrNull { it.id == item.workerId || it.workerBaseUrl == item.workerBaseUrl }
                ?: item.workerBaseUrl?.let { base ->
                    DriveAccount(
                        id = item.workerId ?: "worker_inline",
                        email = base.removePrefix("https://"),
                        displayName = base.removePrefix("https://"),
                        photoUrl = null,
                        isActive = true,
                        sourceType = com.animesh.anix.drive.domain.model.AccountSourceType.CLOUDFLARE_WORKER,
                        workerBaseUrl = base,
                        workerLastNodeIndex = item.workerNodeIndex ?: 0
                    )
                }
        } else {
            workerDomains.firstOrNull()
        }
    }

    var selectedDomainId by remember(matchingDomain, workerDomains) {
        mutableStateOf(matchingDomain?.id ?: workerDomains.firstOrNull()?.id)
    }
    var includeTimeToken by remember { mutableStateOf(false) }

    val activeDomain = remember(selectedDomainId, workerDomains, matchingDomain) {
        workerDomains.firstOrNull { it.id == selectedDomainId } ?: matchingDomain
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.testTag("worker_link_generator_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (item.isWorkerItem) "Cloudflare Worker Links" else "Generate Worker Link",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!item.isWorkerItem && workerDomains.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select Worker Domain",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    workerDomains.forEach { domain ->
                        val isSelected = domain.id == activeDomain?.id
                        Surface(
                            onClick = { selectedDomainId = domain.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                studio.unselectedCardColor
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else studio.cardBorderColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("worker_domain_pick_${domain.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = domain.displayName.ifBlank { domain.email },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${domain.workerBaseUrl.orEmpty()} • Root ${domain.workerRootPrefix}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (activeDomain != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = activeDomain.workerBaseUrl ?: activeDomain.email,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Anti-leech 2h token toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { includeTimeToken = !includeTimeToken }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include 2-hour anti-leech token (?t=)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Adds a fresh timestamp parameter for Workers with strict link expiry",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = includeTimeToken,
                        onCheckedChange = { includeTimeToken = it },
                        modifier = Modifier.testTag("switch_worker_time_token")
                    )
                }
            }

            // Security assurance banner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Generated links never include stored Admin keys.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (activeDomain == null) {
                Text(
                    text = "No Cloudflare Worker domain available. Add one in Accounts first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (item.isFolder) {
                val folderUrl = buildWorkerLinkForDomain(
                    item = item,
                    domain = activeDomain,
                    streamMode = false,
                    includeTimeToken = includeTimeToken
                ).orEmpty()

                if (!item.isWorkerItem) {
                    Text(
                        text = "Folder links encode this folder under ${activeDomain.workerRootPrefix}. Best used when this folder sits at the Worker's selected drive root.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                WorkerLinkPreviewCard(
                    title = "Folder Link",
                    icon = Icons.Default.Folder,
                    url = folderUrl,
                    copyTag = "btn_copy_worker_folder_link",
                    onCopy = {
                        copyWorkerLinkToClipboard(context, "Worker Folder Link", folderUrl, "Folder link copied")
                        onDismiss()
                    },
                    onShare = {
                        shareWorkerLink(context, item.name, folderUrl)
                        onDismiss()
                    }
                )
            } else {
                val streamUrl = buildWorkerLinkForDomain(
                    item = item,
                    domain = activeDomain,
                    streamMode = true,
                    includeTimeToken = includeTimeToken
                ).orEmpty()
                val downloadUrl = buildWorkerLinkForDomain(
                    item = item,
                    domain = activeDomain,
                    streamMode = false,
                    includeTimeToken = includeTimeToken
                ).orEmpty()
                val cleanPathUrl = remember(item, activeDomain, includeTimeToken) {
                    val base = activeDomain.workerBaseUrl?.takeIf { it.isNotBlank() }
                        ?: item.workerBaseUrl?.takeIf { it.isNotBlank() }
                    if (base.isNullOrBlank()) {
                        ""
                    } else {
                        val segments = if (item.isWorkerItem) {
                            CloudflareWorkerProtocol.extractReadableFolderSegments(item.workerPath)
                        } else {
                            CloudflareWorkerProtocol.splitSubpathSegments(activeDomain.workerCustomStartPath)
                        }
                        CloudflareWorkerProtocol.buildRootlessPathUrl(
                            baseUrl = base,
                            folderSegments = segments,
                            fileName = item.name,
                            nodeIndex = item.workerNodeIndex ?: activeDomain.workerSelectedNodeIndex,
                            includeTimeToken = includeTimeToken
                        )
                    }
                }

                WorkerLinkPreviewCard(
                    title = "Stream Link (mode=stream)",
                    icon = Icons.Default.PlayArrow,
                    url = streamUrl,
                    copyTag = "btn_copy_worker_stream_link",
                    isPrimary = true,
                    onCopy = {
                        copyWorkerLinkToClipboard(context, "Worker Stream Link", streamUrl, "Stream link copied")
                        onDismiss()
                    },
                    onShare = {
                        shareWorkerLink(context, item.name, streamUrl)
                        onDismiss()
                    }
                )

                WorkerLinkPreviewCard(
                    title = "Download Link (?a=download)",
                    icon = Icons.Default.Download,
                    url = downloadUrl,
                    copyTag = "btn_copy_worker_download_link",
                    isPrimary = false,
                    onCopy = {
                        copyWorkerLinkToClipboard(context, "Worker Download Link", downloadUrl, "Download link copied")
                        onDismiss()
                    },
                    onShare = {
                        shareWorkerLink(context, item.name, downloadUrl)
                        onDismiss()
                    }
                )

                if (cleanPathUrl.isNotBlank()) {
                    WorkerLinkPreviewCard(
                        title = "Clean Path Link (No /0:)",
                        icon = Icons.Default.Link,
                        url = cleanPathUrl,
                        copyTag = "btn_copy_worker_clean_path_link",
                        isPrimary = false,
                        onCopy = {
                            copyWorkerLinkToClipboard(context, "Worker Clean Path Link", cleanPathUrl, "Clean path link copied")
                            onDismiss()
                        },
                        onShare = {
                            shareWorkerLink(context, item.name, cleanPathUrl)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkerLinkPreviewCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    url: String,
    copyTag: String,
    isPrimary: Boolean = true,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val studio = LocalStudioDesign.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = studio.unselectedCardColor,
        border = BorderStroke(1.dp, studio.cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = url,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPrimary) {
                    Button(
                        onClick = onCopy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(copyTag),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                } else {
                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(copyTag),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share link",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

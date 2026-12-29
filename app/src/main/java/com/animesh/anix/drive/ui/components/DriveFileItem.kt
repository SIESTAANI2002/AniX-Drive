package com.animesh.anix.drive.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import kotlin.math.min
import kotlin.math.roundToInt

data class DownloadCardActions(
    val onPause: (String) -> Unit,
    val onResume: (String) -> Unit,
    val onCancelDelete: (String) -> Unit
)

val LocalActiveDownloadsMap = compositionLocalOf<Map<String, DownloadTask>> { emptyMap() }
val LocalCompletedDownloadsMap = compositionLocalOf<Map<String, DownloadTask>> { emptyMap() }
val LocalDownloadCardActions = compositionLocalOf<DownloadCardActions?> { null }

private fun DownloadStatus.isActiveCardDownload(): Boolean =
    this == DownloadStatus.DOWNLOADING ||
        this == DownloadStatus.QUEUED ||
        this == DownloadStatus.PAUSED

@Composable
private fun InlineCardDownloadBar(
    itemId: String,
    activeDownload: DownloadTask,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val actions = LocalDownloadCardActions.current
    val isPaused = activeDownload.status == DownloadStatus.PAUSED
    val isQueued = activeDownload.status == DownloadStatus.QUEUED
    val barColor = if (isPaused) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val statusText = when {
        isPaused -> "Paused • ${activeDownload.progressPercent}%"
        isQueued -> "Queued"
        else -> "${activeDownload.progressPercent}%"
    }
    val fraction = activeDownload.progressFraction

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("file_download_bar_$itemId"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            if (fraction != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = fraction.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 220),
                    label = "CardLinearDownloadProgress_$itemId"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        IconButton(
            onClick = {
                if (isPaused) {
                    actions?.onResume?.invoke(activeDownload.id)
                } else {
                    actions?.onPause?.invoke(activeDownload.id)
                }
            },
            modifier = Modifier.testTag("file_download_pause_resume_$itemId")
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = if (isPaused) "Resume download" else "Pause download",
                tint = barColor,
                modifier = Modifier.size(18.dp)
            )
        }

        IconButton(
            onClick = {
                actions?.onCancelDelete?.invoke(activeDownload.id)
            },
            modifier = Modifier.testTag("file_download_cancel_$itemId")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel and delete download",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ShapeAdaptiveStorageRing(
    fraction: Float,
    iconShape: RoundedCornerShape,
    progressColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 3.dp
) {
    val clampedTarget = fraction.coerceIn(0f, 1f)
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(clampedTarget) {
        animTarget = clampedTarget
    }
    val animatedFraction by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "SharedDriveRingProgress"
    )
    val percentInt = (clampedTarget * 100f).roundToInt()

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Shared Drive storage $percentInt% used"
        }
    ) {
        val strokePx = strokeWidth.toPx()
        val pad = strokePx / 2f
        val w = size.width
        val h = size.height
        val usableW = (w - 2f * pad).coerceAtLeast(1f)
        val usableH = (h - 2f * pad).coerceAtLeast(1f)
        val maxRadius = min(usableW, usableH) / 2f

        val rawShapeRadius = iconShape.topStart.toPx(size, this)
        val isCircular = rawShapeRadius >= (min(w, h) * 0.45f)
        val r = if (isCircular) {
            maxRadius
        } else {
            rawShapeRadius.coerceIn(2f, maxRadius)
        }

        val fullPath = Path().apply {
            val midX = w / 2f
            moveTo(midX, pad)
            if (r >= maxRadius - 0.5f) {
                arcTo(
                    rect = Rect(pad, pad, w - pad, h - pad),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 359.9f,
                    forceMoveTo = false
                )
            } else {
                lineTo(w - pad - r, pad)
                arcTo(
                    rect = Rect(w - pad - 2f * r, pad, w - pad, pad + 2f * r),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(w - pad, h - pad - r)
                arcTo(
                    rect = Rect(w - pad - 2f * r, h - pad - 2f * r, w - pad, h - pad),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(pad + r, h - pad)
                arcTo(
                    rect = Rect(pad, h - pad - 2f * r, pad + 2f * r, h - pad),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(pad, pad + r)
                arcTo(
                    rect = Rect(pad, pad, pad + 2f * r, pad + 2f * r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }
        }

        val strokeStyle = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        drawPath(
            path = fullPath,
            color = trackColor,
            style = strokeStyle
        )

        if (animatedFraction > 0.002f) {
            val pathMeasure = PathMeasure()
            pathMeasure.setPath(fullPath, forceClosed = false)
            val progressPath = Path()
            val stopDist = (pathMeasure.length * animatedFraction.coerceIn(0f, 1f))
                .coerceAtLeast(1f)
            pathMeasure.getSegment(
                startDistance = 0f,
                stopDistance = stopDist,
                destination = progressPath,
                startWithMoveTo = true
            )
            drawPath(
                path = progressPath,
                color = progressColor,
                style = strokeStyle
            )
        }
    }
}

@Composable
private fun SharedDriveStorageTooltip(
    item: DriveItem,
    expanded: Boolean,
    onDismiss: () -> Unit,
    ringColor: Color
) {
    val percentInt = (item.sharedDriveStorageFraction * 100f).roundToInt()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .width(236.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("shared_drive_storage_tooltip_${item.id}"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.sharedDriveOrgName?.let { "$it • Storage" } ?: "Shared Drive Storage",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Used: ${item.sharedDriveUsedText} • Free: ${item.sharedDriveFreeText}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = ringColor
            )
            LinearProgressIndicator(
                progress = { item.sharedDriveStorageFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = ringColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                text = "Tier: ${item.sharedDriveQuotaText} ($percentInt% used)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

val ColorSharedDrive = Color(0xFF00897B)
val ColorSharedWithMe = Color(0xFF7E57C2)

fun copyDriveItemLink(context: Context, item: DriveItem) {
    val workerBase = item.workerBaseUrl?.takeIf { it.isNotBlank() }
    val link = if (item.isWorkerItem && workerBase != null) {
        if (item.isFolder) {
            com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol.buildShareableFolderUrlFromPath(
                baseUrl = workerBase,
                folderPath = item.workerPath ?: "/",
                includeTimeToken = false
            )
        } else {
            com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol.buildFileActionUrl(
                baseUrl = workerBase,
                fileId = item.targetOrSelfId,
                fileName = item.name,
                nodeIndex = item.workerNodeIndex,
                streamMode = false,
                includeTimeToken = false
            )
        }
    } else if (item.isFolder) {
        "https://drive.google.com/drive/folders/${item.id}?usp=sharing"
    } else {
        "https://drive.google.com/file/d/${item.id}/view?usp=sharing"
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = ClipData.newPlainText(if (item.isWorkerItem) "Worker Link" else "Drive Link", link)
    clipboard?.setPrimaryClip(clip)
    Toast.makeText(
        context,
        if (item.isWorkerItem) "Worker link copied to clipboard" else "Link copied to clipboard",
        Toast.LENGTH_SHORT
    ).show()
}

@Composable
fun getItemIconAndColor(item: DriveItem): Pair<ImageVector, Color> {
    val studio = LocalStudioDesign.current
    if (item.isSharedDriveRoot) {
        return studio.sharedDriveIcon to studio.sharedDriveColor
    }
    if (item.isFolder) {
        return when {
            item.isSharedDriveItem -> studio.folderIcon to studio.sharedDriveColor
            item.isSharedWithMeItem && !item.isOwnedByMe -> studio.sharedFolderIcon to studio.sharedWithMeColor
            else -> studio.folderIcon to studio.folderColor
        }
    }
    val ext = item.fileExtension.lowercase()
    val mime = item.mimeType.lowercase()

    return when {
        // Video files (mp4, mkv, avi, webm, mov, flv, ts, m4v, etc.)
        ext in listOf("mp4", "mkv", "avi", "webm", "mov", "flv", "3gp", "ts", "m4v", "wmv", "vob", "ogv") ||
                mime.startsWith("video/") -> {
            studio.videoIcon to studio.videoColor
        }
        // Audio files (mp3, wav, flac, m4a, aac, ogg, etc.)
        ext in listOf("mp3", "wav", "m4a", "aac", "flac", "ogg", "wma", "opus", "mid", "midi") ||
                mime.startsWith("audio/") -> {
            studio.audioIcon to studio.audioColor
        }
        // Image files (jpg, jpeg, png, gif, webp, svg, etc.)
        ext in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "ico", "heic", "tiff") ||
                mime.startsWith("image/") -> {
            studio.imageIcon to studio.imageColor
        }
        // PDF files
        ext == "pdf" || mime == "application/pdf" -> {
            studio.pdfIcon to studio.pdfColor
        }
        // Documents / Word files (doc, docx, odt, rtf)
        ext in listOf("doc", "docx", "odt", "rtf", "pages") ||
                mime.contains("document") || mime.contains("word") -> {
            studio.docIcon to studio.docColor
        }
        // Spreadsheets / Excel files (xls, xlsx, csv, ods)
        ext in listOf("xls", "xlsx", "ods", "csv", "numbers") ||
                mime.contains("spreadsheet") || mime.contains("sheet") -> {
            studio.sheetIcon to studio.sheetColor
        }
        // Presentation / PowerPoint files (ppt, pptx, odp)
        ext in listOf("ppt", "pptx", "odp", "keynote") ||
                mime.contains("presentation") || mime.contains("powerpoint") -> {
            studio.slideIcon to studio.slideColor
        }
        // Android APK packages
        ext == "apk" || mime.contains("android.package-archive") -> {
            studio.apkIcon to studio.apkColor
        }
        // Archive files (zip, rar, 7z, tar, etc.)
        ext in listOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "tgz") ||
                mime.contains("zip") || mime.contains("tar") || mime.contains("compressed") -> {
            studio.archiveIcon to studio.archiveColor
        }
        // Code / Programming files
        ext in listOf("kt", "java", "py", "js", "ts", "html", "css", "c", "cpp", "h", "cs", "php", "rb", "go", "rs", "swift", "sh", "json", "xml", "yaml", "yml", "sql", "gradle") ||
                mime.contains("javascript") || mime.contains("json") || mime.contains("xml") -> {
            studio.codeIcon to studio.codeColor
        }
        // Text / Markdown files
        ext in listOf("txt", "log", "md", "ini", "conf", "env", "properties") ||
                mime.startsWith("text/") -> {
            studio.textIcon to studio.textColor
        }
        else -> {
            studio.otherIcon to studio.otherColor
        }
    }
}

@Composable
fun getFileTypeIconAndColor(type: DriveFileType): Pair<ImageVector, Color> {
    val studio = LocalStudioDesign.current
    return when (type) {
        DriveFileType.FOLDER -> studio.folderIcon to studio.folderColor
        DriveFileType.PDF -> studio.pdfIcon to studio.pdfColor
        DriveFileType.DOCUMENT -> studio.docIcon to studio.docColor
        DriveFileType.SPREADSHEET -> studio.sheetIcon to studio.sheetColor
        DriveFileType.PRESENTATION -> studio.slideIcon to studio.slideColor
        DriveFileType.IMAGE -> studio.imageIcon to studio.imageColor
        DriveFileType.VIDEO -> studio.videoIcon to studio.videoColor
        DriveFileType.AUDIO -> studio.audioIcon to studio.audioColor
        DriveFileType.ARCHIVE -> studio.archiveIcon to studio.archiveColor
        DriveFileType.CODE -> studio.codeIcon to studio.codeColor
        DriveFileType.CAD -> Icons.Default.Architecture to Color(0xFF7986CB)
        DriveFileType.OTHER -> studio.otherIcon to studio.otherColor
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DriveFileListItem(
    item: DriveItem,
    onClick: () -> Unit,
    onCloneClick: () -> Unit,
    onRenameClick: () -> Unit,
    onTrashClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isLastOpened: Boolean = false,
    isSelectionMode: Boolean = false,
    isSharedWithMeTab: Boolean = false,
    onOpenViewerClick: () -> Unit = {},
    onManageAccessClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onMoveClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onToggleStarClick: () -> Unit = {},
    onAddShortcutClick: () -> Unit = {},
    showTrailingIcon: Boolean = true,
    showFullNames: Boolean = false,
    enabled: Boolean = true
) {
    var showActionSheet by remember { mutableStateOf(false) }
    val (icon, tint) = getItemIconAndColor(item)
    val studio = LocalStudioDesign.current
    val cardShape = RoundedCornerShape(studio.cardCornerRadius)

    val baseModifier = modifier.fillMaxWidth().let {
        if (enabled) it else it.alpha(0.5f)
    }

    val cardModifier = baseModifier
        .clip(cardShape)
        .combinedClickable(
            onClick = { if (enabled) { if (isSelectionMode) onToggleSelect() else onClick() } },
            onLongClick = { if (enabled) { if (!isSelectionMode) onLongClick() else onToggleSelect() } }
        )
        .testTag("file_item_${item.id}")

    val context = LocalContext.current
    val defaultContainerColor = when {
        isSelected -> studio.selectedCardColor
        isLastOpened -> studio.lastOpenedCardColor
        else -> studio.unselectedCardColor
    }
    val cardBorder = when {
        isSelected -> BorderStroke(studio.activeBorderWidth, MaterialTheme.colorScheme.primary)
        isLastOpened -> BorderStroke(studio.activeBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
        studio.cardBorderWidth > 0.dp -> BorderStroke(studio.cardBorderWidth, studio.cardBorderColor)
        else -> null
    }
    val iconBorder = if (studio.iconContainerBorderWidth > 0.dp) {
        BorderStroke(studio.iconContainerBorderWidth, tint.copy(alpha = 0.45f))
    } else null

    val activeDownload = (LocalActiveDownloadsMap.current[item.targetOrSelfId]
        ?: LocalActiveDownloadsMap.current[item.id])
        ?.takeIf { it.status.isActiveCardDownload() }
    val completedTask = LocalCompletedDownloadsMap.current[item.targetOrSelfId]
        ?: LocalCompletedDownloadsMap.current[item.id]
    val isOfflineAvailable = !item.isFolder && activeDownload == null && completedTask != null

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(
            containerColor = defaultContainerColor
        ),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = cardShape
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox indicator when in selection mode
            if (isSelectionMode) {
                IconButton(
                    onClick = onToggleSelect
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Deselect" else "Select",
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }

            // The File/Folder Icon with corner badges (plus theme-shape-adaptive storage ring for Shared Drives)
            Box(contentAlignment = Alignment.Center) {
                if (item.isSharedDriveRoot) {
                    var showListStorageTooltip by remember(item.id) { mutableStateOf(false) }
                    val storageFraction = item.sharedDriveStorageFraction
                    val ringColor = when {
                        storageFraction >= 0.90f -> Color(0xFFE53935)
                        storageFraction >= 0.70f -> Color(0xFFFB8C00)
                        else -> tint
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(studio.iconContainerShape)
                            .clickable { showListStorageTooltip = true }
                            .testTag("shared_drive_ring_button_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        ShapeAdaptiveStorageRing(
                            fraction = storageFraction,
                            iconShape = studio.iconContainerShape,
                            progressColor = ringColor,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (studio.isDark) 0.18f else 0.14f),
                            strokeWidth = 3.2.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("shared_drive_storage_ring_${item.id}")
                        )
                        if (!item.thumbnailLink.isNullOrBlank()) {
                            AsyncImage(
                                model = item.thumbnailLink,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(studio.iconContainerShape)
                            )
                        } else {
                            Surface(
                                color = tint.copy(alpha = studio.iconContainerFillAlpha),
                                shape = studio.iconContainerShape,
                                border = iconBorder,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = item.mimeType,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        SharedDriveStorageTooltip(
                            item = item,
                            expanded = showListStorageTooltip,
                            onDismiss = { showListStorageTooltip = false },
                            ringColor = ringColor
                        )
                    }
                } else {
                    Surface(
                        color = tint.copy(alpha = studio.iconContainerFillAlpha),
                        shape = studio.iconContainerShape,
                        border = iconBorder,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = item.mimeType,
                                tint = tint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // 1. Shared Drive corner badge: Distinctive group badge
                if (item.isSharedDriveRoot || item.isSharedDriveItem) {
                    Surface(
                        color = Color(0xFF004D40),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(19.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = "Shared Drive",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
                // 2. Shared with me tab or item (owned by someone else): show sharer profile picture or purple person badge
                else if (isSharedWithMeTab || (item.isSharedWithMeItem && !item.isOwnedByMe)) {
                    val photoUrl = item.ownerPhotoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                    val badgeModifier = Modifier
                        .size(19.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)

                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = item.shortOwnerName ?: "Sharer Profile",
                            modifier = badgeModifier
                        )
                    } else {
                        Surface(
                            color = ColorSharedWithMe,
                            modifier = badgeModifier
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Shared With Me",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Shortcut corner badge (matching screenshot)
                if (item.isShortcut) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(17.dp)
                            .align(Alignment.BottomStart)
                            .offset(x = (-3).dp, y = 3.dp)
                            .border(1.2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Shortcut,
                                contentDescription = "Shortcut",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
            ) {
                Row(
                    verticalAlignment = if (showFullNames) Alignment.Top else Alignment.CenterVertically
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected || isLastOpened) FontWeight.Bold else FontWeight.Medium,
                        maxLines = if (showFullNames) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOfflineAvailable && !isSelectionMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(studio.badgeCornerRadius),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("file_offline_badge_${item.id}")
                        ) {
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isLastOpened && !isSelectionMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(studio.badgeCornerRadius),
                            border = BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("last_opened_mark_${item.id}")
                        ) {
                            Text(
                                text = "Last",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))

                if (item.isSharedDriveRoot) {
                    val subtitleText = item.sharedDriveSubtitle.ifBlank {
                        listOfNotNull(
                            if (item.sharedDriveGroupsCount > 0) "${item.sharedDriveGroupsCount} group${if (item.sharedDriveGroupsCount > 1) "s" else ""}" else null,
                            if (item.sharedDrivePeopleCount > 0) "${item.sharedDrivePeopleCount} people" else null,
                            item.sharedDriveOrgName?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ").ifBlank { "Shared Drive" }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSharedWithMeTab && !item.shortOwnerName.isNullOrBlank()) {
                            Text(
                                text = item.shortOwnerName!!,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        if (item.formattedSize.isNotBlank()) {
                            Text(
                                text = item.formattedSize,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val dateText = item.formattedModifiedDate.ifBlank { item.formattedCreatedDate }
                        if (dateText.isNotBlank()) {
                            if (item.formattedSize.isNotBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.isWorkerItem && item.workerNodeIndex != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            val hostTag = remember(item.workerBaseUrl) {
                                item.workerBaseUrl
                                    ?.removePrefix("https://")
                                    ?.removePrefix("http://")
                                    ?.substringBefore("/")
                                    ?.substringBefore(".")
                                    ?.take(8)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (!hostTag.isNullOrBlank()) "$hostTag • N${item.workerNodeIndex}" else "N${item.workerNodeIndex}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Starred Icon
                        if (item.starred) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Starred",
                                tint = Color(0xFFFBBC04),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Anyone with link -> Public Icon (Globe)
                        if (item.isPublic) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Public / Anyone with link",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Multiple Gmail accounts / people added -> Multi People Icon
                        if (item.isSharedWithPeople) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = "Shared with people",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (!isSelectionMode && showTrailingIcon) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { copyDriveItemLink(context, item) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = "Copy Link",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = { showActionSheet = true },
                        modifier = Modifier.testTag("btn_menu_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showActionSheet) {
                        DriveItemActionsBottomSheet(
                            item = item,
                            onDismiss = { showActionSheet = false },
                            onClone = onCloneClick,
                            onRename = onRenameClick,
                            onTrash = onTrashClick,
                            onMove = onMoveClick,
                            onCopy = onCopyClick,
                            onShare = onShareClick,
                            onManageAccess = onManageAccessClick,
                            onInfo = onInfoClick,
                            onOpenViewer = onOpenViewerClick,
                            onToggleStar = onToggleStarClick,
                            onAddShortcut = onAddShortcutClick
                        )
                    }
            }
        }
    }
        if (activeDownload != null) {
            InlineCardDownloadBar(
                itemId = item.id,
                activeDownload = activeDownload,
                compact = false,
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 6.dp)
            )
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DriveFileGridItem(
    item: DriveItem,
    onClick: () -> Unit,
    onCloneClick: () -> Unit,
    onRenameClick: () -> Unit,
    onTrashClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isLastOpened: Boolean = false,
    isSelectionMode: Boolean = false,
    isSharedWithMeTab: Boolean = false,
    onOpenViewerClick: () -> Unit = {},
    onManageAccessClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onMoveClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onToggleStarClick: () -> Unit = {},
    onAddShortcutClick: () -> Unit = {},
    showTrailingIcon: Boolean = true,
    showFullNames: Boolean = false,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    var showActionSheet by remember { mutableStateOf(false) }
    val (icon, tint) = getItemIconAndColor(item)
    val studio = LocalStudioDesign.current
    val gridShape = RoundedCornerShape(studio.cardCornerRadius + 2.dp)

    val baseModifier = modifier.fillMaxWidth().let {
        if (enabled) it else it.alpha(0.5f)
    }

    val cardModifier = baseModifier
        .clip(gridShape)
        .combinedClickable(
            onClick = { if (enabled) { if (isSelectionMode) onToggleSelect() else onClick() } },
            onLongClick = { if (enabled) { if (!isSelectionMode) onLongClick() else onToggleSelect() } }
        )
        .testTag("file_grid_item_${item.id}")

    val defaultGridContainerColor = when {
        isSelected -> studio.selectedCardColor
        isLastOpened -> studio.lastOpenedCardColor
        else -> studio.unselectedCardColor
    }
    val gridBorder = when {
        isSelected -> BorderStroke(studio.activeBorderWidth, MaterialTheme.colorScheme.primary)
        isLastOpened -> BorderStroke(studio.activeBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
        studio.cardBorderWidth > 0.dp -> BorderStroke(studio.cardBorderWidth, studio.cardBorderColor)
        else -> null
    }
    val iconBorder = if (studio.iconContainerBorderWidth > 0.dp) {
        BorderStroke(studio.iconContainerBorderWidth, tint.copy(alpha = 0.45f))
    } else null

    val gridActiveDownload = (LocalActiveDownloadsMap.current[item.targetOrSelfId]
        ?: LocalActiveDownloadsMap.current[item.id])
        ?.takeIf { it.status.isActiveCardDownload() }
    val gridCompletedTask = LocalCompletedDownloadsMap.current[item.targetOrSelfId]
        ?: LocalCompletedDownloadsMap.current[item.id]
    val gridOfflineAvailable = !item.isFolder && gridActiveDownload == null && gridCompletedTask != null

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(
            containerColor = defaultGridContainerColor
        ),
        border = gridBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = gridShape
    ) {
        // Unified Grid Item Layout: 124dp visual preview on top + details below
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Preview Area (124dp) - Consistent across folders, videos, images, and files
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                if (item.isFolder) {
                    var showGridStorageTooltip by remember(item.id) { mutableStateOf(false) }
                    val gridStorageFraction = item.sharedDriveStorageFraction
                    val gridRingColor = when {
                        gridStorageFraction >= 0.90f -> Color(0xFFE53935)
                        gridStorageFraction >= 0.70f -> Color(0xFFFB8C00)
                        else -> tint
                    }
                    if (item.isSharedDriveRoot && !item.thumbnailLink.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailLink,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                                .minimumInteractiveComponentSize()
                                .clip(studio.iconContainerShape)
                                .clickable { showGridStorageTooltip = true }
                                .testTag("shared_drive_ring_button_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                shape = studio.iconContainerShape,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    ShapeAdaptiveStorageRing(
                                        fraction = gridStorageFraction,
                                        iconShape = studio.iconContainerShape,
                                        progressColor = gridRingColor,
                                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (studio.isDark) 0.18f else 0.14f),
                                        strokeWidth = 2.8.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(2.dp)
                                            .testTag("shared_drive_storage_ring_${item.id}")
                                    )
                                    Text(
                                        text = "${(gridStorageFraction * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            SharedDriveStorageTooltip(
                                item = item,
                                expanded = showGridStorageTooltip,
                                onDismiss = { showGridStorageTooltip = false },
                                ringColor = gridRingColor
                            )
                        }
                    } else {
                        Surface(
                            color = tint.copy(alpha = studio.iconContainerFillAlpha * 0.85f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(if (item.isSharedDriveRoot) 74.dp else 62.dp)
                                        .then(
                                            if (item.isSharedDriveRoot) {
                                                Modifier
                                                    .clip(studio.iconContainerShape)
                                                    .clickable { showGridStorageTooltip = true }
                                                    .testTag("shared_drive_ring_button_${item.id}")
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isSharedDriveRoot) {
                                        ShapeAdaptiveStorageRing(
                                            fraction = gridStorageFraction,
                                            iconShape = studio.iconContainerShape,
                                            progressColor = gridRingColor,
                                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (studio.isDark) 0.18f else 0.14f),
                                            strokeWidth = 3.2.dp,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("shared_drive_storage_ring_${item.id}")
                                        )
                                    }
                                    Surface(
                                        color = tint.copy(alpha = (studio.iconContainerFillAlpha + 0.08f).coerceAtMost(0.30f)),
                                        shape = studio.iconContainerShape,
                                        border = iconBorder,
                                        modifier = Modifier.size(if (item.isSharedDriveRoot) 58.dp else 62.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = item.mimeType,
                                                tint = tint,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    if (item.isSharedDriveRoot) {
                                        SharedDriveStorageTooltip(
                                            item = item,
                                            expanded = showGridStorageTooltip,
                                            onDismiss = { showGridStorageTooltip = false },
                                            ringColor = gridRingColor
                                        )
                                    }
                                }

                                if (item.isSharedDriveRoot || item.isSharedDriveItem) {
                                    Surface(
                                        color = studio.sharedDriveColor,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.BottomEnd)
                                            .offset(x = (-34).dp, y = (-24).dp)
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
                                }
                            }
                        }
                    }

                    // Bottom-left "FOLDER" badge
                    Surface(
                        color = tint,
                        shape = RoundedCornerShape(studio.badgeCornerRadius),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = if (item.isSharedDriveRoot) "DRIVE" else "FOLDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    // File Preview
                    if (!item.thumbnailLink.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailLink,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Surface(
                            color = tint.copy(alpha = studio.iconContainerFillAlpha * 0.85f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    color = tint.copy(alpha = (studio.iconContainerFillAlpha + 0.06f).coerceAtMost(0.28f)),
                                    shape = studio.iconContainerShape,
                                    border = iconBorder,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = item.mimeType,
                                            tint = tint,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom-left File Extension Badge Pill
                    Surface(
                        color = tint,
                        shape = RoundedCornerShape(studio.badgeCornerRadius),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = if (item.fileExtension.isNotBlank()) item.fileExtension.take(4).uppercase() else "FILE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                }

                // Bottom-right Offline + LAST badges in Grid Preview
                if ((gridOfflineAvailable || isLastOpened) && !isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (gridOfflineAvailable) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(studio.badgeCornerRadius),
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("file_offline_badge_${item.id}")
                            ) {
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isLastOpened) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(studio.badgeCornerRadius),
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("last_opened_mark_${item.id}")
                            ) {
                                Text(
                                    text = "LAST",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Options menu / selection button overlay on top-right of preview
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                ) {
                    if (isSelectionMode) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, studio.cardBorderColor),
                            modifier = Modifier
                                .padding(4.dp)
                                .size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { copyDriveItemLink(context, item) }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, studio.cardBorderColor),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = "Copy Link",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            if (showTrailingIcon) {
                                IconButton(
                                    onClick = { showActionSheet = true }
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.8.dp, studio.cardBorderColor),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "Options",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showActionSheet) {
                            DriveItemActionsBottomSheet(
                                item = item,
                                onDismiss = { showActionSheet = false },
                                onClone = onCloneClick,
                                onRename = onRenameClick,
                                onTrash = onTrashClick,
                                onMove = onMoveClick,
                                onCopy = onCopyClick,
                                onShare = onShareClick,
                                onManageAccess = onManageAccessClick,
                                onInfo = onInfoClick,
                                onOpenViewer = onOpenViewerClick,
                                onToggleStar = onToggleStarClick,
                                onAddShortcut = onAddShortcutClick
                            )
                        }
                    }
                }
            }

            // Name and Details below preview (SAME FOR BOTH FOLDER & FILE!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = if (showFullNames) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                if (item.isSharedDriveRoot) {
                    Text(
                        text = item.sharedDriveSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val dateText = item.formattedModifiedDate.ifBlank { item.formattedCreatedDate }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.formattedSize.isNotBlank()) {
                            Text(
                                text = item.formattedSize,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (dateText.isNotBlank()) {
                            val prefix = if (item.formattedSize.isNotBlank()) " • " else ""
                            Text(
                                text = "$prefix$dateText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                    if (item.isWorkerItem && item.workerNodeIndex != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        val hostTag = remember(item.workerBaseUrl) {
                            item.workerBaseUrl
                                ?.removePrefix("https://")
                                ?.removePrefix("http://")
                                ?.substringBefore("/")
                                ?.substringBefore(".")
                                ?.take(6)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (!hostTag.isNullOrBlank()) "$hostTag•N${item.workerNodeIndex}" else "N${item.workerNodeIndex}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    if (item.starred) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Starred",
                            tint = Color(0xFFFBBC04),
                            modifier = Modifier.size(12.dp)
                        )
                    }

                    if (item.isPublic) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Public",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    } else if (item.isSharedWithPeople) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = "Shared",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    }
                }
                if (gridActiveDownload != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    InlineCardDownloadBar(
                        itemId = item.id,
                        activeDownload = gridActiveDownload,
                        compact = true
                    )
                }
            }
        }
    }
}

@Composable
private fun FileActionMenu(
    expanded: Boolean,
    item: DriveItem,
    onDismiss: () -> Unit,
    onOpenViewer: () -> Unit = {},
    onShare: () -> Unit,
    onManageAccess: () -> Unit,
    onClone: () -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onTrash: () -> Unit,
    onInfo: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        // 1. Open in File Viewer (files only)
        if (!item.isFolder) {
            DropdownMenuItem(
                text = { Text("Open in File Viewer") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    onDismiss()
                    onOpenViewer()
                }
            )
            HorizontalDivider()
        }

        // 2. Share & Manage Access
        if (item.canShare && !item.isSharedDriveRoot) {
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    onDismiss()
                    onShare()
                }
            )
        }
        if (item.canShare) {
            DropdownMenuItem(
                text = { Text(if (item.isSharedDriveRoot) "Manage Members" else "Manage access") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.ManageAccounts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                onClick = {
                    onDismiss()
                    onManageAccess()
                }
            )
        }

        // 3. Move & Copy (Google Drive policy: Shared Drive roots CANNOT be moved or copied)
        if (!item.isSharedDriveRoot) {
            if (item.canMove) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Move to...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DriveFileMove,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        onDismiss()
                        onMove()
                    }
                )
            }
            // Google Drive API files.copy works on individual files, not whole folders
            if (!item.isFolder && item.canCopy) {
                DropdownMenuItem(
                    text = { Text("Copy to...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FileCopy,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        onDismiss()
                        onCopy()
                    }
                )
            }
        }

        // 4. Clone to Another Drive / Folder
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(if (item.isFolder) "Clone Folder to Another Drive..." else "Clone to Another Drive...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            onClick = {
                onDismiss()
                onClone()
            }
        )

        // 5. Rename (if permitted)
        if (item.canRename) {
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null
                    )
                },
                onClick = {
                    onDismiss()
                    onRename()
                }
            )
        }

        // 6. Move to Trash (Shared Drive roots cannot be moved to trash; check canDelete)
        if (!item.isSharedDriveRoot && item.canDelete) {
            DropdownMenuItem(
                text = { Text("Move to Trash") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    onDismiss()
                    onTrash()
                }
            )
        }

        // 7. View Information
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("View information") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null
                )
            },
            onClick = {
                onDismiss()
                onInfo()
            }
        )
    }
}

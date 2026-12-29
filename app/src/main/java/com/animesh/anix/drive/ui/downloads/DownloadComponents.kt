package com.animesh.anix.drive.ui.downloads

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.download.DownloadLocationMode
import com.animesh.anix.drive.data.download.DownloadSettings
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.data.download.DownloadTitleDisplayMode
import com.animesh.anix.drive.ui.theme.ColorAudio
import com.animesh.anix.drive.ui.theme.ColorDoc
import com.animesh.anix.drive.ui.theme.ColorImage
import com.animesh.anix.drive.ui.theme.ColorPdf
import com.animesh.anix.drive.ui.theme.ColorSheet
import com.animesh.anix.drive.ui.theme.ColorSlide
import com.animesh.anix.drive.ui.theme.DriveGreen
import com.animesh.anix.drive.ui.theme.DriveRed
import com.animesh.anix.drive.ui.theme.DriveYellow
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import com.animesh.anix.drive.ui.theme.StudioDesignSpec
import java.util.Locale
import kotlin.math.roundToInt

internal data class DownloadFileVisual(
    val icon: ImageVector,
    val accent: Color,
    val extensionTag: String
)

internal fun resolveDownloadDisplayTitle(
    fileName: String,
    mode: DownloadTitleDisplayMode
): String {
    if (mode != DownloadTitleDisplayMode.TWO_LINES_MIDDLE) return fileName
    val trimmed = fileName.trim()
    val maxTotalChars = 54
    if (trimmed.length <= maxTotalChars) return trimmed
    val head = trimmed.take(28).trimEnd()
    val tail = trimmed.takeLast(22).trimStart()
    return "$head … $tail"
}

internal fun resolveDownloadTitleMaxLines(mode: DownloadTitleDisplayMode): Int = when (mode) {
    DownloadTitleDisplayMode.THREE_LINES -> 3
    DownloadTitleDisplayMode.TWO_LINES_MIDDLE -> 2
    DownloadTitleDisplayMode.UNLIMITED -> Int.MAX_VALUE
}

internal fun resolveDownloadFileVisual(
    task: DownloadTask,
    studio: StudioDesignSpec? = null
): DownloadFileVisual {
    val ext = task.fileExtension
    val mime = task.mimeType.lowercase(Locale.ROOT)
    val badge = when {
        ext.isNotBlank() -> ext.take(4).uppercase(Locale.ROOT)
        mime.startsWith("video/") -> "VID"
        mime.startsWith("audio/") -> "AUD"
        mime.startsWith("image/") -> "IMG"
        mime == "application/pdf" -> "PDF"
        else -> "FILE"
    }

    val (icon, accent) = when {
        ext in setOf("mp4", "mkv", "avi", "webm", "mov", "flv", "3gp", "ts", "m4v", "wmv", "vob", "ogv") ||
            mime.startsWith("video/") -> (studio?.videoIcon ?: Icons.Default.Movie) to (studio?.videoColor ?: Color(0xFFE53935))

        ext in setOf("mp3", "wav", "m4a", "aac", "flac", "ogg", "wma", "opus", "mid", "midi") ||
            mime.startsWith("audio/") -> (studio?.audioIcon ?: Icons.Default.Audiotrack) to (studio?.audioColor ?: ColorAudio)

        ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "ico", "heic", "tiff") ||
            mime.startsWith("image/") -> (studio?.imageIcon ?: Icons.Default.Image) to (studio?.imageColor ?: ColorImage)

        ext == "pdf" || mime == "application/pdf" ->
            (studio?.pdfIcon ?: Icons.Default.PictureAsPdf) to (studio?.pdfColor ?: ColorPdf)

        ext in setOf("doc", "docx", "odt", "rtf", "pages") ||
            mime.contains("document") || mime.contains("word") ->
            (studio?.docIcon ?: Icons.Default.Description) to (studio?.docColor ?: ColorDoc)

        ext in setOf("xls", "xlsx", "ods", "csv", "numbers") ||
            mime.contains("spreadsheet") || mime.contains("sheet") ->
            (studio?.sheetIcon ?: Icons.Default.TableChart) to (studio?.sheetColor ?: ColorSheet)

        ext in setOf("ppt", "pptx", "odp", "keynote") ||
            mime.contains("presentation") || mime.contains("powerpoint") ->
            (studio?.slideIcon ?: Icons.Default.Slideshow) to (studio?.slideColor ?: ColorSlide)

        ext == "apk" || mime.contains("android.package-archive") ->
            (studio?.apkIcon ?: Icons.Default.Android) to (studio?.apkColor ?: Color(0xFF689F38))

        ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "tgz") ||
            mime.contains("zip") || mime.contains("tar") || mime.contains("compressed") ->
            (studio?.archiveIcon ?: Icons.Default.FolderZip) to (studio?.archiveColor ?: Color(0xFF7B1FA2))

        ext in setOf("kt", "java", "py", "js", "ts", "html", "css", "c", "cpp", "h", "cs", "php", "rb", "go", "rs", "swift", "sh", "json", "xml", "yaml", "yml", "sql") ||
            mime.contains("javascript") || mime.contains("json") || mime.contains("xml") ->
            (studio?.codeIcon ?: Icons.Default.Code) to (studio?.codeColor ?: Color(0xFF00897B))

        ext in setOf("txt", "log", "md", "ini", "conf", "env", "properties") ||
            mime.startsWith("text/") ->
            (studio?.textIcon ?: Icons.Default.Article) to (studio?.textColor ?: Color(0xFF546E7A))

        else -> (studio?.otherIcon ?: Icons.Default.InsertDriveFile) to (studio?.otherColor ?: Color(0xFF607D8B))
    }

    return DownloadFileVisual(icon = icon, accent = accent, extensionTag = badge)
}

@Composable
internal fun FileExtensionBadge(
    visual: DownloadFileVisual,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    Box(
        modifier = modifier.size(52.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = visual.accent.copy(alpha = studio.iconContainerFillAlpha),
            shape = studio.iconContainerShape,
            border = BorderStroke(studio.iconContainerBorderWidth.coerceAtLeast(1.dp), visual.accent.copy(alpha = 0.34f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = "${visual.extensionTag} file",
                    tint = visual.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Surface(
            color = visual.accent,
            shape = RoundedCornerShape(5.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
        ) {
            Text(
                text = visual.extensionTag,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.3.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.5.dp)
            )
        }
    }
}

@Composable
internal fun DownloadsHeroSummaryCard(
    downloadingTasks: List<DownloadTask>,
    finishedTasks: List<DownloadTask>,
    settings: DownloadSettings,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDownloading = downloadingTasks.filter { it.status == DownloadStatus.DOWNLOADING }
    val queuedCount = downloadingTasks.count { it.status == DownloadStatus.QUEUED }
    val pausedCount = downloadingTasks.count { it.status == DownloadStatus.PAUSED }
    val totalSpeedBps = activeDownloading.sumOf { it.speedBps.coerceAtLeast(0L) }
    val knownTotalBytes = downloadingTasks.filter { it.totalBytes > 0L }.sumOf { it.totalBytes }
    val downloadedKnownBytes = downloadingTasks.filter { it.totalBytes > 0L }
        .sumOf { it.downloadedBytes.coerceAtMost(it.totalBytes) }
    val overallProgress = if (knownTotalBytes > 0L) {
        (downloadedKnownBytes.toFloat() / knownTotalBytes).coerceIn(0f, 1f)
    } else 0f

    val gradientColors = listOf(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradientColors))
            .testTag("downloads_hero_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (downloadingTasks.isNotEmpty()) {
                val showOverallProgressRow = activeDownloading.isNotEmpty() || knownTotalBytes > 0L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Live speed",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (totalSpeedBps > 0L) {
                                    "${formatDownloadBytes(totalSpeedBps)}/s"
                                } else if (activeDownloading.isNotEmpty()) {
                                    "Connecting…"
                                } else {
                                    "Queue ready"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append("${activeDownloading.size}/${settings.sanitizedMaxParallel} slots")
                                    if (queuedCount > 0) append("  •  $queuedCount queued")
                                    if (pausedCount > 0) append("  •  $pausedCount paused")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (knownTotalBytes > 0L) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = "${(overallProgress * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("downloads_hero_percent")
                            )
                        }
                    } else if (!showOverallProgressRow) {
                        LocationPillChip(
                            label = settings.resolvedLocationLabel,
                            onClick = onOpenSettings
                        )
                    }
                }

                if (showOverallProgressRow) {
                    Spacer(Modifier.height(10.dp))
                    UniqueAnimatedDownloadBar(
                        progress = overallProgress,
                        accent = MaterialTheme.colorScheme.primary,
                        isDownloading = activeDownloading.isNotEmpty(),
                        isIndeterminate = activeDownloading.isNotEmpty() && knownTotalBytes == 0L,
                        heightDp = 6.5f
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LocationPillChip(
                            label = settings.resolvedLocationLabel,
                            onClick = onOpenSettings
                        )
                        if (knownTotalBytes > 0L) {
                            Text(
                                text = "${formatDownloadBytes(downloadedKnownBytes)} / ${formatDownloadBytes(knownTotalBytes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val savedBytes = finishedTasks.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (finishedTasks.isEmpty()) {
                                    "Transfer Manager Ready"
                                } else {
                                    "${finishedTasks.size} saved • ${formatDownloadBytes(savedBytes)}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Up to ${settings.sanitizedMaxParallel} parallel downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LocationPillChip(
                        label = settings.resolvedLocationLabel,
                        onClick = onOpenSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun LocationPillChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = "Save location",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DownloadSegmentTabs(
    selectedTab: DownloadsTab,
    downloadingCount: Int,
    finishedCount: Int,
    onSelectTab: (DownloadsTab) -> Unit,
    modifier: Modifier = Modifier,
    pagerProgress: Float = selectedTab.ordinal.toFloat()
) {
    val clampedProgress = pagerProgress.coerceIn(0f, 1f)
    val density = LocalDensity.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val gap = 4.dp
            val tabWidth = ((maxWidth - gap) / 2f).coerceAtLeast(0.dp)
            val travelPx = with(density) { (tabWidth + gap).toPx() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Single continuously gliding capsule indicator (eliminates crossfade/elevation flash)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (clampedProgress * travelPx).roundToInt(),
                                y = 0
                            )
                        }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    SegmentTabItem(
                        label = "Downloading",
                        count = downloadingCount,
                        selectionFraction = (1f - clampedProgress).coerceIn(0f, 1f),
                        onClick = { onSelectTab(DownloadsTab.DOWNLOADING) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_downloading")
                    )
                    SegmentTabItem(
                        label = "Finished",
                        count = finishedCount,
                        selectionFraction = clampedProgress,
                        onClick = { onSelectTab(DownloadsTab.FINISHED) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_finished")
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentTabItem(
    label: String,
    count: Int,
    selectionFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = selectionFraction.coerceIn(0f, 1f)
    val contentColor = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.primary,
        fraction
    )
    val badgeBgColor = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        fraction
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (fraction >= 0.5f) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBgColor)
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun UniqueAnimatedDownloadBar(
    progress: Float,
    accent: Color,
    isDownloading: Boolean,
    isIndeterminate: Boolean,
    heightDp: Float = 8.5f,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "downloadBarProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "downloadBarShimmer")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
    val highlightTip = Color.White.copy(alpha = 0.55f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(50))
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)

        if (isIndeterminate) {
            val segWidth = (size.width * 0.34f).coerceAtLeast(size.height * 2f)
            val startX = (shimmerOffset * (size.width + segWidth)) - segWidth
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.35f), accent, highlightTip, accent),
                    startX = startX,
                    endX = startX + segWidth
                ),
                topLeft = Offset(startX.coerceAtLeast(0f), 0f),
                size = Size(
                    width = (segWidth.coerceAtMost(size.width - startX.coerceAtLeast(0f))).coerceAtLeast(0f),
                    height = size.height
                ),
                cornerRadius = radius
            )
        } else if (animatedProgress > 0f) {
            val fillWidth = (size.width * animatedProgress).coerceAtLeast(size.height)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.82f), accent),
                    startX = 0f,
                    endX = fillWidth
                ),
                topLeft = Offset.Zero,
                size = Size(width = fillWidth, height = size.height),
                cornerRadius = radius
            )

            if (isDownloading && fillWidth > size.height * 2f) {
                val glowWidth = (fillWidth * 0.28f).coerceAtLeast(18f)
                val pulseX = shimmerOffset * fillWidth
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, highlightTip, Color.Transparent),
                        startX = pulseX - glowWidth,
                        endX = pulseX + glowWidth
                    ),
                    topLeft = Offset.Zero,
                    size = Size(width = fillWidth, height = size.height),
                    cornerRadius = radius
                )
            }
        }

        // Subtle precision tick marks across the bar
        val segments = 5
        for (i in 1 until segments) {
            val tickX = size.width * (i / segments.toFloat())
            drawLine(
                color = Color.Black.copy(alpha = 0.14f),
                start = Offset(tickX, size.height * 0.2f),
                end = Offset(tickX, size.height * 0.8f),
                strokeWidth = 1.5f
            )
        }
    }
}

@Composable
internal fun DownloadingTaskCard(
    task: DownloadTask,
    titleDisplayMode: DownloadTitleDisplayMode = DownloadTitleDisplayMode.THREE_LINES,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    val visual = resolveDownloadFileVisual(task, studio)
    val isDownloading = task.status == DownloadStatus.DOWNLOADING
    val isQueued = task.status == DownloadStatus.QUEUED
    val isActive = isDownloading || isQueued
    val isPaused = task.status == DownloadStatus.PAUSED
    val isFailed = task.status == DownloadStatus.FAILED
    val canResume = isPaused || isFailed || task.status == DownloadStatus.CANCELLED

    val statusColor = when (task.status) {
        DownloadStatus.DOWNLOADING -> visual.accent
        DownloadStatus.QUEUED -> MaterialTheme.colorScheme.primary
        DownloadStatus.PAUSED -> DriveYellow
        DownloadStatus.COMPLETED -> DriveGreen
        DownloadStatus.FAILED -> DriveRed
        DownloadStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusLabel = when (task.status) {
        DownloadStatus.QUEUED -> "Queued"
        DownloadStatus.DOWNLOADING -> "Downloading"
        DownloadStatus.PAUSED -> "Paused"
        DownloadStatus.COMPLETED -> "Completed"
        DownloadStatus.FAILED -> "Failed"
        DownloadStatus.CANCELLED -> "Cancelled"
    }

    val percentText = if (task.totalBytes > 0L) {
        "${(task.progress * 100f).roundToInt()}%"
    } else if (isDownloading) {
        "Live"
    } else {
        "0%"
    }

    val displayTitle = resolveDownloadDisplayTitle(task.fileName, titleDisplayMode)
    val titleMaxLines = resolveDownloadTitleMaxLines(titleDisplayMode)
    val cardBorderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isDownloading -> visual.accent.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val cardContainerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardContainerColor,
        tonalElevation = if (isDownloading || isSelected) 3.dp else 1.dp,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else if (isDownloading) 1.2.dp else 0.8.dp,
            color = cardBorderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(inSelectionMode, task.id) {
                detectTapGestures(
                    onTap = { if (inSelectionMode) onToggleSelect() },
                    onLongPress = { onLongPress() }
                )
            }
            .semantics {
                if (inSelectionMode) {
                    onClick(label = "Toggle selection") {
                        onToggleSelect()
                        true
                    }
                }
                onLongClick(label = "Select item") {
                    onLongPress()
                    true
                }
            }
            .testTag("download_card_${task.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FileExtensionBadge(visual = visual)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = titleMaxLines,
                        overflow = if (titleMaxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("download_title_${task.id}")
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = statusColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                            }
                        }

                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = if (isDownloading) visual.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("download_percent_${task.id}")
                        )
                    }
                }

                if (inSelectionMode) {
                    SelectionCheckBadge(
                        selected = isSelected,
                        modifier = Modifier.testTag("download_select_checkbox_${task.id}")
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            UniqueAnimatedDownloadBar(
                progress = task.progress,
                accent = statusColor,
                isDownloading = isDownloading,
                isIndeterminate = isDownloading && task.totalBytes <= 0L,
                heightDp = 8f
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (task.totalBytes > 0L) {
                            "${formatDownloadBytes(task.downloadedBytes)} / ${formatDownloadBytes(task.totalBytes)}"
                        } else {
                            "${formatDownloadBytes(task.downloadedBytes)} downloaded"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isDownloading) {
                            TelemetryMiniBadge(
                                icon = Icons.Default.Speed,
                                text = if (task.speedBps > 0L) "${formatDownloadBytes(task.speedBps)}/s" else "0 B/s",
                                tint = visual.accent
                            )
                            if (task.etaSeconds > 0L) {
                                TelemetryMiniBadge(
                                    icon = Icons.Default.Schedule,
                                    text = "${formatDownloadEta(task.etaSeconds)} left",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (isQueued) {
                            TelemetryMiniBadge(
                                icon = Icons.Default.Schedule,
                                text = "Waiting for slot",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (!inSelectionMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isActive) {
                            CardActionCircleButton(
                                icon = Icons.Default.Pause,
                                contentDescription = "Pause download",
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                iconTint = MaterialTheme.colorScheme.primary,
                                onClick = onPause,
                                testTag = "download_pause_${task.id}"
                            )
                        } else if (canResume) {
                            CardActionCircleButton(
                                icon = Icons.Default.PlayArrow,
                                contentDescription = "Resume download",
                                containerColor = MaterialTheme.colorScheme.primary,
                                iconTint = MaterialTheme.colorScheme.onPrimary,
                                onClick = onResume,
                                testTag = "download_resume_${task.id}"
                            )
                        }
                        if (isActive || isPaused) {
                            CardActionCircleButton(
                                icon = Icons.Default.Close,
                                contentDescription = "Cancel download",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onCancel,
                                testTag = "download_cancel_${task.id}"
                            )
                        }
                        CardActionCircleButton(
                            icon = Icons.Default.DeleteOutline,
                            contentDescription = "Delete download",
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            iconTint = MaterialTheme.colorScheme.error,
                            onClick = onDelete,
                            testTag = "download_delete_${task.id}"
                        )
                    }
                }
            }

            task.errorMessage?.takeIf { isFailed }?.let { error ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.testTag("download_error_${task.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FinishedDownloadCard(
    task: DownloadTask,
    isVideo: Boolean,
    titleDisplayMode: DownloadTitleDisplayMode = DownloadTitleDisplayMode.THREE_LINES,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    val visual = resolveDownloadFileVisual(task, studio)
    val sizeBytes = task.totalBytes.coerceAtLeast(task.downloadedBytes)
    val displayTitle = resolveDownloadDisplayTitle(task.fileName, titleDisplayMode)
    val titleMaxLines = resolveDownloadTitleMaxLines(titleDisplayMode)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isSelected) 3.dp else 1.dp,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 0.8.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(inSelectionMode, task.id) {
                detectTapGestures(
                    onTap = { if (inSelectionMode) onToggleSelect() else onOpen() },
                    onLongPress = { onLongPress() }
                )
            }
            .semantics {
                onClick(label = if (inSelectionMode) "Toggle selection" else "Open file") {
                    if (inSelectionMode) onToggleSelect() else onOpen()
                    true
                }
                onLongClick(label = "Select item") {
                    onLongPress()
                    true
                }
            }
            .testTag("download_card_${task.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FileExtensionBadge(visual = visual)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = titleMaxLines,
                    overflow = if (titleMaxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("download_title_${task.id}")
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatDownloadBytes(sizeBytes),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = DriveGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = DriveGreen,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (isVideo) "Play" else "Ready",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DriveGreen
                            )
                        }
                    }
                }
            }

            if (inSelectionMode) {
                SelectionCheckBadge(
                    selected = isSelected,
                    modifier = Modifier.testTag("download_select_checkbox_${task.id}")
                )
            } else {
                CardActionCircleButton(
                    icon = if (isVideo) Icons.Default.PlayArrow else Icons.Default.OpenInNew,
                    contentDescription = if (isVideo) "Play downloaded video" else "Open file",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpen,
                    testTag = "download_open_${task.id}"
                )
                CardActionCircleButton(
                    icon = Icons.Default.DeleteOutline,
                    contentDescription = "Delete download",
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = onDelete,
                    testTag = "download_delete_${task.id}"
                )
            }
        }
    }
}

@Composable
private fun SelectionCheckBadge(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = if (selected) "Selected" else "Not selected",
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(24.dp)
    )
}

@Composable
private fun TelemetryMiniBadge(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun CardActionCircleButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadSettingsBottomSheet(
    settings: DownloadSettings,
    onDismiss: () -> Unit,
    onSelectLocationMode: (DownloadLocationMode) -> Unit,
    onLaunchFolderPicker: () -> Unit,
    onParallelCountChange: (Int) -> Unit,
    onTitleDisplayModeChange: (DownloadTitleDisplayMode) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("download_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Download Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Save location & concurrent queue limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close settings")
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(16.dp))

            // Section 1: Save Location
            Text(
                text = "Save Location",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))

            LocationOptionCard(
                title = DownloadLocationMode.APP_DOWNLOADS.title,
                subtitle = "App / AniXDrive (always accessible)",
                icon = Icons.Default.Folder,
                selected = settings.locationMode == DownloadLocationMode.APP_DOWNLOADS,
                onClick = { onSelectLocationMode(DownloadLocationMode.APP_DOWNLOADS) },
                testTag = "location_preset_app"
            )
            Spacer(Modifier.height(8.dp))

            LocationOptionCard(
                title = DownloadLocationMode.PUBLIC_DOWNLOADS.title,
                subtitle = "Device Downloads / AniXDrive",
                icon = Icons.Default.Download,
                selected = settings.locationMode == DownloadLocationMode.PUBLIC_DOWNLOADS,
                onClick = { onSelectLocationMode(DownloadLocationMode.PUBLIC_DOWNLOADS) },
                testTag = "location_preset_public"
            )
            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (settings.locationMode == DownloadLocationMode.CUSTOM_TREE) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                },
                border = BorderStroke(
                    width = if (settings.locationMode == DownloadLocationMode.CUSTOM_TREE) 1.5.dp else 0.8.dp,
                    color = if (settings.locationMode == DownloadLocationMode.CUSTOM_TREE) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (!settings.customTreeUri.isNullOrBlank()) {
                            onSelectLocationMode(DownloadLocationMode.CUSTOM_TREE)
                        } else {
                            onLaunchFolderPicker()
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Folder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = settings.customFolderName?.takeIf { it.isNotBlank() }
                                    ?: "No folder picked yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RadioButton(
                            selected = settings.locationMode == DownloadLocationMode.CUSTOM_TREE,
                            onClick = {
                                if (!settings.customTreeUri.isNullOrBlank()) {
                                    onSelectLocationMode(DownloadLocationMode.CUSTOM_TREE)
                                } else {
                                    onLaunchFolderPicker()
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onLaunchFolderPicker,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("choose_download_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (settings.customTreeUri.isNullOrBlank()) {
                                "Choose Custom Folder"
                            } else {
                                "Change Custom Folder"
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(16.dp))

            // Section 2: Parallel Downloads Slider (1..8)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Parallel Downloads",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${settings.sanitizedMaxParallel} at once",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("parallel_downloads_value")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Slider(
                value = settings.sanitizedMaxParallel.toFloat(),
                onValueChange = { raw ->
                    onParallelCountChange(raw.roundToInt())
                },
                valueRange = DownloadSettings.MIN_PARALLEL_DOWNLOADS.toFloat()..DownloadSettings.MAX_PARALLEL_DOWNLOADS.toFloat(),
                steps = (DownloadSettings.MAX_PARALLEL_DOWNLOADS - DownloadSettings.MIN_PARALLEL_DOWNLOADS) - 1,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parallel_downloads_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (value in DownloadSettings.MIN_PARALLEL_DOWNLOADS..DownloadSettings.MAX_PARALLEL_DOWNLOADS) {
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = if (value == settings.sanitizedMaxParallel) FontWeight.Bold else FontWeight.Normal,
                        color = if (value == settings.sanitizedMaxParallel) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Runs up to ${settings.sanitizedMaxParallel} files simultaneously; extra items stay queued automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(16.dp))

            // Section 3: Filename & Episode Display
            Text(
                text = "Filename & Episode Display",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))

            DownloadTitleDisplayMode.entries.forEachIndexed { index, mode ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                LocationOptionCard(
                    title = mode.title,
                    subtitle = mode.subtitle,
                    icon = Icons.Default.Title,
                    selected = settings.titleDisplayMode == mode,
                    onClick = { onTitleDisplayModeChange(mode) },
                    testTag = "title_mode_${mode.name.lowercase(Locale.ROOT)}"
                )
            }
        }
    }
}

@Composable
private fun LocationOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.8.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

internal fun formatDownloadBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val group = (kotlin.math.ln(bytes.toDouble()) / kotlin.math.ln(1024.0)).toInt()
        .coerceIn(0, units.lastIndex)
    return String.format(
        Locale.US,
        "%.1f %s",
        bytes / Math.pow(1024.0, group.toDouble()),
        units[group]
    )
}

internal fun formatDownloadEta(seconds: Long): String = when {
    seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
    else -> "${seconds}s"
}

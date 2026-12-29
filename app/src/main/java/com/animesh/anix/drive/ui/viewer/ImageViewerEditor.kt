package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropDragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE
}

@Composable
fun DriveStyleImageViewerAndEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imageFile by remember(source) { mutableStateOf<File?>(null) }
    var decodedBitmap by remember(source) { mutableStateOf<Bitmap?>(null) }
    var thumbnailBitmap by remember(source) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var chromeVisible by remember { mutableStateOf(true) }
    var isEditing by remember { mutableStateOf(false) }

    // Viewer zoom/pan
    var viewScale by remember { mutableFloatStateOf(1f) }
    var viewPan by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    // Editor state
    var activeTab by remember { mutableStateOf(ImageEditorTab.ADJUST) }
    var activeMetric by remember { mutableStateOf(ImageAdjustMetric.BRIGHTNESS) }
    var activeAdjustSubTab by remember { mutableStateOf(ImageAdjustSubTab.BASIC) }
    var activeColorSubTab by remember { mutableStateOf(ImageColorSubTab.HSL) }
    var activeCurveChannel by remember { mutableStateOf(ToneCurveChannel.RGB) }
    var activeHslBand by remember { mutableStateOf(HslColorBand.RED) }
    var activeWheelZone by remember { mutableStateOf(ColorWheelToneZone.MIDTONES) }
    var activeWheelMetric by remember { mutableStateOf(WheelScalarControl.TEMPERATURE) }
    var editSnapshot by remember { mutableStateOf(ImageEditSnapshot()) }
    var undoStack by remember { mutableStateOf<List<ImageEditSnapshot>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<ImageEditSnapshot>>(emptyList()) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var markupTool by remember { mutableStateOf(ImageMarkupTool.PEN) }
    var markupColor by remember { mutableStateOf(IMAGE_MARKUP_COLORS[1]) }
    var markupThicknessLevel by remember { mutableIntStateOf(1) }
    var nextMarkupId by remember { mutableLongStateOf(1L) }

    var pendingTextPos by remember { mutableStateOf<Offset?>(null) }
    var textOverlayInput by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    fun pushEditSnapshot(newState: ImageEditSnapshot) {
        if (newState == editSnapshot) return
        undoStack = (undoStack + editSnapshot).takeLast(30)
        redoStack = emptyList()
        editSnapshot = newState
    }

    fun undoEdit() {
        val prev = undoStack.lastOrNull() ?: return
        redoStack = redoStack + editSnapshot
        undoStack = undoStack.dropLast(1)
        editSnapshot = prev
    }

    fun redoEdit() {
        val next = redoStack.lastOrNull() ?: return
        undoStack = undoStack + editSnapshot
        redoStack = redoStack.dropLast(1)
        editSnapshot = next
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileRes.isSuccess) {
            val loaded = fileRes.getOrThrow()
            imageFile = loaded
            val bmpRes = ImageEditorEngine.decodeBoundedBitmap(loaded)
            if (bmpRes.isSuccess) {
                val bmp = bmpRes.getOrThrow()
                decodedBitmap = bmp
                val thumbMax = 140
                val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                val tw = if (ratio >= 1f) thumbMax else max(48, (thumbMax * ratio).roundToInt())
                val th = if (ratio >= 1f) max(48, (thumbMax / ratio).roundToInt()) else thumbMax
                thumbnailBitmap = Bitmap.createScaledBitmap(bmp, tw, th, true)
            } else {
                loadError = bmpRes.exceptionOrNull()?.localizedMessage ?: "Failed to decode image."
            }
        } else {
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load image."
        }
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            thumbnailBitmap?.let { if (!it.isRecycled) it.recycle() }
            decodedBitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    androidx.activity.compose.BackHandler(enabled = isEditing) {
        isEditing = false
        editSnapshot = ImageEditSnapshot()
        undoStack = emptyList()
        redoStack = emptyList()
    }

    if (isEditing && decodedBitmap != null) {
        ImageEditorStudio(
            sourceBitmap = decodedBitmap!!,
            thumbnailBitmap = thumbnailBitmap ?: decodedBitmap!!,
            snapshot = editSnapshot,
            activeTab = activeTab,
            activeMetric = activeMetric,
            activeAdjustSubTab = activeAdjustSubTab,
            activeColorSubTab = activeColorSubTab,
            activeCurveChannel = activeCurveChannel,
            activeHslBand = activeHslBand,
            activeWheelZone = activeWheelZone,
            activeWheelMetric = activeWheelMetric,
            markupTool = markupTool,
            markupColor = markupColor,
            markupThicknessLevel = markupThicknessLevel,
            isComparingOriginal = isComparingOriginal,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isExporting = isExporting,
            onTabChange = { activeTab = it },
            onMetricChange = { activeMetric = it },
            onAdjustSubTabChange = { activeAdjustSubTab = it },
            onColorSubTabChange = { activeColorSubTab = it },
            onCurveChannelChange = { activeCurveChannel = it },
            onHslBandChange = { activeHslBand = it },
            onWheelZoneChange = { activeWheelZone = it },
            onWheelMetricChange = { activeWheelMetric = it },
            onMarkupToolChange = { markupTool = it },
            onMarkupColorChange = { markupColor = it },
            onMarkupThicknessCycle = { markupThicknessLevel = (markupThicknessLevel + 1) % 3 },
            onCompareChange = { isComparingOriginal = it },
            onCommitSnapshot = { pushEditSnapshot(it) },
            onLiveAdjustSnapshot = { editSnapshot = it },
            onRequestTextAt = { pos ->
                textOverlayInput = ""
                pendingTextPos = pos
            },
            onNextMarkupId = { nextMarkupId++ },
            onUndo = { undoEdit() },
            onRedo = { redoEdit() },
            onResetAll = {
                pushEditSnapshot(ImageEditSnapshot())
            },
            onCancel = {
                isEditing = false
                editSnapshot = ImageEditSnapshot()
                undoStack = emptyList()
                redoStack = emptyList()
            },
            onSave = {
                val bmp = decodedBitmap ?: return@ImageEditorStudio
                if (isExporting) return@ImageEditorStudio
                isExporting = true
                scope.launch {
                    val isPng = source.extension == "png" || source.effectiveMimeType.contains("png", ignoreCase = true)
                    val outExt = if (isPng) "png" else "jpg"
                    val outMime = if (isPng) "image/png" else "image/jpeg"
                    val outName = DriveWorkspaceExport.ensureExtension(
                        DriveWorkspaceExport.sanitizeFileName(source.displayName).substringBeforeLast('.', source.displayName),
                        outExt
                    )
                    val outDir = File(context.cacheDir, "viewer_cache/image_exports").apply {
                        if (!exists()) mkdirs()
                    }
                    val outFile = File(outDir, "${System.currentTimeMillis()}_$outName")
                    val exportRes = ImageEditorEngine.exportEditedImage(
                        sourceBitmap = bmp,
                        snapshot = editSnapshot,
                        outputFile = outFile,
                        isPng = isPng
                    )
                    isExporting = false
                    if (exportRes.isSuccess) {
                        pendingSavePayload = PendingSavePayload(
                            editedFile = exportRes.getOrThrow(),
                            suggestedFileName = outName,
                            mimeType = outMime
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Export failed: ${exportRes.exceptionOrNull()?.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    } else {
        // Immersive Drive-style Image Viewer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060709))
                .onSizeChanged { viewportSize = it }
                .testTag("image_viewer_root")
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        color = Color(0xFF8AB4F8),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                loadError != null && decodedBitmap == null && imageFile == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(loadError.orEmpty(), color = Color.White, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { onOpenExternal(imageFile) }) {
                            Text("Open in external gallery")
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(viewportSize) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (viewScale * zoom).coerceIn(1f, 6f)
                                    viewScale = if (newScale < 1.03f) 1f else newScale
                                    if (viewScale > 1.03f && viewportSize.width > 0 && viewportSize.height > 0) {
                                        val maxX = ((viewportSize.width * viewScale) - viewportSize.width) / 2f
                                        val maxY = ((viewportSize.height * viewScale) - viewportSize.height) / 2f
                                        viewPan = Offset(
                                            (viewPan.x + pan.x).coerceIn(-maxX, maxX),
                                            (viewPan.y + pan.y).coerceIn(-maxY, maxY)
                                        )
                                    } else {
                                        viewPan = Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { chromeVisible = !chromeVisible },
                                    onDoubleTap = {
                                        if (viewScale > 1.2f) {
                                            viewScale = 1f
                                            viewPan = Offset.Zero
                                        } else {
                                            viewScale = 2.5f
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = decodedBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = source.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = viewScale
                                        scaleY = viewScale
                                        translationX = viewPan.x
                                        translationY = viewPan.y
                                    }
                            )
                        } else {
                            AsyncImage(
                                model = imageFile,
                                contentDescription = source.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = viewScale
                                        scaleY = viewScale
                                        translationX = viewPan.x
                                        translationY = viewPan.y
                                    }
                            )
                        }
                    }
                }
            }

            // Frosted dark translucent top chrome (no harsh white bar)
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_top_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars.union(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("image_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Image", tint = Color.White)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "AniX Image",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFCE93D8)
                                )
                                Text("•", color = Color(0xFFB0B7C3), style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = source.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val dimText = decodedBitmap?.let { "${it.width}×${it.height} • " } ?: ""
                            Text(
                                text = "$dimText${source.formattedSize}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB0B7C3),
                                maxLines = 1
                            )
                        }

                        if (onDownload != null && source.canDownload) {
                            IconButton(
                                onClick = onDownload,
                                modifier = Modifier.testTag("viewer_download_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                            }
                        }

                        IconButton(
                            onClick = { onOpenExternal(imageFile) },
                            modifier = Modifier.testTag("viewer_open_external_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "Open external", tint = Color(0xFF8AB4F8))
                        }

                        if (onCloneClick != null) {
                            IconButton(
                                onClick = onCloneClick,
                                modifier = Modifier.testTag("viewer_clone_button")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = "Clone", tint = Color(0xFF8AB4F8))
                            }
                        }
                    }
                }
            }

            // Google Drive style Bottom Pill Bar with prominent Edit button
            AnimatedVisibility(
                visible = chromeVisible && decodedBitmap != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF1A1D24).copy(alpha = 0.88f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { onOpenExternal(imageFile) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share / Open", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }

                    ExtendedFloatingActionButton(
                        onClick = {
                            editSnapshot = ImageEditSnapshot()
                            undoStack = emptyList()
                            redoStack = emptyList()
                            activeTab = ImageEditorTab.ADJUST
                            isEditing = true
                        },
                        containerColor = Color(0xFF8AB4F8),
                        contentColor = Color(0xFF062E6F),
                        shape = RoundedCornerShape(18.dp),
                        icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        text = { Text("Edit", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("image_edit_button")
                    )
                }
            }
        }
    }

    pendingTextPos?.let { pos ->
        AnimatedStudioDialog(
            onDismissRequest = { pendingTextPos = null },
            containerColor = Color(0xFF1D2026),
            title = { Text("Add text sticker", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = textOverlayInput,
                    onValueChange = { textOverlayInput = it },
                    placeholder = { Text("Type caption...", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF8AB4F8),
                        unfocusedBorderColor = Color.Gray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = textOverlayInput.trim()
                        if (trimmed.isNotEmpty()) {
                            pushEditSnapshot(
                                editSnapshot.copy(
                                    markups = editSnapshot.markups + ImageMarkupItem.TextOverlay(
                                        id = nextMarkupId++,
                                        x = pos.x,
                                        y = pos.y,
                                        text = trimmed,
                                        colorArgb = markupColor.toMarkupArgb()
                                    )
                                )
                            )
                        }
                        pendingTextPos = null
                    }
                ) {
                    Text("Add", color = Color(0xFF8AB4F8))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextPos = null }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }

    pendingSavePayload?.let { payload ->
        UnifiedSaveCoordinatorDialog(
            payload = payload,
            source = source,
            driveRepository = driveRepository,
            onDismiss = { pendingSavePayload = null },
            onSaved = { action, _ ->
                pendingSavePayload = null
                isEditing = false
                if (action == SaveOutcomeAction.UPDATED_DRIVE ||
                    action == SaveOutcomeAction.UPDATED_DRIVE_AND_LOCAL ||
                    action == SaveOutcomeAction.OVERWROTE_LOCAL
                ) {
                    scope.launch {
                        ImageEditorEngine.decodeBoundedBitmap(payload.editedFile).getOrNull()?.let { updatedBmp ->
                            decodedBitmap = updatedBmp
                            imageFile = payload.editedFile
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun ImageEditorStudio(
    sourceBitmap: Bitmap,
    thumbnailBitmap: Bitmap,
    snapshot: ImageEditSnapshot,
    activeTab: ImageEditorTab,
    activeMetric: ImageAdjustMetric,
    activeAdjustSubTab: ImageAdjustSubTab,
    activeColorSubTab: ImageColorSubTab,
    activeCurveChannel: ToneCurveChannel,
    activeHslBand: HslColorBand,
    activeWheelZone: ColorWheelToneZone,
    activeWheelMetric: WheelScalarControl,
    markupTool: ImageMarkupTool,
    markupColor: Color,
    markupThicknessLevel: Int,
    isComparingOriginal: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isExporting: Boolean,
    onTabChange: (ImageEditorTab) -> Unit,
    onMetricChange: (ImageAdjustMetric) -> Unit,
    onAdjustSubTabChange: (ImageAdjustSubTab) -> Unit,
    onColorSubTabChange: (ImageColorSubTab) -> Unit,
    onCurveChannelChange: (ToneCurveChannel) -> Unit,
    onHslBandChange: (HslColorBand) -> Unit,
    onWheelZoneChange: (ColorWheelToneZone) -> Unit,
    onWheelMetricChange: (WheelScalarControl) -> Unit,
    onMarkupToolChange: (ImageMarkupTool) -> Unit,
    onMarkupColorChange: (Color) -> Unit,
    onMarkupThicknessCycle: () -> Unit,
    onCompareChange: (Boolean) -> Unit,
    onCommitSnapshot: (ImageEditSnapshot) -> Unit,
    onLiveAdjustSnapshot: (ImageEditSnapshot) -> Unit,
    onRequestTextAt: (Offset) -> Unit,
    onNextMarkupId: () -> Long,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val gradingProxyBitmap = remember(sourceBitmap) {
        ImageEditorEngine.createGradingPreviewProxy(sourceBitmap)
    }
    var gradedPreviewBitmap by remember(sourceBitmap) { mutableStateOf<Bitmap?>(null) }
    var gradedFilterThumbs by remember(thumbnailBitmap) {
        mutableStateOf<Map<ImageFilterPreset, Bitmap>>(emptyMap())
    }

    LaunchedEffect(thumbnailBitmap) {
        val generated = withContext(Dispatchers.Default) {
            ImageFilterPreset.entries
                .filter { it.isCinematic }
                .associateWith { preset ->
                    ImageEditorEngine.renderFilterThumbnailBitmap(thumbnailBitmap, preset)
                }
        }
        gradedFilterThumbs = generated
    }

    LaunchedEffect(
        gradingProxyBitmap,
        isComparingOriginal,
        snapshot.toneCurve,
        snapshot.hsl,
        snapshot.colorWheels,
        snapshot.adjustments.denoise,
        snapshot.adjustments.vintage,
        snapshot.adjustments.clarity,
        snapshot.adjustments.grain,
        snapshot.filterPreset,
        snapshot.filterIntensity
    ) {
        if (isComparingOriginal || !ImageEditorEngine.needsPixelGradingPass(snapshot)) {
            gradedPreviewBitmap = null
        } else {
            val rendered = withContext(Dispatchers.Default) {
                ImageEditorEngine.renderGradedPreviewBitmap(gradingProxyBitmap, snapshot)
            }
            gradedPreviewBitmap = rendered
        }
    }

    val colorMatrixArray = remember(
        snapshot.adjustments,
        snapshot.filterPreset,
        snapshot.filterIntensity,
        isComparingOriginal
    ) {
        if (isComparingOriginal) {
            android.graphics.ColorMatrix().array
        } else {
            ImageEditorEngine.buildCombinedColorMatrix(
                adjustments = snapshot.adjustments,
                preset = snapshot.filterPreset,
                filterIntensity = snapshot.filterIntensity
            ).array
        }
    }

    var previewContainerSize by remember { mutableStateOf(IntSize.Zero) }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeCropHandle by remember { mutableStateOf(CropDragHandle.NONE) }
    val textMeasurer = rememberTextMeasurer()

    val markupWidthFrac = remember(markupThicknessLevel, markupTool) {
        val base = when (markupThicknessLevel) {
            0 -> 0.005f
            2 -> 0.018f
            else -> 0.010f
        }
        if (markupTool == ImageMarkupTool.HIGHLIGHTER) base * 2.6f else base
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B0E))
            .testTag("image_editor_studio")
    ) {
        // Editor Top Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onCancel, enabled = !isExporting) {
                Text("Cancel", color = Color(0xFFD0D5DD))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Hold to compare original button
                Surface(
                    color = if (isComparingOriginal) Color(0xFF8AB4F8).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onCompareChange(true)
                            do {
                                val event = awaitPointerEvent()
                            } while (event.changes.any { it.pressed })
                            onCompareChange(false)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Compare,
                        contentDescription = "Hold to compare original",
                        tint = if (isComparingOriginal) Color(0xFF8AB4F8) else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                IconButton(onClick = onUndo, enabled = canUndo && !isExporting) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        "Undo",
                        tint = if (canUndo) Color.White else Color.Gray
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo && !isExporting) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        "Redo",
                        tint = if (canRedo) Color.White else Color.Gray
                    )
                }
                IconButton(onClick = onResetAll, enabled = snapshot.hasChanges && !isExporting) {
                    Icon(
                        Icons.Default.RestartAlt,
                        "Reset all",
                        tint = if (snapshot.hasChanges) Color(0xFFFDD663) else Color.Gray
                    )
                }
            }

            Button(
                onClick = onSave,
                enabled = !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8AB4F8),
                    contentColor = Color(0xFF062E6F)
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("image_editor_save_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF062E6F)
                    )
                } else {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Central Image Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            val totalRot = if (isComparingOriginal) 0f else (snapshot.rotation90 + snapshot.straightenDegrees)
            val flipX = if (isComparingOriginal || !snapshot.flipHorizontal) 1f else -1f
            val flipY = if (isComparingOriginal || !snapshot.flipVertical) 1f else -1f

            val rotatedAspect = remember(sourceBitmap, snapshot.rotation90, isComparingOriginal) {
                val rot = if (isComparingOriginal) 0 else (((snapshot.rotation90 % 360) + 360) % 360)
                val swap = rot == 90 || rot == 270
                val w = if (swap) sourceBitmap.height else sourceBitmap.width
                val h = if (swap) sourceBitmap.width else sourceBitmap.height
                w.toFloat() / h.coerceAtLeast(1).toFloat()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { previewContainerSize = it },
                contentAlignment = Alignment.Center
            ) {
                // Compute fitted box matching image aspect inside previewContainerSize
                val fittedSize = remember(previewContainerSize, rotatedAspect) {
                    val maxW = previewContainerSize.width.toFloat()
                    val maxH = previewContainerSize.height.toFloat()
                    if (maxW <= 0f || maxH <= 0f) {
                        IntSize(1, 1)
                    } else if (maxW / maxH > rotatedAspect) {
                        IntSize((maxH * rotatedAspect).roundToInt(), maxH.roundToInt())
                    } else {
                        IntSize(maxW.roundToInt(), (maxW / rotatedAspect).roundToInt())
                    }
                }

                Box(
                    modifier = Modifier
                        .size(
                            width = with(androidx.compose.ui.platform.LocalDensity.current) { fittedSize.width.toDp() },
                            height = with(androidx.compose.ui.platform.LocalDensity.current) { fittedSize.height.toDp() }
                        )
                ) {
                    val displayBitmap = if (isComparingOriginal) {
                        sourceBitmap
                    } else {
                        gradedPreviewBitmap?.takeUnless { it.isRecycled } ?: sourceBitmap
                    }
                    Image(
                        bitmap = displayBitmap.asImageBitmap(),
                        contentDescription = "Edited Image Preview",
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(colorMatrixArray)),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = totalRot
                                scaleX = flipX
                                scaleY = flipY
                            }
                    )

                    // Vignette preview overlay
                    if (!isComparingOriginal && snapshot.adjustments.vignette > 0.02f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val radius = max(size.width, size.height) * 0.72f
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = snapshot.adjustments.vignette * 0.78f)
                                    ),
                                    center = center,
                                    radius = radius
                                )
                            )
                        }
                    }

                    // Vector markups preview + touch draw layer
                    if (!isComparingOriginal) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeTab, markupTool, markupColor, markupWidthFrac, fittedSize) {
                                    if (activeTab != ImageEditorTab.MARKUP) return@pointerInput
                                    if (markupTool == ImageMarkupTool.TEXT) {
                                        detectTapGestures { offset ->
                                            val w = fittedSize.width.coerceAtLeast(1).toFloat()
                                            val h = fittedSize.height.coerceAtLeast(1).toFloat()
                                            onRequestTextAt(
                                                Offset((offset.x / w).coerceIn(0.05f, 0.85f), (offset.y / h).coerceIn(0.1f, 0.92f))
                                            )
                                        }
                                    } else {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val w = fittedSize.width.coerceAtLeast(1).toFloat()
                                                val h = fittedSize.height.coerceAtLeast(1).toFloat()
                                                val norm = Offset((start.x / w).coerceIn(0f, 1f), (start.y / h).coerceIn(0f, 1f))
                                                if (markupTool == ImageMarkupTool.ERASER) {
                                                    val remaining = snapshot.markups.filterNot { item ->
                                                        when (item) {
                                                            is ImageMarkupItem.Stroke -> item.points.any { hypot(it.x - norm.x, it.y - norm.y) < 0.05f }
                                                            is ImageMarkupItem.TextOverlay -> abs(item.x - norm.x) < 0.14f && abs(item.y - norm.y) < 0.07f
                                                        }
                                                    }
                                                    if (remaining.size != snapshot.markups.size) {
                                                        onCommitSnapshot(snapshot.copy(markups = remaining))
                                                    }
                                                } else {
                                                    activeStrokePoints = listOf(norm)
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val w = fittedSize.width.coerceAtLeast(1).toFloat()
                                                val h = fittedSize.height.coerceAtLeast(1).toFloat()
                                                val norm = Offset((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                                if (markupTool == ImageMarkupTool.ERASER) {
                                                    val remaining = snapshot.markups.filterNot { item ->
                                                        when (item) {
                                                            is ImageMarkupItem.Stroke -> item.points.any { hypot(it.x - norm.x, it.y - norm.y) < 0.05f }
                                                            is ImageMarkupItem.TextOverlay -> abs(item.x - norm.x) < 0.14f && abs(item.y - norm.y) < 0.07f
                                                        }
                                                    }
                                                    if (remaining.size != snapshot.markups.size) {
                                                        onCommitSnapshot(snapshot.copy(markups = remaining))
                                                    }
                                                } else {
                                                    activeStrokePoints = activeStrokePoints + norm
                                                }
                                            },
                                            onDragEnd = {
                                                if (activeStrokePoints.size >= 2 && markupTool != ImageMarkupTool.ERASER) {
                                                    val stroke = ImageMarkupItem.Stroke(
                                                        id = onNextMarkupId(),
                                                        points = activeStrokePoints,
                                                        colorArgb = markupColor.toMarkupArgb(),
                                                        widthFraction = markupWidthFrac,
                                                        isHighlighter = markupTool == ImageMarkupTool.HIGHLIGHTER
                                                    )
                                                    onCommitSnapshot(snapshot.copy(markups = snapshot.markups + stroke))
                                                }
                                                activeStrokePoints = emptyList()
                                            },
                                            onDragCancel = { activeStrokePoints = emptyList() }
                                        )
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            snapshot.markups.forEach { item ->
                                when (item) {
                                    is ImageMarkupItem.Stroke -> {
                                        if (item.points.size >= 2) {
                                            val path = Path().apply {
                                                moveTo(item.points.first().x * w, item.points.first().y * h)
                                                for (i in 1 until item.points.size) {
                                                    lineTo(item.points[i].x * w, item.points[i].y * h)
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color(item.colorArgb).copy(alpha = if (item.isHighlighter) 0.42f else 1f),
                                                style = Stroke(
                                                    width = max(2f, item.widthFraction * w),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                    is ImageMarkupItem.TextOverlay -> {
                                        val pxSize = max(14f, item.sizeFraction * w)
                                        val measured = textMeasurer.measure(
                                            text = AnnotatedString(item.text),
                                            style = TextStyle(
                                                color = Color(item.colorArgb),
                                                fontSize = (pxSize / density).sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        drawText(
                                            textLayoutResult = measured,
                                            topLeft = Offset(item.x * w, (item.y * h - pxSize).coerceAtLeast(0f))
                                        )
                                    }
                                }
                            }
                            if (activeStrokePoints.size >= 2) {
                                val path = Path().apply {
                                    moveTo(activeStrokePoints.first().x * w, activeStrokePoints.first().y * h)
                                    for (i in 1 until activeStrokePoints.size) {
                                        lineTo(activeStrokePoints[i].x * w, activeStrokePoints[i].y * h)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = markupColor.copy(alpha = if (markupTool == ImageMarkupTool.HIGHLIGHTER) 0.42f else 1f),
                                    style = Stroke(
                                        width = max(2f, markupWidthFrac * w),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }

                    // Interactive Crop Overlay when Crop tab is selected
                    if (activeTab == ImageEditorTab.CROP && !isComparingOriginal) {
                        var draftCrop by remember(snapshot.cropRect) { mutableStateOf(snapshot.cropRect) }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(fittedSize) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = fittedSize.width.coerceAtLeast(1).toFloat()
                                            val h = fittedSize.height.coerceAtLeast(1).toFloat()
                                            val nx = start.x / w
                                            val ny = start.y / h
                                            val tol = 0.09f
                                            activeCropHandle = when {
                                                hypot(nx - draftCrop.left, ny - draftCrop.top) < tol -> CropDragHandle.TOP_LEFT
                                                hypot(nx - draftCrop.right, ny - draftCrop.top) < tol -> CropDragHandle.TOP_RIGHT
                                                hypot(nx - draftCrop.left, ny - draftCrop.bottom) < tol -> CropDragHandle.BOTTOM_LEFT
                                                hypot(nx - draftCrop.right, ny - draftCrop.bottom) < tol -> CropDragHandle.BOTTOM_RIGHT
                                                nx in draftCrop.left..draftCrop.right && ny in draftCrop.top..draftCrop.bottom -> CropDragHandle.MOVE
                                                else -> CropDragHandle.NONE
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (activeCropHandle == CropDragHandle.NONE) return@detectDragGestures
                                            change.consume()
                                            val w = fittedSize.width.coerceAtLeast(1).toFloat()
                                            val h = fittedSize.height.coerceAtLeast(1).toFloat()
                                            val dx = dragAmount.x / w
                                            val dy = dragAmount.y / h
                                            val minSpan = 0.14f
                                            draftCrop = when (activeCropHandle) {
                                                CropDragHandle.TOP_LEFT -> draftCrop.copy(
                                                    left = (draftCrop.left + dx).coerceIn(0f, draftCrop.right - minSpan),
                                                    top = (draftCrop.top + dy).coerceIn(0f, draftCrop.bottom - minSpan)
                                                )
                                                CropDragHandle.TOP_RIGHT -> draftCrop.copy(
                                                    right = (draftCrop.right + dx).coerceIn(draftCrop.left + minSpan, 1f),
                                                    top = (draftCrop.top + dy).coerceIn(0f, draftCrop.bottom - minSpan)
                                                )
                                                CropDragHandle.BOTTOM_LEFT -> draftCrop.copy(
                                                    left = (draftCrop.left + dx).coerceIn(0f, draftCrop.right - minSpan),
                                                    bottom = (draftCrop.bottom + dy).coerceIn(draftCrop.top + minSpan, 1f)
                                                )
                                                CropDragHandle.BOTTOM_RIGHT -> draftCrop.copy(
                                                    right = (draftCrop.right + dx).coerceIn(draftCrop.left + minSpan, 1f),
                                                    bottom = (draftCrop.bottom + dy).coerceIn(draftCrop.top + minSpan, 1f)
                                                )
                                                CropDragHandle.MOVE -> {
                                                    val cw = draftCrop.width
                                                    val ch = draftCrop.height
                                                    val nl = (draftCrop.left + dx).coerceIn(0f, 1f - cw)
                                                    val nt = (draftCrop.top + dy).coerceIn(0f, 1f - ch)
                                                    draftCrop.copy(left = nl, top = nt, right = nl + cw, bottom = nt + ch)
                                                }
                                                CropDragHandle.NONE -> draftCrop
                                            }
                                        },
                                        onDragEnd = {
                                            if (activeCropHandle != CropDragHandle.NONE) {
                                                onCommitSnapshot(snapshot.copy(cropRect = draftCrop))
                                            }
                                            activeCropHandle = CropDragHandle.NONE
                                        },
                                        onDragCancel = { activeCropHandle = CropDragHandle.NONE }
                                    )
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val cl = draftCrop.left * w
                            val ct = draftCrop.top * h
                            val cr = draftCrop.right * w
                            val cb = draftCrop.bottom * h
                            val shade = Color.Black.copy(alpha = 0.56f)

                            drawRect(shade, Offset.Zero, Size(w, ct))
                            drawRect(shade, Offset(0f, cb), Size(w, h - cb))
                            drawRect(shade, Offset(0f, ct), Size(cl, cb - ct))
                            drawRect(shade, Offset(cr, ct), Size(w - cr, cb - ct))

                            // Crop border & rule-of-thirds
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(cl, ct),
                                size = Size(cr - cl, cb - ct),
                                style = Stroke(width = 3f)
                            )
                            val thirdW = (cr - cl) / 3f
                            val thirdH = (cb - ct) / 3f
                            for (i in 1..2) {
                                drawLine(Color.White.copy(alpha = 0.35f), Offset(cl + thirdW * i, ct), Offset(cl + thirdW * i, cb), 1.5f)
                                drawLine(Color.White.copy(alpha = 0.35f), Offset(cl, ct + thirdH * i), Offset(cr, ct + thirdH * i), 1.5f)
                            }
                            listOf(Offset(cl, ct), Offset(cr, ct), Offset(cl, cb), Offset(cr, cb)).forEach { pt ->
                                drawCircle(Color(0xFF8AB4F8), radius = 12f, center = pt)
                                drawCircle(Color.White, radius = 12f, center = pt, style = Stroke(width = 3f))
                            }
                        }
                    }
                }
            }
        }

        // Bottom Google Photos-style Controls Tray
        Surface(
            color = Color(0xFF14161B),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    ImageEditorTab.CROP -> {
                        // Straighten slider + rotate/flip + aspect chips
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Straighten ${snapshot.straightenDegrees.roundToInt()}°",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFD0D5DD)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { onCommitSnapshot(snapshot.copy(rotation90 = snapshot.rotation90 - 90)) }
                                    ) {
                                        Icon(Icons.Default.RotateLeft, "Rotate left", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { onCommitSnapshot(snapshot.copy(rotation90 = snapshot.rotation90 + 90)) }
                                    ) {
                                        Icon(Icons.Default.RotateRight, "Rotate right", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { onCommitSnapshot(snapshot.copy(flipHorizontal = !snapshot.flipHorizontal)) }
                                    ) {
                                        Icon(
                                            Icons.Default.Flip,
                                            "Flip horizontal",
                                            tint = if (snapshot.flipHorizontal) Color(0xFF8AB4F8) else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = snapshot.straightenDegrees,
                                onValueChange = { onLiveAdjustSnapshot(snapshot.copy(straightenDegrees = it)) },
                                onValueChangeFinished = { onCommitSnapshot(snapshot) },
                                valueRange = -45f..45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFF8AB4F8),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CropAspectPreset.entries.forEach { preset ->
                                val selected = snapshot.aspectPreset == preset
                                Surface(
                                    color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF8AB4F8) else Color.Transparent),
                                    modifier = Modifier.clickable {
                                        val rect = applyAspectPreset(
                                            preset = preset,
                                            bitmapAspect = sourceBitmap.width.toFloat() / sourceBitmap.height.coerceAtLeast(1).toFloat(),
                                            rotation90 = snapshot.rotation90
                                        )
                                        onCommitSnapshot(snapshot.copy(aspectPreset = preset, cropRect = rect))
                                    }
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color(0xFF8AB4F8) else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    ImageEditorTab.ADJUST -> {
                        ImageAdjustTabContent(
                            snapshot = snapshot,
                            activeSubTab = activeAdjustSubTab,
                            activeMetric = activeMetric,
                            activeCurveChannel = activeCurveChannel,
                            onSubTabChange = onAdjustSubTabChange,
                            onMetricChange = onMetricChange,
                            onCurveChannelChange = onCurveChannelChange,
                            onLiveAdjustSnapshot = onLiveAdjustSnapshot,
                            onCommitSnapshot = onCommitSnapshot
                        )
                    }

                    ImageEditorTab.COLOR -> {
                        ImageColorTabContent(
                            snapshot = snapshot,
                            activeSubTab = activeColorSubTab,
                            activeHslBand = activeHslBand,
                            activeWheelZone = activeWheelZone,
                            activeWheelMetric = activeWheelMetric,
                            onSubTabChange = onColorSubTabChange,
                            onHslBandChange = onHslBandChange,
                            onWheelZoneChange = onWheelZoneChange,
                            onWheelMetricChange = onWheelMetricChange,
                            onLiveAdjustSnapshot = onLiveAdjustSnapshot,
                            onCommitSnapshot = onCommitSnapshot
                        )
                    }

                    ImageEditorTab.FILTERS -> {
                        if (snapshot.filterPreset != ImageFilterPreset.ORIGINAL) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Intensity ${(snapshot.filterIntensity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD0D5DD)
                                )
                                Slider(
                                    value = snapshot.filterIntensity,
                                    onValueChange = { onLiveAdjustSnapshot(snapshot.copy(filterIntensity = it)) },
                                    onValueChangeFinished = { onCommitSnapshot(snapshot) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color(0xFF8AB4F8),
                                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ImageFilterPreset.entries.forEach { preset ->
                                val selected = snapshot.filterPreset == preset
                                val gradedThumb = gradedFilterThumbs[preset]
                                val thumbMatrix = remember(preset, gradedThumb) {
                                    if (gradedThumb != null) {
                                        android.graphics.ColorMatrix().array
                                    } else {
                                        ImageEditorEngine.buildCombinedColorMatrix(
                                            adjustments = ImageAdjustments(),
                                            preset = preset,
                                            filterIntensity = 1f
                                        ).array
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable {
                                            onCommitSnapshot(snapshot.copy(filterPreset = preset, filterIntensity = 1f))
                                        }
                                        .testTag("filter_preset_${preset.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) Color(0xFF8AB4F8) else Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                    ) {
                                        Image(
                                            bitmap = (gradedThumb ?: thumbnailBitmap).asImageBitmap(),
                                            contentDescription = preset.label,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = ColorFilter.colorMatrix(ColorMatrix(thumbMatrix)),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (preset.isCinematic) {
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                modifier = Modifier.align(Alignment.TopStart)
                                            ) {
                                                Text(
                                                    text = "CINE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                    color = Color(0xFFFDD663),
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color(0xFF8AB4F8) else Color(0xFFB0B7C3),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    ImageEditorTab.MARKUP -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IMAGE_MARKUP_COLORS.forEach { color ->
                                val selected = color == markupColor
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onMarkupColorChange(color) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 28.dp else 24.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) Color(0xFF8AB4F8) else Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onMarkupThicknessCycle() }
                            ) {
                                Text(
                                    text = when (markupThicknessLevel) {
                                        0 -> "Thin"
                                        2 -> "Bold"
                                        else -> "Medium"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageMarkupToolChip("Pen", Icons.Default.Draw, markupTool == ImageMarkupTool.PEN) {
                                onMarkupToolChange(ImageMarkupTool.PEN)
                            }
                            ImageMarkupToolChip("Highlighter", Icons.Default.BorderColor, markupTool == ImageMarkupTool.HIGHLIGHTER) {
                                onMarkupToolChange(ImageMarkupTool.HIGHLIGHTER)
                            }
                            ImageMarkupToolChip("Text", Icons.Default.TextFields, markupTool == ImageMarkupTool.TEXT) {
                                onMarkupToolChange(ImageMarkupTool.TEXT)
                            }
                            ImageMarkupToolChip("Eraser", Icons.Default.AutoFixHigh, markupTool == ImageMarkupTool.ERASER) {
                                onMarkupToolChange(ImageMarkupTool.ERASER)
                            }
                        }
                    }
                }

                // Bottom 5-Tab Bar (Crop, Adjust, Color, Filters, Markup)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EditorBottomTabButton("Crop", Icons.Default.Crop, activeTab == ImageEditorTab.CROP, Modifier.weight(1f)) {
                        onTabChange(ImageEditorTab.CROP)
                    }
                    EditorBottomTabButton("Adjust", Icons.Default.Tune, activeTab == ImageEditorTab.ADJUST, Modifier.weight(1f)) {
                        onTabChange(ImageEditorTab.ADJUST)
                    }
                    EditorBottomTabButton("Color", Icons.Default.Palette, activeTab == ImageEditorTab.COLOR, Modifier.weight(1f)) {
                        onTabChange(ImageEditorTab.COLOR)
                    }
                    EditorBottomTabButton("Filters", Icons.Default.Filter, activeTab == ImageEditorTab.FILTERS, Modifier.weight(1f)) {
                        onTabChange(ImageEditorTab.FILTERS)
                    }
                    EditorBottomTabButton("Markup", Icons.Default.Draw, activeTab == ImageEditorTab.MARKUP, Modifier.weight(1f)) {
                        onTabChange(ImageEditorTab.MARKUP)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorBottomTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.2f) else Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("image_editor_tab_${label.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF8AB4F8) else Color(0xFF9AA0A6),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color(0xFF8AB4F8) else Color(0xFF9AA0A6),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ImageMarkupToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0xFF8AB4F8).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Color(0xFF8AB4F8) else Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(icon, label, tint = if (selected) Color(0xFF8AB4F8) else Color.White, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) Color(0xFF8AB4F8) else Color.White)
        }
    }
}

private fun applyAspectPreset(
    preset: CropAspectPreset,
    bitmapAspect: Float,
    rotation90: Int
): NormalizedCropRect {
    if (preset == CropAspectPreset.FREE) return NormalizedCropRect()
    val rot = ((rotation90 % 360) + 360) % 360
    val currentAspect = if (rot == 90 || rot == 270) 1f / bitmapAspect.coerceAtLeast(0.1f) else bitmapAspect.coerceAtLeast(0.1f)
    val targetRatio = if (preset == CropAspectPreset.ORIGINAL) currentAspect else (preset.ratio ?: currentAspect)
    val rel = targetRatio / currentAspect
    return if (rel > 1f) {
        val h = (1f / rel).coerceIn(0.2f, 1f)
        val top = (1f - h) / 2f
        NormalizedCropRect(left = 0f, top = top, right = 1f, bottom = top + h)
    } else {
        val w = rel.coerceIn(0.2f, 1f)
        val left = (1f - w) / 2f
        NormalizedCropRect(left = left, top = 0f, right = left + w, bottom = 1f)
    }
}

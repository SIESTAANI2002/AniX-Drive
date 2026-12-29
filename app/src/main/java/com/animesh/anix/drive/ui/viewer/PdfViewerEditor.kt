package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class PendingTextAnnotation(
    val pageIndex: Int,
    val normX: Float,
    val normY: Float
)

private data class PdfViewerPalette(
    val isDark: Boolean,
    val backdrop: Color,
    val topBar: Color,
    val pillSurface: Color,
    val sheetSurface: Color,
    val cardSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val chipBg: Color,
    val danger: Color,
    val disabled: Color
)

private fun buildPdfViewerPalette(isDark: Boolean, isAmoled: Boolean): PdfViewerPalette {
    return if (isDark) {
        PdfViewerPalette(
            isDark = true,
            backdrop = if (isAmoled) Color.Black else Color(0xFF0E1013),
            topBar = Color(0xFF14161A).copy(alpha = 0.92f),
            pillSurface = Color(0xFF1A1D24).copy(alpha = 0.95f),
            sheetSurface = Color(0xFF16191F),
            cardSurface = Color(0xFF1E222A),
            border = Color.White.copy(alpha = 0.10f),
            textPrimary = Color.White,
            textSecondary = Color(0xFFB0B7C3),
            accent = Color(0xFF8AB4F8),
            onAccent = Color(0xFF062E6F),
            chipBg = Color.White.copy(alpha = 0.08f),
            danger = Color(0xFFF28B82),
            disabled = Color(0xFF6B7280)
        )
    } else {
        PdfViewerPalette(
            isDark = false,
            backdrop = Color(0xFFE9EDF3),
            topBar = Color.White.copy(alpha = 0.96f),
            pillSurface = Color.White.copy(alpha = 0.97f),
            sheetSurface = Color(0xFFF8FAFC),
            cardSurface = Color.White,
            border = Color(0xFFD6DCE5),
            textPrimary = Color(0xFF1F242D),
            textSecondary = Color(0xFF5F6368),
            accent = Color(0xFF1A73E8),
            onAccent = Color.White,
            chipBg = Color(0xFFE8EEF7),
            danger = Color(0xFFD93025),
            disabled = Color(0xFFB0B7C3)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPdfViewerAndEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null,
    sessionOpener: (suspend (File) -> Result<PdfRenderSession>)? = null
) {
    if (sessionOpener == null && remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
        ArtefactPdfViewerAndEditor(
            source = source,
            driveRepository = driveRepository,
            onDismiss = onDismiss,
            onOpenExternal = onOpenExternal,
            onDownload = onDownload,
            onCloneClick = onCloneClick
        )
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val themeMode by ThemeManager.themeMode.collectAsState()
    val appearanceMode by ThemeManager.appearanceMode.collectAsState()
    val isAmoledBlack by ThemeManager.isAmoledBlack.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDarkViewer = themeMode.isDarkMode(systemDark, appearanceMode)
    val palette = remember(isDarkViewer, isAmoledBlack) {
        buildPdfViewerPalette(isDark = isDarkViewer, isAmoled = isDarkViewer && isAmoledBlack)
    }

    var pdfFile by remember(source) { mutableStateOf<File?>(null) }
    var session by remember(source) { mutableStateOf<PdfRenderSession?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var chromeVisible by remember { mutableStateOf(true) }
    var isContinuousScroll by remember { mutableStateOf(true) }
    var pagerPageIndex by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    // Annotation / Edit state
    var isEditMode by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(PdfAnnotationTool.PEN) }
    var activeColor by remember { mutableStateOf(PDF_INK_COLORS[0]) }
    var strokeThicknessLevel by remember { mutableIntStateOf(1) } // 0=thin, 1=medium, 2=thick
    var annotationsByPage by remember { mutableStateOf<Map<Int, List<PdfPageAnnotation>>>(emptyMap()) }
    var pageRotations by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var undoStack by remember { mutableStateOf<List<PdfAnnotationSnapshot>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<PdfAnnotationSnapshot>>(emptyList()) }
    var nextAnnId by remember { mutableLongStateOf(1L) }

    var showPageGridSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var pendingTextNote by remember { mutableStateOf<PendingTextAnnotation?>(null) }
    var textNoteDraft by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    val listState = rememberLazyListState()
    val totalPages = session?.pageCount?.coerceAtLeast(1) ?: 1
    val pagerState = rememberPagerState(
        initialPage = pagerPageIndex.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
        pageCount = { totalPages }
    )

    LaunchedEffect(pagerState.currentPage, isContinuousScroll) {
        if (!isContinuousScroll) {
            pagerPageIndex = pagerState.currentPage
        }
    }

    val hasEdits by remember(annotationsByPage, pageRotations) {
        derivedStateOf {
            annotationsByPage.values.any { it.isNotEmpty() } ||
                pageRotations.values.any { ((it % 360) + 360) % 360 != 0 }
        }
    }

    val currentPageIndex by remember(isContinuousScroll, pagerPageIndex, listState) {
        derivedStateOf {
            if (!isContinuousScroll) {
                pagerPageIndex
            } else {
                listState.firstVisibleItemIndex
            }
        }
    }

    fun pushUndoSnapshot() {
        undoStack = (undoStack + PdfAnnotationSnapshot(annotationsByPage, pageRotations)).takeLast(25)
        redoStack = emptyList()
    }

    fun undoAnnotation() {
        val last = undoStack.lastOrNull() ?: return
        redoStack = redoStack + PdfAnnotationSnapshot(annotationsByPage, pageRotations)
        undoStack = undoStack.dropLast(1)
        annotationsByPage = last.annotationsByPage
        pageRotations = last.pageRotations
    }

    fun redoAnnotation() {
        val next = redoStack.lastOrNull() ?: return
        undoStack = undoStack + PdfAnnotationSnapshot(annotationsByPage, pageRotations)
        redoStack = redoStack.dropLast(1)
        annotationsByPage = next.annotationsByPage
        pageRotations = next.pageRotations
    }

    fun addAnnotation(pageIndex: Int, annotation: PdfPageAnnotation) {
        pushUndoSnapshot()
        val existing = annotationsByPage[pageIndex].orEmpty()
        annotationsByPage = annotationsByPage + (pageIndex to (existing + annotation))
    }

    fun eraseAt(pageIndex: Int, normPoint: Offset) {
        val existing = annotationsByPage[pageIndex].orEmpty()
        if (existing.isEmpty()) return
        val hitThreshold = 0.045f
        val remaining = existing.filterNot { ann ->
            when (ann) {
                is PdfPageAnnotation.Stroke -> ann.points.any {
                    hypot(it.x - normPoint.x, it.y - normPoint.y) <= hitThreshold
                }
                is PdfPageAnnotation.HighlightBox -> {
                    val l = min(ann.left, ann.right) - 0.02f
                    val r = max(ann.left, ann.right) + 0.02f
                    val t = min(ann.top, ann.bottom) - 0.02f
                    val b = max(ann.top, ann.bottom) + 0.02f
                    normPoint.x in l..r && normPoint.y in t..b
                }
                is PdfPageAnnotation.TextNote -> {
                    abs(ann.x - normPoint.x) <= 0.12f && abs(ann.y - normPoint.y) <= 0.05f
                }
            }
        }
        if (remaining.size != existing.size) {
            pushUndoSnapshot()
            annotationsByPage = annotationsByPage + (pageIndex to remaining)
        }
    }

    fun clampPan(rawPan: Offset, scale: Float): Offset {
        if (scale <= 1.02f || viewportSize.width <= 0 || viewportSize.height <= 0) return Offset.Zero
        val maxX = ((viewportSize.width * scale) - viewportSize.width) / 2f
        val maxY = ((viewportSize.height * scale) - viewportSize.height) / 2f
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY)
        )
    }

    fun navigateToPage(targetPageIndex: Int) {
        val maxIdx = (session?.pageCount ?: 1) - 1
        val target = targetPageIndex.coerceIn(0, maxIdx.coerceAtLeast(0))
        scope.launch {
            if (isContinuousScroll) {
                listState.scrollToItem(target)
            } else {
                pagerPageIndex = target
                pagerState.scrollToPage(target)
            }
        }
    }

    fun exportAndRun(onReady: (File) -> Unit) {
        val activeSession = session ?: return
        val baseFile = pdfFile
        if (!hasEdits && baseFile != null && baseFile.isFile) {
            onReady(baseFile)
            return
        }
        if (isExporting) return
        isExporting = true
        scope.launch {
            val outDir = File(context.cacheDir, "viewer_cache/pdf_exports").apply {
                if (!exists()) mkdirs()
            }
            val safeName = DriveWorkspaceExport.ensureExtension(
                DriveWorkspaceExport.sanitizeFileName(source.displayName),
                "pdf"
            )
            val outFile = File(outDir, "${System.currentTimeMillis()}_$safeName")
            val result = activeSession.exportAnnotatedPdf(
                outputFile = outFile,
                annotationsByPage = annotationsByPage,
                pageRotations = pageRotations
            )
            isExporting = false
            if (result.isSuccess) {
                onReady(result.getOrThrow())
            } else {
                Toast.makeText(
                    context,
                    "PDF export failed: ${result.exceptionOrNull()?.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        session?.close()
        session = null
        val fileResult = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileResult.isFailure) {
            isLoading = false
            loadError = fileResult.exceptionOrNull()?.localizedMessage ?: "Failed to load PDF document."
            return@LaunchedEffect
        }
        val loadedFile = fileResult.getOrThrow()
        pdfFile = loadedFile
        val openedSession = sessionOpener?.invoke(loadedFile) ?: PdfRenderSession.open(loadedFile)
        isLoading = false
        if (openedSession.isSuccess) {
            session = openedSession.getOrThrow()
        } else {
            loadError = openedSession.exceptionOrNull()?.localizedMessage ?: "Could not render PDF document."
        }
    }

    BackHandler(enabled = isEditMode || showPageGridSheet) {
        if (showPageGridSheet) {
            showPageGridSheet = false
        } else if (isEditMode) {
            isEditMode = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            session?.close()
        }
    }

    // Coordinates zoomed pan with LazyColumn vertical scroll and HorizontalPager horizontal swipe
    val zoomNestedScroll = remember(viewportSize, isContinuousScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (zoomScale <= 1.02f || viewportSize.width <= 0 || viewportSize.height <= 0) {
                    return Offset.Zero
                }
                val maxX = ((viewportSize.width * zoomScale) - viewportSize.width) / 2f
                val maxY = ((viewportSize.height * zoomScale) - viewportSize.height) / 2f

                var consumedX = 0f
                var consumedY = 0f

                if (isContinuousScroll) {
                    // Continuous vertical scroll: consume Y pan until hitting top/bottom zoomed edges, then let LazyColumn scroll
                    if (abs(available.y) > 0.01f && maxY > 0f) {
                        val targetY = (panOffset.y + available.y).coerceIn(-maxY, maxY)
                        consumedY = targetY - panOffset.y
                    }
                } else {
                    // Horizontal swipe pager: consume X pan until hitting left/right zoomed edges, then let HorizontalPager flip pages
                    if (abs(available.x) > 0.01f && maxX > 0f) {
                        val targetX = (panOffset.x + available.x).coerceIn(-maxX, maxX)
                        consumedX = targetX - panOffset.x
                    }
                }

                if (consumedX != 0f || consumedY != 0f) {
                    panOffset = Offset(panOffset.x + consumedX, panOffset.y + consumedY)
                }
                return Offset(consumedX, consumedY)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backdrop)
            .onSizeChanged { viewportSize = it }
            .testTag("pdf_viewer_root")
    ) {
        // Theme marker node for UI tests & semantics
        Box(modifier = Modifier.testTag(if (palette.isDark) "pdf_theme_dark" else "pdf_theme_light"))

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = palette.accent)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Preparing PDF pages...", color = palette.textPrimary)
                }
            }
            loadError != null || session == null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = Color(0xFFEF5350),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = loadError ?: "Could not render PDF in-app.",
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(onClick = { onOpenExternal(pdfFile) }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open with another PDF app")
                    }
                }
            }
            else -> {
                val activeSession = session!!
                val pageCount = activeSession.pageCount
                val clampedCurrent = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

                // Zoomable / Pannable document surface
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(zoomNestedScroll)
                        // Two-finger pinch zoom & pan runs on Initial pass so it ALWAYS works (both Read and Edit modes)
                        .pointerInput(viewportSize) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (zoomChange != 1f || panChange != Offset.Zero) {
                                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 5f)
                                            val normalizedScale = if (newScale < 1.02f) 1f else newScale
                                            zoomScale = normalizedScale
                                            panOffset = if (normalizedScale <= 1.02f) {
                                                Offset.Zero
                                            } else {
                                                clampPan(panOffset + panChange, normalizedScale)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                    if (pressedCount == 0) break
                                }
                            }
                        }
                        // Single-finger cross-axis pan when zoomed in Read mode or when Hand/Pan tool is selected in Edit mode
                        .pointerInput(isEditMode, activeTool, isContinuousScroll, zoomScale, viewportSize) {
                            if (zoomScale <= 1.02f) return@pointerInput
                            val allowPanDrag = !isEditMode || activeTool == PdfAnnotationTool.NONE
                            if (!allowPanDrag) return@pointerInput

                            if (isEditMode && activeTool == PdfAnnotationTool.NONE) {
                                // Full 2D pan in Edit Hand/Pan tool mode
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + dragAmount, zoomScale)
                                }
                            } else if (isContinuousScroll) {
                                // Continuous vertical scroll owns Y; handle X panning cleanly here
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + Offset(dragAmount, 0f), zoomScale)
                                }
                            } else {
                                // HorizontalPager owns X swipes; handle Y panning cleanly here
                                detectVerticalDragGestures { change, dragAmount ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + Offset(0f, dragAmount), zoomScale)
                                }
                            }
                        }
                        // Tap / Double-tap zoom
                        .pointerInput(isEditMode, activeTool) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (!isEditMode || activeTool == PdfAnnotationTool.NONE) {
                                        if (zoomScale > 1.2f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.2f
                                        }
                                    }
                                },
                                onTap = {
                                    if (!isEditMode) {
                                        chromeVisible = !chromeVisible
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    ) {
                        if (isContinuousScroll) {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = !isEditMode || activeTool == PdfAnnotationTool.NONE,
                                contentPadding = PaddingValues(
                                    top = 92.dp,
                                    bottom = if (isEditMode) 220.dp else 136.dp,
                                    start = 10.dp,
                                    end = 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_continuous_list")
                            ) {
                                items(
                                    count = pageCount,
                                    key = { it }
                                ) { pageIndex ->
                                    PdfPaperPageItem(
                                        session = activeSession,
                                        pageIndex = pageIndex,
                                        rotationDegrees = pageRotations[pageIndex] ?: 0,
                                        viewportWidthPx = viewportSize.width,
                                        zoomTierScale = zoomScale,
                                        annotations = annotationsByPage[pageIndex].orEmpty(),
                                        isEditMode = isEditMode,
                                        activeTool = activeTool,
                                        activeColor = activeColor,
                                        strokeThicknessLevel = strokeThicknessLevel,
                                        nextIdProvider = { nextAnnId++ },
                                        onCommitAnnotation = { addAnnotation(pageIndex, it) },
                                        onRequestTextAt = { x, y ->
                                            textNoteDraft = ""
                                            pendingTextNote = PendingTextAnnotation(pageIndex, x, y)
                                        },
                                        onEraseAt = { pt -> eraseAt(pageIndex, pt) }
                                    )
                                }
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !isEditMode || activeTool == PdfAnnotationTool.NONE,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_horizontal_pager")
                            ) { pageIndex ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            top = 86.dp,
                                            bottom = if (isEditMode) 216.dp else 124.dp,
                                            start = 12.dp,
                                            end = 12.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PdfPaperPageItem(
                                        session = activeSession,
                                        pageIndex = pageIndex,
                                        rotationDegrees = pageRotations[pageIndex] ?: 0,
                                        viewportWidthPx = viewportSize.width,
                                        zoomTierScale = zoomScale,
                                        annotations = annotationsByPage[pageIndex].orEmpty(),
                                        isEditMode = isEditMode,
                                        activeTool = activeTool,
                                        activeColor = activeColor,
                                        strokeThicknessLevel = strokeThicknessLevel,
                                        nextIdProvider = { nextAnnId++ },
                                        onCommitAnnotation = { addAnnotation(pageIndex, it) },
                                        onRequestTextAt = { x, y ->
                                            textNoteDraft = ""
                                            pendingTextNote = PendingTextAnnotation(pageIndex, x, y)
                                        },
                                        onEraseAt = { pt -> eraseAt(pageIndex, pt) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Top Theme-Synced Chrome
                AnimatedVisibility(
                    visible = chromeVisible || isEditMode,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut() + slideOutVertically { -it },
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = palette.topBar,
                        border = BorderStroke(1.dp, palette.border),
                        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_top_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.statusBars.union(
                                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                    )
                                )
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (isEditMode) {
                                        isEditMode = false
                                    } else {
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.testTag("pdf_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isEditMode) "Exit edit mode" else "Close PDF",
                                    tint = palette.textPrimary
                                )
                            }

                            Surface(
                                color = Color(0xFFEF5350).copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "AniX PDF",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFEA4335)
                                    )
                                    Text("•", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = source.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Page ${clampedCurrent + 1} / $pageCount • ${(zoomScale * 100).roundToInt()}%" +
                                        if (hasEdits) " • Edited" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1
                                )
                            }

                            // Grid Thumbnails button
                            IconButton(
                                onClick = { showPageGridSheet = true },
                                modifier = Modifier.testTag("pdf_grid_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = "Pages grid",
                                    tint = palette.textPrimary
                                )
                            }

                            // Layout switch (Continuous vertical scroll <-> Horizontal Swipe mode)
                            if (!isEditMode) {
                                IconButton(
                                    onClick = {
                                        if (isContinuousScroll) {
                                            val target = clampedCurrent
                                            pagerPageIndex = target
                                            isContinuousScroll = false
                                            scope.launch { pagerState.scrollToPage(target) }
                                        } else {
                                            val target = pagerState.currentPage
                                            isContinuousScroll = true
                                            scope.launch { listState.scrollToItem(target) }
                                        }
                                    },
                                    modifier = Modifier.testTag("pdf_layout_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isContinuousScroll) Icons.Default.ViewCarousel else Icons.Default.ViewAgenda,
                                        contentDescription = if (isContinuousScroll) "Switch to horizontal swipe" else "Switch to continuous scroll",
                                        tint = palette.textPrimary
                                    )
                                }
                            }

                            // Print button
                            IconButton(
                                onClick = {
                                    exportAndRun { fileToPrint ->
                                        PdfPrintHelper.printPdfFile(
                                            context = context,
                                            pdfFile = fileToPrint,
                                            jobName = source.displayName
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("pdf_print_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = "Print PDF",
                                    tint = palette.textPrimary
                                )
                            }

                            if (hasEdits || isEditMode) {
                                IconButton(
                                    onClick = {
                                        exportAndRun { exported ->
                                            pendingSavePayload = PendingSavePayload(
                                                editedFile = exported,
                                                suggestedFileName = DriveWorkspaceExport.ensureExtension(source.displayName, "pdf"),
                                                mimeType = "application/pdf"
                                            )
                                        }
                                    },
                                    enabled = !isExporting,
                                    modifier = Modifier.testTag("pdf_save_button")
                                ) {
                                    if (isExporting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.accent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = "Save PDF",
                                            tint = palette.accent
                                        )
                                    }
                                }
                            } else {
                                if (onDownload != null && source.canDownload) {
                                    IconButton(
                                        onClick = onDownload,
                                        modifier = Modifier.testTag("viewer_download_button")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = palette.textPrimary)
                                    }
                                }
                                IconButton(
                                    onClick = { onOpenExternal(pdfFile) },
                                    modifier = Modifier.testTag("viewer_open_external_button")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = "Open external", tint = palette.accent)
                                }
                                if (onCloneClick != null) {
                                    IconButton(
                                        onClick = onCloneClick,
                                        modifier = Modifier.testTag("viewer_clone_button")
                                    ) {
                                        Icon(Icons.Default.CloudSync, contentDescription = "Clone", tint = palette.accent)
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Bottom Navigation / Annotation Chrome
                AnimatedVisibility(
                    visible = chromeVisible || isEditMode,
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
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    if (isEditMode) {
                        PdfAnnotationToolbar(
                            palette = palette,
                            activeTool = activeTool,
                            activeColor = activeColor,
                            strokeThicknessLevel = strokeThicknessLevel,
                            zoomScale = zoomScale,
                            canUndo = undoStack.isNotEmpty(),
                            canRedo = redoStack.isNotEmpty(),
                            hasPageAnnotations = annotationsByPage[clampedCurrent]?.isNotEmpty() == true,
                            onSelectTool = { activeTool = it },
                            onSelectColor = { activeColor = it },
                            onCycleThickness = { strokeThicknessLevel = (strokeThicknessLevel + 1) % 3 },
                            onZoomOut = {
                                val newScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                zoomScale = newScale
                                if (newScale <= 1.02f) {
                                    panOffset = Offset.Zero
                                } else {
                                    panOffset = clampPan(panOffset, newScale)
                                }
                            },
                            onZoomIn = {
                                zoomScale = (zoomScale + 0.5f).coerceAtMost(5f)
                            },
                            onZoomReset = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            onRotatePage = {
                                pushUndoSnapshot()
                                val currentRot = pageRotations[clampedCurrent] ?: 0
                                pageRotations = pageRotations + (clampedCurrent to ((currentRot + 90) % 360))
                            },
                            onUndo = { undoAnnotation() },
                            onRedo = { redoAnnotation() },
                            onClearPage = {
                                if (annotationsByPage[clampedCurrent]?.isNotEmpty() == true) {
                                    pushUndoSnapshot()
                                    annotationsByPage = annotationsByPage - clampedCurrent
                                }
                            },
                            onSaveClick = {
                                exportAndRun { exported ->
                                    pendingSavePayload = PendingSavePayload(
                                        editedFile = exported,
                                        suggestedFileName = DriveWorkspaceExport.ensureExtension(source.displayName, "pdf"),
                                        mimeType = "application/pdf"
                                    )
                                }
                            },
                            onDone = { isEditMode = false }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Page & Zoom capsule
                            Surface(
                                color = palette.pillSurface,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, palette.border),
                                shadowElevation = if (palette.isDark) 0.dp else 4.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!isContinuousScroll) {
                                        IconButton(
                                            onClick = {
                                                if (clampedCurrent > 0) {
                                                    navigateToPage(clampedCurrent - 1)
                                                }
                                            },
                                            enabled = clampedCurrent > 0
                                        ) {
                                            Icon(
                                                Icons.Default.NavigateBefore,
                                                "Previous page",
                                                tint = if (clampedCurrent > 0) palette.textPrimary else palette.disabled,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${clampedCurrent + 1} / $pageCount",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showPageGridSheet = true }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("pdf_page_badge")
                                    )

                                    if (pageCount > 1) {
                                        Slider(
                                            value = clampedCurrent.toFloat(),
                                            onValueChange = { target ->
                                                val idx = target.roundToInt().coerceIn(0, pageCount - 1)
                                                navigateToPage(idx)
                                            },
                                            valueRange = 0f..(pageCount - 1).toFloat(),
                                            colors = SliderDefaults.colors(
                                                thumbColor = palette.accent,
                                                activeTrackColor = palette.accent,
                                                inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(28.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    if (!isContinuousScroll) {
                                        IconButton(
                                            onClick = {
                                                if (clampedCurrent < pageCount - 1) {
                                                    navigateToPage(clampedCurrent + 1)
                                                }
                                            },
                                            enabled = clampedCurrent < pageCount - 1
                                        ) {
                                            Icon(
                                                Icons.Default.NavigateNext,
                                                "Next page",
                                                tint = if (clampedCurrent < pageCount - 1) palette.textPrimary else palette.disabled,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val newScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                            zoomScale = newScale
                                            if (newScale <= 1.02f) {
                                                panOffset = Offset.Zero
                                            } else {
                                                panOffset = clampPan(panOffset, newScale)
                                            }
                                        },
                                        enabled = zoomScale > 1f,
                                        modifier = Modifier.testTag("pdf_zoom_out_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Remove,
                                            "Zoom out",
                                            tint = if (zoomScale > 1f) palette.textPrimary else palette.disabled,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            zoomScale = (zoomScale + 0.5f).coerceAtMost(5f)
                                        },
                                        enabled = zoomScale < 5f,
                                        modifier = Modifier.testTag("pdf_zoom_in_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            "Zoom in",
                                            tint = if (zoomScale < 5f) palette.textPrimary else palette.disabled,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Edit / Annotate FAB (preserves zoom so user can zoom in & edit)
                            ExtendedFloatingActionButton(
                                onClick = { isEditMode = true },
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                                shape = RoundedCornerShape(18.dp),
                                icon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                text = {
                                    Text("Edit", fontWeight = FontWeight.Bold)
                                },
                                modifier = Modifier.testTag("pdf_edit_fab")
                            )
                        }
                    }
                }
            }
        }
    }

    // Page Thumbnails Grid Sheet
    if (showPageGridSheet && session != null) {
        val activeSession = session!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPageGridSheet = false },
            sheetState = sheetState,
            containerColor = palette.sheetSurface,
            tonalElevation = 0.dp,
            contentColor = palette.textPrimary,
            modifier = Modifier.testTag("pdf_page_grid_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "All Pages (${activeSession.pageCount})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (isContinuousScroll) "Tap a page to scroll" else "Tap a page to swipe view",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                showPageGridSheet = false
                                showJumpDialog = true
                            },
                            modifier = Modifier.testTag("pdf_grid_jump_button")
                        ) {
                            Text("Go to #", color = palette.accent, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { showPageGridSheet = false }) {
                            Icon(Icons.Default.Close, "Close pages grid", tint = palette.textPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    items(activeSession.pageCount, key = { it }) { pageIdx ->
                        val isCurrent = pageIdx == currentPageIndex
                        val rotation = pageRotations[pageIdx] ?: 0
                        val hasPageAnns = annotationsByPage[pageIdx]?.isNotEmpty() == true || ((rotation % 360) + 360) % 360 != 0
                        var thumbBitmap by remember(pageIdx, rotation) {
                            mutableStateOf<Bitmap?>(activeSession.getCachedBitmap(pageIdx, 360))
                        }

                        LaunchedEffect(pageIdx, rotation) {
                            activeSession.renderPage(
                                pageIndex = pageIdx,
                                targetWidthPx = 360,
                                rotationDegrees = rotation
                            )?.let { thumbBitmap = it }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showPageGridSheet = false
                                    navigateToPage(pageIdx)
                                }
                                .padding(2.dp)
                                .testTag("pdf_grid_tile_$pageIdx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(activeSession.pageDimensions[pageIdx].aspectRatio(rotation))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(
                                        width = if (isCurrent) 2.5.dp else 1.dp,
                                        color = if (isCurrent) palette.accent else palette.border,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = thumbBitmap
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Page ${pageIdx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.accent
                                    )
                                }

                                if (hasPageAnns) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Page ${pageIdx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) palette.accent else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog && session != null) {
        val maxPage = session!!.pageCount
        var jumpInput by remember(showJumpDialog) {
            mutableStateOf((currentPageIndex + 1).coerceIn(1, maxPage).toString())
        }
        AnimatedStudioDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = palette.sheetSurface,
            title = { Text("Go to page (1–$maxPage)", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = jumpInput,
                    onValueChange = { value -> jumpInput = value.filter { it.isDigit() } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Page number") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.textSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = (jumpInput.toIntOrNull() ?: 1).coerceIn(1, maxPage) - 1
                        showJumpDialog = false
                        navigateToPage(target)
                    }
                ) {
                    Text("Go", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    pendingTextNote?.let { noteTarget ->
        AnimatedStudioDialog(
            onDismissRequest = { pendingTextNote = null },
            containerColor = palette.sheetSurface,
            title = { Text("Add PDF text note", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = textNoteDraft,
                    onValueChange = { textNoteDraft = it },
                    placeholder = { Text("Enter note text...", color = palette.textSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.textSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = textNoteDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            addAnnotation(
                                noteTarget.pageIndex,
                                PdfPageAnnotation.TextNote(
                                    id = nextAnnId++,
                                    x = noteTarget.normX,
                                    y = noteTarget.normY,
                                    text = trimmed,
                                    colorArgb = activeColor.toInkArgb()
                                )
                            )
                        }
                        pendingTextNote = null
                    }
                ) {
                    Text("Add", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextNote = null }) {
                    Text("Cancel", color = palette.textSecondary)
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
            onSaved = { _, _ -> pendingSavePayload = null }
        )
    }
}

@Composable
private fun PdfPaperPageItem(
    session: PdfRenderSession,
    pageIndex: Int,
    rotationDegrees: Int,
    viewportWidthPx: Int,
    zoomTierScale: Float,
    annotations: List<PdfPageAnnotation>,
    isEditMode: Boolean,
    activeTool: PdfAnnotationTool,
    activeColor: Color,
    strokeThicknessLevel: Int,
    nextIdProvider: () -> Long,
    onCommitAnnotation: (PdfPageAnnotation) -> Unit,
    onRequestTextAt: (Float, Float) -> Unit,
    onEraseAt: (Offset) -> Unit
) {
    val dim = session.pageDimensions[pageIndex]
    val aspect = dim.aspectRatio(rotationDegrees)
    val renderWidthTier = remember(viewportWidthPx, zoomTierScale) {
        val baseWidth = if (viewportWidthPx > 0) viewportWidthPx else 1080
        val multiplier = when {
            zoomTierScale >= 2.4f -> 2.0f
            zoomTierScale >= 1.5f -> 1.5f
            else -> 1.15f
        }
        (baseWidth * multiplier).roundToInt().coerceIn(800, 2200)
    }

    var pageBitmap by remember(pageIndex, renderWidthTier, rotationDegrees) {
        mutableStateOf<Bitmap?>(session.getCachedBitmap(pageIndex, renderWidthTier))
    }

    LaunchedEffect(pageIndex, renderWidthTier, rotationDegrees) {
        val rendered = session.renderPage(
            pageIndex = pageIndex,
            targetWidthPx = renderWidthTier,
            rotationDegrees = rotationDegrees
        )
        if (rendered != null) {
            pageBitmap = rendered
        }
    }

    var pageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var boxDragStart by remember { mutableStateOf<Offset?>(null) }
    var boxDragEnd by remember { mutableStateOf<Offset?>(null) }

    val textMeasurer = rememberTextMeasurer()

    val strokeWidthFrac = remember(strokeThicknessLevel, activeTool) {
        val base = when (strokeThicknessLevel) {
            0 -> 0.0035f
            2 -> 0.011f
            else -> 0.0065f
        }
        if (activeTool == PdfAnnotationTool.HIGHLIGHTER) base * 3.2f else base
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .shadow(6.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .onSizeChanged { pageBoxSize = it }
            .pointerInput(isEditMode, activeTool, pageBoxSize, activeColor, strokeWidthFrac) {
                if (!isEditMode || activeTool == PdfAnnotationTool.NONE) return@pointerInput
                if (activeTool == PdfAnnotationTool.TEXT) {
                    detectTapGestures { tapOffset ->
                        val w = pageBoxSize.width.coerceAtLeast(1).toFloat()
                        val h = pageBoxSize.height.coerceAtLeast(1).toFloat()
                        onRequestTextAt((tapOffset.x / w).coerceIn(0.03f, 0.9f), (tapOffset.y / h).coerceIn(0.05f, 0.95f))
                    }
                } else if (activeTool == PdfAnnotationTool.ERASER) {
                    detectTapGestures { tapOffset ->
                        val w = pageBoxSize.width.coerceAtLeast(1).toFloat()
                        val h = pageBoxSize.height.coerceAtLeast(1).toFloat()
                        onEraseAt(Offset((tapOffset.x / w).coerceIn(0f, 1f), (tapOffset.y / h).coerceIn(0f, 1f)))
                    }
                }
            }
            .pointerInput(isEditMode, activeTool, pageBoxSize, activeColor, strokeWidthFrac) {
                if (!isEditMode || activeTool == PdfAnnotationTool.NONE || activeTool == PdfAnnotationTool.TEXT) {
                    return@pointerInput
                }
                detectDragGestures(
                    onDragStart = { start ->
                        val w = pageBoxSize.width.coerceAtLeast(1).toFloat()
                        val h = pageBoxSize.height.coerceAtLeast(1).toFloat()
                        val norm = Offset((start.x / w).coerceIn(0f, 1f), (start.y / h).coerceIn(0f, 1f))
                        when (activeTool) {
                            PdfAnnotationTool.PEN, PdfAnnotationTool.HIGHLIGHTER -> activeStrokePoints = listOf(norm)
                            PdfAnnotationTool.RECT -> {
                                boxDragStart = norm
                                boxDragEnd = norm
                            }
                            PdfAnnotationTool.ERASER -> onEraseAt(norm)
                            else -> Unit
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = pageBoxSize.width.coerceAtLeast(1).toFloat()
                        val h = pageBoxSize.height.coerceAtLeast(1).toFloat()
                        val norm = Offset((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                        when (activeTool) {
                            PdfAnnotationTool.PEN, PdfAnnotationTool.HIGHLIGHTER -> {
                                activeStrokePoints = activeStrokePoints + norm
                            }
                            PdfAnnotationTool.RECT -> {
                                boxDragEnd = norm
                            }
                            PdfAnnotationTool.ERASER -> onEraseAt(norm)
                            else -> Unit
                        }
                    },
                    onDragEnd = {
                        when (activeTool) {
                            PdfAnnotationTool.PEN, PdfAnnotationTool.HIGHLIGHTER -> {
                                if (activeStrokePoints.size >= 2) {
                                    onCommitAnnotation(
                                        PdfPageAnnotation.Stroke(
                                            id = nextIdProvider(),
                                            points = activeStrokePoints,
                                            colorArgb = activeColor.toInkArgb(),
                                            widthFraction = strokeWidthFrac,
                                            isHighlighter = activeTool == PdfAnnotationTool.HIGHLIGHTER
                                        )
                                    )
                                }
                                activeStrokePoints = emptyList()
                            }
                            PdfAnnotationTool.RECT -> {
                                val start = boxDragStart
                                val end = boxDragEnd
                                if (start != null && end != null && hypot(end.x - start.x, end.y - start.y) > 0.02f) {
                                    onCommitAnnotation(
                                        PdfPageAnnotation.HighlightBox(
                                            id = nextIdProvider(),
                                            left = start.x,
                                            top = start.y,
                                            right = end.x,
                                            bottom = end.y,
                                            colorArgb = activeColor.toInkArgb()
                                        )
                                    )
                                }
                                boxDragStart = null
                                boxDragEnd = null
                            }
                            else -> Unit
                        }
                    },
                    onDragCancel = {
                        activeStrokePoints = emptyList()
                        boxDragStart = null
                        boxDragEnd = null
                    }
                )
            }
    ) {
        val bmp = pageBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = Color(0xFF9AA0A6)
                )
            }
        }

        // Vector annotation overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            annotations.forEach { ann ->
                when (ann) {
                    is PdfPageAnnotation.Stroke -> {
                        if (ann.points.size >= 2) {
                            val path = Path().apply {
                                val first = ann.points.first()
                                moveTo(first.x * w, first.y * h)
                                for (i in 1 until ann.points.size) {
                                    lineTo(ann.points[i].x * w, ann.points[i].y * h)
                                }
                            }
                            drawPath(
                                path = path,
                                color = Color(ann.colorArgb).copy(alpha = if (ann.isHighlighter) 0.38f else 1f),
                                style = Stroke(
                                    width = max(2f, ann.widthFraction * w),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    is PdfPageAnnotation.HighlightBox -> {
                        val l = min(ann.left, ann.right) * w
                        val t = min(ann.top, ann.bottom) * h
                        val bw = abs(ann.right - ann.left) * w
                        val bh = abs(ann.bottom - ann.top) * h
                        val c = Color(ann.colorArgb)
                        drawRect(color = c.copy(alpha = 0.28f), topLeft = Offset(l, t), size = Size(bw, bh))
                        drawRect(
                            color = c.copy(alpha = 0.85f),
                            topLeft = Offset(l, t),
                            size = Size(bw, bh),
                            style = Stroke(width = max(2f, w * 0.004f))
                        )
                    }
                    is PdfPageAnnotation.TextNote -> {
                        val pxSize = max(12f, ann.textSizeFraction * w)
                        val measured = textMeasurer.measure(
                            text = AnnotatedString(ann.text),
                            style = TextStyle(
                                color = Color(ann.colorArgb),
                                fontSize = (pxSize / density).sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(ann.x * w, (ann.y * h - pxSize).coerceAtLeast(0f))
                        )
                    }
                }
            }

            if (activeStrokePoints.size >= 2) {
                val livePath = Path().apply {
                    moveTo(activeStrokePoints.first().x * w, activeStrokePoints.first().y * h)
                    for (i in 1 until activeStrokePoints.size) {
                        lineTo(activeStrokePoints[i].x * w, activeStrokePoints[i].y * h)
                    }
                }
                drawPath(
                    path = livePath,
                    color = activeColor.copy(alpha = if (activeTool == PdfAnnotationTool.HIGHLIGHTER) 0.38f else 1f),
                    style = Stroke(
                        width = max(2f, strokeWidthFrac * w),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val start = boxDragStart
            val end = boxDragEnd
            if (start != null && end != null) {
                val l = min(start.x, end.x) * w
                val t = min(start.y, end.y) * h
                val bw = abs(end.x - start.x) * w
                val bh = abs(end.y - start.y) * h
                drawRect(color = activeColor.copy(alpha = 0.28f), topLeft = Offset(l, t), size = Size(bw, bh))
                drawRect(
                    color = activeColor,
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = max(2f, w * 0.004f))
                )
            }
        }

        // Subtle page tag in top-right corner
        Surface(
            color = Color.Black.copy(alpha = 0.45f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "${pageIndex + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun PdfAnnotationToolbar(
    palette: PdfViewerPalette,
    activeTool: PdfAnnotationTool,
    activeColor: Color,
    strokeThicknessLevel: Int,
    zoomScale: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    hasPageAnnotations: Boolean,
    onSelectTool: (PdfAnnotationTool) -> Unit,
    onSelectColor: (Color) -> Unit,
    onCycleThickness: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomReset: () -> Unit,
    onRotatePage: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearPage: () -> Unit,
    onSaveClick: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_annotation_toolbar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Edit Zoom Pill (right-aligned) + Separated Quick Actions (Undo, Redo, Rotate, Delete)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = palette.pillSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                    modifier = Modifier.testTag("pdf_edit_zoom_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onZoomOut,
                            enabled = zoomScale > 1f,
                            modifier = Modifier.testTag("pdf_edit_zoom_out")
                        ) {
                            Icon(
                                Icons.Default.Remove,
                                "Zoom out",
                                tint = if (zoomScale > 1f) palette.textPrimary else palette.disabled,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = zoomScale > 1.02f, onClick = onZoomReset)
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("pdf_edit_zoom_badge")
                        )
                        IconButton(
                            onClick = onZoomIn,
                            enabled = zoomScale < 5f,
                            modifier = Modifier.testTag("pdf_edit_zoom_in")
                        ) {
                            Icon(
                                Icons.Default.Add,
                                "Zoom in",
                                tint = if (zoomScale < 5f) palette.textPrimary else palette.disabled,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = palette.pillSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_editor_quick_actions")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("pdf_action_undo")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            "Undo",
                            tint = if (canUndo) palette.textPrimary else palette.disabled,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("pdf_action_redo")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            "Redo",
                            tint = if (canRedo) palette.textPrimary else palette.disabled,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRotatePage,
                        modifier = Modifier.testTag("pdf_action_rotate")
                    ) {
                        Icon(
                            Icons.Default.RotateRight,
                            "Rotate page 90 degrees",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClearPage,
                        enabled = hasPageAnnotations,
                        modifier = Modifier.testTag("pdf_action_delete")
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            "Delete page annotations",
                            tint = if (hasPageAnnotations) palette.danger else palette.disabled,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Drawing Tools & Ink Palette Dock
        Surface(
            color = palette.pillSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = if (palette.isDark) 0.dp else 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Color & Stroke Thickness Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PDF_INK_COLORS.forEach { color ->
                        val selected = color == activeColor
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectColor(color) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 28.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.border,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        color = palette.chipBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onCycleThickness() }
                    ) {
                        Text(
                            text = when (strokeThicknessLevel) {
                                0 -> "Thin"
                                2 -> "Bold"
                                else -> "Med"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        color = palette.accent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSaveClick() }
                            .testTag("pdf_toolbar_save_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Save, null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.onAccent)
                        }
                    }

                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.Default.Check,
                            "Done editing",
                            tint = if (palette.isDark) Color(0xFF81C995) else Color(0xFF188038)
                        )
                    }
                }

                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

                // Drawing Tool Chips + Pan Tool
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PdfToolChip(
                        label = "Pan",
                        icon = Icons.Default.PanTool,
                        selected = activeTool == PdfAnnotationTool.NONE,
                        palette = palette,
                        testTag = "pdf_tool_pan"
                    ) {
                        onSelectTool(PdfAnnotationTool.NONE)
                    }
                    PdfToolChip(
                        label = "Pen",
                        icon = Icons.Default.Draw,
                        selected = activeTool == PdfAnnotationTool.PEN,
                        palette = palette
                    ) {
                        onSelectTool(PdfAnnotationTool.PEN)
                    }
                    PdfToolChip(
                        label = "Highlight",
                        icon = Icons.Default.BorderColor,
                        selected = activeTool == PdfAnnotationTool.HIGHLIGHTER,
                        palette = palette,
                        testTag = "pdf_tool_highlighter"
                    ) {
                        onSelectTool(PdfAnnotationTool.HIGHLIGHTER)
                    }
                    PdfToolChip(
                        label = "Box",
                        icon = Icons.Default.CropFree,
                        selected = activeTool == PdfAnnotationTool.RECT,
                        palette = palette
                    ) {
                        onSelectTool(PdfAnnotationTool.RECT)
                    }
                    PdfToolChip(
                        label = "Text",
                        icon = Icons.Default.TextFields,
                        selected = activeTool == PdfAnnotationTool.TEXT,
                        palette = palette
                    ) {
                        onSelectTool(PdfAnnotationTool.TEXT)
                    }
                    PdfToolChip(
                        label = "Erase",
                        icon = Icons.Default.AutoFixHigh,
                        selected = activeTool == PdfAnnotationTool.ERASER,
                        palette = palette
                    ) {
                        onSelectTool(PdfAnnotationTool.ERASER)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: PdfViewerPalette,
    testTag: String = "pdf_tool_${label.lowercase()}",
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) palette.accent.copy(alpha = 0.20f) else palette.chipBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) palette.accent else Color.Transparent),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.accent else palette.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) palette.accent else palette.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

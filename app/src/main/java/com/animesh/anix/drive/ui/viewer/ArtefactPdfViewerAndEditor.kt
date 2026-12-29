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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import com.chethan616.clearpdf.core.CommentInfo
import com.chethan616.clearpdf.core.OutlineEntry
import com.chethan616.clearpdf.core.SearchHit
import com.chethan616.clearpdf.core.WidgetInfo
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.engine.ArtefactEngineManager
import com.animesh.anix.drive.engine.artefactUserMessage
import com.animesh.anix.drive.engine.isNeedsPasswordError
import com.animesh.anix.drive.engine.isWrongPasswordError
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ArtefactPdfWorkMode(val label: String) {
    ANNOTATE("Annotate"),
    TEXT_EDIT("Edit Text"),
    FORMS("Forms"),
    SIGN("Sign")
}

private val ARTEFACT_PDF_INK_COLORS = listOf(
    Color(0xFFEA4335),
    Color(0xFFFDD663),
    Color(0xFF1E8E3E),
    Color(0xFF1A73E8),
    Color(0xFF1F2937)
)

/**
 * Full-featured PDF viewer/editor powered by Artefact's LightCraft PDF engine.
 * Supports password unlock, search, outline, native text paragraph editing, annotations
 * (ink, highlight, box, sticky note, stamps), interactive form filling/detection/reset,
 * .p12 digital signatures, page organizer (rotate, move, delete, insert blank, duplicate, extract),
 * protect/optimize/split, and export as PDF, images, or text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtefactPdfViewerAndEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val themeMode by ThemeManager.themeMode.collectAsState()
    val appearanceMode by ThemeManager.appearanceMode.collectAsState()
    val isDarkTheme = themeMode.isDarkMode(isSystemInDarkTheme(), appearanceMode)
    val palette = remember(isDarkTheme) {
        if (isDarkTheme) {
            ArtefactPdfPalette(
                isDark = true,
                backdrop = Color(0xFF0E1013),
                topBar = Color(0xFF16191F).copy(alpha = 0.96f),
                pillSurface = Color(0xFF1E222B).copy(alpha = 0.96f),
                sheetSurface = Color(0xFF181C23),
                border = Color.White.copy(alpha = 0.12f),
                textPrimary = Color(0xFFF1F3F4),
                textSecondary = Color(0xFF9AA0A6),
                chipBg = Color.White.copy(alpha = 0.08f),
                accent = Color(0xFF8AB4F8),
                onAccent = Color(0xFF062E6F),
                danger = Color(0xFFF28B82),
                disabled = Color(0xFF5F6368)
            )
        } else {
            ArtefactPdfPalette(
                isDark = false,
                backdrop = Color(0xFFF1F3F6),
                topBar = Color(0xFFFFFFFF).copy(alpha = 0.96f),
                pillSurface = Color(0xFFFFFFFF).copy(alpha = 0.98f),
                sheetSurface = Color(0xFFFFFFFF),
                border = Color(0xFFDADCE0),
                textPrimary = Color(0xFF1F1F1F),
                textSecondary = Color(0xFF5F6368),
                chipBg = Color(0xFFF1F3F4),
                accent = Color(0xFF1A73E8),
                onAccent = Color.White,
                danger = Color(0xFFD93025),
                disabled = Color(0xFFBDC1C6)
            )
        }
    }

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var session by remember(source) { mutableStateOf<ArtefactPdfSession?>(null) }
    var renderEpoch by remember(source) { mutableIntStateOf(0) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var passwordPromptVisible by remember(source) { mutableStateOf(false) }
    var passwordInput by remember(source) { mutableStateOf("") }
    var passwordError by remember(source) { mutableStateOf<String?>(null) }

    var isEditMode by remember(source) { mutableStateOf(false) }
    var workMode by remember(source) { mutableStateOf(ArtefactPdfWorkMode.ANNOTATE) }
    var isContinuousScroll by remember(source) { mutableStateOf(true) }
    var chromeVisible by remember(source) { mutableStateOf(true) }

    var activeTool by remember(source) { mutableStateOf(PdfAnnotationTool.PEN) }
    var activeColor by remember(source) { mutableStateOf(ARTEFACT_PDF_INK_COLORS.first()) }
    var strokeThicknessLevel by remember(source) { mutableIntStateOf(1) }

    var showSearchBar by remember(source) { mutableStateOf(false) }
    var searchQuery by remember(source) { mutableStateOf("") }
    var searchHits by remember(source) { mutableStateOf<List<SearchHit>>(emptyList()) }
    var activeHitIdx by remember(source) { mutableIntStateOf(0) }

    var showPageGridSheet by remember { mutableStateOf(false) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showFormsSheet by remember { mutableStateOf(false) }
    var showSignDialog by remember { mutableStateOf(false) }
    var showProtectDialog by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    var outlineEntries by remember(source) { mutableStateOf<List<OutlineEntry>>(emptyList()) }
    var commentsList by remember(source) { mutableStateOf<List<CommentInfo>>(emptyList()) }
    var widgetsList by remember(source) { mutableStateOf<List<WidgetInfo>>(emptyList()) }
    val paragraphsByPage = remember(source) { mutableStateMapOf<Int, List<PdfEditableParagraph>>() }
    var selectedParagraph by remember(source) { mutableStateOf<Pair<Int, PdfEditableParagraph>?>(null) }

    var pendingTextNote by remember { mutableStateOf<Pair<Int, Pair<Float, Float>>?>(null) }
    var textNoteDraft by remember { mutableStateOf("") }
    var pendingSignPlacement by remember { mutableStateOf<Pair<Int, Pair<Float, Float>>?>(null) }

    var zoomScale by remember(source) { mutableFloatStateOf(1f) }
    var panOffset by remember(source) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val pageBitmaps = remember(source) { mutableStateMapOf<Pair<Int, Long>, Bitmap>() }

    suspend fun reloadMetadata(active: ArtefactPdfSession) {
        outlineEntries = runCatching { active.outline() }.getOrDefault(emptyList())
        commentsList = runCatching { active.comments() }.getOrDefault(emptyList())
        widgetsList = runCatching { active.widgets() }.getOrDefault(emptyList())
        renderEpoch++
    }

    suspend fun openWithPassword(file: File, pwd: String?) {
        isLoading = true
        loadError = null
        passwordError = null
        session?.close(discardChanges = true)
        session = null
        val res = ArtefactPdfSession.open(file, pwd)
        isLoading = false
        if (res.isSuccess) {
            val opened = res.getOrThrow()
            session = opened
            passwordPromptVisible = false
            pageBitmaps.clear()
            reloadMetadata(opened)
        } else {
            val err = res.exceptionOrNull()
            if (err != null && (err.isNeedsPasswordError() || err.isWrongPasswordError())) {
                passwordPromptVisible = true
                passwordError = if (err.isWrongPasswordError()) "Incorrect password" else null
            } else {
                loadError = err?.artefactUserMessage() ?: "Unable to render PDF document."
            }
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileResult = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileResult.isFailure) {
            isLoading = false
            loadError = fileResult.exceptionOrNull()?.localizedMessage ?: "Failed to load PDF document."
            return@LaunchedEffect
        }
        val file = fileResult.getOrThrow()
        cachedFile = file
        openWithPassword(file, null)
    }

    DisposableEffect(session) {
        val active = session
        onDispose {
            if (active != null) {
                scope.launch { active.close(discardChanges = true) }
            }
            pageBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    val activeSession = session
    val pageCount = (activeSession?.pageCount ?: 1).coerceAtLeast(1)
    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    var pagerPageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage, isContinuousScroll) {
        if (!isContinuousScroll) {
            pagerPageIndex = pagerState.currentPage
        }
    }

    val currentPageIndex by remember(isContinuousScroll, listState, pagerPageIndex) {
        derivedStateOf {
            if (isContinuousScroll) listState.firstVisibleItemIndex else pagerPageIndex
        }
    }
    val clampedCurrent = currentPageIndex.coerceIn(0, pageCount - 1)

    LaunchedEffect(activeSession?.docId, renderEpoch) {
        paragraphsByPage.clear()
    }

    LaunchedEffect(searchQuery, activeSession?.docId, renderEpoch) {
        val active = activeSession ?: return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchHits = emptyList()
            activeHitIdx = 0
            return@LaunchedEffect
        }
        val hits = runCatching { active.searchAllPages(q) }.getOrDefault(emptyList())
        searchHits = hits
        activeHitIdx = 0
        hits.firstOrNull()?.let { first ->
            val target = first.range.page.toInt().coerceIn(0, pageCount - 1)
            if (isContinuousScroll) listState.animateScrollToItem(target) else pagerState.animateScrollToPage(target)
        }
    }

    fun navigateToPage(targetIdx: Int) {
        val target = targetIdx.coerceIn(0, pageCount - 1)
        scope.launch {
            if (isContinuousScroll) {
                listState.scrollToItem(target)
            } else {
                pagerPageIndex = target
                pagerState.scrollToPage(target)
            }
        }
    }

    fun clampPan(rawPan: Offset, scale: Float): Offset {
        if (scale <= 1.02f || viewportSize.width <= 0 || viewportSize.height <= 0) return Offset.Zero
        val maxX = ((viewportSize.width * scale) - viewportSize.width) / 2f
        val maxY = ((viewportSize.height * scale) - viewportSize.height) / 2f
        return Offset(rawPan.x.coerceIn(-maxX, maxX), rawPan.y.coerceIn(-maxY, maxY))
    }

    fun runSessionMutation(actionName: String = "Edit", block: suspend (ArtefactPdfSession) -> Unit) {
        val active = session ?: return
        if (isBusy) return
        isBusy = true
        scope.launch {
            val res = runCatching {
                block(active)
                reloadMetadata(active)
            }
            isBusy = false
            if (res.isFailure) {
                Toast.makeText(
                    context,
                    res.exceptionOrNull()?.artefactUserMessage() ?: "$actionName failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun triggerSavePdf(optimizeMobile: Boolean = false) {
        val active = session ?: return
        if (isBusy) return
        isBusy = true
        scope.launch {
            val base = source.displayName.substringBeforeLast('.').ifBlank { "document" }
            val suffix = if (optimizeMobile) "_optimized" else ""
            val outFile = ViewerSourceLoader.createCacheOutputFile(context, "$base$suffix", "pdf")
            val res = runCatching {
                if (optimizeMobile) {
                    active.optimize(outFile, preset = "mobile")
                } else {
                    active.save(outFile, full = active.info.encrypted)
                }
                outFile
            }
            isBusy = false
            if (res.isSuccess) {
                pendingSavePayload = PendingSavePayload(
                    editedFile = outFile,
                    suggestedFileName = if (optimizeMobile) "${base}_optimized.pdf" else DriveWorkspaceExport.ensureExtension(source.displayName, "pdf"),
                    mimeType = "application/pdf",
                    isFormatConversion = optimizeMobile
                )
            } else {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Save failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun exportAsImages() {
        val active = session ?: return
        if (isBusy) return
        isBusy = true
        scope.launch {
            val outDir = File(context.cacheDir, "viewer_cache/pdf_img_${System.currentTimeMillis()}").apply { mkdirs() }
            val res = runCatching {
                val files = active.exportAllImages(outDir)
                val targetFile = if (files.isEmpty()) {
                    // Fallback: render each page to PNG
                    val base = source.displayName.substringBeforeLast('.').ifBlank { "page" }
                    if (active.pageCount == 1) {
                        val png = File(outDir, "$base.png")
                        val bmp = active.renderPage(0, 2.0f)
                        FileOutputStream(png).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        png to "${base}.png" to "image/png"
                    } else {
                        val zipFile = ViewerSourceLoader.createCacheOutputFile(context, "${base}_images", "zip")
                        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                            for (p in 0 until active.pageCount) {
                                val bmp = active.renderPage(p, 2.0f)
                                zos.putNextEntry(ZipEntry("${base}_page_${p + 1}.png"))
                                bmp.compress(Bitmap.CompressFormat.PNG, 100, zos)
                                zos.closeEntry()
                            }
                        }
                        zipFile to "${base}_images.zip" to "application/zip"
                    }
                } else if (files.size == 1) {
                    files.first() to files.first().name to "image/png"
                } else {
                    val base = source.displayName.substringBeforeLast('.').ifBlank { "pdf_images" }
                    val zipFile = ViewerSourceLoader.createCacheOutputFile(context, "${base}_images", "zip")
                    ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                        files.forEach { imgFile ->
                            zos.putNextEntry(ZipEntry(imgFile.name))
                            imgFile.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                    zipFile to "${base}_images.zip" to "application/zip"
                }
                targetFile
            }
            isBusy = false
            if (res.isSuccess) {
                val (fileAndName, mime) = res.getOrThrow()
                pendingSavePayload = PendingSavePayload(
                    editedFile = fileAndName.first,
                    suggestedFileName = fileAndName.second,
                    mimeType = mime,
                    isFormatConversion = true
                )
            } else {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Image export failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun exportAsText() {
        val active = session ?: return
        if (isBusy) return
        isBusy = true
        scope.launch {
            val base = source.displayName.substringBeforeLast('.').ifBlank { "document" }
            val outTxt = ViewerSourceLoader.createCacheOutputFile(context, base, "txt")
            val res = runCatching {
                active.exportPlainText(outTxt)
                outTxt
            }
            isBusy = false
            if (res.isSuccess) {
                pendingSavePayload = PendingSavePayload(
                    editedFile = outTxt,
                    suggestedFileName = "$base.txt",
                    mimeType = "text/plain",
                    isFormatConversion = true
                )
            } else {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Text export failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = selectedParagraph != null || showFormsSheet || showPageGridSheet || showOutlineSheet || isEditMode) {
        when {
            selectedParagraph != null -> selectedParagraph = null
            showFormsSheet -> showFormsSheet = false
            showPageGridSheet -> showPageGridSheet = false
            showOutlineSheet -> showOutlineSheet = false
            isEditMode -> isEditMode = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backdrop)
            .onSizeChanged { viewportSize = it }
            .testTag("pdf_viewer_root")
    ) {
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
            loadError != null || activeSession == null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFEF5350), modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(loadError ?: "Could not render PDF in-app.", color = palette.textPrimary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(onClick = { onOpenExternal(cachedFile) }) {
                        Icon(Icons.Default.OpenInNew, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open with another PDF app")
                    }
                }
            }
            else -> {
                val active = activeSession
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(viewportSize) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressed = event.changes.count { it.pressed }
                                    if (pressed >= 2) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (zoomChange != 1f || panChange != Offset.Zero) {
                                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 5f)
                                            val normalized = if (newScale < 1.02f) 1f else newScale
                                            zoomScale = normalized
                                            panOffset = if (normalized <= 1.02f) Offset.Zero else clampPan(panOffset + panChange, normalized)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                    if (pressed == 0) break
                                }
                            }
                        }
                        .pointerInput(isEditMode, activeTool, isContinuousScroll, zoomScale, viewportSize) {
                            if (zoomScale <= 1.02f) return@pointerInput
                            val allowPan = !isEditMode || (workMode == ArtefactPdfWorkMode.ANNOTATE && activeTool == PdfAnnotationTool.NONE)
                            if (!allowPan) return@pointerInput
                            if (isEditMode && activeTool == PdfAnnotationTool.NONE) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + drag, zoomScale)
                                }
                            } else if (isContinuousScroll) {
                                detectHorizontalDragGestures { change, drag ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + Offset(drag, 0f), zoomScale)
                                }
                            } else {
                                detectVerticalDragGestures { change, drag ->
                                    change.consume()
                                    panOffset = clampPan(panOffset + Offset(0f, drag), zoomScale)
                                }
                            }
                        }
                        .pointerInput(isEditMode) {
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
                                    if (!isEditMode) chromeVisible = !chromeVisible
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
                        val renderTierScale = remember(zoomScale) {
                            when {
                                zoomScale >= 2.4f -> 2.4f
                                zoomScale >= 1.5f -> 1.9f
                                else -> 1.45f
                            }
                        }

                        if (isContinuousScroll) {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = !isEditMode || workMode != ArtefactPdfWorkMode.ANNOTATE || activeTool == PdfAnnotationTool.NONE,
                                contentPadding = PaddingValues(
                                    top = if (showSearchBar) 142.dp else 92.dp,
                                    bottom = if (isEditMode) 240.dp else 136.dp,
                                    start = 10.dp,
                                    end = 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_continuous_list")
                            ) {
                                items(count = pageCount, key = { it }) { pageIdx ->
                                    LaunchedEffect(active.docId, pageIdx, isEditMode, workMode, renderEpoch, active.info.generation) {
                                        if (isEditMode && workMode == ArtefactPdfWorkMode.TEXT_EDIT) {
                                            paragraphsByPage[pageIdx] = runCatching { active.listParagraphs(pageIdx) }.getOrDefault(emptyList())
                                        }
                                    }
                                    ArtefactPdfPageView(
                                        session = active,
                                        pageIndex = pageIdx,
                                        generation = active.info.generation,
                                        renderEpoch = renderEpoch,
                                        scale = renderTierScale,
                                        cachedBitmaps = pageBitmaps,
                                        isEditMode = isEditMode,
                                        workMode = workMode,
                                        activeTool = activeTool,
                                        activeColor = activeColor,
                                        strokeThicknessLevel = strokeThicknessLevel,
                                        paragraphs = if (isEditMode && workMode == ArtefactPdfWorkMode.TEXT_EDIT) {
                                            paragraphsByPage[pageIdx].orEmpty()
                                        } else {
                                            emptyList()
                                        },
                                        widgets = widgetsList.filter { it.page.toInt() == pageIdx },
                                        palette = palette,
                                        onCommitInk = { ptsPt, colorHex, widthPt, opacity ->
                                            runSessionMutation("Ink annotation") {
                                                it.addInkStroke(pageIdx, ptsPt, colorHex, widthPt, opacity)
                                            }
                                        },
                                        onCommitRect = { rectPt, colorHex ->
                                            runSessionMutation("Rectangle annotation") {
                                                it.addShapeOrTextBox(pageIdx, "rectangle", rectPt, colorHex)
                                            }
                                        },
                                        onRequestNote = { xPt, yPt ->
                                            textNoteDraft = ""
                                            pendingTextNote = pageIdx to (xPt to yPt)
                                        },
                                        onEraseAt = { xPt, yPt ->
                                            val match = commentsList.lastOrNull { c ->
                                                c.page.toInt() == pageIdx &&
                                                    xPt >= c.rect[0] - 18f && xPt <= c.rect[2] + 18f &&
                                                    yPt >= c.rect[1] - 18f && yPt <= c.rect[3] + 18f
                                            } ?: commentsList.lastOrNull { it.page.toInt() == pageIdx }
                                            if (match != null) {
                                                runSessionMutation("Erase annotation") {
                                                    it.deleteComment(match.page.toInt(), match.index.toInt())
                                                }
                                            }
                                        },
                                        onSelectParagraph = { selectedParagraph = pageIdx to it },
                                        onTapWidget = { showFormsSheet = true },
                                        onTapPlaceSignature = { xPt, yPt ->
                                            pendingSignPlacement = pageIdx to (xPt to yPt)
                                            showSignDialog = true
                                        }
                                    )
                                }
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !isEditMode || workMode != ArtefactPdfWorkMode.ANNOTATE || activeTool == PdfAnnotationTool.NONE,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_horizontal_pager")
                            ) { pageIdx ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            top = if (showSearchBar) 136.dp else 86.dp,
                                            bottom = if (isEditMode) 236.dp else 124.dp,
                                            start = 12.dp,
                                            end = 12.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LaunchedEffect(active.docId, pageIdx, isEditMode, workMode, renderEpoch, active.info.generation) {
                                        if (isEditMode && workMode == ArtefactPdfWorkMode.TEXT_EDIT) {
                                            paragraphsByPage[pageIdx] = runCatching { active.listParagraphs(pageIdx) }.getOrDefault(emptyList())
                                        }
                                    }
                                    ArtefactPdfPageView(
                                        session = active,
                                        pageIndex = pageIdx,
                                        generation = active.info.generation,
                                        renderEpoch = renderEpoch,
                                        scale = renderTierScale,
                                        cachedBitmaps = pageBitmaps,
                                        isEditMode = isEditMode,
                                        workMode = workMode,
                                        activeTool = activeTool,
                                        activeColor = activeColor,
                                        strokeThicknessLevel = strokeThicknessLevel,
                                        paragraphs = if (isEditMode && workMode == ArtefactPdfWorkMode.TEXT_EDIT) {
                                            paragraphsByPage[pageIdx].orEmpty()
                                        } else {
                                            emptyList()
                                        },
                                        widgets = widgetsList.filter { it.page.toInt() == pageIdx },
                                        palette = palette,
                                        onCommitInk = { ptsPt, colorHex, widthPt, opacity ->
                                            runSessionMutation("Ink annotation") {
                                                it.addInkStroke(pageIdx, ptsPt, colorHex, widthPt, opacity)
                                            }
                                        },
                                        onCommitRect = { rectPt, colorHex ->
                                            runSessionMutation("Rectangle annotation") {
                                                it.addShapeOrTextBox(pageIdx, "rectangle", rectPt, colorHex)
                                            }
                                        },
                                        onRequestNote = { xPt, yPt ->
                                            textNoteDraft = ""
                                            pendingTextNote = pageIdx to (xPt to yPt)
                                        },
                                        onEraseAt = { xPt, yPt ->
                                            val match = commentsList.lastOrNull { c ->
                                                c.page.toInt() == pageIdx &&
                                                    xPt >= c.rect[0] - 18f && xPt <= c.rect[2] + 18f &&
                                                    yPt >= c.rect[1] - 18f && yPt <= c.rect[3] + 18f
                                            } ?: commentsList.lastOrNull { it.page.toInt() == pageIdx }
                                            if (match != null) {
                                                runSessionMutation("Erase annotation") {
                                                    it.deleteComment(match.page.toInt(), match.index.toInt())
                                                }
                                            }
                                        },
                                        onSelectParagraph = { selectedParagraph = pageIdx to it },
                                        onTapWidget = { showFormsSheet = true },
                                        onTapPlaceSignature = { xPt, yPt ->
                                            pendingSignPlacement = pageIdx to (xPt to yPt)
                                            showSignDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Top Chrome
                AnimatedVisibility(
                    visible = chromeVisible || isEditMode || showSearchBar,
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.statusBars.union(
                                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (isEditMode) isEditMode = false else onDismiss() },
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
                                        Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFE53935), modifier = Modifier.size(18.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("AniX PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFEA4335))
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
                                            if (active.isDirty) " • Edited" else "" +
                                                if (active.info.signed) " • Signed" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1
                                    )
                                }

                                IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                    Icon(Icons.Default.Search, "Search PDF", tint = if (showSearchBar) palette.accent else palette.textPrimary)
                                }

                                if (outlineEntries.isNotEmpty()) {
                                    IconButton(onClick = { showOutlineSheet = true }) {
                                        Icon(Icons.Default.List, "Outline", tint = palette.textPrimary)
                                    }
                                }

                                IconButton(onClick = { showPageGridSheet = true }, modifier = Modifier.testTag("pdf_grid_button")) {
                                    Icon(Icons.Default.GridView, "Pages grid & organizer", tint = palette.textPrimary)
                                }

                                if (!isEditMode) {
                                    IconButton(
                                        onClick = {
                                            if (isContinuousScroll) {
                                                pagerPageIndex = clampedCurrent
                                                isContinuousScroll = false
                                                scope.launch { pagerState.scrollToPage(clampedCurrent) }
                                            } else {
                                                val t = pagerState.currentPage
                                                isContinuousScroll = true
                                                scope.launch { listState.scrollToItem(t) }
                                            }
                                        },
                                        modifier = Modifier.testTag("pdf_layout_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isContinuousScroll) Icons.Default.ViewCarousel else Icons.Default.ViewAgenda,
                                            contentDescription = "Switch layout",
                                            tint = palette.textPrimary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val outFile = ViewerSourceLoader.createCacheOutputFile(context, source.displayName, "pdf")
                                            val res = runCatching {
                                                active.save(outFile, full = false)
                                                outFile
                                            }
                                            if (res.isSuccess) {
                                                PdfPrintHelper.printPdfFile(context, outFile, source.displayName)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("pdf_print_button")
                                ) {
                                    Icon(Icons.Default.Print, "Print PDF", tint = palette.textPrimary)
                                }

                                Box {
                                    IconButton(
                                        onClick = { showExportMenu = true },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("pdf_save_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                                        } else {
                                            Icon(Icons.Default.Save, "Save / Export PDF", tint = palette.accent)
                                        }
                                    }
                                    DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Save PDF") },
                                            onClick = {
                                                showExportMenu = false
                                                triggerSavePdf(optimizeMobile = false)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Export as Images (PNG/ZIP)") },
                                            onClick = {
                                                showExportMenu = false
                                                exportAsImages()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Export as Text (.txt)") },
                                            onClick = {
                                                showExportMenu = false
                                                exportAsText()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Optimize / Compress PDF") },
                                            onClick = {
                                                showExportMenu = false
                                                triggerSavePdf(optimizeMobile = true)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Password & Security") },
                                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                                            onClick = {
                                                showExportMenu = false
                                                showProtectDialog = true
                                            }
                                        )
                                        HorizontalDivider()
                                        if (onDownload != null && source.canDownload) {
                                            DropdownMenuItem(
                                                text = { Text("Download original") },
                                                leadingIcon = { Icon(Icons.Default.Download, null) },
                                                onClick = {
                                                    showExportMenu = false
                                                    onDownload()
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Open external") },
                                            leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                                            onClick = {
                                                showExportMenu = false
                                                onOpenExternal(cachedFile)
                                            }
                                        )
                                        if (onCloneClick != null) {
                                            DropdownMenuItem(
                                                text = { Text("Clone to Drive") },
                                                leadingIcon = { Icon(Icons.Default.CloudSync, null) },
                                                onClick = {
                                                    showExportMenu = false
                                                    onCloneClick()
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showSearchBar) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Search PDF text...", fontSize = 12.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = palette.textPrimary,
                                            unfocusedTextColor = palette.textPrimary,
                                            focusedBorderColor = palette.accent,
                                            unfocusedBorderColor = palette.border
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (searchHits.isNotEmpty()) {
                                        Text("${activeHitIdx + 1}/${searchHits.size}", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                                        IconButton(onClick = {
                                            val next = (activeHitIdx + 1) % searchHits.size
                                            activeHitIdx = next
                                            navigateToPage(searchHits[next].range.page.toInt())
                                        }) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next hit", tint = palette.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Chrome: Mode Dock or Read Capsule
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_annotation_toolbar"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Mode Switch + Quick Undo/Redo/Rotate/Delete/Zoom
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtefactPdfWorkMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = workMode == mode,
                                        onClick = { workMode = mode },
                                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }

                            Surface(
                                color = palette.pillSurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_editor_quick_actions")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IconButton(
                                        onClick = { runSessionMutation("Undo") { it.undo() } },
                                        enabled = active.canUndo,
                                        modifier = Modifier.testTag("pdf_action_undo")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, "Undo", tint = if (active.canUndo) palette.textPrimary else palette.disabled, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { runSessionMutation("Redo") { it.redo() } },
                                        enabled = active.canRedo,
                                        modifier = Modifier.testTag("pdf_action_redo")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Redo, "Redo", tint = if (active.canRedo) palette.textPrimary else palette.disabled, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { runSessionMutation("Rotate page") { it.rotatePage(clampedCurrent, 90) } },
                                        modifier = Modifier.testTag("pdf_action_rotate")
                                    ) {
                                        Icon(Icons.Default.RotateRight, "Rotate page", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val target = commentsList.lastOrNull { it.page.toInt() == clampedCurrent }
                                            if (target != null) {
                                                runSessionMutation("Delete comment") {
                                                    it.deleteComment(target.page.toInt(), target.index.toInt())
                                                }
                                            }
                                        },
                                        enabled = commentsList.any { it.page.toInt() == clampedCurrent },
                                        modifier = Modifier.testTag("pdf_action_delete")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            "Delete last annotation",
                                            tint = if (commentsList.any { it.page.toInt() == clampedCurrent }) palette.danger else palette.disabled,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.testTag("pdf_edit_zoom_pill")
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val s = (zoomScale - 0.5f).coerceAtLeast(1f)
                                                zoomScale = s
                                                panOffset = if (s <= 1.02f) Offset.Zero else clampPan(panOffset, s)
                                            },
                                            enabled = zoomScale > 1f,
                                            modifier = Modifier.testTag("pdf_edit_zoom_out")
                                        ) {
                                            Icon(Icons.Default.Remove, "Zoom out", tint = if (zoomScale > 1f) palette.textPrimary else palette.disabled, modifier = Modifier.size(18.dp))
                                        }
                                        Text("${(zoomScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                        IconButton(
                                            onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(5f) },
                                            enabled = zoomScale < 5f,
                                            modifier = Modifier.testTag("pdf_edit_zoom_in")
                                        ) {
                                            Icon(Icons.Default.Add, "Zoom in", tint = if (zoomScale < 5f) palette.textPrimary else palette.disabled, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // Active Sub-Toolbar
                            Surface(
                                color = palette.pillSurface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                when (workMode) {
                                    ArtefactPdfWorkMode.ANNOTATE -> {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ARTEFACT_PDF_INK_COLORS.forEach { color ->
                                                    val selected = color == activeColor
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.minimumInteractiveComponentSize().clickable { activeColor = color }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(if (selected) 28.dp else 22.dp)
                                                                .clip(CircleShape)
                                                                .background(color)
                                                                .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.accent else palette.border, CircleShape)
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    color = palette.chipBg,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.minimumInteractiveComponentSize().clickable { strokeThicknessLevel = (strokeThicknessLevel + 1) % 3 }
                                                ) {
                                                    Text(
                                                        text = when (strokeThicknessLevel) { 0 -> "Thin"; 2 -> "Bold"; else -> "Med" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.weight(1f))
                                                Surface(
                                                    color = palette.accent,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.minimumInteractiveComponentSize().clickable { triggerSavePdf(optimizeMobile = false) }
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                        Icon(Icons.Default.Save, null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Save", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.onAccent)
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                PdfModeChip("Pan", Icons.Default.PanTool, activeTool == PdfAnnotationTool.NONE, palette, "pdf_tool_pan") { activeTool = PdfAnnotationTool.NONE }
                                                PdfModeChip("Pen", Icons.Default.Draw, activeTool == PdfAnnotationTool.PEN, palette, "pdf_tool_pen") { activeTool = PdfAnnotationTool.PEN }
                                                PdfModeChip("Highlight", Icons.Default.BorderColor, activeTool == PdfAnnotationTool.HIGHLIGHTER, palette, "pdf_tool_highlighter") { activeTool = PdfAnnotationTool.HIGHLIGHTER }
                                                PdfModeChip("Box", Icons.Default.CropFree, activeTool == PdfAnnotationTool.RECT, palette, "pdf_tool_rect") { activeTool = PdfAnnotationTool.RECT }
                                                PdfModeChip("Note", Icons.Default.TextFields, activeTool == PdfAnnotationTool.TEXT, palette, "pdf_tool_text") { activeTool = PdfAnnotationTool.TEXT }
                                                PdfModeChip("Erase", Icons.Default.AutoFixHigh, activeTool == PdfAnnotationTool.ERASER, palette, "pdf_tool_erase") { activeTool = PdfAnnotationTool.ERASER }
                                            }
                                        }
                                    }
                                    ArtefactPdfWorkMode.TEXT_EDIT -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Tap any highlighted paragraph box (${paragraphsByPage[clampedCurrent]?.size ?: 0} on page ${clampedCurrent + 1})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { isEditMode = false }) {
                                                Text("Done", color = palette.accent)
                                            }
                                        }
                                    }
                                    ArtefactPdfWorkMode.FORMS -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(onClick = { showFormsSheet = true }) {
                                                Text("Fill Fields (${widgetsList.size})")
                                            }
                                            OutlinedButton(onClick = {
                                                runSessionMutation("Detect fields") {
                                                    it.detectFormFields()
                                                }
                                            }) {
                                                Text("Detect Fields", color = palette.textPrimary)
                                            }
                                            OutlinedButton(onClick = {
                                                runSessionMutation("Reset form") {
                                                    it.resetForm()
                                                }
                                            }, enabled = widgetsList.isNotEmpty()) {
                                                Text("Reset", color = palette.danger)
                                            }
                                        }
                                    }
                                    ArtefactPdfWorkMode.SIGN -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Tap page to place signature or sign now",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(onClick = {
                                                pendingSignPlacement = clampedCurrent to (72f to 100f)
                                                showSignDialog = true
                                            }) {
                                                Icon(Icons.Default.VerifiedUser, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Sign")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = palette.pillSurface,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!isContinuousScroll) {
                                        IconButton(onClick = { if (clampedCurrent > 0) navigateToPage(clampedCurrent - 1) }, enabled = clampedCurrent > 0) {
                                            Icon(Icons.Default.NavigateBefore, "Previous page", tint = if (clampedCurrent > 0) palette.textPrimary else palette.disabled)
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
                                            onValueChange = { navigateToPage(it.roundToInt()) },
                                            valueRange = 0f..(pageCount - 1).toFloat(),
                                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                            modifier = Modifier.weight(1f).height(28.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                    if (!isContinuousScroll) {
                                        IconButton(onClick = { if (clampedCurrent < pageCount - 1) navigateToPage(clampedCurrent + 1) }, enabled = clampedCurrent < pageCount - 1) {
                                            Icon(Icons.Default.NavigateNext, "Next page", tint = if (clampedCurrent < pageCount - 1) palette.textPrimary else palette.disabled)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val s = (zoomScale - 0.5f).coerceAtLeast(1f)
                                            zoomScale = s
                                            panOffset = if (s <= 1.02f) Offset.Zero else clampPan(panOffset, s)
                                        },
                                        enabled = zoomScale > 1f,
                                        modifier = Modifier.testTag("pdf_zoom_out_button")
                                    ) {
                                        Icon(Icons.Default.Remove, "Zoom out", tint = if (zoomScale > 1f) palette.textPrimary else palette.disabled, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(5f) },
                                        enabled = zoomScale < 5f,
                                        modifier = Modifier.testTag("pdf_zoom_in_button")
                                    ) {
                                        Icon(Icons.Default.Add, "Zoom in", tint = if (zoomScale < 5f) palette.textPrimary else palette.disabled, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            ExtendedFloatingActionButton(
                                onClick = { isEditMode = true },
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                                shape = RoundedCornerShape(18.dp),
                                icon = { Icon(Icons.Default.Edit, null) },
                                text = { Text("Edit", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("pdf_edit_fab")
                            )
                        }
                    }
                }
            }
        }
    }

    // Native PDF Paragraph Editor Sheet (page-aware for Page 1, 2, ... N)
    selectedParagraph?.let { (targetPageIdx, para) ->
        var draftText by remember(targetPageIdx, para) { mutableStateOf(para.editText) }
        var isBold by remember(targetPageIdx, para) { mutableStateOf(para.bold) }
        var isItalic by remember(targetPageIdx, para) { mutableStateOf(para.italic) }
        var isUnderline by remember(targetPageIdx, para) { mutableStateOf(false) }
        var selectedFont by remember(targetPageIdx, para) { mutableStateOf("helvetica") }
        var sizeText by remember(targetPageIdx, para) { mutableStateOf(para.sizePt.roundToInt().toString()) }

        ModalBottomSheet(
            onDismissRequest = { selectedParagraph = null },
            containerColor = palette.sheetSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp).imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Edit PDF Paragraph #${para.paragraphNumber} (Page ${targetPageIdx + 1})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(selected = isBold, onClick = { isBold = !isBold }, leadingIcon = { Icon(Icons.Default.FormatBold, null, modifier = Modifier.size(16.dp)) }, label = { Text("B") })
                    FilterChip(selected = isItalic, onClick = { isItalic = !isItalic }, leadingIcon = { Icon(Icons.Default.FormatItalic, null, modifier = Modifier.size(16.dp)) }, label = { Text("I") })
                    FilterChip(selected = isUnderline, onClick = { isUnderline = !isUnderline }, leadingIcon = { Icon(Icons.Default.FormatUnderlined, null, modifier = Modifier.size(16.dp)) }, label = { Text("U") })
                    listOf("helvetica", "times", "courier").forEach { f ->
                        FilterChip(
                            selected = selectedFont == f,
                            onClick = { selectedFont = f },
                            label = { Text(f.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Font size (pt)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(140.dp)
                )
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Paragraph text") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val p = para
                        val pIdx = targetPageIdx
                        selectedParagraph = null
                        runSessionMutation("Edit text") { active ->
                            active.editParagraph(
                                pageIndex = pIdx,
                                paragraphNumber = p.paragraphNumber,
                                newText = draftText,
                                font = selectedFont,
                                bold = isBold,
                                italic = isItalic,
                                underline = isUnderline,
                                sizePt = sizeText.toFloatOrNull() ?: p.sizePt,
                                colorHex = p.colorHex
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply to PDF")
                }
            }
        }
    }

    // Forms Sheet
    if (showFormsSheet && activeSession != null) {
        val valuesState = remember(widgetsList) {
            mutableStateMapOf<String, String>().apply {
                widgetsList.forEach { w -> this[w.field] = w.value.orEmpty() }
            }
        }
        val boolState = remember(widgetsList) {
            mutableStateMapOf<String, Boolean>().apply {
                widgetsList.forEach { w -> this[w.field] = w.on }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showFormsSheet = false },
            containerColor = palette.sheetSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(16.dp).imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PDF Form Fields (${widgetsList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (widgetsList.isEmpty()) {
                    Text("No form fields yet. Tap 'Detect Fields' in Forms mode to auto-detect fields.", color = palette.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(widgetsList, key = { "${it.field}_${it.page}_${it.rect.joinToString()}" }) { w ->
                            when (w.kind.lowercase(Locale.ROOT)) {
                                "checkbox", "radio" -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Checkbox(
                                            checked = boolState[w.field] == true,
                                            onCheckedChange = { boolState[w.field] = it }
                                        )
                                        Text("${w.field} (p.${w.page + 1u})", color = palette.textPrimary)
                                    }
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = valuesState[w.field].orEmpty(),
                                        onValueChange = { valuesState[w.field] = it },
                                        label = { Text("${w.field} (p.${w.page + 1u})") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val payloadMap = buildMap<String, Any> {
                                widgetsList.forEach { w ->
                                    when (w.kind.lowercase(Locale.ROOT)) {
                                        "checkbox", "radio" -> put(w.field, boolState[w.field] == true)
                                        else -> put(w.field, valuesState[w.field].orEmpty())
                                    }
                                }
                            }
                            showFormsSheet = false
                            runSessionMutation("Fill form") { it.fillFormValues(payloadMap) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Form Values")
                    }
                }
            }
        }
    }

    // Sign Document Dialog (Digital ID + Handwritten/Typed Signature Appearance)
    if (showSignDialog && activeSession != null) {
        var signerName by remember { mutableStateOf("AniX Drive User") }
        var signerEmail by remember { mutableStateOf("") }
        var signerReason by remember { mutableStateOf("Approved") }
        var idPassword by remember { mutableStateOf("atcloud1234") }
        var signatureStrokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
        var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

        AnimatedStudioDialog(
            onDismissRequest = { showSignDialog = false },
            containerColor = palette.sheetSurface,
            title = { Text("Digitally Sign PDF", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = signerName, onValueChange = { signerName = it }, label = { Text("Signer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = signerEmail, onValueChange = { signerEmail = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = signerReason, onValueChange = { signerReason = it }, label = { Text("Reason") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = idPassword,
                        onValueChange = { idPassword = it },
                        label = { Text("Certificate PIN (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Draw signature (optional — defaults to typed script)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start -> currentStroke = listOf(start) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        currentStroke = currentStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (currentStroke.size >= 2) signatureStrokes = signatureStrokes + listOf(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            (signatureStrokes + listOf(currentStroke)).forEach { pts ->
                                if (pts.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                    }
                                    drawPath(path, Color(0xFF1A237E), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            }
                        }
                    }
                    if (signatureStrokes.isNotEmpty()) {
                        TextButton(onClick = { signatureStrokes = emptyList() }) { Text("Clear drawing") }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = signerName.isNotBlank() && idPassword.length >= 6 && !isBusy,
                    onClick = {
                        val target = pendingSignPlacement ?: (clampedCurrent to (72f to 100f))
                        showSignDialog = false
                        val p12Dir = File(context.filesDir, "digital_ids").apply { mkdirs() }
                        val p12File = File(p12Dir, "atcloud_signing_id.p12")
                        val signedOut = ViewerSourceLoader.createCacheOutputFile(
                            context,
                            "${source.displayName.substringBeforeLast('.')}_signed",
                            "pdf"
                        )
                        val normalizedStrokes = if (signatureStrokes.isNotEmpty()) {
                            signatureStrokes.map { stroke ->
                                stroke.map { pt ->
                                    listOf((pt.x / 600f).coerceIn(0f, 1f), (1f - (pt.y / 220f)).coerceIn(0f, 0.36f))
                                }
                            }
                        } else null
                        runSessionMutation("Sign PDF") { active ->
                            if (!p12File.exists()) {
                                ArtefactPdfSession.createDigitalId(signerName.trim(), signerEmail.trim(), "AniX Drive", idPassword, p12File)
                            }
                            active.signDocument(
                                p12File = p12File,
                                password = idPassword,
                                outFile = signedOut,
                                pageIndex = target.first,
                                rectPt = listOf(target.second.first, target.second.second, target.second.first + 180f, target.second.second + 54f),
                                graphicText = if (normalizedStrokes == null) signerName.trim() else null,
                                graphicStrokes = normalizedStrokes,
                                reason = signerReason
                            )
                            pendingSavePayload = PendingSavePayload(
                                editedFile = signedOut,
                                suggestedFileName = "${source.displayName.substringBeforeLast('.')}_signed.pdf",
                                mimeType = "application/pdf",
                                isFormatConversion = false
                            )
                        }
                    }
                ) {
                    Text("Sign & Save", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    // Page Organizer & Thumbnails Grid Sheet
    if (showPageGridSheet && activeSession != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPageGridSheet = false },
            sheetState = sheetState,
            containerColor = palette.sheetSurface,
            contentColor = palette.textPrimary,
            modifier = Modifier.testTag("pdf_page_grid_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Page Organizer ($pageCount pages)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Tap to jump • Use actions on current page", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    TextButton(onClick = {
                        runSessionMutation("Insert blank page") { it.insertBlankPage(clampedCurrent + 1) }
                    }) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Text("Blank Page")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = { runSessionMutation("Rotate") { it.rotatePage(clampedCurrent, 90) } }) { Text("Rotate +90°") }
                    OutlinedButton(onClick = { runSessionMutation("Duplicate") { it.duplicatePage(clampedCurrent) } }) { Text("Duplicate") }
                    OutlinedButton(
                        enabled = clampedCurrent > 0,
                        onClick = { runSessionMutation("Move Left") { it.movePage(clampedCurrent, clampedCurrent - 1) } }
                    ) { Text("Move Left") }
                    OutlinedButton(
                        enabled = clampedCurrent + 1 < pageCount,
                        onClick = { runSessionMutation("Move Right") { it.movePage(clampedCurrent, clampedCurrent + 1) } }
                    ) { Text("Move Right") }
                    OutlinedButton(
                        enabled = pageCount > 1,
                        onClick = { runSessionMutation("Delete") { it.deletePage(clampedCurrent) } }
                    ) { Text("Delete", color = palette.danger) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                ) {
                    items(pageCount, key = { it }) { pageIdx ->
                        val pageMeta = activeSession.info.pages[pageIdx]
                        val aspect = (pageMeta.width / pageMeta.height.coerceAtLeast(1f)).coerceIn(0.4f, 2f)
                        val isCurrent = pageIdx == clampedCurrent
                        var thumb by remember(pageIdx, activeSession.info.generation, renderEpoch) {
                            mutableStateOf<Bitmap?>(null)
                        }
                        LaunchedEffect(pageIdx, activeSession.info.generation, renderEpoch) {
                            thumb = runCatching { activeSession.renderPage(pageIdx, 0.45f) }.getOrNull()
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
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
                                    .aspectRatio(aspect)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(if (isCurrent) 2.5.dp else 1.dp, if (isCurrent) palette.accent else palette.border, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = thumb
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Page ${pageIdx + 1}", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                } else {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                                }
                            }
                            Text("Page ${pageIdx + 1}", style = MaterialTheme.typography.labelSmall, color = if (isCurrent) palette.accent else palette.textPrimary)
                        }
                    }
                }
            }
        }
    }

    // Outline Sheet
    if (showOutlineSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOutlineSheet = false },
            containerColor = palette.sheetSurface,
            contentColor = palette.textPrimary
        ) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(16.dp)) {
                Text("PDF Outline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(outlineEntries) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showOutlineSheet = false
                                    entry.page?.let { p -> navigateToPage(p.toInt()) }
                                }
                                .padding(start = (entry.level.toInt().coerceIn(0, 4) * 14).dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.title, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            entry.page?.let { p -> Text("p.${p + 1u}", color = palette.accent, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }

    // Password Protection Dialog
    if (showProtectDialog && activeSession != null) {
        var newOpenPwd by remember { mutableStateOf("") }
        var newOwnerPwd by remember { mutableStateOf("") }
        AnimatedStudioDialog(
            onDismissRequest = { showProtectDialog = false },
            containerColor = palette.sheetSurface,
            title = { Text("PDF Security", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newOpenPwd,
                        onValueChange = { newOpenPwd = it },
                        label = { Text("Open Password (optional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newOwnerPwd,
                        onValueChange = { newOwnerPwd = it },
                        label = { Text("Permissions Password (optional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activeSession.info.encrypted) {
                        TextButton(onClick = {
                            showProtectDialog = false
                            runSessionMutation("Remove security") { it.unprotect() }
                        }) { Text("Unlock PDF", color = palette.danger) }
                    }
                    TextButton(
                        enabled = newOpenPwd.isNotEmpty() || newOwnerPwd.isNotEmpty(),
                        onClick = {
                            showProtectDialog = false
                            runSessionMutation("Protect PDF") {
                                it.protect(newOpenPwd, newOwnerPwd)
                            }
                        }
                    ) { Text("Apply & Save later", color = palette.accent) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showProtectDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    // Sticky Note Input Dialog
    pendingTextNote?.let { (pageIdx, coords) ->
        AnimatedStudioDialog(
            onDismissRequest = { pendingTextNote = null },
            containerColor = palette.sheetSurface,
            title = { Text("Add Sticky Note", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = textNoteDraft,
                    onValueChange = { textNoteDraft = it },
                    placeholder = { Text("Note text...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val txt = textNoteDraft.trim()
                    val colorHex = activeColor.toHexRgb()
                    pendingTextNote = null
                    if (txt.isNotEmpty()) {
                        runSessionMutation("Sticky note") {
                            it.addStickyNote(pageIdx, coords.first, coords.second, txt, colorHex)
                        }
                    }
                }) { Text("Add", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextNote = null }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    // Open Password Dialog
    if (passwordPromptVisible) {
        AnimatedStudioDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.sheetSurface,
            title = { Text("Password Required", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password to open ${source.displayName}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = passwordError != null,
                        supportingText = passwordError?.let { msg -> { Text(msg, color = palette.danger) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { cachedFile?.let { f -> scope.launch { openWithPassword(f, passwordInput) } } }) {
                    Text("Unlock", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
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
private fun ArtefactPdfPageView(
    session: ArtefactPdfSession,
    pageIndex: Int,
    generation: ULong,
    renderEpoch: Int,
    scale: Float,
    cachedBitmaps: MutableMap<Pair<Int, Long>, Bitmap>,
    isEditMode: Boolean,
    workMode: ArtefactPdfWorkMode,
    activeTool: PdfAnnotationTool,
    activeColor: Color,
    strokeThicknessLevel: Int,
    paragraphs: List<PdfEditableParagraph>,
    widgets: List<WidgetInfo>,
    palette: ArtefactPdfPalette,
    onCommitInk: (pointsPt: List<Pair<Float, Float>>, colorHex: String, widthPt: Float, opacity: Float) -> Unit,
    onCommitRect: (rectPt: List<Float>, colorHex: String) -> Unit,
    onRequestNote: (xPt: Float, yPt: Float) -> Unit,
    onEraseAt: (xPt: Float, yPt: Float) -> Unit,
    onSelectParagraph: (PdfEditableParagraph) -> Unit,
    onTapWidget: () -> Unit,
    onTapPlaceSignature: (xPt: Float, yPt: Float) -> Unit
) {
    val pageMeta = session.info.pages.getOrNull(pageIndex) ?: return
    val aspect = (pageMeta.width / pageMeta.height.coerceAtLeast(1f)).coerceIn(0.35f, 3f)
    val key = pageIndex to (generation.toLong() + renderEpoch * 1000L)
    var bmp by remember(pageIndex, scale, generation, renderEpoch) {
        mutableStateOf(cachedBitmaps[key])
    }

    LaunchedEffect(pageIndex, scale, generation, renderEpoch) {
        val rendered = runCatching { session.renderPage(pageIndex, scale) }.getOrNull()
        if (rendered != null) {
            cachedBitmaps[key] = rendered
            bmp = rendered
        }
    }

    var liveStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    val widthPt = when (strokeThicknessLevel) {
        0 -> 1.5f
        2 -> 5.0f
        else -> 3.0f
    }.let { if (activeTool == PdfAnnotationTool.HIGHLIGHTER) it * 4f else it }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .shadow(6.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .pointerInput(pageIndex, pageMeta, isEditMode, workMode, activeTool, activeColor, strokeThicknessLevel, paragraphs, widgets) {
                if (!isEditMode) return@pointerInput
                if (size.width <= 0 || size.height <= 0) return@pointerInput
                val toPtX = { px: Float -> (px / size.width.toFloat()) * pageMeta.width }
                val toPtY = { py: Float -> (py / size.height.toFloat()) * pageMeta.height }

                when (workMode) {
                    ArtefactPdfWorkMode.TEXT_EDIT -> {
                        detectTapGestures { offset ->
                            val ptX = toPtX(offset.x)
                            val ptY = toPtY(offset.y)
                            val hit = paragraphs.firstOrNull { p ->
                                p.rect.size == 4 && ptX >= p.rect[0] - 8f && ptX <= p.rect[2] + 8f &&
                                    ptY >= p.rect[1] - 8f && ptY <= p.rect[3] + 8f
                            }
                            if (hit != null) onSelectParagraph(hit)
                        }
                    }
                    ArtefactPdfWorkMode.FORMS -> {
                        detectTapGestures { onTapWidget() }
                    }
                    ArtefactPdfWorkMode.SIGN -> {
                        detectTapGestures { offset ->
                            onTapPlaceSignature(toPtX(offset.x), toPtY(offset.y))
                        }
                    }
                    ArtefactPdfWorkMode.ANNOTATE -> {
                        when (activeTool) {
                            PdfAnnotationTool.NONE -> Unit
                            PdfAnnotationTool.PEN, PdfAnnotationTool.HIGHLIGHTER -> {
                                detectDragGestures(
                                    onDragStart = { start -> liveStroke = listOf(start) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        liveStroke = liveStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (liveStroke.size >= 2) {
                                            val pts = liveStroke.map { toPtX(it.x) to toPtY(it.y) }
                                            onCommitInk(
                                                pts,
                                                activeColor.toHexRgb(),
                                                widthPt,
                                                if (activeTool == PdfAnnotationTool.HIGHLIGHTER) 0.4f else 1f
                                            )
                                        }
                                        liveStroke = emptyList()
                                    },
                                    onDragCancel = { liveStroke = emptyList() }
                                )
                            }
                            PdfAnnotationTool.RECT -> {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        dragStart = start
                                        dragEnd = start
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        dragEnd = change.position
                                    },
                                    onDragEnd = {
                                        val s = dragStart
                                        val e = dragEnd
                                        if (s != null && e != null && abs(e.x - s.x) > 8f && abs(e.y - s.y) > 8f) {
                                            onCommitRect(
                                                listOf(
                                                    toPtX(min(s.x, e.x)),
                                                    toPtY(min(s.y, e.y)),
                                                    toPtX(max(s.x, e.x)),
                                                    toPtY(max(s.y, e.y))
                                                ),
                                                activeColor.toHexRgb()
                                            )
                                        }
                                        dragStart = null
                                        dragEnd = null
                                    },
                                    onDragCancel = {
                                        dragStart = null
                                        dragEnd = null
                                    }
                                )
                            }
                            PdfAnnotationTool.TEXT -> {
                                detectTapGestures { offset ->
                                    onRequestNote(toPtX(offset.x), toPtY(offset.y))
                                }
                            }
                            PdfAnnotationTool.ERASER -> {
                                detectTapGestures { offset ->
                                    onEraseAt(toPtX(offset.x), toPtY(offset.y))
                                }
                            }
                        }
                    }
                }
            }
    ) {
        val activeBmp = bmp
        if (activeBmp != null && !activeBmp.isRecycled) {
            Image(
                bitmap = activeBmp.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp, color = Color(0xFF9AA0A6))
            }
        }

        // Overlay highlights for native paragraph boxes / form widgets / live stroke
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / pageMeta.width.coerceAtLeast(1f)
            val sy = size.height / pageMeta.height.coerceAtLeast(1f)

            if (isEditMode && workMode == ArtefactPdfWorkMode.TEXT_EDIT) {
                paragraphs.forEach { p ->
                    if (p.rect.size == 4) {
                        val l = p.rect[0] * sx
                        val t = p.rect[1] * sy
                        val w = ((p.rect[2] - p.rect[0]) * sx).coerceAtLeast(4f)
                        val h = ((p.rect[3] - p.rect[1]) * sy).coerceAtLeast(4f)
                        drawRect(color = palette.accent.copy(alpha = 0.12f), topLeft = Offset(l, t), size = Size(w, h))
                        drawRect(color = palette.accent.copy(alpha = 0.7f), topLeft = Offset(l, t), size = Size(w, h), style = Stroke(width = 2f))
                    }
                }
            }

            if (isEditMode && workMode == ArtefactPdfWorkMode.FORMS) {
                widgets.forEach { w ->
                    if (w.rect.size == 4) {
                        val l = w.rect[0] * sx
                        val t = w.rect[1] * sy
                        val bw = ((w.rect[2] - w.rect[0]) * sx).coerceAtLeast(6f)
                        val bh = ((w.rect[3] - w.rect[1]) * sy).coerceAtLeast(6f)
                        drawRect(color = Color(0xFF1A73E8).copy(alpha = 0.16f), topLeft = Offset(l, t), size = Size(bw, bh))
                        drawRect(color = Color(0xFF1A73E8), topLeft = Offset(l, t), size = Size(bw, bh), style = Stroke(width = 2f))
                    }
                }
            }

            if (liveStroke.size >= 2) {
                val path = Path().apply {
                    moveTo(liveStroke.first().x, liveStroke.first().y)
                    for (i in 1 until liveStroke.size) lineTo(liveStroke[i].x, liveStroke[i].y)
                }
                drawPath(
                    path = path,
                    color = activeColor.copy(alpha = if (activeTool == PdfAnnotationTool.HIGHLIGHTER) 0.4f else 1f),
                    style = Stroke(width = max(3f, widthPt * sx), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            val s = dragStart
            val e = dragEnd
            if (s != null && e != null) {
                val l = min(s.x, e.x)
                val t = min(s.y, e.y)
                val bw = abs(e.x - s.x)
                val bh = abs(e.y - s.y)
                drawRect(color = activeColor.copy(alpha = 0.25f), topLeft = Offset(l, t), size = Size(bw, bh))
                drawRect(color = activeColor, topLeft = Offset(l, t), size = Size(bw, bh), style = Stroke(width = 3f))
            }
        }
    }
}

private data class ArtefactPdfPalette(
    val isDark: Boolean,
    val backdrop: Color,
    val topBar: Color,
    val pillSurface: Color,
    val sheetSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipBg: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val disabled: Color
)

@Composable
private fun PdfModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    palette: ArtefactPdfPalette,
    testTag: String,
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
            Icon(icon, label, tint = if (selected) palette.accent else palette.textPrimary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) palette.accent else palette.textPrimary, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

private fun Color.toHexRgb(): String {
    val r = (red * 255f).roundToInt().coerceIn(0, 255)
    val g = (green * 255f).roundToInt().coerceIn(0, 255)
    val b = (blue * 255f).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}

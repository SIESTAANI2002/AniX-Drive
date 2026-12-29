package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chethan616.clearpdf.core.DocumentInfo
import com.chethan616.clearpdf.core.SearchHit
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.engine.ArtefactEngineManager
import com.animesh.anix.drive.engine.artefactUserMessage
import com.animesh.anix.drive.engine.isNeedsPasswordError
import com.animesh.anix.drive.engine.isWrongPasswordError
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresentationViewerEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.SLIDES,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var docInfo by remember(source) { mutableStateOf<DocumentInfo?>(null) }
    var passwordPromptVisible by remember(source) { mutableStateOf(false) }
    var passwordInput by remember(source) { mutableStateOf("") }
    var passwordError by remember(source) { mutableStateOf<String?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var isPresentMode by remember(source) { mutableStateOf(false) }
    var showNotesSheet by remember(source) { mutableStateOf(false) }
    var currentSlideNotes by remember(source) { mutableStateOf("") }
    var showExportMenu by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    var showSearchBar by remember(source) { mutableStateOf(false) }
    var searchQuery by remember(source) { mutableStateOf("") }
    var searchHits by remember(source) { mutableStateOf<List<SearchHit>>(emptyList()) }
    var activeHitIndex by remember(source) { mutableIntStateOf(0) }

    val slideBitmaps = remember(source) { mutableStateMapOf<Int, Bitmap>() }
    val thumbBitmaps = remember(source) { mutableStateMapOf<Int, Bitmap>() }

    suspend fun openWithPassword(file: File, pwd: String?) {
        isLoading = true
        loadError = null
        passwordError = null
        val oldId = docInfo?.id
        if (oldId != null) {
            ArtefactEngineManager.closeDocument(oldId)
            docInfo = null
        }
        val res = runCatching { ArtefactEngineManager.openDocument(file.absolutePath, pwd) }
        isLoading = false
        if (res.isSuccess) {
            docInfo = res.getOrThrow()
            passwordPromptVisible = false
            slideBitmaps.clear()
            thumbBitmaps.clear()
        } else {
            val err = res.exceptionOrNull()
            if (err != null && (err.isNeedsPasswordError() || err.isWrongPasswordError())) {
                passwordPromptVisible = true
                passwordError = if (err.isWrongPasswordError()) "Incorrect password" else null
            } else {
                loadError = err?.artefactUserMessage() ?: "Failed to open presentation."
            }
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileRes.isFailure) {
            isLoading = false
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load presentation."
            return@LaunchedEffect
        }
        val file = fileRes.getOrThrow()
        cachedFile = file
        openWithPassword(file, null)
    }

    DisposableEffect(docInfo?.id) {
        val openedId = docInfo?.id
        onDispose {
            if (openedId != null) {
                scope.launch { ArtefactEngineManager.closeDocument(openedId) }
            }
            slideBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            thumbBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    val info = docInfo
    val slideCount = (info?.pages?.size ?: 0).coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slideCount })
    val thumbListState = rememberLazyListState()
    val currentSlide = pagerState.currentPage

    LaunchedEffect(info?.id, currentSlide) {
        val activeInfo = info ?: return@LaunchedEffect
        currentSlideNotes = runCatching {
            ArtefactEngineManager.command { slideNotes(activeInfo.id, currentSlide.toUInt()) }
        }.getOrDefault("")
        runCatching { thumbListState.animateScrollToItem(currentSlide) }
    }

    LaunchedEffect(searchQuery, info?.id) {
        val activeInfo = info ?: return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchHits = emptyList()
            activeHitIndex = 0
            return@LaunchedEffect
        }
        val hits = runCatching {
            ArtefactEngineManager.command {
                buildList {
                    for (p in activeInfo.pages.indices) {
                        addAll(findInPage(activeInfo.id, p.toUInt(), q, caseSensitive = false, wholeWords = false))
                    }
                }
            }
        }.getOrDefault(emptyList())
        searchHits = hits
        activeHitIndex = 0
        hits.firstOrNull()?.let { first ->
            pagerState.animateScrollToPage(first.range.page.toInt().coerceIn(0, slideCount - 1))
        }
    }

    BackHandler {
        if (isPresentMode) {
            isPresentMode = false
        } else {
            onDismiss()
        }
    }

    fun exportAs(format: String) {
        val activeInfo = docInfo ?: return
        if (isExporting) return
        isExporting = true
        scope.launch {
            val outFile = ViewerSourceLoader.createCacheOutputFile(context, source.displayName, format)
            val res = runCatching {
                ArtefactEngineManager.exportOffice(activeInfo.id, format, outFile)
                outFile
            }
            isExporting = false
            if (res.isSuccess) {
                val base = source.displayName.substringBeforeLast('.').ifBlank { "presentation" }
                val mime = if (format == "pdf") DriveWorkspaceExport.EXPORT_MIME_PDF else DriveWorkspaceExport.EXPORT_MIME_PPTX
                val isConversion = !source.extension.equals(format, ignoreCase = true)
                pendingSavePayload = PendingSavePayload(
                    editedFile = outFile,
                    suggestedFileName = "$base.$format",
                    mimeType = mime,
                    isFormatConversion = isConversion
                )
            } else {
                Toast.makeText(
                    context,
                    res.exceptionOrNull()?.artefactUserMessage() ?: "Export failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val bgColor = if (isPresentMode) Color.Black else Color(0xFF0E1013)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (!isPresentMode) {
            Surface(
                color = Color(0xFF14171D),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars.union(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                        Surface(
                            color = brandSpec.accentColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Slideshow, null, tint = brandSpec.accentColor, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = brandSpec.brandTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = brandSpec.accentColor
                                )
                                Text("•", color = Color(0xFF9AA0A6), style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = source.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (info != null) "Slide ${currentSlide + 1} of ${info.pages.size} • ${source.formattedSize}" else source.formattedSize,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB0BEC5),
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { showSearchBar = !showSearchBar }) {
                            Icon(Icons.Default.Search, contentDescription = "Search slides", tint = if (showSearchBar) brandSpec.accentColor else Color.White)
                        }
                        IconButton(onClick = { showNotesSheet = true }, enabled = info != null) {
                            Icon(
                                Icons.Default.Notes,
                                contentDescription = "Speaker Notes",
                                tint = if (currentSlideNotes.isNotBlank()) Color(0xFFFDD663) else Color.White
                            )
                        }
                        IconButton(onClick = { isPresentMode = true }, enabled = info != null) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Present", tint = Color(0xFF81C995))
                        }
                        Box {
                            IconButton(onClick = { showExportMenu = true }, enabled = info != null && !isExporting) {
                                if (isExporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = brandSpec.accentColor)
                                } else {
                                    Icon(Icons.Default.Save, contentDescription = "Save / Export", tint = brandSpec.accentColor)
                                }
                            }
                            DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Export as PDF") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                                    onClick = {
                                        showExportMenu = false
                                        exportAs("pdf")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save as PPTX") },
                                    leadingIcon = { Icon(Icons.Default.Slideshow, null) },
                                    onClick = {
                                        showExportMenu = false
                                        exportAs("pptx")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Print Current Slide") },
                                    leadingIcon = { Icon(Icons.Default.Print, null) },
                                    onClick = {
                                        showExportMenu = false
                                        slideBitmaps[currentSlide]?.let { bmp ->
                                            DocumentPrintHelper.printBitmap(context, "${source.displayName} - Slide ${currentSlide + 1}", bmp)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open with external app") },
                                    leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                                    onClick = {
                                        showExportMenu = false
                                        onOpenExternal(cachedFile)
                                    }
                                )
                                if (onDownload != null) {
                                    DropdownMenuItem(
                                        text = { Text("Download original") },
                                        leadingIcon = { Icon(Icons.Default.Download, null) },
                                        onClick = {
                                            showExportMenu = false
                                            onDownload()
                                        }
                                    )
                                }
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
                                placeholder = { Text("Find text in slides...") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = brandSpec.accentColor,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (searchHits.isNotEmpty()) {
                                Text(
                                    text = "${activeHitIndex + 1}/${searchHits.size}",
                                    color = Color(0xFFB0BEC5),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                IconButton(onClick = {
                                    val next = (activeHitIndex + 1) % searchHits.size
                                    activeHitIndex = next
                                    scope.launch {
                                        pagerState.animateScrollToPage(searchHits[next].range.page.toInt().coerceIn(0, slideCount - 1))
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next hit", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = brandSpec.accentColor)
                        Text("Rendering presentation...", color = Color(0xFFB0BEC5))
                    }
                }
                loadError != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(loadError.orEmpty(), color = Color(0xFFF28B82), textAlign = TextAlign.Center)
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Text("Open with External App")
                        }
                    }
                }
                info != null -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { slideIdx ->
                                val pageMeta = info.pages.getOrNull(slideIdx)
                                val aspect = ((pageMeta?.width ?: 960f) / (pageMeta?.height ?: 540f).coerceAtLeast(1f)).coerceIn(0.4f, 3f)
                                var bmp by remember(info.id, slideIdx) { mutableStateOf(slideBitmaps[slideIdx]) }
                                var zoom by remember(slideIdx) { mutableFloatStateOf(1f) }
                                var pan by remember(slideIdx) { mutableStateOf(Offset.Zero) }

                                LaunchedEffect(info.id, slideIdx) {
                                    if (bmp == null) {
                                        val wPt = (pageMeta?.width ?: 960f).coerceAtLeast(1f)
                                        val targetScale = (1600f / wPt).coerceIn(1f, 3.5f)
                                        val rendered = runCatching {
                                            ArtefactEngineManager.renderPageBitmap(info.id, slideIdx, targetScale)
                                        }.getOrNull()
                                        if (rendered != null) {
                                            slideBitmaps[slideIdx] = rendered
                                            bmp = rendered
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(slideIdx, isPresentMode) {
                                            if (isPresentMode) {
                                                detectTapGestures(
                                                    onTap = { tap ->
                                                        if (tap.x > size.width * 0.35f) {
                                                            if (currentSlide + 1 < slideCount) {
                                                                scope.launch { pagerState.animateScrollToPage(currentSlide + 1) }
                                                            }
                                                        } else if (currentSlide > 0) {
                                                            scope.launch { pagerState.animateScrollToPage(currentSlide - 1) }
                                                        }
                                                    },
                                                    onDoubleTap = { isPresentMode = false }
                                                )
                                            } else {
                                                detectTransformGestures { _, panDelta, zoomDelta, _ ->
                                                    val newZoom = (zoom * zoomDelta).coerceIn(1f, 4f)
                                                    zoom = newZoom
                                                    pan = if (newZoom <= 1.01f) Offset.Zero else pan + panDelta
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val activeBmp = bmp
                                    if (activeBmp != null) {
                                        Image(
                                            bitmap = activeBmp.asImageBitmap(),
                                            contentDescription = "Slide ${slideIdx + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(if (isPresentMode) 0.dp else 12.dp)
                                                .aspectRatio(aspect)
                                                .graphicsLayer {
                                                    scaleX = zoom
                                                    scaleY = zoom
                                                    translationX = pan.x
                                                    translationY = pan.y
                                                }
                                                .clip(RoundedCornerShape(if (isPresentMode) 0.dp else 8.dp))
                                                .background(Color.White)
                                        )
                                    } else {
                                        CircularProgressIndicator(color = brandSpec.accentColor)
                                    }
                                }
                            }

                            if (isPresentMode) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("${currentSlide + 1} / $slideCount", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = { isPresentMode = false }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Exit present mode", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (!isPresentMode && info.pages.size > 1) {
                            Surface(color = Color(0xFF14171D), modifier = Modifier.fillMaxWidth()) {
                                LazyRow(
                                    state = thumbListState,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(info.pages.size) { idx ->
                                        val isSelected = idx == currentSlide
                                        var tBmp by remember(info.id, idx) { mutableStateOf(thumbBitmaps[idx]) }
                                        LaunchedEffect(info.id, idx) {
                                            if (tBmp == null) {
                                                val pageMeta = info.pages[idx]
                                                val scale = (220f / pageMeta.width.coerceAtLeast(1f)).coerceIn(0.15f, 1f)
                                                val rendered = runCatching {
                                                    ArtefactEngineManager.renderPageBitmap(info.id, idx, scale)
                                                }.getOrNull()
                                                if (rendered != null) {
                                                    thumbBitmaps[idx] = rendered
                                                    tBmp = rendered
                                                }
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(88.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) brandSpec.accentColor else Color.White.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                                }
                                                .padding(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.White),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val activeThumb = tBmp
                                                if (activeThumb != null) {
                                                    Image(
                                                        bitmap = activeThumb.asImageBitmap(),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) brandSpec.accentColor else Color(0xFFB0BEC5)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            containerColor = Color(0xFF1B1F27)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .heightIn(min = 140.dp, max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Speaker Notes • Slide ${currentSlide + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = currentSlideNotes.ifBlank { "No speaker notes on this slide." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (currentSlideNotes.isBlank()) Color(0xFF9AA0A6) else Color(0xFFE8EAED)
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (passwordPromptVisible && cachedFile != null) {
        AnimatedStudioDialog(
            onDismissRequest = { passwordPromptVisible = false; onDismiss() },
            containerColor = Color(0xFF1D2026),
            title = { Text("Encrypted Presentation", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password to open ${source.displayName}", color = Color(0xFFB0BEC5))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        placeholder = { Text("Password") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    if (!passwordError.isNullOrBlank()) {
                        Text(passwordError.orEmpty(), color = Color(0xFFF28B82), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val file = cachedFile ?: return@Button
                    scope.launch { openWithPassword(file, passwordInput) }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { passwordPromptVisible = false; onDismiss() }) { Text("Cancel") }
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

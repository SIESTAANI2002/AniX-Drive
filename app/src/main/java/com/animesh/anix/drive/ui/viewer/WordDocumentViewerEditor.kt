package com.animesh.anix.drive.ui.viewer

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun WordDocumentViewerEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.DOC,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    if (remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
        ArtefactWordViewer(
            source = source,
            driveRepository = driveRepository,
            brandSpec = brandSpec,
            onDismiss = onDismiss,
            onOpenExternal = onOpenExternal,
            onDownload = onDownload,
            onCloneClick = onCloneClick
        )
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var docData by remember(source) { mutableStateOf<WordDocumentData?>(null) }
    var undoStack by remember(source) { mutableStateOf<List<WordDocumentData>>(emptyList()) }
    var redoStack by remember(source) { mutableStateOf<List<WordDocumentData>>(emptyList()) }
    var isEditMode by remember(source) { mutableStateOf(false) }
    var usePaperTheme by remember { mutableStateOf(true) }
    var hasUnsavedChanges by remember(source) { mutableStateOf(false) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var zoomPercent by remember(source) { mutableIntStateOf(100) }
    var zoomScale by remember(source) { mutableFloatStateOf(1f) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileRes.isFailure) {
            isLoading = false
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load document."
            return@LaunchedEffect
        }
        val file = fileRes.getOrThrow()
        cachedFile = file
        val parseRes = withContext(Dispatchers.IO) {
            runCatching {
                val effectiveExt = source.extension.ifBlank { file.extension }
                WordDocumentEngine.loadFromFile(file, effectiveExt, source.displayName)
            }
        }
        isLoading = false
        if (parseRes.isSuccess) {
            docData = parseRes.getOrThrow()
        } else {
            loadError = parseRes.exceptionOrNull()?.localizedMessage ?: "Could not open Word document."
        }
    }

    val searchMatchCount = remember(docData, searchQuery) {
        val q = searchQuery.trim()
        val current = docData
        if (q.isEmpty() || current == null) {
            0
        } else {
            var count = 0
            for (block in current.blocks) {
                when (block) {
                    is WordBlock.TextBlock -> {
                        val txt = block.plainText
                        var idx = txt.indexOf(q, ignoreCase = true)
                        while (idx >= 0) {
                            count++
                            idx = txt.indexOf(q, idx + q.length, ignoreCase = true)
                        }
                    }
                    is WordBlock.TableBlock -> {
                        for (row in block.rows) {
                            for (cell in row) {
                                var idx = cell.indexOf(q, ignoreCase = true)
                                while (idx >= 0) {
                                    count++
                                    idx = cell.indexOf(q, idx + q.length, ignoreCase = true)
                                }
                            }
                        }
                    }
                }
            }
            count
        }
    }

    fun updateZoom(newPct: Int) {
        val clamped = newPct.coerceIn(40, 300)
        zoomPercent = clamped
        zoomScale = clamped / 100f
    }

    fun mutateDoc(transform: (WordDocumentData) -> WordDocumentData) {
        val current = docData ?: return
        undoStack = (undoStack + current).takeLast(30)
        redoStack = emptyList()
        docData = transform(current)
        hasUnsavedChanges = true
    }

    fun undoDoc() {
        val current = docData ?: return
        val prev = undoStack.lastOrNull() ?: return
        undoStack = undoStack.dropLast(1)
        redoStack = (redoStack + current).takeLast(30)
        docData = prev
    }

    fun redoDoc() {
        val current = docData ?: return
        val next = redoStack.lastOrNull() ?: return
        redoStack = redoStack.dropLast(1)
        undoStack = (undoStack + current).takeLast(30)
        docData = next
    }

    fun addTextBlock(kind: DocBlockKind) {
        mutateDoc { current ->
            val nextId = "b_${System.currentTimeMillis()}_${current.blocks.size + 1}"
            current.copy(
                blocks = current.blocks + WordBlock.TextBlock(
                    id = nextId,
                    kind = kind,
                    runs = listOf(DocTextRun(""))
                )
            )
        }
    }

    fun addTableBlock() {
        mutateDoc { current ->
            val nextId = "t_${System.currentTimeMillis()}_${current.blocks.size + 1}"
            current.copy(
                blocks = current.blocks + WordBlock.TableBlock(
                    id = nextId,
                    rows = listOf(
                        listOf("Column 1", "Column 2"),
                        listOf("", "")
                    )
                )
            )
        }
    }

    fun triggerSavePopup() {
        val current = docData ?: return
        scope.launch {
            val prepRes = withContext(Dispatchers.IO) {
                runCatching {
                    val outDir = File(context.cacheDir, "viewer_cache/doc_exports").apply {
                        if (!exists()) mkdirs()
                    }
                    val safeBase = DriveWorkspaceExport.sanitizeFileName(source.displayName)
                    val baseNoExt = if (safeBase.contains('.')) safeBase.substringBeforeLast('.') else safeBase
                    val targetName = "$baseNoExt.docx"
                    val outFile = File(outDir, "${System.currentTimeMillis()}_$targetName")
                    WordDocumentEngine.saveToDocx(current, cachedFile, outFile)
                    PendingSavePayload(outFile, targetName, DriveWorkspaceExport.EXPORT_MIME_DOCX)
                }
            }
            if (prepRes.isSuccess) {
                pendingSavePayload = prepRes.getOrThrow()
            } else {
                Toast.makeText(
                    context,
                    "Failed to prepare document: ${prepRes.exceptionOrNull()?.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
    }

    val canvasBg = if (usePaperTheme) Color(0xFFF3F5F8) else Color(0xFF0E1013)
    val sheetBg = if (usePaperTheme) Color.White else Color(0xFF181B21)
    val primaryInk = if (usePaperTheme) Color(0xFF1F2937) else Color(0xFFE6EDF3)
    val mutedInk = if (usePaperTheme) Color(0xFF64748B) else Color(0xFF9AA0A6)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("doc_viewer_root")
    ) {
        // Dark Studio Top Chrome (Pure Compose — stable on Xiaomi/HyperOS, no WebView occlusion)
        Surface(
            color = Color(0xFF181C22),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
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
                        onClick = onDismiss,
                        modifier = Modifier.testTag("doc_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close AniX Doc", tint = Color.White)
                    }

                    Surface(
                        color = brandSpec.accentColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = brandSpec.icon,
                                contentDescription = null,
                                tint = brandSpec.accentColor,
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
                                text = brandSpec.brandTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = brandSpec.accentColor
                            )
                            Text("•", color = Color(0xFF6B7280), style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = source.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val stats = docData?.let { "${it.wordCount} words • ${it.blocks.size} blocks • ${it.sourceFormat}" }
                            ?: source.formattedSize
                        val unsaved = if (hasUnsavedChanges) " • Unsaved edits" else ""
                        Text(
                            text = "$stats$unsaved",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnsavedChanges) Color(0xFFFDD663) else Color(0xFF9AA0A6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("doc_search_toggle")
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Find in document",
                            tint = if (showSearchBar) brandSpec.accentColor else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            val current = docData
                            if (current != null) {
                                val html = WordDocumentEngine.toPrintHtml(source.displayName, current)
                                DocumentPrintHelper.printHtml(context, source.displayName, html)
                            }
                        },
                        enabled = docData != null,
                        modifier = Modifier.testTag("doc_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print document", tint = Color.White)
                    }

                    if (isEditMode || hasUnsavedChanges) {
                        IconButton(
                            onClick = { triggerSavePopup() },
                            modifier = Modifier.testTag("doc_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save document", tint = brandSpec.accentColor)
                        }
                    } else {
                        if (onDownload != null && source.canDownload) {
                            IconButton(
                                onClick = onDownload,
                                modifier = Modifier.testTag("viewer_download_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = { onOpenExternal(cachedFile) },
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

                // Tool Strip: Edit/Read + Paper/Dark + Zoom HUD (- / % / +) + Undo/Redo/Add/Save
                if (!isLoading && loadError == null && docData != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (isEditMode) brandSpec.accentColor else Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { isEditMode = !isEditMode }
                                .testTag("doc_edit_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = if (isEditMode) Color.Black else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isEditMode) "Done" else "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEditMode) Color.Black else Color.White
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { usePaperTheme = !usePaperTheme }
                                .testTag("doc_theme_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Default.Brightness6, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (usePaperTheme) "Paper" else "Dark",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }

                        // Zoom Pill Bar (- / 100% / +)
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { updateZoom(zoomPercent - 20) },
                                    modifier = Modifier.testTag("doc_zoom_out_button")
                                ) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "${zoomPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = brandSpec.accentColor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { updateZoom(100) }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("doc_zoom_fit_button")
                                )
                                IconButton(
                                    onClick = { updateZoom(zoomPercent + 20) },
                                    modifier = Modifier.testTag("doc_zoom_in_button")
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (isEditMode) {
                            if (undoStack.isNotEmpty()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.09f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { undoDoc() }
                                        .testTag("doc_undo_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Undo", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                            if (redoStack.isNotEmpty()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.09f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { redoDoc() }
                                        .testTag("doc_redo_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Redo, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Redo", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { addTextBlock(DocBlockKind.HEADING_1) }
                                    .testTag("doc_add_heading_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Heading", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { addTextBlock(DocBlockKind.PARAGRAPH) }
                                    .testTag("doc_add_paragraph_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Paragraph", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { addTableBlock() }
                                    .testTag("doc_add_table_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Table", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }

                            Surface(
                                color = brandSpec.accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { triggerSavePopup() }
                                    .testTag("doc_save_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Save, null, tint = brandSpec.accentColor, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", style = MaterialTheme.typography.labelSmall, color = brandSpec.accentColor, fontWeight = FontWeight.Bold)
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
                                placeholder = { Text("Search document...", fontSize = 12.sp, color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = brandSpec.accentColor,
                                    unfocusedBorderColor = Color(0xFF3E4451)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("doc_search_field")
                            )
                            if (searchQuery.isNotBlank()) {
                                Text(
                                    text = "$searchMatchCount hits",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brandSpec.accentColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pure Compose Document Surface (smooth 1-finger scroll + 2-finger pinch zoom)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = brandSpec.accentColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading document...", color = primaryInk)
                    }
                }
                loadError != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(loadError.orEmpty(), color = primaryInk, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Icon(Icons.Default.OpenInNew, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open with External App")
                        }
                    }
                }
                docData != null -> {
                    val current = docData!!
                    val scale = zoomScale
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(canvasBg)
                            .pointerInput(Unit) {
                                // Only handle >=2-pointer pinch zoom so 1-finger vertical/horizontal scrolls stay smooth
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var prevDistance = 0f
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break
                                        if (pressed.size >= 2) {
                                            val p0 = pressed[0].position
                                            val p1 = pressed[1].position
                                            val dist = hypot(
                                                (p1.x - p0.x).toDouble(),
                                                (p1.y - p0.y).toDouble()
                                            ).toFloat()
                                            if (prevDistance > 12f && dist > 12f) {
                                                val ratio = dist / prevDistance
                                                val next = (zoomScale * ratio).coerceIn(0.4f, 3.0f)
                                                zoomScale = next
                                                zoomPercent = (next * 100f).roundToInt()
                                            }
                                            prevDistance = dist
                                            pressed.forEach { it.consume() }
                                        } else {
                                            prevDistance = 0f
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = (760f * scale.coerceAtLeast(1f)).coerceAtMost(1400f).dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            current.formatNote?.let { note ->
                                item(key = "format_note") {
                                    Surface(
                                        color = brandSpec.accentColor.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, brandSpec.accentColor.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = primaryInk,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            if (!isEditMode) {
                                item(key = "doc_read_page") {
                                    Surface(
                                        color = sheetBg,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (usePaperTheme) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.08f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(
                                                horizontal = (20f * scale).coerceIn(14f, 34f).dp,
                                                vertical = (22f * scale).coerceIn(16f, 36f).dp
                                            ),
                                            verticalArrangement = Arrangement.spacedBy((12f * scale).coerceIn(8f, 20f).dp)
                                        ) {
                                            current.blocks.forEach { block ->
                                                when (block) {
                                                    is WordBlock.TextBlock -> {
                                                        val annotated = buildHighlightedDocRuns(block.runs, searchQuery)
                                                        when (block.kind) {
                                                            DocBlockKind.HEADING_1 -> Text(
                                                                text = annotated,
                                                                fontSize = (22f * scale).coerceIn(14f, 44f).sp,
                                                                lineHeight = (28f * scale).coerceIn(18f, 54f).sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = brandSpec.accentColor
                                                            )
                                                            DocBlockKind.HEADING_2 -> Text(
                                                                text = annotated,
                                                                fontSize = (18f * scale).coerceIn(12f, 36f).sp,
                                                                lineHeight = (24f * scale).coerceIn(16f, 46f).sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = primaryInk
                                                            )
                                                            DocBlockKind.BULLET -> Row(
                                                                verticalAlignment = Alignment.Top,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                                modifier = Modifier.padding(start = 6.dp)
                                                            ) {
                                                                Text(
                                                                    "•",
                                                                    fontSize = (16f * scale).coerceIn(11f, 32f).sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = brandSpec.accentColor
                                                                )
                                                                Text(
                                                                    text = annotated,
                                                                    fontSize = (15f * scale).coerceIn(10f, 30f).sp,
                                                                    lineHeight = (23f * scale).coerceIn(15f, 44f).sp,
                                                                    color = primaryInk
                                                                )
                                                            }
                                                            DocBlockKind.PARAGRAPH -> Text(
                                                                text = annotated,
                                                                fontSize = (15f * scale).coerceIn(10f, 30f).sp,
                                                                lineHeight = (23f * scale).coerceIn(15f, 44f).sp,
                                                                color = primaryInk
                                                            )
                                                        }
                                                    }
                                                    is WordBlock.TableBlock -> {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .horizontalScroll(rememberScrollState())
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.border(
                                                                    1.dp,
                                                                    mutedInk.copy(alpha = 0.35f),
                                                                    RoundedCornerShape(8.dp)
                                                                )
                                                            ) {
                                                                block.rows.forEachIndexed { rIdx, row ->
                                                                    Row(
                                                                        modifier = Modifier.background(
                                                                            if (rIdx == 0) brandSpec.accentColor.copy(alpha = 0.12f)
                                                                            else Color.Transparent
                                                                        )
                                                                    ) {
                                                                        row.forEach { cell ->
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .width((136f * scale).coerceIn(92f, 320f).dp)
                                                                                    .border(0.5.dp, mutedInk.copy(alpha = 0.25f))
                                                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                                                            ) {
                                                                                Text(
                                                                                    text = buildHighlightedDocRuns(
                                                                                        listOf(DocTextRun(cell, bold = rIdx == 0)),
                                                                                        searchQuery
                                                                                    ),
                                                                                    fontSize = (13f * scale).coerceIn(9f, 24f).sp,
                                                                                    color = primaryInk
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
                                    }
                                }
                            } else {
                                itemsIndexed(current.blocks, key = { _, b -> b.id }) { idx, block ->
                                    Surface(
                                        color = sheetBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, brandSpec.accentColor.copy(alpha = 0.28f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            when (block) {
                                                is WordBlock.TextBlock -> {
                                                    val isBlockBold = block.runs.isNotEmpty() && block.runs.all { it.bold }
                                                    val isBlockItalic = block.runs.isNotEmpty() && block.runs.all { it.italic }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .horizontalScroll(rememberScrollState()),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        listOf(
                                                            DocBlockKind.PARAGRAPH to "Body",
                                                            DocBlockKind.HEADING_1 to "H1",
                                                            DocBlockKind.HEADING_2 to "H2",
                                                            DocBlockKind.BULLET to "Bullet"
                                                        ).forEach { (kindOption, label) ->
                                                            FilterChip(
                                                                selected = block.kind == kindOption,
                                                                onClick = {
                                                                    mutateDoc { d ->
                                                                        d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                            if (i == idx && b is WordBlock.TextBlock) b.copy(kind = kindOption) else b
                                                                        })
                                                                    }
                                                                },
                                                                label = { Text(label, fontSize = 11.sp) }
                                                            )
                                                        }
                                                        FilterChip(
                                                            selected = isBlockBold,
                                                            onClick = {
                                                                val nextBold = !isBlockBold
                                                                mutateDoc { d ->
                                                                    d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                        if (i == idx && b is WordBlock.TextBlock) {
                                                                            val updatedRuns = if (b.runs.isEmpty()) {
                                                                                listOf(DocTextRun("", bold = nextBold))
                                                                            } else {
                                                                                b.runs.map { it.copy(bold = nextBold) }
                                                                            }
                                                                            b.copy(runs = updatedRuns)
                                                                        } else b
                                                                    })
                                                                }
                                                            },
                                                            leadingIcon = {
                                                                Icon(Icons.Default.FormatBold, contentDescription = "Bold", modifier = Modifier.size(16.dp))
                                                            },
                                                            label = { Text("B", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                            modifier = Modifier.testTag("doc_bold_chip_$idx")
                                                        )
                                                        FilterChip(
                                                            selected = isBlockItalic,
                                                            onClick = {
                                                                val nextItalic = !isBlockItalic
                                                                mutateDoc { d ->
                                                                    d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                        if (i == idx && b is WordBlock.TextBlock) {
                                                                            val updatedRuns = if (b.runs.isEmpty()) {
                                                                                listOf(DocTextRun("", italic = nextItalic))
                                                                            } else {
                                                                                b.runs.map { it.copy(italic = nextItalic) }
                                                                            }
                                                                            b.copy(runs = updatedRuns)
                                                                        } else b
                                                                    })
                                                                }
                                                            },
                                                            leadingIcon = {
                                                                Icon(Icons.Default.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(16.dp))
                                                            },
                                                            label = { Text("I", fontSize = 11.sp, fontStyle = FontStyle.Italic) },
                                                            modifier = Modifier.testTag("doc_italic_chip_$idx")
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        if (current.blocks.size > 1) {
                                                            IconButton(
                                                                onClick = {
                                                                    mutateDoc { d ->
                                                                        d.copy(blocks = d.blocks.filterIndexed { i, _ -> i != idx })
                                                                    }
                                                                },
                                                                modifier = Modifier.testTag("doc_delete_block_$idx")
                                                            ) {
                                                                Icon(Icons.Default.Delete, "Delete block", tint = Color(0xFFEA4335))
                                                            }
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = block.plainText,
                                                        onValueChange = { newText ->
                                                            mutateDoc { d ->
                                                                d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                    if (i == idx && b is WordBlock.TextBlock) {
                                                                        b.copy(
                                                                            runs = listOf(
                                                                                DocTextRun(
                                                                                    text = newText,
                                                                                    bold = isBlockBold,
                                                                                    italic = isBlockItalic
                                                                                )
                                                                            )
                                                                        )
                                                                    } else b
                                                                })
                                                            }
                                                        },
                                                        textStyle = TextStyle(
                                                            fontWeight = if (isBlockBold || block.kind == DocBlockKind.HEADING_1 || block.kind == DocBlockKind.HEADING_2) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.Normal
                                                            },
                                                            fontStyle = if (isBlockItalic) FontStyle.Italic else FontStyle.Normal,
                                                            fontSize = when (block.kind) {
                                                                DocBlockKind.HEADING_1 -> (19f * scale).coerceIn(14f, 28f).sp
                                                                DocBlockKind.HEADING_2 -> (16f * scale).coerceIn(13f, 24f).sp
                                                                else -> (14f * scale).coerceIn(12f, 22f).sp
                                                            }
                                                        ),
                                                        placeholder = { Text("Enter text...") },
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = primaryInk,
                                                            unfocusedTextColor = primaryInk,
                                                            focusedBorderColor = brandSpec.accentColor,
                                                            unfocusedBorderColor = mutedInk.copy(alpha = 0.35f)
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("doc_block_field_$idx")
                                                    )
                                                }
                                                is WordBlock.TableBlock -> {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "Table (${block.rows.size} rows)",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = brandSpec.accentColor
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            TextButton(
                                                                onClick = {
                                                                    mutateDoc { d ->
                                                                        d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                            if (i == idx && b is WordBlock.TableBlock) {
                                                                                val colCount = b.rows.firstOrNull()?.size?.coerceAtLeast(1) ?: 2
                                                                                b.copy(rows = b.rows + listOf(List(colCount) { "" }))
                                                                            } else b
                                                                        })
                                                                    }
                                                                }
                                                            ) {
                                                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                Text("Row", fontSize = 11.sp)
                                                            }
                                                            if (current.blocks.size > 1) {
                                                                IconButton(
                                                                    onClick = {
                                                                        mutateDoc { d ->
                                                                            d.copy(blocks = d.blocks.filterIndexed { i, _ -> i != idx })
                                                                        }
                                                                    }
                                                                ) {
                                                                    Icon(Icons.Default.Delete, "Delete table", tint = Color(0xFFEA4335))
                                                                }
                                                            }
                                                        }
                                                    }
                                                    block.rows.forEachIndexed { rIdx, row ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .horizontalScroll(rememberScrollState()),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            row.forEachIndexed { cIdx, cellVal ->
                                                                OutlinedTextField(
                                                                    value = cellVal,
                                                                    onValueChange = { newCell ->
                                                                        mutateDoc { d ->
                                                                            d.copy(blocks = d.blocks.mapIndexed { i, b ->
                                                                                if (i == idx && b is WordBlock.TableBlock) {
                                                                                    val updatedRows = b.rows.mapIndexed { rr, rv ->
                                                                                        if (rr == rIdx) rv.mapIndexed { cc, cv -> if (cc == cIdx) newCell else cv }
                                                                                        else rv
                                                                                    }
                                                                                    b.copy(rows = updatedRows)
                                                                                } else b
                                                                            })
                                                                        }
                                                                    },
                                                                    singleLine = true,
                                                                    colors = OutlinedTextFieldDefaults.colors(
                                                                        focusedTextColor = primaryInk,
                                                                        unfocusedTextColor = primaryInk,
                                                                        focusedBorderColor = brandSpec.accentColor,
                                                                        unfocusedBorderColor = mutedInk.copy(alpha = 0.35f)
                                                                    ),
                                                                    modifier = Modifier.width(136.dp)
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
                    }
                }
            }
        }
    }

    pendingSavePayload?.let { payload ->
        UnifiedSaveCoordinatorDialog(
            payload = payload,
            source = source,
            driveRepository = driveRepository,
            onDismiss = { pendingSavePayload = null },
            onSaved = { action, _ ->
                pendingSavePayload = null
                if (action == SaveOutcomeAction.UPDATED_DRIVE ||
                    action == SaveOutcomeAction.UPDATED_DRIVE_AND_LOCAL ||
                    action == SaveOutcomeAction.OVERWROTE_LOCAL
                ) {
                    hasUnsavedChanges = false
                }
            }
        )
    }
}

private fun buildHighlightedDocRuns(runs: List<DocTextRun>, query: String) = buildAnnotatedString {
    val full = StringBuilder()
    for (run in runs) {
        val start = full.length
        full.append(run.text)
        append(run.text)
        if (run.bold || run.italic) {
            addStyle(
                SpanStyle(
                    fontWeight = if (run.bold) FontWeight.Bold else null,
                    fontStyle = if (run.italic) FontStyle.Italic else null
                ),
                start,
                full.length
            )
        }
    }
    if (query.isNotBlank()) {
        val raw = full.toString()
        var idx = raw.indexOf(query, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(
                    background = Color(0xFFFDD663),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                ),
                idx,
                idx + query.length
            )
            idx = raw.indexOf(query, idx + query.length, ignoreCase = true)
        }
    }
}

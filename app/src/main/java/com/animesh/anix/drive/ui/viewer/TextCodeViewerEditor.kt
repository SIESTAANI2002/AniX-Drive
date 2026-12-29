package com.animesh.anix.drive.ui.viewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.StringReader
import java.io.StringWriter
import java.util.Locale
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.stream.StreamResult
import javax.xml.transform.stream.StreamSource

@Composable
fun EditableTextCodeViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandResolver.resolve(source),
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null,
    onOpenInRichDoc: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var originalText by remember(source) { mutableStateOf("") }
    var editedText by remember(source) { mutableStateOf("") }
    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var isEditMode by remember { mutableStateOf(false) }
    var isWrapped by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableIntStateOf(13) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var activeMatchCursor by remember { mutableIntStateOf(0) }

    var undoStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    val listState = rememberLazyListState()
    val hasUnsavedChanges by remember(originalText, editedText) {
        derivedStateOf { editedText != originalText }
    }
    val lines by remember(editedText) {
        derivedStateOf { editedText.lines() }
    }
    val matchingLineIndices by remember(lines, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                emptyList()
            } else {
                lines.mapIndexedNotNull { idx, line ->
                    if (line.contains(searchQuery, ignoreCase = true)) idx else null
                }
            }
        }
    }

    fun updateEditedText(next: String) {
        if (next == editedText) return
        undoStack = (undoStack + editedText).takeLast(35)
        redoStack = emptyList()
        editedText = next
    }

    fun undoText() {
        val prev = undoStack.lastOrNull() ?: return
        redoStack = redoStack + editedText
        undoStack = undoStack.dropLast(1)
        editedText = prev
    }

    fun redoText() {
        val next = redoStack.lastOrNull() ?: return
        undoStack = undoStack + editedText
        redoStack = redoStack.dropLast(1)
        editedText = next
    }

    fun triggerSavePopup() {
        val outDir = File(context.cacheDir, "viewer_cache/text_exports").apply {
            if (!exists()) mkdirs()
        }
        val safeName = DriveWorkspaceExport.sanitizeFileName(source.displayName)
        val outFile = File(outDir, "${System.currentTimeMillis()}_$safeName")
        runCatching {
            outFile.writeText(editedText, Charsets.UTF_8)
        }.onSuccess {
            val mime = ViewerDocumentSource.fallbackMimeTypeForExtension(source.extension)
                ?: source.effectiveMimeType.takeIf { it.isNotBlank() && it != "*/*" }
                ?: "text/plain"
            pendingSavePayload = PendingSavePayload(
                editedFile = outFile,
                suggestedFileName = safeName,
                mimeType = mime
            )
        }.onFailure { err ->
            Toast.makeText(context, "Could not prepare file: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val textRes = ViewerSourceLoader.loadTextContent(context, source, driveRepository)
        isLoading = false
        if (textRes.isSuccess) {
            val loaded = textRes.getOrThrow()
            originalText = loaded
            editedText = loaded
            undoStack = emptyList()
            redoStack = emptyList()
        } else {
            loadError = textRes.exceptionOrNull()?.localizedMessage ?: "This file could not be opened as text."
        }
        // Pre-warm cache file for external open if needed
        launch {
            cachedFile = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository).getOrNull()
        }
    }

    androidx.activity.compose.BackHandler(enabled = isEditMode) {
        isEditMode = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14161A))
            .imePadding()
            .testTag("text_viewer_root")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Dark Studio Header
            Surface(
                color = Color(0xFF1C1F26),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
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
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("text_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }

                        Surface(
                            color = brandSpec.accentColor.copy(alpha = 0.16f),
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
                                Text("•", color = Color(0xFF6B7280), style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = source.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val extLabel = source.extension.uppercase(Locale.ROOT).ifBlank { "TEXT" }
                            val unsaved = if (hasUnsavedChanges) " • Unsaved edits" else ""
                            Text(
                                text = "$extLabel • ${lines.size} lines$unsaved",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasUnsavedChanges) Color(0xFFFDD663) else Color(0xFF9AA0A6),
                                maxLines = 1
                            )
                        }

                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier.testTag("text_search_toggle")
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Find & Replace",
                                tint = if (showSearchBar) brandSpec.accentColor else Color.White
                            )
                        }

                        IconButton(
                            onClick = {
                                val html = buildCodePrintHtml(source.displayName, brandSpec.brandTitle, editedText)
                                DocumentPrintHelper.printHtml(context, source.displayName, html)
                            },
                            enabled = !isLoading && loadError == null,
                            modifier = Modifier.testTag("text_print_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = "Print file", tint = Color.White)
                        }

                        if (isEditMode || hasUnsavedChanges) {
                            IconButton(
                                onClick = { triggerSavePopup() },
                                modifier = Modifier.testTag("text_save_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Save file", tint = brandSpec.accentColor)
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

                    // Secondary Tool Strip: Mode Switch, Undo/Redo, Pretty Format, Font Size, Wrap, Copy
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (isEditMode) Color(0xFF8AB4F8) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clickable { isEditMode = !isEditMode }
                                .testTag("text_mode_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = if (isEditMode) Color(0xFF062E6F) else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isEditMode) "Preview" else "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEditMode) Color(0xFF062E6F) else Color.White
                                )
                            }
                        }

                        if (isEditMode) {
                            IconButton(
                                onClick = { undoText() },
                                enabled = undoStack.isNotEmpty()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Undo,
                                    "Undo",
                                    tint = if (undoStack.isNotEmpty()) Color.White else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { redoText() },
                                enabled = redoStack.isNotEmpty()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Redo,
                                    "Redo",
                                    tint = if (redoStack.isNotEmpty()) Color.White else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        val extLower = source.extension.lowercase(Locale.ROOT)
                        if (onOpenInRichDoc != null && extLower in setOf("md", "markdown", "txt")) {
                            Surface(
                                color = ViewerBrandCategory.DOC.accentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ViewerBrandCategory.DOC.accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable { onOpenInRichDoc() }
                                    .testTag("text_open_in_at_doc_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Open in AniX Doc",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ViewerBrandCategory.DOC.accentColor
                                    )
                                }
                            }
                        }
                        if (extLower in setOf("json", "ipynb", "xml", "xhtml", "svg", "plist", "xaml", "pom", "csproj")) {
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clickable {
                                        val formatted = tryPrettyFormat(editedText, extLower)
                                        if (formatted != null) {
                                            updateEditedText(formatted)
                                            Toast.makeText(context, "Formatted ${extLower.uppercase()}", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Could not auto-format syntax", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .testTag("text_format_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, null, tint = Color(0xFF81C995), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Format", style = MaterialTheme.typography.labelSmall, color = Color(0xFF81C995))
                                }
                            }
                        }

                        Surface(
                            color = if (isWrapped) Color(0xFF8AB4F8).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { isWrapped = !isWrapped }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.WrapText,
                                    contentDescription = "Wrap",
                                    tint = if (isWrapped) Color(0xFF8AB4F8) else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wrap", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = { fontSizeSp = (fontSizeSp - 1).coerceAtLeast(10) }
                            ) {
                                Icon(Icons.Default.Remove, "Smaller text", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Text("${fontSizeSp}sp", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            IconButton(
                                onClick = { fontSizeSp = (fontSizeSp + 1).coerceAtMost(22) }
                            ) {
                                Icon(Icons.Default.Add, "Larger text", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(source.displayName, editedText))
                                Toast.makeText(context, "Copied ${lines.size} lines", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }

                    // Expandable Find & Replace Panel
                    AnimatedVisibility(visible = showSearchBar) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        activeMatchCursor = 0
                                    },
                                    placeholder = { Text("Find...", fontSize = 12.sp, color = Color.Gray) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color(0xFF8AB4F8),
                                        unfocusedBorderColor = Color.DarkGray
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (matchingLineIndices.isNotEmpty()) {
                                    Text(
                                        text = "${(activeMatchCursor % matchingLineIndices.size) + 1}/${matchingLineIndices.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFDD663)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (matchingLineIndices.isNotEmpty()) {
                                                activeMatchCursor = if (activeMatchCursor - 1 < 0) {
                                                    matchingLineIndices.lastIndex
                                                } else {
                                                    activeMatchCursor - 1
                                                }
                                                scope.launch {
                                                    listState.animateScrollToItem(matchingLineIndices[activeMatchCursor])
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowUp, "Prev match", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (matchingLineIndices.isNotEmpty()) {
                                                activeMatchCursor = (activeMatchCursor + 1) % matchingLineIndices.size
                                                scope.launch {
                                                    listState.animateScrollToItem(matchingLineIndices[activeMatchCursor])
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowDown, "Next match", tint = Color.White)
                                    }
                                }
                            }

                            if (isEditMode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = replaceQuery,
                                        onValueChange = { replaceQuery = it },
                                        placeholder = { Text("Replace with...", fontSize = 12.sp, color = Color.Gray) },
                                        leadingIcon = { Icon(Icons.Default.FindReplace, null, tint = Color.Gray, modifier = Modifier.size(16.dp)) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color(0xFF8AB4F8),
                                            unfocusedBorderColor = Color.DarkGray
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            if (searchQuery.isNotEmpty()) {
                                                val next = editedText.replace(searchQuery, replaceQuery, ignoreCase = false)
                                                if (next != editedText) {
                                                    updateEditedText(next)
                                                    Toast.makeText(context, "Replaced all matches", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    ) {
                                        Text("Replace All", color = Color(0xFF8AB4F8))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Main Body: Reader or Editor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
            ) {
                when {
                    isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = Color(0xFF8AB4F8))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Loading ${source.displayName}...", color = Color.White)
                        }
                    }
                    loadError != null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = loadError.orEmpty(),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { onOpenExternal(cachedFile) }) {
                                Icon(Icons.Default.OpenInNew, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open with another app")
                            }
                        }
                    }
                    isEditMode -> {
                        val hScroll = rememberScrollState()
                        val vScroll = rememberScrollState()
                        val editorTextModifier = if (isWrapped) {
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(vScroll)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(vScroll)
                                .horizontalScroll(hScroll)
                        }
                        Row(
                            modifier = editorTextModifier
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            val lineCount = lines.size.coerceAtLeast(1)
                            val gutterText = remember(lineCount) {
                                (1..lineCount).joinToString("\n")
                            }
                            Text(
                                text = gutterText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.45f).sp,
                                color = Color(0xFF6B7280),
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .width(42.dp)
                                    .padding(end = 8.dp)
                            )
                            BasicTextField(
                                value = editedText,
                                onValueChange = { updateEditedText(it) },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.45f).sp,
                                    color = Color(0xFFE6EDF3)
                                ),
                                cursorBrush = SolidColor(Color(0xFF8AB4F8)),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("text_editor_field")
                            )
                        }
                    }
                    else -> {
                        val extLower = source.extension.lowercase(Locale.ROOT)
                        val highlightedMatchLine = matchingLineIndices.getOrNull(activeMatchCursor)
                        val hScroll = rememberScrollState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .let { if (isWrapped) it else it.horizontalScroll(hScroll) }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            items(lines.size) { idx ->
                                val line = lines[idx]
                                val isMatch = searchQuery.isNotBlank() && line.contains(searchQuery, ignoreCase = true)
                                val isCurrentMatch = idx == highlightedMatchLine
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                isCurrentMatch -> Color(0xFF4A3700)
                                                isMatch -> Color(0xFF2E2405)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .padding(vertical = 1.5.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = (fontSizeSp - 1).coerceAtLeast(9).sp,
                                        color = Color(0xFF6B7280),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(40.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = buildSyntaxHighlightedLine(line, extLower, searchQuery),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.45f).sp,
                                        softWrap = isWrapped
                                    )
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(84.dp))
                            }
                        }
                    }
                }
            }
        }

        // Floating Quick Action FAB at bottom-right
        if (!isLoading && loadError == null) {
            ExtendedFloatingActionButton(
                onClick = {
                    if (isEditMode && hasUnsavedChanges) {
                        triggerSavePopup()
                    } else {
                        isEditMode = !isEditMode
                    }
                },
                containerColor = Color(0xFF8AB4F8),
                contentColor = Color(0xFF062E6F),
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = if (isEditMode && hasUnsavedChanges) Icons.Default.Save else if (isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = when {
                            isEditMode && hasUnsavedChanges -> "Save"
                            isEditMode -> "Preview"
                            else -> "Edit File"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(18.dp)
                    .testTag("text_edit_button")
            )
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
                    originalText = editedText
                }
            }
        )
    }
}

private fun tryPrettyFormat(raw: String, ext: String): String? {
    return runCatching {
        when (ext) {
            "json", "ipynb" -> {
                val parsed = JSONTokener(raw.trim()).nextValue()
                when (parsed) {
                    is JSONObject -> parsed.toString(2)
                    is JSONArray -> parsed.toString(2)
                    else -> null
                }
            }
            "xml", "xhtml", "svg", "plist", "xaml", "pom", "csproj" -> {
                val factory = TransformerFactory.newInstance()
                val transformer = factory.newTransformer().apply {
                    setOutputProperty(OutputKeys.INDENT, "yes")
                    setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
                }
                val writer = StringWriter()
                transformer.transform(StreamSource(StringReader(raw)), StreamResult(writer))
                writer.toString()
            }
            else -> null
        }
    }.getOrNull()
}

private fun buildCodePrintHtml(title: String, brandTitle: String, content: String): String {
    val lines = content.lines()
    val sb = StringBuilder()
    sb.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"/>")
    sb.append("<style>")
    sb.append("body{font-family:monospace;font-size:11px;margin:16px;color:#111827;}")
    sb.append("h3{font-family:sans-serif;font-size:14px;margin:0 0 10px 0;color:#0f172a;}")
    sb.append("table{border-collapse:collapse;width:100%;}")
    sb.append("td{padding:1px 6px;vertical-align:top;white-space:pre-wrap;word-break:break-word;}")
    sb.append(".ln{color:#64748b;text-align:right;width:34px;border-right:1px solid #cbd5e1;user-select:none;}")
    sb.append("</style></head><body>")
    sb.append("<h3>").append(DocumentPrintHelper.escapeHtml("$brandTitle — $title")).append("</h3>")
    sb.append("<table>")
    lines.forEachIndexed { idx, line ->
        sb.append("<tr><td class=\"ln\">").append(idx + 1).append("</td><td>")
            .append(DocumentPrintHelper.escapeHtml(line.ifEmpty { " " }))
            .append("</td></tr>")
    }
    sb.append("</table></body></html>")
    return sb.toString()
}

private val PY_KEYWORDS_REGEX = Regex("\\b(def|class|import|from|as|return|if|elif|else|for|while|break|continue|pass|try|except|finally|raise|with|lambda|yield|async|await|in|is|not|and|or|None|True|False|self|global|nonlocal)\\b")
private val CODE_KEYWORDS_REGEX = Regex("\\b(fun|val|var|class|object|interface|data|sealed|enum|override|suspend|package|import|return|if|else|when|for|while|do|try|catch|finally|throw|public|private|protected|internal|open|abstract|companion|lateinit|const|let|function|export|default|async|await|new|this|super|extends|implements|static|final|void|struct|impl|fn|pub|use|mod|mut|true|false|null|nullptr)\\b")
private val SQL_KEYWORDS_REGEX = Regex("\\b(SELECT|FROM|WHERE|JOIN|LEFT|RIGHT|INNER|OUTER|ON|INSERT|INTO|VALUES|UPDATE|SET|DELETE|CREATE|TABLE|ALTER|DROP|GROUP|ORDER|BY|HAVING|LIMIT|AS|AND|OR|NOT|NULL|DISTINCT|PRIMARY|KEY)\\b", RegexOption.IGNORE_CASE)

private fun buildSyntaxHighlightedLine(
    line: String,
    ext: String,
    searchQuery: String
): AnnotatedString = buildAnnotatedString {
    val defaultColor = Color(0xFFE6EDF3)
    append(line)
    addStyle(SpanStyle(color = defaultColor), 0, line.length)

    val trimmed = line.trimStart()
    when {
        trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("<!--") ||
            (ext == "sql" && trimmed.startsWith("--")) -> {
            addStyle(SpanStyle(color = Color(0xFF7D8590)), 0, line.length)
        }
        ext in setOf("xml", "html", "htm", "xhtml", "svg", "xaml", "plist", "pom", "csproj") -> {
            Regex("</?[A-Za-z0-9:_-]+|/?>").findAll(line).forEach { match ->
                addStyle(SpanStyle(color = Color(0xFF7EE787)), match.range.first, match.range.last + 1)
            }
            Regex("\"[^\"]*\"").findAll(line).forEach { match ->
                addStyle(SpanStyle(color = Color(0xFFA5D6FF)), match.range.first, match.range.last + 1)
            }
        }
        ext in setOf("json", "ipynb", "jsonl", "ndjson", "yaml", "yml", "toml", "ini", "conf", "properties", "env") -> {
            Regex("(?:^|\\s)([A-Za-z0-9_.-]+)\\s*[:=]").findAll(line).forEach { match ->
                addStyle(SpanStyle(color = Color(0xFF79C0FF)), match.range.first, match.range.last + 1)
            }
            Regex("\"([^\"]+)\"\\s*:").findAll(line).forEach { match ->
                addStyle(SpanStyle(color = Color(0xFF79C0FF)), match.range.first, match.range.last + 1)
            }
            Regex(":\\s*\"[^\"]*\"").findAll(line).forEach { match ->
                addStyle(SpanStyle(color = Color(0xFFA5D6FF)), match.range.first + 1, match.range.last + 1)
            }
        }
        ext in setOf("py", "pyw") -> {
            PY_KEYWORDS_REGEX.findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFFF7B72), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
            }
            Regex("@[A-Za-z0-9_.]+").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFD2A8FF)), m.range.first, m.range.last + 1)
            }
            Regex("(\"[^\"]*\"|'[^']*')").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFA5D6FF)), m.range.first, m.range.last + 1)
            }
            Regex("\\b\\d+(?:\\.\\d+)?\\b").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFF79C0FF)), m.range.first, m.range.last + 1)
            }
        }
        ext == "sql" -> {
            SQL_KEYWORDS_REGEX.findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFFF7B72), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
            }
            Regex("'[^']*'").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFA5D6FF)), m.range.first, m.range.last + 1)
            }
        }
        ext in setOf("kt", "kts", "java", "js", "mjs", "cjs", "ts", "tsx", "jsx", "c", "h", "cc", "cpp", "hpp", "cs", "go", "rs", "swift", "php", "rb", "dart", "gradle") -> {
            CODE_KEYWORDS_REGEX.findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFFF7B72), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
            }
            Regex("@[A-Za-z0-9_]+").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFD2A8FF)), m.range.first, m.range.last + 1)
            }
            Regex("(\"[^\"]*\"|'[^']*')").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFFA5D6FF)), m.range.first, m.range.last + 1)
            }
            Regex("\\b\\d+(?:\\.\\d+)?\\b").findAll(line).forEach { m ->
                addStyle(SpanStyle(color = Color(0xFF79C0FF)), m.range.first, m.range.last + 1)
            }
        }
    }

    if (searchQuery.isNotBlank()) {
        var idx = line.indexOf(searchQuery, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                SpanStyle(
                    color = Color.Black,
                    background = Color(0xFFFDD663),
                    fontWeight = FontWeight.Bold
                ),
                idx,
                idx + searchQuery.length
            )
            idx = line.indexOf(searchQuery, idx + searchQuery.length, ignoreCase = true)
        }
    }
}

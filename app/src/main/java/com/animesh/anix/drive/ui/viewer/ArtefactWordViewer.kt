package com.animesh.anix.drive.ui.viewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertPageBreak
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chethan616.clearpdf.core.DocumentInfo
import com.chethan616.clearpdf.core.OutlineEntry
import com.chethan616.clearpdf.core.SearchHit
import com.chethan616.clearpdf.core.WordCaret
import com.chethan616.clearpdf.core.WordObjectInfo
import com.chethan616.clearpdf.core.WordParagraph
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.engine.ArtefactEngineManager
import com.animesh.anix.drive.engine.artefactUserMessage
import com.animesh.anix.drive.engine.isNeedsPasswordError
import com.animesh.anix.drive.engine.isWrongPasswordError
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class WordRibbonTab(val title: String) {
    HOME("Home"),
    INSERT("Insert"),
    REVIEW("Review"),
    VIEW("View")
}

private val WORD_TEXT_COLORS = listOf(
    "auto" to Color(0xFF1F2328),
    "#000000" to Color(0xFF000000),
    "#374151" to Color(0xFF374151),
    "#6B7280" to Color(0xFF6B7280),
    "#9CA3AF" to Color(0xFF9CA3AF),
    "#FFFFFF" to Color(0xFFFFFFFF),

    "#B91C1C" to Color(0xFFB91C1C),
    "#DC2626" to Color(0xFFDC2626),
    "#EA580C" to Color(0xFFEA580C),
    "#D97706" to Color(0xFFD97706),
    "#CA8A04" to Color(0xFFCA8A04),
    "#65A30D" to Color(0xFF65A30D),

    "#107C41" to Color(0xFF107C41),
    "#059669" to Color(0xFF059669),
    "#0D9488" to Color(0xFF0D9488),
    "#0284C7" to Color(0xFF0284C7),
    "#185ABD" to Color(0xFF185ABD),
    "#4F46E5" to Color(0xFF4F46E5),

    "#7C3AED" to Color(0xFF7C3AED),
    "#9333EA" to Color(0xFF9333EA),
    "#C026D3" to Color(0xFFC026D3),
    "#DB2777" to Color(0xFFDB2777),
    "#E11D48" to Color(0xFFE11D48),
    "#78350F" to Color(0xFF78350F)
)

private val WORD_HIGHLIGHTS = listOf(
    "none" to Color.Transparent,
    "#FFF59D" to Color(0xFFFFF59D),
    "#FDE047" to Color(0xFFFDE047),
    "#FED7AA" to Color(0xFFFED7AA),
    "#FECACA" to Color(0xFFFECACA),
    "#A5D6A7" to Color(0xFFA5D6A7),
    "#86EFAC" to Color(0xFF86EFAC),
    "#99F6E4" to Color(0xFF99F6E4),
    "#90CAF9" to Color(0xFF90CAF9),
    "#C7D2FE" to Color(0xFFC7D2FE),
    "#E9D5FF" to Color(0xFFE9D5FF),
    "#F48FB1" to Color(0xFFF48FB1)
)

/**
 * Full-featured Word viewer/editor powered by Artefact's WordCraft engine.
 * Features theme-synced chrome, inline live caret editing, embedded picture insertion
 * and image format tools, collapsible Home/Insert/Review/View ribbon, Night Paper reading
 * mode, outline navigation, search, and multi-format export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtefactWordViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.DOC,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isSystemDark = isSystemInDarkTheme()
    val appThemeMode by ThemeManager.themeMode.collectAsState()
    val appAppearance by ThemeManager.appearanceMode.collectAsState()
    val isAmoledBlack by ThemeManager.isAmoledBlack.collectAsState()
    val appIsDark = appThemeMode.isDarkMode(isSystemDark, appAppearance)
    val themePrimary = MaterialTheme.colorScheme.primary
    var themeOverrideDark by remember(source) { mutableStateOf<Boolean?>(null) }
    val isDark = themeOverrideDark ?: appIsDark
    val useAmoled = isDark && isAmoledBlack
    var nightPaperInvert by remember(source) { mutableStateOf(false) }

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var docInfo by remember(source) { mutableStateOf<DocumentInfo?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var passwordPromptVisible by remember(source) { mutableStateOf(false) }
    var passwordInput by remember(source) { mutableStateOf("") }
    var passwordError by remember(source) { mutableStateOf<String?>(null) }

    var isEditMode by remember(source) { mutableStateOf(false) }
    var showRibbon by remember(source) { mutableStateOf(false) }
    var activeRibbonTab by remember(source) { mutableStateOf(WordRibbonTab.HOME) }
    var showFontColorMenu by remember { mutableStateOf(false) }
    var showHighlightMenu by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkUrlInput by remember { mutableStateOf("") }
    var linkTextInput by remember { mutableStateOf("") }

    var zoomScale by remember(source) { mutableFloatStateOf(1f) }
    var zoomPercent by remember(source) { mutableIntStateOf(100) }

    var showSearchBar by remember(source) { mutableStateOf(false) }
    var searchQuery by remember(source) { mutableStateOf("") }
    var searchHits by remember(source) { mutableStateOf<List<SearchHit>>(emptyList()) }
    var activeHitIndex by remember(source) { mutableIntStateOf(0) }

    var showOutlineSheet by remember { mutableStateOf(false) }
    var outlineEntries by remember(source) { mutableStateOf<List<OutlineEntry>>(emptyList()) }

    var showExportMenu by remember { mutableStateOf(false) }
    var exportFormatsList by remember(source) { mutableStateOf(listOf("docx", "pdf", "odt", "rtf", "html", "md", "txt")) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    // Live inline caret, serialized typing queue & object selection state
    val sentinel = "\u200B"
    var liveCaret by remember(source) { mutableStateOf<WordCaret?>(null) }
    var inlineImeField by remember(source) {
        mutableStateOf(TextFieldValue(sentinel, TextRange(1)))
    }
    val inlineFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }
    val commandQueue = remember(source) { Channel<Pair<String, Map<String, Any?>>>(Channel.UNLIMITED) }
    var selectedObject by remember(source) { mutableStateOf<WordObjectInfo?>(null) }
    var caretBlink by remember { mutableStateOf(true) }

    // Optional expanded full-paragraph editor
    var selectedParagraph by remember(source) { mutableStateOf<SelectedWordParagraph?>(null) }
    var paragraphDraftText by remember { mutableStateOf("") }
    var isApplyingEdit by remember { mutableStateOf(false) }

    val pageBitmaps = remember(source) { mutableStateMapOf<Pair<Int, ULong>, Bitmap>() }

    LaunchedEffect(liveCaret != null, isEditMode) {
        while (liveCaret != null && isEditMode) {
            caretBlink = !caretBlink
            delay(520)
        }
        caretBlink = true
    }

    val nightPaperFilter = remember(nightPaperInvert) {
        if (!nightPaperInvert) null else {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.9f, 0f, 0f, 0f, 240f,
                        0f, -0.9f, 0f, 0f, 240f,
                        0f, 0f, -0.88f, 0f, 242f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    suspend fun openDoc(file: File, pwd: String?) {
        isLoading = true
        loadError = null
        passwordError = null
        val oldId = docInfo?.id
        if (oldId != null) {
            ArtefactEngineManager.closeDocument(oldId)
            docInfo = null
        }
        val opened = runCatching { ArtefactEngineManager.openDocument(file.absolutePath, pwd) }
        isLoading = false
        if (opened.isSuccess) {
            val info = opened.getOrThrow()
            docInfo = info
            passwordPromptVisible = false
            pageBitmaps.clear()
            exportFormatsList = runCatching { ArtefactEngineManager.exportFormats(info.id) }
                .getOrDefault(exportFormatsList)
            outlineEntries = runCatching {
                ArtefactEngineManager.command { outline(info.id) }
            }.getOrDefault(emptyList())
        } else {
            val err = opened.exceptionOrNull()
            if (err != null && (err.isNeedsPasswordError() || err.isWrongPasswordError())) {
                passwordPromptVisible = true
                passwordError = if (err.isWrongPasswordError()) "Incorrect password" else null
            } else {
                loadError = err?.artefactUserMessage() ?: "Unable to open Word document."
            }
        }
    }

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileResult = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileResult.isFailure) {
            isLoading = false
            loadError = fileResult.exceptionOrNull()?.localizedMessage ?: "Failed to load document."
            return@LaunchedEffect
        }
        val file = fileResult.getOrThrow()
        cachedFile = file
        openDoc(file, null)
    }

    DisposableEffect(docInfo?.id) {
        val openedId = docInfo?.id
        onDispose {
            if (openedId != null) {
                scope.launch { ArtefactEngineManager.closeDocument(openedId) }
            }
            pageBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(searchQuery, docInfo?.id, docInfo?.generation) {
        val info = docInfo ?: return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchHits = emptyList()
            activeHitIndex = 0
            return@LaunchedEffect
        }
        val hits = runCatching {
            ArtefactEngineManager.command {
                buildList {
                    for (p in info.pages.indices) {
                        addAll(findInPage(info.id, p.toUInt(), q, caseSensitive = false, wholeWords = false))
                    }
                }
            }
        }.getOrDefault(emptyList())
        searchHits = hits
        activeHitIndex = 0
        hits.firstOrNull()?.let { first ->
            listState.animateScrollToItem(first.range.page.toInt().coerceIn(0, (info.pages.size - 1).coerceAtLeast(0)))
        }
    }

    fun updateZoom(targetPercent: Int) {
        val clamped = targetPercent.coerceIn(60, 260)
        zoomPercent = clamped
        zoomScale = clamped / 100f
    }

    fun refreshDocumentState() {
        val info = docInfo ?: return
        scope.launch {
            val updated = runCatching { ArtefactEngineManager.documentInfo(info.id) }.getOrNull()
            if (updated != null) {
                docInfo = updated
                liveCaret = runCatching { ArtefactEngineManager.command { wordCaret(updated.id) } }.getOrNull()
                outlineEntries = runCatching {
                    ArtefactEngineManager.command { outline(updated.id) }
                }.getOrDefault(outlineEntries)
            }
        }
    }

    fun runWordCommand(cmd: String, params: Map<String, Any?> = emptyMap(), reloadCaret: Boolean = true) {
        commandQueue.trySend(cmd to params)
    }

    LaunchedEffect(docInfo?.id) {
        for ((cmd, params) in commandQueue) {
            val info = docInfo ?: continue
            val res = runCatching {
                val jsonArgs = ArtefactEngineManager.toJson(params).toString()
                val rawOut = ArtefactEngineManager.command { wordCommand(info.id, cmd, jsonArgs) }
                if (cmd == "edit.cut" || cmd == "edit.copy") {
                    val copiedText = runCatching { JSONObject(rawOut).optString("text") }.getOrDefault("")
                    if (copiedText.isNotEmpty()) {
                        clipboardManager?.setPrimaryClip(ClipData.newPlainText("Word text", copiedText))
                    }
                }
                val updated = ArtefactEngineManager.documentInfo(info.id)
                docInfo = updated
                liveCaret = runCatching { ArtefactEngineManager.command { wordCaret(updated.id) } }.getOrNull()
                if (cmd == "edit.delete") {
                    selectedObject = null
                }
            }
            if (res.isFailure) {
                Toast.makeText(
                    context,
                    res.exceptionOrNull()?.artefactUserMessage() ?: "Action failed.",
                    Toast.LENGTH_SHORT
                ).show()
            } else if (!cmd.startsWith("text.") && !cmd.startsWith("caret.") && !cmd.startsWith("select.")) {
                outlineEntries = runCatching {
                    ArtefactEngineManager.command { outline(info.id) }
                }.getOrDefault(outlineEntries)
            }
        }
    }

    // Photo Picker for Insert -> Picture directly into Word document
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val info = docInfo ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val tempFile = withContext(Dispatchers.IO) {
                runCatching {
                    val out = File(context.cacheDir, "word_img_${System.currentTimeMillis()}.png")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    out.takeIf { it.exists() && it.length() > 0L }
                }.getOrNull()
            }
            if (tempFile != null) {
                isEditMode = true
                runWordCommand("insert.picture", mapOf("path" to tempFile.absolutePath))
            } else {
                Toast.makeText(context, "Could not read selected image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun triggerSaveOrExport(targetFormat: String) {
        val info = docInfo ?: return
        if (isExporting) return
        isExporting = true
        scope.launch {
            val fmt = targetFormat.lowercase(Locale.ROOT)
            val base = source.displayName.substringBeforeLast('.').ifBlank { "document" }
            val outFile = ViewerSourceLoader.createCacheOutputFile(context, base, fmt)
            val sameExt = fmt.equals(source.extension, ignoreCase = true)
            val res = runCatching {
                if (sameExt && fmt == "docx") {
                    ArtefactEngineManager.saveOffice(info.id, outFile)
                } else {
                    ArtefactEngineManager.exportOffice(info.id, fmt, outFile)
                }
                ArtefactEngineManager.documentInfo(info.id)
            }
            isExporting = false
            if (res.isSuccess) {
                docInfo = res.getOrThrow()
                val mime = when (fmt) {
                    "pdf" -> DriveWorkspaceExport.EXPORT_MIME_PDF
                    "docx" -> DriveWorkspaceExport.EXPORT_MIME_DOCX
                    "odt" -> "application/vnd.oasis.opendocument.text"
                    "rtf" -> "application/rtf"
                    "html" -> "text/html"
                    "md" -> "text/markdown"
                    "txt" -> "text/plain"
                    else -> "application/octet-stream"
                }
                pendingSavePayload = PendingSavePayload(
                    editedFile = outFile,
                    suggestedFileName = "$base.$fmt",
                    mimeType = mime,
                    isFormatConversion = !sameExt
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

    BackHandler(enabled = selectedParagraph != null || selectedObject != null || showRibbon || isEditMode) {
        when {
            selectedParagraph != null -> selectedParagraph = null
            selectedObject != null -> selectedObject = null
            showRibbon -> showRibbon = false
            isEditMode -> {
                isEditMode = false
                liveCaret = null
            }
        }
    }

    val activeInfo = docInfo
    val canUndo = activeInfo?.undo != null
    val canRedo = activeInfo?.redo != null
    val isDirty = activeInfo?.dirty == true
    val editableDoc = activeInfo?.readOnlyReason == null
    val currentVisiblePageIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }

    val headerWordColor = when {
        useAmoled -> lerp(themePrimary, Color.Black, 0.42f)
        isDark -> lerp(themePrimary, Color.Black, 0.25f)
        else -> themePrimary
    }
    val workspaceBg = when {
        useAmoled -> Color(0xFF000000)
        isDark -> Color(0xFF101318)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val barBg = when {
        useAmoled -> Color(0xFF080A0D)
        isDark -> Color(0xFF171B22)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val barDivider = when {
        useAmoled -> Color(0xFF222730)
        isDark -> Color(0xFF2B323D)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val barText = if (isDark) Color(0xFFE8EAED) else MaterialTheme.colorScheme.onSurface
    val barMuted = if (isDark) Color(0xFF9AA0A6) else MaterialTheme.colorScheme.onSurfaceVariant
    val wordAccent = if (isDark) lerp(themePrimary, Color.White, 0.25f) else themePrimary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(workspaceBg)
            .imePadding()
            .testTag("doc_viewer_root")
    ) {
        // 1. Theme-Synced MS Word Mobile Top Bar
        Surface(
            color = headerWordColor,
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
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("doc_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close AniX Doc", tint = Color.White)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = "W",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = source.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val meta = activeInfo?.let {
                            val currentIdx = (currentVisiblePageIndex + 1).coerceIn(1, it.pages.size.coerceAtLeast(1))
                            "Page $currentIdx / ${it.pages.size} • ${source.extension.uppercase(Locale.ROOT)}" +
                                if (it.dirty) " • Unsaved" else ""
                        } ?: source.formattedSize
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDirty) Color(0xFFFFF59D) else Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (editableDoc && activeInfo != null) {
                        IconButton(
                            onClick = { runWordCommand("edit.undo") },
                            enabled = canUndo,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { runWordCommand("edit.redo") },
                            enabled = canRedo,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (activeInfo != null) {
                        Surface(
                            color = if (showRibbon) Color.White else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .clickable { showRibbon = !showRibbon }
                        ) {
                            Text(
                                text = "A✏",
                                color = if (showRibbon) headerWordColor else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (outlineEntries.isNotEmpty()) {
                        IconButton(onClick = { showOutlineSheet = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = "Outline", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }

                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.size(34.dp).testTag("doc_search_toggle")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Find", tint = Color.White, modifier = Modifier.size(19.dp))
                    }

                    IconButton(
                        onClick = {
                            val info = activeInfo ?: return@IconButton
                            val p = currentVisiblePageIndex.coerceIn(0, (info.pages.size - 1).coerceAtLeast(0))
                            scope.launch {
                                val bmp = runCatching {
                                    ArtefactEngineManager.renderPageBitmap(info.id, p, 2.0f)
                                }.getOrNull()
                                if (bmp != null) {
                                    DocumentPrintHelper.printBitmap(context, source.displayName, bmp)
                                }
                            }
                        },
                        enabled = activeInfo != null,
                        modifier = Modifier.size(34.dp).testTag("doc_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print", tint = Color.White, modifier = Modifier.size(19.dp))
                    }

                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            enabled = activeInfo != null && !isExporting,
                            modifier = Modifier.size(34.dp).testTag("doc_save_button")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = "Save / Export", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                        DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                            val primaryFmt = source.extension.lowercase(Locale.ROOT).takeIf {
                                it in setOf("docx", "odt", "rtf", "html", "md", "txt")
                            } ?: "docx"
                            DropdownMenuItem(
                                text = { Text("Save as ${primaryFmt.uppercase(Locale.ROOT)}") },
                                onClick = {
                                    showExportMenu = false
                                    triggerSaveOrExport(primaryFmt)
                                }
                            )
                            HorizontalDivider()
                            exportFormatsList.forEach { fmt ->
                                DropdownMenuItem(
                                    text = { Text("Export as ${fmt.uppercase(Locale.ROOT)}") },
                                    onClick = {
                                        showExportMenu = false
                                        triggerSaveOrExport(fmt)
                                    }
                                )
                            }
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
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) },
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
            }
        }

        // 2. Search Bar (collapsible)
        AnimatedVisibility(visible = showSearchBar && activeInfo != null) {
            Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Find in document...", fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = barText,
                                unfocusedTextColor = barText,
                                focusedBorderColor = wordAccent,
                                unfocusedBorderColor = barDivider
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("doc_search_field")
                        )
                        Text(
                            text = if (searchHits.isEmpty()) "0" else "${activeHitIndex + 1}/${searchHits.size}",
                            color = barMuted,
                            fontSize = 12.sp
                        )
                        IconButton(
                            enabled = searchHits.isNotEmpty(),
                            onClick = {
                                val info = activeInfo ?: return@IconButton
                                val prev = if (activeHitIndex <= 0) searchHits.lastIndex else activeHitIndex - 1
                                activeHitIndex = prev
                                scope.launch {
                                    listState.animateScrollToItem(
                                        searchHits[prev].range.page.toInt().coerceIn(0, (info.pages.size - 1).coerceAtLeast(0))
                                    )
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous hit", tint = barText)
                        }
                        IconButton(
                            enabled = searchHits.isNotEmpty(),
                            onClick = {
                                val info = activeInfo ?: return@IconButton
                                val next = (activeHitIndex + 1) % searchHits.size
                                activeHitIndex = next
                                scope.launch {
                                    listState.animateScrollToItem(
                                        searchHits[next].range.page.toInt().coerceIn(0, (info.pages.size - 1).coerceAtLeast(0))
                                    )
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next hit", tint = barText)
                        }
                    }
                    HorizontalDivider(color = barDivider)
                }
            }
        }

        // 3. Document Page Canvas with Live Caret & Picture Frame Overlays
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = wordAccent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Opening Word document...", color = barMuted)
                    }
                }
                loadError != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(loadError.orEmpty(), color = Color(0xFFD93025), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open with External App")
                        }
                    }
                }
                activeInfo != null -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var prevDist = 0f
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break
                                        if (pressed.size >= 2) {
                                            val p0 = pressed[0].position
                                            val p1 = pressed[1].position
                                            val dist = hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat()
                                            if (prevDist > 12f && dist > 12f) {
                                                val next = ((zoomPercent * (dist / prevDist)).roundToInt()).coerceIn(60, 260)
                                                updateZoom(next)
                                            }
                                            prevDist = dist
                                            pressed.forEach { it.consume() }
                                        } else {
                                            prevDist = 0f
                                        }
                                    }
                                }
                            }
                    ) {
                        items(activeInfo.pages.size, key = { it }) { pageIdx ->
                            val pageMeta = activeInfo.pages[pageIdx]
                            val aspect = (pageMeta.width / pageMeta.height.coerceAtLeast(1f)).coerceIn(0.4f, 2.5f)
                            val key = pageIdx to activeInfo.generation
                            var bmp by remember(key) { mutableStateOf(pageBitmaps[key]) }

                            LaunchedEffect(key, zoomScale) {
                                val targetScale = (1.7f * zoomScale).coerceIn(1.0f, 3.2f)
                                val rendered = runCatching {
                                    ArtefactEngineManager.renderPageBitmap(activeInfo.id, pageIdx, targetScale)
                                }.getOrNull()
                                if (rendered != null) {
                                    pageBitmaps[key] = rendered
                                    bmp = rendered
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspect)
                                    .shadow(if (isDark) 2.dp else 6.dp, RoundedCornerShape(6.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (nightPaperInvert) Color(0xFF181B20) else Color.White)
                                    .border(
                                        width = if (isEditMode) 1.5.dp else 0.5.dp,
                                        color = if (isEditMode) wordAccent.copy(alpha = 0.55f) else barDivider,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .pointerInput(isEditMode, editableDoc, activeInfo.id, pageIdx) {
                                        fun handlePageTap(offset: Offset, enterEdit: Boolean) {
                                            if (!editableDoc || size.width <= 0 || size.height <= 0) return
                                            val ptX = (offset.x / size.width.toFloat()) * pageMeta.width
                                            val ptY = (offset.y / size.height.toFloat()) * pageMeta.height
                                            scope.launch {
                                                // 1. Check embedded picture / object first
                                                val objHit = runCatching {
                                                    ArtefactEngineManager.command {
                                                        wordObjectAt(activeInfo.id, pageIdx.toUInt(), ptX, ptY)
                                                    }
                                                }.getOrNull()
                                                if (objHit != null) {
                                                    if (enterEdit) isEditMode = true
                                                    selectedObject = objHit
                                                    liveCaret = null
                                                    return@launch
                                                }
                                                selectedObject = null

                                                // 2. Place live MS Word cursor directly on page (or select word on double-tap/long-press)
                                                if (isEditMode || enterEdit) {
                                                    isEditMode = true
                                                    val args = """{"page":$pageIdx,"x":$ptX,"y":$ptY}"""
                                                    runCatching {
                                                        ArtefactEngineManager.command { wordCommand(activeInfo.id, "caret.set", args) }
                                                        if (enterEdit) {
                                                            ArtefactEngineManager.command { wordCommand(activeInfo.id, "select.word", "{}") }
                                                        }
                                                    }
                                                    liveCaret = runCatching {
                                                        ArtefactEngineManager.command { wordCaret(activeInfo.id) }
                                                    }.getOrNull()
                                                    inlineImeField = TextFieldValue(sentinel, TextRange(1))
                                                    runCatching {
                                                        inlineFocusRequester.requestFocus()
                                                        keyboardController?.show()
                                                    }
                                                }
                                            }
                                        }

                                        detectTapGestures(
                                            onTap = { offset -> handlePageTap(offset, enterEdit = false) },
                                            onDoubleTap = { offset -> handlePageTap(offset, enterEdit = true) },
                                            onLongPress = { offset -> handlePageTap(offset, enterEdit = true) }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val activeBmp = bmp
                                if (activeBmp != null && !activeBmp.isRecycled) {
                                    Image(
                                        bitmap = activeBmp.asImageBitmap(),
                                        contentDescription = "Page ${pageIdx + 1}",
                                        contentScale = ContentScale.FillBounds,
                                        colorFilter = nightPaperFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = wordAccent)
                                }

                                // Live MS Word selection highlight + caret + selected object overlay
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val sx = size.width / pageMeta.width.coerceAtLeast(1f)
                                    val sy = size.height / pageMeta.height.coerceAtLeast(1f)

                                    liveCaret?.let { c ->
                                        val rects = c.selection
                                        var idx = 0
                                        while (idx + 4 < rects.size) {
                                            if (rects[idx].toInt() == pageIdx) {
                                                val l = rects[idx + 1] * sx
                                                val t = rects[idx + 2] * sy
                                                val w = ((rects[idx + 3] - rects[idx + 1]) * sx).coerceAtLeast(4f)
                                                val h = ((rects[idx + 4] - rects[idx + 2]) * sy).coerceAtLeast(12f)
                                                drawRect(wordAccent.copy(alpha = 0.24f), Offset(l, t), Size(w, h))
                                            }
                                            idx += 5
                                        }
                                    }

                                    selectedObject?.takeIf { it.page.toInt() == pageIdx }?.let { obj ->
                                        val l = obj.x0 * sx
                                        val t = obj.y0 * sy
                                        val w = ((obj.x1 - obj.x0) * sx).coerceAtLeast(24f)
                                        val h = ((obj.y1 - obj.y0) * sy).coerceAtLeast(24f)
                                        drawRect(wordAccent.copy(alpha = 0.14f), Offset(l, t), Size(w, h))
                                        drawRect(
                                            color = wordAccent,
                                            topLeft = Offset(l, t),
                                            size = Size(w, h),
                                            style = Stroke(
                                                width = 3f,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                                            )
                                        )
                                        listOf(
                                            Offset(l, t),
                                            Offset(l + w, t),
                                            Offset(l, t + h),
                                            Offset(l + w, t + h)
                                        ).forEach { corner ->
                                            drawCircle(Color.White, 8f, corner)
                                            drawCircle(wordAccent, 8f, corner, style = Stroke(width = 3f))
                                        }
                                    }

                                    liveCaret?.takeIf { isEditMode && it.page.toInt() == pageIdx && caretBlink && it.selection.isEmpty() }?.let { c ->
                                        val cx = c.x * sx
                                        val cy = c.top * sy
                                        val ch = (c.height * sy).coerceAtLeast(16f)
                                        drawLine(
                                            color = wordAccent,
                                            start = Offset(cx, cy),
                                            end = Offset(cx, cy + ch),
                                            strokeWidth = 3f
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Edit-mode status badge
                    if (isEditMode && liveCaret == null && selectedObject == null) {
                        Surface(
                            color = headerWordColor,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                text = "Tap anywhere on text to type inline, or tap an image to resize/edit",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Floating MS Word Mobile Action Pill
                    if (liveCaret == null && selectedObject == null) {
                        Surface(
                            color = if (isDark) Color(0xFF1F242D).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, barDivider),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (editableDoc) {
                                    Surface(
                                        color = if (isEditMode) headerWordColor else themePrimary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .clickable {
                                                isEditMode = !isEditMode
                                                if (!isEditMode) {
                                                    liveCaret = null
                                                    selectedObject = null
                                                }
                                            }
                                            .testTag("doc_edit_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isEditMode) Icons.Default.Visibility else Icons.Default.Edit,
                                                contentDescription = null,
                                                tint = if (isEditMode) Color.White else wordAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (isEditMode) "Done" else "Edit",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isEditMode) Color.White else wordAccent
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { showRibbon = !showRibbon },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showRibbon) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Toggle Word ribbon",
                                        tint = barText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Contextual Inline Typing Bar OR Picture Format Bar (no modal popups!)
        if (editableDoc && activeInfo != null) {
            selectedObject?.let { obj ->
                Surface(
                    color = barBg,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        HorizontalDivider(color = barDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = headerWordColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${obj.kind.replaceFirstChar { it.uppercase() }} (${obj.widthPt.roundToInt()}×${obj.heightPt.roundToInt()}pt)",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            WordRibbonTextTool("Size -15%", isDark) { runWordCommand("picture.size", mapOf("scale" to 85f)) }
                            WordRibbonTextTool("Size +15%", isDark) { runWordCommand("picture.size", mapOf("scale" to 115f)) }
                            WordRibbonTextTool("Original", isDark) { runWordCommand("picture.size", mapOf("original" to true)) }
                            WordRibbonPill("Rotate 90°", Icons.Default.RotateRight, isDark, wordAccent) {
                                runWordCommand("arrange.rotation", mapOf("angle" to 90))
                            }
                            WordRibbonTextTool("Reset Pic", isDark) { runWordCommand("picture.reset") }
                            Surface(
                                color = Color(0xFFC53929).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { runWordCommand("edit.delete") }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete image", tint = Color(0xFFC53929), modifier = Modifier.size(15.dp))
                                    Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC53929))
                                }
                            }
                            IconButton(onClick = { selectedObject = null }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close picture tools", tint = barMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } ?: if (isEditMode && liveCaret != null) {
                val hasSelection = liveCaret?.selection?.isNotEmpty() == true
                Surface(
                    color = barBg,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        HorizontalDivider(color = barDivider)
                        // Row 1: Real-time keystroke IME box + Cut/Copy/Paste + Backspace/Enter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 36.dp)
                                    .background(if (isDark) Color(0xFF101318) else Color.White, RoundedCornerShape(8.dp))
                                    .border(1.dp, wordAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("Type live on page…", color = barMuted, fontSize = 12.sp, maxLines = 1)
                                BasicTextField(
                                    value = inlineImeField,
                                    onValueChange = { next ->
                                        val raw = next.text
                                        when {
                                            raw.isEmpty() -> {
                                                inlineImeField = TextFieldValue(sentinel, TextRange(1))
                                                runWordCommand("text.backspace")
                                            }
                                            raw == sentinel -> {
                                                inlineImeField = TextFieldValue(sentinel, TextRange(1))
                                            }
                                            else -> {
                                                val typed = raw.replace(sentinel, "")
                                                inlineImeField = TextFieldValue(sentinel, TextRange(1))
                                                if (typed.isNotEmpty()) {
                                                    val parts = typed.split('\n')
                                                    parts.forEachIndexed { idx, seg ->
                                                        if (seg.isNotEmpty()) {
                                                            runWordCommand("text.insert", mapOf("text" to seg))
                                                        }
                                                        if (idx < parts.lastIndex) {
                                                            runWordCommand("text.newParagraph")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.Transparent, fontSize = 13.sp),
                                    cursorBrush = SolidColor(Color.Transparent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                                    keyboardActions = KeyboardActions(onAny = {
                                        runWordCommand("text.newParagraph")
                                    }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(inlineFocusRequester)
                                        .testTag("doc_live_ime_field")
                                )
                            }
                            IconButton(
                                enabled = hasSelection,
                                onClick = { runWordCommand("edit.cut") },
                                modifier = Modifier.size(32.dp).testTag("doc_edit_cut_btn")
                            ) {
                                Icon(Icons.Default.ContentCut, contentDescription = "Cut", tint = if (hasSelection) Color(0xFFC53929) else barMuted, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                enabled = hasSelection,
                                onClick = { runWordCommand("edit.copy") },
                                modifier = Modifier.size(32.dp).testTag("doc_edit_copy_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = if (hasSelection) wordAccent else barMuted, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = {
                                    val clip = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (!clip.isNullOrEmpty()) {
                                        runWordCommand("edit.paste", mapOf("text" to clip))
                                    } else {
                                        runWordCommand("edit.paste")
                                    }
                                },
                                modifier = Modifier.size(32.dp).testTag("doc_edit_paste_btn")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = barText, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { runWordCommand("text.backspace") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = barText, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { runWordCommand("text.newParagraph") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "New paragraph", tint = barText, modifier = Modifier.size(17.dp))
                            }
                        }

                        // Row 2: MS Word selection & cursor movement strip (Select Word / Extend / Delete / Para)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            WordRibbonTextTool("◀", isDark) { runWordCommand("caret.left") }
                            WordRibbonTextTool("▶", isDark) { runWordCommand("caret.right") }
                            WordRibbonTextTool("◀ Sel", isDark) { runWordCommand("caret.left", mapOf("extend" to true)) }
                            WordRibbonTextTool("Sel ▶", isDark) { runWordCommand("caret.right", mapOf("extend" to true)) }
                            WordRibbonTextTool("Word", isDark) { runWordCommand("select.word") }
                            WordRibbonTextTool("Select All", isDark) { runWordCommand("select.all") }
                            WordRibbonTextTool("Del", isDark) { runWordCommand("text.delete") }
                            Surface(
                                color = wordAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable {
                                    val caret = liveCaret ?: return@clickable
                                    scope.launch {
                                        val para = runCatching {
                                            ArtefactEngineManager.command {
                                                wordParagraphAt(activeInfo.id, caret.page, caret.x, caret.top + caret.height * 0.5f)
                                            }
                                        }.getOrNull()
                                        if (para != null) {
                                            selectedParagraph = SelectedWordParagraph(caret.page.toInt(), para)
                                            paragraphDraftText = para.text
                                        }
                                    }
                                }
                            ) {
                                Text("Para…", color = wordAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            } else Unit
        }

        // 5. Bottom Word Status Bar + Collapsible 4-Tab MS Word Mobile Ribbon
        if (activeInfo != null) {
            Surface(
                color = barBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = barDivider)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val currentPage = (currentVisiblePageIndex + 1).coerceIn(1, activeInfo.pages.size.coerceAtLeast(1))
                        Text(
                            text = "Page $currentPage of ${activeInfo.pages.size}" +
                                if (editableDoc) " • Tap text or image to edit" else " • Read-only",
                            style = MaterialTheme.typography.labelSmall,
                            color = barMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = { updateZoom(zoomPercent - 20) }, modifier = Modifier.size(28.dp).testTag("doc_zoom_out_button")) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = barText, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "$zoomPercent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = barText,
                                modifier = Modifier
                                    .clickable { updateZoom(100) }
                                    .padding(horizontal = 4.dp)
                                    .testTag("doc_zoom_fit_button")
                            )
                            IconButton(onClick = { updateZoom(zoomPercent + 20) }, modifier = Modifier.size(28.dp).testTag("doc_zoom_in_button")) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = barText, modifier = Modifier.size(16.dp))
                            }

                            Surface(
                                color = if (showRibbon) wordAccent.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { showRibbon = !showRibbon }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = activeRibbonTab.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (showRibbon) wordAccent else barMuted
                                    )
                                    Icon(
                                        imageVector = if (showRibbon) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Word ribbon toggle",
                                        tint = if (showRibbon) wordAccent else barMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible MS Word Mobile Ribbon Drawer
                    AnimatedVisibility(visible = showRibbon) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = barDivider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                WordRibbonTab.entries.forEach { tab ->
                                    val selected = tab == activeRibbonTab
                                    Surface(
                                        color = if (selected) headerWordColor else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.clickable { activeRibbonTab = tab }
                                    ) {
                                        Text(
                                            text = tab.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else barMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = barDivider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when (activeRibbonTab) {
                                    WordRibbonTab.HOME -> {
                                        WordRibbonIconTool(Icons.Default.FormatBold, "Bold", isDark) { runWordCommand("format.bold") }
                                        WordRibbonIconTool(Icons.Default.FormatItalic, "Italic", isDark) { runWordCommand("format.italic") }
                                        WordRibbonIconTool(Icons.Default.FormatUnderlined, "Underline", isDark) { runWordCommand("format.underline") }
                                        WordRibbonIconTool(Icons.Default.FormatStrikethrough, "Strike", isDark) { runWordCommand("format.strikethrough") }
                                        WordRibbonTextTool("A+", isDark) { runWordCommand("format.growFont") }
                                        WordRibbonTextTool("A-", isDark) { runWordCommand("format.shrinkFont") }

                                        Box {
                                            WordRibbonIconTool(Icons.Default.FormatColorText, "Font Color", isDark) {
                                                showFontColorMenu = true
                                            }
                                            DropdownMenu(expanded = showFontColorMenu, onDismissRequest = { showFontColorMenu = false }) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    WORD_TEXT_COLORS.chunked(6).forEach { rowColors ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            rowColors.forEach { (hex, c) ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(26.dp)
                                                                        .background(c, CircleShape)
                                                                        .border(1.dp, Color.Gray, CircleShape)
                                                                        .clickable {
                                                                            showFontColorMenu = false
                                                                            runWordCommand("format.color", mapOf("color" to hex))
                                                                        },
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    if (hex == "auto") {
                                                                        Text("A", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Box {
                                            WordRibbonTextTool("Highlight", isDark) { showHighlightMenu = true }
                                            DropdownMenu(expanded = showHighlightMenu, onDismissRequest = { showHighlightMenu = false }) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    WORD_HIGHLIGHTS.chunked(6).forEach { rowHi ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            rowHi.forEach { (hex, c) ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(26.dp)
                                                                        .background(if (hex == "none") Color.White else c, CircleShape)
                                                                        .border(1.dp, Color.Gray, CircleShape)
                                                                        .clickable {
                                                                            showHighlightMenu = false
                                                                            runWordCommand("format.highlight", mapOf("color" to hex))
                                                                        },
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    if (hex == "none") Text("∅", fontSize = 11.sp, color = Color.Gray)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        WordRibbonTextTool("H1", isDark) { runWordCommand("para.heading1") }
                                        WordRibbonTextTool("H2", isDark) { runWordCommand("para.heading2") }
                                        WordRibbonTextTool("H3", isDark) { runWordCommand("para.heading3") }
                                        WordRibbonTextTool("Normal", isDark) { runWordCommand("para.normal") }
                                        WordRibbonIconTool(Icons.AutoMirrored.Filled.FormatListBulleted, "Bullets", isDark) { runWordCommand("para.bullets") }
                                        WordRibbonIconTool(Icons.Default.FormatListNumbered, "Numbering", isDark) { runWordCommand("para.numbering") }
                                        WordRibbonIconTool(Icons.AutoMirrored.Filled.FormatIndentIncrease, "Indent", isDark) { runWordCommand("para.indent") }
                                        WordRibbonIconTool(Icons.AutoMirrored.Filled.FormatIndentDecrease, "Outdent", isDark) { runWordCommand("para.outdent") }
                                        WordRibbonIconTool(Icons.AutoMirrored.Filled.FormatAlignLeft, "Align Left", isDark) { runWordCommand("para.alignLeft") }
                                        WordRibbonIconTool(Icons.Default.FormatAlignCenter, "Align Center", isDark) { runWordCommand("para.alignCenter") }
                                        WordRibbonIconTool(Icons.AutoMirrored.Filled.FormatAlignRight, "Align Right", isDark) { runWordCommand("para.alignRight") }
                                        WordRibbonIconTool(Icons.Default.FormatAlignJustify, "Justify", isDark) { runWordCommand("para.justify") }
                                        WordRibbonIconTool(Icons.Default.ClearAll, "Clear Formatting", isDark) { runWordCommand("format.clear") }
                                    }

                                    WordRibbonTab.INSERT -> {
                                        WordRibbonPill("Picture", Icons.Default.Image, isDark, wordAccent) {
                                            imagePickerLauncher.launch("image/*")
                                        }
                                        WordRibbonPill("New Para", Icons.Default.Add, isDark, wordAccent) { runWordCommand("text.newParagraph") }
                                        WordRibbonPill("Page Break", Icons.Default.InsertPageBreak, isDark, wordAccent) { runWordCommand("insert.pageBreak") }
                                        WordRibbonPill("Table 3×3", Icons.Default.GridOn, isDark, wordAccent) {
                                            runWordCommand("insert.table", mapOf("rows" to 3, "cols" to 3))
                                        }
                                        WordRibbonPill("Link", Icons.Default.Link, isDark, wordAccent) {
                                            linkUrlInput = "https://"
                                            linkTextInput = ""
                                            showLinkDialog = true
                                        }
                                    }

                                    WordRibbonTab.REVIEW -> {
                                        WordRibbonPill("Outline", Icons.AutoMirrored.Filled.ListAlt, isDark, wordAccent) {
                                            if (outlineEntries.isNotEmpty()) {
                                                showOutlineSheet = true
                                            } else {
                                                Toast.makeText(context, "No headings found in document", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        WordRibbonPill("Find Text", Icons.Default.Search, isDark, wordAccent) { showSearchBar = true }
                                        WordRibbonTextTool("Show Marks", isDark) { runWordCommand("view.marks") }
                                        WordRibbonTextTool("Comments", isDark) { runWordCommand("review.comments") }
                                    }

                                    WordRibbonTab.VIEW -> {
                                        WordRibbonIconTool(
                                            icon = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            label = if (isDark) "Light UI" else "Dark UI",
                                            isDark = isDark
                                        ) { themeOverrideDark = !isDark }
                                        if (themeOverrideDark != null) {
                                            WordRibbonTextTool("Auto Theme", isDark) { themeOverrideDark = null }
                                        }
                                        WordRibbonTextTool(
                                            text = if (nightPaperInvert) "Day Paper" else "Night Paper",
                                            isDark = isDark
                                        ) { nightPaperInvert = !nightPaperInvert }
                                        listOf(75, 100, 125, 150).forEach { pct ->
                                            WordRibbonTextTool("$pct%", isDark) { updateZoom(pct) }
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

    // Optional Full-Paragraph Batch Editor Sheet (opened via "Para…" chip)
    selectedParagraph?.let { sel ->
        ModalBottomSheet(
            onDismissRequest = { selectedParagraph = null },
            containerColor = if (isDark) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Edit Paragraph Block (Page ${sel.pageIndex + 1})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = wordAccent
                )
                OutlinedTextField(
                    value = paragraphDraftText,
                    onValueChange = { paragraphDraftText = it },
                    label = { Text("Paragraph text") },
                    minLines = 3,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = barText,
                        unfocusedTextColor = barText,
                        focusedBorderColor = wordAccent,
                        unfocusedBorderColor = barDivider
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runWordCommand("text.newParagraph")
                            selectedParagraph = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New Para Below")
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = headerWordColor),
                        onClick = {
                            runWordCommand("text.insert", mapOf("text" to paragraphDraftText))
                            selectedParagraph = null
                        },
                        enabled = !isApplyingEdit,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply", color = Color.White)
                    }
                }
            }
        }
    }

    // Insert Hyperlink Dialog
    if (showLinkDialog) {
        AnimatedStudioDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = if (isDark) Color(0xFF1A1F26) else Color.White,
            title = { Text("Insert Hyperlink", color = barText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = linkUrlInput,
                        onValueChange = { linkUrlInput = it },
                        label = { Text("URL") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = barText, unfocusedTextColor = barText),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkTextInput,
                        onValueChange = { linkTextInput = it },
                        label = { Text("Display text (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = barText, unfocusedTextColor = barText),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = headerWordColor),
                    onClick = {
                        showLinkDialog = false
                        val u = linkUrlInput.trim()
                        if (u.isNotEmpty()) {
                            val params = buildMap<String, Any?> {
                                put("url", u)
                                if (linkTextInput.isNotBlank()) put("text", linkTextInput.trim())
                            }
                            runWordCommand("insert.link", params)
                        }
                    }
                ) { Text("Insert", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = barMuted) }
            }
        )
    }

    // Outline Sheet
    if (showOutlineSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOutlineSheet = false },
            containerColor = if (isDark) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("Document Outline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = wordAccent)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(outlineEntries) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showOutlineSheet = false
                                    entry.page?.let { p ->
                                        scope.launch { listState.animateScrollToItem(p.toInt().coerceAtLeast(0)) }
                                    }
                                }
                                .padding(start = (entry.level.toInt().coerceIn(0, 4) * 14).dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.title,
                                color = barText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            entry.page?.let { p ->
                                Text(
                                    text = "p.${p + 1u}",
                                    color = wordAccent,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Password Dialog
    if (passwordPromptVisible) {
        AnimatedStudioDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF1A1F26),
            title = { Text("Password Required", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter password to open ${source.displayName}",
                        color = Color(0xFFB0BEC5),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = passwordError != null,
                        supportingText = passwordError?.let { msg -> { Text(msg, color = Color(0xFFF28B82)) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val file = cachedFile ?: return@TextButton
                        scope.launch { openDoc(file, passwordInput) }
                    }
                ) {
                    Text("Unlock", color = wordAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color(0xFFB0BEC5))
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
                if (action == SaveOutcomeAction.UPDATED_DRIVE ||
                    action == SaveOutcomeAction.UPDATED_DRIVE_AND_LOCAL ||
                    action == SaveOutcomeAction.OVERWROTE_LOCAL
                ) {
                    refreshDocumentState()
                }
            }
        )
    }
}

@Composable
private fun WordRibbonIconTool(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isDark) Color(0xFF232933) else Color(0xFFEDEFF2),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (isDark) Color.White else Color(0xFF1F2328), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun WordRibbonTextTool(
    text: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isDark) Color(0xFF232933) else Color(0xFFEDEFF2),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else Color(0xFF1F2328),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun WordRibbonPill(
    label: String,
    icon: ImageVector,
    isDark: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (isDark) Color(0xFF232933) else Color(0xFFEDEFF2),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color.White else Color(0xFF1F2328)
            )
        }
    }
}

private data class SelectedWordParagraph(
    val pageIndex: Int,
    val paragraph: WordParagraph
)

package com.animesh.anix.drive.ui.viewer

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.repository.DriveRepository
import com.mjrfusion.docxion.bridge.DocumentCapabilities
import com.mjrfusion.docxion.bridge.DocxionWebViewApi
import com.mjrfusion.docxion.bridge.PaginatedDocumentApi
import com.mjrfusion.docxion.bridge.SearchableDocumentApi
import com.mjrfusion.docxion.bridge.SelectableDocumentApi
import com.mjrfusion.docxion.bridge.Theme
import com.mjrfusion.docxion.callback.DocxionCallbacks
import com.mjrfusion.docxion.callback.PaginationCallbacks
import com.mjrfusion.docxion.callback.SelectionCallbacks
import com.mjrfusion.docxion.model.TextSelection
import com.mjrfusion.docxion.ui.compose.DocxionViewer
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val DOCXION_SUPPORTED_EXTENSIONS = setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx")

private val DOCXION_SUPPORTED_MIMES = setOf(
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.google-apps.document",
    "application/vnd.google-apps.spreadsheet",
    "application/vnd.google-apps.presentation"
)

fun isDocxionSupportedOfficeFile(source: ViewerDocumentSource): Boolean {
    val ext = source.extension.lowercase(Locale.ROOT)
    if (ext in DOCXION_SUPPORTED_EXTENSIONS) return true
    if (ext in setOf("csv", "tsv", "ods", "xlsm", "odt", "rtf", "odp")) return false
    val mime = source.effectiveMimeType.lowercase(Locale.ROOT)
    return mime in DOCXION_SUPPORTED_MIMES
}

@Composable
fun DocxionOfficeViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var isDownloadingSource by remember(source) { mutableStateOf(true) }
    var isDocumentRendering by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }

    var docxionApi by remember(source) { mutableStateOf<DocxionWebViewApi?>(null) }
    var pageFinished by remember(source) { mutableStateOf(false) }
    var hasOpenedFile by remember(source) { mutableStateOf(false) }
    var capabilities by remember(source) { mutableStateOf(DocumentCapabilities.None) }

    var currentPage by remember(source) { mutableIntStateOf(1) }
    var totalPages by remember(source) { mutableIntStateOf(0) }
    var zoomPercent by remember(source) { mutableIntStateOf(100) }
    var useDarkTheme by remember { mutableStateOf(false) }
    var hasTextSelection by remember(source) { mutableStateOf(false) }
    var isCapturingPrint by remember(source) { mutableStateOf(false) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchStatusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(source) {
        isDownloadingSource = true
        isDocumentRendering = true
        loadError = null
        hasOpenedFile = false
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        isDownloadingSource = false
        if (fileRes.isSuccess) {
            cachedFile = fileRes.getOrThrow()
        } else {
            isDocumentRendering = false
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load Office file."
        }
    }

    // Wait for bundled Docxion JS host to mount before opening the cached file
    LaunchedEffect(pageFinished, cachedFile, docxionApi) {
        val file = cachedFile ?: return@LaunchedEffect
        val api = docxionApi ?: return@LaunchedEffect
        if (!pageFinished || hasOpenedFile) return@LaunchedEffect

        var hostReady = false
        var attempts = 0
        while (!hostReady && attempts < 45) {
            var checkResult: Boolean? = null
            api.isReady { ready ->
                mainHandler.post { checkResult = ready }
            }
            var waitCount = 0
            while (checkResult == null && waitCount < 10) {
                delay(20L)
                waitCount++
            }
            if (checkResult == true) {
                hostReady = true
            } else {
                attempts++
                delay(80L)
            }
        }

        hasOpenedFile = true
        runCatching {
            api.openFile(file.absolutePath)
            api.getDocumentCapabilities { caps ->
                mainHandler.post { capabilities = caps }
            }
            api.setTheme(if (useDarkTheme) Theme.DARK else Theme.LIGHT)
        }.onFailure { err ->
            isDocumentRendering = false
            loadError = err.localizedMessage ?: "Unable to open document in Docxion."
        }
    }

    val docxionCallbacks = remember(source) {
        object : DocxionCallbacks, PaginationCallbacks, SelectionCallbacks {
            override fun onReady(timestamp: Long) {
                mainHandler.post {
                    isDocumentRendering = false
                    val paginated = docxionApi as? PaginatedDocumentApi
                    paginated?.getCurrentPage { p -> mainHandler.post { if (p > 0) currentPage = p } }
                    paginated?.getTotalPages { t -> mainHandler.post { if (t > 0) totalPages = t } }
                    docxionApi?.getZoom { z ->
                        mainHandler.post {
                            if (z.isFinite() && z > 0.0) {
                                zoomPercent = (z * 100.0).roundToInt().coerceIn(20, 400)
                            }
                        }
                    }
                }
            }

            override fun onPageChanged(page: Int, totalPagesCount: Int) {
                mainHandler.post {
                    if (page > 0) currentPage = page
                    if (totalPagesCount > 0) totalPages = totalPagesCount
                }
            }

            override fun onZoomChanged(zoom: Double) {
                mainHandler.post {
                    if (zoom.isFinite() && zoom > 0.0) {
                        zoomPercent = (zoom * 100.0).roundToInt().coerceIn(20, 400)
                    }
                }
            }

            override fun onTextSelected(selection: TextSelection?) {
                mainHandler.post {
                    hasTextSelection = selection != null && selection.rects.isNotEmpty()
                }
            }

            override fun onError(message: String, code: String?) {
                mainHandler.post {
                    isDocumentRendering = false
                    if (loadError == null) {
                        loadError = message.ifBlank { "Docxion could not render this file." }
                    }
                }
            }
        }
    }

    val canvasBg = if (useDarkTheme) Color(0xFF0E1013) else Color(0xFFF3F5F8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("docxion_viewer_root")
    ) {
        // Dark Studio Top Chrome — isolated above WebView container so HyperOS never occludes it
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
                        modifier = Modifier.testTag("docxion_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close ${brandSpec.brandTitle}", tint = Color.White)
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
                        val subtitle = buildString {
                            append(source.extension.uppercase().ifBlank { brandSpec.shortBadge })
                            if (capabilities.isPaginated && totalPages > 0) {
                                append(" • Page $currentPage / $totalPages")
                            }
                            append(" • $zoomPercent%")
                            if (source.formattedSize.isNotBlank()) {
                                append(" • ${source.formattedSize}")
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9AA0A6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (capabilities.isSearchable) {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier.testTag("docxion_search_toggle")
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Find in document",
                                tint = if (showSearchBar) brandSpec.accentColor else Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val api = docxionApi ?: return@IconButton
                            if (isCapturingPrint) return@IconButton
                            isCapturingPrint = true
                            api.capture(height = 2048) { pngBytes ->
                                mainHandler.post {
                                    isCapturingPrint = false
                                    val bmp = runCatching {
                                        BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)
                                    }.getOrNull()
                                    if (bmp != null) {
                                        DocumentPrintHelper.printBitmap(context, source.displayName, bmp)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Could not capture document snapshot for printing.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = docxionApi != null && !isDocumentRendering && !isCapturingPrint,
                        modifier = Modifier.testTag("docxion_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print document", tint = Color.White)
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
                        onClick = { onOpenExternal(cachedFile) },
                        modifier = Modifier.testTag("viewer_open_external_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open external", tint = Color(0xFF8AB4F8))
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

                // Tool Strip: Theme + Zoom (- / Fit Width / +) + Fit Page + Pagination + Copy
                if (loadError == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    useDarkTheme = !useDarkTheme
                                    docxionApi?.setTheme(if (useDarkTheme) Theme.DARK else Theme.LIGHT)
                                }
                                .testTag("docxion_theme_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Default.Brightness6, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (useDarkTheme) "Dark" else "Light",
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
                                    onClick = { docxionApi?.zoomOut(0.2) },
                                    modifier = Modifier.testTag("docxion_zoom_out_button")
                                ) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "$zoomPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = brandSpec.accentColor,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { docxionApi?.fitToWidth() }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("docxion_zoom_fit_button")
                                )
                                IconButton(
                                    onClick = { docxionApi?.zoomIn(0.2) },
                                    modifier = Modifier.testTag("docxion_zoom_in_button")
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { docxionApi?.fitToPage() }
                                .testTag("docxion_fit_page_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Default.FitScreen, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fit Page", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }

                        if (capabilities.isPaginated && totalPages > 1) {
                            val paginated = docxionApi as? PaginatedDocumentApi
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (currentPage > 1) paginated?.goToPage(currentPage - 1)
                                        },
                                        enabled = currentPage > 1,
                                        modifier = Modifier.testTag("docxion_prev_page_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous page",
                                            tint = if (currentPage > 1) Color.White else Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "$currentPage / $totalPages",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (currentPage < totalPages) paginated?.goToPage(currentPage + 1)
                                        },
                                        enabled = currentPage < totalPages,
                                        modifier = Modifier.testTag("docxion_next_page_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next page",
                                            tint = if (currentPage < totalPages) Color.White else Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (capabilities.isSelectable && hasTextSelection) {
                            val selectable = docxionApi as? SelectableDocumentApi
                            Surface(
                                color = brandSpec.accentColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        selectable?.getSelectedText { text ->
                                            mainHandler.post {
                                                if (!text.isNullOrEmpty()) {
                                                    clipboard.setText(AnnotatedString(text))
                                                    Toast.makeText(context, "Copied selected text", Toast.LENGTH_SHORT).show()
                                                }
                                                selectable.clearSelection()
                                                hasTextSelection = false
                                            }
                                        }
                                    }
                                    .testTag("docxion_copy_selection_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, tint = brandSpec.accentColor, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall, color = brandSpec.accentColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearchBar && capabilities.isSearchable) {
                        val searchable = docxionApi as? SearchableDocumentApi
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { q ->
                                    searchQuery = q
                                    if (q.isBlank()) {
                                        searchable?.clearSearch()
                                        searchStatusText = null
                                    } else {
                                        searchable?.search(q) { json ->
                                            mainHandler.post {
                                                searchStatusText = summarizeSearchResults(json)
                                            }
                                        }
                                    }
                                },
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
                                    .testTag("docxion_search_field")
                            )
                            searchStatusText?.let { status ->
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brandSpec.accentColor
                                )
                            }
                            IconButton(onClick = { searchable?.goToPreviousMatch() }) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous match", tint = Color.White)
                            }
                            IconButton(onClick = { searchable?.goToNextMatch() }) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next match", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Body WebView Container (DocxionViewer + Loading/Error overlays)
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
            contentAlignment = Alignment.Center
        ) {
            if (loadError == null) {
                DocxionViewer(
                    modifier = Modifier.fillMaxSize(),
                    callbacks = docxionCallbacks,
                    onPageFinished = { pageFinished = true },
                    onApiCreated = { api -> docxionApi = api }
                )
            }

            if (isDownloadingSource || (isDocumentRendering && loadError == null)) {
                Surface(
                    color = canvasBg.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = brandSpec.accentColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isDownloadingSource) "Preparing ${source.displayName}..." else "Rendering with Docxion...",
                            color = if (useDarkTheme) Color(0xFFE6EDF3) else Color(0xFF1F2937),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (loadError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = loadError.orEmpty(),
                        color = if (useDarkTheme) Color(0xFFE6EDF3) else Color(0xFF1F2937),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = { onOpenExternal(cachedFile) }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open with External App")
                    }
                }
            }
        }
    }
}

private fun summarizeSearchResults(rawJson: String): String {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty() || trimmed == "null") return ""
    return runCatching {
        if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            val total = obj.optInt("total", obj.optInt("count", obj.optJSONArray("matches")?.length() ?: -1))
            if (total >= 0) "$total hits" else ""
        } else if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            "${arr.length()} hits"
        } else {
            val num = trimmed.removeSurrounding("\"").toIntOrNull()
            if (num != null) "$num hits" else ""
        }
    }.getOrDefault("")
}

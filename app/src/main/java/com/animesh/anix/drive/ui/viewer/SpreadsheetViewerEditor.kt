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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontFamily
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
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

sealed class ExcelSelection {
    data class Cell(val row: Int, val col: Int) : ExcelSelection()
    data class FullRow(val row: Int) : ExcelSelection()
    data class FullColumn(val col: Int) : ExcelSelection()
}

@Composable
fun SpreadsheetViewerEditor(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.EXCEL,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    if (remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
        ArtefactSpreadsheetViewer(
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
    var workbook by remember(source) { mutableStateOf<SpreadsheetWorkbook?>(null) }
    var activeSheetIndex by remember(source) { mutableIntStateOf(0) }
    var selection by remember(source) { mutableStateOf<ExcelSelection>(ExcelSelection.Cell(0, 0)) }
    var cellInputText by remember(source) { mutableStateOf("") }
    var isEditMode by remember(source) { mutableStateOf(false) }
    var hasUnsavedChanges by remember(source) { mutableStateOf(false) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var zoomPercent by remember(source) { mutableIntStateOf(100) }
    var zoomScale by remember(source) { mutableFloatStateOf(1f) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    val horizontalScrollState = rememberScrollState()

    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileRes.isFailure) {
            isLoading = false
            loadError = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to load spreadsheet."
            return@LaunchedEffect
        }
        val file = fileRes.getOrThrow()
        cachedFile = file
        val parseRes = withContext(Dispatchers.IO) {
            runCatching {
                val effectiveExt = source.extension.ifBlank { file.extension }
                SpreadsheetEngine.loadFromFile(file, effectiveExt, source.displayName)
            }
        }
        isLoading = false
        if (parseRes.isSuccess) {
            val loaded = parseRes.getOrThrow()
            workbook = loaded
            activeSheetIndex = 0
            selection = ExcelSelection.Cell(0, 0)
            val firstCell = loaded.sheets.firstOrNull()?.rows?.firstOrNull()?.firstOrNull()
            cellInputText = firstCell?.formula?.takeIf { it.isNotBlank() }?.let { "=$it" } ?: firstCell?.value.orEmpty()
        } else {
            loadError = parseRes.exceptionOrNull()?.localizedMessage ?: "Could not parse spreadsheet format."
        }
    }

    val currentWorkbook = workbook
    val currentSheet = currentWorkbook?.sheets?.getOrNull(activeSheetIndex)

    val columnBaseWidths = remember(currentSheet) {
        if (currentSheet == null) emptyList()
        else {
            val cols = currentSheet.maxColumns
            (0 until cols).map { cIdx ->
                val maxChars = currentSheet.rows
                    .take(60)
                    .maxOfOrNull { row -> row.getOrNull(cIdx)?.value?.length ?: 0 } ?: 6
                when {
                    maxChars <= 6 -> 92f
                    maxChars <= 12 -> 124f
                    maxChars <= 20 -> 156f
                    else -> 190f
                }
            }
        }
    }

    fun updateZoom(newPct: Int) {
        val clamped = newPct.coerceIn(50, 250)
        zoomPercent = clamped
        zoomScale = clamped / 100f
    }

    fun selectCell(r: Int, c: Int) {
        selection = ExcelSelection.Cell(r, c)
        val cell = currentSheet?.rows?.getOrNull(r)?.getOrNull(c)
        cellInputText = cell?.formula?.takeIf { it.isNotBlank() }?.let { "=$it" } ?: cell?.value.orEmpty()
    }

    fun selectWholeRow(r: Int) {
        selection = ExcelSelection.FullRow(r)
        val firstCell = currentSheet?.rows?.getOrNull(r)?.firstOrNull { it.value.isNotBlank() }
            ?: currentSheet?.rows?.getOrNull(r)?.firstOrNull()
        cellInputText = firstCell?.formula?.takeIf { it.isNotBlank() }?.let { "=$it" } ?: firstCell?.value.orEmpty()
    }

    fun selectWholeColumn(c: Int) {
        selection = ExcelSelection.FullColumn(c)
        val firstCell = currentSheet?.rows?.firstOrNull()?.getOrNull(c)
        cellInputText = firstCell?.formula?.takeIf { it.isNotBlank() }?.let { "=$it" } ?: firstCell?.value.orEmpty()
    }

    fun makeCellFromInput(rawInput: String, sheet: SpreadsheetSheet): SpreadsheetCell {
        val trimmed = rawInput.trim()
        return if (trimmed.startsWith("=") && trimmed.length > 1) {
            val formulaBody = trimmed.drop(1)
            val evaluated = evaluateSimpleFormula(formulaBody, sheet)
            SpreadsheetCell(value = evaluated ?: rawInput, formula = formulaBody)
        } else {
            SpreadsheetCell(value = rawInput, formula = null)
        }
    }

    fun applyCurrentEdit() {
        val wb = workbook ?: return
        val sheet = wb.sheets.getOrNull(activeSheetIndex) ?: return
        val updatedCell = makeCellFromInput(cellInputText, sheet)

        val nextRows = when (val sel = selection) {
            is ExcelSelection.Cell -> {
                val neededCols = maxOf(sheet.maxColumns, sel.col + 1)
                val neededRows = maxOf(sheet.rows.size, sel.row + 1)
                (0 until neededRows).map { rIdx ->
                    val existingRow = sheet.rows.getOrNull(rIdx) ?: emptyList()
                    val padded = if (existingRow.size >= neededCols) existingRow
                    else existingRow + List(neededCols - existingRow.size) { SpreadsheetCell("") }
                    if (rIdx == sel.row) {
                        padded.mapIndexed { cIdx, cVal -> if (cIdx == sel.col) updatedCell else cVal }
                    } else {
                        padded
                    }
                }
            }
            is ExcelSelection.FullRow -> {
                val neededCols = sheet.maxColumns.coerceAtLeast(1)
                sheet.rows.mapIndexed { rIdx, existingRow ->
                    val padded = if (existingRow.size >= neededCols) existingRow
                    else existingRow + List(neededCols - existingRow.size) { SpreadsheetCell("") }
                    if (rIdx == sel.row) List(neededCols) { updatedCell } else padded
                }
            }
            is ExcelSelection.FullColumn -> {
                val neededCols = maxOf(sheet.maxColumns, sel.col + 1)
                sheet.rows.map { existingRow ->
                    val padded = if (existingRow.size >= neededCols) existingRow
                    else existingRow + List(neededCols - existingRow.size) { SpreadsheetCell("") }
                    padded.mapIndexed { cIdx, cVal -> if (cIdx == sel.col) updatedCell else cVal }
                }
            }
        }
        workbook = wb.copy(
            sheets = wb.sheets.mapIndexed { idx, s -> if (idx == activeSheetIndex) s.copy(rows = nextRows) else s }
        )
        hasUnsavedChanges = true
    }

    fun addRow() {
        val wb = workbook ?: return
        val sheet = wb.sheets.getOrNull(activeSheetIndex) ?: return
        val cols = sheet.maxColumns.coerceAtLeast(1)
        val nextRows = sheet.rows + listOf(List(cols) { SpreadsheetCell("") })
        workbook = wb.copy(
            sheets = wb.sheets.mapIndexed { idx, s -> if (idx == activeSheetIndex) s.copy(rows = nextRows) else s }
        )
        hasUnsavedChanges = true
        selectCell(nextRows.lastIndex, 0)
    }

    fun addColumn() {
        val wb = workbook ?: return
        val sheet = wb.sheets.getOrNull(activeSheetIndex) ?: return
        val nextRows = sheet.rows.map { row -> row + SpreadsheetCell("") }
        workbook = wb.copy(
            sheets = wb.sheets.mapIndexed { idx, s -> if (idx == activeSheetIndex) s.copy(rows = nextRows) else s }
        )
        hasUnsavedChanges = true
        val targetRow = when (val sel = selection) {
            is ExcelSelection.Cell -> sel.row
            is ExcelSelection.FullRow -> sel.row
            is ExcelSelection.FullColumn -> 0
        }
        selectCell(targetRow, sheet.maxColumns)
    }

    fun addSheet() {
        val wb = workbook ?: return
        val newIdx = wb.sheets.size + 1
        val newSheet = SpreadsheetSheet("Sheet$newIdx", List(8) { List(4) { SpreadsheetCell("") } })
        workbook = wb.copy(sheets = wb.sheets + newSheet)
        activeSheetIndex = wb.sheets.size
        hasUnsavedChanges = true
        selectCell(0, 0)
    }

    fun triggerSavePopup() {
        val wb = workbook ?: return
        val sheet = currentSheet ?: return
        if (isEditMode && selection is ExcelSelection.Cell) applyCurrentEdit()
        val latestWb = workbook ?: wb
        val latestSheet = latestWb.sheets.getOrNull(activeSheetIndex) ?: sheet
        scope.launch {
            val prepRes = withContext(Dispatchers.IO) {
                runCatching {
                    val outDir = File(context.cacheDir, "viewer_cache/excel_exports").apply {
                        if (!exists()) mkdirs()
                    }
                    val extLower = source.extension.lowercase(Locale.ROOT)
                    val baseName = DriveWorkspaceExport.sanitizeFileName(source.displayName)
                    val nameNoExt = if (baseName.contains('.')) baseName.substringBeforeLast('.') else baseName
                    val targetName: String
                    val targetMime: String
                    val outFile: File
                    when (extLower) {
                        "csv" -> {
                            targetName = "$nameNoExt.csv"
                            targetMime = "text/csv"
                            outFile = File(outDir, "${System.currentTimeMillis()}_$targetName")
                            SpreadsheetEngine.saveToCsv(latestSheet, ',', outFile)
                        }
                        "tsv" -> {
                            targetName = "$nameNoExt.tsv"
                            targetMime = "text/tab-separated-values"
                            outFile = File(outDir, "${System.currentTimeMillis()}_$targetName")
                            SpreadsheetEngine.saveToCsv(latestSheet, '\t', outFile)
                        }
                        else -> {
                            targetName = "$nameNoExt.xlsx"
                            targetMime = DriveWorkspaceExport.EXPORT_MIME_XLSX
                            outFile = File(outDir, "${System.currentTimeMillis()}_$targetName")
                            SpreadsheetEngine.saveToXlsx(latestWb, cachedFile, outFile)
                        }
                    }
                    PendingSavePayload(outFile, targetName, targetMime)
                }
            }
            if (prepRes.isSuccess) {
                pendingSavePayload = prepRes.getOrThrow()
            } else {
                Toast.makeText(
                    context,
                    "Could not prepare spreadsheet: ${prepRes.exceptionOrNull()?.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val selectionLabel = when (val sel = selection) {
        is ExcelSelection.Cell -> "${SpreadsheetEngine.columnIndexToName(sel.col)}${sel.row + 1}"
        is ExcelSelection.FullRow -> "Row ${sel.row + 1}"
        is ExcelSelection.FullColumn -> "Col ${SpreadsheetEngine.columnIndexToName(sel.col)}"
    }

    val searchMatchesCount = remember(currentSheet, searchQuery) {
        if (currentSheet == null || searchQuery.isBlank()) 0
        else currentSheet.rows.sumOf { row ->
            row.count { it.value.contains(searchQuery, ignoreCase = true) }
        }
    }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101317))
            .testTag("excel_viewer_root")
    ) {
        // Pure Compose Top Header Chrome (never obscured by WebView layers)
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
                        modifier = Modifier.testTag("excel_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close AniX Excel", tint = Color.White)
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
                        val sheetInfo = currentSheet?.let {
                            "${it.name} • ${it.rows.size}×${it.maxColumns} • $selectionLabel"
                        } ?: source.formattedSize
                        val unsaved = if (hasUnsavedChanges) " • Unsaved" else ""
                        Text(
                            text = "$sheetInfo$unsaved",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnsavedChanges) Color(0xFFFDD663) else Color(0xFF9AA0A6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("excel_search_toggle")
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Find in sheet",
                            tint = if (showSearchBar) brandSpec.accentColor else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            val sheet = currentSheet ?: return@IconButton
                            val html = SpreadsheetEngine.toPrintHtml(source.displayName, sheet)
                            DocumentPrintHelper.printHtml(context, source.displayName, html)
                        },
                        enabled = currentSheet != null,
                        modifier = Modifier.testTag("excel_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print spreadsheet", tint = Color.White)
                    }

                    if (isEditMode || hasUnsavedChanges) {
                        IconButton(
                            onClick = { triggerSavePopup() },
                            modifier = Modifier.testTag("excel_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save spreadsheet", tint = brandSpec.accentColor)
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

                // Toolbar: Edit/Done + Zoom Pill (- / % / +) + Row/Col Add + Save
                if (!isLoading && loadError == null && currentSheet != null) {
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
                                .testTag("excel_edit_toggle")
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

                        // Zoom Pill Bar (- / 100% / +)
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { updateZoom(zoomPercent - 20) },
                                    modifier = Modifier.testTag("excel_zoom_out_button")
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
                                        .testTag("excel_zoom_fit_button")
                                )
                                IconButton(
                                    onClick = { updateZoom(zoomPercent + 20) },
                                    modifier = Modifier.testTag("excel_zoom_in_button")
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (isEditMode) {
                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { addRow() }
                                    .testTag("excel_add_row_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color(0xFF81C995), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Row", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { addColumn() }
                                    .testTag("excel_add_col_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color(0xFF81C995), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Col", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            Surface(
                                color = brandSpec.accentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { triggerSavePopup() }
                                    .testTag("excel_save_chip")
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

                    // Formula / Value Bar in Edit Mode (works for Cell, Whole Row, or Whole Column)
                    AnimatedVisibility(visible = isEditMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = brandSpec.accentColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("excel_selection_badge")
                            ) {
                                Text(
                                    text = selectionLabel,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = brandSpec.accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            OutlinedTextField(
                                value = cellInputText,
                                onValueChange = { cellInputText = it },
                                placeholder = {
                                    val hint = when (selection) {
                                        is ExcelSelection.Cell -> "Enter value or =SUM(A1:A5)..."
                                        is ExcelSelection.FullRow -> "Fill entire row or tap a cell..."
                                        is ExcelSelection.FullColumn -> "Fill entire column or tap a cell..."
                                    }
                                    Text(hint, color = Color.Gray, fontSize = 12.sp)
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = brandSpec.accentColor,
                                    unfocusedBorderColor = Color(0xFF3E4451)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("excel_formula_field")
                            )
                            IconButton(
                                onClick = {
                                    applyCurrentEdit()
                                    Toast.makeText(context, "Updated $selectionLabel", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .background(brandSpec.accentColor, RoundedCornerShape(10.dp))
                                    .testTag("excel_apply_cell_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Apply cell edit", tint = Color.Black)
                            }
                        }
                    }

                    // Search Bar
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
                                placeholder = { Text("Search cells...", fontSize = 12.sp, color = Color.Gray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = brandSpec.accentColor,
                                    unfocusedBorderColor = Color(0xFF3E4451)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("excel_search_field")
                            )
                            if (searchQuery.isNotBlank()) {
                                Text(
                                    text = "$searchMatchesCount hits",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brandSpec.accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Pure Compose Spreadsheet Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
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
                        CircularProgressIndicator(color = brandSpec.accentColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading spreadsheet...", color = Color.White)
                    }
                }
                loadError != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(loadError.orEmpty(), color = Color.White, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { onOpenExternal(cachedFile) }) {
                            Icon(Icons.Default.OpenInNew, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open with External App")
                        }
                    }
                }
                currentSheet != null -> {
                    val colCount = currentSheet.maxColumns
                    val rowNumWidth = (48f * zoomScale).coerceAtLeast(36f).dp
                    val headerHeight = (40f * zoomScale).coerceAtLeast(32f).dp
                    val cellHeight = (42f * zoomScale).coerceAtLeast(30f).dp
                    val scaledFont = (13.5f * zoomScale).coerceIn(9f, 26f).sp

                    val activeRowIndex = when (val sel = selection) {
                        is ExcelSelection.Cell -> sel.row
                        is ExcelSelection.FullRow -> sel.row
                        is ExcelSelection.FullColumn -> -1
                    }
                    val activeColIndex = when (val sel = selection) {
                        is ExcelSelection.Cell -> sel.col
                        is ExcelSelection.FullColumn -> sel.col
                        is ExcelSelection.FullRow -> -1
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF101317))
                            .pointerInput(Unit) {
                                // Track multi-pointer pinch ONLY when >=2 fingers touch; leave 1-finger scrolls smooth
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
                                                val next = (zoomScale * ratio).coerceIn(0.5f, 2.5f)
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
                            }
                    ) {
                        // Sticky Column Header Row (#, A, B, C...)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1D222A))
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .width(rowNumWidth)
                                    .height(headerHeight)
                                    .border(0.5.dp, Color(0xFF2E3540))
                                    .clickable {
                                        selectCell(0, 0)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#", fontSize = 11.sp, color = Color(0xFF9AA0A6), fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                                for (c in 0 until colCount) {
                                    val baseW = columnBaseWidths.getOrElse(c) { 132f }
                                    val colW = (baseW * zoomScale).coerceAtLeast(64f).dp
                                    val isFullCol = selection is ExcelSelection.FullColumn && (selection as ExcelSelection.FullColumn).col == c
                                    val isCellCol = selection is ExcelSelection.Cell && (selection as ExcelSelection.Cell).col == c
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .width(colW)
                                            .height(headerHeight)
                                            .background(
                                                when {
                                                    isFullCol -> brandSpec.accentColor.copy(alpha = 0.34f)
                                                    isCellCol -> brandSpec.accentColor.copy(alpha = 0.16f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (isFullCol) 1.5.dp else 0.5.dp,
                                                color = if (isFullCol) brandSpec.accentColor else Color(0xFF2E3540)
                                            )
                                            .clickable { selectWholeColumn(c) }
                                            .testTag("excel_col_header_$c"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = SpreadsheetEngine.columnIndexToName(c),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFullCol || isCellCol) brandSpec.accentColor else Color(0xFFD0D5DD)
                                        )
                                    }
                                }
                            }
                        }

                        // Rows
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(currentSheet.rows.size) { rIdx ->
                                val rowCells = currentSheet.rows[rIdx]
                                val isFullRow = selection is ExcelSelection.FullRow && (selection as ExcelSelection.FullRow).row == rIdx
                                val isCellRow = selection is ExcelSelection.Cell && (selection as ExcelSelection.Cell).row == rIdx
                                val isHeaderRow = rIdx == 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                isFullRow -> brandSpec.accentColor.copy(alpha = 0.16f)
                                                isHeaderRow -> Color(0xFF18221D)
                                                rIdx % 2 == 1 -> Color(0xFF14181E)
                                                else -> Color(0xFF101317)
                                            }
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .width(rowNumWidth)
                                            .height(cellHeight)
                                            .background(
                                                when {
                                                    isFullRow -> brandSpec.accentColor.copy(alpha = 0.34f)
                                                    isCellRow -> brandSpec.accentColor.copy(alpha = 0.16f)
                                                    else -> Color(0xFF191D24)
                                                }
                                            )
                                            .border(
                                                width = if (isFullRow) 1.5.dp else 0.5.dp,
                                                color = if (isFullRow) brandSpec.accentColor else Color(0xFF2B313C)
                                            )
                                            .clickable { selectWholeRow(rIdx) }
                                            .testTag("excel_row_header_$rIdx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${rIdx + 1}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (isFullRow || isCellRow) brandSpec.accentColor else Color(0xFF9AA0A6),
                                            fontWeight = if (isFullRow || isCellRow) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                    Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                                        for (cIdx in 0 until colCount) {
                                            val baseW = columnBaseWidths.getOrElse(cIdx) { 132f }
                                            val colW = (baseW * zoomScale).coerceAtLeast(64f).dp
                                            val cell = rowCells.getOrNull(cIdx) ?: SpreadsheetCell("")
                                            val isSelectedCell = rIdx == activeRowIndex && cIdx == activeColIndex
                                            val isInFullRow = isFullRow
                                            val isInFullCol = selection is ExcelSelection.FullColumn && (selection as ExcelSelection.FullColumn).col == cIdx
                                            val isHighlighted = isSelectedCell || isInFullRow || isInFullCol
                                            val isMatch = searchQuery.isNotBlank() &&
                                                cell.value.contains(searchQuery, ignoreCase = true)

                                            Box(
                                                modifier = Modifier
                                                    .width(colW)
                                                    .height(cellHeight)
                                                    .background(
                                                        when {
                                                            isSelectedCell -> brandSpec.accentColor.copy(alpha = 0.28f)
                                                            isInFullRow || isInFullCol -> brandSpec.accentColor.copy(alpha = 0.16f)
                                                            isMatch -> Color(0xFF4A3700)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        width = if (isSelectedCell) 1.75.dp else if (isHighlighted) 1.dp else 0.5.dp,
                                                        color = when {
                                                            isSelectedCell -> brandSpec.accentColor
                                                            isHighlighted -> brandSpec.accentColor.copy(alpha = 0.6f)
                                                            else -> Color(0xFF262C36)
                                                        }
                                                    )
                                                    .clickable {
                                                        if (isSelectedCell && !isEditMode) {
                                                            isEditMode = true
                                                        } else {
                                                            selectCell(rIdx, cIdx)
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp)
                                                    .testTag("excel_cell_${rIdx}_${cIdx}"),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = cell.value,
                                                    fontSize = scaledFont,
                                                    fontWeight = if (isHeaderRow) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = when {
                                                        isMatch -> Color(0xFFFDD663)
                                                        isHeaderRow -> Color.White
                                                        else -> Color(0xFFE6EDF3)
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Sheet Tabs Footer
                        if (currentWorkbook != null) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF171A20))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currentWorkbook.sheets.forEachIndexed { idx, sheet ->
                                    val selected = idx == activeSheetIndex
                                    Surface(
                                        color = if (selected) brandSpec.accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) brandSpec.accentColor else Color.White.copy(alpha = 0.1f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                activeSheetIndex = idx
                                                selectCell(0, 0)
                                            }
                                    ) {
                                        Text(
                                            text = sheet.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) brandSpec.accentColor else Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                                if (currentWorkbook.sourceFormat == "XLSX") {
                                    TextButton(onClick = { addSheet() }) {
                                        Icon(Icons.Default.Add, null, tint = brandSpec.accentColor, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sheet", color = brandSpec.accentColor, fontSize = 12.sp)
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

internal fun evaluateSimpleFormula(formulaBody: String, sheet: SpreadsheetSheet): String? {
    val expr = formulaBody.trim()
    if (expr.isBlank()) return null

    fun numericAt(row: Int, col: Int): Double? {
        val raw = sheet.rows.getOrNull(row)?.getOrNull(col)?.value?.trim().orEmpty()
        return raw.toDoubleOrNull()
    }

    fun rangeValues(rangeExpr: String): List<Double> {
        val parts = rangeExpr.split(':').map { it.trim() }
        if (parts.size == 2) {
            val a = SpreadsheetEngine.parseCellReference(parts[0]) ?: return emptyList()
            val b = SpreadsheetEngine.parseCellReference(parts[1]) ?: return emptyList()
            val rMin = minOf(a.first, b.first)
            val rMax = maxOf(a.first, b.first)
            val cMin = minOf(a.second, b.second)
            val cMax = maxOf(a.second, b.second)
            val out = mutableListOf<Double>()
            for (r in rMin..rMax) {
                for (c in cMin..cMax) {
                    numericAt(r, c)?.let { out.add(it) }
                }
            }
            return out
        }
        return rangeExpr.split(',').mapNotNull { token ->
            val ref = SpreadsheetEngine.parseCellReference(token.trim())
            if (ref != null) numericAt(ref.first, ref.second) else token.trim().toDoubleOrNull()
        }
    }

    val fnMatch = Regex("^(SUM|AVERAGE|AVG|MIN|MAX|COUNT)\\((.+)\\)$", RegexOption.IGNORE_CASE).matchEntire(expr)
    if (fnMatch != null) {
        val fn = fnMatch.groupValues[1].uppercase(Locale.ROOT)
        val vals = rangeValues(fnMatch.groupValues[2])
        if (vals.isEmpty()) return "0"
        val res = when (fn) {
            "SUM" -> vals.sum()
            "AVERAGE", "AVG" -> vals.average()
            "MIN" -> vals.min()
            "MAX" -> vals.max()
            "COUNT" -> vals.size.toDouble()
            else -> return null
        }
        return if (res % 1.0 == 0.0 && kotlin.math.abs(res) < 1e12) res.toLong().toString()
        else String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
    }

    // Simple binary arithmetic like A1+B1 or 60*2
    val binMatch = Regex("^([A-Za-z0-9_.]+)\\s*([+\\-*/])\\s*([A-Za-z0-9_.]+)$").matchEntire(expr)
    if (binMatch != null) {
        fun resolveOperand(tok: String): Double? {
            val ref = SpreadsheetEngine.parseCellReference(tok)
            return if (ref != null) numericAt(ref.first, ref.second) else tok.toDoubleOrNull()
        }
        val left = resolveOperand(binMatch.groupValues[1]) ?: return null
        val op = binMatch.groupValues[2]
        val right = resolveOperand(binMatch.groupValues[3]) ?: return null
        val res = when (op) {
            "+" -> left + right
            "-" -> left - right
            "*" -> left * right
            "/" -> if (right != 0.0) left / right else return "#DIV/0!"
            else -> return null
        }
        return if (res % 1.0 == 0.0 && kotlin.math.abs(res) < 1e12) res.toLong().toString()
        else String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
    }

    return null
}

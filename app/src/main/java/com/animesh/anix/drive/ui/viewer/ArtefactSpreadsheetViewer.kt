package com.animesh.anix.drive.ui.viewer

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignCenter
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chethan616.clearpdf.core.CellSpan
import com.chethan616.clearpdf.core.DocumentInfo
import com.chethan616.clearpdf.core.SheetChart
import com.chethan616.clearpdf.core.SheetInfo
import com.chethan616.clearpdf.core.SheetStats
import com.chethan616.clearpdf.core.SheetValidationInfo
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.engine.ArtefactEngineManager
import com.animesh.anix.drive.engine.artefactUserMessage
import com.animesh.anix.drive.engine.isNeedsPasswordError
import com.animesh.anix.drive.engine.isWrongPasswordError
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ExcelRibbonTab(val title: String) {
    HOME("Home"),
    INSERT("Insert"),
    FORMULAS("Formulas"),
    DATA("Data"),
    VIEW("View")
}

private data class ExcelFunctionTemplate(
    val name: String,
    val syntax: String,
    val description: String,
    val autoFillSelection: Boolean = false
)

private val EXCEL_COMMON_FUNCTIONS = listOf(
    ExcelFunctionTemplate("SUM", "=SUM(A1:A10)", "Adds all numeric values in a range", true),
    ExcelFunctionTemplate("AVERAGE", "=AVERAGE(A1:A10)", "Calculates the arithmetic mean", true),
    ExcelFunctionTemplate("COUNT", "=COUNT(A1:A10)", "Counts cells containing numbers", true),
    ExcelFunctionTemplate("MIN", "=MIN(A1:A10)", "Returns the smallest value", true),
    ExcelFunctionTemplate("MAX", "=MAX(A1:A10)", "Returns the largest value", true),
    ExcelFunctionTemplate("IF", "=IF(A1>0, \"Yes\", \"No\")", "Returns one value if true, another if false"),
    ExcelFunctionTemplate("SUMIF", "=SUMIF(A1:A10, \">0\", B1:B10)", "Sums cells that match criteria"),
    ExcelFunctionTemplate("COUNTIF", "=COUNTIF(A1:A10, \">0\")", "Counts cells matching criteria"),
    ExcelFunctionTemplate("VLOOKUP", "=VLOOKUP(A1, A2:D20, 2, FALSE)", "Looks up a value in the leftmost column"),
    ExcelFunctionTemplate("CONCAT", "=CONCAT(A1, \" \", B1)", "Joins text strings into one cell"),
    ExcelFunctionTemplate("ROUND", "=ROUND(A1, 2)", "Rounds a number to fixed decimal places"),
    ExcelFunctionTemplate("TODAY", "=TODAY()", "Returns today's serial date")
)

private val FILL_SWATCHES = listOf(
    "none" to Color.Transparent,
    "#FFFFFF" to Color(0xFFFFFFFF),
    "#F3F4F6" to Color(0xFFF3F4F6),
    "#D1D5DB" to Color(0xFFD1D5DB),
    "#9CA3AF" to Color(0xFF9CA3AF),
    "#4B5563" to Color(0xFF4B5563),

    "#FEE2E2" to Color(0xFFFEE2E2),
    "#FFEDD5" to Color(0xFFFFEDD5),
    "#FEF3C7" to Color(0xFFFEF3C7),
    "#DCFCE7" to Color(0xFFDCFCE7),
    "#DBEAFE" to Color(0xFFDBEAFE),
    "#F3E8FF" to Color(0xFFF3E8FF),

    "#FCA5A5" to Color(0xFFFCA5A5),
    "#FDBA74" to Color(0xFFFDBA74),
    "#FDE047" to Color(0xFFFDE047),
    "#86EFAC" to Color(0xFF86EFAC),
    "#93C5FD" to Color(0xFF93C5FD),
    "#D8B4FE" to Color(0xFFD8B4FE),

    "#EF4444" to Color(0xFFEF4444),
    "#F97316" to Color(0xFFF97316),
    "#EAB308" to Color(0xFFEAB308),
    "#22C55E" to Color(0xFF22C55E),
    "#3B82F6" to Color(0xFF3B82F6),
    "#A855F7" to Color(0xFFA855F7),

    "#B91C1C" to Color(0xFFB91C1C),
    "#C2410C" to Color(0xFFC2410C),
    "#0F766E" to Color(0xFF0F766E),
    "#15803D" to Color(0xFF15803D),
    "#1D4ED8" to Color(0xFF1D4ED8),
    "#7E22CE" to Color(0xFF7E22CE)
)

private val FONT_SWATCHES = listOf(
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
    "#1D4ED8" to Color(0xFF1D4ED8),
    "#4F46E5" to Color(0xFF4F46E5),

    "#7C3AED" to Color(0xFF7C3AED),
    "#9333EA" to Color(0xFF9333EA),
    "#C026D3" to Color(0xFFC026D3),
    "#DB2777" to Color(0xFFDB2777),
    "#E11D48" to Color(0xFFE11D48),
    "#78350F" to Color(0xFF78350F)
)

private val FORMULA_REF_PALETTE = listOf(
    Color(0xFF1A73E8),
    Color(0xFFD93025),
    Color(0xFF9333EA),
    Color(0xFFE37400),
    Color(0xFF0D9488),
    Color(0xFFC2185B)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtefactSpreadsheetViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    brandSpec: ViewerBrandCategory = ViewerBrandCategory.EXCEL,
    onDismiss: () -> Unit,
    onOpenExternal: (File?) -> Unit,
    onDownload: (() -> Unit)? = null,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var cachedFile by remember(source) { mutableStateOf<File?>(null) }
    var docInfo by remember(source) { mutableStateOf<DocumentInfo?>(null) }
    var sheetsList by remember(source) { mutableStateOf<List<SheetInfo>>(emptyList()) }
    var activeSheetIndex by remember(source) { mutableIntStateOf(0) }

    var sheetCharts by remember(source) { mutableStateOf<List<SheetChart>>(emptyList()) }
    var stats by remember(source) { mutableStateOf<SheetStats?>(null) }
    var activeValidation by remember(source) { mutableStateOf<SheetValidationInfo?>(null) }
    var showValidationPicker by remember { mutableStateOf(false) }
    var showValidationJumpList by remember { mutableStateOf(false) }

    var isLoading by remember(source) { mutableStateOf(true) }
    var loadError by remember(source) { mutableStateOf<String?>(null) }
    var passwordPromptVisible by remember(source) { mutableStateOf(false) }
    var passwordInput by remember(source) { mutableStateOf("") }
    var passwordError by remember(source) { mutableStateOf<String?>(null) }

    // Follow AniX Drive app theme (Day / Night / AMOLED) + primary selection accent + View tab override
    val isSystemDark = isSystemInDarkTheme()
    val appThemeMode by ThemeManager.themeMode.collectAsState()
    val appAppearance by ThemeManager.appearanceMode.collectAsState()
    val isAmoledBlack by ThemeManager.isAmoledBlack.collectAsState()
    val appIsDark = appThemeMode.isDarkMode(isSystemDark, appAppearance)
    val themePrimary = MaterialTheme.colorScheme.primary
    var sheetThemeOverride by remember(source) { mutableStateOf<Boolean?>(null) }
    val darkSheet = sheetThemeOverride ?: appIsDark
    val useAmoled = darkSheet && isAmoledBlack
    val palette = remember(darkSheet, useAmoled, themePrimary) {
        SheetGridPalette.forMode(dark = darkSheet, amoled = useAmoled, themeAccent = themePrimary)
    }

    var inlineEditing by remember(source) { mutableStateOf(false) }
    var formulaInput by remember(source) { mutableStateOf("") }
    var originalCellInput by remember(source) { mutableStateOf("") }

    var showRibbon by remember(source) { mutableStateOf(false) }
    var activeRibbonTab by remember(source) { mutableStateOf(ExcelRibbonTab.HOME) }
    var showFillMenu by remember { mutableStateOf(false) }
    var showFontColorMenu by remember { mutableStateOf(false) }
    var showBorderMenu by remember { mutableStateOf(false) }
    var showNumFmtMenu by remember { mutableStateOf(false) }
    var showFunctionPicker by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkInput by remember { mutableStateOf("") }
    var showGoToDialog by remember { mutableStateOf(false) }
    var goToInput by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    var filterExprInput by remember { mutableStateOf("") }

    var showSearchBar by remember(source) { mutableStateOf(false) }
    var searchQuery by remember(source) { mutableStateOf("") }

    var showMediaSheet by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSavePayload by remember { mutableStateOf<PendingSavePayload?>(null) }

    val activeInfo = docInfo
    val canvasState = remember(activeInfo?.id, activeSheetIndex) {
        activeInfo?.let { SheetCanvasState(it.id, activeSheetIndex) }
    }

    suspend fun refreshSheet(info: DocumentInfo, sheetIdx: Int, reloadBlocks: Boolean) {
        val loadedSheets = runCatching { ArtefactEngineManager.command { sheets(info.id) } }.getOrNull() ?: return
        sheetsList = loadedSheets
        val currentSheet = loadedSheets.getOrNull(sheetIdx) ?: return
        canvasState?.loadLayout(currentSheet, clearBlocks = reloadBlocks)
        sheetCharts = runCatching {
            ArtefactEngineManager.command { sheetCharts(info.id, sheetIdx.toUInt()) }
        }.getOrDefault(emptyList())
    }

    suspend fun openBook(file: File, pwd: String?) {
        isLoading = true
        loadError = null
        passwordError = null
        val oldId = docInfo?.id
        if (oldId != null) {
            ArtefactEngineManager.closeDocument(oldId)
            docInfo = null
        }
        val opened = runCatching { ArtefactEngineManager.openDocument(file.absolutePath, pwd) }
        if (opened.isSuccess) {
            val info = opened.getOrThrow()
            val loadedSheets = runCatching { ArtefactEngineManager.command { sheets(info.id) } }.getOrDefault(emptyList())
            val firstVisibleIdx = loadedSheets.indexOfFirst { !it.hidden }.takeIf { it >= 0 } ?: 0
            sheetsList = loadedSheets
            docInfo = info
            passwordPromptVisible = false
            activeSheetIndex = firstVisibleIdx
            isLoading = false
        } else {
            isLoading = false
            val err = opened.exceptionOrNull()
            if (err != null && (err.isNeedsPasswordError() || err.isWrongPasswordError())) {
                passwordPromptVisible = true
                passwordError = if (err.isWrongPasswordError()) "Incorrect password" else null
            } else {
                loadError = err?.artefactUserMessage() ?: "Unable to open spreadsheet."
            }
        }
    }

    // Load initial file into cache & open workbook
    LaunchedEffect(source) {
        isLoading = true
        loadError = null
        val fileResult = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        if (fileResult.isFailure) {
            isLoading = false
            loadError = fileResult.exceptionOrNull()?.localizedMessage ?: "Failed to load spreadsheet."
            return@LaunchedEffect
        }
        val file = fileResult.getOrThrow()
        cachedFile = file
        openBook(file, null)
    }

    // Load sheet layout & charts when sheet changes
    LaunchedEffect(activeInfo?.id, activeSheetIndex) {
        val info = activeInfo ?: return@LaunchedEffect
        val cs = canvasState ?: return@LaunchedEffect
        inlineEditing = false
        val currentSheet = sheetsList.getOrNull(activeSheetIndex)
            ?: runCatching { ArtefactEngineManager.command { sheets(info.id) }.getOrNull(activeSheetIndex) }.getOrNull()
            ?: return@LaunchedEffect
        cs.choose(CellSpan(0u, 0u, 0u, 0u))
        cs.loadLayout(currentSheet, clearBlocks = true)
        sheetCharts = runCatching {
            ArtefactEngineManager.command { sheetCharts(info.id, activeSheetIndex.toUInt()) }
        }.getOrDefault(emptyList())
    }

    DisposableEffect(activeInfo?.id) {
        val openedId = activeInfo?.id
        onDispose {
            if (openedId != null) {
                scope.launch { ArtefactEngineManager.closeDocument(openedId) }
            }
        }
    }

    fun formatCellRef(row: Int, col: Int): String = "${SpreadsheetEngine.columnIndexToName(col)}${row + 1}"

    fun formatSpanLabel(span: CellSpan?, sheet: SheetInfo?): String {
        if (span == null) return "A1"
        val maxR = ((sheet?.rows?.toInt() ?: 1) - 1).coerceAtLeast(0)
        val maxC = ((sheet?.cols?.toInt() ?: 1) - 1).coerceAtLeast(0)
        val r0 = span.row0.toInt()
        val c0 = span.col0.toInt()
        val r1 = span.row1.toInt()
        val c1 = span.col1.toInt()
        return when {
            c0 == 0 && c1 >= maxC && r0 == r1 -> "Row ${r0 + 1}"
            r0 == 0 && r1 >= maxR && c0 == c1 -> "Col ${SpreadsheetEngine.columnIndexToName(c0)}"
            r0 == r1 && c0 == c1 -> formatCellRef(r0, c0)
            else -> "${formatCellRef(r0, c0)}:${formatCellRef(r1, c1)}"
        }
    }

    fun scrollToCell(row: Int, col: Int) {
        val cs = canvasState ?: return
        val lay = cs.layout ?: return
        val r = row.coerceIn(0, lay.rows - 1)
        val c = col.coerceIn(0, lay.cols - 1)
        val px = density.density
        val k = px * cs.scale
        val vpW = cs.viewport.width.toFloat().coerceAtLeast(360f * px)
        val vpH = cs.viewport.height.toFloat().coerceAtLeast(360f * px)
        val targetX = if (c >= lay.info.frozenCols.toInt()) -(lay.colX[c] * k - vpW * 0.28f) else 0f
        val targetY = if (r >= lay.info.frozenRows.toInt()) -(lay.rowY[r] * k - vpH * 0.28f) else 0f
        val headW = 42f * min(px * cs.scale, px * 1.45f)
        val headH = 26f * min(px * cs.scale, px * 1.45f)
        val minX = min(0f, vpW - headW - lay.colX[lay.cols] * k - 48f * px)
        val minY = min(0f, vpH - headH - lay.rowY[lay.rows] * k - 64f * px)
        cs.pan = Offset(targetX.coerceIn(minX, 0f), targetY.coerceIn(minY, 0f))
    }

    // Refresh formula input, Data Validation dropdown metadata, & live stats on selection/edit
    val selectedSpan = canvasState?.selected
    val activeCellSpan = canvasState?.active
    LaunchedEffect(activeInfo?.id, activeInfo?.generation, activeSheetIndex, activeCellSpan, selectedSpan) {
        val info = activeInfo ?: return@LaunchedEffect
        val cs = canvasState ?: return@LaunchedEffect
        val cell = cs.active ?: CellSpan(0u, 0u, 0u, 0u)
        val sel = cs.selected ?: cell
        val raw = runCatching {
            ArtefactEngineManager.command {
                sheetInput(info.id, activeSheetIndex.toUInt(), cell.row0, cell.col0)
            }
        }.getOrDefault(cs.cellViewAt(cell.row0.toInt(), cell.col0.toInt())?.text.orEmpty())
        originalCellInput = raw
        formulaInput = raw
        activeValidation = runCatching {
            ArtefactEngineManager.command {
                sheetValidation(info.id, activeSheetIndex.toUInt(), cell.row0, cell.col0)
            }
        }.getOrNull()
        stats = runCatching {
            ArtefactEngineManager.command {
                sheetStats(info.id, activeSheetIndex.toUInt(), sel)
            }
        }.getOrNull()
    }

    // Search tracking
    LaunchedEffect(searchQuery, activeInfo?.id, activeSheetIndex) {
        val info = activeInfo ?: return@LaunchedEffect
        val cs = canvasState ?: return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            cs.hits = emptyList()
            cs.hitIndex = 0
            return@LaunchedEffect
        }
        val found = runCatching {
            ArtefactEngineManager.command {
                sheetFind(info.id, activeSheetIndex.toUInt(), q, caseSensitive = false, limit = 150u)
            }
        }.getOrDefault(emptyList())
        cs.hits = found
        cs.hitIndex = 0
        found.firstOrNull()?.let { hit ->
            cs.choose(hit)
            scrollToCell(hit.row0.toInt(), hit.col0.toInt())
        }
    }

    fun commitCellInput(value: String = formulaInput, moveDown: Boolean = false) {
        val info = activeInfo ?: return
        val cs = canvasState ?: return
        val cell = cs.active ?: CellSpan(0u, 0u, 0u, 0u)
        inlineEditing = false
        focusManager.clearFocus()
        scope.launch {
            val res = runCatching {
                ArtefactEngineManager.command {
                    sheetSetCell(info.id, activeSheetIndex.toUInt(), cell.row0, cell.col0, value)
                }
                val updated = ArtefactEngineManager.documentInfo(info.id)
                docInfo = updated
                refreshSheet(updated, activeSheetIndex, reloadBlocks = true)
            }
            if (res.isFailure) {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Update failed", Toast.LENGTH_SHORT).show()
            } else if (moveDown) {
                val nextR = cs.layout?.nextVisibleRow(cell.row0.toInt(), 1)
                    ?: (cell.row0.toInt() + 1).coerceAtMost(((cs.layout?.rows ?: 1) - 1).coerceAtLeast(0))
                val nextSpan = CellSpan(nextR.toUInt(), cell.col0, nextR.toUInt(), cell.col0)
                cs.choose(nextSpan)
                scrollToCell(nextR, cell.col0.toInt())
            }
        }
    }

    fun cancelCellInput() {
        formulaInput = originalCellInput
        inlineEditing = false
        focusManager.clearFocus()
    }

    fun runSheetCmd(cmd: String, params: Map<String, Any?> = emptyMap()) {
        val info = activeInfo ?: return
        val cs = canvasState ?: return
        val area = cs.selected ?: cs.active ?: CellSpan(0u, 0u, 0u, 0u)
        inlineEditing = false
        scope.launch {
            val res = runCatching {
                val json = ArtefactEngineManager.toJson(params).toString()
                ArtefactEngineManager.command {
                    sheetCommand(info.id, activeSheetIndex.toUInt(), area, cmd, json)
                }
                val updated = ArtefactEngineManager.documentInfo(info.id)
                docInfo = updated
                val nextSheets = ArtefactEngineManager.command { sheets(updated.id) }
                sheetsList = nextSheets
                val safeIdx = activeSheetIndex.coerceIn(0, (nextSheets.size - 1).coerceAtLeast(0))
                if (cmd == "home.insertSheet" && nextSheets.isNotEmpty()) {
                    activeSheetIndex = nextSheets.lastIndex
                } else {
                    activeSheetIndex = safeIdx
                    refreshSheet(updated, safeIdx, reloadBlocks = true)
                }
            }
            if (res.isFailure) {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Action failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun resizeAxis(isColumn: Boolean, index: Int, targetPt: Float) {
        if (isColumn) {
            val colName = SpreadsheetEngine.columnIndexToName(index)
            runSheetCmd("home.columnWidth", mapOf("cols" to "$colName:$colName", "width" to (targetPt / 0.75f)))
        } else {
            val rowNum = index + 1
            runSheetCmd("home.rowHeight", mapOf("rows" to "$rowNum:$rowNum", "height" to (targetPt / 0.75f)))
        }
    }

    fun insertFormulaTemplate(fn: ExcelFunctionTemplate) {
        val cs = canvasState ?: return
        val sel = cs.selected
        val text = if (fn.autoFillSelection && sel != null && (sel.row0 != sel.row1 || sel.col0 != sel.col1)) {
            "=${fn.name}(${formatSpanLabel(sel, sheetsList.getOrNull(activeSheetIndex))})"
        } else {
            fn.syntax
        }
        formulaInput = text
        showFunctionPicker = false
        inlineEditing = true
    }

    fun setZoomPercent(targetPercent: Int) {
        val cs = canvasState ?: return
        cs.scale = (targetPercent.coerceIn(55, 250)) / 100f
    }

    fun triggerSaveOrExport(targetFmt: String) {
        val info = activeInfo ?: return
        if (isExporting) return
        isExporting = true
        scope.launch {
            val fmt = targetFmt.lowercase(Locale.ROOT)
            val base = source.displayName.substringBeforeLast('.').ifBlank { "workbook" }
            val outFile = ViewerSourceLoader.createCacheOutputFile(context, base, fmt)
            val sameExt = fmt.equals(source.extension, ignoreCase = true)
            val res = runCatching {
                if (sameExt && fmt == "xlsx") {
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
                    "csv" -> "text/csv"
                    else -> DriveWorkspaceExport.EXPORT_MIME_XLSX
                }
                pendingSavePayload = PendingSavePayload(
                    editedFile = outFile,
                    suggestedFileName = "$base.$fmt",
                    mimeType = mime,
                    isFormatConversion = !sameExt
                )
            } else {
                Toast.makeText(context, res.exceptionOrNull()?.artefactUserMessage() ?: "Export failed", Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = inlineEditing || showRibbon) {
        if (inlineEditing) cancelCellInput() else showRibbon = false
    }

    val currentSheet = sheetsList.getOrNull(activeSheetIndex)
    val selectionLabel = formatSpanLabel(selectedSpan ?: activeCellSpan, currentSheet)
    val activeCellRef = activeCellSpan?.let { formatCellRef(it.row0.toInt(), it.col0.toInt()) } ?: "A1"
    val zoomPercent = ((canvasState?.scale ?: 1f) * 100f).roundToInt()

    // Parse live cell/range references inside formulas (highlighted in color on double-tap / edit)
    val activeFormulaRefs = remember(formulaInput, inlineEditing, currentSheet?.name) {
        if (formulaInput.startsWith("=") && (inlineEditing || formulaInput != originalCellInput || formulaInput.length > 2)) {
            parseFormulaReferences(formulaInput, currentSheet?.name)
        } else {
            emptyList()
        }
    }

    val headerExcelColor = when {
        useAmoled -> lerp(themePrimary, Color.Black, 0.42f)
        darkSheet -> lerp(themePrimary, Color.Black, 0.25f)
        else -> themePrimary
    }
    val barBg = when {
        useAmoled -> Color(0xFF000000)
        darkSheet -> Color(0xFF171B22)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val barDivider = when {
        useAmoled -> Color(0xFF222730)
        darkSheet -> Color(0xFF2B323D)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val barText = if (darkSheet) Color(0xFFE8EAED) else MaterialTheme.colorScheme.onSurface
    val barMuted = if (darkSheet) Color(0xFF9AA0A6) else MaterialTheme.colorScheme.onSurfaceVariant
    val excelAccent = palette.accent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
            .imePadding()
            .testTag("excel_viewer_root")
    ) {
        // 1. Authentic MS Excel Mobile Branded Top App Bar (follows Day/Night/AMOLED app theme)
        Surface(
            color = headerExcelColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("excel_close_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close AniX Excel", tint = Color.White)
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
                                text = "XL",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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
                    val subtitle = currentSheet?.let {
                        "${it.name} • ${it.rows}×${it.cols}" + if (activeInfo?.dirty == true) " • Unsaved" else ""
                    } ?: source.formattedSize
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeInfo?.dirty == true) Color(0xFFFFF59D) else Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick MS Excel Undo / Redo right on header
                IconButton(
                    onClick = { runSheetCmd("edit.undo") },
                    enabled = activeInfo != null,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { runSheetCmd("edit.redo") },
                    enabled = activeInfo != null,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                // Format / Ribbon A✏ toggle
                Surface(
                    color = if (showRibbon) Color.White else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .clickable(enabled = activeInfo != null) { showRibbon = !showRibbon }
                ) {
                    Text(
                        text = "A✏",
                        color = if (showRibbon) EXCEL_GREEN else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = { showSearchBar = !showSearchBar },
                    modifier = Modifier.size(36.dp).testTag("excel_search_toggle")
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Find in sheet", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = {
                        val info = activeInfo ?: return@IconButton
                        scope.launch {
                            val bmp = runCatching {
                                ArtefactEngineManager.renderPageBitmap(info.id, activeSheetIndex, 2.0f)
                            }.getOrNull()
                            if (bmp != null) {
                                DocumentPrintHelper.printBitmap(context, source.displayName, bmp)
                            }
                        }
                    },
                    enabled = activeInfo != null,
                    modifier = Modifier.size(36.dp).testTag("excel_print_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = "Print spreadsheet", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Box {
                    IconButton(
                        onClick = { showExportMenu = true },
                        enabled = activeInfo != null && !isExporting,
                        modifier = Modifier.size(36.dp).testTag("excel_save_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = "Save / Export", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Save as XLSX") },
                            onClick = { showExportMenu = false; triggerSaveOrExport("xlsx") }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as CSV") },
                            onClick = { showExportMenu = false; triggerSaveOrExport("csv") }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as PDF") },
                            onClick = { showExportMenu = false; triggerSaveOrExport("pdf") }
                        )
                        HorizontalDivider()
                        if (onDownload != null && source.canDownload) {
                            DropdownMenuItem(
                                text = { Text("Download original") },
                                leadingIcon = { Icon(Icons.Default.Download, null) },
                                onClick = { showExportMenu = false; onDownload() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Open external") },
                            leadingIcon = { Icon(Icons.Default.OpenInNew, null) },
                            onClick = { showExportMenu = false; onOpenExternal(cachedFile) }
                        )
                        if (onCloneClick != null) {
                            DropdownMenuItem(
                                text = { Text("Clone to Drive") },
                                leadingIcon = { Icon(Icons.Default.CloudSync, null) },
                                onClick = { showExportMenu = false; onCloneClick() }
                            )
                        }
                    }
                }
            }
        }

        // 2. Always-Visible Slim MS Excel Formula Bar (Name Box | fx | Value/Formula | ✕ | ✓)
        if (activeInfo != null) {
            Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Tappable Name Box
                        Surface(
                            color = if (darkSheet) Color(0xFF232933) else Color.White,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, barDivider),
                            modifier = Modifier
                                .widthIn(min = 52.dp)
                                .clickable {
                                    goToInput = activeCellRef
                                    showGoToDialog = true
                                }
                        ) {
                            Text(
                                text = selectionLabel,
                                color = excelAccent,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        // Data Validation List Dropdown chip when active cell has validation items (e.g. $G$1)
                        if (activeValidation?.dropdown == true && activeValidation?.items?.isNotEmpty() == true) {
                            Surface(
                                color = excelAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, excelAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable { showValidationPicker = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "List",
                                        color = excelAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Choose dropdown value",
                                        tint = excelAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else if (canvasState?.validationSpans?.isNotEmpty() == true) {
                            // Navigator pill so dropdown boxes anywhere in the sheet (including last row/col) are 1 tap away
                            val count = canvasState.validationSpans.size
                            Surface(
                                color = excelAccent.copy(alpha = 0.11f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, excelAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable { showValidationJumpList = true }
                                    .testTag("excel_validation_lists_nav_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Lists ($count)",
                                        color = excelAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Jump to dropdown cell",
                                        tint = excelAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Clickable fx button
                        Surface(
                            color = excelAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable { showFunctionPicker = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "fx",
                                    color = excelAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Formula text input
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .background(
                                    color = if (darkSheet) Color(0xFF101318) else Color.White,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .border(1.dp, barDivider, RoundedCornerShape(6.dp))
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (formulaInput.isEmpty()) {
                                Text(
                                    text = "Enter value or =formula...",
                                    color = barMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = formulaInput,
                                onValueChange = { formulaInput = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = barText,
                                    fontSize = 13.sp,
                                    fontFamily = if (formulaInput.startsWith("=")) FontFamily.Monospace else FontFamily.SansSerif
                                ),
                                cursorBrush = SolidColor(excelAccent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { commitCellInput(moveDown = true) }),
                                modifier = Modifier.fillMaxWidth().testTag("excel_formula_field")
                            )
                        }

                        if (formulaInput != originalCellInput || inlineEditing) {
                            IconButton(onClick = { cancelCellInput() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFFD93025), modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { commitCellInput(moveDown = true) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Apply cell input",
                                tint = excelAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Color-matched formula reference chips when double-tapped / editing a formula
                    if (inlineEditing && activeFormulaRefs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Refs:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = barMuted)
                            activeFormulaRefs.forEach { ref ->
                                Surface(
                                    color = ref.color.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, ref.color),
                                    modifier = Modifier.clickable {
                                        scrollToCell(ref.span.row0.toInt(), ref.span.col0.toInt())
                                    }
                                ) {
                                    Text(
                                        text = ref.label,
                                        color = ref.color,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = barDivider)
                }
            }
        }

        // 3. Optional Find Bar
        AnimatedVisibility(visible = showSearchBar && activeInfo != null) {
            val hits = canvasState?.hits.orEmpty()
            val hitIdx = canvasState?.hitIndex ?: 0
            Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Find cell text or value...", fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = barText,
                                unfocusedTextColor = barText,
                                focusedBorderColor = EXCEL_GREEN,
                                unfocusedBorderColor = barDivider
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (hits.isEmpty()) "0" else "${hitIdx + 1}/${hits.size}",
                            color = barMuted,
                            fontSize = 12.sp
                        )
                        IconButton(
                            enabled = hits.isNotEmpty(),
                            onClick = {
                                val cs = canvasState ?: return@IconButton
                                val nextIdx = if (cs.hitIndex <= 0) hits.lastIndex else cs.hitIndex - 1
                                cs.hitIndex = nextIdx
                                val hit = hits[nextIdx]
                                cs.choose(hit)
                                scrollToCell(hit.row0.toInt(), hit.col0.toInt())
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous match", tint = barText)
                        }
                        IconButton(
                            enabled = hits.isNotEmpty(),
                            onClick = {
                                val cs = canvasState ?: return@IconButton
                                val nextIdx = (cs.hitIndex + 1) % hits.size
                                cs.hitIndex = nextIdx
                                val hit = hits[nextIdx]
                                cs.choose(hit)
                                scrollToCell(hit.row0.toInt(), hit.col0.toInt())
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next match", tint = barText)
                        }
                    }
                    HorizontalDivider(color = barDivider)
                }
            }
        }

        // 4. Main Content Area (60fps Canvas Viewport + Floating Cell Pill)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = EXCEL_GREEN)
                        Text("Opening workbook...", color = barMuted)
                    }
                }
                loadError != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(loadError ?: "Error", color = Color(0xFFD93025))
                        Button(onClick = { cachedFile?.let { f -> scope.launch { openBook(f, null) } } }) {
                            Text("Retry")
                        }
                    }
                }
                canvasState != null -> {
                    ArtefactSheetCanvas(
                        state = canvasState,
                        palette = palette,
                        inlineEditing = inlineEditing,
                        inlineEditText = formulaInput,
                        formulaRefs = activeFormulaRefs,
                        activeValidation = activeValidation,
                        onOpenValidationForCell = { anchorCell ->
                            val fullSpan = canvasState.layout?.spanAt(
                                anchorCell.row0.toInt(),
                                anchorCell.col0.toInt()
                            ) ?: anchorCell
                            canvasState.active = anchorCell
                            canvasState.selected = fullSpan
                            inlineEditing = false
                            val info = activeInfo
                            if (info != null) {
                                scope.launch {
                                    val fetched = runCatching {
                                        ArtefactEngineManager.command {
                                            sheetValidation(info.id, activeSheetIndex.toUInt(), anchorCell.row0, anchorCell.col0)
                                        }
                                    }.getOrNull()
                                    if (fetched != null) {
                                        activeValidation = fetched
                                        if (fetched.dropdown && fetched.items.isNotEmpty()) {
                                            showValidationPicker = true
                                        } else {
                                            inlineEditing = true
                                        }
                                    } else {
                                        inlineEditing = true
                                    }
                                }
                            } else if (activeValidation?.dropdown == true && activeValidation?.items?.isNotEmpty() == true) {
                                showValidationPicker = true
                            }
                        },
                        onInlineEditTextChange = { formulaInput = it },
                        onCommitInlineEdit = { commitCellInput(moveDown = true) },
                        onSelect = { activeCell, fullRange, openInline ->
                            canvasState.active = activeCell
                            canvasState.selected = fullRange
                            if (openInline) {
                                inlineEditing = true
                            } else if (inlineEditing) {
                                inlineEditing = false
                            }
                        },
                        onAutoFill = { srcSpan, tgtSpan ->
                            val srcA1 = formatSpanLabel(srcSpan, currentSheet)
                            val tgtA1 = formatSpanLabel(tgtSpan, currentSheet)
                            runSheetCmd(
                                "edit.autoFill",
                                mapOf("source" to srcA1, "target" to tgtA1, "mode" to "series")
                            )
                            canvasState.choose(tgtSpan)
                        },
                        onResizeAxis = { isCol, idx, targetPt -> resizeAxis(isCol, idx, targetPt) },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Helper prompt pill when AutoFill drag mode is armed
                    if (canvasState.isFillMode && !inlineEditing) {
                        Surface(
                            color = headerExcelColor,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                                .clickable { canvasState.isFillMode = false }
                        ) {
                            Text(
                                text = "Drag the green handle down or right to AutoFill formulas & series (tap to cancel)",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Floating MS Excel Quick Context Pill (Cut / Copy / Paste / Fill / Clear / Edit)
                    if (!inlineEditing && activeCellSpan != null) {
                        Surface(
                            color = if (darkSheet) Color(0xFF1F242D).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, barDivider),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(onClick = { runSheetCmd("edit.cut") }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.ContentCut, contentDescription = "Cut", tint = barText, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { runSheetCmd("edit.copy") }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = barText, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { runSheetCmd("edit.paste") }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = barText, modifier = Modifier.size(17.dp))
                                }
                                Surface(
                                    color = if (canvasState.isFillMode) excelAccent.copy(alpha = 0.2f) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.clickable {
                                        canvasState.isFillMode = !canvasState.isFillMode
                                    }
                                ) {
                                    Text(
                                        text = "Fill",
                                        color = if (canvasState.isFillMode) excelAccent else barText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(onClick = { runSheetCmd("edit.clearContents") }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Clear", tint = Color(0xFFC53929), modifier = Modifier.size(17.dp))
                                }
                                if (sheetCharts.isNotEmpty() || canvasState.pictures.isNotEmpty()) {
                                    IconButton(onClick = { showMediaSheet = true }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.BarChart, contentDescription = "Charts & Images", tint = Color(0xFFB45309), modifier = Modifier.size(17.dp))
                                    }
                                }
                                Surface(
                                    color = headerExcelColor,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .padding(start = 2.dp, end = 2.dp)
                                        .clickable { inlineEditing = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit cell", tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text("Edit", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Bottom Excel Workspace: Live Stats + Sheet Tabs + Collapsible 5-Tab Ribbon
        if (activeInfo != null) {
            Surface(
                color = barBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Single-line compact Excel Status / Stats Bar
                    stats?.let { st ->
                        if (st.filled > 0u) {
                            HorizontalDivider(color = barDivider)
                            Text(
                                text = buildString {
                                    append("Count: ${st.filled}")
                                    if (st.numbers > 0u) {
                                        append("  •  Sum: ${formatStat(st.sum)}")
                                        append("  •  Avg: ${formatStat(st.sum / st.numbers.toDouble())}")
                                        append("  •  Min: ${formatStat(st.min)}")
                                        append("  •  Max: ${formatStat(st.max)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = barMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Bottom Sheet Tabs Bar + Ribbon Expand Chevron
                    HorizontalDivider(color = barDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (darkSheet) Color(0xFF14181F) else Color(0xFFF1F3F4)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sheetsList.forEachIndexed { idx, sheet ->
                                if (sheet.hidden) return@forEachIndexed
                                val isActiveSheet = idx == activeSheetIndex
                                val tabColor = sheet.tabColor?.let { Color(0xFF000000 or it.toLong()) } ?: excelAccent
                                Surface(
                                    color = if (isActiveSheet) {
                                        if (darkSheet) Color(0xFF222834) else Color.White
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                                    border = if (isActiveSheet) BorderStroke(1.dp, barDivider) else null,
                                    modifier = Modifier.clickable { activeSheetIndex = idx }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = sheet.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isActiveSheet) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActiveSheet) excelAccent else barMuted,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                        if (isActiveSheet) {
                                            Box(
                                                modifier = Modifier
                                                    .width(34.dp)
                                                    .height(2.5.dp)
                                                    .background(tabColor, RoundedCornerShape(2.dp))
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { runSheetCmd("home.insertSheet") },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add sheet", tint = barText, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Expand/Collapse Ribbon Drawer handle
                        Surface(
                            color = if (showRibbon) excelAccent.copy(alpha = 0.14f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clickable { showRibbon = !showRibbon }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = activeRibbonTab.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showRibbon) excelAccent else barMuted
                                )
                                Icon(
                                    imageVector = if (showRibbon) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Toggle Excel ribbon",
                                    tint = if (showRibbon) excelAccent else barMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Collapsible Authentic 5-Tab MS Excel Mobile Ribbon Drawer
                    AnimatedVisibility(visible = showRibbon) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(barBg)
                        ) {
                            HorizontalDivider(color = barDivider)
                            // Ribbon Tab Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ExcelRibbonTab.entries.forEach { tab ->
                                    val selected = tab == activeRibbonTab
                                    Surface(
                                        color = if (selected) headerExcelColor else Color.Transparent,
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

                            // Ribbon Tool Commands Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when (activeRibbonTab) {
                                    ExcelRibbonTab.HOME -> {
                                        val activeCell = activeCellSpan?.let {
                                            canvasState.cellViewAt(it.row0.toInt(), it.col0.toInt())
                                        }
                                        RibbonIconTool(Icons.Default.FormatBold, "Bold", activeCell?.bold == true, darkSheet) {
                                            runSheetCmd("home.bold")
                                        }
                                        RibbonIconTool(Icons.Default.FormatItalic, "Italic", activeCell?.italic == true, darkSheet) {
                                            runSheetCmd("home.italic")
                                        }
                                        RibbonIconTool(Icons.Default.FormatUnderlined, "Underline", activeCell?.underline == true, darkSheet) {
                                            runSheetCmd("home.underline")
                                        }
                                        RibbonIconTool(Icons.Default.FormatStrikethrough, "Strike", activeCell?.strike == true, darkSheet) {
                                            runSheetCmd("home.strikethrough")
                                        }
                                        RibbonTextTool("A+", darkSheet) { runSheetCmd("home.increaseFontSize") }
                                        RibbonTextTool("A-", darkSheet) { runSheetCmd("home.decreaseFontSize") }

                                        Box {
                                            RibbonIconTool(Icons.Default.FormatColorFill, "Fill Color", false, darkSheet) {
                                                showFillMenu = true
                                            }
                                            DropdownMenu(expanded = showFillMenu, onDismissRequest = { showFillMenu = false }) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FILL_SWATCHES.chunked(6).forEach { rowSwatches ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            rowSwatches.forEach { (hex, color) ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(26.dp)
                                                                        .background(if (hex == "none") Color.White else color, CircleShape)
                                                                        .border(1.dp, Color.Gray, CircleShape)
                                                                        .clickable {
                                                                            showFillMenu = false
                                                                            runSheetCmd("home.fillColor", mapOf("color" to hex))
                                                                        },
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    if (hex == "none") {
                                                                        Text("∅", fontSize = 11.sp, color = Color.Gray)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Box {
                                            RibbonIconTool(Icons.Default.FormatColorText, "Font Color", false, darkSheet) {
                                                showFontColorMenu = true
                                            }
                                            DropdownMenu(expanded = showFontColorMenu, onDismissRequest = { showFontColorMenu = false }) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FONT_SWATCHES.chunked(6).forEach { rowSwatches ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            rowSwatches.forEach { (hex, color) ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(26.dp)
                                                                        .background(color, CircleShape)
                                                                        .border(1.dp, Color.Gray, CircleShape)
                                                                        .clickable {
                                                                            showFontColorMenu = false
                                                                            runSheetCmd("home.fontColor", mapOf("color" to hex))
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
                                            RibbonIconTool(Icons.Default.BorderAll, "Borders", false, darkSheet) {
                                                showBorderMenu = true
                                            }
                                            DropdownMenu(expanded = showBorderMenu, onDismissRequest = { showBorderMenu = false }) {
                                                listOf(
                                                    "All Borders" to "all",
                                                    "Outside Box" to "outside",
                                                    "Bottom Border" to "bottom",
                                                    "Thick Bottom" to "thickBottom",
                                                    "Clear Borders" to "none"
                                                ).forEach { (label, preset) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            showBorderMenu = false
                                                            runSheetCmd("home.borders", mapOf("preset" to preset))
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        RibbonIconTool(Icons.AutoMirrored.Filled.FormatAlignLeft, "Align Left", activeCell?.align == "l", darkSheet) {
                                            runSheetCmd("home.alignLeft")
                                        }
                                        RibbonIconTool(Icons.Default.FormatAlignCenter, "Align Center", activeCell?.align == "c", darkSheet) {
                                            runSheetCmd("home.alignCenter")
                                        }
                                        RibbonIconTool(Icons.AutoMirrored.Filled.FormatAlignRight, "Align Right", activeCell?.align == "r", darkSheet) {
                                            runSheetCmd("home.alignRight")
                                        }
                                        RibbonIconTool(Icons.Default.VerticalAlignTop, "Top Align", activeCell?.valign == "t", darkSheet) {
                                            runSheetCmd("home.alignTop")
                                        }
                                        RibbonIconTool(Icons.Default.VerticalAlignCenter, "Middle Align", activeCell?.valign == "c", darkSheet) {
                                            runSheetCmd("home.alignMiddle")
                                        }
                                        RibbonIconTool(Icons.Default.VerticalAlignBottom, "Bottom Align", activeCell?.valign == "b", darkSheet) {
                                            runSheetCmd("home.alignBottom")
                                        }
                                        RibbonIconTool(Icons.AutoMirrored.Filled.WrapText, "Wrap Text", activeCell?.wrap == true, darkSheet) {
                                            runSheetCmd("home.wrapText")
                                        }
                                        RibbonIconTool(Icons.AutoMirrored.Filled.FormatIndentIncrease, "Increase Indent", false, darkSheet) {
                                            runSheetCmd("home.increaseIndent")
                                        }
                                        RibbonIconTool(Icons.AutoMirrored.Filled.FormatIndentDecrease, "Decrease Indent", false, darkSheet) {
                                            runSheetCmd("home.decreaseIndent")
                                        }

                                        RibbonPill("Merge", Icons.AutoMirrored.Filled.MergeType, darkSheet) { runSheetCmd("home.mergeCenter") }
                                        RibbonTextTool("Unmerge", darkSheet) { runSheetCmd("home.unmergeCells") }

                                        RibbonTextTool("%", darkSheet) { runSheetCmd("home.percent") }
                                        RibbonTextTool(",", darkSheet) { runSheetCmd("home.comma") }
                                        RibbonTextTool("$", darkSheet) { runSheetCmd("home.accounting") }
                                        RibbonTextTool(".0+", darkSheet) { runSheetCmd("home.increaseDecimal") }
                                        RibbonTextTool(".0-", darkSheet) { runSheetCmd("home.decreaseDecimal") }

                                        Box {
                                            RibbonIconTool(Icons.Default.FormatSize, "Number Format", false, darkSheet) {
                                                showNumFmtMenu = true
                                            }
                                            DropdownMenu(expanded = showNumFmtMenu, onDismissRequest = { showNumFmtMenu = false }) {
                                                listOf("General", "Currency", "Percentage", "Short Date", "Text").forEach { fmt ->
                                                    DropdownMenuItem(
                                                        text = { Text(fmt) },
                                                        onClick = {
                                                            showNumFmtMenu = false
                                                            runSheetCmd("home.numberFormat", mapOf("format" to fmt))
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        RibbonPill("+ Row", Icons.Default.TableRows, darkSheet) { runSheetCmd("home.insertRows") }
                                        RibbonTextTool("- Row", darkSheet) { runSheetCmd("home.deleteRows") }
                                        RibbonTextTool("Hide Row", darkSheet) { runSheetCmd("home.hideRows") }
                                        RibbonPill("+ Col", Icons.Default.ViewColumn, darkSheet) { runSheetCmd("home.insertColumns") }
                                        RibbonTextTool("- Col", darkSheet) { runSheetCmd("home.deleteColumns") }
                                        RibbonTextTool("Hide Col", darkSheet) { runSheetCmd("home.hideColumns") }
                                        val lay = canvasState?.layout
                                        if (lay?.hasHiddenCols == true) {
                                            RibbonTextTool("Unhide Cols", darkSheet) {
                                                val lastCol = SpreadsheetEngine.columnIndexToName((lay.cols - 1).coerceAtLeast(0))
                                                runSheetCmd("home.unhideColumns", mapOf("cols" to "A:$lastCol"))
                                            }
                                        } else {
                                            RibbonTextTool("Unhide Cols", darkSheet) {
                                                val maxC = SpreadsheetEngine.columnIndexToName(((lay?.cols ?: 26) - 1).coerceAtLeast(0))
                                                runSheetCmd("home.unhideColumns", mapOf("cols" to "A:$maxC"))
                                            }
                                        }
                                        if (lay?.hasHiddenRows == true) {
                                            RibbonTextTool("Unhide Rows", darkSheet) {
                                                runSheetCmd("home.unhideRows", mapOf("rows" to "1:${lay.rows}"))
                                            }
                                        }
                                        RibbonTextTool("AutoFit Col", darkSheet) { runSheetCmd("home.autofitColumnWidth") }
                                        RibbonTextTool("AutoFit Row", darkSheet) { runSheetCmd("home.autofitRowHeight") }
                                        RibbonTextTool("Fill ↓", darkSheet) { runSheetCmd("edit.fillDown") }
                                        RibbonTextTool("Fill →", darkSheet) { runSheetCmd("edit.fillRight") }
                                        RibbonPill("Clear Formats", Icons.Default.ClearAll, darkSheet) { runSheetCmd("edit.clearFormats") }
                                    }

                                    ExcelRibbonTab.INSERT -> {
                                        RibbonPill("Charts & Media", Icons.Default.BarChart, darkSheet) { showMediaSheet = true }
                                        RibbonPill("New Sheet", Icons.Default.Add, darkSheet) { runSheetCmd("home.insertSheet") }
                                        RibbonPill("+ Row", Icons.Default.TableRows, darkSheet) { runSheetCmd("home.insertRows") }
                                        RibbonPill("+ Column", Icons.Default.ViewColumn, darkSheet) { runSheetCmd("home.insertColumns") }
                                        RibbonPill("Link", Icons.Default.Link, darkSheet) {
                                            linkInput = activeCellSpan?.let {
                                                canvasState?.cellViewAt(it.row0.toInt(), it.col0.toInt())?.link
                                            }.orEmpty()
                                            showLinkDialog = true
                                        }
                                    }

                                    ExcelRibbonTab.FORMULAS -> {
                                        RibbonPill("fx Library", Icons.Default.Functions, darkSheet) { showFunctionPicker = true }
                                        EXCEL_COMMON_FUNCTIONS.take(5).forEach { fn ->
                                            RibbonTextTool(fn.name, darkSheet) { insertFormulaTemplate(fn) }
                                        }
                                    }

                                    ExcelRibbonTab.DATA -> {
                                        RibbonPill("Sort A→Z", Icons.Default.SortByAlpha, darkSheet) { runSheetCmd("data.sortAscending") }
                                        RibbonTextTool("Sort Z→A", darkSheet) { runSheetCmd("data.sortDescending") }
                                        RibbonPill("Toggle Filter", Icons.Default.FilterAlt, darkSheet) { runSheetCmd("data.filter") }
                                        RibbonTextTool("Filter Col…", darkSheet) {
                                            filterExprInput = ""
                                            showFilterDialog = true
                                        }
                                        RibbonTextTool("Clear Filter", darkSheet) { runSheetCmd("data.clearFilter") }
                                        RibbonTextTool("Remove Duplicates", darkSheet) { runSheetCmd("data.removeDuplicates") }
                                    }

                                    ExcelRibbonTab.VIEW -> {
                                        RibbonIconTool(
                                            icon = if (darkSheet) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            label = if (darkSheet) "Light Sheet" else "Dark Sheet",
                                            active = sheetThemeOverride != null,
                                            darkSheet = darkSheet
                                        ) {
                                            sheetThemeOverride = !darkSheet
                                        }
                                        if (sheetThemeOverride != null) {
                                            RibbonTextTool("Auto Theme", darkSheet) { sheetThemeOverride = null }
                                        }
                                        RibbonTextTool("Freeze Row 1", darkSheet) { runSheetCmd("view.freezeTopRow") }
                                        RibbonTextTool("Freeze Col A", darkSheet) { runSheetCmd("view.freezeFirstColumn") }
                                        RibbonTextTool("Freeze Here", darkSheet) {
                                            runSheetCmd("view.freezePanes", mapOf("cell" to activeCellRef))
                                        }
                                        RibbonTextTool("Unfreeze", darkSheet) { runSheetCmd("view.unfreezePanes") }
                                        RibbonIconTool(
                                            icon = Icons.Default.GridOn,
                                            label = "Gridlines",
                                            active = currentSheet?.gridlines != false,
                                            darkSheet = darkSheet
                                        ) { runSheetCmd("view.gridlines") }

                                        IconButton(onClick = { setZoomPercent(zoomPercent - 20) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = barText, modifier = Modifier.size(18.dp))
                                        }
                                        Surface(
                                            color = if (darkSheet) Color(0xFF232933) else Color(0xFFE8EAED),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .clickable { setZoomPercent(100) }
                                                .testTag("excel_zoom_fit_button")
                                        ) {
                                            Text(
                                                text = "$zoomPercent%",
                                                color = barText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { setZoomPercent(zoomPercent + 20) },
                                            modifier = Modifier.size(32.dp).testTag("excel_zoom_in_button")
                                        ) {
                                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = barText, modifier = Modifier.size(18.dp))
                                        }
                                        listOf(75, 125, 150).forEach { pct ->
                                            RibbonTextTool("$pct%", darkSheet) { setZoomPercent(pct) }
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

    // fx Function Picker Bottom Sheet
    if (showFunctionPicker) {
        ModalBottomSheet(
            onDismissRequest = { showFunctionPicker = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "Insert Function (fx)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EXCEL_GREEN
                    )
                }
                items(EXCEL_COMMON_FUNCTIONS) { fn ->
                    Surface(
                        color = if (darkSheet) Color(0xFF232933) else Color(0xFFF8F9FA),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, barDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { insertFormulaTemplate(fn) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(fn.name, fontWeight = FontWeight.Bold, color = EXCEL_GREEN, fontSize = 14.sp)
                                Text(fn.syntax, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = barMuted)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(fn.description, fontSize = 12.sp, color = barText)
                        }
                    }
                }
            }
        }
    }

    // Charts & Embedded Pictures Modal
    if (showMediaSheet) {
        val pics = canvasState?.pictures?.values?.toList().orEmpty()
        ModalBottomSheet(
            onDismissRequest = { showMediaSheet = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Charts & Embedded Pictures (${sheetCharts.size + pics.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (sheetCharts.isEmpty() && pics.isEmpty()) {
                    item {
                        Text("No embedded charts or pictures on this worksheet.", color = barMuted)
                    }
                }
                items(sheetCharts.size) { idx ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SheetChartCanvas(chart = sheetCharts[idx], modifier = Modifier.fillMaxWidth().height(220.dp).padding(10.dp))
                    }
                }
                items(pics.size) { idx ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = pics[idx].image,
                            contentDescription = "Embedded sheet image ${idx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).padding(8.dp)
                        )
                    }
                }
            }
        }
    }

    // Data Validation Dropdown List Picker (e.g. $G$1 list items)
    if (showValidationPicker && activeValidation != null) {
        val valRule = activeValidation!!
        ModalBottomSheet(
            onDismissRequest = { showValidationPicker = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = valRule.inputTitle.ifBlank { "Select Value for $activeCellRef" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = excelAccent
                    )
                    if (valRule.inputMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(valRule.inputMessage, fontSize = 12.sp, color = barMuted)
                    }
                }
                items(valRule.items) { option ->
                    val isCurrent = option.equals(originalCellInput.trim(), ignoreCase = true)
                    Surface(
                        color = if (isCurrent) excelAccent.copy(alpha = 0.16f) else if (darkSheet) Color(0xFF232933) else Color(0xFFF8F9FA),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isCurrent) excelAccent else barDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showValidationPicker = false
                                formulaInput = option
                                commitCellInput(value = option, moveDown = false)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) excelAccent else barText,
                                fontSize = 14.sp
                            )
                            if (isCurrent) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = excelAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                item {
                    HorizontalDivider(color = barDivider)
                    TextButton(
                        onClick = {
                            showValidationPicker = false
                            inlineEditing = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Edit Text Manually…", color = barMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Validated Dropdown Cell Navigator Sheet (jumps straight to dropdown boxes anywhere on sheet)
    if (showValidationJumpList && canvasState != null) {
        val spans = canvasState.validationSpans
        ModalBottomSheet(
            onDismissRequest = { showValidationJumpList = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            contentColor = barText
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "Dropdown Cells on Sheet (${spans.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = excelAccent
                    )
                    Text(
                        text = "Tap any cell to jump to it and open its list",
                        fontSize = 12.sp,
                        color = barMuted
                    )
                }
                items(spans) { vs ->
                    val anchor = CellSpan(vs.row0, vs.col0, vs.row0, vs.col0)
                    val full = canvasState.layout?.spanAt(vs.row0.toInt(), vs.col0.toInt()) ?: vs
                    val label = formatSpanLabel(full, currentSheet)
                    val previewVal = canvasState.cellViewAt(vs.row0.toInt(), vs.col0.toInt())?.text.orEmpty()
                    Surface(
                        color = if (darkSheet) Color(0xFF232933) else Color(0xFFF8F9FA),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, barDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showValidationJumpList = false
                                canvasState.active = anchor
                                canvasState.selected = full
                                scrollToCell(vs.row0.toInt(), vs.col0.toInt())
                                val info = activeInfo
                                if (info != null) {
                                    scope.launch {
                                        val fetched = runCatching {
                                            ArtefactEngineManager.command {
                                                sheetValidation(info.id, activeSheetIndex.toUInt(), anchor.row0, anchor.col0)
                                            }
                                        }.getOrNull()
                                        if (fetched != null) {
                                            activeValidation = fetched
                                            if (fetched.dropdown && fetched.items.isNotEmpty()) {
                                                showValidationPicker = true
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = excelAccent, fontSize = 13.sp)
                                if (previewVal.isNotBlank()) {
                                    Text(previewVal, color = barText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = excelAccent)
                        }
                    }
                }
            }
        }
    }

    // Go To Cell Dialog (from Name Box tap)
    if (showGoToDialog) {
        AnimatedStudioDialog(
            onDismissRequest = { showGoToDialog = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            title = { Text("Go to Cell", color = barText) },
            text = {
                OutlinedTextField(
                    value = goToInput,
                    onValueChange = { goToInput = it.uppercase(Locale.ROOT) },
                    label = { Text("Cell reference (e.g. A1, C25)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = barText, unfocusedTextColor = barText),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = EXCEL_GREEN),
                    onClick = {
                        val parsed = parseCellReference(goToInput)
                        showGoToDialog = false
                        if (parsed != null) {
                            val cs = canvasState ?: return@Button
                            val maxR = ((cs.layout?.rows ?: 1) - 1).coerceAtLeast(0)
                            val maxC = ((cs.layout?.cols ?: 1) - 1).coerceAtLeast(0)
                            val r = parsed.first.coerceIn(0, maxR)
                            val c = parsed.second.coerceIn(0, maxC)
                            cs.choose(CellSpan(r.toUInt(), c.toUInt(), r.toUInt(), c.toUInt()))
                            scrollToCell(r, c)
                        }
                    }
                ) { Text("Go", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showGoToDialog = false }) { Text("Cancel", color = barMuted) }
            }
        )
    }

    // Insert Hyperlink Dialog
    if (showLinkDialog) {
        AnimatedStudioDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            title = { Text("Hyperlink for $activeCellRef", color = barText) },
            text = {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    label = { Text("https://... (blank removes link)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = barText, unfocusedTextColor = barText),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = EXCEL_GREEN),
                    onClick = {
                        showLinkDialog = false
                        val trimmed = linkInput.trim()
                        val params = if (trimmed.isEmpty()) {
                            mapOf("cell" to activeCellRef, "remove" to true)
                        } else {
                            mapOf("cell" to activeCellRef, "target" to trimmed)
                        }
                        runSheetCmd("insert.link", params)
                    }
                ) { Text("Apply", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = barMuted) }
            }
        )
    }

    // Column AutoFilter Dialog (Filter by values or condition on active column)
    if (showFilterDialog) {
        val colIdx = activeCellSpan?.col0?.toInt() ?: 0
        val colName = SpreadsheetEngine.columnIndexToName(colIdx)
        AnimatedStudioDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = if (darkSheet) Color(0xFF1A1F26) else Color.White,
            title = { Text("Filter Column $colName", color = barText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter exact values separated by commas (e.g. 30, 44) or a condition (e.g. >30). Leave blank to clear column filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = barMuted
                    )
                    OutlinedTextField(
                        value = filterExprInput,
                        onValueChange = { filterExprInput = it },
                        label = { Text("Filter criteria") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = barText, unfocusedTextColor = barText),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = EXCEL_GREEN),
                    onClick = {
                        showFilterDialog = false
                        val raw = filterExprInput.trim()
                        val params: Map<String, Any?> = when {
                            raw.isEmpty() -> mapOf("column" to colName, "clear" to true)
                            raw.startsWith(">=") || raw.startsWith("<=") || raw.startsWith("<>") -> {
                                val op = raw.take(2)
                                val v = raw.drop(2).trim()
                                mapOf("column" to colName, "custom" to mapOf("op" to op, "value" to (v.toDoubleOrNull() ?: v)))
                            }
                            raw.startsWith(">") || raw.startsWith("<") || raw.startsWith("=") -> {
                                val op = raw.take(1)
                                val v = raw.drop(1).trim()
                                mapOf("column" to colName, "custom" to mapOf("op" to op, "value" to (v.toDoubleOrNull() ?: v)))
                            }
                            else -> {
                                val vals = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { it.toDoubleOrNull() ?: it }
                                mapOf("column" to colName, "values" to vals, "blanks" to false)
                            }
                        }
                        runSheetCmd("data.filterBy", params)
                    }
                ) { Text("Apply", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Cancel", color = barMuted) }
            }
        )
    }

    if (passwordPromptVisible) {
        AnimatedStudioDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF1A1F26),
            title = { Text("Password Required", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password to open ${source.displayName}", color = Color(0xFFB0BEC5), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = passwordError != null,
                        supportingText = passwordError?.let { msg -> { Text(msg, color = Color(0xFFF28B82)) } },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { cachedFile?.let { f -> scope.launch { openBook(f, passwordInput) } } }) {
                    Text("Unlock", color = excelAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFB0BEC5)) }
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
                    activeInfo?.let { info ->
                        scope.launch {
                            docInfo = runCatching { ArtefactEngineManager.documentInfo(info.id) }.getOrNull() ?: info
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun RibbonIconTool(
    icon: ImageVector,
    label: String,
    active: Boolean,
    darkSheet: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        active -> EXCEL_GREEN.copy(alpha = 0.2f)
        darkSheet -> Color(0xFF232933)
        else -> Color(0xFFEDEFF2)
    }
    val tint = when {
        active && darkSheet -> Color(0xFF56D364)
        active -> EXCEL_GREEN
        darkSheet -> Color.White
        else -> Color(0xFF1F2328)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = if (active) BorderStroke(1.dp, EXCEL_GREEN) else null,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RibbonTextTool(
    text: String,
    darkSheet: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (darkSheet) Color(0xFF232933) else Color(0xFFEDEFF2),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (darkSheet) Color.White else Color(0xFF1F2328),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun RibbonPill(
    label: String,
    icon: ImageVector,
    darkSheet: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (darkSheet) Color(0xFF232933) else Color(0xFFEDEFF2),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (darkSheet) Color(0xFF56D364) else EXCEL_GREEN,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (darkSheet) Color.White else Color(0xFF1F2328)
            )
        }
    }
}

private fun parseCellReference(input: String): Pair<Int, Int>? {
    val clean = input.trim().uppercase(Locale.ROOT).replace("$", "")
    val match = Regex("^([A-Z]{1,3})(\\d+)$").matchEntire(clean) ?: return null
    val colStr = match.groupValues[1]
    val rowNum = match.groupValues[2].toIntOrNull()?.minus(1) ?: return null
    var col = 0
    for (ch in colStr) {
        col = col * 26 + (ch - 'A' + 1)
    }
    return rowNum.coerceAtLeast(0) to (col - 1).coerceAtLeast(0)
}

internal fun parseFormulaReferences(formula: String, currentSheetName: String?): List<FormulaRefHighlight> {
    if (!formula.startsWith("=")) return emptyList()
    // Strip string literals like "SUBGRADE TOP" so text inside quotes isn't misparsed as a ref
    val masked = buildString(formula.length) {
        var inQuote = false
        for (ch in formula) {
            if (ch == '"') {
                inQuote = !inQuote
                append(' ')
            } else if (inQuote) {
                append(' ')
            } else {
                append(ch)
            }
        }
    }
    val regex = Regex("(?:(?:'([^']+)'|([A-Za-z0-9_]+))!)?(\\\$?[A-Za-z]{1,3}\\\$?\\d+(?::\\\$?[A-Za-z]{1,3}\\\$?\\d+)?)")
    val out = mutableListOf<FormulaRefHighlight>()
    val seen = HashSet<String>()
    for (m in regex.findAll(masked)) {
        val sheetPrefix = (m.groupValues[1].ifEmpty { m.groupValues[2] }).trim()
        if (sheetPrefix.isNotEmpty() && !sheetPrefix.equals(currentSheetName.orEmpty(), ignoreCase = true)) {
            continue
        }
        val refToken = m.groupValues[3]
        if (!seen.add(refToken.uppercase(Locale.ROOT))) continue
        val parts = refToken.split(':')
        val start = parseCellReference(parts[0]) ?: continue
        val end = if (parts.size > 1) (parseCellReference(parts[1]) ?: start) else start
        val span = CellSpan(
            row0 = min(start.first, end.first).toUInt(),
            col0 = min(start.second, end.second).toUInt(),
            row1 = max(start.first, end.first).toUInt(),
            col1 = max(start.second, end.second).toUInt()
        )
        val color = FORMULA_REF_PALETTE[out.size % FORMULA_REF_PALETTE.size]
        out.add(FormulaRefHighlight(label = refToken, span = span, color = color))
        if (out.size >= 16) break
    }
    return out
}

@Composable
private fun SheetChartCanvas(
    chart: SheetChart,
    modifier: Modifier = Modifier
) {
    val prims = remember(chart.prims) { runCatching { JSONArray(chart.prims) }.getOrNull() ?: JSONArray() }
    val textMeasurer = rememberTextMeasurer()
    val chartW = chart.width.coerceAtLeast(1f)
    val chartH = chart.height.coerceAtLeast(1f)

    Canvas(modifier = modifier) {
        val sx = size.width / chartW
        val sy = size.height / chartH
        for (i in 0 until prims.length()) {
            val obj = prims.optJSONObject(i) ?: continue
            when {
                obj.has("Rect") -> {
                    val r = obj.optJSONObject("Rect") ?: continue
                    val fill = parseChartColor(r.optString("fill"))
                    val x = r.optDouble("x").toFloat() * sx
                    val y = r.optDouble("y").toFloat() * sy
                    val w = r.optDouble("w").toFloat() * sx
                    val h = r.optDouble("h").toFloat() * sy
                    if (fill != null) {
                        drawRect(color = fill, topLeft = Offset(x, y), size = Size(w, h))
                    }
                    parseChartColor(r.optString("stroke"))?.let { st ->
                        drawRect(color = st, topLeft = Offset(x, y), size = Size(w, h), style = Stroke(width = 1.5f))
                    }
                }
                obj.has("Line") -> {
                    val l = obj.optJSONObject("Line") ?: continue
                    val color = parseChartColor(l.optString("stroke")) ?: Color.DarkGray
                    drawLine(
                        color = color,
                        start = Offset(l.optDouble("x1").toFloat() * sx, l.optDouble("y1").toFloat() * sy),
                        end = Offset(l.optDouble("x2").toFloat() * sx, l.optDouble("y2").toFloat() * sy),
                        strokeWidth = (l.optDouble("width", 1.5).toFloat() * sx).coerceAtLeast(1.5f)
                    )
                }
                obj.has("Wedge") -> {
                    val w = obj.optJSONObject("Wedge") ?: continue
                    val fill = parseChartColor(w.optString("fill")) ?: Color(0xFF4285F4)
                    val cx = w.optDouble("cx").toFloat() * sx
                    val cy = w.optDouble("cy").toFloat() * sy
                    val r = w.optDouble("r").toFloat() * min(sx, sy)
                    drawArc(
                        color = fill,
                        startAngle = w.optDouble("start_deg").toFloat(),
                        sweepAngle = w.optDouble("sweep_deg").toFloat(),
                        useCenter = true,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f)
                    )
                }
                obj.has("Text") -> {
                    val t = obj.optJSONObject("Text") ?: continue
                    val txt = t.optString("text")
                    if (txt.isNotBlank()) {
                        val color = parseChartColor(t.optString("color")) ?: Color.Black
                        val measured = textMeasurer.measure(
                            AnnotatedString(txt),
                            style = TextStyle(color = color, fontSize = 10.sp)
                        )
                        drawText(
                            measured,
                            topLeft = Offset(
                                (t.optDouble("x").toFloat() * sx).coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                                (t.optDouble("y").toFloat() * sy).coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun parseChartColor(raw: String): Color? {
    val s = raw.trim().removePrefix("#")
    if (s.isEmpty() || s == "null") return null
    val parsed = s.toLongOrNull(16) ?: return null
    return when (s.length) {
        6 -> Color((0xFF000000L or parsed).toInt())
        8 -> Color(parsed.toInt())
        else -> null
    }
}

private fun formatStat(v: Double): String {
    return if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
}

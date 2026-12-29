package com.animesh.anix.drive.ui.viewer

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chethan616.clearpdf.core.CellEdge
import com.chethan616.clearpdf.core.CellSpan
import com.chethan616.clearpdf.core.CellView
import com.chethan616.clearpdf.core.SheetInfo
import com.chethan616.clearpdf.core.SheetValidationInfo
import com.animesh.anix.drive.engine.ArtefactEngineManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal const val CANVAS_BLOCK_ROWS = 100
internal const val CANVAS_BLOCK_COLS = 26
private const val SHEET_PT_TO_DP_SCALE = 1.25f
// Calibri-to-Roboto metric factor relative to 1.25x column geometry so fit headers/numbers don't clip
private const val CELL_FONT_SCALE = 1.06f
private const val HEADER_ROW_WIDTH_DP = 42f
private const val HEADER_COL_HEIGHT_DP = 26f

internal val EXCEL_GREEN = Color(0xFF107C41)
internal val EXCEL_GREEN_DARK = Color(0xFF2EA043)

internal data class FormulaRefHighlight(
    val label: String,
    val span: CellSpan,
    val color: Color
)

internal data class SheetGridPalette(
    val isDark: Boolean,
    val surface: Color,
    val headerBg: Color,
    val headerBorder: Color,
    val headerText: Color,
    val activeHeaderBg: Color,
    val activeHeaderText: Color,
    val gridLine: Color,
    val ink: Color,
    val accent: Color,
    val freezeLine: Color
) {
    companion object {
        fun forMode(dark: Boolean, amoled: Boolean = false, themeAccent: Color = Color.Unspecified): SheetGridPalette {
            val baseAccent = if (themeAccent != Color.Unspecified) themeAccent else if (dark) EXCEL_GREEN_DARK else EXCEL_GREEN
            return when {
                dark && amoled -> SheetGridPalette(
                    isDark = true,
                    surface = Color(0xFF000000),
                    headerBg = Color(0xFF0E1116),
                    headerBorder = Color(0xFF262C36),
                    headerText = Color(0xFF9AA0A6),
                    activeHeaderBg = baseAccent.copy(alpha = 0.24f),
                    activeHeaderText = lerp(baseAccent, Color.White, 0.35f),
                    gridLine = Color(0xFF1F242E),
                    ink = Color(0xFFE6EDF3),
                    accent = lerp(baseAccent, Color.White, 0.15f),
                    freezeLine = Color(0xFF6E7681)
                )
                dark -> SheetGridPalette(
                    isDark = true,
                    surface = Color(0xFF12151B),
                    headerBg = Color(0xFF1B2028),
                    headerBorder = Color(0xFF2E3542),
                    headerText = Color(0xFF9AA0A6),
                    activeHeaderBg = baseAccent.copy(alpha = 0.22f),
                    activeHeaderText = lerp(baseAccent, Color.White, 0.35f),
                    gridLine = Color(0xFF2A303B),
                    ink = Color(0xFFE6EDF3),
                    accent = lerp(baseAccent, Color.White, 0.12f),
                    freezeLine = Color(0xFF6E7681)
                )
                else -> SheetGridPalette(
                    isDark = false,
                    surface = Color(0xFFFFFFFF),
                    headerBg = Color(0xFFF3F2F1),
                    headerBorder = Color(0xFFD2D0CE),
                    headerText = Color(0xFF484644),
                    activeHeaderBg = baseAccent.copy(alpha = 0.16f),
                    activeHeaderText = baseAccent,
                    gridLine = Color(0xFFE1DFDD),
                    ink = Color(0xFF201F1E),
                    accent = baseAccent,
                    freezeLine = Color(0xFF8A8886)
                )
            }
        }
    }
}

internal data class SheetPictureRender(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val image: ImageBitmap
)

internal class SheetLayoutModel(
    val info: SheetInfo,
    val rows: Int,
    val cols: Int,
    val colX: FloatArray,
    val rowY: FloatArray,
    val hiddenCols: BooleanArray,
    val hiddenRows: BooleanArray,
    val merges: List<CellSpan>
) {
    val hasHiddenCols: Boolean = hiddenCols.any { it }
    val hasHiddenRows: Boolean = hiddenRows.any { it }

    private val mergeLookup: Map<Pair<Int, Int>, CellSpan> = buildMap {
        for (m in merges) {
            val r0 = m.row0.toInt()
            val c0 = m.col0.toInt()
            val r1 = min(m.row1.toInt(), rows - 1)
            val c1 = min(m.col1.toInt(), cols - 1)
            for (r in r0..r1) {
                for (c in c0..c1) {
                    put(r to c, m)
                }
            }
        }
    }

    fun spanAt(row: Int, col: Int): CellSpan? = mergeLookup[row to col]

    /** Binary search skipping 0-width/height hidden tracks cleanly. */
    fun indexAt(axes: FloatArray, pt: Float): Int {
        if (axes.size < 2) return 0
        val maxIdx = axes.size - 2
        if (pt <= 0f) {
            for (i in 0..maxIdx) if (axes[i + 1] > axes[i]) return i
            return 0
        }
        if (pt >= axes[maxIdx + 1]) {
            for (i in maxIdx downTo 0) if (axes[i + 1] > axes[i]) return i
            return maxIdx
        }
        var lo = 0
        var hi = maxIdx
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (axes[mid + 1] <= pt) lo = mid + 1 else hi = mid
        }
        if (axes[lo] < axes[lo + 1]) return lo
        for (i in lo..maxIdx) if (axes[i] < axes[i + 1]) return i
        for (i in lo downTo 0) if (axes[i] < axes[i + 1]) return i
        return lo.coerceIn(0, maxIdx)
    }

    fun nextVisibleRow(from: Int, delta: Int): Int {
        if (rows <= 0) return 0
        val start = from.coerceIn(0, rows - 1)
        var r = (start + delta).coerceIn(0, rows - 1)
        val step = if (delta >= 0) 1 else -1
        while (r in 0 until rows && hiddenRows[r]) {
            r += step
        }
        return if (r in 0 until rows) r else start
    }
}

internal class SheetDrawCell(
    val row: Int,
    val col: Int,
    val r0: Int,
    val c0: Int,
    val r1: Int,
    val c1: Int,
    val covered: Boolean,
    val isMerged: Boolean,
    val edges: Int,
    val view: CellView
) {
    companion object {
        const val LEFT = 1
        const val TOP = 2
        const val RIGHT = 4
        const val BOTTOM = 8
    }
}

private class SheetTextCache(private val measurer: TextMeasurer) {
    private val map = HashMap<Long, TextLayoutResult>(1536)

    fun measure(
        cell: CellView,
        styleKey: Int,
        color: Color,
        wrapWidthPx: Int,
        fontScale: Float
    ): TextLayoutResult? {
        if (cell.text.isEmpty()) return null
        val key = (cell.row.toLong() shl 40) xor
            (cell.col.toLong() shl 26) xor
            (styleKey.toLong() shl 14) xor
            (wrapWidthPx.toLong() shl 3) xor
            cell.text.hashCode().toLong()
        map[key]?.let { return it }

        val decor = buildList {
            if (cell.underline) add(TextDecoration.Underline)
            if (cell.strike) add(TextDecoration.LineThrough)
        }.let { if (it.isEmpty()) TextDecoration.None else TextDecoration.combine(it) }

        val fontFamily = when (cell.face.toInt()) {
            1 -> FontFamily.Serif
            2 -> FontFamily.Monospace
            else -> FontFamily.SansSerif
        }
        val textAlign = when (cell.align) {
            "r" -> TextAlign.End
            "c" -> TextAlign.Center
            else -> TextAlign.Start
        }
        val pt = (cell.size.coerceIn(7f, 36f) * CELL_FONT_SCALE)
        val style = TextStyle(
            color = color,
            fontSize = (pt / fontScale).sp,
            fontWeight = if (cell.bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (cell.italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = decor,
            fontFamily = fontFamily,
            textAlign = textAlign
        )
        val result = measurer.measure(
            text = AnnotatedString(cell.text),
            style = style,
            softWrap = wrapWidthPx > 0,
            overflow = TextOverflow.Clip,
            maxLines = if (wrapWidthPx > 0) 6 else 1,
            constraints = if (wrapWidthPx > 0) Constraints(maxWidth = wrapWidthPx) else Constraints()
        )
        if (map.size > 4096) map.clear()
        map[key] = result
        return result
    }
}

@Stable
internal class SheetCanvasState(
    val docId: ULong,
    val sheetIndex: Int
) {
    var layout by mutableStateOf<SheetLayoutModel?>(null)
    var pan by mutableStateOf(Offset.Zero)
    var scale by mutableFloatStateOf(1f)
    var viewport by mutableStateOf(IntSize.Zero)

    var active by mutableStateOf<CellSpan?>(CellSpan(0u, 0u, 0u, 0u))
    var selected by mutableStateOf<CellSpan?>(CellSpan(0u, 0u, 0u, 0u))
    var isFillMode by mutableStateOf(false)
    var fillPreview by mutableStateOf<CellSpan?>(null)
    var hits by mutableStateOf<List<CellSpan>>(emptyList())
    var hitIndex by mutableIntStateOf(0)

    var liveColWidthOverride by mutableStateOf<Pair<Int, Float>?>(null)
    var liveRowHeightOverride by mutableStateOf<Pair<Int, Float>?>(null)

    var blockRevision by mutableIntStateOf(0)
    val blocks = HashMap<Pair<Int, Int>, List<SheetDrawCell>>()
    val nonEmptyCells = HashSet<Pair<Int, Int>>()
    var validationSpans by mutableStateOf<List<CellSpan>>(emptyList())
    val pictures = mutableStateMapOf<Int, SheetPictureRender>()
    private val inFlight = HashSet<Pair<Int, Int>>()

    val isMultiOrSpecialRange: Boolean
        get() {
            val s = selected ?: return false
            return s.row0 != s.row1 || s.col0 != s.col1
        }

    fun choose(span: CellSpan?) {
        active = span
        selected = span
        fillPreview = null
    }

    fun cellViewAt(row: Int, col: Int): CellView? {
        val br = row / CANVAS_BLOCK_ROWS
        val bc = col / CANVAS_BLOCK_COLS
        val list = blocks[br to bc] ?: return null
        return list.firstOrNull { it.row == row && it.col == col }?.view
    }

    suspend fun loadLayout(info: SheetInfo, clearBlocks: Boolean) {
        val targetRows = max(info.rows.toInt() + 25, 60).coerceAtMost(1_048_576)
        val targetCols = max(info.cols.toInt() + 8, 26).coerceAtMost(16_384)
        val axes = runCatching {
            ArtefactEngineManager.command {
                sheetAxes(docId, sheetIndex.toUInt(), 0u, targetRows.toUInt(), 0u, targetCols.toUInt())
            }
        }.getOrNull() ?: return
        val merges = runCatching {
            ArtefactEngineManager.command { sheetMerges(docId, sheetIndex.toUInt()) }
        }.getOrDefault(emptyList())
        validationSpans = runCatching {
            ArtefactEngineManager.command { sheetValidationCells(docId, sheetIndex.toUInt()) }
        }.getOrDefault(emptyList())

        val hiddenCols = BooleanArray(targetCols)
        val colX = FloatArray(targetCols + 1)
        var accX = 0f
        for (c in 0 until targetCols) {
            colX[c] = accX
            val rawW = axes.colWidths.getOrElse(c) { 64f }
            if (rawW <= 0.05f) {
                hiddenCols[c] = true
            } else {
                accX += rawW.coerceIn(4f, 520f) * SHEET_PT_TO_DP_SCALE
            }
        }
        colX[targetCols] = accX

        val hiddenRows = BooleanArray(targetRows)
        val rowY = FloatArray(targetRows + 1)
        var accY = 0f
        for (r in 0 until targetRows) {
            rowY[r] = accY
            val rawH = axes.rowHeights.getOrElse(r) { 18f }
            if (rawH <= 0.05f) {
                hiddenRows[r] = true
            } else {
                accY += rawH.coerceIn(4f, 400f) * SHEET_PT_TO_DP_SCALE
            }
        }
        rowY[targetRows] = accY

        if (clearBlocks) {
            blocks.clear()
            nonEmptyCells.clear()
            inFlight.clear()
        }
        layout = SheetLayoutModel(info, targetRows, targetCols, colX, rowY, hiddenCols, hiddenRows, merges)
        blockRevision++

        val pics = runCatching {
            ArtefactEngineManager.command { sheetPictures(docId, sheetIndex.toUInt()) }
        }.getOrDefault(emptyList())
        pictures.clear()
        pics.forEachIndexed { idx, p ->
            val bmp = BitmapFactory.decodeByteArray(p.data, 0, p.data.size)
            if (bmp != null) {
                pictures[idx] = SheetPictureRender(
                    x = p.x * SHEET_PT_TO_DP_SCALE,
                    y = p.y * SHEET_PT_TO_DP_SCALE,
                    width = p.width * SHEET_PT_TO_DP_SCALE,
                    height = p.height * SHEET_PT_TO_DP_SCALE,
                    image = bmp.asImageBitmap()
                )
            }
        }
    }

    suspend fun loadBlock(br: Int, bc: Int) {
        val lay = layout ?: return
        val key = br to bc
        if (blocks.containsKey(key) || !inFlight.add(key)) return
        val r0 = br * CANVAS_BLOCK_ROWS
        val c0 = bc * CANVAS_BLOCK_COLS
        if (r0 >= lay.rows || c0 >= lay.cols) {
            inFlight.remove(key)
            return
        }
        val rCount = min(CANVAS_BLOCK_ROWS, lay.rows - r0)
        val cCount = min(CANVAS_BLOCK_COLS, lay.cols - c0)
        val cells = runCatching {
            ArtefactEngineManager.command {
                sheetCells(docId, sheetIndex.toUInt(), r0.toUInt(), rCount.toUInt(), c0.toUInt(), cCount.toUInt())
            }
        }.getOrNull()
        inFlight.remove(key)
        if (cells != null) {
            val mapped = cells.map { cv ->
                val r = cv.row.toInt()
                val c = cv.col.toInt()
                if (cv.text.isNotEmpty()) {
                    nonEmptyCells.add(r to c)
                }
                val span = lay.spanAt(r, c)
                val rStart = span?.row0?.toInt() ?: r
                val cStart = span?.col0?.toInt() ?: c
                val rEnd = min(span?.row1?.toInt() ?: r, lay.rows - 1)
                val cEnd = min(span?.col1?.toInt() ?: c, lay.cols - 1)
                val covered = span != null && (r != rStart || c != cStart)
                var edges = 0
                if (cv.left.weight > 0u && c == cStart) edges = edges or SheetDrawCell.LEFT
                if (cv.top.weight > 0u && r == rStart) edges = edges or SheetDrawCell.TOP
                if (cv.right.weight > 0u && c == cEnd) edges = edges or SheetDrawCell.RIGHT
                if (cv.bottom.weight > 0u && r == rEnd) edges = edges or SheetDrawCell.BOTTOM
                SheetDrawCell(r, c, rStart, cStart, rEnd, cEnd, covered, span != null, edges, cv)
            }
            blocks[key] = mapped
            blockRevision++
        }
    }
}

internal fun computeClampedValidationBadgeRect(
    cellLeft: Float,
    cellTop: Float,
    cellRight: Float,
    cellBottom: Float,
    visLeftBound: Float,
    visRightBound: Float,
    visTopBound: Float,
    visBottomBound: Float,
    badgeSizePx: Float,
    marginPx: Float
): Rect? {
    val visLeft = max(cellLeft, visLeftBound)
    val visRight = min(cellRight, visRightBound)
    val visTop = max(cellTop, visTopBound)
    val visBottom = min(cellBottom, visBottomBound)
    if (visRight - visLeft < badgeSizePx * 0.7f || visBottom - visTop < badgeSizePx * 0.55f) {
        return null
    }
    val left = (visRight - badgeSizePx - marginPx).coerceIn(visLeft, max(visLeft, visRight - badgeSizePx))
    val cellH = (cellBottom - cellTop).coerceAtLeast(badgeSizePx)
    val top = (cellTop + (cellH - badgeSizePx) * 0.5f)
        .coerceIn(visTop, max(visTop, visBottom - badgeSizePx))
    return Rect(left, top, left + badgeSizePx, top + badgeSizePx)
}

@Composable
internal fun ArtefactSheetCanvas(
    state: SheetCanvasState,
    palette: SheetGridPalette,
    inlineEditing: Boolean,
    inlineEditText: String,
    formulaRefs: List<FormulaRefHighlight>,
    activeValidation: SheetValidationInfo?,
    onOpenValidationForCell: (CellSpan) -> Unit,
    onInlineEditTextChange: (String) -> Unit,
    onCommitInlineEdit: () -> Unit,
    onSelect: (activeCell: CellSpan, fullRange: CellSpan, openInlineIfAlreadySelected: Boolean) -> Unit,
    onAutoFill: (source: CellSpan, target: CellSpan) -> Unit,
    onResizeAxis: (isColumn: Boolean, index: Int, targetPt: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val lay = state.layout
    if (lay == null) {
        Box(modifier = modifier.fillMaxSize().background(palette.surface))
        return
    }

    val density = LocalDensity.current
    val px = density.density
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer(cacheSize = 256)
    val texts = remember(lay, measurer, palette.isDark, density.fontScale) { SheetTextCache(measurer) }
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnOpenValidation by rememberUpdatedState(onOpenValidationForCell)
    val latestOnAutoFill by rememberUpdatedState(onAutoFill)
    val latestOnResize by rememberUpdatedState(onResizeAxis)
    val latestInlineEditing by rememberUpdatedState(inlineEditing)

    fun clampPan(rawPan: Offset, s: Float): Offset {
        val vp = state.viewport
        if (vp.width <= 0 || vp.height <= 0) return Offset.Zero
        val k = px * s
        val headW = HEADER_ROW_WIDTH_DP * min(px * s, px * 1.45f)
        val headH = HEADER_COL_HEIGHT_DP * min(px * s, px * 1.45f)
        val totalW = lay.colX[lay.cols] * k
        val totalH = lay.rowY[lay.rows] * k
        val minX = min(0f, vp.width - headW - totalW - 96f * px)
        val minY = min(0f, vp.height - headH - totalH - 140f * px)
        return Offset(rawPan.x.coerceIn(minX, 0f), rawPan.y.coerceIn(minY, 0f))
    }

    // Load visible blocks dynamically on pan / zoom / revision reset
    LaunchedEffect(lay, state.blockRevision) {
        snapshotFlow { Triple(state.pan, state.scale, state.viewport) }
            .distinctUntilChanged()
            .collect { (pan, s, vp) ->
                if (vp.width <= 0 || vp.height <= 0) return@collect
                val k = px * s
                val leftPt = (-pan.x / k).coerceAtLeast(0f)
                val rightPt = ((vp.width - pan.x) / k).coerceAtLeast(leftPt)
                val topPt = (-pan.y / k).coerceAtLeast(0f)
                val bottomPt = ((vp.height - pan.y) / k).coerceAtLeast(topPt)

                val c0 = lay.indexAt(lay.colX, leftPt) / CANVAS_BLOCK_COLS
                val c1 = lay.indexAt(lay.colX, rightPt) / CANVAS_BLOCK_COLS
                val r0 = lay.indexAt(lay.rowY, topPt) / CANVAS_BLOCK_ROWS
                val r1 = lay.indexAt(lay.rowY, bottomPt) / CANVAS_BLOCK_ROWS
                val frMax = max(0, (lay.info.frozenRows.toInt() - 1) / CANVAS_BLOCK_ROWS)
                val fcMax = max(0, (lay.info.frozenCols.toInt() - 1) / CANVAS_BLOCK_COLS)

                for (br in 0..frMax) for (bc in c0..c1 + 1) state.loadBlock(br, bc)
                for (br in r0..r1 + 1) for (bc in 0..fcMax) state.loadBlock(br, bc)
                for (br in r0..r1 + 1) {
                    for (bc in c0..c1 + 1) {
                        state.loadBlock(br, bc)
                    }
                }
            }
    }

    // Scroll search hits into view
    LaunchedEffect(state.hitIndex, state.hits, lay) {
        val hit = state.hits.getOrNull(state.hitIndex) ?: return@LaunchedEffect
        val k = px * state.scale
        val r = hit.row0.toInt().coerceIn(0, lay.rows - 1)
        val c = hit.col0.toInt().coerceIn(0, lay.cols - 1)
        val fr = min(lay.info.frozenRows.toInt(), lay.rows)
        val fc = min(lay.info.frozenCols.toInt(), lay.cols)
        val x = if (c < fc) state.pan.x else -(lay.colX[c] - lay.colX[fc]) * k + 32f * px
        val y = if (r < fr) state.pan.y else -(lay.rowY[r] - lay.rowY[fr]) * k + 32f * px
        state.pan = clampPan(Offset(x, y), state.scale)
        state.choose(hit)
    }

    fun headerMetrics(s: Float): Pair<Float, Float> {
        val hk = min(px * s, px * 1.45f)
        return HEADER_ROW_WIDTH_DP * hk to HEADER_COL_HEIGHT_DP * hk
    }

    fun cellAt(pos: Offset): CellSpan? {
        val k = px * state.scale
        val (headW, headH) = headerMetrics(state.scale)
        if (pos.x < headW || pos.y < headH) return null
        val fr = min(lay.info.frozenRows.toInt(), lay.rows)
        val fc = min(lay.info.frozenCols.toInt(), lay.cols)
        val gx = pos.x - headW
        val gy = pos.y - headH
        val frozenW = lay.colX[fc] * k
        val frozenH = lay.rowY[fr] * k
        val ptX = if (gx < frozenW) gx / k else (gx - state.pan.x) / k
        val ptY = if (gy < frozenH) gy / k else (gy - state.pan.y) / k
        val col = lay.indexAt(lay.colX, ptX)
        val row = lay.indexAt(lay.rowY, ptY)
        return lay.spanAt(row, col) ?: CellSpan(row.toUInt(), col.toUInt(), row.toUInt(), col.toUInt())
    }

    fun headingAt(pos: Offset): CellSpan? {
        val k = px * state.scale
        val (headW, headH) = headerMetrics(state.scale)
        val fr = min(lay.info.frozenRows.toInt(), lay.rows)
        val fc = min(lay.info.frozenCols.toInt(), lay.cols)
        if (pos.x < headW && pos.y >= headH) {
            val gy = pos.y - headH
            val ptY = if (gy < lay.rowY[fr] * k) gy / k else (gy - state.pan.y) / k
            val row = lay.indexAt(lay.rowY, ptY)
            return CellSpan(row.toUInt(), 0u, row.toUInt(), (lay.cols - 1).toUInt())
        }
        if (pos.y < headH && pos.x >= headW) {
            val gx = pos.x - headW
            val ptX = if (gx < lay.colX[fc] * k) gx / k else (gx - state.pan.x) / k
            val col = lay.indexAt(lay.colX, ptX)
            return CellSpan(0u, col.toUInt(), (lay.rows - 1).toUInt(), col.toUInt())
        }
        return null
    }

    fun cellCornerPx(row: Int, col: Int): Offset {
        val k = px * state.scale
        val (headW, headH) = headerMetrics(state.scale)
        val fr = min(lay.info.frozenRows.toInt(), lay.rows)
        val fc = min(lay.info.frozenCols.toInt(), lay.cols)
        val c = col.coerceIn(0, lay.cols)
        val r = row.coerceIn(0, lay.rows)
        val x = headW + lay.colX[c] * k + (if (c >= fc) state.pan.x else 0f)
        val y = headH + lay.rowY[r] * k + (if (r >= fr) state.pan.y else 0f)
        return Offset(x, y)
    }

    fun validationBadgeRectFor(span: CellSpan): Rect? {
        if (state.viewport.width <= 0 || state.viewport.height <= 0) return null
        val r0 = span.row0.toInt().coerceIn(0, lay.rows - 1)
        val c0 = span.col0.toInt().coerceIn(0, lay.cols - 1)
        val full = lay.spanAt(r0, c0) ?: span
        val mr0 = full.row0.toInt().coerceIn(0, lay.rows - 1)
        val mc0 = full.col0.toInt().coerceIn(0, lay.cols - 1)
        val mr1 = min(full.row1.toInt(), lay.rows - 1)
        val mc1 = min(full.col1.toInt(), lay.cols - 1)
        val tl = cellCornerPx(mr0, mc0)
        val br = cellCornerPx(mr1 + 1, mc1 + 1)
        val k = px * state.scale
        val (headW, headH) = headerMetrics(state.scale)
        val fr = min(lay.info.frozenRows.toInt(), lay.rows)
        val fc = min(lay.info.frozenCols.toInt(), lay.cols)
        val visLeftBound = if (mc0 >= fc) headW + lay.colX[fc] * k else headW
        val visTopBound = if (mr0 >= fr) headH + lay.rowY[fr] * k else headH
        val rightEdgeInset = if (mc1 >= fc) 12f * px else 0f
        val badgeSizePx = (22f * px * state.scale.coerceIn(0.85f, 1.25f))
        return computeClampedValidationBadgeRect(
            cellLeft = tl.x,
            cellTop = tl.y,
            cellRight = br.x,
            cellBottom = br.y,
            visLeftBound = visLeftBound,
            visRightBound = state.viewport.width.toFloat() - rightEdgeInset,
            visTopBound = visTopBound,
            visBottomBound = state.viewport.height.toFloat(),
            badgeSizePx = badgeSizePx,
            marginPx = 3f * px
        )
    }

    fun isValidatedCell(cell: CellSpan): Boolean {
        val r = cell.row0
        val c = cell.col0
        return state.validationSpans.any { vs -> r in vs.row0..vs.row1 && c in vs.col0..vs.col1 }
    }

    val flinger = remember { arrayOfNulls<Job>(1) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.surface)
            .onSizeChanged { state.viewport = it }
            // Pan / Zoom / Fling gesture
            .pointerInput(lay) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    flinger[0]?.cancel()
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var moved = Offset.Zero
                    var zoomed = 1f
                    var started = false
                    var pinched = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (!started && event.changes.any { it.isConsumed }) break

                        val zoomChange = event.calculateZoom()
                        val pan = event.calculatePan()
                        if (!started) {
                            moved += pan
                            zoomed *= zoomChange
                            if (moved.getDistance() > touchSlop || (pressed.size > 1 && abs(1f - zoomed) * size.width / 2f > touchSlop)) {
                                started = true
                            }
                        }
                        if (started) {
                            if (pressed.size > 1) {
                                pinched = true
                                val c = event.calculateCentroid()
                                val newScale = (state.scale * zoomChange).coerceIn(0.45f, 4.0f)
                                val factor = newScale / state.scale
                                val origin = if (c.isSpecified) c else Offset.Zero
                                val target = (state.pan - origin) * factor + origin + pan
                                state.scale = newScale
                                state.pan = clampPan(target, newScale)
                            } else if (pan != Offset.Zero) {
                                state.pan = clampPan(state.pan + pan, state.scale)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                        tracker.addPosition(pressed.first().uptimeMillis, pressed.first().position)
                    }

                    if (started && !pinched) {
                        val vel = tracker.calculateVelocity()
                        val v = Offset(vel.x, vel.y)
                        if (v.getDistance() > 80f) {
                            flinger[0] = scope.launch {
                                val anim = Animatable(Offset.Zero, Offset.VectorConverter)
                                var last = Offset.Zero
                                val decay = splineBasedDecay<Offset>(Density(px))
                                anim.animateDecay(v, decay) {
                                    val d = value - last
                                    last = value
                                    state.pan = clampPan(state.pan + d, state.scale)
                                }
                            }
                        }
                    }
                }
            }
            // Tap / Double-tap cell selection
            .pointerInput(lay) {
                detectTapGestures(
                    onTap = { pos ->
                        // Check visible validation dropdown chips first so 1 tap on '▾' opens the list directly
                        val hitValidationAnchor = state.validationSpans.firstNotNullOfOrNull { vs ->
                            val rect = validationBadgeRectFor(vs) ?: return@firstNotNullOfOrNull null
                            if (rect.inflate(8f * px).contains(pos)) {
                                CellSpan(vs.row0, vs.col0, vs.row0, vs.col0)
                            } else {
                                null
                            }
                        }
                        if (hitValidationAnchor != null) {
                            val full = lay.spanAt(
                                hitValidationAnchor.row0.toInt().coerceIn(0, lay.rows - 1),
                                hitValidationAnchor.col0.toInt().coerceIn(0, lay.cols - 1)
                            ) ?: hitValidationAnchor
                            state.isFillMode = false
                            state.active = hitValidationAnchor
                            state.selected = full
                            latestOnOpenValidation(hitValidationAnchor)
                            return@detectTapGestures
                        }

                        val headSpan = headingAt(pos)
                        if (headSpan != null) {
                            val anchor = CellSpan(headSpan.row0, headSpan.col0, headSpan.row0, headSpan.col0)
                            state.isFillMode = false
                            state.active = anchor
                            state.selected = headSpan
                            latestOnSelect(anchor, headSpan, false)
                            return@detectTapGestures
                        }
                        val cell = cellAt(pos) ?: return@detectTapGestures
                        val sameCell = !latestInlineEditing && state.selected == cell && !state.isMultiOrSpecialRange
                        state.isFillMode = false
                        state.active = cell
                        state.selected = cell
                        latestOnSelect(cell, cell, sameCell && !isValidatedCell(cell))
                    },
                    onDoubleTap = { pos ->
                        val cell = cellAt(pos) ?: return@detectTapGestures
                        state.isFillMode = false
                        state.active = cell
                        state.selected = cell
                        if (isValidatedCell(cell)) {
                            latestOnOpenValidation(cell)
                        } else {
                            latestOnSelect(cell, cell, true)
                        }
                    }
                )
            }
    ) {
        val rev = state.blockRevision
        val sel = state.selected

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawExcelSheet(
                l = lay,
                state = state,
                blockRevision = rev,
                formulaRefs = formulaRefs,
                px = px,
                fontScale = density.fontScale,
                measurer = measurer,
                texts = texts,
                palette = palette
            )
        }

        // Draggable Right Vertical Scrollbar with live Row indicator
        val kScroll = px * state.scale
        val (_, sHeadH) = headerMetrics(state.scale)
        val totalScrollableH = lay.rowY[lay.rows] * kScroll
        val visibleBodyH = (state.viewport.height - sHeadH).coerceAtLeast(1f)
        val maxScrollY = (totalScrollableH - visibleBodyH + 64f * px).coerceAtLeast(0f)
        if (maxScrollY > 40f * px && state.viewport.height > 0) {
            var isScrubbingV by remember { mutableStateOf(false) }
            val frac = (-state.pan.y / maxScrollY).coerceIn(0f, 1f)
            val thumbH = max(44f * px, (visibleBodyH / totalScrollableH) * visibleBodyH).coerceAtMost(visibleBodyH * 0.55f)
            val travelPx = (visibleBodyH - thumbH - 8f * px).coerceAtLeast(1f)
            val thumbTopPx = sHeadH + 4f * px + frac * travelPx
            val currentTopRow = lay.indexAt(lay.rowY, (-state.pan.y / kScroll).coerceAtLeast(0f)) + 1

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = with(density) { sHeadH.toDp() })
                    .width(24.dp)
                    .fillMaxHeight()
                    .pointerInput(lay, maxScrollY, travelPx) {
                        detectVerticalDragGestures(
                            onDragStart = { isScrubbingV = true },
                            onDragEnd = { isScrubbingV = false },
                            onDragCancel = { isScrubbingV = false },
                            onVerticalDrag = { change, dragY ->
                                change.consume()
                                val deltaFrac = dragY / travelPx
                                val nextPanY = (state.pan.y - deltaFrac * maxScrollY).coerceIn(-maxScrollY, 0f)
                                state.pan = Offset(state.pan.x, nextPanY)
                            }
                        )
                    }
            )

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (state.viewport.width - (if (isScrubbingV) 9f else 7f) * px).roundToInt(),
                            thumbTopPx.roundToInt()
                        )
                    }
                    .size(
                        width = if (isScrubbingV) 7.dp else 5.dp,
                        height = with(density) { thumbH.toDp() }
                    )
                    .background(
                        color = if (isScrubbingV) palette.accent else palette.headerText.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(999.dp)
                    )
            )

            if (isScrubbingV) {
                Surface(
                    color = palette.accent,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.offset {
                        IntOffset(
                            (state.viewport.width - 96f * px).roundToInt(),
                            (thumbTopPx + thumbH / 2f - 14f * px).roundToInt()
                        )
                    }
                ) {
                    Text(
                        text = "Row $currentTopRow",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Data Validation Dropdown Trigger right on visible portion of validated active cell (e.g. G1:O1)
        if (activeValidation?.dropdown == true && activeValidation.items.isNotEmpty() && !inlineEditing && state.active != null) {
            val anchor = state.active!!
            val badgeRect = validationBadgeRectFor(anchor)
            if (badgeRect != null) {
                val btnSize = with(density) { badgeRect.width.toDp() }
                Surface(
                    color = palette.accent,
                    shape = RoundedCornerShape(5.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                badgeRect.left.roundToInt(),
                                badgeRect.top.roundToInt()
                            )
                        }
                        .size(btnSize)
                        .clickable { onOpenValidationForCell(anchor) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Open dropdown list",
                            tint = Color.White,
                            modifier = Modifier.size((btnSize * 0.78f).coerceAtLeast(16.dp))
                        )
                    }
                }
            }
        }

        // Corner range selection OR AutoFill drag handles on active cell/range
        if (sel != null && !inlineEditing) {
            val k = px * state.scale
            val (headW, headH) = headerMetrics(state.scale)
            val r0 = sel.row0.toInt().coerceIn(0, lay.rows - 1)
            val c0 = sel.col0.toInt().coerceIn(0, lay.cols - 1)
            val r1 = sel.row1.toInt().coerceIn(0, lay.rows - 1)
            val c1 = sel.col1.toInt().coerceIn(0, lay.cols - 1)

            val tl = cellCornerPx(r0, c0)
            val br = cellCornerPx(r1 + 1, c1 + 1)

            if (!state.isFillMode && tl.x >= headW - 2f && tl.y >= headH - 2f && tl.x <= state.viewport.width && tl.y <= state.viewport.height) {
                RangeCornerKnob(
                    xPx = tl.x,
                    yPx = tl.y,
                    accent = palette.accent,
                    isFillHandle = false,
                    onDragTo = { dragDelta ->
                        val target = cellAt(tl + dragDelta) ?: return@RangeCornerKnob
                        val fixedR = sel.row1.toInt()
                        val fixedC = sel.col1.toInt()
                        val next = CellSpan(
                            row0 = min(target.row0.toInt(), fixedR).toUInt(),
                            col0 = min(target.col0.toInt(), fixedC).toUInt(),
                            row1 = fixedR.toUInt(),
                            col1 = fixedC.toUInt()
                        )
                        state.selected = next
                        latestOnSelect(state.active ?: target, next, false)
                    }
                )
            }

            if (br.x >= headW - 2f && br.y >= headH - 2f && br.x <= state.viewport.width && br.y <= state.viewport.height) {
                RangeCornerKnob(
                    xPx = br.x,
                    yPx = br.y,
                    accent = if (state.isFillMode) Color(0xFF0F9D58) else palette.accent,
                    isFillHandle = state.isFillMode,
                    onDragTo = { dragDelta ->
                        val targetCell = cellAt(br + dragDelta - Offset(6f, 6f)) ?: return@RangeCornerKnob
                        if (state.isFillMode) {
                            val sr0 = sel.row0.toInt()
                            val sc0 = sel.col0.toInt()
                            val sr1 = sel.row1.toInt()
                            val sc1 = sel.col1.toInt()
                            val dy = targetCell.row1.toInt() - sr1
                            val dx = targetCell.col1.toInt() - sc1
                            // Constrain AutoFill along the dominant axis so source stays a clean corner
                            val nextFill = if (abs(dy) >= abs(dx)) {
                                CellSpan(
                                    row0 = min(sr0, targetCell.row0.toInt()).toUInt(),
                                    col0 = sc0.toUInt(),
                                    row1 = max(sr1, targetCell.row1.toInt()).toUInt(),
                                    col1 = sc1.toUInt()
                                )
                            } else {
                                CellSpan(
                                    row0 = sr0.toUInt(),
                                    col0 = min(sc0, targetCell.col0.toInt()).toUInt(),
                                    row1 = sr1.toUInt(),
                                    col1 = max(sc1, targetCell.col1.toInt()).toUInt()
                                )
                            }
                            state.fillPreview = nextFill
                        } else {
                            val fixedR = sel.row0.toInt()
                            val fixedC = sel.col0.toInt()
                            val next = CellSpan(
                                row0 = fixedR.toUInt(),
                                col0 = fixedC.toUInt(),
                                row1 = max(targetCell.row1.toInt(), fixedR).toUInt(),
                                col1 = max(targetCell.col1.toInt(), fixedC).toUInt()
                            )
                            state.selected = next
                            latestOnSelect(state.active ?: targetCell, next, false)
                        }
                    },
                    onDragEnd = {
                        if (state.isFillMode) {
                            val target = state.fillPreview
                            state.fillPreview = null
                            state.isFillMode = false
                            if (target != null && target != sel) {
                                latestOnAutoFill(sel, target)
                            }
                        }
                    }
                )
            }

            // Column Resize Grip when full column selected
            if (sel.row0 == 0u && sel.row1.toInt() >= lay.rows - 1 && sel.col0 == sel.col1) {
                val colIdx = sel.col0.toInt()
                val edgeX = headW + lay.colX[colIdx + 1] * k + (if (colIdx >= lay.info.frozenCols.toInt()) state.pan.x else 0f)
                if (edgeX in headW..state.viewport.width.toFloat()) {
                    AxisResizeKnob(
                        xPx = edgeX,
                        yPx = headH / 2f,
                        isHorizontal = true,
                        accent = palette.accent,
                        onDragPx = { deltaX ->
                            val curPt = (lay.colX[colIdx + 1] - lay.colX[colIdx]) / SHEET_PT_TO_DP_SCALE
                            val curLive = state.liveColWidthOverride?.second ?: curPt
                            val nextPt = (curLive + deltaX / (k * SHEET_PT_TO_DP_SCALE)).coerceIn(18f, 450f)
                            state.liveColWidthOverride = colIdx to nextPt
                        },
                        onDragEnd = {
                            val finalPt = state.liveColWidthOverride?.second
                            state.liveColWidthOverride = null
                            finalPt?.let { latestOnResize(true, colIdx, it) }
                        }
                    )
                }
            }

            // Row Resize Grip when full row selected
            if (sel.col0 == 0u && sel.col1.toInt() >= lay.cols - 1 && sel.row0 == sel.row1) {
                val rowIdx = sel.row0.toInt()
                val edgeY = headH + lay.rowY[rowIdx + 1] * k + (if (rowIdx >= lay.info.frozenRows.toInt()) state.pan.y else 0f)
                if (edgeY in headH..state.viewport.height.toFloat()) {
                    AxisResizeKnob(
                        xPx = headW / 2f,
                        yPx = edgeY,
                        isHorizontal = false,
                        accent = palette.accent,
                        onDragPx = { deltaY ->
                            val curPt = (lay.rowY[rowIdx + 1] - lay.rowY[rowIdx]) / SHEET_PT_TO_DP_SCALE
                            val curLive = state.liveRowHeightOverride?.second ?: curPt
                            val nextPt = (curLive + deltaY / (k * SHEET_PT_TO_DP_SCALE)).coerceIn(12f, 300f)
                            state.liveRowHeightOverride = rowIdx to nextPt
                        },
                        onDragEnd = {
                            val finalPt = state.liveRowHeightOverride?.second
                            state.liveRowHeightOverride = null
                            finalPt?.let { latestOnResize(false, rowIdx, it) }
                        }
                    )
                }
            }
        }

        // Inline in-cell text field when double-tapped / editing cell directly
        val activeSpan = state.active
        if (inlineEditing && activeSpan != null) {
            val r = activeSpan.row0.toInt().coerceIn(0, lay.rows - 1)
            val c = activeSpan.col0.toInt().coerceIn(0, lay.cols - 1)
            val tl = cellCornerPx(r, c)
            val br = cellCornerPx((activeSpan.row1.toInt() + 1).coerceAtMost(lay.rows), (activeSpan.col1.toInt() + 1).coerceAtMost(lay.cols))
            val cellW = max(120f * px, br.x - tl.x)
            val cellH = max(32f * px, br.y - tl.y)
            val fontSize = ((state.cellViewAt(r, c)?.size ?: 11f) * CELL_FONT_SCALE * state.scale).coerceIn(12f, 26f).sp

            Box(
                modifier = Modifier
                    .offset { IntOffset(tl.x.roundToInt(), tl.y.roundToInt()) }
                    .size(with(density) { cellW.toDp() }, with(density) { cellH.toDp() })
                    .background(palette.surface)
                    .border(2.5.dp, palette.accent)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = inlineEditText,
                    onValueChange = onInlineEditTextChange,
                    singleLine = false,
                    textStyle = TextStyle(color = palette.ink, fontSize = fontSize),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCommitInlineEdit() }),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun RangeCornerKnob(
    xPx: Float,
    yPx: Float,
    accent: Color,
    isFillHandle: Boolean,
    onDragTo: (Offset) -> Unit,
    onDragEnd: () -> Unit = {}
) {
    val latestDrag by rememberUpdatedState(onDragTo)
    val latestEnd by rememberUpdatedState(onDragEnd)
    var dragAccum by remember { mutableStateOf(Offset.Zero) }
    val sizePx = with(LocalDensity.current) { 28.dp.toPx() }
    val knobShape = if (isFillHandle) RoundedCornerShape(3.dp) else CircleShape
    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(28.dp)
            .pointerInput(isFillHandle) {
                detectDragGestures(
                    onDragStart = { dragAccum = Offset.Zero },
                    onDrag = { change, drag ->
                        change.consume()
                        dragAccum += drag
                        latestDrag(dragAccum)
                    },
                    onDragEnd = { latestEnd() },
                    onDragCancel = { latestEnd() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (isFillHandle) 14.dp else 11.dp)
                .background(if (isFillHandle) accent else Color.White, knobShape)
                .border(if (isFillHandle) 2.dp else 2.5.dp, if (isFillHandle) Color.White else accent, knobShape)
        )
    }
}

@Composable
private fun AxisResizeKnob(
    xPx: Float,
    yPx: Float,
    isHorizontal: Boolean,
    accent: Color,
    onDragPx: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val latestDrag by rememberUpdatedState(onDragPx)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val hitSize = with(LocalDensity.current) { 28.dp.toPx() }
    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - hitSize / 2f).roundToInt(), (yPx - hitSize / 2f).roundToInt()) }
            .size(28.dp)
            .pointerInput(isHorizontal) {
                detectDragGestures(
                    onDrag = { change, drag ->
                        change.consume()
                        latestDrag(if (isHorizontal) drag.x else drag.y)
                    },
                    onDragEnd = { latestEnd() },
                    onDragCancel = { latestEnd() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = if (isHorizontal) 6.dp else 18.dp, height = if (isHorizontal) 18.dp else 6.dp)
                .background(accent, CircleShape)
                .border(1.5.dp, Color.White, CircleShape)
        )
    }
}

private fun DrawScope.drawExcelSheet(
    l: SheetLayoutModel,
    state: SheetCanvasState,
    blockRevision: Int,
    formulaRefs: List<FormulaRefHighlight>,
    px: Float,
    fontScale: Float,
    measurer: TextMeasurer,
    texts: SheetTextCache,
    palette: SheetGridPalette
) {
    if (blockRevision < 0) return
    val pan = state.pan
    val zoom = state.scale
    val k = px * zoom
    val hk = min(k, px * 1.45f)
    val headW = HEADER_ROW_WIDTH_DP * hk
    val headH = HEADER_COL_HEIGHT_DP * hk

    val fr = min(l.info.frozenRows.toInt(), l.rows)
    val fc = min(l.info.frozenCols.toInt(), l.cols)
    val frozenW = l.colX[fc] * k
    val frozenH = l.rowY[fr] * k

    val dashes = PathEffect.dashPathEffect(floatArrayOf(3f * k, 2f * k))
    val dots = PathEffect.dashPathEffect(floatArrayOf(1f * k, 1.2f * k))
    val fillPreviewDash = PathEffect.dashPathEffect(floatArrayOf(6f * px, 4f * px))
    val shown = ArrayList<SheetDrawCell>(512)
    val selected = state.selected
    val fillPreview = state.fillPreview
    val found = state.hits.getOrNull(state.hitIndex)

    drawRect(palette.surface)

    fun region(
        clip: Rect,
        origin: Offset,
        rowsFrom: Int,
        rowsTo: Int,
        colsFrom: Int,
        colsTo: Int,
        scrollX: Boolean,
        scrollY: Boolean
    ) {
        if (clip.width <= 0f || clip.height <= 0f) return
        val ox = origin.x + (if (scrollX) pan.x else 0f)
        val oy = origin.y + (if (scrollY) pan.y else 0f)
        val c0 = max(colsFrom, l.indexAt(l.colX, (clip.left - ox) / k))
        val c1 = min(colsTo, l.indexAt(l.colX, (clip.right - ox) / k) + 1)
        val r0 = max(rowsFrom, l.indexAt(l.rowY, (clip.top - oy) / k))
        val r1 = min(rowsTo, l.indexAt(l.rowY, (clip.bottom - oy) / k) + 1)
        if (c0 >= c1 || r0 >= r1) return

        clipRect(clip.left, clip.top, clip.right, clip.bottom) {
            fun x(c: Int) = ox + l.colX[c] * k
            fun y(r: Int) = oy + l.rowY[r] * k

            if (l.info.gridlines) {
                val maxX = min(clip.right, x(c1))
                val maxY = min(clip.bottom, y(r1))
                for (c in c0..c1) {
                    if (c < l.cols && l.hiddenCols[c]) continue
                    val cx = x(c)
                    drawLine(palette.gridLine, Offset(cx, clip.top), Offset(cx, maxY), 1f)
                }
                for (r in r0..r1) {
                    if (r < l.rows && l.hiddenRows[r]) continue
                    val ry = y(r)
                    drawLine(palette.gridLine, Offset(clip.left, ry), Offset(maxX, ry), 1f)
                }
                if (l.merges.size <= 4000) {
                    for (m in l.merges) {
                        val mr0 = m.row0.toInt()
                        val mc0 = m.col0.toInt()
                        val mr1 = min(m.row1.toInt(), l.rows - 1)
                        val mc1 = min(m.col1.toInt(), l.cols - 1)
                        if (mr1 < r0 || mr0 >= r1 || mc1 < c0 || mc0 >= c1) continue
                        val rect = Rect(x(mc0), y(mr0), x(mc1 + 1), y(mr1 + 1))
                        if (rect.width > 2f && rect.height > 2f) {
                            drawRect(palette.surface, Offset(rect.left + 0.5f, rect.top + 0.5f), Size(rect.width - 1f, rect.height - 1f))
                        }
                    }
                }
            }

            shown.clear()
            val br0 = max(0, r0 / CANVAS_BLOCK_ROWS - 1)
            val bc0 = max(0, c0 / CANVAS_BLOCK_COLS - 1)
            val brMax = (r1 - 1) / CANVAS_BLOCK_ROWS
            val bcMax = (c1 - 1) / CANVAS_BLOCK_COLS
            for (br in br0..brMax) {
                for (bc in bc0..bcMax) {
                    val list = state.blocks[br to bc] ?: continue
                    for (cell in list) {
                        if (cell.covered) {
                            if (cell.row in r0 until r1 && cell.col in c0 until c1) shown += cell
                        } else if (cell.r1 >= r0 && cell.r0 < r1 && cell.c1 >= c0 && cell.c0 < c1) {
                            shown += cell
                        }
                    }
                }
            }

            // 1. Cell Fills & Conditional Data Bars
            for (cell in shown) {
                if (cell.covered) continue
                val box = Rect(x(cell.c0), y(cell.r0), x(cell.c1 + 1), y(cell.r1 + 1))
                if (box.width <= 0.5f || box.height <= 0.5f) continue
                cell.view.fill?.let { rgb ->
                    drawRect(argbFromRgb(rgb), box.topLeft, box.size)
                }
                if (cell.view.bar > 0f) {
                    drawRect(
                        color = argbFromRgb(cell.view.barColor).copy(alpha = 0.5f),
                        topLeft = Offset(box.left + k, box.top + k),
                        size = Size(((box.width - 2f * k) * cell.view.bar).coerceAtLeast(0f), (box.height - 2f * k).coerceAtLeast(0f))
                    )
                }
            }

            // 2. Cell Borders
            for (cell in shown) {
                if (cell.edges == 0) continue
                val left = x(cell.col)
                val top = y(cell.row)
                val right = x(cell.col + 1)
                val bottom = y(cell.row + 1)
                if (right - left <= 0.5f || bottom - top <= 0.5f) continue

                fun edge(e: CellEdge, bit: Int, a: Offset, b: Offset, nx: Float, ny: Float) {
                    val wgt = e.weight.toInt()
                    if (wgt == 0 || (cell.edges and bit) == 0) return
                    val color = if (e.color == 0u && palette.isDark && cell.view.fill == null) {
                        palette.ink.copy(alpha = 0.85f)
                    } else if (e.color == 0u) {
                        Color(0xFF1F2328)
                    } else {
                        argbFromRgb(e.color)
                    }
                    val lineType = e.line.toInt()
                    val strokeW = if (lineType == 4) 1f else max(1f, wgt * 0.55f * k)
                    when (lineType) {
                        3 -> {
                            val d = max(1f, 0.7f * k)
                            val w = max(1f, 0.4f * k)
                            drawLine(color, Offset(a.x + nx * d, a.y + ny * d), Offset(b.x + nx * d, b.y + ny * d), w)
                            drawLine(color, Offset(a.x - nx * d, a.y - ny * d), Offset(b.x - nx * d, b.y - ny * d), w)
                        }
                        1 -> drawLine(color, a, b, strokeW, pathEffect = dashes)
                        2 -> drawLine(color, a, b, strokeW, pathEffect = dots)
                        else -> drawLine(color, a, b, strokeW)
                    }
                }
                edge(cell.view.left, SheetDrawCell.LEFT, Offset(left, top), Offset(left, bottom), 1f, 0f)
                edge(cell.view.top, SheetDrawCell.TOP, Offset(left, top), Offset(right, top), 0f, 1f)
                edge(cell.view.right, SheetDrawCell.RIGHT, Offset(right, top), Offset(right, bottom), 1f, 0f)
                edge(cell.view.bottom, SheetDrawCell.BOTTOM, Offset(left, bottom), Offset(right, bottom), 0f, 1f)
            }

            // 3. Embedded Pictures in body region
            if (scrollX && scrollY) {
                for (pic in state.pictures.values) {
                    val pw = (pic.width * k).toInt()
                    val ph = (pic.height * k).toInt()
                    val pxLeft = ox + pic.x * k
                    val pyTop = oy + pic.y * k
                    if (pw <= 0 || ph <= 0 || pxLeft > clip.right || pyTop > clip.bottom) continue
                    drawImage(pic.image, dstOffset = IntOffset(pxLeft.toInt(), pyTop.toInt()), dstSize = IntSize(pw, ph))
                }
            }

            // 4. Selection Ring / Range Highlight
            selected?.let { selSpan ->
                val sr0 = selSpan.row0.toInt()
                val sc0 = selSpan.col0.toInt()
                val sr1 = min(selSpan.row1.toInt(), l.rows - 1)
                val sc1 = min(selSpan.col1.toInt(), l.cols - 1)
                if (sr1 >= r0 && sr0 < r1 && sc1 >= c0 && sc0 < c1) {
                    val box = Rect(x(sc0), y(sr0), x(sc1 + 1), y(sr1 + 1))
                    if (box.width > 0.5f && box.height > 0.5f) {
                        val anchor = state.active
                        if (anchor != null && anchor != selSpan) {
                            val hole = Rect(
                                x(anchor.col0.toInt()),
                                y(anchor.row0.toInt()),
                                x(min(anchor.col1.toInt(), l.cols - 1) + 1),
                                y(min(anchor.row1.toInt(), l.rows - 1) + 1)
                            )
                            val tint = Path().apply {
                                fillType = PathFillType.EvenOdd
                                addRect(box)
                                addRect(hole)
                            }
                            drawPath(tint, palette.accent.copy(alpha = 0.14f))
                            drawRect(palette.accent, hole.topLeft, hole.size, style = Stroke(width = 1.5f * px))
                        } else {
                            drawRect(palette.accent.copy(alpha = 0.08f), box.topLeft, box.size)
                        }
                        drawRect(palette.accent, box.topLeft, box.size, style = Stroke(width = 2.4f * px))
                    }
                }
            }

            // 4b. AutoFill drag preview dashed border
            fillPreview?.let { fp ->
                val fr0 = fp.row0.toInt()
                val fc0 = fp.col0.toInt()
                val fr1 = min(fp.row1.toInt(), l.rows - 1)
                val fc1 = min(fp.col1.toInt(), l.cols - 1)
                val fbox = Rect(x(fc0), y(fr0), x(fc1 + 1), y(fr1 + 1))
                drawRect(Color(0xFF0F9D58).copy(alpha = 0.10f), fbox.topLeft, fbox.size)
                drawRect(
                    color = Color(0xFF0F9D58),
                    topLeft = fbox.topLeft,
                    size = fbox.size,
                    style = Stroke(width = 2.5f * px, pathEffect = fillPreviewDash)
                )
            }

            // 4c. Colored Formula Reference Boxes when editing formulas (e.g. $G$1, $D21)
            for (ref in formulaRefs) {
                val rr0 = ref.span.row0.toInt().coerceIn(0, l.rows - 1)
                val rc0 = ref.span.col0.toInt().coerceIn(0, l.cols - 1)
                val rr1 = ref.span.row1.toInt().coerceIn(0, l.rows - 1)
                val rc1 = ref.span.col1.toInt().coerceIn(0, l.cols - 1)
                if (rr1 < r0 || rr0 >= r1 || rc1 < c0 || rc0 >= c1) continue
                val rbox = Rect(x(rc0), y(rr0), x(rc1 + 1), y(rr1 + 1))
                if (rbox.width <= 0.5f || rbox.height <= 0.5f) continue
                drawRect(ref.color.copy(alpha = 0.14f), rbox.topLeft, rbox.size)
                drawRect(
                    color = ref.color,
                    topLeft = rbox.topLeft,
                    size = rbox.size,
                    style = Stroke(width = 2.2f * px, pathEffect = fillPreviewDash)
                )
            }

            // 4d. Data Validation Dropdown Indicators clamped into visible cell bounds (supports wide merges like G1:O1)
            for (vs in state.validationSpans) {
                val vr0 = vs.row0.toInt()
                val vc0 = vs.col0.toInt()
                val m = l.spanAt(vr0, vc0)
                val mr0 = m?.row0?.toInt() ?: vr0
                val mc0 = m?.col0?.toInt() ?: vc0
                val mr1 = min(m?.row1?.toInt() ?: vs.row1.toInt(), l.rows - 1)
                val mc1 = min(m?.col1?.toInt() ?: vs.col1.toInt(), l.cols - 1)
                if (mr1 < r0 || mr0 >= r1 || mc1 < c0 || mc0 >= c1) continue
                val badgeRect = computeClampedValidationBadgeRect(
                    cellLeft = x(mc0),
                    cellTop = y(mr0),
                    cellRight = x(mc1 + 1),
                    cellBottom = y(mr1 + 1),
                    visLeftBound = clip.left,
                    visRightBound = clip.right - if (scrollX) 10f * px else 0f,
                    visTopBound = clip.top,
                    visBottomBound = clip.bottom,
                    badgeSizePx = 19f * px * zoom.coerceIn(0.85f, 1.25f),
                    marginPx = 3f * px
                ) ?: continue
                drawRoundRect(
                    color = palette.accent.copy(alpha = 0.16f),
                    topLeft = badgeRect.topLeft,
                    size = badgeRect.size,
                    cornerRadius = CornerRadius(4f * px, 4f * px)
                )
                drawRoundRect(
                    color = palette.accent.copy(alpha = 0.65f),
                    topLeft = badgeRect.topLeft,
                    size = badgeRect.size,
                    cornerRadius = CornerRadius(4f * px, 4f * px),
                    style = Stroke(width = 1f * px)
                )
                val cx = badgeRect.center.x
                val cy = badgeRect.center.y
                val triHalfW = badgeRect.width * 0.24f
                val triHalfH = badgeRect.height * 0.15f
                val tri = Path().apply {
                    moveTo(cx - triHalfW, cy - triHalfH * 0.7f)
                    lineTo(cx + triHalfW, cy - triHalfH * 0.7f)
                    lineTo(cx, cy + triHalfH * 1.2f)
                    close()
                }
                drawPath(tri, palette.accent)
            }

            // 5. Search Match Ring
            found?.let { hit ->
                val hr = hit.row0.toInt()
                val hc = hit.col0.toInt()
                if (hr in r0 until r1 && hc in c0 until c1) {
                    val box = Rect(x(hc), y(hr), x(hc + 1), y(hr + 1))
                    if (box.width > 0.5f && box.height > 0.5f) {
                        val hitColor = Color(0xFFF59E0B)
                        drawRect(hitColor.copy(alpha = 0.22f), box.topLeft, box.size)
                        drawRect(hitColor, box.topLeft, box.size, style = Stroke(width = 2f * px))
                    }
                }
            }

            // 6. Cell Text (zoom-1 measured + transform scaled + horizontal spillover into adjacent empty cells)
            val pad0 = 2f * px
            for (cell in shown) {
                if (cell.covered || cell.view.text.isEmpty()) continue
                val v = cell.view
                val box = Rect(x(cell.c0), y(cell.r0), x(cell.c1 + 1), y(cell.r1 + 1))
                if (box.width <= 1f || box.height <= 1f) continue

                val cellW0 = box.width / zoom
                val cellH0 = box.height / zoom
                val indent0 = v.indent.toInt() * 5f * px
                val wrapWidth0 = if (v.wrap && v.rotation.toInt() == 0) {
                    (cellW0 - 2f * pad0 - indent0).roundToInt().coerceAtLeast(1)
                } else {
                    0
                }

                val fillColor = v.fill?.let(::argbFromRgb)
                val cellSurface = fillColor ?: palette.surface
                val textColor = when {
                    v.ink == 0u -> if (cellSurface.luminance() > 0.48f) Color(0xFF15171C) else palette.ink
                    fillColor == null && palette.isDark && argbFromRgb(v.ink).luminance() < 0.22f ->
                        lerp(argbFromRgb(v.ink), Color.White, 0.65f)
                    else -> argbFromRgb(v.ink)
                }

                val styleKey = (textColor.hashCode() * 31 + (v.size * 4).toInt()) * 31 +
                    ((if (v.bold) 1 else 0) or (if (v.italic) 2 else 0) or (if (v.underline) 4 else 0) or (if (v.strike) 8 else 0) or (v.face.toInt() shl 4))

                val layoutRes = texts.measure(
                    cell = v,
                    styleKey = styleKey,
                    color = textColor,
                    wrapWidthPx = wrapWidth0,
                    fontScale = fontScale
                ) ?: continue

                val tw = layoutRes.size.width.toFloat()
                val th = layoutRes.size.height.toFloat()
                val rot = v.rotation.toInt()
                if (rot != 0 && rot in -90..90) {
                    clipRect(box.left, box.top, box.right, box.bottom) {
                        withTransform({
                            translate(box.center.x, box.center.y)
                            rotate(-rot.toFloat(), Offset.Zero)
                            scale(zoom, zoom, Offset.Zero)
                        }) {
                            drawText(layoutRes, topLeft = Offset(-tw / 2f, -th / 2f))
                        }
                    }
                    continue
                }

                val x0 = when (v.align) {
                    "c" -> (cellW0 - tw) / 2f
                    "r" -> cellW0 - pad0 - indent0 - tw
                    else -> pad0 + indent0
                }
                val y0 = when (v.valign) {
                    "t" -> pad0 * 0.5f
                    "c" -> (cellH0 - th) / 2f
                    else -> cellH0 - pad0 * 0.5f - th
                }

                // Single-line unmerged text spills cleanly into adjacent empty visible cells instead of showing "..."
                var clipLeft = box.left
                var clipRight = box.right
                if (wrapWidth0 == 0 && !cell.isMerged && tw > cellW0 - 2f * pad0) {
                    val need = tw * zoom
                    if (v.align != "r") {
                        var cEnd = cell.col
                        while (cEnd + 1 < c1 + 8 && cEnd + 1 < l.cols && x(cEnd + 1) - box.left < need + pad0 * zoom * 2f) {
                            val nextCol = cEnd + 1
                            if (!l.hiddenCols[nextCol] &&
                                ((cell.row to nextCol) in state.nonEmptyCells || l.spanAt(cell.row, nextCol) != null)
                            ) {
                                break
                            }
                            cEnd = nextCol
                        }
                        clipRight = x(cEnd + 1)
                    }
                    if (v.align != "l") {
                        var cStart = cell.col
                        while (cStart - 1 >= 0 && box.right - x(cStart) < need + pad0 * zoom * 2f) {
                            val prevCol = cStart - 1
                            if (!l.hiddenCols[prevCol] &&
                                ((cell.row to prevCol) in state.nonEmptyCells || l.spanAt(cell.row, prevCol) != null)
                            ) {
                                break
                            }
                            cStart = prevCol
                        }
                        clipLeft = x(cStart)
                    }
                }

                clipRect(clipLeft, box.top, clipRight, box.bottom) {
                    withTransform({
                        translate(box.left, box.top)
                        scale(zoom, zoom, Offset.Zero)
                    }) {
                        drawText(layoutRes, topLeft = Offset(x0, y0))
                    }
                }
            }
        }
    }

    val bodyRect = Rect(headW + frozenW, headH + frozenH, size.width, size.height)
    val origin = Offset(headW, headH)

    // Draw quadrants cleanly: Body -> Frozen Top -> Frozen Left -> Frozen Corner
    region(bodyRect, origin, fr, l.rows, fc, l.cols, scrollX = true, scrollY = true)
    region(Rect(headW + frozenW, headH, size.width, headH + frozenH), origin, 0, fr, fc, l.cols, scrollX = true, scrollY = false)
    region(Rect(headW, headH + frozenH, headW + frozenW, size.height), origin, fr, l.rows, 0, fc, scrollX = false, scrollY = true)
    region(Rect(headW, headH, headW + frozenW, headH + frozenH), origin, 0, fr, 0, fc, scrollX = false, scrollY = false)

    // Frozen Pane dividers
    if (fr > 0) {
        drawLine(palette.freezeLine, Offset(headW, headH + frozenH), Offset(size.width, headH + frozenH), 2f)
    }
    if (fc > 0) {
        drawLine(palette.freezeLine, Offset(headW + frozenW, headH), Offset(headW + frozenW, size.height), 2f)
    }

    // Sticky Column Header Strip (A, B, E...) - skipping hidden columns and marking hidden seams
    drawRect(palette.headerBg, Offset(headW, 0f), Size(size.width - headW, headH))
    fun drawColHeaders(clipLeft: Float, clipRight: Float, fromCol: Int, toCol: Int, ox: Float) {
        if (clipRight <= clipLeft) return
        val startC = max(fromCol, l.indexAt(l.colX, (clipLeft - ox) / k))
        val endC = min(toCol, l.indexAt(l.colX, (clipRight - ox) / k) + 1)
        clipRect(clipLeft, 0f, clipRight, headH) {
            for (c in startC until endC) {
                if (l.hiddenCols[c]) continue
                val left = ox + l.colX[c] * k
                val right = ox + l.colX[c + 1] * k
                val isSel = selected != null && c in selected.col0.toInt()..selected.col1.toInt()
                if (isSel) {
                    drawRect(palette.activeHeaderBg, Offset(left, 0f), Size(right - left, headH))
                    drawLine(palette.accent, Offset(left, headH - 2f), Offset(right, headH - 2f), 3f)
                }
                if (c > 0 && l.hiddenCols[c - 1]) {
                    drawLine(palette.accent, Offset(left + 2f, 2f), Offset(left + 2f, headH - 2f), 2f)
                }
                drawLine(palette.headerBorder, Offset(right, 0f), Offset(right, headH), 1f)
                val label = SpreadsheetEngine.columnIndexToName(c)
                val measured = measurer.measure(
                    AnnotatedString(label),
                    style = TextStyle(
                        color = if (isSel) palette.activeHeaderText else palette.headerText,
                        fontSize = (11.5f * min(state.scale, 1.3f) / fontScale).sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset(left + ((right - left) - measured.size.width) / 2f, (headH - measured.size.height) / 2f)
                )
            }
        }
    }
    drawColHeaders(headW, headW + frozenW, 0, fc, headW)
    drawColHeaders(headW + frozenW, size.width, fc, l.cols, headW + pan.x)
    drawLine(palette.headerBorder, Offset(headW, headH), Offset(size.width, headH), 1f)

    // Sticky Row Header Strip (1, 2, 3...) - skipping hidden rows and marking hidden seams
    drawRect(palette.headerBg, Offset(0f, headH), Size(headW, size.height - headH))
    fun drawRowHeaders(clipTop: Float, clipBottom: Float, fromRow: Int, toRow: Int, oy: Float) {
        if (clipBottom <= clipTop) return
        val startR = max(fromRow, l.indexAt(l.rowY, (clipTop - oy) / k))
        val endR = min(toRow, l.indexAt(l.rowY, (clipBottom - oy) / k) + 1)
        clipRect(0f, clipTop, headW, clipBottom) {
            for (r in startR until endR) {
                if (l.hiddenRows[r]) continue
                val top = oy + l.rowY[r] * k
                val bottom = oy + l.rowY[r + 1] * k
                val isSel = selected != null && r in selected.row0.toInt()..selected.row1.toInt()
                if (isSel) {
                    drawRect(palette.activeHeaderBg, Offset(0f, top), Size(headW, bottom - top))
                    drawLine(palette.accent, Offset(headW - 2f, top), Offset(headW - 2f, bottom), 3f)
                }
                if (r > 0 && l.hiddenRows[r - 1]) {
                    drawLine(palette.accent, Offset(2f, top + 2f), Offset(headW - 2f, top + 2f), 2f)
                }
                drawLine(palette.headerBorder, Offset(0f, bottom), Offset(headW, bottom), 1f)
                val label = (r + 1).toString()
                val measured = measurer.measure(
                    AnnotatedString(label),
                    style = TextStyle(
                        color = if (isSel) palette.activeHeaderText else palette.headerText,
                        fontSize = (11f * min(state.scale, 1.3f) / fontScale).sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = FontFamily.Monospace
                    )
                )
                drawText(
                    measured,
                    topLeft = Offset((headW - measured.size.width) / 2f, top + ((bottom - top) - measured.size.height) / 2f)
                )
            }
        }
    }
    drawRowHeaders(headH, headH + frozenH, 0, fr, headH)
    drawRowHeaders(headH + frozenH, size.height, fr, l.rows, headH + pan.y)
    drawLine(palette.headerBorder, Offset(headW, headH), Offset(headW, size.height), 1f)

    // Top-Left Select-All Corner Cell
    drawRect(palette.headerBg, Offset.Zero, Size(headW, headH))
    drawLine(palette.headerBorder, Offset(headW, 0f), Offset(headW, headH), 1f)
    drawLine(palette.headerBorder, Offset(0f, headH), Offset(headW, headH), 1f)
    val cornerTri = Path().apply {
        moveTo(headW - 4f, headH - 12f)
        lineTo(headW - 4f, headH - 4f)
        lineTo(headW - 12f, headH - 4f)
        close()
    }
    drawPath(cornerTri, palette.headerBorder)
}

private fun argbFromRgb(rgb: UInt): Color = Color((0xFF000000u or rgb).toInt())

package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class CadCoordCallout(
    val id: String,
    val point: CadPoint,
    val colorArgb: Int,
    val textScale: Float = 1.0f
)

/**
 * Hardware-accelerated 2D CAD canvas ported from SikkatuCAD's `DxfCanvasView`:
 * - Zoom range `0.25x` .. `100.0x` with pinch focus stabilization + double-tap fit
 * - World-aligned adaptive nice-step coordinate grid (`ScaleBar.cell` logic)
 * - Viewport culling for multi-thousand-entity DWG/DXF drawings
 * - Precision 2.8x Magnifier Loupe while dragging/aiming in Coord, Measure, or Draw modes
 * - Vertex snap indicator ring + live dimension chip above aiming cursor
 */
class SikkatuCadCanvasView(context: Context) : View(context) {

    interface Listener {
        fun onZoomChanged(zoom: Float)
        fun onPointTapped(snapResult: CadSnapResult)
    }

    var listener: Listener? = null

    private var drawing: DxfDrawing? = null
    private var hiddenLayers: Set<String> = emptySet()
    private var snapVertices: List<CadPoint> = emptyList()
    private var snapTargets: List<CadSnapTarget> = emptyList()
    private var isDarkBg: Boolean = true
    private var snapEnabled: Boolean = true
    private var activeToolMode: CadToolMode = CadToolMode.PAN_ZOOM
    private var accentColorInt: Int = 0xFF7986CB.toInt()

    // Overlays pushed from CadViewer Compose state
    private var pickedCoord: CadSnapResult? = null
    private var showCoordCalloutArrow: Boolean = true
    private var coordCalloutColorArgb: Int = 0xFF38BDF8.toInt()
    private var coordCalloutTextScale: Float = 1.0f
    private var coordCallouts: List<CadCoordCallout> = emptyList()
    private var measureMode: CadMeasureMode = CadMeasureMode.DISTANCE
    private var measurePoints: List<CadPoint> = emptyList()
    private var areaClosed: Boolean = false
    private var drawSession: CadDrawSession? = null

    // Viewport state (SikkatuCAD min/max zoom ceiling)
    private var zoom: Float = 1f
    private var panX: Float = 0f
    private var panY: Float = 0f
    private var lastDrawingIdentity: DxfBoundsKey? = null

    // Touch / aiming / magnifier loupe state
    private var lastTouchX: Float = 0f
    private var lastTouchY: Float = 0f
    private var lastFocusX: Float = 0f
    private var lastFocusY: Float = 0f
    private var isMultiTouchGesture: Boolean = false
    private var isAiming: Boolean = false
    private var aimingScreenX: Float = 0f
    private var aimingScreenY: Float = 0f
    private var aimingSnap: CadSnapResult? = null
    private var showLoupe: Boolean = false

    // Reusable Paints
    private val backgroundPaint = Paint().apply { style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    private val entityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dashOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        pathEffect = DashPathEffect(floatArrayOf(16f, 10f), 0f)
    }
    private val chipBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(228, 18, 24, 36)
    }
    private val loupeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    private val reusablePath = Path()
    private val reusableArcRect = RectF()
    private val reusableLoupeRect = RectF()
    private val reusableClipPath = Path()

    private val density = context.resources.displayMetrics.density
    private val touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val snapRadiusPx = 24f * density
    private val loupeRadiusPx = 68f * density

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val doc = drawing ?: return false
                val bounds = doc.bounds ?: return false
                val oldZoom = zoom
                val newZoom = (oldZoom * detector.scaleFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
                if (newZoom != oldZoom) {
                    val ratio = newZoom / oldZoom
                    val bs = baseScale(bounds)
                    val cx = width / 2f + panX
                    val cy = height / 2f + panY
                    val fx = detector.focusX
                    val fy = detector.focusY
                    panX = (cx - fx) * ratio + fx - width / 2f
                    panY = (cy - fy) * ratio + fy - height / 2f
                    zoom = newZoom
                    // Clamp excessively offscreen pan lightly so drawing stays reachable
                    val maxPan = max(width.toFloat(), (bounds.width * bs * zoom).toFloat())
                    panX = panX.coerceIn(-maxPan, maxPan)
                    val maxPanY = max(height.toFloat(), (bounds.height * bs * zoom).toFloat())
                    panY = panY.coerceIn(-maxPanY, maxPanY)
                    listener?.onZoomChanged(zoom)
                    invalidate()
                }
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                fitToScreen()
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (activeToolMode != CadToolMode.PAN_ZOOM) {
                    val snap = resolveSnapAtScreen(e.x, e.y) ?: return false
                    listener?.onPointTapped(snap)
                    return true
                }
                return false
            }
        }
    )

    fun setState(
        drawing: DxfDrawing?,
        hiddenLayers: Set<String>,
        snapVertices: List<CadPoint>,
        snapTargets: List<CadSnapTarget> = emptyList(),
        isDarkBg: Boolean,
        snapEnabled: Boolean,
        activeToolMode: CadToolMode,
        accentColorInt: Int,
        pickedCoord: CadSnapResult?,
        showCoordCalloutArrow: Boolean = this.showCoordCalloutArrow,
        coordCalloutColorArgb: Int = this.coordCalloutColorArgb,
        coordCalloutTextScale: Float = this.coordCalloutTextScale,
        coordCallouts: List<CadCoordCallout> = this.coordCallouts,
        measureMode: CadMeasureMode,
        measurePoints: List<CadPoint>,
        areaClosed: Boolean,
        drawSession: CadDrawSession?
    ) {
        val newIdentity = drawing?.let {
            DxfBoundsKey(it.sourceFormat, it.acadVersion, it.bounds)
        }
        val drawingChangedSignificantly = lastDrawingIdentity != null &&
            newIdentity != null &&
            lastDrawingIdentity!!.sourceFormat != newIdentity.sourceFormat &&
            lastDrawingIdentity!!.bounds != newIdentity.bounds

        this.drawing = drawing
        this.hiddenLayers = hiddenLayers
        this.snapVertices = snapVertices
        this.snapTargets = snapTargets
        this.isDarkBg = isDarkBg
        this.snapEnabled = snapEnabled
        this.activeToolMode = activeToolMode
        this.accentColorInt = accentColorInt
        this.pickedCoord = pickedCoord
        this.showCoordCalloutArrow = showCoordCalloutArrow
        this.coordCalloutColorArgb = coordCalloutColorArgb
        this.coordCalloutTextScale = coordCalloutTextScale
        this.coordCallouts = coordCallouts
        this.measureMode = measureMode
        this.measurePoints = measurePoints
        this.areaClosed = areaClosed
        this.drawSession = drawSession

        if (lastDrawingIdentity == null || drawingChangedSignificantly) {
            lastDrawingIdentity = newIdentity
            zoom = 1f
            panX = 0f
            panY = 0f
            listener?.onZoomChanged(zoom)
        }
        invalidate()
    }

    fun zoomBy(factor: Float) {
        val next = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (next != zoom) {
            panX *= (next / zoom)
            panY *= (next / zoom)
            zoom = next
            listener?.onZoomChanged(zoom)
            invalidate()
        }
    }

    fun fitToScreen() {
        zoom = 1f
        panX = 0f
        panY = 0f
        listener?.onZoomChanged(zoom)
        invalidate()
    }

    fun currentZoom(): Float = zoom

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bgInt = if (isDarkBg) Color.rgb(8, 17, 31) else Color.rgb(248, 250, 252)
        backgroundPaint.color = bgInt
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        val doc = drawing ?: return
        val bounds = doc.bounds ?: return
        if (width <= 0 || height <= 0) return

        val bs = baseScale(bounds)
        val scale = (bs * zoom).toFloat().coerceAtLeast(1e-12f)
        val centerX = width / 2f + panX
        val centerY = height / 2f + panY

        drawAdaptiveGrid(canvas, bounds, scale, centerX, centerY)
        drawDrawingScene(canvas, doc, bounds, scale, centerX, centerY, width.toFloat(), height.toFloat())
        drawOverlays(canvas, bounds, scale, centerX, centerY)

        if (showLoupe && isAiming && aimingSnap != null) {
            drawMagnifierLoupe(canvas, doc, bounds, bs, aimingScreenX, aimingScreenY, aimingSnap!!)
        }
    }

    private fun drawDrawingScene(
        canvas: Canvas,
        doc: DxfDrawing,
        bounds: CadBounds,
        scale: Float,
        centerX: Float,
        centerY: Float,
        viewW: Float,
        viewH: Float
    ) {
        fun sx(x: Double): Float = centerX + ((x - bounds.centerX) * scale).toFloat()
        fun sy(y: Double): Float = centerY - ((y - bounds.centerY) * scale).toFloat()

        // Viewport world culling margin in world units
        val marginWorld = (24f / scale).toDouble()
        val visMinX = bounds.centerX + (-centerX / scale) - marginWorld
        val visMaxX = bounds.centerX + ((viewW - centerX) / scale) + marginWorld
        val visMinY = bounds.centerY - ((viewH - centerY) / scale) - marginWorld
        val visMaxY = bounds.centerY - (-centerY / scale) + marginWorld

        entityPaint.strokeWidth = max(1.4f, min(3.2f, 1.5f * density / 2.2f))

        for (entity in doc.entities) {
            if (entity.layer in hiddenLayers) continue
            val adaptedColor = CadEngine.adaptColorForBackground(entity.colorArgb, isDarkBg)
            entityPaint.color = adaptedColor
            textPaint.color = adaptedColor

            when (entity) {
                is DxfEntity.Line -> {
                    val minX = min(entity.start.x, entity.end.x)
                    val maxX = max(entity.start.x, entity.end.x)
                    val minY = min(entity.start.y, entity.end.y)
                    val maxY = max(entity.start.y, entity.end.y)
                    if (maxX < visMinX || minX > visMaxX || maxY < visMinY || minY > visMaxY) continue
                    canvas.drawLine(
                        sx(entity.start.x), sy(entity.start.y),
                        sx(entity.end.x), sy(entity.end.y),
                        entityPaint
                    )
                }
                is DxfEntity.Polyline -> {
                    if (entity.points.size < 2) continue
                    reusablePath.reset()
                    var pMinX = Double.POSITIVE_INFINITY
                    var pMaxX = Double.NEGATIVE_INFINITY
                    var pMinY = Double.POSITIVE_INFINITY
                    var pMaxY = Double.NEGATIVE_INFINITY
                    entity.points.forEachIndexed { i, pt ->
                        if (pt.x < pMinX) pMinX = pt.x
                        if (pt.x > pMaxX) pMaxX = pt.x
                        if (pt.y < pMinY) pMinY = pt.y
                        if (pt.y > pMaxY) pMaxY = pt.y
                        val px = sx(pt.x)
                        val py = sy(pt.y)
                        if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                    }
                    if (pMaxX < visMinX || pMinX > visMaxX || pMaxY < visMinY || pMinY > visMaxY) continue
                    if (entity.closed) reusablePath.close()
                    canvas.drawPath(reusablePath, entityPaint)
                }
                is DxfEntity.Circle -> {
                    val c = entity.center
                    val r = entity.radius
                    if (c.x + r < visMinX || c.x - r > visMaxX || c.y + r < visMinY || c.y - r > visMaxY) continue
                    val screenR = (r * scale).toFloat().coerceAtLeast(0.75f)
                    canvas.drawCircle(sx(c.x), sy(c.y), screenR, entityPaint)
                }
                is DxfEntity.Arc -> {
                    val c = entity.center
                    val r = entity.radius
                    if (c.x + r < visMinX || c.x - r > visMaxX || c.y + r < visMinY || c.y - r > visMaxY) continue
                    val cx = sx(c.x)
                    val cy = sy(c.y)
                    val sr = (r * scale).toFloat().coerceAtLeast(0.75f)
                    reusableArcRect.set(cx - sr, cy - sr, cx + sr, cy + sr)
                    val sweep = ((entity.endAngleDeg - entity.startAngleDeg + 360.0) % 360.0)
                        .let { if (it <= 0.001) 360.0 else it }
                    canvas.drawArc(
                        reusableArcRect,
                        -entity.startAngleDeg.toFloat(),
                        -sweep.toFloat(),
                        false,
                        entityPaint
                    )
                }
                is DxfEntity.Ellipse -> {
                    val maxR = hypot(entity.majorAxisEnd.x, entity.majorAxisEnd.y)
                    if (entity.center.x + maxR < visMinX || entity.center.x - maxR > visMaxX ||
                        entity.center.y + maxR < visMinY || entity.center.y - maxR > visMaxY) continue
                    val pts = CadEngine.sampleEllipsePoints(entity)
                    if (pts.size >= 2) {
                        reusablePath.reset()
                        pts.forEachIndexed { idx, pt ->
                            val px = sx(pt.x)
                            val py = sy(pt.y)
                            if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                        }
                        reusablePath.close()
                        canvas.drawPath(reusablePath, entityPaint)
                    }
                }
                is DxfEntity.Point -> {
                    val p = entity.position
                    if (p.x < visMinX || p.x > visMaxX || p.y < visMinY || p.y > visMaxY) continue
                    fillPaint.color = adaptedColor
                    canvas.drawCircle(sx(p.x), sy(p.y), 3.2f, fillPaint)
                }
                is DxfEntity.TextLabel -> {
                    val p = entity.position
                    if (p.x < visMinX || p.x > visMaxX || p.y < visMinY || p.y > visMaxY) continue
                    val pxSize = (entity.height * scale).toFloat()
                    if (pxSize < 4f) continue
                    textPaint.textSize = pxSize.coerceIn(11f, 52f)
                    canvas.drawText(entity.text, sx(p.x), sy(p.y), textPaint)
                }
            }
        }
    }

    private fun drawAdaptiveGrid(
        canvas: Canvas,
        bounds: CadBounds,
        scale: Float,
        centerX: Float,
        centerY: Float
    ) {
        gridPaint.color = if (isDarkBg) Color.rgb(22, 36, 58) else Color.rgb(226, 232, 240)
        val targetPx = 48.0 * density
        val rawUnits = targetPx / scale
        val step = niceStep(rawUnits)
        val stepPx = if (step != null) (step * scale).toFloat() else (48f * density)

        if (stepPx < 6f || stepPx > max(width, height) * 2f) {
            val fallback = 48f * density
            var x = 0f
            while (x <= width) {
                canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
                x += fallback
            }
            var y = 0f
            while (y <= height) {
                canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
                y += fallback
            }
            return
        }

        // World-aligned grid lines anchored to origin (0, 0) just like SikkatuCAD
        val originScreenX = centerX + ((0.0 - bounds.centerX) * scale).toFloat()
        val originScreenY = centerY - ((0.0 - bounds.centerY) * scale).toFloat()

        var kx = ceil((-originScreenX / stepPx).toDouble()).toInt()
        var guard = 0
        while (originScreenX + kx * stepPx <= width && guard < 200) {
            val x = originScreenX + kx * stepPx
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
            kx++
            guard++
        }

        var ky = ceil(((originScreenY - height) / stepPx).toDouble()).toInt()
        guard = 0
        while (originScreenY - ky * stepPx >= 0f && guard < 200) {
            val y = originScreenY - ky * stepPx
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
            ky++
            guard++
        }
    }

    private fun drawOverlays(
        canvas: Canvas,
        bounds: CadBounds,
        scale: Float,
        centerX: Float,
        centerY: Float
    ) {
        fun sx(x: Double): Float = centerX + ((x - bounds.centerX) * scale).toFloat()
        fun sy(y: Double): Float = centerY - ((y - bounds.centerY) * scale).toFloat()

        // 1. Pinned coordinate arrow callouts & active picked coordinate crosshair
        if (showCoordCalloutArrow) {
            coordCallouts.forEachIndexed { idx, callout ->
                drawCoordArrowCallout(
                    canvas = canvas,
                    tipX = sx(callout.point.x),
                    tipY = sy(callout.point.y),
                    point = callout.point,
                    rawColorArgb = callout.colorArgb,
                    textScale = callout.textScale,
                    preferDown = idx % 2 == 1
                )
            }
        }
        pickedCoord?.let { snap ->
            val x = sx(snap.point.x)
            val y = sy(snap.point.y)
            overlayPaint.color = if (showCoordCalloutArrow) {
                CadEngine.adaptColorForBackground(coordCalloutColorArgb, isDarkBg)
            } else {
                accentColorInt
            }
            overlayPaint.strokeWidth = 2.6f
            canvas.drawLine(x - 20f, y, x + 20f, y, overlayPaint)
            canvas.drawLine(x, y - 20f, x, y + 20f, overlayPaint)
            canvas.drawCircle(x, y, 8.5f, overlayPaint)
            if (showCoordCalloutArrow) {
                drawCoordArrowCallout(
                    canvas = canvas,
                    tipX = x,
                    tipY = y,
                    point = snap.point,
                    rawColorArgb = coordCalloutColorArgb,
                    textScale = coordCalloutTextScale,
                    preferDown = false
                )
            }
        }

        // 2. Measure overlay (Distance / Polyline / Closed Area / Angle)
        if (measurePoints.isNotEmpty()) {
            val amber = Color.rgb(251, 191, 36)
            dashOverlayPaint.color = amber
            fillPaint.color = Color.argb(44, 251, 191, 36)
            overlayPaint.color = amber
            overlayPaint.strokeWidth = 2.6f

            val effectiveMeasurePts = if (isAiming && aimingSnap != null && activeToolMode == CadToolMode.MEASURE) {
                if (measureMode == CadMeasureMode.DISTANCE && measurePoints.size >= 2) {
                    measurePoints
                } else if (measureMode == CadMeasureMode.ANGLE && measurePoints.size >= 3) {
                    measurePoints
                } else {
                    measurePoints + aimingSnap!!.point
                }
            } else {
                measurePoints
            }

            if (effectiveMeasurePts.size >= 2) {
                reusablePath.reset()
                effectiveMeasurePts.forEachIndexed { idx, pt ->
                    val px = sx(pt.x)
                    val py = sy(pt.y)
                    if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                }
                if (measureMode == CadMeasureMode.AREA && (areaClosed || effectiveMeasurePts.size >= 3)) {
                    if (areaClosed) reusablePath.close()
                    if (effectiveMeasurePts.size >= 3) {
                        val fillPath = Path(reusablePath).apply { close() }
                        canvas.drawPath(fillPath, fillPaint)
                    }
                }
                canvas.drawPath(reusablePath, dashOverlayPaint)
            }

            fillPaint.color = amber
            measurePoints.forEach { pt ->
                canvas.drawCircle(sx(pt.x), sy(pt.y), 7.5f, fillPaint)
            }
        }

        // 3. SikkatuCAD Draw Tool overlay + live dimension badge
        drawSession?.let { session ->
            val cursorPoint = if (isAiming && activeToolMode == CadToolMode.DRAW_LINE) aimingSnap?.point else null
            val prims = session.preview(cursorPoint)
            val toolColor = CadEngine.adaptColorForBackground(session.colorArgb, isDarkBg)
            overlayPaint.color = toolColor
            overlayPaint.strokeWidth = 3.2f
            for (prim in prims) {
                when (prim) {
                    is CadDrawPreviewPrim.Poly -> {
                        if (prim.points.size >= 2) {
                            reusablePath.reset()
                            prim.points.forEachIndexed { idx, pt ->
                                val px = sx(pt.x)
                                val py = sy(pt.y)
                                if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                            }
                            if (prim.closed) reusablePath.close()
                            canvas.drawPath(reusablePath, overlayPaint)
                        }
                    }
                    is CadDrawPreviewPrim.Circle -> {
                        val r = (prim.radius * scale).toFloat().coerceAtLeast(1f)
                        canvas.drawCircle(sx(prim.center.x), sy(prim.center.y), r, overlayPaint)
                    }
                    is CadDrawPreviewPrim.Arc -> {
                        val cx = sx(prim.center.x)
                        val cy = sy(prim.center.y)
                        val r = (prim.radius * scale).toFloat().coerceAtLeast(1f)
                        reusableArcRect.set(cx - r, cy - r, cx + r, cy + r)
                        val sweep = (prim.endAngleDeg - prim.startAngleDeg).let { if (it <= 0.001) 360.0 else it }
                        canvas.drawArc(reusableArcRect, -prim.startAngleDeg.toFloat(), -sweep.toFloat(), false, overlayPaint)
                    }
                    is CadDrawPreviewPrim.Mark -> {
                        val mx = sx(prim.at.x)
                        val my = sy(prim.at.y)
                        canvas.drawLine(mx - 12f, my, mx + 12f, my, overlayPaint)
                        canvas.drawLine(mx, my - 12f, mx, my + 12f, overlayPaint)
                    }
                    is CadDrawPreviewPrim.Text -> {
                        textPaint.color = toolColor
                        textPaint.textSize = max(14f * density, (prim.height * scale).toFloat().coerceAtMost(48f * density))
                        canvas.drawText(prim.text, sx(prim.at.x), sy(prim.at.y), textPaint)
                    }
                }
            }
            fillPaint.color = Color.rgb(52, 211, 153)
            session.points.forEach { pt ->
                val px = sx(pt.x)
                val py = sy(pt.y)
                canvas.drawCircle(px, py, 7f, fillPaint)
                canvas.drawCircle(px, py, 8f, overlayPaint)
            }

            val liveLabel = session.liveLabel(cursorPoint)
            val labelAnchor = cursorPoint ?: session.points.lastOrNull()
            if (liveLabel != null && labelAnchor != null) {
                drawFloatingMeasureChip(canvas, sx(labelAnchor.x), sy(labelAnchor.y), liveLabel)
            }
        }

        // 4. Active OSNAP glyph + snap badge while aiming (Corner / Endpoint / Midpoint / Center / Intersection)
        if (isAiming && aimingSnap != null) {
            val snapRes = aimingSnap!!
            val ax = sx(snapRes.point.x)
            val ay = sy(snapRes.point.y)
            drawOsnapMarker(canvas, ax, ay, snapRes, sizePx = 10f * density)
            if (activeToolMode == CadToolMode.MEASURE && measurePoints.isNotEmpty()) {
                val prev = measurePoints.last()
                val m = CadEngine.measureDistance(prev, snapRes.point)
                drawFloatingMeasureChip(
                    canvas,
                    ax,
                    ay,
                    "L ${String.format(Locale.US, "%.3f", m.distance)}  ${String.format(Locale.US, "%.1f°", m.angleDeg)}"
                )
            } else if (snapRes.snappedToVertex && snapRes.snapKind != null) {
                drawFloatingMeasureChip(canvas, ax, ay, snapRes.snapKind.label)
            }
        }
    }

    private fun drawOsnapMarker(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        snap: CadSnapResult,
        sizePx: Float
    ) {
        val snapColor = if (snap.snappedToVertex) Color.rgb(52, 211, 153) else Color.WHITE
        overlayPaint.color = snapColor
        overlayPaint.strokeWidth = 2.6f
        when (snap.snapKind) {
            CadSnapKind.ENDPOINT, CadSnapKind.CORNER -> {
                canvas.drawRect(cx - sizePx, cy - sizePx, cx + sizePx, cy + sizePx, overlayPaint)
            }
            CadSnapKind.MIDPOINT -> {
                reusablePath.reset()
                reusablePath.moveTo(cx, cy - sizePx * 1.15f)
                reusablePath.lineTo(cx - sizePx, cy + sizePx * 0.85f)
                reusablePath.lineTo(cx + sizePx, cy + sizePx * 0.85f)
                reusablePath.close()
                canvas.drawPath(reusablePath, overlayPaint)
            }
            CadSnapKind.CENTER -> {
                canvas.drawCircle(cx, cy, sizePx, overlayPaint)
                canvas.drawCircle(cx, cy, 2.5f, overlayPaint)
            }
            CadSnapKind.QUADRANT -> {
                reusablePath.reset()
                reusablePath.moveTo(cx, cy - sizePx * 1.1f)
                reusablePath.lineTo(cx + sizePx * 1.1f, cy)
                reusablePath.lineTo(cx, cy + sizePx * 1.1f)
                reusablePath.lineTo(cx - sizePx * 1.1f, cy)
                reusablePath.close()
                canvas.drawPath(reusablePath, overlayPaint)
            }
            CadSnapKind.INTERSECTION -> {
                canvas.drawLine(cx - sizePx, cy - sizePx, cx + sizePx, cy + sizePx, overlayPaint)
                canvas.drawLine(cx - sizePx, cy + sizePx, cx + sizePx, cy - sizePx, overlayPaint)
            }
            null -> {
                canvas.drawCircle(cx, cy, sizePx, overlayPaint)
            }
        }
    }

    private fun drawCoordArrowCallout(
        canvas: Canvas,
        tipX: Float,
        tipY: Float,
        point: CadPoint,
        rawColorArgb: Int,
        textScale: Float,
        preferDown: Boolean
    ) {
        val adaptedColor = CadEngine.adaptColorForBackground(rawColorArgb, isDarkBg)
        val xStr = "X: ${String.format(Locale.US, "%.3f", point.x)}"
        val yStr = "Y: ${String.format(Locale.US, "%.3f", point.y)}"
        val scaledTextPx = (12.5f * density) * textScale.coerceIn(0.65f, 2.0f)

        textPaint.textSize = scaledTextPx
        val prevTypeface = textPaint.typeface
        textPaint.typeface = android.graphics.Typeface.MONOSPACE

        val textW = max(textPaint.measureText(xStr), textPaint.measureText(yStr))
        val fm = textPaint.fontMetrics
        val lineH = (fm.descent - fm.ascent) * 1.15f
        val padH = 9f * density * textScale.coerceIn(0.75f, 1.4f)
        val padV = 6f * density * textScale.coerceIn(0.75f, 1.4f)
        val boxW = textW + padH * 2f
        val boxH = lineH * 2f + padV * 2f

        val leaderDx = 34f * density
        val leaderDy = 30f * density
        val shoulderLen = 14f * density

        val goLeft = tipX + leaderDx + shoulderLen + boxW > width - 10f * density
        val goDown = preferDown || (tipY - leaderDy - boxH < 10f * density)
        val dirX = if (goLeft) -1f else 1f
        val dirY = if (goDown) 1f else -1f

        val elbowX = tipX + dirX * leaderDx
        val elbowY = tipY + dirY * leaderDy
        val endX = elbowX + dirX * shoulderLen
        val endY = elbowY

        val boxLeft = (if (goLeft) endX - boxW else endX).coerceIn(8f * density, max(8f * density, width - boxW - 8f * density))
        val boxTop = (elbowY - boxH / 2f).coerceIn(8f * density, max(8f * density, height - boxH - 8f * density))

        // Leader polyline (tip -> elbow -> label box edge)
        overlayPaint.color = adaptedColor
        overlayPaint.strokeWidth = 2.6f * density * 0.45f
        canvas.drawLine(tipX, tipY, elbowX, elbowY, overlayPaint)
        canvas.drawLine(elbowX, elbowY, endX, endY, overlayPaint)

        // Crisp filled arrowhead pointing at exact coordinate (tipX, tipY)
        val vx = elbowX - tipX
        val vy = elbowY - tipY
        val len = hypot(vx.toDouble(), vy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = vx / len
        val uy = vy / len
        val arrowLen = 11f * density
        val arrowHalfW = 4.6f * density
        val baseX = tipX + ux * arrowLen
        val baseY = tipY + uy * arrowLen
        val px = -uy * arrowHalfW
        val py = ux * arrowHalfW

        reusablePath.reset()
        reusablePath.moveTo(tipX, tipY)
        reusablePath.lineTo(baseX + px, baseY + py)
        reusablePath.lineTo(baseX - px, baseY - py)
        reusablePath.close()
        fillPaint.color = adaptedColor
        canvas.drawPath(reusablePath, fillPaint)

        // Rounded coordinate callout card
        val prevBg = chipBgPaint.color
        chipBgPaint.color = if (isDarkBg) Color.argb(236, 13, 19, 31) else Color.argb(242, 255, 255, 255)
        reusableArcRect.set(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)
        val cornerR = 8f * density
        canvas.drawRoundRect(reusableArcRect, cornerR, cornerR, chipBgPaint)
        chipBgPaint.color = prevBg

        overlayPaint.color = adaptedColor
        overlayPaint.strokeWidth = 1.6f * density
        canvas.drawRoundRect(reusableArcRect, cornerR, cornerR, overlayPaint)

        textPaint.color = adaptedColor
        val firstBaseline = boxTop + padV - fm.ascent
        canvas.drawText(xStr, boxLeft + padH, firstBaseline, textPaint)
        canvas.drawText(yStr, boxLeft + padH, firstBaseline + lineH, textPaint)
        textPaint.typeface = prevTypeface
    }

    private fun drawFloatingMeasureChip(canvas: Canvas, x: Float, y: Float, text: String) {
        textPaint.color = Color.WHITE
        textPaint.textSize = 12f * density
        val tw = textPaint.measureText(text)
        val padH = 10f * density
        val padV = 6f * density
        val cx = x.coerceIn(tw / 2f + padH + 8f, max(tw / 2f + padH + 8f, width - tw / 2f - padH - 8f))
        val cy = (y - 38f * density).coerceAtLeast(36f * density)
        reusableArcRect.set(cx - tw / 2f - padH, cy - 16f * density, cx + tw / 2f + padH, cy + padV)
        canvas.drawRoundRect(reusableArcRect, 10f * density, 10f * density, chipBgPaint)
        canvas.drawText(text, cx - tw / 2f, cy, textPaint)
    }

    /**
     * SikkatuCAD-style Magnifier Loupe in the top corner opposite the user's finger:
     * renders the nearby entities zoomed 2.8x around the snapped/cursor world point.
     */
    private fun drawMagnifierLoupe(
        canvas: Canvas,
        doc: DxfDrawing,
        bounds: CadBounds,
        bs: Double,
        fingerX: Float,
        fingerY: Float,
        snap: CadSnapResult
    ) {
        val margin = 16f * density
        val r = loupeRadiusPx
        val onRight = fingerX < width * 0.5f
        val loupeCx = if (onRight) width - margin - r else margin + r
        val loupeCy = margin + r

        reusableLoupeRect.set(loupeCx - r, loupeCy - r, loupeCx + r, loupeCy + r)
        reusableClipPath.reset()
        reusableClipPath.addCircle(loupeCx, loupeCy, r, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(reusableClipPath)
        canvas.drawRect(reusableLoupeRect, backgroundPaint)

        val loupeScale = (bs * zoom * LOUPE_MULTIPLIER).toFloat()
        val fakeCenterX = loupeCx - ((snap.point.x - bounds.centerX) * loupeScale).toFloat()
        val fakeCenterY = loupeCy + ((snap.point.y - bounds.centerY) * loupeScale).toFloat()

        drawDrawingScene(
            canvas = canvas,
            doc = doc,
            bounds = bounds,
            scale = loupeScale,
            centerX = fakeCenterX,
            centerY = fakeCenterY,
            viewW = width.toFloat(),
            viewH = height.toFloat()
        )

        // Loupe center crosshair + OSNAP marker
        overlayPaint.color = if (snap.snappedToVertex) Color.rgb(52, 211, 153) else accentColorInt
        overlayPaint.strokeWidth = 2.2f
        canvas.drawLine(loupeCx - 16f, loupeCy, loupeCx + 16f, loupeCy, overlayPaint)
        canvas.drawLine(loupeCx, loupeCy - 16f, loupeCx, loupeCy + 16f, overlayPaint)
        if (snap.snappedToVertex) {
            drawOsnapMarker(canvas, loupeCx, loupeCy, snap, sizePx = 9f * density * 0.5f)
        }
        canvas.restore()

        loupeBorderPaint.color = if (snap.snappedToVertex) Color.rgb(52, 211, 153) else accentColorInt
        canvas.drawCircle(loupeCx, loupeCy, r, loupeBorderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val aimingTool = activeToolMode != CadToolMode.PAN_ZOOM
        if (!aimingTool) {
            gestureDetector.onTouchEvent(event)
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isMultiTouchGesture = false
                lastTouchX = event.x
                lastTouchY = event.y
                if (aimingTool) {
                    isAiming = true
                    showLoupe = false
                    aimingScreenX = event.x
                    aimingScreenY = event.y
                    aimingSnap = resolveSnapAtScreen(event.x, event.y)
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                isMultiTouchGesture = true
                isAiming = false
                showLoupe = false
                val f = focusOf(event)
                lastFocusX = f.first
                lastFocusY = f.second
                lastTouchX = event.x
                lastTouchY = event.y
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                if (scaleDetector.isInProgress || event.pointerCount > 1 || isMultiTouchGesture) {
                    if (event.pointerCount > 1 && !scaleDetector.isInProgress) {
                        val f = focusOf(event)
                        panX += f.first - lastFocusX
                        panY += f.second - lastFocusY
                        lastFocusX = f.first
                        lastFocusY = f.second
                        invalidate()
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                    return true
                }
                if (aimingTool && isAiming) {
                    val moveDist = hypot(event.x - lastTouchX, event.y - lastTouchY)
                    if (moveDist > touchSlopPx) showLoupe = true
                    aimingScreenX = event.x
                    aimingScreenY = event.y
                    aimingSnap = resolveSnapAtScreen(event.x, event.y)
                    invalidate()
                } else if (!aimingTool && event.pointerCount == 1) {
                    panX += event.x - lastTouchX
                    panY += event.y - lastTouchY
                    lastTouchX = event.x
                    lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingIdx = if (event.actionIndex == 0) 1 else 0
                if (remainingIdx < event.pointerCount) {
                    lastTouchX = event.getX(remainingIdx)
                    lastTouchY = event.getY(remainingIdx)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (aimingTool && isAiming && !isMultiTouchGesture) {
                    resolveSnapAtScreen(event.x, event.y)?.let { snap ->
                        listener?.onPointTapped(snap)
                    }
                }
                isAiming = false
                showLoupe = false
                aimingSnap = null
                isMultiTouchGesture = false
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                isAiming = false
                showLoupe = false
                aimingSnap = null
                isMultiTouchGesture = false
                invalidate()
            }
        }
        return true
    }

    private fun resolveSnapAtScreen(screenX: Float, screenY: Float): CadSnapResult? {
        val doc = drawing ?: return null
        val bounds = doc.bounds ?: return null
        val scale = (baseScale(bounds) * zoom).toFloat().coerceAtLeast(1e-12f)
        val centerX = width / 2f + panX
        val centerY = height / 2f + panY
        val worldPt = CadPoint(
            x = bounds.centerX + (screenX - centerX) / scale,
            y = bounds.centerY - (screenY - centerY) / scale
        )
        if (!snapEnabled) {
            return CadSnapResult(worldPt, snappedToVertex = false)
        }
        val maxWorldRadius = (snapRadiusPx * 1.25f / scale).toDouble().coerceAtLeast(1e-9)
        return if (snapTargets.isNotEmpty()) {
            CadEngine.findNearestSnapTarget(
                worldPoint = worldPt,
                snapTargets = snapTargets,
                maxWorldRadius = maxWorldRadius,
                entities = doc.entities,
                hiddenLayers = hiddenLayers
            )
        } else {
            CadEngine.findNearestSnapPoint(worldPt, snapVertices, maxWorldRadius)
        }
    }

    private fun baseScale(bounds: CadBounds): Double {
        if (width <= 0 || height <= 0) return 1.0
        val pad = 32.0 * density
        val availW = (width - pad * 2).coerceAtLeast(1.0)
        val availH = (height - pad * 2).coerceAtLeast(1.0)
        return min(availW / bounds.width, availH / bounds.height).coerceAtLeast(1e-12)
    }

    private fun focusOf(event: MotionEvent): Pair<Float, Float> {
        var sx = 0f
        var sy = 0f
        val count = event.pointerCount.coerceAtLeast(1)
        for (i in 0 until count) {
            sx += event.getX(i)
            sy += event.getY(i)
        }
        return (sx / count) to (sy / count)
    }

    private fun niceStep(raw: Double): Double? {
        if (!raw.isFinite() || raw <= 0.0) return null
        val exp = floor(log10(raw))
        val pow10 = 10.0.pow(exp)
        val f = raw / pow10
        val niceF = when {
            f <= 1.5 -> 1.0
            f <= 3.5 -> 2.0
            f <= 7.5 -> 5.0
            else -> 10.0
        }
        return niceF * pow10
    }

    private data class DxfBoundsKey(
        val sourceFormat: String,
        val acadVersion: String?,
        val bounds: CadBounds?
    )

    companion object {
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 5000f
        private const val LOUPE_MULTIPLIER = 2.8f
    }
}

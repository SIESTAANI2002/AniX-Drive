package com.animesh.anix.drive.ui.viewer

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class CadDrawToolKind(val label: String) {
    LINE("Line"),
    POLYLINE("Polyline"),
    RECT("Rect"),
    CIRCLE("Circle"),
    ARC("Arc"),
    TEXT("Text")
}

sealed interface CadDrawPreviewPrim {
    data class Poly(val points: List<CadPoint>, val closed: Boolean = false) : CadDrawPreviewPrim
    data class Circle(val center: CadPoint, val radius: Double) : CadDrawPreviewPrim
    data class Arc(
        val center: CadPoint,
        val radius: Double,
        val startAngleDeg: Double,
        val endAngleDeg: Double
    ) : CadDrawPreviewPrim
    data class Mark(val at: CadPoint) : CadDrawPreviewPrim
    data class Text(val at: CadPoint, val text: String, val height: Double) : CadDrawPreviewPrim
}

/**
 * Port of SikkatuCAD's `DrawTool` state & geometry engine adapted to immutable Compose state
 * and `DxfEntity` outputs.
 */
data class CadDrawSession(
    val kind: CadDrawToolKind = CadDrawToolKind.LINE,
    val points: List<CadPoint> = emptyList(),
    val closedPolyline: Boolean = false,
    val textValue: String = "",
    val textHeight: Double = 2.5,
    val layer: String = "ANIX_CAD_EDITS",
    val aciIndex: Int = 4
) {
    val colorArgb: Int
        get() = CadEngine.aciToArgb(aciIndex)

    val requiredPoints: Int
        get() = when (kind) {
            CadDrawToolKind.TEXT -> 1
            CadDrawToolKind.LINE,
            CadDrawToolKind.POLYLINE,
            CadDrawToolKind.RECT,
            CadDrawToolKind.CIRCLE -> 2
            CadDrawToolKind.ARC -> 3
        }

    val isUnbounded: Boolean
        get() = kind == CadDrawToolKind.POLYLINE

    val canConfirm: Boolean
        get() = buildEntity() != null

    fun withAddedPoint(point: CadPoint): CadDrawSession =
        copy(points = points + point)

    fun undoPoint(): CadDrawSession =
        if (points.isNotEmpty()) copy(points = points.dropLast(1)) else this

    fun clearPoints(): CadDrawSession =
        copy(points = emptyList())

    fun promptText(): String {
        val n = points.size
        return when (kind) {
            CadDrawToolKind.LINE -> when (n) {
                0 -> "Line: Tap start point (drag for precision loupe)"
                1 -> "Line: Tap end point"
                else -> "Line ready"
            }
            CadDrawToolKind.POLYLINE -> when (n) {
                0 -> "Polyline: Tap start vertex"
                1 -> "Polyline: Tap next vertex"
                else -> "Polyline ($n pts): Tap next vertex or Done"
            }
            CadDrawToolKind.RECT -> when (n) {
                0 -> "Rectangle: Tap 1st corner"
                1 -> "Rectangle: Tap opposite corner"
                else -> "Rectangle ready"
            }
            CadDrawToolKind.CIRCLE -> when (n) {
                0 -> "Circle: Tap center point"
                1 -> "Circle: Tap radius point"
                else -> "Circle ready"
            }
            CadDrawToolKind.ARC -> when (n) {
                0 -> "Arc: Tap center point"
                1 -> "Arc: Tap start point (sets radius)"
                2 -> "Arc: Tap end angle point"
                else -> "Arc ready"
            }
            CadDrawToolKind.TEXT -> {
                if (textValue.isBlank()) {
                    "Text: Tap placement point to enter label"
                } else {
                    "Text \"$textValue\": Tap point to place"
                }
            }
        }
    }

    fun preview(cursor: CadPoint?): List<CadDrawPreviewPrim> {
        val effective = if (cursor != null && (isUnbounded || points.size < requiredPoints)) {
            points + cursor
        } else {
            points
        }
        if (effective.isEmpty()) return emptyList()
        val out = ArrayList<CadDrawPreviewPrim>()
        when (kind) {
            CadDrawToolKind.LINE -> {
                if (effective.size >= 2) {
                    out += CadDrawPreviewPrim.Poly(listOf(effective[0], effective[1]))
                } else {
                    out += CadDrawPreviewPrim.Mark(effective[0])
                }
            }
            CadDrawToolKind.POLYLINE -> {
                if (effective.size >= 2) {
                    out += CadDrawPreviewPrim.Poly(effective, closed = closedPolyline && effective.size > 2)
                } else {
                    out += CadDrawPreviewPrim.Mark(effective[0])
                }
            }
            CadDrawToolKind.RECT -> {
                if (effective.size >= 2) {
                    val a = effective[0]
                    val b = effective[1]
                    out += CadDrawPreviewPrim.Poly(
                        listOf(a, CadPoint(b.x, a.y), b, CadPoint(a.x, b.y)),
                        closed = true
                    )
                } else {
                    out += CadDrawPreviewPrim.Mark(effective[0])
                }
            }
            CadDrawToolKind.CIRCLE -> {
                out += CadDrawPreviewPrim.Mark(effective[0])
                if (effective.size >= 2) {
                    val r = dist(effective[0], effective[1])
                    if (r > 1e-6) {
                        out += CadDrawPreviewPrim.Circle(effective[0], r)
                        out += CadDrawPreviewPrim.Poly(listOf(effective[0], effective[1]))
                    }
                }
            }
            CadDrawToolKind.ARC -> {
                out += CadDrawPreviewPrim.Mark(effective[0])
                if (effective.size >= 2) {
                    val c = effective[0]
                    val r = dist(c, effective[1])
                    val a0 = angleDeg(c, effective[1])
                    out += CadDrawPreviewPrim.Poly(listOf(c, effective[1]))
                    if (effective.size >= 3 && r > 1e-6) {
                        val rawA1 = angleDeg(c, effective[2])
                        out += CadDrawPreviewPrim.Poly(listOf(c, polar(c, r, rawA1)))
                        out += CadDrawPreviewPrim.Arc(c, r, a0, ccwEnd(a0, rawA1))
                    }
                }
            }
            CadDrawToolKind.TEXT -> {
                out += CadDrawPreviewPrim.Mark(effective[0])
                out += CadDrawPreviewPrim.Text(
                    at = effective[0],
                    text = textValue.ifBlank { "Text" },
                    height = textHeight
                )
            }
        }
        return out
    }

    fun liveLabel(cursor: CadPoint?): String? {
        val effective = if (cursor != null && (isUnbounded || points.size < requiredPoints)) {
            points + cursor
        } else {
            points
        }
        if (effective.size < 2) return null
        return when (kind) {
            CadDrawToolKind.LINE,
            CadDrawToolKind.POLYLINE -> {
                val a = effective[effective.size - 2]
                val b = effective[effective.size - 1]
                "L ${num(dist(a, b))}  ${num(angleDeg(a, b))}°"
            }
            CadDrawToolKind.RECT -> {
                val w = abs(effective[1].x - effective[0].x)
                val h = abs(effective[1].y - effective[0].y)
                "${num(w)} × ${num(h)}"
            }
            CadDrawToolKind.CIRCLE -> "R ${num(dist(effective[0], effective[1]))}"
            CadDrawToolKind.ARC -> {
                val c = effective[0]
                val r = dist(c, effective[1])
                if (effective.size >= 3) {
                    val a0 = angleDeg(c, effective[1])
                    val a1 = ccwEnd(a0, angleDeg(c, effective[2])) % 360.0
                    "R ${num(r)}  ${num(a0)}°→${num(a1)}°"
                } else {
                    "R ${num(r)}"
                }
            }
            CadDrawToolKind.TEXT -> null
        }
    }

    fun buildEntity(): DxfEntity? = when (kind) {
        CadDrawToolKind.LINE -> {
            if (points.size < 2) null
            else DxfEntity.Line(layer = layer, colorArgb = colorArgb, start = points[0], end = points[1])
        }
        CadDrawToolKind.POLYLINE -> {
            if (points.size < 2) null
            else DxfEntity.Polyline(layer = layer, colorArgb = colorArgb, points = points, closed = closedPolyline)
        }
        CadDrawToolKind.RECT -> {
            if (points.size < 2) null
            else {
                val a = points[0]
                val b = points[1]
                if (abs(b.x - a.x) <= 1e-6 && abs(b.y - a.y) <= 1e-6) null
                else DxfEntity.Polyline(
                    layer = layer,
                    colorArgb = colorArgb,
                    points = listOf(a, CadPoint(b.x, a.y), b, CadPoint(a.x, b.y)),
                    closed = true
                )
            }
        }
        CadDrawToolKind.CIRCLE -> {
            if (points.size < 2) null
            else {
                val r = dist(points[0], points[1])
                if (r <= 1e-6) null
                else DxfEntity.Circle(layer = layer, colorArgb = colorArgb, center = points[0], radius = r)
            }
        }
        CadDrawToolKind.ARC -> {
            if (points.size < 3) null
            else {
                val c = points[0]
                val r = dist(c, points[1])
                if (r <= 1e-6) null
                else {
                    val a0 = angleDeg(c, points[1])
                    val a1 = ccwEnd(a0, angleDeg(c, points[2])) % 360.0
                    DxfEntity.Arc(
                        layer = layer,
                        colorArgb = colorArgb,
                        center = c,
                        radius = r,
                        startAngleDeg = a0,
                        endAngleDeg = a1
                    )
                }
            }
        }
        CadDrawToolKind.TEXT -> {
            if (points.isEmpty() || textValue.isBlank()) null
            else DxfEntity.TextLabel(
                layer = layer,
                colorArgb = colorArgb,
                position = points[0],
                text = textValue.trim(),
                height = textHeight.coerceAtLeast(0.5)
            )
        }
    }

    companion object {
        val QUICK_ACI_SWATCHES: List<Pair<Int, String>> = listOf(
            4 to "Cyan",
            1 to "Red",
            2 to "Yellow",
            3 to "Green",
            5 to "Blue",
            6 to "Magenta",
            7 to "White",
            30 to "Orange"
        )

        private fun dist(a: CadPoint, b: CadPoint): Double = hypot(b.x - a.x, b.y - a.y)

        private fun angleDeg(from: CadPoint, to: CadPoint): Double {
            val a = Math.toDegrees(atan2(to.y - from.y, to.x - from.x))
            return if (a < 0.0) a + 360.0 else a
        }

        private fun polar(center: CadPoint, radius: Double, deg: Double): CadPoint {
            val rad = deg * (PI / 180.0)
            return CadPoint(center.x + radius * cos(rad), center.y + radius * sin(rad))
        }

        private fun ccwEnd(startDeg: Double, endDeg: Double): Double {
            var e = endDeg
            while (e <= startDeg) e += 360.0
            return e
        }

        private fun num(v: Double): String =
            if (!v.isFinite()) "0.000" else String.format(Locale.US, "%.3f", v)
    }
}

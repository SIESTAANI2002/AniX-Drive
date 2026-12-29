package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class CadPoint(
    val x: Double,
    val y: Double
)

enum class CadSnapKind(val label: String) {
    ENDPOINT("ENDPOINT"),
    CORNER("CORNER"),
    MIDPOINT("MIDPOINT"),
    CENTER("CENTER"),
    QUADRANT("QUADRANT"),
    INTERSECTION("INTERSECTION")
}

data class CadSnapTarget(
    val point: CadPoint,
    val kind: CadSnapKind
)

data class CadSnapResult(
    val point: CadPoint,
    val snappedToVertex: Boolean,
    val snapKind: CadSnapKind? = null
)

data class CadMeasureResult(
    val start: CadPoint,
    val end: CadPoint,
    val distance: Double,
    val deltaX: Double,
    val deltaY: Double,
    val angleDeg: Double
)

enum class CadMeasureMode(val label: String) {
    DISTANCE("Distance"),
    POLYLINE("Polyline"),
    AREA("Closed Area"),
    ANGLE("Angle")
}

data class CadPolylineMeasureResult(
    val points: List<CadPoint>,
    val segmentLengths: List<Double>,
    val totalLength: Double,
    val closed: Boolean
)

data class CadAreaMeasureResult(
    val points: List<CadPoint>,
    val area: Double,
    val perimeter: Double,
    val centroid: CadPoint
)

data class CadBounds(
    val minX: Double,
    val minY: Double,
    val maxX: Double,
    val maxY: Double
) {
    val width: Double get() = (maxX - minX).coerceAtLeast(1e-6)
    val height: Double get() = (maxY - minY).coerceAtLeast(1e-6)
    val centerX: Double get() = (minX + maxX) / 2.0
    val centerY: Double get() = (minY + maxY) / 2.0
}

data class DxfLayer(
    val name: String,
    val colorArgb: Int,
    val entityCount: Int = 0
)

sealed class DxfEntity {
    abstract val layer: String
    abstract val colorArgb: Int

    data class Line(
        override val layer: String,
        override val colorArgb: Int,
        val start: CadPoint,
        val end: CadPoint
    ) : DxfEntity()

    data class Polyline(
        override val layer: String,
        override val colorArgb: Int,
        val points: List<CadPoint>,
        val closed: Boolean
    ) : DxfEntity()

    data class Circle(
        override val layer: String,
        override val colorArgb: Int,
        val center: CadPoint,
        val radius: Double
    ) : DxfEntity()

    data class Arc(
        override val layer: String,
        override val colorArgb: Int,
        val center: CadPoint,
        val radius: Double,
        val startAngleDeg: Double,
        val endAngleDeg: Double
    ) : DxfEntity()

    data class Ellipse(
        override val layer: String,
        override val colorArgb: Int,
        val center: CadPoint,
        val majorAxisEnd: CadPoint,
        val ratio: Double
    ) : DxfEntity()

    data class Point(
        override val layer: String,
        override val colorArgb: Int,
        val position: CadPoint
    ) : DxfEntity()

    data class TextLabel(
        override val layer: String,
        override val colorArgb: Int,
        val position: CadPoint,
        val text: String,
        val height: Double
    ) : DxfEntity()
}

data class DxfDrawing(
    val entities: List<DxfEntity>,
    val layers: List<DxfLayer>,
    val bounds: CadBounds?,
    val acadVersion: String? = null,
    val sourceFormat: String = "DXF"
)

data class DwgInspectionResult(
    val versionCode: String,
    val versionLabel: String,
    val fileSizeBytes: Long,
    val isValidDwgSignature: Boolean,
    val previewBitmap: Bitmap?
)

sealed class CadLoadResult {
    data class Dxf(val drawing: DxfDrawing) : CadLoadResult()
    data class Dwg(val info: DwgInspectionResult, val decodeError: String? = null) : CadLoadResult()
    data class Unsupported(val extension: String, val message: String) : CadLoadResult()
}

object CadEngine {

    fun loadFromFile(file: File, extension: String): CadLoadResult {
        val ext = extension.lowercase(Locale.ROOT)
        return when (ext) {
            "dxf" -> {
                val bytes = file.readBytes()
                val header = String(bytes, 0, bytes.size.coerceAtMost(24), Charsets.US_ASCII)
                if (header.startsWith("AutoCAD Binary DXF")) {
                    CadLoadResult.Unsupported(
                        extension = "DXF",
                        message = "Binary DXF detected. Export as ASCII DXF for interactive 2D layer rendering, or open with an external CAD app."
                    )
                } else {
                    val text = decodeDxfBytesToText(bytes)
                    CadLoadResult.Dxf(parseAsciiDxf(text))
                }
            }
            "dwg" -> CadLoadResult.Dwg(inspectDwg(file))
            else -> CadLoadResult.Unsupported(
                extension = ext.uppercase(Locale.ROOT).ifBlank { "CAD" },
                message = "3D/Proprietary CAD format (.${ext.ifBlank { "cad" }}) — tap Open in External App to launch a dedicated CAD viewer."
            )
        }
    }

    /**
     * Full 256-entry AutoCAD Color Index (ACI) 0xRRGGBB table ported from SikkatuCAD `AciPalette`.
     * Index 0 = BYBLOCK, Index 256 = BYLAYER.
     */
    val ACI_RGB: IntArray = intArrayOf(
        0xFFFFFF, 0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0000FF, 0xFF00FF, 0xFFFFFF,
        0x808080, 0xC0C0C0, 0xFF0000, 0xFF7F7F, 0xA50000, 0xA55252, 0x7F0000, 0x7F3F3F,
        0x4C0000, 0x4C2626, 0x260000, 0x261313, 0xFF3F00, 0xFF9F7F, 0xA52900, 0xA56752,
        0x7F1F00, 0x7F4F3F, 0x4C1300, 0x4C2F26, 0x260900, 0x261713, 0xFF7F00, 0xFFBF7F,
        0xA55200, 0xA57C52, 0x7F3F00, 0x7F5F3F, 0x4C2600, 0x4C3926, 0x261300, 0x261C13,
        0xFFBF00, 0xFFDF7F, 0xA57C00, 0xA59152, 0x7F5F00, 0x7F6F3F, 0x4C3900, 0x4C4226,
        0x261C00, 0x262113, 0xFFFF00, 0xFFFF7F, 0xA5A500, 0xA5A552, 0x7F7F00, 0x7F7F3F,
        0x4C4C00, 0x4C4C26, 0x262600, 0x262613, 0xBFFF00, 0xDFFF7F, 0x7CA500, 0x91A552,
        0x5F7F00, 0x6F7F3F, 0x394C00, 0x424C26, 0x1C2600, 0x212613, 0x7FFF00, 0xBFFF7F,
        0x52A500, 0x7CA552, 0x3F7F00, 0x5F7F3F, 0x264C00, 0x394C26, 0x132600, 0x1C2613,
        0x3FFF00, 0x9FFF7F, 0x29A500, 0x67A552, 0x1F7F00, 0x4F7F3F, 0x134C00, 0x2F4C26,
        0x092600, 0x172613, 0x00FF00, 0x7FFF7F, 0x00A500, 0x52A552, 0x007F00, 0x3F7F3F,
        0x004C00, 0x264C26, 0x002600, 0x132613, 0x00FF3F, 0x7FFF9F, 0x00A529, 0x52A567,
        0x007F1F, 0x3F7F4F, 0x004C13, 0x264C2F, 0x002609, 0x132617, 0x00FF7F, 0x7FFFBF,
        0x00A552, 0x52A57C, 0x007F3F, 0x3F7F5F, 0x004C26, 0x264C39, 0x002613, 0x13261C,
        0x00FFBF, 0x7FFFDF, 0x00A57C, 0x52A591, 0x007F5F, 0x3F7F6F, 0x004C39, 0x264C42,
        0x00261C, 0x132621, 0x00FFFF, 0x7FFFFF, 0x00A5A5, 0x52A5A5, 0x007F7F, 0x3F7F7F,
        0x004C4C, 0x264C4C, 0x002626, 0x132626, 0x00BFFF, 0x7FDFFF, 0x007CA5, 0x5291A5,
        0x005F7F, 0x3F6F7F, 0x00394C, 0x26424C, 0x001C26, 0x132126, 0x007FFF, 0x7FBFFF,
        0x0052A5, 0x527CA5, 0x003F7F, 0x3F5F7F, 0x00264C, 0x26394C, 0x001326, 0x131C26,
        0x003FFF, 0x7F9FFF, 0x0029A5, 0x5267A5, 0x001F7F, 0x3F4F7F, 0x00134C, 0x262F4C,
        0x000926, 0x131726, 0x0000FF, 0x7F7FFF, 0x0000A5, 0x5252A5, 0x00007F, 0x3F3F7F,
        0x00004C, 0x26264C, 0x000026, 0x131326, 0x3F00FF, 0x9F7FFF, 0x2900A5, 0x6752A5,
        0x1F007F, 0x4F3F7F, 0x13004C, 0x2F264C, 0x090026, 0x171326, 0x7F00FF, 0xBF7FFF,
        0x5200A5, 0x7C52A5, 0x3F007F, 0x5F3F7F, 0x26004C, 0x39264C, 0x130026, 0x1C1326,
        0xBF00FF, 0xDF7FFF, 0x7C00A5, 0x9152A5, 0x5F007F, 0x6F3F7F, 0x39004C, 0x42264C,
        0x1C0026, 0x211326, 0xFF00FF, 0xFF7FFF, 0xA500A5, 0xA552A5, 0x7F007F, 0x7F3F7F,
        0x4C004C, 0x4C264C, 0x260026, 0x261326, 0xFF00BF, 0xFF7FDF, 0xA5007C, 0xA55291,
        0x7F005F, 0x7F3F6F, 0x4C0039, 0x4C2642, 0x26001C, 0x261321, 0xFF007F, 0xFF7FBF,
        0xA50052, 0xA5527C, 0x7F003F, 0x7F3F5F, 0x4C0026, 0x4C2639, 0x260013, 0x26131C,
        0xFF003F, 0xFF7F9F, 0xA50029, 0xA55267, 0x7F001F, 0x7F3F4F, 0x4C0013, 0x4C262F,
        0x260009, 0x261317, 0x333333, 0x5B5B5B, 0x848484, 0xADADAD, 0xD6D6D6, 0xFFFFFF
    )

    fun aciToArgb(aci: Int?): Int {
        val idx = abs(aci ?: 7)
        if (idx == 7 || idx == 0 || idx > 255) return 0xFFF1F5F9.toInt()
        return 0xFF000000.toInt() or ACI_RGB[idx]
    }

    /**
     * Port of SikkatuCAD `EntityColors.display`: ensures readable WCAG >= 3.0 contrast
     * on dark blueprint (`#08111F`) or crisp dark ink (`#0F172A`) for white lines on light paper.
     */
    fun adaptColorForBackground(argb: Int, isDarkBg: Boolean): Int {
        val rgb = argb and 0xFFFFFF
        if (!isDarkBg) {
            return if (rgb == 0xFFFFFF || rgb == 0xF1F5F9 || rgb == 0xE2E8F0) {
                0xFF0F172A.toInt()
            } else {
                argb
            }
        }
        val bg = 0x08111F
        var out = rgb
        var t = 0.0
        while (wcagContrast(out, bg) < 3.0 && t < 1.0) {
            t += 0.1
            val r = (((rgb shr 16) and 0xFF) + (255 - ((rgb shr 16) and 0xFF)) * t).toInt().coerceIn(0, 255)
            val g = (((rgb shr 8) and 0xFF) + (255 - ((rgb shr 8) and 0xFF)) * t).toInt().coerceIn(0, 255)
            val b = ((rgb and 0xFF) + (255 - (rgb and 0xFF)) * t).toInt().coerceIn(0, 255)
            out = (r shl 16) or (g shl 8) or b
        }
        return 0xFF000000.toInt() or out
    }

    private fun srgbChannel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
    }

    private fun wcagLuminance(rgb: Int): Double =
        0.2126 * srgbChannel((rgb shr 16) and 0xFF) +
            0.7152 * srgbChannel((rgb shr 8) and 0xFF) +
            0.0722 * srgbChannel(rgb and 0xFF)

    private fun wcagContrast(a: Int, b: Int): Double {
        val la = wcagLuminance(a)
        val lb = wcagLuminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    fun parseLibreDwgJson(
        json: String,
        fallbackAcadVersion: String? = null,
        sourceFormat: String = "DWG"
    ): DxfDrawing {
        val root = JSONObject(json)
        val acadVersion = root.optString("acadVersion")
            .takeIf { it.isNotBlank() && it != "null" }
            ?: fallbackAcadVersion

        val layerColors = mutableMapOf("0" to aciToArgb(7))
        val layersArray = root.optJSONArray("layers")
        if (layersArray != null) {
            for (i in 0 until layersArray.length()) {
                val obj = layersArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim().ifBlank { continue }
                val ci = if (obj.has("colorIndex")) obj.optInt("colorIndex", 7) else 7
                layerColors[name] = aciToArgb(ci)
            }
        }

        val entities = mutableListOf<DxfEntity>()
        val entsArray = root.optJSONArray("entities")
        if (entsArray != null) {
            for (i in 0 until entsArray.length()) {
                val obj = entsArray.optJSONObject(i) ?: continue
                val type = obj.optString("t").uppercase(Locale.ROOT)
                val layer = obj.optString("l").ifBlank { "0" }
                val colorIdx = if (obj.has("c")) obj.optInt("c", 7) else 7
                val resolvedColor = if (colorIdx != 256) aciToArgb(colorIdx) else (layerColors[layer] ?: aciToArgb(7))

                when (type) {
                    "LINE" -> {
                        val sObj = obj.optJSONObject("s")
                        val eObj = obj.optJSONObject("e")
                        if (sObj != null && eObj != null) {
                            val sx = sObj.optDouble("x", Double.NaN)
                            val sy = sObj.optDouble("y", Double.NaN)
                            val ex = eObj.optDouble("x", Double.NaN)
                            val ey = eObj.optDouble("y", Double.NaN)
                            if (sx.isFinite() && sy.isFinite() && ex.isFinite() && ey.isFinite()) {
                                entities.add(
                                    DxfEntity.Line(layer, resolvedColor, CadPoint(sx, sy), CadPoint(ex, ey))
                                )
                            }
                        }
                    }
                    "POLYLINE" -> {
                        val ptsArr = obj.optJSONArray("p")
                        if (ptsArr != null && ptsArr.length() >= 2) {
                            val pts = ArrayList<CadPoint>(ptsArr.length())
                            for (j in 0 until ptsArr.length()) {
                                val pObj = ptsArr.optJSONObject(j) ?: continue
                                val px = pObj.optDouble("x", Double.NaN)
                                val py = pObj.optDouble("y", Double.NaN)
                                if (px.isFinite() && py.isFinite()) {
                                    pts.add(CadPoint(px, py))
                                }
                            }
                            if (pts.size >= 2) {
                                entities.add(
                                    DxfEntity.Polyline(layer, resolvedColor, pts, obj.optBoolean("cl", false))
                                )
                            }
                        }
                    }
                    "CIRCLE" -> {
                        val ptObj = obj.optJSONObject("pt")
                        val r = obj.optDouble("r", 0.0)
                        if (ptObj != null && r.isFinite() && r > 0.0) {
                            val cx = ptObj.optDouble("x", Double.NaN)
                            val cy = ptObj.optDouble("y", Double.NaN)
                            if (cx.isFinite() && cy.isFinite()) {
                                entities.add(DxfEntity.Circle(layer, resolvedColor, CadPoint(cx, cy), r))
                            }
                        }
                    }
                    "ARC" -> {
                        val ptObj = obj.optJSONObject("pt")
                        val r = obj.optDouble("r", 0.0)
                        if (ptObj != null && r.isFinite() && r > 0.0) {
                            val cx = ptObj.optDouble("x", Double.NaN)
                            val cy = ptObj.optDouble("y", Double.NaN)
                            val sa = obj.optDouble("sa", 0.0)
                            val ea = obj.optDouble("ea", 360.0)
                            if (cx.isFinite() && cy.isFinite() && sa.isFinite() && ea.isFinite()) {
                                entities.add(DxfEntity.Arc(layer, resolvedColor, CadPoint(cx, cy), r, sa, ea))
                            }
                        }
                    }
                    "ELLIPSE" -> {
                        val ptObj = obj.optJSONObject("pt")
                        val majObj = obj.optJSONObject("maj")
                        if (ptObj != null && majObj != null) {
                            val cx = ptObj.optDouble("x", Double.NaN)
                            val cy = ptObj.optDouble("y", Double.NaN)
                            val mx = majObj.optDouble("x", 1.0)
                            val my = majObj.optDouble("y", 0.0)
                            val rat = obj.optDouble("rat", 0.5).coerceIn(0.01, 10.0)
                            if (cx.isFinite() && cy.isFinite() && mx.isFinite() && my.isFinite()) {
                                entities.add(DxfEntity.Ellipse(layer, resolvedColor, CadPoint(cx, cy), CadPoint(mx, my), rat))
                            }
                        }
                    }
                    "POINT" -> {
                        val ptObj = obj.optJSONObject("pt")
                        if (ptObj != null) {
                            val px = ptObj.optDouble("x", Double.NaN)
                            val py = ptObj.optDouble("y", Double.NaN)
                            if (px.isFinite() && py.isFinite()) {
                                entities.add(DxfEntity.Point(layer, resolvedColor, CadPoint(px, py)))
                            }
                        }
                    }
                    "TEXT" -> {
                        val ptObj = obj.optJSONObject("pt")
                        val txt = cleanDxfText(obj.optString("txt"))
                        val h = obj.optDouble("h", 2.5).coerceAtLeast(0.5)
                        if (ptObj != null && txt.isNotBlank()) {
                            val px = ptObj.optDouble("x", Double.NaN)
                            val py = ptObj.optDouble("y", Double.NaN)
                            if (px.isFinite() && py.isFinite()) {
                                entities.add(DxfEntity.TextLabel(layer, resolvedColor, CadPoint(px, py), txt, h))
                            }
                        }
                    }
                }
            }
        }

        val countsByLayer = entities.groupingBy { it.layer }.eachCount()
        val allLayerNames = (layerColors.keys + countsByLayer.keys).distinct()
        val resolvedLayers = allLayerNames.map { name ->
            DxfLayer(
                name = name,
                colorArgb = layerColors[name] ?: aciToArgb(7),
                entityCount = countsByLayer[name] ?: 0
            )
        }.filter { it.entityCount > 0 || it.name == "0" }

        return DxfDrawing(
            entities = entities,
            layers = resolvedLayers,
            bounds = computeBounds(entities),
            acadVersion = acadVersion,
            sourceFormat = sourceFormat
        )
    }

    fun exportToDxf(drawing: DxfDrawing): String {
        val sb = StringBuilder()
        fun pair(code: Int, value: Any) {
            sb.append(code).append('\n').append(value).append('\n')
        }
        fun num(v: Double): String = String.format(Locale.US, "%.6f", if (v.isFinite()) v else 0.0)

        pair(0, "SECTION")
        pair(2, "HEADER")
        pair(9, "\$ACADVER")
        pair(1, "AC1015")
        pair(0, "ENDSEC")

        pair(0, "SECTION")
        pair(2, "TABLES")
        pair(0, "TABLE")
        pair(2, "LAYER")
        pair(70, drawing.layers.size.coerceAtLeast(1))
        val layerNames = drawing.layers.map { it.name }.ifEmpty { listOf("0") }
        layerNames.forEach { layerName ->
            pair(0, "LAYER")
            pair(2, layerName)
            pair(70, 0)
            pair(62, 7)
        }
        pair(0, "ENDTAB")
        pair(0, "ENDSEC")

        pair(0, "SECTION")
        pair(2, "ENTITIES")
        drawing.entities.forEach { entity ->
            when (entity) {
                is DxfEntity.Line -> {
                    pair(0, "LINE")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.start.x))
                    pair(20, num(entity.start.y))
                    pair(11, num(entity.end.x))
                    pair(21, num(entity.end.y))
                }
                is DxfEntity.Polyline -> {
                    pair(0, "LWPOLYLINE")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(90, entity.points.size)
                    pair(70, if (entity.closed) 1 else 0)
                    entity.points.forEach { pt ->
                        pair(10, num(pt.x))
                        pair(20, num(pt.y))
                    }
                }
                is DxfEntity.Circle -> {
                    pair(0, "CIRCLE")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.center.x))
                    pair(20, num(entity.center.y))
                    pair(40, num(entity.radius))
                }
                is DxfEntity.Arc -> {
                    pair(0, "ARC")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.center.x))
                    pair(20, num(entity.center.y))
                    pair(40, num(entity.radius))
                    pair(50, num(entity.startAngleDeg))
                    pair(51, num(entity.endAngleDeg))
                }
                is DxfEntity.Ellipse -> {
                    pair(0, "ELLIPSE")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.center.x))
                    pair(20, num(entity.center.y))
                    pair(11, num(entity.majorAxisEnd.x))
                    pair(21, num(entity.majorAxisEnd.y))
                    pair(40, num(entity.ratio))
                }
                is DxfEntity.Point -> {
                    pair(0, "POINT")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.position.x))
                    pair(20, num(entity.position.y))
                }
                is DxfEntity.TextLabel -> {
                    pair(0, "TEXT")
                    pair(8, entity.layer)
                    pair(62, argbToApproxAci(entity.colorArgb))
                    pair(10, num(entity.position.x))
                    pair(20, num(entity.position.y))
                    pair(40, num(entity.height))
                    pair(1, entity.text.replace("\n", "\\P"))
                }
            }
        }
        pair(0, "ENDSEC")
        pair(0, "EOF")
        return sb.toString()
    }

    private fun argbToApproxAci(argb: Int): Int {
        val rgb = argb and 0xFFFFFF
        if (rgb == 0xF1F5F9 || rgb == 0xFFFFFF || rgb == 0xE2E8F0) return 7
        var bestIdx = 7
        var bestDist = Int.MAX_VALUE
        val r0 = (rgb shr 16) and 0xFF
        val g0 = (rgb shr 8) and 0xFF
        val b0 = rgb and 0xFF
        for (i in 1 until ACI_RGB.size) {
            val c = ACI_RGB[i]
            val dr = r0 - ((c shr 16) and 0xFF)
            val dg = g0 - ((c shr 8) and 0xFF)
            val db = b0 - (c and 0xFF)
            val d = dr * dr + dg * dg + db * db
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
                if (d == 0) break
            }
        }
        return bestIdx
    }

    fun appendLine(
        drawing: DxfDrawing,
        start: CadPoint,
        end: CadPoint,
        layerName: String = "ANIX_CAD_EDITS",
        colorArgb: Int = 0xFF00FFFF.toInt()
    ): DxfDrawing = appendEntity(
        drawing = drawing,
        entity = DxfEntity.Line(layer = layerName, colorArgb = colorArgb, start = start, end = end)
    )

    fun appendEntity(
        drawing: DxfDrawing,
        entity: DxfEntity
    ): DxfDrawing {
        val updatedEntities = drawing.entities + entity
        val updatedLayers = rebuildLayers(drawing.layers, updatedEntities)
        return drawing.copy(
            entities = updatedEntities,
            layers = updatedLayers,
            bounds = computeBounds(updatedEntities)
        )
    }

    fun rebuildLayers(existingLayers: List<DxfLayer>, entities: List<DxfEntity>): List<DxfLayer> {
        val existingColors = existingLayers.associate { it.name to it.colorArgb }
        val countsByLayer = entities.groupingBy { it.layer }.eachCount()
        val allNames = (existingColors.keys + countsByLayer.keys).distinct()
        return allNames.map { name ->
            DxfLayer(
                name = name,
                colorArgb = existingColors[name] ?: aciToArgb(4),
                entityCount = countsByLayer[name] ?: 0
            )
        }.filter { it.entityCount > 0 || it.name == "0" }
    }

    fun recomputeBounds(entities: List<DxfEntity>): CadBounds? = computeBounds(entities)

    fun collectSnapVertices(
        entities: List<DxfEntity>,
        hiddenLayers: Set<String> = emptySet()
    ): List<CadPoint> = collectSnapTargets(entities, hiddenLayers).map { it.point }

    fun collectSnapTargets(
        entities: List<DxfEntity>,
        hiddenLayers: Set<String> = emptySet()
    ): List<CadSnapTarget> {
        val pts = ArrayList<CadSnapTarget>(entities.size * 3)
        for (entity in entities) {
            if (entity.layer in hiddenLayers) continue
            when (entity) {
                is DxfEntity.Line -> {
                    pts.add(CadSnapTarget(entity.start, CadSnapKind.ENDPOINT))
                    pts.add(CadSnapTarget(entity.end, CadSnapKind.ENDPOINT))
                    pts.add(
                        CadSnapTarget(
                            CadPoint((entity.start.x + entity.end.x) * 0.5, (entity.start.y + entity.end.y) * 0.5),
                            CadSnapKind.MIDPOINT
                        )
                    )
                }
                is DxfEntity.Polyline -> {
                    val poly = entity.points
                    poly.forEachIndexed { idx, p ->
                        val kind = if (!entity.closed && (idx == 0 || idx == poly.lastIndex)) {
                            CadSnapKind.ENDPOINT
                        } else {
                            CadSnapKind.CORNER
                        }
                        pts.add(CadSnapTarget(p, kind))
                    }
                    for (idx in 0 until poly.lastIndex) {
                        val a = poly[idx]
                        val b = poly[idx + 1]
                        pts.add(CadSnapTarget(CadPoint((a.x + b.x) * 0.5, (a.y + b.y) * 0.5), CadSnapKind.MIDPOINT))
                    }
                    if (entity.closed && poly.size >= 3) {
                        val a = poly.last()
                        val b = poly.first()
                        pts.add(CadSnapTarget(CadPoint((a.x + b.x) * 0.5, (a.y + b.y) * 0.5), CadSnapKind.MIDPOINT))
                    }
                }
                is DxfEntity.Circle -> {
                    pts.add(CadSnapTarget(entity.center, CadSnapKind.CENTER))
                    pts.add(CadSnapTarget(CadPoint(entity.center.x + entity.radius, entity.center.y), CadSnapKind.QUADRANT))
                    pts.add(CadSnapTarget(CadPoint(entity.center.x - entity.radius, entity.center.y), CadSnapKind.QUADRANT))
                    pts.add(CadSnapTarget(CadPoint(entity.center.x, entity.center.y + entity.radius), CadSnapKind.QUADRANT))
                    pts.add(CadSnapTarget(CadPoint(entity.center.x, entity.center.y - entity.radius), CadSnapKind.QUADRANT))
                }
                is DxfEntity.Arc -> {
                    pts.add(CadSnapTarget(entity.center, CadSnapKind.CENTER))
                    val sRad = Math.toRadians(entity.startAngleDeg)
                    val eRad = Math.toRadians(entity.endAngleDeg)
                    pts.add(CadSnapTarget(CadPoint(entity.center.x + entity.radius * cos(sRad), entity.center.y + entity.radius * sin(sRad)), CadSnapKind.ENDPOINT))
                    pts.add(CadSnapTarget(CadPoint(entity.center.x + entity.radius * cos(eRad), entity.center.y + entity.radius * sin(eRad)), CadSnapKind.ENDPOINT))
                    val sweepDeg = ((entity.endAngleDeg - entity.startAngleDeg + 360.0) % 360.0).let { if (it <= 0.001) 360.0 else it }
                    val midRad = Math.toRadians(entity.startAngleDeg + sweepDeg * 0.5)
                    pts.add(CadSnapTarget(CadPoint(entity.center.x + entity.radius * cos(midRad), entity.center.y + entity.radius * sin(midRad)), CadSnapKind.MIDPOINT))
                }
                is DxfEntity.Ellipse -> pts.add(CadSnapTarget(entity.center, CadSnapKind.CENTER))
                is DxfEntity.Point -> pts.add(CadSnapTarget(entity.position, CadSnapKind.ENDPOINT))
                is DxfEntity.TextLabel -> pts.add(CadSnapTarget(entity.position, CadSnapKind.ENDPOINT))
            }
        }
        return pts
    }

    fun findNearestSnapPoint(
        worldPoint: CadPoint,
        snapVertices: List<CadPoint>,
        maxWorldRadius: Double
    ): CadSnapResult {
        return findNearestSnapTarget(
            worldPoint = worldPoint,
            snapTargets = snapVertices.map { CadSnapTarget(it, CadSnapKind.ENDPOINT) },
            maxWorldRadius = maxWorldRadius
        )
    }

    fun findNearestSnapTarget(
        worldPoint: CadPoint,
        snapTargets: List<CadSnapTarget>,
        maxWorldRadius: Double,
        entities: List<DxfEntity> = emptyList(),
        hiddenLayers: Set<String> = emptySet()
    ): CadSnapResult {
        if (maxWorldRadius <= 0.0) {
            return CadSnapResult(worldPoint, snappedToVertex = false)
        }
        var best: CadSnapTarget? = null
        var bestScore = Double.POSITIVE_INFINITY

        fun consider(candidate: CadSnapTarget) {
            val d = hypot(candidate.point.x - worldPoint.x, candidate.point.y - worldPoint.y)
            if (d <= maxWorldRadius) {
                val priorityBias = when (candidate.kind) {
                    CadSnapKind.ENDPOINT, CadSnapKind.CORNER, CadSnapKind.INTERSECTION -> 0.0
                    CadSnapKind.CENTER -> maxWorldRadius * 0.04
                    CadSnapKind.MIDPOINT -> maxWorldRadius * 0.08
                    CadSnapKind.QUADRANT -> maxWorldRadius * 0.12
                }
                val score = d + priorityBias
                if (score < bestScore) {
                    bestScore = score
                    best = candidate
                }
            }
        }

        for (target in snapTargets) {
            consider(target)
        }

        // Dynamic segment-to-segment intersections near the cursor
        if (entities.isNotEmpty()) {
            val boxR = maxWorldRadius * 2.5
            val minX = worldPoint.x - boxR
            val maxX = worldPoint.x + boxR
            val minY = worldPoint.y - boxR
            val maxY = worldPoint.y + boxR
            val nearSegments = ArrayList<Pair<CadPoint, CadPoint>>(24)
            for (entity in entities) {
                if (entity.layer in hiddenLayers) continue
                when (entity) {
                    is DxfEntity.Line -> {
                        if (maxOf(entity.start.x, entity.end.x) >= minX && minOf(entity.start.x, entity.end.x) <= maxX &&
                            maxOf(entity.start.y, entity.end.y) >= minY && minOf(entity.start.y, entity.end.y) <= maxY
                        ) {
                            nearSegments.add(entity.start to entity.end)
                        }
                    }
                    is DxfEntity.Polyline -> {
                        val pts = entity.points
                        for (i in 0 until pts.lastIndex) {
                            val a = pts[i]; val b = pts[i + 1]
                            if (maxOf(a.x, b.x) >= minX && minOf(a.x, b.x) <= maxX &&
                                maxOf(a.y, b.y) >= minY && minOf(a.y, b.y) <= maxY
                            ) {
                                nearSegments.add(a to b)
                            }
                        }
                        if (entity.closed && pts.size >= 3) {
                            val a = pts.last(); val b = pts.first()
                            if (maxOf(a.x, b.x) >= minX && minOf(a.x, b.x) <= maxX &&
                                maxOf(a.y, b.y) >= minY && minOf(a.y, b.y) <= maxY
                            ) {
                                nearSegments.add(a to b)
                            }
                        }
                    }
                    else -> Unit
                }
                if (nearSegments.size >= 36) break
            }
            for (i in 0 until nearSegments.size) {
                val (a1, a2) = nearSegments[i]
                for (j in i + 1 until nearSegments.size) {
                    val (b1, b2) = nearSegments[j]
                    segmentIntersection(a1, a2, b1, b2)?.let { inter ->
                        consider(CadSnapTarget(inter, CadSnapKind.INTERSECTION))
                    }
                }
            }
        }

        return if (best != null) {
            CadSnapResult(best!!.point, snappedToVertex = true, snapKind = best!!.kind)
        } else {
            CadSnapResult(worldPoint, snappedToVertex = false)
        }
    }

    private fun segmentIntersection(
        p1: CadPoint,
        p2: CadPoint,
        p3: CadPoint,
        p4: CadPoint
    ): CadPoint? {
        val d1x = p2.x - p1.x
        val d1y = p2.y - p1.y
        val d2x = p4.x - p3.x
        val d2y = p4.y - p3.y
        val denom = d1x * d2y - d1y * d2x
        if (abs(denom) < 1e-12) return null
        val t = ((p3.x - p1.x) * d2y - (p3.y - p1.y) * d2x) / denom
        val u = ((p3.x - p1.x) * d1y - (p3.y - p1.y) * d1x) / denom
        if (t in -1e-6..1.000001 && u in -1e-6..1.000001) {
            return CadPoint(p1.x + t * d1x, p1.y + t * d1y)
        }
        return null
    }

    fun measureDistance(a: CadPoint, b: CadPoint): CadMeasureResult {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val dist = hypot(dx, dy)
        val angleDeg = ((Math.toDegrees(atan2(dy, dx)) % 360.0) + 360.0) % 360.0
        return CadMeasureResult(
            start = a,
            end = b,
            distance = dist,
            deltaX = dx,
            deltaY = dy,
            angleDeg = angleDeg
        )
    }

    fun measurePolylineLength(points: List<CadPoint>, closed: Boolean = false): CadPolylineMeasureResult {
        if (points.size < 2) {
            return CadPolylineMeasureResult(points, emptyList(), 0.0, closed)
        }
        val segments = ArrayList<Double>(points.size)
        var total = 0.0
        for (i in 0 until points.lastIndex) {
            val d = hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
            segments.add(d)
            total += d
        }
        if (closed && points.size >= 3) {
            val closeSeg = hypot(points.first().x - points.last().x, points.first().y - points.last().y)
            segments.add(closeSeg)
            total += closeSeg
        }
        return CadPolylineMeasureResult(points, segments, total, closed)
    }

    fun measurePolygonArea(points: List<CadPoint>): CadAreaMeasureResult {
        if (points.size < 3) {
            val poly = measurePolylineLength(points, closed = false)
            val fallbackCentroid = points.firstOrNull() ?: CadPoint(0.0, 0.0)
            return CadAreaMeasureResult(points, 0.0, poly.totalLength, fallbackCentroid)
        }
        var sum = 0.0
        var cxAcc = 0.0
        var cyAcc = 0.0
        for (i in points.indices) {
            val p0 = points[i]
            val p1 = points[(i + 1) % points.size]
            val cross = p0.x * p1.y - p1.x * p0.y
            sum += cross
            cxAcc += (p0.x + p1.x) * cross
            cyAcc += (p0.y + p1.y) * cross
        }
        val signedArea = sum * 0.5
        val area = abs(signedArea)
        val centroid = if (area > 1e-9) {
            CadPoint(cxAcc / (6.0 * signedArea), cyAcc / (6.0 * signedArea))
        } else {
            CadPoint(points.map { it.x }.average(), points.map { it.y }.average())
        }
        val perimeter = measurePolylineLength(points, closed = true).totalLength
        return CadAreaMeasureResult(points, area, perimeter, centroid)
    }

    fun measureAngleDeg(a: CadPoint, vertex: CadPoint, b: CadPoint): Double {
        val v1x = a.x - vertex.x
        val v1y = a.y - vertex.y
        val v2x = b.x - vertex.x
        val v2y = b.y - vertex.y
        val mag = hypot(v1x, v1y) * hypot(v2x, v2y)
        if (mag <= 1e-9) return 0.0
        val cosTheta = ((v1x * v2x + v1y * v2y) / mag).coerceIn(-1.0, 1.0)
        return Math.toDegrees(kotlin.math.acos(cosTheta))
    }

    fun parseAsciiDxf(content: String): DxfDrawing {
        val lines = content.lines()
        val pairs = ArrayList<Pair<Int, String>>(lines.size / 2)
        var i = 0
        while (i + 1 < lines.size) {
            val code = lines[i].trim().toIntOrNull()
            if (code != null) {
                pairs.add(code to lines[i + 1].trimEnd('\r'))
                i += 2
            } else {
                i++
            }
        }

        val layerColors = mutableMapOf<String, Int>("0" to aciToArgb(7))
        val blocksMap = mutableMapOf<String, Pair<CadPoint, List<DxfEntity>>>()
        val rawInserts = mutableListOf<PendingDxfInsert>()
        val entities = mutableListOf<DxfEntity>()
        var acadVersion: String? = null

        var section = ""
        var inTable = ""
        var currentLayerName: String? = null
        var currentLayerColor: Int? = null
        var headerVar = ""

        // BLOCKS state
        var inBlock = false
        var currentBlockName = ""
        var currentBlockBase = CadPoint(0.0, 0.0)
        val currentBlockEntities = mutableListOf<DxfEntity>()

        var entityType = ""
        var eLayer = "0"
        var eColor: Int? = null
        var eBlockName = ""
        var x1 = 0.0
        var y1 = 0.0
        var x2 = 0.0
        var y2 = 0.0
        var r40 = 0.0
        var r41 = 1.0
        var r42 = 1.0
        var r50 = 0.0
        var r51 = 360.0
        var flags70 = 0
        var textVal = StringBuilder()
        val polyPts = mutableListOf<CadPoint>()
        var pendingX: Double? = null
        var activePolylineVertices: MutableList<CadPoint>? = null
        var activePolylineLayer = "0"
        var activePolylineColor: Int? = null
        var activePolylineClosed = false

        fun flushEntityInto(targetList: MutableList<DxfEntity>, isEntitiesSection: Boolean) {
            if (entityType.isBlank()) return
            val resolvedColor = aciToArgb(eColor)
            val fallbackLayerColor = layerColors[eLayer] ?: aciToArgb(7)
            val finalColor = if (eColor != null && eColor != 256) resolvedColor else fallbackLayerColor

            when (entityType) {
                "LINE" -> targetList.add(
                    DxfEntity.Line(eLayer, finalColor, CadPoint(x1, y1), CadPoint(x2, y2))
                )
                "CIRCLE" -> if (r40 > 0.0) {
                    targetList.add(DxfEntity.Circle(eLayer, finalColor, CadPoint(x1, y1), r40))
                }
                "ARC" -> if (r40 > 0.0) {
                    targetList.add(DxfEntity.Arc(eLayer, finalColor, CadPoint(x1, y1), r40, r50, r51))
                }
                "ELLIPSE" -> targetList.add(
                    DxfEntity.Ellipse(eLayer, finalColor, CadPoint(x1, y1), CadPoint(x2, y2), r40.coerceIn(0.01, 10.0))
                )
                "LWPOLYLINE", "SPLINE" -> {
                    val pts = polyPts.toList()
                    if (pts.size >= 2) {
                        targetList.add(DxfEntity.Polyline(eLayer, finalColor, pts, (flags70 and 1) == 1))
                    }
                }
                "SOLID", "3DFACE" -> {
                    val pts = listOf(CadPoint(x1, y1), CadPoint(x2, y2))
                    targetList.add(DxfEntity.Polyline(eLayer, finalColor, pts, false))
                }
                "POINT" -> targetList.add(DxfEntity.Point(eLayer, finalColor, CadPoint(x1, y1)))
                "TEXT", "MTEXT" -> {
                    val cleaned = cleanDxfText(textVal.toString())
                    if (cleaned.isNotBlank()) {
                        targetList.add(DxfEntity.TextLabel(eLayer, finalColor, CadPoint(x1, y1), cleaned, r40.coerceAtLeast(1.0)))
                    }
                }
                "INSERT", "DIMENSION" -> {
                    if (eBlockName.isNotBlank() && isEntitiesSection) {
                        rawInserts.add(
                            PendingDxfInsert(
                                blockName = eBlockName,
                                origin = CadPoint(x1, y1),
                                sx = if (abs(r41) > 1e-6) r41 else 1.0,
                                sy = if (abs(r42) > 1e-6) r42 else 1.0,
                                rotationDeg = r50,
                                layer = eLayer,
                                colorArgb = finalColor
                            )
                        )
                    }
                }
                "POLYLINE" -> {
                    activePolylineVertices = mutableListOf()
                    activePolylineLayer = eLayer
                    activePolylineColor = eColor
                    activePolylineClosed = (flags70 and 1) == 1
                }
                "VERTEX" -> {
                    activePolylineVertices?.add(CadPoint(x1, y1))
                }
                "SEQEND" -> {
                    val pts = activePolylineVertices?.toList().orEmpty()
                    if (pts.size >= 2) {
                        val polyCol = if (activePolylineColor != null && activePolylineColor != 256) {
                            aciToArgb(activePolylineColor)
                        } else {
                            layerColors[activePolylineLayer] ?: aciToArgb(7)
                        }
                        targetList.add(DxfEntity.Polyline(activePolylineLayer, polyCol, pts, activePolylineClosed))
                    }
                    activePolylineVertices = null
                }
            }
            entityType = ""
        }

        fun flushEntity() {
            val dest = if (section == "BLOCKS" && inBlock) currentBlockEntities else entities
            flushEntityInto(dest, isEntitiesSection = section == "ENTITIES")
        }

        fun resetEntityFields(type: String) {
            entityType = type
            eLayer = "0"
            eColor = null
            eBlockName = ""
            x1 = 0.0
            y1 = 0.0
            x2 = 0.0
            y2 = 0.0
            r40 = 0.0
            r41 = 1.0
            r42 = 1.0
            r50 = 0.0
            r51 = 360.0
            flags70 = 0
            textVal = StringBuilder()
            polyPts.clear()
            pendingX = null
        }

        var idx = 0
        while (idx < pairs.size) {
            val (code, rawVal) = pairs[idx]
            val value = rawVal.trim()

            if (code == 0 && value == "SECTION") {
                flushEntity()
                if (idx + 1 < pairs.size && pairs[idx + 1].first == 2) {
                    section = pairs[idx + 1].second.trim().uppercase(Locale.ROOT)
                    idx += 2
                    continue
                }
            } else if (code == 0 && value == "ENDSEC") {
                flushEntity()
                inBlock = false
                section = ""
                inTable = ""
                idx++
                continue
            }

            when (section) {
                "HEADER" -> {
                    if (code == 9) {
                        headerVar = value
                    } else if (headerVar == "\$ACADVER" && code == 1) {
                        acadVersion = value
                    }
                }
                "TABLES" -> {
                    if (code == 0 && value == "TABLE") {
                        if (idx + 1 < pairs.size && pairs[idx + 1].first == 2) {
                            inTable = pairs[idx + 1].second.trim().uppercase(Locale.ROOT)
                        }
                    } else if (code == 0 && value == "ENDTAB") {
                        if (currentLayerName != null) {
                            layerColors[currentLayerName!!] = aciToArgb(currentLayerColor)
                            currentLayerName = null
                            currentLayerColor = null
                        }
                        inTable = ""
                    } else if (inTable == "LAYER") {
                        if (code == 0 && value == "LAYER") {
                            if (currentLayerName != null) {
                                layerColors[currentLayerName!!] = aciToArgb(currentLayerColor)
                            }
                            currentLayerName = null
                            currentLayerColor = null
                        } else if (code == 2) {
                            currentLayerName = value
                        } else if (code == 62) {
                            currentLayerColor = value.toIntOrNull()
                        }
                    }
                }
                "BLOCKS" -> {
                    if (code == 0 && value.equals("BLOCK", ignoreCase = true)) {
                        flushEntity()
                        inBlock = true
                        currentBlockName = ""
                        currentBlockBase = CadPoint(0.0, 0.0)
                        currentBlockEntities.clear()
                        entityType = ""
                    } else if (code == 0 && value.equals("ENDBLK", ignoreCase = true)) {
                        flushEntity()
                        if (inBlock && currentBlockName.isNotBlank() && currentBlockEntities.isNotEmpty()) {
                            blocksMap[currentBlockName] = currentBlockBase to currentBlockEntities.toList()
                        }
                        inBlock = false
                        currentBlockEntities.clear()
                    } else if (inBlock) {
                        if (code == 0) {
                            flushEntity()
                            resetEntityFields(value.uppercase(Locale.ROOT))
                        } else if (entityType.isBlank()) {
                            when (code) {
                                2, 3 -> if (value.isNotBlank() && currentBlockName.isBlank()) currentBlockName = value
                                10 -> currentBlockBase = currentBlockBase.copy(x = value.toDoubleOrNull() ?: currentBlockBase.x)
                                20 -> currentBlockBase = currentBlockBase.copy(y = value.toDoubleOrNull() ?: currentBlockBase.y)
                            }
                        } else {
                            when (code) {
                                2 -> eBlockName = value
                                8 -> eLayer = value.ifBlank { "0" }
                                62 -> eColor = value.toIntOrNull()
                                70 -> flags70 = value.toIntOrNull() ?: 0
                                10 -> {
                                    val v = value.toDoubleOrNull() ?: 0.0
                                    if (entityType == "LWPOLYLINE" || entityType == "SPLINE") pendingX = v else x1 = v
                                }
                                20 -> {
                                    val v = value.toDoubleOrNull() ?: 0.0
                                    if (entityType == "LWPOLYLINE" || entityType == "SPLINE") {
                                        val px = pendingX
                                        if (px != null) {
                                            polyPts.add(CadPoint(px, v))
                                            pendingX = null
                                        }
                                    } else y1 = v
                                }
                                11 -> {
                                    val v = value.toDoubleOrNull() ?: 0.0
                                    if (entityType == "SPLINE") pendingX = v else x2 = v
                                }
                                21 -> {
                                    val v = value.toDoubleOrNull() ?: 0.0
                                    if (entityType == "SPLINE") {
                                        val px = pendingX
                                        if (px != null && polyPts.none { it.x == px && it.y == v }) {
                                            polyPts.add(CadPoint(px, v))
                                            pendingX = null
                                        }
                                    } else y2 = v
                                }
                                40 -> r40 = value.toDoubleOrNull() ?: r40
                                41 -> r41 = value.toDoubleOrNull() ?: r41
                                42 -> r42 = value.toDoubleOrNull() ?: r42
                                50 -> r50 = value.toDoubleOrNull() ?: r50
                                51 -> r51 = value.toDoubleOrNull() ?: r51
                                1, 3 -> textVal.append(rawVal)
                            }
                        }
                    }
                }
                "ENTITIES" -> {
                    if (code == 0) {
                        flushEntity()
                        resetEntityFields(value.uppercase(Locale.ROOT))
                    } else if (entityType.isNotBlank()) {
                        when (code) {
                            2 -> eBlockName = value
                            8 -> eLayer = value.ifBlank { "0" }
                            62 -> eColor = value.toIntOrNull()
                            70 -> flags70 = value.toIntOrNull() ?: 0
                            10 -> {
                                val v = value.toDoubleOrNull() ?: 0.0
                                if (entityType == "LWPOLYLINE" || entityType == "SPLINE") {
                                    pendingX = v
                                } else {
                                    x1 = v
                                }
                            }
                            20 -> {
                                val v = value.toDoubleOrNull() ?: 0.0
                                if (entityType == "LWPOLYLINE" || entityType == "SPLINE") {
                                    val px = pendingX
                                    if (px != null) {
                                        polyPts.add(CadPoint(px, v))
                                        pendingX = null
                                    }
                                } else {
                                    y1 = v
                                }
                            }
                            11 -> {
                                val v = value.toDoubleOrNull() ?: 0.0
                                if (entityType == "SPLINE") pendingX = v else x2 = v
                            }
                            21 -> {
                                val v = value.toDoubleOrNull() ?: 0.0
                                if (entityType == "SPLINE") {
                                    val px = pendingX
                                    if (px != null && polyPts.none { it.x == px && it.y == v }) {
                                        polyPts.add(CadPoint(px, v))
                                        pendingX = null
                                    }
                                } else {
                                    y2 = v
                                }
                            }
                            40 -> r40 = value.toDoubleOrNull() ?: r40
                            41 -> r41 = value.toDoubleOrNull() ?: r41
                            42 -> r42 = value.toDoubleOrNull() ?: r42
                            50 -> r50 = value.toDoubleOrNull() ?: r50
                            51 -> r51 = value.toDoubleOrNull() ?: r51
                            1, 3 -> textVal.append(rawVal)
                        }
                    }
                }
            }
            idx++
        }
        flushEntity()

        for (ins in rawInserts) {
            if (entities.size >= 45_000) break
            val block = blocksMap[ins.blockName] ?: continue
            expandDxfBlockInsert(ins, block.first, block.second, entities)
        }

        val bounds = computeBounds(entities)
        val countsByLayer = entities.groupingBy { it.layer }.eachCount()
        val allLayerNames = (layerColors.keys + countsByLayer.keys).distinct()
        val resolvedLayers = allLayerNames.map { name ->
            DxfLayer(
                name = name,
                colorArgb = layerColors[name] ?: aciToArgb(7),
                entityCount = countsByLayer[name] ?: 0
            )
        }.filter { it.entityCount > 0 || it.name == "0" }

        return DxfDrawing(
            entities = entities,
            layers = resolvedLayers,
            bounds = bounds,
            acadVersion = acadVersion,
            sourceFormat = "DXF"
        )
    }

    private data class PendingDxfInsert(
        val blockName: String,
        val origin: CadPoint,
        val sx: Double,
        val sy: Double,
        val rotationDeg: Double,
        val layer: String,
        val colorArgb: Int
    )

    private fun decodeDxfBytesToText(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val offset = if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) 3 else 0
        val utf8 = String(bytes, offset, bytes.size - offset, Charsets.UTF_8)
        return if (utf8.contains("SECTION", ignoreCase = true)) {
            utf8
        } else {
            String(bytes, offset, bytes.size - offset, Charsets.ISO_8859_1)
        }
    }

    private fun expandDxfBlockInsert(
        ins: PendingDxfInsert,
        base: CadPoint,
        blockEntities: List<DxfEntity>,
        out: MutableList<DxfEntity>
    ) {
        val rad = Math.toRadians(ins.rotationDeg)
        val cosR = cos(rad)
        val sinR = sin(rad)
        val uniformScale = ((abs(ins.sx) + abs(ins.sy)) * 0.5).coerceAtLeast(1e-6)
        fun xform(pt: CadPoint): CadPoint {
            val lx = (pt.x - base.x) * ins.sx
            val ly = (pt.y - base.y) * ins.sy
            return CadPoint(
                x = ins.origin.x + lx * cosR - ly * sinR,
                y = ins.origin.y + lx * sinR + ly * cosR
            )
        }
        for (e in blockEntities) {
            if (out.size >= 45_000) break
            val layer = if (e.layer == "0") ins.layer else e.layer
            when (e) {
                is DxfEntity.Line -> out.add(DxfEntity.Line(layer, e.colorArgb, xform(e.start), xform(e.end)))
                is DxfEntity.Polyline -> out.add(DxfEntity.Polyline(layer, e.colorArgb, e.points.map(::xform), e.closed))
                is DxfEntity.Circle -> out.add(DxfEntity.Circle(layer, e.colorArgb, xform(e.center), e.radius * uniformScale))
                is DxfEntity.Arc -> out.add(
                    DxfEntity.Arc(layer, e.colorArgb, xform(e.center), e.radius * uniformScale, e.startAngleDeg + ins.rotationDeg, e.endAngleDeg + ins.rotationDeg)
                )
                is DxfEntity.Ellipse -> {
                    val majX = e.majorAxisEnd.x * ins.sx
                    val majY = e.majorAxisEnd.y * ins.sy
                    val rMaj = CadPoint(majX * cosR - majY * sinR, majX * sinR + majY * cosR)
                    out.add(DxfEntity.Ellipse(layer, e.colorArgb, xform(e.center), rMaj, e.ratio))
                }
                is DxfEntity.Point -> out.add(DxfEntity.Point(layer, e.colorArgb, xform(e.position)))
                is DxfEntity.TextLabel -> out.add(DxfEntity.TextLabel(layer, e.colorArgb, xform(e.position), e.text, (e.height * uniformScale).coerceAtLeast(0.5)))
            }
        }
    }

    private fun cleanDxfText(raw: String): String {
        return raw
            .replace("\\P", "\n")
            .replace(Regex("\\{\\\\[^;]+;"), "")
            .replace("}", "")
            .trim()
    }

    private fun computeBounds(entities: List<DxfEntity>): CadBounds? {
        if (entities.isEmpty()) return null
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY

        val anchorsX = ArrayList<Double>(entities.size)
        val anchorsY = ArrayList<Double>(entities.size)

        fun include(x: Double, y: Double) {
            if (!x.isFinite() || !y.isFinite()) return
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }

        for (e in entities) {
            when (e) {
                is DxfEntity.Line -> {
                    include(e.start.x, e.start.y)
                    include(e.end.x, e.end.y)
                    if (e.start.x.isFinite() && e.start.y.isFinite()) {
                        anchorsX.add(e.start.x); anchorsY.add(e.start.y)
                    }
                }
                is DxfEntity.Polyline -> {
                    e.points.forEach { include(it.x, it.y) }
                    e.points.firstOrNull()?.takeIf { it.x.isFinite() && it.y.isFinite() }?.let {
                        anchorsX.add(it.x); anchorsY.add(it.y)
                    }
                }
                is DxfEntity.Circle -> {
                    include(e.center.x - e.radius, e.center.y - e.radius)
                    include(e.center.x + e.radius, e.center.y + e.radius)
                    if (e.center.x.isFinite() && e.center.y.isFinite()) {
                        anchorsX.add(e.center.x); anchorsY.add(e.center.y)
                    }
                }
                is DxfEntity.Arc -> {
                    include(e.center.x - e.radius, e.center.y - e.radius)
                    include(e.center.x + e.radius, e.center.y + e.radius)
                    if (e.center.x.isFinite() && e.center.y.isFinite()) {
                        anchorsX.add(e.center.x); anchorsY.add(e.center.y)
                    }
                }
                is DxfEntity.Ellipse -> {
                    val majorR = hypot(e.majorAxisEnd.x, e.majorAxisEnd.y)
                    include(e.center.x - majorR, e.center.y - majorR)
                    include(e.center.x + majorR, e.center.y + majorR)
                    if (e.center.x.isFinite() && e.center.y.isFinite()) {
                        anchorsX.add(e.center.x); anchorsY.add(e.center.y)
                    }
                }
                is DxfEntity.Point -> {
                    include(e.position.x, e.position.y)
                    if (e.position.x.isFinite() && e.position.y.isFinite()) {
                        anchorsX.add(e.position.x); anchorsY.add(e.position.y)
                    }
                }
                is DxfEntity.TextLabel -> {
                    include(e.position.x, e.position.y)
                    if (e.position.x.isFinite() && e.position.y.isFinite()) {
                        anchorsX.add(e.position.x); anchorsY.add(e.position.y)
                    }
                }
            }
        }
        if (!minX.isFinite() || !minY.isFinite() || !maxX.isFinite() || !maxY.isFinite()) return null

        // Outlier guard: if 1-2 origin markers at (0,0) pull UTM/survey coordinates across huge empty space
        // (shrinking the main drawing to a single white dot), center viewport on the dense drawing cluster.
        val globalW = (maxX - minX).coerceAtLeast(1e-6)
        val globalH = (maxY - minY).coerceAtLeast(1e-6)
        if (anchorsX.size >= 8) {
            val sx = anchorsX.sorted()
            val sy = anchorsY.sorted()
            val loIdx = (sx.size * 0.05).toInt().coerceIn(1, (sx.lastIndex - 1).coerceAtLeast(1))
            val hiIdx = (sx.size * 0.95).toInt().coerceIn(loIdx, (sx.lastIndex - 1).coerceAtLeast(loIdx))
            val qMinX = sx[loIdx]
            val qMaxX = sx[hiIdx]
            val qMinY = sy[loIdx]
            val qMaxY = sy[hiIdx]
            val qW = (qMaxX - qMinX).coerceAtLeast(1e-6)
            val qH = (qMaxY - qMinY).coerceAtLeast(1e-6)
            val padX = qW * 0.5
            val padY = qH * 0.5
            if (globalW > qW * 20.0 || globalH > qH * 20.0) {
                var cMinX = Double.POSITIVE_INFINITY
                var cMinY = Double.POSITIVE_INFINITY
                var cMaxX = Double.NEGATIVE_INFINITY
                var cMaxY = Double.NEGATIVE_INFINITY
                var kept = 0
                fun inCluster(p: CadPoint): Boolean =
                    p.x in (qMinX - padX)..(qMaxX + padX) && p.y in (qMinY - padY)..(qMaxY + padY)
                fun accCluster(x: Double, y: Double) {
                    if (!x.isFinite() || !y.isFinite()) return
                    if (x < cMinX) cMinX = x
                    if (y < cMinY) cMinY = y
                    if (x > cMaxX) cMaxX = x
                    if (y > cMaxY) cMaxY = y
                }
                for (e in entities) {
                    when (e) {
                        is DxfEntity.Line -> if (inCluster(e.start) || inCluster(e.end)) {
                            kept++
                            accCluster(e.start.x, e.start.y); accCluster(e.end.x, e.end.y)
                        }
                        is DxfEntity.Polyline -> if (e.points.any(::inCluster)) {
                            kept++
                            e.points.forEach { accCluster(it.x, it.y) }
                        }
                        is DxfEntity.Circle -> if (inCluster(e.center)) {
                            kept++
                            accCluster(e.center.x - e.radius, e.center.y - e.radius)
                            accCluster(e.center.x + e.radius, e.center.y + e.radius)
                        }
                        is DxfEntity.Arc -> if (inCluster(e.center)) {
                            kept++
                            accCluster(e.center.x - e.radius, e.center.y - e.radius)
                            accCluster(e.center.x + e.radius, e.center.y + e.radius)
                        }
                        is DxfEntity.Ellipse -> if (inCluster(e.center)) {
                            kept++
                            val mr = hypot(e.majorAxisEnd.x, e.majorAxisEnd.y)
                            accCluster(e.center.x - mr, e.center.y - mr)
                            accCluster(e.center.x + mr, e.center.y + mr)
                        }
                        is DxfEntity.Point -> if (inCluster(e.position)) { kept++; accCluster(e.position.x, e.position.y) }
                        is DxfEntity.TextLabel -> if (inCluster(e.position)) { kept++; accCluster(e.position.x, e.position.y) }
                    }
                }
                if (kept >= (entities.size * 0.85).toInt() && cMinX.isFinite() && cMaxX > cMinX) {
                    return CadBounds(cMinX, cMinY, cMaxX, cMaxY)
                }
            }
        }
        return CadBounds(minX, minY, maxX, maxY)
    }

    fun inspectDwg(file: File): DwgInspectionResult {
        val bytes = file.readBytes()
        val versionCode = if (bytes.size >= 6) {
            String(bytes, 0, 6, Charsets.US_ASCII)
        } else ""
        val isValid = versionCode.startsWith("AC10")
        val label = mapDwgVersionLabel(versionCode)
        val preview = if (isValid) extractDwgPreviewBitmap(bytes) else null
        return DwgInspectionResult(
            versionCode = versionCode.ifBlank { "UNKNOWN" },
            versionLabel = label,
            fileSizeBytes = bytes.size.toLong(),
            isValidDwgSignature = isValid,
            previewBitmap = preview
        )
    }

    fun mapDwgVersionLabel(code: String): String = when (code) {
        "AC1012" -> "AutoCAD R13 (AC1012)"
        "AC1014" -> "AutoCAD R14 (AC1014)"
        "AC1015" -> "AutoCAD 2000–2002 (AC1015)"
        "AC1018" -> "AutoCAD 2004–2006 (AC1018)"
        "AC1021" -> "AutoCAD 2007–2009 (AC1021)"
        "AC1024" -> "AutoCAD 2010–2012 (AC1024)"
        "AC1027" -> "AutoCAD 2013–2017 (AC1027)"
        "AC1032" -> "AutoCAD 2018–2025 (AC1032)"
        else -> if (code.startsWith("AC")) "AutoCAD Binary ($code)" else "Autodesk DWG"
    }

    private fun extractDwgPreviewBitmap(bytes: ByteArray): Bitmap? {
        if (bytes.size < 32) return null
        val pngMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val iendMagic = byteArrayOf(0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte())
        val searchLimit = bytes.size.coerceAtMost(768 * 1024)
        val pngStart = indexOfBytes(bytes, pngMagic, 0, searchLimit)
        if (pngStart >= 0) {
            val pngEnd = indexOfBytes(bytes, iendMagic, pngStart, bytes.size)
            if (pngEnd > pngStart) {
                val len = (pngEnd + iendMagic.size) - pngStart
                runCatching {
                    BitmapFactory.decodeByteArray(bytes, pngStart, len)?.let { return it }
                }
            }
        }

        return runCatching {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val previewOffset = bb.getInt(0x0D)
            if (previewOffset <= 0 || previewOffset + 32 >= bytes.size) return null
            val pos = previewOffset + 20
            if (pos >= bytes.size) return null
            val imageCount = bytes[pos].toInt() and 0xFF
            var cursor = pos + 1
            for (k in 0 until imageCount.coerceAtMost(8)) {
                if (cursor + 9 >= bytes.size) break
                val type = bytes[cursor].toInt() and 0xFF
                val dataOffset = bb.getInt(cursor + 1)
                val dataSize = bb.getInt(cursor + 5)
                cursor += 9
                if (type == 2 && dataOffset > 0 && dataSize in 40..4_000_000 && dataOffset + dataSize <= bytes.size) {
                    val dib = bytes.copyOfRange(dataOffset, dataOffset + dataSize)
                    val dibBb = ByteBuffer.wrap(dib).order(ByteOrder.LITTLE_ENDIAN)
                    val headerSize = dibBb.getInt(0)
                    val bpp = if (dib.size >= 16) dibBb.getShort(14).toInt() and 0xFFFF else 8
                    val colorsUsed = if (dib.size >= 36) dibBb.getInt(32) else 0
                    val paletteEntries = if (bpp <= 8) (if (colorsUsed > 0) colorsUsed else (1 shl bpp)) else 0
                    val pixelOffset = 14 + headerSize + paletteEntries * 4
                    val bmp = ByteArray(14 + dib.size)
                    bmp[0] = 'B'.code.toByte()
                    bmp[1] = 'M'.code.toByte()
                    val bmpHeader = ByteBuffer.wrap(bmp).order(ByteOrder.LITTLE_ENDIAN)
                    bmpHeader.putInt(2, bmp.size)
                    bmpHeader.putInt(10, pixelOffset)
                    System.arraycopy(dib, 0, bmp, 14, dib.size)
                    BitmapFactory.decodeByteArray(bmp, 0, bmp.size)?.let { return it }
                }
            }
            null
        }.getOrNull()
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int, toIndex: Int): Int {
        val limit = (toIndex - needle.size).coerceAtMost(haystack.size - needle.size)
        for (i in fromIndex.coerceAtLeast(0)..limit) {
            var matched = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return i
        }
        return -1
    }

    fun sampleEllipsePoints(entity: DxfEntity.Ellipse, segments: Int = 48): List<CadPoint> {
        val a = hypot(entity.majorAxisEnd.x, entity.majorAxisEnd.y)
        val b = a * entity.ratio
        val angle = atan2(entity.majorAxisEnd.y, entity.majorAxisEnd.x)
        val cosA = cos(angle)
        val sinA = sin(angle)
        return (0 until segments).map { step ->
            val t = 2.0 * PI * step / segments
            val lx = a * cos(t)
            val ly = b * sin(t)
            CadPoint(
                x = entity.center.x + lx * cosA - ly * sinA,
                y = entity.center.y + lx * sinA + ly * cosA
            )
        }
    }
}

package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ImageEditorTab {
    CROP,
    ADJUST,
    COLOR,
    FILTERS,
    MARKUP
}

enum class ImageAdjustSubTab(val label: String) {
    BASIC("Basic"),
    DETAIL_VINTAGE("Detail & Vintage"),
    CURVE("Curve")
}

enum class ImageColorSubTab(val label: String) {
    HSL("HSL"),
    WHEELS("Color Wheels")
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", -1f),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f),
    THREE_TWO("3:2", 3f / 2f),
    NINE_SIXTEEN("9:16", 9f / 16f)
}

enum class ImageAdjustMetric(
    val label: String,
    val minVal: Float,
    val maxVal: Float,
    val isDetailSection: Boolean = false
) {
    BRIGHTNESS("Brightness", -1f, 1f),
    CONTRAST("Contrast", -1f, 1f),
    SATURATION("Saturation", -1f, 1f),
    WARMTH("Warmth", -1f, 1f),
    HIGHLIGHTS("Highlights", -1f, 1f),
    SHADOWS("Shadows", -1f, 1f),
    SHARPNESS("Sharpness", 0f, 1f),
    VIGNETTE("Vignette", 0f, 1f),
    DENOISE("Denoise", 0f, 1f, isDetailSection = true),
    VINTAGE("Vintage", 0f, 1f, isDetailSection = true),
    CLARITY("Clarity", 0f, 1f, isDetailSection = true),
    GRAIN("Grain", 0f, 1f, isDetailSection = true)
}

enum class ToneCurveChannel(val label: String, val lineColorArgb: Int) {
    RGB("RGB", 0xFFFFFFFF.toInt()),
    RED("Red", 0xFFFF6B6B.toInt()),
    GREEN("Green", 0xFF6BCB77.toInt()),
    BLUE("Blue", 0xFF4D96FF.toInt())
}

val DEFAULT_CURVE_POINTS = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
val CURVE_CONTROL_X = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)

data class ToneCurveState(
    val rgb: List<Float> = DEFAULT_CURVE_POINTS,
    val red: List<Float> = DEFAULT_CURVE_POINTS,
    val green: List<Float> = DEFAULT_CURVE_POINTS,
    val blue: List<Float> = DEFAULT_CURVE_POINTS
) {
    fun pointsFor(channel: ToneCurveChannel): List<Float> = when (channel) {
        ToneCurveChannel.RGB -> rgb
        ToneCurveChannel.RED -> red
        ToneCurveChannel.GREEN -> green
        ToneCurveChannel.BLUE -> blue
    }

    fun updatePoint(channel: ToneCurveChannel, index: Int, y: Float): ToneCurveState {
        val clamped = y.coerceIn(0f, 1f)
        val updated = pointsFor(channel).toMutableList().apply {
            if (index in indices) this[index] = clamped
        }
        return when (channel) {
            ToneCurveChannel.RGB -> copy(rgb = updated)
            ToneCurveChannel.RED -> copy(red = updated)
            ToneCurveChannel.GREEN -> copy(green = updated)
            ToneCurveChannel.BLUE -> copy(blue = updated)
        }
    }

    fun resetChannel(channel: ToneCurveChannel): ToneCurveState = when (channel) {
        ToneCurveChannel.RGB -> copy(rgb = DEFAULT_CURVE_POINTS)
        ToneCurveChannel.RED -> copy(red = DEFAULT_CURVE_POINTS)
        ToneCurveChannel.GREEN -> copy(green = DEFAULT_CURVE_POINTS)
        ToneCurveChannel.BLUE -> copy(blue = DEFAULT_CURVE_POINTS)
    }

    fun isChannelDefault(channel: ToneCurveChannel): Boolean =
        pointsFor(channel).zip(DEFAULT_CURVE_POINTS).all { (a, b) -> abs(a - b) < 0.012f }

    val isDefault: Boolean
        get() = ToneCurveChannel.entries.all { isChannelDefault(it) }
}

enum class HslColorBand(val label: String, val centerDeg: Float, val swatchArgb: Int) {
    RED("Red", 0f, 0xFFEA4335.toInt()),
    ORANGE("Orange", 30f, 0xFFFB8C00.toInt()),
    YELLOW("Yellow", 60f, 0xFFFBBC04.toInt()),
    GREEN("Green", 120f, 0xFF34A853.toInt()),
    AQUA("Aqua", 180f, 0xFF26C6DA.toInt()),
    BLUE("Blue", 240f, 0xFF4285F4.toInt()),
    PURPLE("Purple", 285f, 0xFFAB47BC.toInt()),
    MAGENTA("Magenta", 330f, 0xFFEC407A.toInt())
}

data class HslBandAdjustment(
    val hue: Float = 0f,        // -30f..30f degrees
    val saturation: Float = 0f, // -1f..1f
    val luminance: Float = 0f   // -1f..1f
) {
    val isDefault: Boolean
        get() = abs(hue) < 0.5f && abs(saturation) < 0.015f && abs(luminance) < 0.015f
}

data class HslState(
    val bands: Map<HslColorBand, HslBandAdjustment> = emptyMap()
) {
    fun get(band: HslColorBand): HslBandAdjustment = bands[band] ?: HslBandAdjustment()

    fun update(band: HslColorBand, adj: HslBandAdjustment): HslState {
        val next = bands.toMutableMap()
        if (adj.isDefault) {
            next.remove(band)
        } else {
            next[band] = adj
        }
        return copy(bands = next)
    }

    val isDefault: Boolean
        get() = bands.values.all { it.isDefault }
}

enum class ColorWheelToneZone(val label: String) {
    SHADOWS("Shadows"),
    MIDTONES("Midtones"),
    HIGHLIGHTS("Highlights")
}

data class ColorWheelVector(
    val dx: Float = 0f,   // -1f..1f within unit circle
    val dy: Float = 0f,   // -1f..1f within unit circle
    val luma: Float = 0f  // -1f..1f
) {
    val isDefault: Boolean
        get() = hypot(dx, dy) < 0.015f && abs(luma) < 0.015f

    fun clamped(): ColorWheelVector {
        val r = hypot(dx, dy)
        return if (r > 1f) {
            copy(dx = dx / r, dy = dy / r, luma = luma.coerceIn(-1f, 1f))
        } else {
            copy(luma = luma.coerceIn(-1f, 1f))
        }
    }
}

data class ColorWheelsState(
    val shadows: ColorWheelVector = ColorWheelVector(),
    val midtones: ColorWheelVector = ColorWheelVector(),
    val highlights: ColorWheelVector = ColorWheelVector(),
    val temperature: Float = 0f, // -1f..1f
    val tint: Float = 0f,        // -1f..1f
    val vibrance: Float = 0f     // -1f..1f
) {
    fun get(zone: ColorWheelToneZone): ColorWheelVector = when (zone) {
        ColorWheelToneZone.SHADOWS -> shadows
        ColorWheelToneZone.MIDTONES -> midtones
        ColorWheelToneZone.HIGHLIGHTS -> highlights
    }

    fun update(zone: ColorWheelToneZone, vector: ColorWheelVector): ColorWheelsState = when (zone) {
        ColorWheelToneZone.SHADOWS -> copy(shadows = vector.clamped())
        ColorWheelToneZone.MIDTONES -> copy(midtones = vector.clamped())
        ColorWheelToneZone.HIGHLIGHTS -> copy(highlights = vector.clamped())
    }

    val isDefault: Boolean
        get() = shadows.isDefault &&
            midtones.isDefault &&
            highlights.isDefault &&
            abs(temperature) < 0.015f &&
            abs(tint) < 0.015f &&
            abs(vibrance) < 0.015f
}

enum class ImageFilterPreset(val label: String, val isCinematic: Boolean = false) {
    ORIGINAL("Original"),
    AUTO("Auto"),
    VIVID("Vivid"),
    WARM("Playa"),
    COOL("Metro"),
    HONEY("Honey"),
    BW("B&W"),
    NOIR("Noir"),
    VINTAGE("Vintage"),
    FADE("Fade"),
    CINEMA("Cinema", isCinematic = true),
    TEAL_ORANGE("Teal & Orange", isCinematic = true),
    KODAK_FILM("Kodak Film", isCinematic = true),
    FUJI_CLASSIC("Fuji Classic", isCinematic = true),
    GOLDEN_HOUR("Golden Hour", isCinematic = true),
    CYBERPUNK("Cyberpunk", isCinematic = true),
    MATTE_CINEMA("Matte Cine", isCinematic = true),
    BLEACH_BYPASS("Bleach", isCinematic = true),
    MOONLIGHT("Moonlight", isCinematic = true),
    EMERALD_CINE("Emerald", isCinematic = true),
    VELVET_ROSE("Velvet Rose", isCinematic = true)
}

enum class ImageMarkupTool {
    PEN,
    HIGHLIGHTER,
    TEXT,
    ERASER
}

data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val width: Float get() = (right - left).coerceAtLeast(0.08f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.08f)
    val isFull: Boolean
        get() = left <= 0.005f && top <= 0.005f && right >= 0.995f && bottom >= 0.995f
}

data class ImageAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val sharpness: Float = 0f,
    val vignette: Float = 0f,
    val denoise: Float = 0f,
    val vintage: Float = 0f,
    val clarity: Float = 0f,
    val grain: Float = 0f
) {
    fun get(metric: ImageAdjustMetric): Float = when (metric) {
        ImageAdjustMetric.BRIGHTNESS -> brightness
        ImageAdjustMetric.CONTRAST -> contrast
        ImageAdjustMetric.SATURATION -> saturation
        ImageAdjustMetric.WARMTH -> warmth
        ImageAdjustMetric.HIGHLIGHTS -> highlights
        ImageAdjustMetric.SHADOWS -> shadows
        ImageAdjustMetric.SHARPNESS -> sharpness
        ImageAdjustMetric.VIGNETTE -> vignette
        ImageAdjustMetric.DENOISE -> denoise
        ImageAdjustMetric.VINTAGE -> vintage
        ImageAdjustMetric.CLARITY -> clarity
        ImageAdjustMetric.GRAIN -> grain
    }

    fun update(metric: ImageAdjustMetric, value: Float): ImageAdjustments = when (metric) {
        ImageAdjustMetric.BRIGHTNESS -> copy(brightness = value)
        ImageAdjustMetric.CONTRAST -> copy(contrast = value)
        ImageAdjustMetric.SATURATION -> copy(saturation = value)
        ImageAdjustMetric.WARMTH -> copy(warmth = value)
        ImageAdjustMetric.HIGHLIGHTS -> copy(highlights = value)
        ImageAdjustMetric.SHADOWS -> copy(shadows = value)
        ImageAdjustMetric.SHARPNESS -> copy(sharpness = value)
        ImageAdjustMetric.VIGNETTE -> copy(vignette = value)
        ImageAdjustMetric.DENOISE -> copy(denoise = value)
        ImageAdjustMetric.VINTAGE -> copy(vintage = value)
        ImageAdjustMetric.CLARITY -> copy(clarity = value)
        ImageAdjustMetric.GRAIN -> copy(grain = value)
    }

    val isDefault: Boolean
        get() = abs(brightness) < 0.01f && abs(contrast) < 0.01f &&
            abs(saturation) < 0.01f && abs(warmth) < 0.01f &&
            abs(highlights) < 0.01f && abs(shadows) < 0.01f &&
            sharpness < 0.01f && vignette < 0.01f &&
            denoise < 0.01f && vintage < 0.01f &&
            clarity < 0.01f && grain < 0.01f
}

sealed class ImageMarkupItem {
    abstract val id: Long

    data class Stroke(
        override val id: Long,
        val points: List<Offset>, // normalized 0..1 of cropped & rotated frame
        val colorArgb: Int,
        val widthFraction: Float,
        val isHighlighter: Boolean
    ) : ImageMarkupItem()

    data class TextOverlay(
        override val id: Long,
        val x: Float,
        val y: Float,
        val text: String,
        val colorArgb: Int,
        val sizeFraction: Float = 0.05f
    ) : ImageMarkupItem()
}

data class ImageEditSnapshot(
    val cropRect: NormalizedCropRect = NormalizedCropRect(),
    val rotation90: Int = 0,
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val aspectPreset: CropAspectPreset = CropAspectPreset.FREE,
    val adjustments: ImageAdjustments = ImageAdjustments(),
    val toneCurve: ToneCurveState = ToneCurveState(),
    val hsl: HslState = HslState(),
    val colorWheels: ColorWheelsState = ColorWheelsState(),
    val filterPreset: ImageFilterPreset = ImageFilterPreset.ORIGINAL,
    val filterIntensity: Float = 1f,
    val markups: List<ImageMarkupItem> = emptyList()
) {
    val hasChanges: Boolean
        get() = !cropRect.isFull ||
            ((rotation90 % 360) + 360) % 360 != 0 ||
            abs(straightenDegrees) >= 0.5f ||
            flipHorizontal ||
            flipVertical ||
            !adjustments.isDefault ||
            !toneCurve.isDefault ||
            !hsl.isDefault ||
            !colorWheels.isDefault ||
            filterPreset != ImageFilterPreset.ORIGINAL ||
            markups.isNotEmpty()
}

val IMAGE_MARKUP_COLORS = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFEA4335),
    Color(0xFFFBBC04),
    Color(0xFF34A853),
    Color(0xFF4285F4),
    Color(0xFFAB47BC),
    Color(0xFF202124)
)

object ImageEditorEngine {

    suspend fun decodeBoundedBitmap(file: File, maxDimension: Int = 3000): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val srcW = bounds.outWidth
                val srcH = bounds.outHeight
                if (srcW <= 0 || srcH <= 0) {
                    throw IllegalStateException("Could not decode image dimensions.")
                }
                var sampleSize = 1
                while ((srcW / sampleSize) > maxDimension || (srcH / sampleSize) > maxDimension) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                    ?: throw IllegalStateException("Could not decode image file.")

                val exifOrientation = readExifOrientationDegrees(file)
                if (exifOrientation.first == 0 && !exifOrientation.second) {
                    raw
                } else {
                    val m = Matrix().apply {
                        if (exifOrientation.second) postScale(-1f, 1f)
                        if (exifOrientation.first != 0) postRotate(exifOrientation.first.toFloat())
                    }
                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                        if (it !== raw) raw.recycle()
                    }
                }
            }
        }

    fun createGradingPreviewProxy(source: Bitmap, maxDimension: Int = 540): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val longest = max(w, h)
        if (longest <= maxDimension) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = maxDimension.toFloat() / longest.toFloat()
        val tw = max(1, (w * scale).roundToInt())
        val th = max(1, (h * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, tw, th, true)
    }

    private fun readExifOrientationDegrees(file: File): Pair<Int, Boolean> {
        return runCatching {
            val exif = android.media.ExifInterface(file.absolutePath)
            when (exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL
            )) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90 to false
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180 to false
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270 to false
                android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> 0 to true
                android.media.ExifInterface.ORIENTATION_TRANSPOSE -> 90 to true
                android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180 to true
                android.media.ExifInterface.ORIENTATION_TRANSVERSE -> 270 to true
                else -> 0 to false
            }
        }.getOrDefault(0 to false)
    }

    fun buildCombinedColorMatrix(
        adjustments: ImageAdjustments,
        preset: ImageFilterPreset,
        filterIntensity: Float
    ): ColorMatrix {
        val result = ColorMatrix()

        // 1. Filter preset baseline matrix blended by intensity
        if (preset != ImageFilterPreset.ORIGINAL && filterIntensity > 0f) {
            val presetMat = filterMatrixFor(preset).array
            val identity = ColorMatrix().array
            val blended = FloatArray(20) { i ->
                identity[i] + (presetMat[i] - identity[i]) * filterIntensity.coerceIn(0f, 1f)
            }
            result.postConcat(ColorMatrix(blended))
        }

        // 2. Saturation
        val sat = (1f + adjustments.saturation).coerceIn(0f, 2f)
        if (abs(sat - 1f) > 0.005f) {
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            result.postConcat(satMatrix)
        }

        // 3. Contrast + Highlights/Shadows tonal curve approximation + Brightness + Warmth
        val contrastScale = when {
            adjustments.contrast >= 0f -> 1f + adjustments.contrast * 0.9f
            else -> 1f + adjustments.contrast * 0.55f
        }
        val midAdjust = ((adjustments.highlights * 0.16f) + (adjustments.shadows * 0.24f)) * 255f
        val brightnessShift = adjustments.brightness * 95f + midAdjust
        val translate = (-0.5f * contrastScale + 0.5f) * 255f + brightnessShift
        val warmR = 1f + (adjustments.warmth * 0.18f)
        val warmB = 1f - (adjustments.warmth * 0.18f)
        val highlightGain = 1f + (adjustments.highlights * 0.15f) - (adjustments.shadows * 0.08f)

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale * warmR * highlightGain, 0f, 0f, 0f, translate,
                0f, contrastScale * highlightGain, 0f, 0f, translate,
                0f, 0f, contrastScale * warmB * highlightGain, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(toneMatrix)
        return result
    }

    private fun filterMatrixFor(preset: ImageFilterPreset): ColorMatrix = when (preset) {
        ImageFilterPreset.ORIGINAL -> ColorMatrix()
        ImageFilterPreset.AUTO -> ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 6f,
                0f, 1.12f, 0f, 0f, 6f,
                0f, 0f, 1.12f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.18f) }) }
        ImageFilterPreset.VIVID -> ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0f, 0f, -8f,
                0f, 1.18f, 0f, 0f, -8f,
                0f, 0f, 1.18f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.38f) }) }
        ImageFilterPreset.WARM -> ColorMatrix(
            floatArrayOf(
                1.16f, 0.04f, 0f, 0f, 10f,
                0f, 1.06f, 0f, 0f, 4f,
                0f, 0f, 0.88f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilterPreset.COOL -> ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, -4f,
                0f, 1.02f, 0f, 0f, 2f,
                0f, 0.04f, 1.20f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilterPreset.HONEY -> ColorMatrix(
            floatArrayOf(
                1.18f, 0.08f, 0f, 0f, 14f,
                0.02f, 1.08f, 0f, 0f, 8f,
                0f, 0f, 0.82f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilterPreset.BW -> ColorMatrix().apply { setSaturation(0f) }
        ImageFilterPreset.NOIR -> ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.45f, 0f, 0f, 0f, -48f,
                        0f, 1.45f, 0f, 0f, -48f,
                        0f, 0f, 1.45f, 0f, -48f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        ImageFilterPreset.VINTAGE -> ColorMatrix(
            floatArrayOf(
                0.92f, 0.16f, 0.06f, 0f, 14f,
                0.04f, 0.88f, 0.10f, 0f, 10f,
                0.02f, 0.08f, 0.72f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilterPreset.FADE -> ColorMatrix(
            floatArrayOf(
                0.86f, 0f, 0f, 0f, 26f,
                0f, 0.86f, 0f, 0f, 26f,
                0f, 0f, 0.88f, 0f, 28f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.8f) }) }
        ImageFilterPreset.CINEMA -> ColorMatrix(
            floatArrayOf(
                1.10f, 0f, 0f, 0f, -10f,
                0f, 1.05f, 0.04f, 0f, -4f,
                0f, 0.06f, 1.14f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilterPreset.TEAL_ORANGE -> ColorMatrix(
            floatArrayOf(
                1.16f, 0.04f, -0.06f, 0f, -6f,
                -0.02f, 1.04f, 0.06f, 0f, 0f,
                -0.08f, 0.10f, 1.12f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.16f) }) }
        ImageFilterPreset.KODAK_FILM -> ColorMatrix(
            floatArrayOf(
                1.14f, 0.05f, 0f, 0f, 6f,
                0.02f, 1.08f, 0.02f, 0f, 4f,
                0f, 0.02f, 0.94f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.12f) }) }
        ImageFilterPreset.FUJI_CLASSIC -> ColorMatrix(
            floatArrayOf(
                0.98f, 0.03f, 0.03f, 0f, 8f,
                0.02f, 1.08f, 0.04f, 0f, 6f,
                0.04f, 0.06f, 1.04f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.92f) }) }
        ImageFilterPreset.GOLDEN_HOUR -> ColorMatrix(
            floatArrayOf(
                1.22f, 0.08f, 0f, 0f, 10f,
                0.04f, 1.09f, 0f, 0f, 4f,
                0f, 0f, 0.84f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.15f) }) }
        ImageFilterPreset.CYBERPUNK -> ColorMatrix(
            floatArrayOf(
                1.18f, -0.04f, 0.12f, 0f, -8f,
                -0.04f, 1.06f, 0.14f, 0f, -6f,
                0.08f, 0.10f, 1.24f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.34f) }) }
        ImageFilterPreset.MATTE_CINEMA -> ColorMatrix(
            floatArrayOf(
                0.92f, 0.04f, 0f, 0f, 18f,
                0.02f, 0.92f, 0.02f, 0f, 16f,
                0f, 0.04f, 0.90f, 0f, 20f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.84f) }) }
        ImageFilterPreset.BLEACH_BYPASS -> ColorMatrix(
            floatArrayOf(
                1.32f, 0f, 0f, 0f, -34f,
                0f, 1.32f, 0f, 0f, -34f,
                0f, 0f, 1.36f, 0f, -30f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.54f) }) }
        ImageFilterPreset.MOONLIGHT -> ColorMatrix(
            floatArrayOf(
                0.86f, 0f, 0.06f, 0f, -12f,
                0.02f, 0.96f, 0.08f, 0f, -6f,
                0.06f, 0.10f, 1.22f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.82f) }) }
        ImageFilterPreset.EMERALD_CINE -> ColorMatrix(
            floatArrayOf(
                0.96f, 0.02f, 0f, 0f, -6f,
                0.04f, 1.14f, 0.04f, 0f, 2f,
                0f, 0.08f, 1.06f, 0f, 2f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(1.06f) }) }
        ImageFilterPreset.VELVET_ROSE -> ColorMatrix(
            floatArrayOf(
                1.14f, 0.04f, 0.06f, 0f, 10f,
                0f, 0.96f, 0.02f, 0f, 6f,
                0.06f, 0.04f, 1.08f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        ).apply { postConcat(ColorMatrix().apply { setSaturation(0.95f) }) }
    }

    fun needsPixelGradingPass(snapshot: ImageEditSnapshot): Boolean {
        val adj = snapshot.adjustments
        return !snapshot.toneCurve.isDefault ||
            !snapshot.hsl.isDefault ||
            !snapshot.colorWheels.isDefault ||
            adj.denoise > 0.01f ||
            adj.vintage > 0.01f ||
            adj.clarity > 0.01f ||
            adj.grain > 0.01f ||
            (snapshot.filterPreset.isCinematic && snapshot.filterIntensity > 0.01f)
    }

    fun renderGradedPreviewBitmap(
        proxySource: Bitmap,
        snapshot: ImageEditSnapshot
    ): Bitmap {
        val out = proxySource.copy(Bitmap.Config.ARGB_8888, true)
        applyPixelGradingPassInPlace(out, snapshot, applyColorMatrixFirst = false)
        return out
    }

    fun renderFilterThumbnailBitmap(
        thumbSource: Bitmap,
        preset: ImageFilterPreset
    ): Bitmap {
        val w = thumbSource.width.coerceAtLeast(1)
        val h = thumbSource.height.coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = buildCombinedColorMatrix(
            adjustments = ImageAdjustments(),
            preset = preset,
            filterIntensity = 1f
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(thumbSource, 0f, 0f, paint)
        if (preset.isCinematic) {
            applyPixelGradingPassInPlace(
                bitmap = out,
                snapshot = ImageEditSnapshot(filterPreset = preset, filterIntensity = 1f),
                applyColorMatrixFirst = false
            )
        }
        return out
    }

    fun buildCurveLut(points: List<Float>): IntArray {
        val y = if (points.size == 5) points else DEFAULT_CURVE_POINTS
        val x = CURVE_CONTROL_X
        val n = 5
        val d = FloatArray(n - 1) { i -> (y[i + 1] - y[i]) / (x[i + 1] - x[i]) }
        val m = FloatArray(n)
        m[0] = d[0]
        m[n - 1] = d[n - 2]
        for (i in 1 until n - 1) {
            m[i] = if (d[i - 1] * d[i] <= 0f) 0f else (d[i - 1] + d[i]) * 0.5f
        }
        // Fritsch-Carlson overshoot clamping
        for (i in 0 until n - 1) {
            if (abs(d[i]) < 1e-5f) {
                m[i] = 0f
                m[i + 1] = 0f
            } else {
                val a = m[i] / d[i]
                val b = m[i + 1] / d[i]
                val h = hypot(a, b)
                if (h > 3f) {
                    val t = 3f / h
                    m[i] = t * a * d[i]
                    m[i + 1] = t * b * d[i]
                }
            }
        }
        return IntArray(256) { idx ->
            val tVal = idx / 255f
            val seg = when {
                tVal < 0.25f -> 0
                tVal < 0.50f -> 1
                tVal < 0.75f -> 2
                else -> 3
            }
            val hSeg = 0.25f
            val u = ((tVal - x[seg]) / hSeg).coerceIn(0f, 1f)
            val u2 = u * u
            val u3 = u2 * u
            val h00 = 2f * u3 - 3f * u2 + 1f
            val h10 = u3 - 2f * u2 + u
            val h01 = -2f * u3 + 3f * u2
            val h11 = u3 - u2
            val outY = (h00 * y[seg] + h10 * hSeg * m[seg] + h01 * y[seg + 1] + h11 * hSeg * m[seg + 1])
                .coerceIn(0f, 1f)
            (outY * 255f).roundToInt().coerceIn(0, 255)
        }
    }

    private fun wheelVectorToRgbShift(v: ColorWheelVector): Triple<Float, Float, Float> {
        val mag = hypot(v.dx, v.dy).coerceIn(0f, 1f)
        if (mag < 0.01f && abs(v.luma) < 0.01f) return Triple(0f, 0f, 0f)
        val angleDeg = ((atan2(v.dy.toDouble(), v.dx.toDouble()) * 180.0 / PI).toFloat() + 360f) % 360f
        val (hr, hg, hb) = hsvPureHueToRgb(angleDeg)
        val avg = (hr + hg + hb) / 3f
        val chromaGain = mag * 0.34f
        val lumaGain = v.luma * 0.24f
        return Triple(
            (hr - avg) * chromaGain + lumaGain,
            (hg - avg) * chromaGain + lumaGain,
            (hb - avg) * chromaGain + lumaGain
        )
    }

    private fun hsvPureHueToRgb(hDeg: Float): Triple<Float, Float, Float> {
        val h = ((hDeg % 360f) + 360f) % 360f
        val sector = (h / 60f).toInt() % 6
        val f = (h / 60f) - sector
        return when (sector) {
            0 -> Triple(1f, f, 0f)
            1 -> Triple(1f - f, 1f, 0f)
            2 -> Triple(0f, 1f, f)
            3 -> Triple(0f, 1f - f, 1f)
            4 -> Triple(f, 0f, 1f)
            else -> Triple(1f, 0f, 1f - f)
        }
    }

    fun applyPixelGradingPassInPlace(
        bitmap: Bitmap,
        snapshot: ImageEditSnapshot,
        applyColorMatrixFirst: Boolean = false
    ) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return

        val totalPixels = w * h
        val pixels = IntArray(totalPixels)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val adj = snapshot.adjustments
        val denoiseAmt = adj.denoise.coerceIn(0f, 1f)
        val clarityAmt = adj.clarity.coerceIn(0f, 1f)
        val vintageAmt = adj.vintage.coerceIn(0f, 1f)
        val grainAmt = adj.grain.coerceIn(0f, 1f)

        // 1. Edge-preserving Denoise (fast 3x3 bilateral approximation)
        if (denoiseAmt > 0.015f && w >= 3 && h >= 3 && totalPixels <= 9_000_000) {
            val denoised = pixels.copyOf()
            val maxDiff = (18f + denoiseAmt * 48f).roundToInt()
            val blend = denoiseAmt * 0.78f
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = pixels[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF
                    var sumR = cr * 2f
                    var sumG = cg * 2f
                    var sumB = cb * 2f
                    var wSum = 2f

                    val nIndices = intArrayOf(idx - w, idx + w, idx - 1, idx + 1)
                    for (ni in nIndices) {
                        val nc = pixels[ni]
                        val nr = (nc shr 16) and 0xFF
                        val ng = (nc shr 8) and 0xFF
                        val nb = nc and 0xFF
                        val dist = (abs(cr - nr) + abs(cg - ng) + abs(cb - nb)) / 3
                        if (dist < maxDiff) {
                            val wt = (maxDiff - dist).toFloat() / maxDiff.toFloat()
                            sumR += nr * wt
                            sumG += ng * wt
                            sumB += nb * wt
                            wSum += wt
                        }
                    }
                    val avgR = sumR / wSum
                    val avgG = sumG / wSum
                    val avgB = sumB / wSum
                    val outR = (cr + (avgR - cr) * blend).roundToInt().coerceIn(0, 255)
                    val outG = (cg + (avgG - cg) * blend).roundToInt().coerceIn(0, 255)
                    val outB = (cb + (avgB - cb) * blend).roundToInt().coerceIn(0, 255)
                    denoised[idx] = (c and -0x1000000) or (outR shl 16) or (outG shl 8) or outB
                }
            }
            System.arraycopy(denoised, 0, pixels, 0, totalPixels)
        }

        // 2. Clarity (midtone-weighted micro-contrast)
        if (clarityAmt > 0.015f && w >= 3 && h >= 3 && totalPixels <= 9_000_000) {
            val clarified = pixels.copyOf()
            val strength = clarityAmt * 0.72f
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = pixels[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF
                    val up = pixels[idx - w]
                    val dn = pixels[idx + w]
                    val lt = pixels[idx - 1]
                    val rt = pixels[idx + 1]

                    val br = (((up shr 16) and 0xFF) + ((dn shr 16) and 0xFF) + ((lt shr 16) and 0xFF) + ((rt shr 16) and 0xFF)) * 0.25f
                    val bg = (((up shr 8) and 0xFF) + ((dn shr 8) and 0xFF) + ((lt shr 8) and 0xFF) + ((rt shr 8) and 0xFF)) * 0.25f
                    val bb = ((up and 0xFF) + (dn and 0xFF) + (lt and 0xFF) + (rt and 0xFF)) * 0.25f

                    val lum = (0.299f * cr + 0.587f * cg + 0.114f * cb) / 255f
                    val midMask = 4f * lum * (1f - lum)
                    val gain = strength * midMask

                    val outR = (cr + (cr - br) * gain).roundToInt().coerceIn(0, 255)
                    val outG = (cg + (cg - bg) * gain).roundToInt().coerceIn(0, 255)
                    val outB = (cb + (cb - bb) * gain).roundToInt().coerceIn(0, 255)
                    clarified[idx] = (c and -0x1000000) or (outR shl 16) or (outG shl 8) or outB
                }
            }
            System.arraycopy(clarified, 0, pixels, 0, totalPixels)
        }

        val hasCurve = !snapshot.toneCurve.isDefault
        val masterLut = if (hasCurve) buildCurveLut(snapshot.toneCurve.rgb) else null
        val redLut = if (hasCurve) buildCurveLut(snapshot.toneCurve.red) else null
        val greenLut = if (hasCurve) buildCurveLut(snapshot.toneCurve.green) else null
        val blueLut = if (hasCurve) buildCurveLut(snapshot.toneCurve.blue) else null

        val activeHslBands = if (snapshot.hsl.isDefault) emptyList() else {
            HslColorBand.entries.mapNotNull { band ->
                val bandAdj = snapshot.hsl.get(band)
                if (bandAdj.isDefault) null else band to bandAdj
            }
        }

        val wheels = snapshot.colorWheels
        val hasWheels = !wheels.isDefault
        val shShift = wheelVectorToRgbShift(wheels.shadows)
        val midShift = wheelVectorToRgbShift(wheels.midtones)
        val hiShift = wheelVectorToRgbShift(wheels.highlights)
        val cwTemp = wheels.temperature * 0.16f
        val cwTint = wheels.tint * 0.14f
        val cwVib = wheels.vibrance

        val hasCineFilter = snapshot.filterPreset.isCinematic && snapshot.filterIntensity > 0.01f
        val cinePreset = snapshot.filterPreset
        val cineInt = snapshot.filterIntensity.coerceIn(0f, 1f)

        val needPerPixelColor = hasCurve || activeHslBands.isNotEmpty() || hasWheels ||
            hasCineFilter || vintageAmt > 0.01f || grainAmt > 0.01f

        if (needPerPixelColor) {
            for (idx in 0 until totalPixels) {
                val c = pixels[idx]
                val a = c and -0x1000000
                var rInt = (c shr 16) and 0xFF
                var gInt = (c shr 8) and 0xFF
                var bInt = c and 0xFF

                // 3. Tone Curve LUT (Master RGB -> individual R/G/B)
                if (hasCurve && masterLut != null && redLut != null && greenLut != null && blueLut != null) {
                    rInt = redLut[masterLut[rInt]]
                    gInt = greenLut[masterLut[gInt]]
                    bInt = blueLut[masterLut[bInt]]
                }

                var r = rInt / 255f
                var g = gInt / 255f
                var b = bInt / 255f

                // 4. Cinematic Split-Tone Pass
                if (hasCineFilter) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val shW = (1f - lum) * (1f - lum)
                    val hiW = lum * lum
                    val midW = (4f * lum * (1f - lum)).coerceIn(0f, 1f)

                    var dr = 0f
                    var dg = 0f
                    var db = 0f
                    when (cinePreset) {
                        ImageFilterPreset.TEAL_ORANGE -> {
                            dr = (-0.11f * shW) + (0.14f * (hiW + midW * 0.6f))
                            dg = (0.04f * shW) + (0.04f * midW)
                            db = (0.12f * shW) - (0.12f * hiW)
                        }
                        ImageFilterPreset.KODAK_FILM -> {
                            dr = (0.03f * shW) + (0.09f * midW) + (0.07f * hiW)
                            dg = (0.02f * shW) + (0.04f * midW) + (0.03f * hiW)
                            db = (0.05f * shW) - (0.06f * hiW)
                        }
                        ImageFilterPreset.FUJI_CLASSIC -> {
                            dr = (-0.02f * shW) + (0.04f * hiW)
                            dg = (0.05f * shW) + (0.04f * midW)
                            db = (0.04f * shW) - (0.03f * hiW)
                        }
                        ImageFilterPreset.GOLDEN_HOUR -> {
                            dr = (0.06f * shW) + (0.14f * midW) + (0.12f * hiW)
                            dg = (0.02f * shW) + (0.07f * midW) + (0.05f * hiW)
                            db = (-0.04f * shW) - (0.11f * (midW + hiW))
                        }
                        ImageFilterPreset.CYBERPUNK -> {
                            dr = (-0.06f * shW) + (0.13f * midW) + (0.08f * hiW)
                            dg = (0.02f * shW) - (0.06f * midW) + (0.07f * hiW)
                            db = (0.16f * shW) + (0.12f * midW) + (0.08f * hiW)
                        }
                        ImageFilterPreset.MATTE_CINEMA -> {
                            val matte = (1f - lum) * 0.09f
                            dr = matte + 0.02f * hiW
                            dg = matte + 0.01f * midW
                            db = matte + 0.04f * shW - 0.02f * hiW
                        }
                        ImageFilterPreset.BLEACH_BYPASS -> {
                            val silverS = 0.03f
                            val luma = lum
                            r = r + (luma - r) * (0.28f * cineInt)
                            g = g + (luma - g) * (0.28f * cineInt)
                            b = b + (luma - b) * (0.28f * cineInt)
                            dr = -0.02f * shW + silverS * hiW
                            dg = -0.01f * shW + silverS * hiW
                            db = 0.03f * shW + silverS * hiW
                        }
                        ImageFilterPreset.MOONLIGHT -> {
                            dr = (-0.08f * shW) - (0.04f * midW)
                            dg = (-0.01f * shW) + (0.02f * hiW)
                            db = (0.14f * shW) + (0.10f * midW) + (0.06f * hiW)
                        }
                        ImageFilterPreset.EMERALD_CINE -> {
                            dr = (-0.07f * shW) + (0.04f * hiW)
                            dg = (0.09f * shW) + (0.05f * midW)
                            db = (0.05f * shW) - (0.03f * hiW)
                        }
                        ImageFilterPreset.VELVET_ROSE -> {
                            dr = (0.08f * shW) + (0.10f * hiW)
                            dg = (-0.02f * shW) + (0.03f * hiW)
                            db = (0.09f * shW) + (0.04f * midW)
                        }
                        ImageFilterPreset.CINEMA -> {
                            dr = (-0.04f * shW) + (0.04f * hiW)
                            dg = (0.01f * shW) + (0.01f * midW)
                            db = (0.05f * shW) - (0.03f * hiW)
                        }
                        else -> Unit
                    }
                    r = (r + dr * cineInt).coerceIn(0f, 1f)
                    g = (g + dg * cineInt).coerceIn(0f, 1f)
                    b = (b + db * cineInt).coerceIn(0f, 1f)
                }

                // 5. 8-Band Selective HSL
                if (activeHslBands.isNotEmpty()) {
                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val delta = maxC - minC
                    var lVal = (maxC + minC) * 0.5f
                    if (delta > 0.004f) {
                        var sVal = if (lVal > 0.5f) delta / (2f - maxC - minC) else delta / (maxC + minC)
                        var hDeg = when (maxC) {
                            r -> 60f * (((g - b) / delta) % 6f)
                            g -> 60f * (((b - r) / delta) + 2f)
                            else -> 60f * (((r - g) / delta) + 4f)
                        }
                        if (hDeg < 0f) hDeg += 360f

                        var dHue = 0f
                        var dSat = 0f
                        var dLum = 0f
                        var wSum = 0f
                        for ((band, bAdj) in activeHslBands) {
                            val rawDist = abs(hDeg - band.centerDeg)
                            val dist = min(rawDist, 360f - rawDist)
                            val bw = (1f - dist / 42f).coerceIn(0f, 1f)
                            if (bw > 0f) {
                                dHue += bAdj.hue * bw
                                dSat += bAdj.saturation * bw
                                dLum += bAdj.luminance * bw
                                wSum += bw
                            }
                        }
                        if (wSum > 0f) {
                            hDeg = ((hDeg + dHue) % 360f + 360f) % 360f
                            sVal = (sVal * (1f + dSat)).coerceIn(0f, 1f)
                            lVal = (lVal + dLum * 0.35f * (1f - abs(2f * lVal - 1f))).coerceIn(0f, 1f)
                            val (nr, ng, nb) = hslToRgb(hDeg, sVal, lVal)
                            r = nr
                            g = ng
                            b = nb
                        }
                    }
                }

                // 6. 3-Way Color Wheels + Temp / Tint / Vibrance
                if (hasWheels) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val shW = (1f - lum) * (1f - lum)
                    val hiW = lum * lum
                    val midW = (4f * lum * (1f - lum)).coerceIn(0f, 1f)

                    r = (r + shShift.first * shW + midShift.first * midW + hiShift.first * hiW + cwTemp + cwTint * 0.5f).coerceIn(0f, 1f)
                    g = (g + shShift.second * shW + midShift.second * midW + hiShift.second * hiW - cwTint).coerceIn(0f, 1f)
                    b = (b + shShift.third * shW + midShift.third * midW + hiShift.third * hiW - cwTemp + cwTint * 0.5f).coerceIn(0f, 1f)

                    if (abs(cwVib) > 0.015f) {
                        val maxC = max(r, max(g, b))
                        val minC = min(r, min(g, b))
                        val satCur = maxC - minC
                        val vLum = 0.299f * r + 0.587f * g + 0.114f * b
                        val vibFactor = cwVib * (1f - satCur) * 0.78f
                        r = (r + (r - vLum) * vibFactor).coerceIn(0f, 1f)
                        g = (g + (g - vLum) * vibFactor).coerceIn(0f, 1f)
                        b = (b + (b - vLum) * vibFactor).coerceIn(0f, 1f)
                    }
                }

                // 7. Vintage Look (warm cream highlights + lifted sepia-slate shadows + slight fade)
                if (vintageAmt > 0.015f) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val matteFloor = 0.075f * vintageAmt
                    r = r * (1f - 0.08f * vintageAmt) + matteFloor + 0.055f * vintageAmt * lum
                    g = g * (1f - 0.10f * vintageAmt) + matteFloor * 0.92f + 0.025f * vintageAmt * lum
                    b = b * (1f - 0.18f * vintageAmt) + matteFloor * 0.78f
                    // Gentle sepia midtone cast
                    val sepR = lum * 1.06f
                    val sepG = lum * 0.97f
                    val sepB = lum * 0.80f
                    val mix = vintageAmt * 0.28f
                    r = (r + (sepR - r) * mix).coerceIn(0f, 1f)
                    g = (g + (sepG - g) * mix).coerceIn(0f, 1f)
                    b = (b + (sepB - b) * mix).coerceIn(0f, 1f)
                }

                // 8. Organic Film Grain (deterministic spatial hash)
                if (grainAmt > 0.015f) {
                    val px = idx % w
                    val py = idx / w
                    var hash = (px * 73856093) xor (py * 19349663) xor (px * py * 83492791)
                    hash = (hash xor (hash ushr 13)) * 1274126177
                    val normNoise = ((hash ushr 24) / 255f) - 0.5f
                    val deltaG = normNoise * grainAmt * 0.18f
                    r = (r + deltaG).coerceIn(0f, 1f)
                    g = (g + deltaG).coerceIn(0f, 1f)
                    b = (b + deltaG).coerceIn(0f, 1f)
                }

                val outR = (r * 255f).roundToInt().coerceIn(0, 255)
                val outG = (g * 255f).roundToInt().coerceIn(0, 255)
                val outB = (b * 255f).roundToInt().coerceIn(0, 255)
                pixels[idx] = a or (outR shl 16) or (outG shl 8) or outB
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun hslToRgb(hDeg: Float, s: Float, l: Float): Triple<Float, Float, Float> {
        if (s <= 0.001f) return Triple(l, l, l)
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        val hk = hDeg / 360f
        fun hue2rgb(tIn: Float): Float {
            var t = tIn
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            return when {
                t < 1f / 6f -> p + (q - p) * 6f * t
                t < 1f / 2f -> q
                t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                else -> p
            }
        }
        return Triple(hue2rgb(hk + 1f / 3f), hue2rgb(hk), hue2rgb(hk - 1f / 3f))
    }

    suspend fun exportEditedImage(
        sourceBitmap: Bitmap,
        snapshot: ImageEditSnapshot,
        outputFile: File,
        isPng: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Transform: Flip + 90-degree rotation + straighten tilt
            val totalRot = (((snapshot.rotation90 % 360) + 360) % 360).toFloat() + snapshot.straightenDegrees
            val transformMatrix = Matrix().apply {
                postScale(
                    if (snapshot.flipHorizontal) -1f else 1f,
                    if (snapshot.flipVertical) -1f else 1f
                )
                if (abs(totalRot) > 0.01f) {
                    postRotate(totalRot)
                }
            }

            val transformedBitmap = if (transformMatrix.isIdentity) {
                sourceBitmap
            } else {
                Bitmap.createBitmap(
                    sourceBitmap,
                    0,
                    0,
                    sourceBitmap.width,
                    sourceBitmap.height,
                    transformMatrix,
                    true
                )
            }

            // 2. Crop rect
            val crop = snapshot.cropRect
            val cropX = (crop.left * transformedBitmap.width).roundToInt().coerceIn(0, transformedBitmap.width - 1)
            val cropY = (crop.top * transformedBitmap.height).roundToInt().coerceIn(0, transformedBitmap.height - 1)
            val cropW = (crop.width * transformedBitmap.width).roundToInt().coerceIn(1, transformedBitmap.width - cropX)
            val cropH = (crop.height * transformedBitmap.height).roundToInt().coerceIn(1, transformedBitmap.height - cropY)

            val workingBitmap = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(workingBitmap)

            // 3. Draw cropped bitmap through color matrix
            val cm = buildCombinedColorMatrix(
                adjustments = snapshot.adjustments,
                preset = snapshot.filterPreset,
                filterIntensity = snapshot.filterIntensity
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.drawBitmap(
                transformedBitmap,
                android.graphics.Rect(cropX, cropY, cropX + cropW, cropY + cropH),
                RectF(0f, 0f, cropW.toFloat(), cropH.toFloat()),
                paint
            )
            if (transformedBitmap !== sourceBitmap) {
                transformedBitmap.recycle()
            }

            // 4. Pixel grading pass (Tone Curve, HSL, Color Wheels, Denoise, Clarity, Vintage, Grain, Cinematic presets)
            if (needsPixelGradingPass(snapshot)) {
                applyPixelGradingPassInPlace(workingBitmap, snapshot, applyColorMatrixFirst = false)
            }

            // 5. Optional subtle sharpen pass
            if (snapshot.adjustments.sharpness > 0.05f) {
                applyFastSharpen(workingBitmap, snapshot.adjustments.sharpness)
            }

            // 6. Optional vignette
            if (snapshot.adjustments.vignette > 0.02f) {
                val cx = cropW / 2f
                val cy = cropH / 2f
                val radius = max(cx, cy) * 1.15f
                val vigAlpha = (snapshot.adjustments.vignette.coerceIn(0f, 1f) * 200).roundToInt()
                val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx,
                        cy,
                        radius,
                        intArrayOf(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.argb(vigAlpha, 0, 0, 0)
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, cropW.toFloat(), cropH.toFloat(), vigPaint)
            }

            // 7. Markup items (Strokes + Text)
            for (item in snapshot.markups) {
                when (item) {
                    is ImageMarkupItem.Stroke -> {
                        if (item.points.size < 2) continue
                        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            strokeWidth = max(2f, item.widthFraction * cropW)
                            color = item.colorArgb
                            alpha = if (item.isHighlighter) 110 else 255
                        }
                        val path = Path().apply {
                            moveTo(item.points.first().x * cropW, item.points.first().y * cropH)
                            for (i in 1 until item.points.size) {
                                lineTo(item.points[i].x * cropW, item.points[i].y * cropH)
                            }
                        }
                        canvas.drawPath(path, strokePaint)
                    }
                    is ImageMarkupItem.TextOverlay -> {
                        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = item.colorArgb
                            textSize = max(18f, item.sizeFraction * cropW)
                            isFakeBoldText = true
                            setShadowLayer(4f, 1f, 2f, android.graphics.Color.argb(140, 0, 0, 0))
                        }
                        canvas.drawText(item.text, item.x * cropW, item.y * cropH, textPaint)
                    }
                }
            }

            outputFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
            FileOutputStream(outputFile).use { out ->
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                workingBitmap.compress(format, 94, out)
            }
            workingBitmap.recycle()
            outputFile
        }
    }

    private fun applyFastSharpen(bitmap: Bitmap, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3 || w * h > 4_000_000) return
        val amount = strength.coerceIn(0f, 1f) * 0.55f
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)

        for (y in 1 until h - 1) {
            val rowOffset = y * w
            for (x in 1 until w - 1) {
                val idx = rowOffset + x
                val c = src[idx]
                val up = src[idx - w]
                val dn = src[idx + w]
                val lt = src[idx - 1]
                val rt = src[idx + 1]

                val rC = (c shr 16) and 0xFF
                val gC = (c shr 8) and 0xFF
                val bC = c and 0xFF

                val rBlur = (((up shr 16) and 0xFF) + ((dn shr 16) and 0xFF) + ((lt shr 16) and 0xFF) + ((rt shr 16) and 0xFF)) shr 2
                val gBlur = (((up shr 8) and 0xFF) + ((dn shr 8) and 0xFF) + ((lt shr 8) and 0xFF) + ((rt shr 8) and 0xFF)) shr 2
                val bBlur = ((up and 0xFF) + (dn and 0xFF) + (lt and 0xFF) + (rt and 0xFF)) shr 2

                val rOut = (rC + ((rC - rBlur) * amount)).roundToInt().coerceIn(0, 255)
                val gOut = (gC + ((gC - gBlur) * amount)).roundToInt().coerceIn(0, 255)
                val bOut = (bC + ((bC - bBlur) * amount)).roundToInt().coerceIn(0, 255)

                dst[idx] = (c and -0x1000000) or (rOut shl 16) or (gOut shl 8) or bOut
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }
}

fun Color.toMarkupArgb(): Int = this.toArgb()

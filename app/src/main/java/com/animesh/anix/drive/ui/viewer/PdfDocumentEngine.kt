package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PdfAnnotationTool {
    NONE,
    PEN,
    HIGHLIGHTER,
    RECT,
    TEXT,
    ERASER
}

sealed class PdfPageAnnotation {
    abstract val id: Long

    data class Stroke(
        override val id: Long,
        val points: List<Offset>, // normalized 0f..1f
        val colorArgb: Int,
        val widthFraction: Float, // relative to page width
        val isHighlighter: Boolean
    ) : PdfPageAnnotation()

    data class HighlightBox(
        override val id: Long,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val colorArgb: Int
    ) : PdfPageAnnotation()

    data class TextNote(
        override val id: Long,
        val x: Float,
        val y: Float,
        val text: String,
        val colorArgb: Int,
        val textSizeFraction: Float = 0.026f
    ) : PdfPageAnnotation()
}

data class PdfAnnotationSnapshot(
    val annotationsByPage: Map<Int, List<PdfPageAnnotation>>,
    val pageRotations: Map<Int, Int>
)

data class PdfPageDimension(
    val widthPt: Int,
    val heightPt: Int
) {
    fun aspectRatio(rotationDegrees: Int): Float {
        val rot = ((rotationDegrees % 360) + 360) % 360
        val w = if (rot == 90 || rot == 270) heightPt else widthPt
        val h = if (rot == 90 || rot == 270) widthPt else heightPt
        return (w.toFloat() / h.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4f)
    }
}

internal interface PdfRenderBackend {
    val pageDimensions: List<PdfPageDimension>
    fun renderRawPage(pageIndex: Int, targetBitmap: Bitmap, forPrint: Boolean)
    fun close()
}

private class AndroidPdfRendererBackend(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    override val pageDimensions: List<PdfPageDimension>
) : PdfRenderBackend {
    override fun renderRawPage(pageIndex: Int, targetBitmap: Bitmap, forPrint: Boolean) {
        val mode = if (forPrint) PdfRenderer.Page.RENDER_MODE_FOR_PRINT else PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
        renderer.openPage(pageIndex).use { page ->
            page.render(targetBitmap, null, null, mode)
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

class PdfRenderSession private constructor(
    private val backend: PdfRenderBackend
) {
    val pageDimensions: List<PdfPageDimension>
        get() = backend.pageDimensions

    private val mutex = Mutex()
    private val bitmapCache = object : LruCache<String, Bitmap>(28) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    val pageCount: Int
        get() = pageDimensions.size

    fun getCachedBitmap(pageIndex: Int, tierWidth: Int): Bitmap? =
        bitmapCache.get("$pageIndex@$tierWidth")

    suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
        rotationDegrees: Int = 0
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (pageIndex !in 0 until pageCount) return@withContext null
        val rot = ((rotationDegrees % 360) + 360) % 360
        val clampedWidth = targetWidthPx.coerceIn(320, 2200)
        val key = "$pageIndex@$clampedWidth@$rot"
        bitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        mutex.withLock {
            bitmapCache.get(key)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }
            val dim = pageDimensions[pageIndex]
            val swap = rot == 90 || rot == 270
            val renderW = if (swap) {
                max(1, (clampedWidth * (dim.widthPt.toFloat() / dim.heightPt.coerceAtLeast(1).toFloat())).roundToInt())
            } else {
                clampedWidth
            }
            val renderH = max(
                1,
                (renderW * (dim.heightPt.toFloat() / dim.widthPt.coerceAtLeast(1).toFloat())).roundToInt()
            ).coerceAtMost(3200)

            val rawBitmap = Bitmap.createBitmap(renderW.coerceIn(240, 2400), renderH, Bitmap.Config.ARGB_8888)
            rawBitmap.eraseColor(android.graphics.Color.WHITE)
            backend.renderRawPage(pageIndex, rawBitmap, forPrint = false)
            val finalBitmap = if (rot != 0) {
                val matrix = Matrix().apply { postRotate(rot.toFloat()) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }
            bitmapCache.put(key, finalBitmap)
            finalBitmap
        }
    }

    suspend fun exportAnnotatedPdf(
        outputFile: File,
        annotationsByPage: Map<Int, List<PdfPageAnnotation>>,
        pageRotations: Map<Int, Int>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = PdfDocument()
            try {
                for (pageIndex in 0 until pageCount) {
                    val dim = pageDimensions[pageIndex]
                    val rot = (((pageRotations[pageIndex] ?: 0) % 360) + 360) % 360
                    val swap = rot == 90 || rot == 270
                    val outWidthPt = if (swap) dim.heightPt else dim.widthPt
                    val outHeightPt = if (swap) dim.widthPt else dim.heightPt

                    val scaleFactor = 2f
                    val renderW = (dim.widthPt * scaleFactor).roundToInt().coerceIn(600, 2200)
                    val renderH = (dim.heightPt * scaleFactor).roundToInt().coerceIn(600, 3000)

                    val pageBitmap = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                    pageBitmap.eraseColor(android.graphics.Color.WHITE)

                    mutex.withLock {
                        backend.renderRawPage(pageIndex, pageBitmap, forPrint = true)
                    }

                    val rotatedBitmap = if (rot != 0) {
                        val m = Matrix().apply { postRotate(rot.toFloat()) }
                        Bitmap.createBitmap(pageBitmap, 0, 0, pageBitmap.width, pageBitmap.height, m, true).also {
                            pageBitmap.recycle()
                        }
                    } else {
                        pageBitmap
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(
                        max(1, outWidthPt),
                        max(1, outHeightPt),
                        pageIndex + 1
                    ).create()
                    val docPage = pdfDocument.startPage(pageInfo)
                    val canvas = docPage.canvas
                    canvas.drawColor(android.graphics.Color.WHITE)
                    canvas.drawBitmap(
                        rotatedBitmap,
                        null,
                        RectF(0f, 0f, outWidthPt.toFloat(), outHeightPt.toFloat()),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                    rotatedBitmap.recycle()

                    val pageAnnotations = annotationsByPage[pageIndex].orEmpty()
                    drawAnnotationsOnCanvas(
                        canvas = canvas,
                        pageWidth = outWidthPt.toFloat(),
                        pageHeight = outHeightPt.toFloat(),
                        annotations = pageAnnotations
                    )

                    pdfDocument.finishPage(docPage)
                }

                outputFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
                FileOutputStream(outputFile).use { out ->
                    pdfDocument.writeTo(out)
                }
            } finally {
                pdfDocument.close()
            }
            outputFile
        }
    }

    fun close() {
        runCatching { bitmapCache.evictAll() }
        backend.close()
    }

    companion object {
        suspend fun open(file: File): Result<PdfRenderSession> = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                val dims = (0 until renderer.pageCount).map { idx ->
                    renderer.openPage(idx).use { page ->
                        PdfPageDimension(widthPt = page.width, heightPt = page.height)
                    }
                }
                PdfRenderSession(AndroidPdfRendererBackend(pfd = pfd, renderer = renderer, pageDimensions = dims))
            }
        }

        internal fun openWithBackend(backend: PdfRenderBackend): PdfRenderSession =
            PdfRenderSession(backend)

        private fun drawAnnotationsOnCanvas(
            canvas: Canvas,
            pageWidth: Float,
            pageHeight: Float,
            annotations: List<PdfPageAnnotation>
        ) {
            for (ann in annotations) {
                when (ann) {
                    is PdfPageAnnotation.Stroke -> {
                        if (ann.points.size < 2) continue
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            strokeWidth = max(1.5f, ann.widthFraction * pageWidth)
                            color = ann.colorArgb
                            alpha = if (ann.isHighlighter) 96 else 255
                        }
                        val path = Path()
                        val first = ann.points.first()
                        path.moveTo(first.x * pageWidth, first.y * pageHeight)
                        for (i in 1 until ann.points.size) {
                            val pt = ann.points[i]
                            path.lineTo(pt.x * pageWidth, pt.y * pageHeight)
                        }
                        canvas.drawPath(path, paint)
                    }
                    is PdfPageAnnotation.HighlightBox -> {
                        val left = min(ann.left, ann.right) * pageWidth
                        val right = max(ann.left, ann.right) * pageWidth
                        val top = min(ann.top, ann.bottom) * pageHeight
                        val bottom = max(ann.top, ann.bottom) * pageHeight
                        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = ann.colorArgb
                            alpha = 72
                        }
                        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = max(1.5f, pageWidth * 0.004f)
                            color = ann.colorArgb
                            alpha = 220
                        }
                        canvas.drawRect(left, top, right, bottom, fillPaint)
                        canvas.drawRect(left, top, right, bottom, strokePaint)
                    }
                    is PdfPageAnnotation.TextNote -> {
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ann.colorArgb
                            textSize = max(10f, ann.textSizeFraction * pageWidth)
                            isFakeBoldText = true
                        }
                        val lines = ann.text.lines()
                        var yCursor = ann.y * pageHeight
                        val lineHeight = paint.fontSpacing
                        for (line in lines) {
                            canvas.drawText(line, ann.x * pageWidth, yCursor, paint)
                            yCursor += lineHeight
                        }
                    }
                }
            }
        }
    }
}

object PdfPrintHelper {
    fun printPdfFile(
        context: Context,
        pdfFile: File,
        jobName: String
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null || cancellationSignal?.isCanceled == true) {
                    callback?.onWriteCancelled()
                    return
                }
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            val buffer = ByteArray(16384)
                            var bytesRead: Int
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                if (cancellationSignal?.isCanceled == true) {
                                    callback?.onWriteCancelled()
                                    return
                                }
                                output.write(buffer, 0, bytesRead)
                            }
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}

val PDF_INK_COLORS = listOf(
    Color(0xFFD93025), // Red
    Color(0xFF1A73E8), // Blue
    Color(0xFF188038), // Green
    Color(0xFFF9AB00), // Amber / Highlighter Yellow
    Color(0xFF9334E6), // Purple
    Color(0xFF202124)  // Ink Black
)

fun Color.toInkArgb(): Int = this.toArgb()

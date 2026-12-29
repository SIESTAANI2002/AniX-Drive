package com.animesh.anix.drive.engine

import android.graphics.Bitmap
import com.chethan616.clearpdf.core.DigitalIdInfo
import com.chethan616.clearpdf.core.DocumentInfo
import com.chethan616.clearpdf.core.MobileException
import com.chethan616.clearpdf.core.MobileSession
import com.chethan616.clearpdf.core.RenderedImage
import com.chethan616.clearpdf.core.TileRect
import com.chethan616.clearpdf.core.digitalIdInfo
import com.chethan616.clearpdf.core.initLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale

/**
 * Thread-safe Kotlin bridge to Artefact's native Rust engine (`libartefact.so` via UniFFI).
 *
 * All blocking session calls run on bounded background dispatchers:
 * - [commands] serializes document mutations, opens, saves, and exports.
 * - [renders] runs page/tile rasterization in parallel without blocking commands.
 * - [thumbnails] runs low-priority thumbnail renders.
 */
object ArtefactEngineManager {

    val commands: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)
    val renders: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(2)
    val thumbnails: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

    @Volatile
    private var cachedSession: MobileSession? = null

    @Volatile
    private var initAttempted: Boolean = false

    @Volatile
    private var initError: Throwable? = null

    fun isAvailable(): Boolean = runCatching { ensureSession() }.isSuccess

    fun unavailableReason(): String? {
        runCatching { ensureSession() }
        return initError?.localizedMessage
    }

    @Synchronized
    fun ensureSession(): MobileSession {
        cachedSession?.let { return it }
        if (initAttempted && initError != null) {
            throw IllegalStateException("Artefact native engine failed to initialize: ${initError?.message}", initError)
        }
        initAttempted = true
        return try {
            initLogging()
            MobileSession().apply {
                setLocale(Locale.getDefault().toLanguageTag())
            }.also { session ->
                cachedSession = session
                initError = null
            }
        } catch (t: Throwable) {
            initError = t
            Timber.e(t, "Failed to initialize Artefact MobileSession")
            throw t
        }
    }

    suspend fun <T> command(block: MobileSession.() -> T): T = withContext(commands) {
        ensureSession().block()
    }

    suspend fun <T> render(block: MobileSession.() -> T): T = withContext(renders) {
        ensureSession().block()
    }

    suspend fun openDocument(path: String, password: String? = null): DocumentInfo = command {
        open(path, password)
    }

    suspend fun closeDocument(docId: ULong, discardChanges: Boolean = true) {
        withContext(commands) {
            runCatching { ensureSession().close(docId, discardChanges) }
        }
    }

    suspend fun documentInfo(docId: ULong): DocumentInfo = command {
        document(docId)
    }

    suspend fun tool(name: String, args: Map<String, Any?> = emptyMap()): JSONObject = command {
        val out = execute(name, toJson(args).toString())
        if (out.trimStart().startsWith("{")) JSONObject(out) else JSONObject().put("result", out)
    }

    suspend fun renderPageBitmap(
        docId: ULong,
        pageIndex: Int,
        scale: Float,
        tile: TileRect? = null
    ): Bitmap = render {
        renderPage(docId, pageIndex.toUInt(), scale.coerceAtLeast(0.05f), tile).toBitmap()
    }

    suspend fun saveOffice(docId: ULong, outputFile: File) {
        command {
            outputFile.parentFile?.mkdirs()
            this.saveOffice(docId, outputFile.absolutePath)
        }
    }

    suspend fun exportOffice(docId: ULong, format: String, outputFile: File) {
        command {
            outputFile.parentFile?.mkdirs()
            this.exportOffice(docId, format.lowercase(Locale.ROOT), outputFile.absolutePath)
        }
    }

    suspend fun exportFormats(docId: ULong): List<String> = command {
        this.exportFormats(docId)
    }

    suspend fun inspectDigitalId(p12File: File, password: String): DigitalIdInfo = withContext(commands) {
        ensureSession()
        digitalIdInfo(p12File.absolutePath, password)
    }

    fun trimMemory() {
        runCatching { cachedSession?.releaseMemory() }
    }

    fun toJson(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply {
            for ((k, v) in value) {
                if (v != null) put(k.toString(), toJson(v))
            }
        }
        is Iterable<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
        is IntArray -> JSONArray().apply { value.forEach { put(it) } }
        is DoubleArray -> JSONArray().apply { value.forEach { put(it) } }
        is FloatArray -> JSONArray().apply { value.forEach { put(it.toDouble()) } }
        is Array<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
        is Float -> value.toDouble()
        is UInt -> value.toLong()
        is ULong -> value.toLong()
        else -> value
    }
}

fun RenderedImage.toBitmap(): Bitmap {
    val w = width.toInt().coerceAtLeast(1)
    val h = height.toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    if (rgba.size >= bitmap.byteCount) {
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(rgba))
    }
    return bitmap
}

fun Throwable.isNeedsPasswordError(): Boolean =
    this is MobileException.NeedsPassword ||
        message?.contains("protected by a password", ignoreCase = true) == true

fun Throwable.isWrongPasswordError(): Boolean =
    this is MobileException.WrongPassword ||
        message?.contains("password is incorrect", ignoreCase = true) == true

fun Throwable.artefactUserMessage(): String = when {
    isNeedsPasswordError() -> "This document is password protected."
    isWrongPasswordError() -> "Incorrect password. Please try again."
    else -> message?.takeIf { it.isNotBlank() } ?: "Document engine operation failed."
}

package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object OfflineAssetWebViewHelper {
    const val ASSETS_HOST = "appassets.androidplatform.net"
    const val ASSETS_ORIGIN = "https://$ASSETS_HOST"
    const val DWG_BRIDGE_URL = "$ASSETS_ORIGIN/assets/cad/dwg_bridge.html"
    const val EXCEL_HOST_URL = "$ASSETS_ORIGIN/assets/office/excel_host.html"
    const val DOC_HOST_URL = "$ASSETS_ORIGIN/assets/office/doc_host.html"

    private val registeredLocalFiles = ConcurrentHashMap<String, File>()

    fun registerLocalFile(file: File): String {
        val token = UUID.randomUUID().toString()
        registeredLocalFiles[token] = file
        val encodedName = Uri.encode(file.name.ifBlank { "file.bin" })
        return "$ASSETS_ORIGIN/local-file/$token/$encodedName"
    }

    fun unregisterLocalFile(url: String?) {
        if (url.isNullOrBlank()) return
        val path = runCatching { Uri.parse(url).path }.getOrNull().orEmpty()
        if (!path.startsWith("/local-file/")) return
        val token = path.removePrefix("/local-file/").substringBefore('/')
        if (token.isNotBlank()) {
            registeredLocalFiles.remove(token)
        }
    }

    fun interceptAssetRequest(
        context: Context,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val url = request?.url ?: return null
        return interceptAssetUri(context, url)
    }

    fun interceptAssetUri(
        context: Context,
        uri: Uri
    ): WebResourceResponse? {
        val host = uri.host?.lowercase(Locale.ROOT)
        val path = uri.path.orEmpty()
        if (host != ASSETS_HOST) {
            return forbiddenOfflineResponse()
        }

        if (path.startsWith("/local-file/")) {
            val token = path.removePrefix("/local-file/").substringBefore('/')
            val file = if (token.isNotBlank()) registeredLocalFiles[token] else null
            if (file == null || !file.isFile) {
                return notFoundResponse()
            }
            return runCatching {
                WebResourceResponse(
                    "application/octet-stream",
                    null,
                    200,
                    "OK",
                    mapOf(
                        "Access-Control-Allow-Origin" to "*",
                        "Cross-Origin-Resource-Policy" to "same-origin",
                        "Cache-Control" to "no-store"
                    ),
                    FileInputStream(file)
                )
            }.getOrElse { notFoundResponse() }
        }

        if (!path.startsWith("/assets/")) {
            // Block outbound or unknown requests inside offline viewer WebViews
            return forbiddenOfflineResponse()
        }
        val relativeAssetPath = path.removePrefix("/assets/")
        if (relativeAssetPath.isBlank() || relativeAssetPath.contains("..")) {
            return WebResourceResponse(
                "text/plain",
                "utf-8",
                400,
                "Invalid Path",
                emptyMap(),
                ByteArrayInputStream(ByteArray(0))
            )
        }
        return runCatching {
            val stream = context.assets.open(relativeAssetPath)
            val mimeType = mimeTypeForAsset(relativeAssetPath)
            val encoding = if (isTextMimeType(mimeType)) "utf-8" else null
            WebResourceResponse(
                mimeType,
                encoding,
                200,
                "OK",
                mapOf(
                    "Access-Control-Allow-Origin" to "*",
                    "Cross-Origin-Resource-Policy" to "same-origin"
                ),
                stream
            )
        }.getOrElse {
            notFoundResponse()
        }
    }

    private fun forbiddenOfflineResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        403,
        "Offline Viewer",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

    private fun notFoundResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

    fun mimeTypeForAsset(assetPath: String): String {
        val lower = assetPath.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".wasm") -> "application/wasm"
            lower.endsWith(".js") || lower.endsWith(".mjs") || lower.endsWith(".cjs") -> "application/javascript"
            lower.endsWith(".css") -> "text/css"
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".svg") -> "image/svg+xml"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".json") -> "application/json"
            else -> "application/octet-stream"
        }
    }

    private fun isTextMimeType(mimeType: String): Boolean =
        mimeType.startsWith("text/") ||
            mimeType == "application/javascript" ||
            mimeType == "application/json" ||
            mimeType == "image/svg+xml"

    fun encodeFileChunksBase64(file: File, chunkSizeBytes: Int = 36 * 1024): List<String> {
        val raw = file.readBytes()
        if (raw.isEmpty()) return emptyList()
        val fullBase64 = android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP)
        val chunks = ArrayList<String>((fullBase64.length / chunkSizeBytes) + 1)
        var offset = 0
        while (offset < fullBase64.length) {
            val end = minOf(offset + chunkSizeBytes, fullBase64.length)
            chunks.add(fullBase64.substring(offset, end))
            offset = end
        }
        return chunks
    }

    fun writeBase64ToFile(base64Data: String, outFile: File) {
        val clean = base64Data.substringAfter("base64,", base64Data)
        val bytes = android.util.Base64.decode(clean, android.util.Base64.DEFAULT)
        outFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        outFile.writeBytes(bytes)
    }
}

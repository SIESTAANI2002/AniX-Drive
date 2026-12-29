package com.animesh.anix.drive.ui.viewer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

class DwgJsBridge(
    private val mainHandler: Handler,
    private val onLoadedCallback: () -> Unit,
    private val onProgressCallback: (String) -> Unit,
    private val onDecodedCallback: (String) -> Unit,
    private val onErrorCallback: (String) -> Unit
) {
    @JavascriptInterface
    fun onBridgeLoaded() {
        mainHandler.post { onLoadedCallback() }
    }

    @JavascriptInterface
    fun onProgress(message: String) {
        mainHandler.post { onProgressCallback(message) }
    }

    @JavascriptInterface
    fun onDwgDecoded(jsonPayload: String) {
        mainHandler.post { onDecodedCallback(jsonPayload) }
    }

    @JavascriptInterface
    fun onDwgError(message: String) {
        mainHandler.post { onErrorCallback(message) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DwgDecoderHostWebView(
    file: File,
    modifier: Modifier = Modifier,
    onProgress: (String) -> Unit,
    onDecoded: (DxfDrawing) -> Unit,
    onError: (String) -> Unit
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var activeWebView by remember(file) { mutableStateOf<WebView?>(null) }
    var registeredLocalUrl by remember(file) { mutableStateOf<String?>(null) }
    val finished = remember(file) { AtomicBoolean(false) }

    val versionCode = remember(file) {
        runCatching {
            val header = ByteArray(6)
            file.inputStream().use { inp ->
                val n = inp.read(header)
                if (n == 6) String(header, Charsets.US_ASCII) else "DWG"
            }
        }.getOrDefault("DWG")
    }

    DisposableEffect(file) {
        onDispose {
            finished.set(true)
            OfflineAssetWebViewHelper.unregisterLocalFile(registeredLocalUrl)
            activeWebView?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.removeJavascriptInterface("AndroidDwgBridge")
                    wv.destroy()
                }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val localUrl = OfflineAssetWebViewHelper.registerLocalFile(file)
            registeredLocalUrl = localUrl
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(2, 2)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }

                val bridge = DwgJsBridge(
                    mainHandler = mainHandler,
                    onLoadedCallback = {
                        if (!finished.get()) {
                            onProgress("Initializing offline DWG WASM engine...")
                            val urlQuoted = JSONObject.quote(localUrl)
                            val verQuoted = JSONObject.quote(versionCode)
                            evaluateJavascript(
                                "window.decodeDwgFromUrl && window.decodeDwgFromUrl($urlQuoted, $verQuoted);",
                                null
                            )
                        }
                    },
                    onProgressCallback = { msg ->
                        if (!finished.get() && msg.isNotBlank()) {
                            onProgress(msg)
                        }
                    },
                    onDecodedCallback = { jsonPayload ->
                        if (finished.get()) return@DwgJsBridge
                        Thread {
                            val parsed = runCatching {
                                val drawing = CadEngine.parseLibreDwgJson(
                                    json = jsonPayload,
                                    fallbackAcadVersion = versionCode,
                                    sourceFormat = "DWG"
                                )
                                if (drawing.entities.isEmpty()) {
                                    throw IllegalStateException("No 2D vector entities found in this DWG file.")
                                }
                                drawing
                            }
                            mainHandler.post {
                                if (finished.compareAndSet(false, true)) {
                                    OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                                    if (parsed.isSuccess) {
                                        onDecoded(parsed.getOrThrow())
                                    } else {
                                        onError(parsed.exceptionOrNull()?.localizedMessage ?: "Failed to parse DWG vectors.")
                                    }
                                }
                            }
                        }.start()
                    },
                    onErrorCallback = { msg ->
                        if (finished.compareAndSet(false, true)) {
                            OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                            onError(msg.ifBlank { "LibreDWG failed to decode DWG." })
                        }
                    }
                )
                addJavascriptInterface(bridge, "AndroidDwgBridge")
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                            val text = consoleMessage.message().orEmpty()
                            if (text.contains("out of memory", ignoreCase = true) ||
                                text.contains("OUTOFMEM", ignoreCase = true)
                            ) {
                                if (finished.compareAndSet(false, true)) {
                                    OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                                    mainHandler.post {
                                        onError("DWG exceeds mobile WebView memory. Tap Open in External App for CAD Reader.")
                                    }
                                }
                            }
                        }
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? = OfflineAssetWebViewHelper.interceptAssetRequest(ctx, request)

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true && finished.compareAndSet(false, true)) {
                            OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                            mainHandler.post {
                                onError("Offline CAD engine load error (${error?.description ?: "unknown"}). Try Open in External App.")
                            }
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        if (finished.compareAndSet(false, true)) {
                            OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                            mainHandler.post {
                                onError("DWG file exceeded device memory. Tap Open in External App to view in CAD Reader.")
                            }
                        }
                        return true
                    }
                }
                activeWebView = this
                loadUrl(OfflineAssetWebViewHelper.DWG_BRIDGE_URL)
            }
        }
    )
}

object CadDwgDecoderBridge {

    private const val DECODE_TIMEOUT_MS = 30_000L

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun decodeDwgWithWebView(
        context: Context,
        file: File
    ): Result<DxfDrawing> {
        if (!file.isFile || file.length() < 6L) {
            return Result.failure(IllegalArgumentException("File is too small to be a valid DWG."))
        }
        val versionCode = withContext(Dispatchers.IO) {
            runCatching {
                val hdr = ByteArray(6)
                file.inputStream().use { it.read(hdr) }
                String(hdr, Charsets.US_ASCII)
            }.getOrDefault("DWG")
        }

        return withContext(Dispatchers.Main.immediate) {
            val decoded = withTimeoutOrNull(DECODE_TIMEOUT_MS) {
                runWebViewDecode(context, file, versionCode)
            }
            decoded ?: Result.failure(IllegalStateException("Timed out decoding DWG geometry."))
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun runWebViewDecode(
        context: Context,
        file: File,
        versionCode: String
    ): Result<DxfDrawing> = suspendCancellableCoroutine { cont ->
        val completed = AtomicBoolean(false)
        val mainHandler = Handler(Looper.getMainLooper())
        val localUrl = OfflineAssetWebViewHelper.registerLocalFile(file)
        val webView = WebView(context)

        fun finishOnce(result: Result<DxfDrawing>) {
            if (completed.compareAndSet(false, true)) {
                OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                webView.post {
                    runCatching {
                        webView.stopLoading()
                        webView.removeJavascriptInterface("AndroidDwgBridge")
                        webView.destroy()
                    }
                }
                if (cont.isActive) {
                    cont.resume(result)
                }
            }
        }

        val bridge = DwgJsBridge(
            mainHandler = mainHandler,
            onLoadedCallback = {
                if (completed.get()) return@DwgJsBridge
                runCatching {
                    val urlQuoted = JSONObject.quote(localUrl)
                    val verQuoted = JSONObject.quote(versionCode)
                    webView.evaluateJavascript(
                        "window.decodeDwgFromUrl && window.decodeDwgFromUrl($urlQuoted, $verQuoted);",
                        null
                    )
                }.onFailure { err ->
                    finishOnce(Result.failure(err))
                }
            },
            onProgressCallback = {},
            onDecodedCallback = { jsonPayload ->
                Thread {
                    val res = runCatching {
                        val drawing = CadEngine.parseLibreDwgJson(
                            json = jsonPayload,
                            fallbackAcadVersion = versionCode,
                            sourceFormat = "DWG"
                        )
                        if (drawing.entities.isEmpty()) {
                            throw IllegalStateException("No 2D vector entities found in this DWG file.")
                        }
                        drawing
                    }
                    finishOnce(res)
                }.start()
            },
            onErrorCallback = { message ->
                finishOnce(
                    Result.failure(
                        IllegalStateException(message.ifBlank { "LibreDWG failed to decode DWG." })
                    )
                )
            }
        )

        cont.invokeOnCancellation {
            if (completed.compareAndSet(false, true)) {
                OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
                webView.post {
                    runCatching {
                        webView.stopLoading()
                        webView.removeJavascriptInterface("AndroidDwgBridge")
                        webView.destroy()
                    }
                }
            }
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
        }
        webView.addJavascriptInterface(bridge, "AndroidDwgBridge")
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                return OfflineAssetWebViewHelper.interceptAssetRequest(context, request)
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                finishOnce(Result.failure(IllegalStateException("DWG decoder ran out of memory.")))
                return true
            }
        }
        webView.loadUrl(OfflineAssetWebViewHelper.DWG_BRIDGE_URL)
    }
}

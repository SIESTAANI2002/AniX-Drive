package com.mjrfusion.docxion.client

import android.os.Build
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import timber.log.Timber

/**
 * WebView client used by Docxion to serve bundled assets and local documents.
 *
 * Requests are delegated to [WebViewAssetLoader], while navigation to
 * external URLs is blocked.
 *
 * @param assetLoader asset loader used to resolve bundled and registered
 * local resources
 */
class DocxionWebViewClient(
    private val assetLoader: WebViewAssetLoader,
    private val onPageFinishedCallback: (() -> Unit)? = null
) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val response = assetLoader.shouldInterceptRequest(request.url) ?: return null
        val path = request.url.path?.lowercase().orEmpty()
        when {
            path.endsWith(".mjs") || path.endsWith(".js") -> response.mimeType = "application/javascript"
            path.endsWith(".wasm") -> response.mimeType = "application/wasm"
            path.endsWith(".css") -> response.mimeType = "text/css"
            path.endsWith(".html") -> response.mimeType = "text/html"
            path.endsWith(".json") -> response.mimeType = "application/json"
        }
        return response
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (url != null && url.contains("/assets/docxion/index.html")) {
            onPageFinishedCallback?.invoke()
        }
    }

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        Timber.d("Blocking external navigation: %s", request.url)
        return true
    }

    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Timber.e(
                "WebView render process gone. Reason: %s, Did crash: %s",
                if (detail.didCrash()) "Crash" else "System killed",
                detail.didCrash()
            )
        }

        return true
    }
}
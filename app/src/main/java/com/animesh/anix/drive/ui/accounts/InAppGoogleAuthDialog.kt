package com.animesh.anix.drive.ui.accounts

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animesh.anix.drive.data.remote.InAppOAuthManager

internal fun clearIsolatedOAuthWebSession() {
    runCatching {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.removeAllCookies(null)
        cm.flush()
    }
    runCatching {
        WebStorage.getInstance().deleteAllData()
    }
}

internal fun launchEphemeralCustomTab(context: Context, authUrl: String): Boolean {
    val parsed = runCatching { Uri.parse(authUrl) }.getOrNull() ?: return false
    if (!parsed.scheme.equals("https", ignoreCase = true)) return false

    val extras = Bundle().apply {
        putBinder("android.support.customtabs.extra.SESSION", null)
    }

    fun buildIntent(packageName: String?): Intent {
        return Intent(Intent.ACTION_VIEW, parsed).apply {
            putExtras(extras)
            putExtra("androidx.browser.customtabs.extra.ENABLE_EPHEMERAL_BROWSING", true)
            putExtra("android.support.customtabs.extra.SHARE_MENU_ITEM", false)
            putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://${context.packageName}"))
            if (!packageName.isNullOrBlank()) {
                setPackage(packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    val chromePackage = "com.android.chrome"
    val chromeIntent = buildIntent(chromePackage)
    if (chromeIntent.resolveActivity(context.packageManager) != null) {
        return runCatching {
            context.startActivity(chromeIntent)
            true
        }.getOrDefault(false)
    }

    return runCatching {
        context.startActivity(buildIntent(null))
        true
    }.getOrDefault(false)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppGoogleAuthDialog(
    session: ActiveBrowserAuthSession,
    onRedirectIntercepted: (String) -> Unit,
    onOpenEphemeralTabError: (String) -> Unit = {},
    onFallbackToManualToken: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var loadProgress by remember(session.authUrl) { mutableIntStateOf(0) }
    var isLoading by remember(session.authUrl) { mutableStateOf(true) }
    var blockedByGooglePolicy by remember(session.authUrl) { mutableStateOf(false) }
    var networkErrorMessage by remember(session.authUrl) { mutableStateOf<String?>(null) }
    var redirectHandled by remember(session.authUrl) { mutableStateOf(false) }
    var webViewRef by remember(session.authUrl) { mutableStateOf<WebView?>(null) }

    DisposableEffect(session.authUrl) {
        clearIsolatedOAuthWebSession()
        onDispose {
            runCatching {
                webViewRef?.apply {
                    stopLoading()
                    clearHistory()
                    clearFormData()
                    clearCache(true)
                    loadUrl("about:blank")
                    destroy()
                }
            }
            webViewRef = null
            clearIsolatedOAuthWebSession()
        }
    }

    fun openPrivateTab() {
        val launched = launchEphemeralCustomTab(context, session.authUrl)
        if (!launched) {
            onOpenEphemeralTabError("No browser found on this device to open a Private Ephemeral Tab.")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dialog_inapp_google_auth"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("btn_close_inapp_auth")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close sign-in"
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "In-App Google Sign-In",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Isolated session • Not saved to Chrome or phone",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        networkErrorMessage = null
                                        blockedByGooglePolicy = false
                                        webViewRef?.reload()
                                    },
                                    modifier = Modifier.testTag("btn_refresh_inapp_auth")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reload Google Sign-In page"
                                    )
                                }
                            }
                        }

                        if (isLoading && loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (isLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "App-only login. Need Chrome's passkey/2FA?",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OutlinedButton(
                                    onClick = { openPrivateTab() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_ephemeral_custom_tab"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Private Tab", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedVisibility(visible = blockedByGooglePolicy || networkErrorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .testTag("banner_inapp_webview_blocked")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (blockedByGooglePolicy) {
                                            "Google blocked embedded WebView sign-in"
                                        } else {
                                            "Could not load Google Sign-In"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = networkErrorMessage ?: (
                                        "Google enforces 403 disallowed_useragent inside embedded WebViews on some accounts. " +
                                            "Open a Private Ephemeral Tab (does NOT sync history/accounts to Chrome or your phone) or paste an Access Token directly."
                                        ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { openPrivateTab() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_open_private_tab_fallback")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInBrowser,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Private Tab")
                                    }
                                    TextButton(
                                        onClick = onFallbackToManualToken,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_manual_token_fallback")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Key,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Token")
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                runCatching {
                                    clearIsolatedOAuthWebSession()
                                    WebView(ctx).apply {
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            cacheMode = WebSettings.LOAD_NO_CACHE
                                            allowFileAccess = false
                                            allowContentAccess = false
                                            @Suppress("DEPRECATION")
                                            saveFormData = false
                                            setSupportMultipleWindows(false)
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                loadProgress = newProgress
                                            }
                                        }
                                        webViewClient = object : WebViewClient() {
                                            private fun handleUrl(url: String?): Boolean {
                                                val target = url.orEmpty()
                                                return when (
                                                    InAppOAuthManager.classifyNavigationUrl(
                                                        rawUrl = target,
                                                        expectedRedirectUri = session.redirectUri
                                                    )
                                                ) {
                                                    InAppOAuthManager.OAuthNavigationDecision.REDIRECT_MATCH -> {
                                                        if (!redirectHandled) {
                                                            redirectHandled = true
                                                            onRedirectIntercepted(target)
                                                        }
                                                        true
                                                    }
                                                    InAppOAuthManager.OAuthNavigationDecision.ALLOW_HTTPS -> false
                                                    InAppOAuthManager.OAuthNavigationDecision.BLOCK -> true
                                                }
                                            }

                                            override fun shouldOverrideUrlLoading(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean = handleUrl(request?.url?.toString())

                                            override fun onPageStarted(
                                                view: WebView?,
                                                url: String?,
                                                favicon: Bitmap?
                                            ) {
                                                super.onPageStarted(view, url, favicon)
                                                isLoading = true
                                                if (url != null && InAppOAuthManager.classifyNavigationUrl(
                                                        url,
                                                        session.redirectUri
                                                    ) == InAppOAuthManager.OAuthNavigationDecision.REDIRECT_MATCH && !redirectHandled
                                                ) {
                                                    redirectHandled = true
                                                    view?.stopLoading()
                                                    onRedirectIntercepted(url)
                                                }
                                            }

                                            override fun onReceivedHttpError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                errorResponse: WebResourceResponse?
                                            ) {
                                                super.onReceivedHttpError(view, request, errorResponse)
                                                if (request?.isForMainFrame == true && errorResponse?.statusCode == 403) {
                                                    blockedByGooglePolicy = true
                                                }
                                            }

                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: WebResourceError?
                                            ) {
                                                super.onReceivedError(view, request, error)
                                                if (request?.isForMainFrame == true) {
                                                    isLoading = false
                                                    networkErrorMessage = error?.description?.toString()
                                                }
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                super.onPageFinished(view, url)
                                                isLoading = false
                                                view?.evaluateJavascript(
                                                    "(function(){try{var t=document.body?document.body.innerText:'';return t.slice(0,800);}catch(e){return '';}})()"
                                                ) { bodyText ->
                                                    val clean = bodyText.orEmpty()
                                                    if (clean.contains("disallowed_useragent", ignoreCase = true) ||
                                                        clean.contains("Use secure browsers", ignoreCase = true) ||
                                                        clean.contains("Access blocked", ignoreCase = true)
                                                    ) {
                                                        blockedByGooglePolicy = true
                                                    }
                                                }
                                            }
                                        }
                                        webViewRef = this
                                        loadUrl(session.authUrl)
                                    }
                                }.getOrElse {
                                    isLoading = false
                                    View(ctx)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

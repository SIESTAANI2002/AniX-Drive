package com.animesh.anix.drive.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

enum class InAppOAuthClientType(val storageValue: String) {
    DESKTOP("DESKTOP"),
    ANDROID("ANDROID");

    companion object {
        fun fromStorage(raw: String?): InAppOAuthClientType {
            return if (raw.equals("ANDROID", ignoreCase = true)) ANDROID else DESKTOP
        }
    }
}

data class SavedOAuthClientConfig(
    val clientId: String = "",
    val clientSecret: String = "",
    val clientType: InAppOAuthClientType = InAppOAuthClientType.DESKTOP
) {
    val isConfigured: Boolean
        get() = clientId.isNotBlank()
}

data class OAuthRedirectResult(
    val code: String? = null,
    val state: String? = null,
    val error: String? = null,
    val errorDescription: String? = null
)

object InAppOAuthCoordinator {
    private val _redirectUris = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val redirectUris: SharedFlow<String> = _redirectUris.asSharedFlow()

    fun dispatchRedirectUri(uriString: String?): Boolean {
        val clean = uriString?.trim().orEmpty()
        if (clean.isEmpty()) return false
        val parsed = runCatching { URI(clean) }.getOrNull() ?: return false
        if (!parsed.scheme.equals(InAppOAuthManager.ANDROID_CUSTOM_SCHEME, ignoreCase = true)) {
            return false
        }
        return _redirectUris.tryEmit(clean)
    }
}

object InAppOAuthManager {
    const val GOOGLE_AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive"
    const val USERINFO_EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
    const val USERINFO_PROFILE_SCOPE = "https://www.googleapis.com/auth/userinfo.profile"
    const val DEFAULT_SCOPES = "$DRIVE_SCOPE $USERINFO_EMAIL_SCOPE $USERINFO_PROFILE_SCOPE"

    const val ANDROID_CUSTOM_SCHEME = "com.animesh.anix.drive"
    const val ANDROID_REDIRECT_PATH = "/oauth2redirect"
    const val ANDROID_REDIRECT_URI = "$ANDROID_CUSTOM_SCHEME:$ANDROID_REDIRECT_PATH"
    const val LOOPBACK_HOST = "127.0.0.1"
    const val LOOPBACK_PATH = "/oauth2redirect"

    private const val MAX_REQUEST_LINE_CHARS = 8192
    private val secureRandom = SecureRandom()

    fun isValidGoogleClientId(clientId: String): Boolean {
        val trimmed = clientId.trim()
        if (trimmed.length < 16 || trimmed.any { it.isWhitespace() }) return false
        return trimmed.endsWith(".apps.googleusercontent.com", ignoreCase = true) ||
            Regex("^[0-9]{6,}-[A-Za-z0-9_-]+(\\.apps\\.googleusercontent\\.com)?$").matches(trimmed)
    }

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun generateCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun generateState(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildLoopbackRedirectUri(port: Int): String {
        require(port in 1..65535) { "Invalid loopback port: $port" }
        return "http://$LOOPBACK_HOST:$port$LOOPBACK_PATH"
    }

    fun buildAuthorizationUrl(
        clientId: String,
        redirectUri: String,
        state: String,
        codeChallenge: String
    ): String {
        val params = listOf(
            "client_id" to clientId.trim(),
            "redirect_uri" to redirectUri,
            "response_type" to "code",
            "scope" to DEFAULT_SCOPES,
            "access_type" to "offline",
            "include_granted_scopes" to "true",
            "prompt" to "consent select_account",
            "code_challenge" to codeChallenge,
            "code_challenge_method" to "S256",
            "state" to state
        )
        val encoded = params.joinToString("&") { (key, value) ->
            "${urlEncode(key)}=${urlEncode(value)}"
        }
        val fullUrl = "$GOOGLE_AUTH_ENDPOINT?$encoded"
        val parsed = URI(fullUrl)
        require(parsed.scheme == "https" && parsed.host == "accounts.google.com") {
            "Unexpected OAuth endpoint host"
        }
        return fullUrl
    }

    fun parseRedirectUri(rawUriOrTarget: String): OAuthRedirectResult {
        val parsed = runCatching { URI(rawUriOrTarget) }.getOrNull()
        val rawQuery = parsed?.rawQuery
            ?: rawUriOrTarget.substringAfter('?', "")
        if (rawQuery.isBlank()) {
            return OAuthRedirectResult()
        }
        val map = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) urlDecode(pair.substring(0, idx)) else urlDecode(pair)
            val value = if (idx >= 0) urlDecode(pair.substring(idx + 1)) else ""
            if (key.isNotBlank()) {
                map[key] = value
            }
        }
        return OAuthRedirectResult(
            code = map["code"]?.takeIf { it.isNotBlank() },
            state = map["state"]?.takeIf { it.isNotBlank() },
            error = map["error"]?.takeIf { it.isNotBlank() },
            errorDescription = map["error_description"]?.takeIf { it.isNotBlank() }
        )
    }

    fun validateRedirectResult(
        result: OAuthRedirectResult,
        expectedState: String
    ): Result<String> {
        if (!result.error.isNullOrBlank()) {
            val detail = result.errorDescription ?: result.error
            return Result.failure(IllegalStateException("Google login declined or failed: $detail"))
        }
        if (result.state.isNullOrBlank() || result.state != expectedState) {
            return Result.failure(SecurityException("OAuth state verification failed. Please retry sign-in."))
        }
        val code = result.code
        if (code.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Google did not return an authorization code."))
        }
        return Result.success(code)
    }

    fun openLoopbackSocket(timeoutMs: Int = 180_000): ServerSocket {
        return ServerSocket(0, 1, InetAddress.getByName(LOOPBACK_HOST)).apply {
            soTimeout = timeoutMs
        }
    }

    suspend fun awaitLoopbackRedirect(
        serverSocket: ServerSocket,
        expectedPath: String = LOOPBACK_PATH
    ): Result<OAuthRedirectResult> = withContext(Dispatchers.IO) {
        try {
            while (!serverSocket.isClosed) {
                val clientSocket = serverSocket.accept()
                clientSocket.use { socket ->
                    socket.soTimeout = 10_000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    val requestLine = readBoundedLine(reader) ?: return@use
                    val parts = requestLine.split(' ')
                    val target = parts.getOrNull(1).orEmpty()
                    val pathOnly = target.substringBefore('?')

                    if (pathOnly != expectedPath) {
                        val notFound = "HTTP/1.1 204 No Content\r\nConnection: close\r\n\r\n"
                        socket.getOutputStream().write(notFound.toByteArray(Charsets.US_ASCII))
                        socket.getOutputStream().flush()
                    } else {
                        val parsed = parseRedirectUri("http://$LOOPBACK_HOST$target")
                        val isError = !parsed.error.isNullOrBlank()
                        val html = buildSuccessHtmlPage(isError = isError)
                        val responseBytes = html.toByteArray(Charsets.UTF_8)
                        val header = buildString {
                            append("HTTP/1.1 200 OK\r\n")
                            append("Content-Type: text/html; charset=utf-8\r\n")
                            append("Content-Length: ${responseBytes.size}\r\n")
                            append("Cache-Control: no-store\r\n")
                            append("Connection: close\r\n\r\n")
                        }
                        val out = socket.getOutputStream()
                        out.write(header.toByteArray(Charsets.US_ASCII))
                        out.write(responseBytes)
                        out.flush()
                        return@withContext Result.success(parsed)
                    }
                }
            }
            Result.failure(IllegalStateException("Browser sign-in was cancelled."))
        } catch (e: SocketTimeoutException) {
            Result.failure(IllegalStateException("Timed out waiting for browser sign-in. Please try again."))
        } catch (e: SocketException) {
            Result.failure(IllegalStateException("Browser sign-in was cancelled."))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { serverSocket.close() }
        }
    }

    private fun readBoundedLine(reader: BufferedReader): String? {
        val sb = StringBuilder()
        while (sb.length < MAX_REQUEST_LINE_CHARS) {
            val ch = reader.read()
            if (ch == -1) break
            if (ch == '\n'.code) break
            if (ch != '\r'.code) {
                sb.append(ch.toChar())
            }
        }
        return if (sb.isEmpty()) null else sb.toString()
    }

    private fun buildSuccessHtmlPage(isError: Boolean): String {
        val heading = if (isError) "Sign-in was not completed" else "AniX Drive connected"
        val bodyText = if (isError) {
            "Return to the AniX Drive app to inspect the error or try again."
        } else {
            "Google Drive authorization finished. You can close this tab and return to AniX Drive."
        }
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>$heading</title>
              <style>
                body { font-family: system-ui, -apple-system, sans-serif; margin: 0; min-height: 100vh; display: grid; place-items: center; background: #0f141c; color: #f1f5f9; }
                .card { max-width: 360px; margin: 24px; padding: 24px; border-radius: 16px; background: #18202c; border: 1px solid #2b384c; text-align: center; }
                h1 { font-size: 20px; margin: 0 0 10px; }
                p { font-size: 14px; color: #cbd5e1; margin: 0; line-height: 1.5; }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>$heading</h1>
                <p>$bodyText</p>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    enum class OAuthNavigationDecision {
        REDIRECT_MATCH,
        ALLOW_HTTPS,
        BLOCK
    }

    fun classifyNavigationUrl(rawUrl: String, expectedRedirectUri: String): OAuthNavigationDecision {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isEmpty()) return OAuthNavigationDecision.BLOCK

        val targetUri = runCatching { URI(cleanUrl) }.getOrNull() ?: return OAuthNavigationDecision.BLOCK
        val redirectUri = runCatching { URI(expectedRedirectUri) }.getOrNull()

        if (redirectUri != null && targetUri.scheme.equals(redirectUri.scheme, ignoreCase = true)) {
            val sameCustomScheme = redirectUri.scheme.equals(ANDROID_CUSTOM_SCHEME, ignoreCase = true) &&
                (targetUri.path ?: "") == (redirectUri.path ?: "")
            val sameLoopback = redirectUri.scheme.equals("http", ignoreCase = true) &&
                targetUri.host == LOOPBACK_HOST &&
                targetUri.port == redirectUri.port &&
                (targetUri.path ?: "") == (redirectUri.path ?: "")
            if (sameCustomScheme || sameLoopback) {
                return OAuthNavigationDecision.REDIRECT_MATCH
            }
        }

        if (targetUri.scheme.equals("https", ignoreCase = true) && !targetUri.host.isNullOrBlank()) {
            return OAuthNavigationDecision.ALLOW_HTTPS
        }
        return OAuthNavigationDecision.BLOCK
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun urlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}

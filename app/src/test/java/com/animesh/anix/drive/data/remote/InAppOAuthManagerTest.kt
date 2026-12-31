package com.animesh.anix.drive.data.remote

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class InAppOAuthManagerTest {

    @Test
    fun pkceChallenge_usesUrlSafeSha256WithoutPadding() {
        val verifier = InAppOAuthManager.generateCodeVerifier()
        assertTrue(verifier.length >= 43)
        assertFalse(verifier.contains("="))
        assertFalse(verifier.contains("+"))
        assertFalse(verifier.contains("/"))

        val challenge1 = InAppOAuthManager.generateCodeChallenge(verifier)
        val challenge2 = InAppOAuthManager.generateCodeChallenge(verifier)
        assertEquals(challenge1, challenge2)
        assertEquals(43, challenge1.length)
    }

    @Test
    fun buildAuthorizationUrl_usesHttpsGoogleEndpointWithDriveScopes() {
        val url = InAppOAuthManager.buildAuthorizationUrl(
            clientId = "123456-test.apps.googleusercontent.com",
            redirectUri = "http://127.0.0.1:45678/oauth2redirect",
            state = "state_abc",
            codeChallenge = "challenge_xyz"
        )
        assertTrue(url.startsWith("https://accounts.google.com/o/oauth2/v2/auth?"))
        assertTrue(url.contains("code_challenge=challenge_xyz"))
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("state=state_abc"))
        assertTrue(url.contains("access_type=offline"))
    }

    @Test
    fun validateRedirectResult_enforcesMatchingStateAndChecksErrors() {
        val ok = InAppOAuthManager.validateRedirectResult(
            OAuthRedirectResult(code = "4/authcode123", state = "expected_1"),
            expectedState = "expected_1"
        )
        assertEquals("4/authcode123", ok.getOrNull())

        val mismatch = InAppOAuthManager.validateRedirectResult(
            OAuthRedirectResult(code = "4/authcode123", state = "wrong_state"),
            expectedState = "expected_1"
        )
        assertTrue(mismatch.isFailure)
        assertTrue(mismatch.exceptionOrNull() is SecurityException)

        val denied = InAppOAuthManager.validateRedirectResult(
            OAuthRedirectResult(error = "access_denied", errorDescription = "User denied access"),
            expectedState = "expected_1"
        )
        assertTrue(denied.isFailure)
        assertTrue(denied.exceptionOrNull()?.message?.contains("User denied access") == true)
    }

    @Test
    fun loopbackServer_capturesRedirectAfterSkippingFavicon() = runBlocking {
        val server = InAppOAuthManager.openLoopbackSocket(timeoutMs = 5_000)
        val redirectDeferred = async(kotlinx.coroutines.Dispatchers.IO) {
            InAppOAuthManager.awaitLoopbackRedirect(server)
        }

        val port = server.localPort
        val favConn = (URL("http://127.0.0.1:$port/favicon.ico").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_000
            readTimeout = 3_000
        }
        assertEquals(204, favConn.responseCode)
        favConn.disconnect()

        val authConn = (URL("http://127.0.0.1:$port/oauth2redirect?code=code_99&state=st_99")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_000
            readTimeout = 3_000
        }
        assertEquals(200, authConn.responseCode)
        val html = authConn.inputStream.bufferedReader().readText()
        assertTrue(html.contains("AniX Drive connected"))
        authConn.disconnect()

        val parsed = redirectDeferred.await().getOrThrow()
        assertEquals("code_99", parsed.code)
        assertEquals("st_99", parsed.state)
    }

    @Test
    fun clientIdValidation_acceptsValidGoogleClientIdsAndRejectsGarbage() {
        assertTrue(InAppOAuthManager.isValidGoogleClientId("1234567890-abc123.apps.googleusercontent.com"))
        assertFalse(InAppOAuthManager.isValidGoogleClientId(""))
        assertFalse(InAppOAuthManager.isValidGoogleClientId("short"))
        assertFalse(InAppOAuthManager.isValidGoogleClientId("bad id with spaces.apps.googleusercontent.com"))
    }

    @Test
    fun classifyNavigationUrl_allowsHttpsMatchesRedirectsAndBlocksUnsafeSchemes() {
        val loopbackRedirect = "http://127.0.0.1:43210/oauth2redirect"
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.REDIRECT_MATCH,
            InAppOAuthManager.classifyNavigationUrl(
                "http://127.0.0.1:43210/oauth2redirect?code=abc&state=xyz",
                loopbackRedirect
            )
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.REDIRECT_MATCH,
            InAppOAuthManager.classifyNavigationUrl(
                "com.animesh.anix.drive:/oauth2redirect?code=abc&state=xyz",
                InAppOAuthManager.ANDROID_REDIRECT_URI
            )
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.ALLOW_HTTPS,
            InAppOAuthManager.classifyNavigationUrl(
                "https://accounts.google.com/v3/signin/identifier",
                loopbackRedirect
            )
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.BLOCK,
            InAppOAuthManager.classifyNavigationUrl("javascript:alert(1)", loopbackRedirect)
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.BLOCK,
            InAppOAuthManager.classifyNavigationUrl("file:///etc/passwd", loopbackRedirect)
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.BLOCK,
            InAppOAuthManager.classifyNavigationUrl("http://evil.example.com/oauth2redirect", loopbackRedirect)
        )
        assertEquals(
            InAppOAuthManager.OAuthNavigationDecision.BLOCK,
            InAppOAuthManager.classifyNavigationUrl("", loopbackRedirect)
        )
    }

    @Test
    fun appSigningInfo_formatsDigestsUppercaseColonSeparatedAndMatchesFallbackSha1() {
        val sample = byteArrayOf(0x01, 0x02, 0x03, 0x04)
        val sha1 = com.animesh.anix.drive.data.util.AppSigningInfo.formatDigest(sample, "SHA-1")
        val sha256 = com.animesh.anix.drive.data.util.AppSigningInfo.formatDigest(sample, "SHA-256")
        assertTrue(Regex("^([0-9A-F]{2}:){19}[0-9A-F]{2}$").matches(sha1))
        assertTrue(Regex("^([0-9A-F]{2}:){31}[0-9A-F]{2}$").matches(sha256))
        assertEquals(
            "com.animesh.anix.drive",
            com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_PACKAGE_NAME
        )
        assertEquals(
            "8E:36:AC:F3:99:8D:B6:E5:E4:01:27:CF:CA:4C:DE:77:08:99:B1:F0",
            com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1
        )
        assertFalse(com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1.startsWith("39:D5:D2:"))
        assertFalse(com.animesh.anix.drive.data.util.AppSigningInfo.FALLBACK_SHA1.startsWith("10:E2:2A:"))
    }
}

package com.animesh.anix.drive.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudflareWorkerProtocolTest {

    @Test
    fun validateAndNormalizeBaseUrl_acceptsHttpsAndBareDomains() {
        assertEquals(
            "https://cdn1.animetoki.workers.dev",
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl("https://cdn1.animetoki.workers.dev/").getOrThrow()
        )
        assertEquals(
            "https://cdn2.example.org",
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl("  CDN2.Example.ORG:443/some/ignored  ").getOrThrow()
        )
    }

    @Test
    fun validateAndNormalizeBaseUrl_rejectsInsecureAndPrivateHosts() {
        val rejectedInputs = listOf(
            "",
            "http://cdn.example.com",
            "https://user:pass@cdn.example.com",
            "https://cdn.example.com/?admin=secret",
            "https://cdn.example.com/#frag",
            "https://cdn.example.com:8443",
            "https://localhost",
            "https://127.0.0.1",
            "https://192.168.1.10",
            "https://10.0.0.5",
            "https://172.16.4.1",
            "https://169.254.169.254",
            "https://[::1]"
        )

        rejectedInputs.forEach { raw ->
            val result = CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(raw)
            assertTrue("Expected rejection for: $raw", result.isFailure)
        }
    }

    @Test
    fun utf8Base64_roundTripsAsciiAndUnicode() {
        val samples = listOf(
            "Anime Archive [1080p]",
            "Jujutsu Kaisen (呪術廻戦)",
            "বাংলা_ফোল্ডার_০১"
        )
        samples.forEach { original ->
            val encoded = CloudflareWorkerProtocol.encodeUtf8Base64(original)
            assertEquals(original, CloudflareWorkerProtocol.decodeUtf8Base64(encoded))
        }
    }

    @Test
    fun buildFolderRequestPath_encodesRootZeroBase64AndRootOneEscaped() {
        assertEquals("/0:/", CloudflareWorkerProtocol.buildFolderRequestPath("/0:", emptyList()))
        assertEquals("/1:/", CloudflareWorkerProtocol.buildFolderRequestPath("/1:", emptyList()))

        val seasonOneB64 = CloudflareWorkerProtocol.encodeUtf8Base64("Season 1")
        val subB64 = CloudflareWorkerProtocol.encodeUtf8Base64("Episodes 1080p")
        assertEquals(
            "/$seasonOneB64/$subB64/",
            CloudflareWorkerProtocol.buildFolderRequestPath("/0:", listOf("Season 1", "Episodes 1080p"))
        )

        // When a Base64 segment contains '/', falls back to /0:/escaped/ safely
        val slashBase64Input = "???" // "Pz8/" in standard base64 contains '/'
        assertTrue(CloudflareWorkerProtocol.encodeUtf8Base64(slashBase64Input).contains('/'))
        assertEquals(
            "/0:/%3F%3F%3F/",
            CloudflareWorkerProtocol.buildFolderRequestPath("/0:", listOf(slashBase64Input))
        )

        // /1: prefix preserves upstream prefix and URL-escapes spaces as %20
        assertEquals(
            "/1:/Shared%20Library/Movies%204K/",
            CloudflareWorkerProtocol.buildFolderRequestPath("/1:", listOf("Shared Library", "Movies 4K"))
        )
    }

    @Test
    fun appendChildFolderPath_handlesNestedPathsCorrectly() {
        val first = CloudflareWorkerProtocol.appendChildFolderPath("/0:/", "Anime", "/0:")
        val second = CloudflareWorkerProtocol.appendChildFolderPath(first, "Frieren", "/0:")
        assertEquals(
            "/${CloudflareWorkerProtocol.encodeUtf8Base64("Anime")}/${CloudflareWorkerProtocol.encodeUtf8Base64("Frieren")}/",
            second
        )

        val altFirst = CloudflareWorkerProtocol.appendChildFolderPath("/1:/", "My Folder", "/1:")
        val altSecond = CloudflareWorkerProtocol.appendChildFolderPath(altFirst, "Sub Folder", "/1:")
        assertEquals("/1:/My%20Folder/Sub%20Folder/", altSecond)
    }

    @Test
    fun buildFileActionUrlAndShareableFolderUrl_neverLeakAdminSecretAndToggleTimeToken() {
        val streamUrl = CloudflareWorkerProtocol.buildFileActionUrl(
            baseUrl = "https://cdn1.example.com/",
            fileId = "1AbCdEfGh",
            fileName = "Episode 01 [1080p].mkv",
            nodeIndex = 2,
            streamMode = true,
            includeTimeToken = false
        )
        assertTrue(streamUrl.startsWith("https://cdn1.example.com/?a=download&id=1AbCdEfGh"))
        assertTrue(streamUrl.contains("&n=2"))
        assertTrue(streamUrl.contains("&mode=stream"))
        assertFalse(streamUrl.contains("&t="))
        assertFalse(streamUrl.contains("admin="))

        val timedDownloadUrl = CloudflareWorkerProtocol.buildFileActionUrl(
            baseUrl = "https://cdn1.example.com",
            fileId = "1AbCdEfGh",
            fileName = "Episode 01 [1080p].mkv",
            nodeIndex = 2,
            streamMode = false,
            includeTimeToken = true,
            nowEpochSeconds = 1790000123L
        )
        assertFalse(timedDownloadUrl.contains("mode=stream"))
        assertTrue(timedDownloadUrl.endsWith("&t=1790000123"))
        assertFalse(timedDownloadUrl.contains("admin="))

        val folderUrl = CloudflareWorkerProtocol.buildShareableFolderUrl(
            baseUrl = "https://cdn1.example.com",
            rootPrefix = "/0:",
            folderNames = listOf("Anime"),
            includeTimeToken = true,
            nowEpochSeconds = 1790000456L
        )
        assertEquals(
            "https://cdn1.example.com/${CloudflareWorkerProtocol.encodeUtf8Base64("Anime")}/?t=1790000456",
            folderUrl
        )
        assertFalse(folderUrl.contains("admin="))
    }

    @Test
    fun userAgents_avoidWorkerBlockedAgents() {
        val blockedAgents = listOf(
            "curl", "wget", "python", "java", "http-client",
            "telegram", "facebook", "instagram", "okhttp"
        )
        blockedAgents.forEach { blocked ->
            assertFalse(
                "BROWSER_USER_AGENT must not match blocked token '$blocked'",
                CloudflareWorkerProtocol.BROWSER_USER_AGENT.contains(blocked, ignoreCase = true)
            )
            assertFalse(
                "PLAYER_USER_AGENT must not match blocked token '$blocked'",
                CloudflareWorkerProtocol.PLAYER_USER_AGENT.contains(blocked, ignoreCase = true)
            )
        }
        assertTrue(CloudflareWorkerProtocol.PLAYER_USER_AGENT.contains("ExoPlayer", ignoreCase = true))
    }

    @Test
    fun unlimitedRootsAndDirectBackendPaths_workBeyondZeroAndOne() {
        assertEquals("/2:", CloudflareWorkerProtocol.normalizeRootPrefix("2"))
        assertEquals("/5:", CloudflareWorkerProtocol.normalizeRootPrefix("/5:/"))
        assertEquals("/2:/Anime/Ongoing/", CloudflareWorkerProtocol.buildFolderRequestPath("/2:", listOf("Anime", "Ongoing")))
        assertEquals(
            "/0:/Season%201/",
            CloudflareWorkerProtocol.buildFolderRequestPath("/0:", listOf("Season 1"), isDirectBackend = true)
        )
    }

    @Test
    fun rootlessUrlsAndPathParsing_handleCleanWorkerLinksWithoutZeroPrefix() {
        val cleanUrl = CloudflareWorkerProtocol.buildRootlessPathUrl(
            baseUrl = "https://cloud.animetoki.com",
            folderSegments = listOf("Anime", "Season 1"),
            fileName = "anime.mkv",
            nodeIndex = 1,
            includeTimeToken = false
        )
        assertEquals("https://cloud.animetoki.com/Anime/Season%201/anime.mkv?n=1", cleanUrl)
        assertFalse(cleanUrl.contains("/0:"))
        assertFalse(cleanUrl.contains("admin="))

        val account = com.animesh.anix.drive.domain.model.DriveAccount(
            id = "w_main",
            email = "cloud.animetoki.com",
            displayName = "AnimeToki",
            photoUrl = null,
            isActive = true,
            sourceType = com.animesh.anix.drive.domain.model.AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cloud.animetoki.com",
            workerRootPrefix = "/0:"
        )
        val parsed = CloudflareWorkerProtocol.parseWorkerUrlOrPath(
            rawInput = "https://cloud.animetoki.com/Anime/anime.mkv?n=2",
            workerDomains = listOf(account),
            activeWorker = account
        ) as ParsedWorkerTarget.PathTarget
        assertEquals("https://cloud.animetoki.com", parsed.baseUrl)
        assertEquals(listOf("Anime", "anime.mkv"), parsed.segments)
        assertEquals(2, parsed.nodeIndex)
        assertFalse(parsed.hasTrailingSlash)
    }
}

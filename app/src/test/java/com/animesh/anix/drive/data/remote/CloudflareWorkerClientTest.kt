package com.animesh.anix.drive.data.remote

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveAccount
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudflareWorkerClientTest {

    private lateinit var tokenStorage: EncryptedTokenStorage

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        tokenStorage = EncryptedTokenStorage(context)
    }

    private fun clientWithTransport(handler: (Request) -> Response): CloudflareWorkerClient {
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
        return CloudflareWorkerClient(tokenStorage = tokenStorage, baseHttpClient = okHttp)
    }

    private fun jsonResponse(
        request: Request,
        code: Int,
        body: String,
        cookies: List<String> = emptyList()
    ): Response {
        val builder = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Status $code")
            .body(body.toResponseBody("application/json".toMediaType()))
        cookies.forEach { builder.addHeader("Set-Cookie", it) }
        return builder.build()
    }

    @Test
    fun testConnection_performsSessionHandshakeAndDiscoversMultiNodes() = runTest {
        val recordedRequests = mutableListOf<Pair<String, Request>>()
        val client = clientWithTransport { req ->
            val url = req.url.toString()
            recordedRequests += req.method to req
            if (req.method == "GET" && req.url.queryParameter("pass") == "1") {
                jsonResponse(
                    request = req,
                    code = 200,
                    body = "{}",
                    cookies = listOf(
                        "at_spa_session=sess123; Path=/; HttpOnly",
                        "at_site_auth=auth456; Path=/"
                    )
                )
            } else {
                assertEquals("POST", req.method)
                assertTrue(url.contains("/0:/"))
                val cookieHeader = req.header("Cookie").orEmpty()
                assertTrue(cookieHeader.contains("at_spa_session=sess123"))
                assertTrue(cookieHeader.contains("at_site_auth=auth456"))
                assertEquals(CloudflareWorkerProtocol.BROWSER_USER_AGENT, req.header("User-Agent"))
                val requestedN = req.url.queryParameter("n")?.toIntOrNull() ?: 0
                val actualN = if (requestedN in 0..1) requestedN else 0
                jsonResponse(
                    request = req,
                    code = 200,
                    body = """
                        {
                          "node_index": $actualN,
                          "is_protected": false,
                          "files": [
                            {
                              "id": "folder_node_$actualN",
                              "name": "Anime Node $actualN",
                              "mimeType": "application/vnd.google-apps.folder"
                            },
                            {
                              "id": "file_$actualN",
                              "name": "Episode 01.mkv",
                              "mimeType": "video/x-matroska",
                              "size": "524288000",
                              "modifiedTime": "2026-10-01T12:00:00Z"
                            }
                          ]
                        }
                    """.trimIndent()
                )
            }
        }

        val result = client.testConnection(
            rawUrl = "cloud.animetoki.com",
            rootPrefix = "/0:",
            adminKey = null
        ).getOrThrow()

        assertEquals("https://cloud.animetoki.com", result.normalizedBaseUrl)
        assertEquals(2, result.rootItemCount)
        assertEquals(0, result.nodeIndex)
        assertEquals(listOf(0, 1), result.discoveredNodes)
        assertFalse(result.adminKeyConfigured)
        // 1 GET handshake + probes n=0, n=1, n=2 (wraps back to node 0 and stops)
        assertEquals(4, recordedRequests.size)
    }

    @Test
    fun listDirectory_maps401ToAuthRequiredAnd503ToMaintenance() = runTest {
        val account = DriveAccount(
            id = "worker_err_1",
            email = "worker.example.com",
            displayName = "Worker 1",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://worker.example.com",
            workerRootPrefix = "/0:"
        )

        val authClient = clientWithTransport { req ->
            if (req.method == "GET") {
                jsonResponse(req, 200, "{}", listOf("at_spa_session=s1; Path=/"))
            } else {
                jsonResponse(req, 401, """{"error":"auth_required"}""")
            }
        }
        val authRes = authClient.listDirectory(account, "/0:/")
        assertTrue(authRes.isFailure)
        assertTrue(authRes.exceptionOrNull() is WorkerAuthRequiredException)

        val maintClient = clientWithTransport { req ->
            if (req.method == "GET") {
                jsonResponse(req, 200, "{}", listOf("at_spa_session=s1; Path=/"))
            } else {
                jsonResponse(req, 503, """{"error":"maintenance"}""")
            }
        }
        val maintRes = maintClient.listDirectory(account, "/0:/")
        assertTrue(maintRes.isFailure)
        assertTrue(maintRes.exceptionOrNull() is WorkerMaintenanceException)
    }

    @Test
    fun listDirectory_refreshesSessionOn403SessionExpiredAndSendsNodeAuthCookie() = runTest {
        val workerId = "worker_secret_test"
        tokenStorage.saveWorkerAdminKey(workerId, "super_secret_admin_99")
        tokenStorage.saveWorkerNodeCredentials(workerId, "toki_user", "toki_pass")
        val account = DriveAccount(
            id = workerId,
            email = "cdn3.example.com",
            displayName = "Library 3",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cdn3.example.com",
            workerRootPrefix = "/0:",
            hasWorkerAdminKey = true,
            hasWorkerNodeAuth = true
        )

        var handshakeCount = 0
        var postCount = 0
        val client = clientWithTransport { req ->
            if (req.method == "GET") {
                handshakeCount++
                assertEquals("super_secret_admin_99", req.url.queryParameter("admin"))
                jsonResponse(req, 200, "{}", listOf("at_spa_session=sess_$handshakeCount; Path=/"))
            } else {
                postCount++
                assertEquals("super_secret_admin_99", req.url.queryParameter("admin"))
                val cookie = req.header("Cookie").orEmpty()
                assertTrue("Expected at_node_auth cookie", cookie.contains("at_node_auth="))
                if (postCount == 1) {
                    jsonResponse(req, 403, "Session Expired")
                } else {
                    jsonResponse(
                        req,
                        200,
                        """
                        {
                          "node_index": 1,
                          "is_protected": true,
                          "nextPageToken": "page_tok_2",
                          "files": [
                            {"id": "vid_99", "name": "Movie.mp4", "mimeType": "video/mp4", "size": "1048576"}
                          ]
                        }
                        """.trimIndent()
                    )
                }
            }
        }

        val dir = client.listDirectory(account, "/0:/").getOrThrow()
        assertEquals(2, handshakeCount)
        assertEquals(2, postCount)
        assertTrue(dir.isProtected)
        assertEquals("page_tok_2", dir.nextPageToken)
        assertEquals(1, dir.items.size)

        val item = dir.items.first()
        assertFalse("Public webViewLink must never include admin=", item.webViewLink.orEmpty().contains("admin="))
        val publicUrl = client.buildDownloadUrlForItem(account, item, streamMode = true, includeAdminIfPresent = false).orEmpty()
        assertTrue(publicUrl.contains("mode=stream"))
        assertFalse("Copied/public download URL must never include admin=", publicUrl.contains("admin="))
    }

    @Test
    fun searchFiles_passesQueryParamQAndMergesAcrossDiscoveredNodes() = runTest {
        val account = DriveAccount(
            id = "worker_search_1",
            email = "cloud.animetoki.com",
            displayName = "AnimeToki Cloud",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cloud.animetoki.com",
            workerRootPrefix = "/0:",
            workerDiscoveredNodes = listOf(0, 1)
        )

        val queriedNodes = mutableListOf<String?>()
        val client = clientWithTransport { req ->
            if (req.method == "GET") {
                jsonResponse(req, 200, "{}", listOf("at_spa_session=ok; Path=/"))
            } else {
                assertEquals("search", req.url.queryParameter("a"))
                assertEquals("Frieren", req.url.queryParameter("q"))
                val nParam = req.url.queryParameter("n")
                queriedNodes.add(nParam)
                val buffer = Buffer()
                req.body?.writeTo(buffer)
                assertTrue(buffer.readUtf8().contains("\"q\":\"Frieren\""))
                val nodeInt = nParam?.toIntOrNull() ?: 0
                jsonResponse(
                    req,
                    200,
                    """
                    {
                      "node_index": $nodeInt,
                      "files": [
                        {"id": "ep_node_$nodeInt", "name": "Frieren Ep 0$nodeInt.mkv", "mimeType": "video/x-matroska", "size": "2048"}
                      ]
                    }
                    """.trimIndent()
                )
            }
        }

        val results = client.searchFiles(account, "Frieren").getOrThrow()
        assertEquals(2, results.size)
        assertTrue(queriedNodes.contains("0"))
        assertTrue(queriedNodes.contains("1"))
        assertTrue(results.any { it.workerNodeIndex == 0 && it.name == "Frieren Ep 00.mkv" })
        assertTrue(results.any { it.workerNodeIndex == 1 && it.name == "Frieren Ep 01.mkv" })
    }

    @Test
    fun resolvePathTarget_resolvesRootlessUrlThroughFolderAndNode() = runTest {
        val account = DriveAccount(
            id = "worker_resolve_1",
            email = "cloud.animetoki.com",
            displayName = "AnimeToki Cloud",
            photoUrl = null,
            isActive = true,
            sourceType = AccountSourceType.CLOUDFLARE_WORKER,
            workerBaseUrl = "https://cloud.animetoki.com",
            workerRootPrefix = "/0:",
            workerDiscoveredNodes = listOf(0, 1)
        )

        val client = clientWithTransport { req ->
            if (req.method == "GET") {
                jsonResponse(req, 200, "{}", listOf("at_spa_session=ok; Path=/"))
            } else {
                val path = req.url.encodedPath
                val n = req.url.queryParameter("n")?.toIntOrNull() ?: 0
                val body = when {
                    path == "/0:/" && n == 1 -> """
                        {
                          "node_index": 1,
                          "files": [
                            {"id": "dir_anime", "name": "Anime", "mimeType": "application/vnd.google-apps.folder"}
                          ]
                        }
                    """.trimIndent()
                    path.contains(CloudflareWorkerProtocol.encodeUtf8Base64("Anime")) && n == 1 -> """
                        {
                          "node_index": 1,
                          "files": [
                            {"id": "file_rootless_77", "name": "anime.mkv", "mimeType": "video/x-matroska", "size": "9001"}
                          ]
                        }
                    """.trimIndent()
                    else -> """{"node_index": $n, "files": []}"""
                }
                jsonResponse(req, 200, body)
            }
        }

        val target = CloudflareWorkerProtocol.parseWorkerUrlOrPath(
            rawInput = "https://cloud.animetoki.com/Anime/anime.mkv",
            workerDomains = listOf(account),
            activeWorker = account
        ) as ParsedWorkerTarget.PathTarget

        val resolved = client.resolvePathTarget(account, target).getOrThrow()
        assertEquals("file_rootless_77", resolved.id)
        assertEquals("anime.mkv", resolved.name)
        assertEquals(1, resolved.workerNodeIndex)
    }
}

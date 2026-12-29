package com.animesh.anix.drive.data.remote

import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLConnection
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class WorkerAuthRequiredException(
    val workerId: String,
    val folderPath: String,
    message: String = "This Worker folder is protected. Enter node username/password or Admin key to unlock."
) : Exception(message)

class WorkerSessionExpiredException(
    message: String = "Worker session expired. Refreshing session..."
) : Exception(message)

class WorkerMaintenanceException(
    message: String = "Worker is in Maintenance Mode. Configure an Admin key to bypass."
) : Exception(message)

data class WorkerDirectoryResult(
    val items: List<DriveItem>,
    val nodeIndex: Int?,
    val isProtected: Boolean,
    val nextPageToken: String? = null,
    val discoveredNodes: List<Int> = emptyList()
)

data class WorkerConnectionTestResult(
    val normalizedBaseUrl: String,
    val rootPrefix: String,
    val rootItemCount: Int,
    val nodeIndex: Int?,
    val discoveredNodes: List<Int> = emptyList(),
    val adminKeyConfigured: Boolean,
    val nodeAuthConfigured: Boolean = false,
    val isProtectedRoot: Boolean,
    val isDirectBackend: Boolean = false
)

class CloudflareWorkerClient(
    private val tokenStorage: EncryptedTokenStorage,
    private val baseHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
) {
    private data class CachedWorkerSession(
        val cookies: Map<String, String>,
        val expiresAtMs: Long
    ) {
        fun isValid(nowMs: Long = System.currentTimeMillis()): Boolean =
            cookies.isNotEmpty() && nowMs < expiresAtMs

        fun toCookieHeader(): String =
            cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private val sessionCache = ConcurrentHashMap<String, CachedWorkerSession>()
    private val sessionMutex = Mutex()

    suspend fun ensureSessionHeaders(
        workerId: String,
        baseUrl: String,
        isStreaming: Boolean = false,
        forceRefresh: Boolean = false
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        val cleanBase = CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(baseUrl).getOrElse {
            return@withContext Result.failure(it)
        }
        val adminKey = tokenStorage.getWorkerAdminKey(workerId)
        val sessionCookies = obtainSessionCookieHeader(
            cacheKey = workerId.ifBlank { cleanBase },
            baseUrl = cleanBase,
            adminKey = adminKey,
            forceRefresh = forceRefresh
        ).getOrElse {
            return@withContext Result.failure(it)
        }
        val nodeAuthCookie = tokenStorage.getWorkerNodeAuthCookieValue(workerId)
        val cookieHeader = combineCookieHeader(sessionCookies, nodeAuthCookie)

        val headers = linkedMapOf(
            "User-Agent" to if (isStreaming) {
                CloudflareWorkerProtocol.PLAYER_USER_AGENT
            } else {
                CloudflareWorkerProtocol.BROWSER_USER_AGENT
            },
            "Referer" to "$cleanBase/",
            "Origin" to cleanBase,
            "Accept-Encoding" to "identity"
        )
        if (cookieHeader.isNotBlank()) {
            headers["Cookie"] = cookieHeader
        }
        Result.success(headers)
    }

    suspend fun loginWorkerNode(
        workerId: String,
        baseUrl: String,
        username: String,
        password: String,
        nodeIndex: Int? = null,
        adminKey: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanBase = CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(baseUrl)
            .getOrElse { return@withContext Result.failure(it) }
        val effectiveAdmin = adminKey?.trim()?.takeIf { it.isNotBlank() }
            ?: tokenStorage.getWorkerAdminKey(workerId)
        val sessionCookies = obtainSessionCookieHeader(
            cacheKey = workerId.ifBlank { cleanBase },
            baseUrl = cleanBase,
            adminKey = effectiveAdmin,
            forceRefresh = false
        ).getOrElse { "" }

        val loginUrl = CloudflareWorkerProtocol.buildInternalApiUrl(
            baseUrl = cleanBase,
            path = "/",
            queryAction = "login",
            nodeIndex = nodeIndex,
            adminKey = effectiveAdmin
        )
        val payload = JSONObject()
            .put("user", username.trim())
            .put("pass", password)
            .toString()

        val request = Request.Builder()
            .url(loginUrl)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .header("User-Agent", CloudflareWorkerProtocol.BROWSER_USER_AGENT)
            .header("Referer", "$cleanBase/")
            .header("Origin", cleanBase)
            .header("Accept", "application/json")
            .apply {
                if (sessionCookies.isNotBlank()) {
                    header("Cookie", sessionCookies)
                }
            }
            .build()

        runCatching {
            baseHttpClient.newCall(request).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (res.code == 401) {
                    throw WorkerAuthRequiredException(
                        workerId = workerId,
                        folderPath = "/",
                        message = "Invalid Worker username or password (HTTP 401)."
                    )
                }
                if (res.code == 503) throw WorkerMaintenanceException()
                if (!res.isSuccessful) {
                    throw IllegalStateException("Worker login failed (HTTP ${res.code})")
                }
                val parsedOk = runCatching { JSONObject(body).optBoolean("ok", true) }.getOrDefault(true)
                if (!parsedOk) {
                    throw WorkerAuthRequiredException(
                        workerId = workerId,
                        folderPath = "/",
                        message = "Invalid Worker username or password."
                    )
                }
                tokenStorage.saveWorkerNodeCredentials(workerId, username, password)
                sessionCache.remove(workerId)
                Unit
            }
        }
    }

    suspend fun testConnection(
        rawUrl: String,
        rootPrefix: String,
        adminKey: String?,
        existingWorkerId: String? = null,
        nodeUsername: String? = null,
        nodePassword: String? = null,
        customStartPath: String? = null,
        isDirectBackend: Boolean = false
    ): Result<WorkerConnectionTestResult> = withContext(Dispatchers.IO) {
        val normalizedBase = CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(rawUrl)
            .getOrElse { return@withContext Result.failure(it) }
        val normalizedRoot = CloudflareWorkerProtocol.normalizeRootPrefix(rootPrefix)
        val effectiveAdmin = adminKey?.trim()?.takeIf { it.isNotBlank() }
            ?: existingWorkerId?.let { tokenStorage.getWorkerAdminKey(it) }
        val effectiveNodeAuth = buildNodeAuthToken(nodeUsername, nodePassword)
            ?: existingWorkerId?.let { tokenStorage.getWorkerNodeAuthCookieValue(it) }

        val tempCacheKey = "probe_${normalizedBase}_$normalizedRoot"
        sessionCache.remove(tempCacheKey)
        val sessionCookies = obtainSessionCookieHeader(
            cacheKey = tempCacheKey,
            baseUrl = normalizedBase,
            adminKey = effectiveAdmin,
            forceRefresh = true
        ).getOrElse {
            return@withContext Result.failure(it)
        }
        val cookieHeader = combineCookieHeader(sessionCookies, effectiveNodeAuth)

        val startSegments = CloudflareWorkerProtocol.splitSubpathSegments(customStartPath)
        val rootPath = CloudflareWorkerProtocol.buildFolderRequestPath(
            rootPrefix = normalizedRoot,
            folderNames = startSegments,
            isDirectBackend = isDirectBackend
        )

        try {
            val probeOutcome = probeMultiNodesBlocking(
                workerId = existingWorkerId ?: "",
                baseUrl = normalizedBase,
                folderPath = rootPath,
                rootPrefix = normalizedRoot,
                adminKey = effectiveAdmin,
                cookieHeader = cookieHeader,
                isDirectBackend = isDirectBackend,
                maxProbe = if (isDirectBackend) 1 else 8
            )
            if (probeOutcome.isFailure) {
                return@withContext Result.failure(probeOutcome.exceptionOrNull()!!)
            }
            val result = probeOutcome.getOrThrow()
            Result.success(
                WorkerConnectionTestResult(
                    normalizedBaseUrl = normalizedBase,
                    rootPrefix = normalizedRoot,
                    rootItemCount = result.items.size,
                    nodeIndex = result.nodeIndex,
                    discoveredNodes = result.discoveredNodes,
                    adminKeyConfigured = !effectiveAdmin.isNullOrBlank(),
                    nodeAuthConfigured = !effectiveNodeAuth.isNullOrBlank(),
                    isProtectedRoot = result.isProtected,
                    isDirectBackend = isDirectBackend
                )
            )
        } finally {
            sessionCache.remove(tempCacheKey)
        }
    }

    suspend fun discoverNodes(
        account: DriveAccount,
        maxProbe: Int = 8
    ): Result<List<Int>> = withContext(Dispatchers.IO) {
        val baseUrl = account.workerBaseUrl?.let {
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(it).getOrNull()
        } ?: return@withContext Result.failure(IllegalStateException("Worker base URL is missing."))
        if (account.workerIsDirectBackend) {
            return@withContext Result.success(listOf(0))
        }
        val adminKey = tokenStorage.getWorkerAdminKey(account.id)
        val sessionCookies = obtainSessionCookieHeader(
            cacheKey = account.id,
            baseUrl = baseUrl,
            adminKey = adminKey,
            forceRefresh = false
        ).getOrElse {
            return@withContext Result.failure(it)
        }
        val cookieHeader = combineCookieHeader(
            sessionCookies,
            tokenStorage.getWorkerNodeAuthCookieValue(account.id)
        )
        val rootPath = CloudflareWorkerProtocol.buildFolderRequestPath(
            rootPrefix = account.workerRootPrefix,
            folderNames = emptyList(),
            isDirectBackend = account.workerIsDirectBackend
        )
        probeMultiNodesBlocking(
            workerId = account.id,
            baseUrl = baseUrl,
            folderPath = rootPath,
            rootPrefix = account.workerRootPrefix,
            adminKey = adminKey,
            cookieHeader = cookieHeader,
            isDirectBackend = false,
            maxProbe = maxProbe
        ).map { it.discoveredNodes }
    }

    suspend fun listDirectory(
        account: DriveAccount,
        folderPath: String = CloudflareWorkerProtocol.buildInitialBrowsePath(account),
        nodeIndex: Int? = account.effectiveWorkerNodeIndex,
        pageToken: String? = null,
        pageIndex: Int = 0
    ): Result<WorkerDirectoryResult> = withContext(Dispatchers.IO) {
        val baseUrl = account.workerBaseUrl?.let {
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(it).getOrNull()
        } ?: return@withContext Result.failure(IllegalStateException("Worker base URL is missing or invalid."))

        val adminKey = tokenStorage.getWorkerAdminKey(account.id)
        val normalizedPath = folderPath.ifBlank {
            CloudflareWorkerProtocol.buildInitialBrowsePath(account)
        }

        val firstAttempt = executeDirectoryPost(
            workerId = account.id,
            baseUrl = baseUrl,
            folderPath = normalizedPath,
            nodeIndex = nodeIndex,
            adminKey = adminKey,
            rootPrefix = account.workerRootPrefix,
            isDirectBackend = account.workerIsDirectBackend,
            pageToken = pageToken,
            pageIndex = pageIndex,
            forceSessionRefresh = false
        )
        if (firstAttempt.isFailure && firstAttempt.exceptionOrNull() is WorkerSessionExpiredException) {
            return@withContext executeDirectoryPost(
                workerId = account.id,
                baseUrl = baseUrl,
                folderPath = normalizedPath,
                nodeIndex = nodeIndex,
                adminKey = adminKey,
                rootPrefix = account.workerRootPrefix,
                isDirectBackend = account.workerIsDirectBackend,
                pageToken = pageToken,
                pageIndex = pageIndex,
                forceSessionRefresh = true
            )
        }
        firstAttempt
    }

    suspend fun listDirectoryMerged(
        account: DriveAccount,
        folderPath: String = CloudflareWorkerProtocol.buildInitialBrowsePath(account),
        nodeIndices: List<Int>
    ): Result<WorkerDirectoryResult> = coroutineScope {
        val distinctNodes = nodeIndices.filter { it >= 0 }.distinct().sorted()
        if (distinctNodes.size <= 1) {
            return@coroutineScope listDirectory(
                account = account,
                folderPath = folderPath,
                nodeIndex = distinctNodes.firstOrNull() ?: account.effectiveWorkerNodeIndex
            )
        }

        val results = distinctNodes.map { nodeIdx ->
            async(Dispatchers.IO) {
                nodeIdx to listDirectory(
                    account = account,
                    folderPath = folderPath,
                    nodeIndex = nodeIdx
                )
            }
        }.awaitAll()

        val successes = results.mapNotNull { (idx, res) ->
            res.getOrNull()?.let { dirRes ->
                val effectiveNode = dirRes.nodeIndex ?: idx
                val tagged = dirRes.items.map { item ->
                    if (item.workerNodeIndex == null) item.copy(workerNodeIndex = effectiveNode) else item
                }
                dirRes.copy(items = tagged, nodeIndex = effectiveNode)
            }
        }

        if (successes.isEmpty()) {
            val firstErr = results.firstNotNullOfOrNull { it.second.exceptionOrNull() }
                ?: IllegalStateException("Could not load folder from any connected Worker node.")
            return@coroutineScope Result.failure(firstErr)
        }

        val seenKeys = hashSetOf<String>()
        val mergedItems = mutableListOf<DriveItem>()
        for (dir in successes) {
            for (item in dir.items) {
                val dedupeKey = "${item.id}_${item.workerNodeIndex ?: -1}"
                if (seenKeys.add(dedupeKey)) {
                    mergedItems.add(item)
                }
            }
        }
        val sortedItems = mergedItems.sortedWith(
            compareBy<DriveItem> { !it.isFolder }
                .thenBy { it.name.lowercase() }
                .thenBy { it.workerNodeIndex ?: Int.MAX_VALUE }
        )
        Result.success(
            WorkerDirectoryResult(
                items = sortedItems,
                nodeIndex = null,
                isProtected = successes.any { it.isProtected },
                nextPageToken = null,
                discoveredNodes = distinctNodes
            )
        )
    }

    suspend fun searchFiles(
        account: DriveAccount,
        query: String,
        nodeIndexOverride: Int? = account.workerSelectedNodeIndex
    ): Result<List<DriveItem>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        val baseUrl = account.workerBaseUrl?.let {
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(it).getOrNull()
        } ?: return@withContext Result.failure(IllegalStateException("Worker base URL is missing or invalid."))

        val targetNodes = when {
            nodeIndexOverride != null -> listOf(nodeIndexOverride)
            account.workerDiscoveredNodes.size > 1 && !account.workerIsDirectBackend -> account.workerDiscoveredNodes
            else -> listOfNotNull(account.effectiveWorkerNodeIndex).ifEmpty { listOf(0) }
        }

        if (targetNodes.size <= 1) {
            return@withContext executeSingleNodeSearch(
                account = account,
                baseUrl = baseUrl,
                query = trimmed,
                nodeIndex = targetNodes.firstOrNull()
            )
        }

        coroutineScope {
            val perNode = targetNodes.map { idx ->
                async(Dispatchers.IO) {
                    executeSingleNodeSearch(account, baseUrl, trimmed, idx)
                }
            }.awaitAll()

            val successes = perNode.mapNotNull { it.getOrNull() }
            if (successes.isEmpty()) {
                val err = perNode.firstNotNullOfOrNull { it.exceptionOrNull() }
                    ?: IllegalStateException("Worker search failed.")
                return@coroutineScope Result.failure(err)
            }
            val seen = hashSetOf<String>()
            val merged = mutableListOf<DriveItem>()
            for (list in successes) {
                for (item in list) {
                    val key = "${item.id}_${item.workerNodeIndex ?: -1}"
                    if (seen.add(key)) merged.add(item)
                }
            }
            Result.success(
                merged.sortedWith(compareBy<DriveItem> { !it.isFolder }.thenBy { it.name.lowercase() })
            )
        }
    }

    /**
     * Resolves a rootless Worker path or URL (e.g. `https://cloud.animetoki.com/Folder/anime.mkv`
     * or `https://cloud.animetoki.com/anime.mkv`) by traversing folders or searching across active nodes.
     */
    suspend fun resolvePathTarget(
        account: DriveAccount,
        target: ParsedWorkerTarget.PathTarget
    ): Result<DriveItem> = withContext(Dispatchers.IO) {
        val segments = target.segments.filter { it.isNotBlank() }
        val basePath = CloudflareWorkerProtocol.buildFolderRequestPath(
            rootPrefix = target.rootPrefix,
            folderNames = emptyList(),
            isDirectBackend = account.workerIsDirectBackend
        )
        if (segments.isEmpty()) {
            return@withContext Result.success(
                DriveItem(
                    id = basePath,
                    name = account.displayName.ifBlank { account.workerHostLabel },
                    mimeType = "application/vnd.google-apps.folder",
                    workerId = account.id,
                    workerBaseUrl = target.baseUrl,
                    workerPath = basePath,
                    workerNodeIndex = target.nodeIndex ?: account.workerSelectedNodeIndex,
                    canCopy = false,
                    canMove = false,
                    canRename = false,
                    canDelete = false,
                    canShare = false,
                    canAddChildren = false
                )
            )
        }

        val nodesToSearch = when {
            target.nodeIndex != null -> listOf(target.nodeIndex)
            account.workerSelectedNodeIndex != null -> listOf(account.workerSelectedNodeIndex)
            account.workerDiscoveredNodes.isNotEmpty() -> account.workerDiscoveredNodes
            else -> listOf(account.workerLastNodeIndex ?: 0)
        }

        // Try traversing folder-by-folder on candidate nodes
        for (nodeIdx in nodesToSearch) {
            var currentPath = basePath
            var matched: DriveItem? = null
            var failedTraversal = false

            for (i in segments.indices) {
                val seg = segments[i]
                val isLast = i == segments.lastIndex
                val dirRes = listDirectory(
                    account = account,
                    folderPath = currentPath,
                    nodeIndex = nodeIdx
                ).getOrNull()
                if (dirRes == null) {
                    failedTraversal = true
                    break
                }
                val exactMatch = dirRes.items.firstOrNull { item ->
                    item.name.equals(seg, ignoreCase = true) && (!isLast || !target.hasTrailingSlash || item.isFolder)
                } ?: dirRes.items.firstOrNull { it.name.equals(seg, ignoreCase = true) }

                if (exactMatch == null) {
                    failedTraversal = true
                    break
                }
                if (isLast) {
                    matched = if (exactMatch.workerNodeIndex == null) {
                        exactMatch.copy(workerNodeIndex = nodeIdx)
                    } else {
                        exactMatch
                    }
                } else {
                    if (!exactMatch.isFolder) {
                        failedTraversal = true
                        break
                    }
                    currentPath = exactMatch.workerPath
                        ?: CloudflareWorkerProtocol.appendChildFolderPath(
                            parentPath = currentPath,
                            childFolderName = exactMatch.name,
                            rootPrefix = target.rootPrefix,
                            isDirectBackend = account.workerIsDirectBackend
                        )
                }
            }
            if (!failedTraversal && matched != null) {
                return@withContext Result.success(matched)
            }
        }

        // Fallback: if single segment (e.g. /anime.mkv) or path wasn't directly at root, run searchFiles
        val leafName = segments.last()
        val searchHits = searchFiles(
            account = account,
            query = leafName,
            nodeIndexOverride = target.nodeIndex
        ).getOrElse { emptyList() }

        val bestHit = searchHits.firstOrNull { item ->
            item.name.equals(leafName, ignoreCase = true) && (!target.hasTrailingSlash || item.isFolder)
        } ?: searchHits.firstOrNull { item ->
            item.name.contains(leafName, ignoreCase = true)
        }

        if (bestHit != null) {
            Result.success(bestHit)
        } else {
            Result.failure(
                IllegalStateException("Could not find '$leafName' on ${account.workerHostLabel}.")
            )
        }
    }

    fun buildDownloadUrlForItem(
        account: DriveAccount,
        item: DriveItem,
        streamMode: Boolean,
        includeAdminIfPresent: Boolean = false
    ): String? {
        val baseUrl = account.workerBaseUrl?.let {
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(it).getOrNull()
        } ?: item.workerBaseUrl?.let {
            CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(it).getOrNull()
        } ?: return null

        val publicUrl = CloudflareWorkerProtocol.buildFileActionUrl(
            baseUrl = baseUrl,
            fileId = item.targetOrSelfId,
            fileName = item.name,
            nodeIndex = item.workerNodeIndex ?: account.effectiveWorkerNodeIndex,
            streamMode = streamMode,
            includeTimeToken = false
        )
        if (!includeAdminIfPresent) return publicUrl

        val adminKey = tokenStorage.getWorkerAdminKey(account.id)
        return if (!adminKey.isNullOrBlank()) {
            "$publicUrl&admin=${java.net.URLEncoder.encode(adminKey, "UTF-8")}"
        } else {
            publicUrl
        }
    }

    fun buildAuthorizedActionUrl(
        workerId: String,
        baseUrl: String,
        fileId: String,
        fileName: String,
        nodeIndex: Int? = null,
        streamMode: Boolean = false
    ): String {
        val publicUrl = CloudflareWorkerProtocol.buildFileActionUrl(
            baseUrl = baseUrl,
            fileId = fileId,
            fileName = fileName,
            nodeIndex = nodeIndex,
            streamMode = streamMode,
            includeTimeToken = true
        )
        val adminKey = tokenStorage.getWorkerAdminKey(workerId)
        return if (!adminKey.isNullOrBlank()) {
            "$publicUrl&admin=${java.net.URLEncoder.encode(adminKey, "UTF-8")}"
        } else {
            publicUrl
        }
    }

    fun appendAuthToDirectUrl(workerId: String, directUrl: String): String {
        val base = directUrl.trim()
        val hasTime = base.contains("&t=") || base.contains("?t=")
        val separator = if (base.contains('?')) "&" else "?"
        val withTime = if (hasTime) {
            base
        } else {
            "${base}${separator}t=${System.currentTimeMillis() / 1000L}"
        }
        val adminKey = tokenStorage.getWorkerAdminKey(workerId)
        return if (!adminKey.isNullOrBlank() && !withTime.contains("admin=")) {
            "$withTime&admin=${java.net.URLEncoder.encode(adminKey, "UTF-8")}"
        } else {
            withTime
        }
    }

    fun invalidateSession(workerId: String) {
        sessionCache.remove(workerId)
    }

    private fun executeSingleNodeSearch(
        account: DriveAccount,
        baseUrl: String,
        query: String,
        nodeIndex: Int?
    ): Result<List<DriveItem>> {
        val adminKey = tokenStorage.getWorkerAdminKey(account.id)
        val sessionCookies = obtainSessionCookieHeaderBlocking(
            cacheKey = account.id,
            baseUrl = baseUrl,
            adminKey = adminKey,
            forceRefresh = false
        ).getOrElse { "" }
        val cookieHeader = combineCookieHeader(
            sessionCookies,
            tokenStorage.getWorkerNodeAuthCookieValue(account.id)
        )

        val searchUrl = CloudflareWorkerProtocol.buildInternalApiUrl(
            baseUrl = baseUrl,
            path = "/",
            queryAction = "search",
            nodeIndex = nodeIndex,
            adminKey = adminKey,
            extraParams = mapOf("q" to query)
        )
        val jsonBody = JSONObject().put("q", query).toString()
        val request = Request.Builder()
            .url(searchUrl)
            .post(jsonBody.toRequestBody("application/json".toMediaType()))
            .header("User-Agent", CloudflareWorkerProtocol.BROWSER_USER_AGENT)
            .header("Referer", "$baseUrl/")
            .header("Origin", baseUrl)
            .header("Accept", "application/json")
            .apply {
                if (cookieHeader.isNotBlank()) header("Cookie", cookieHeader)
            }
            .build()

        return runCatching {
            baseHttpClient.newCall(request).execute().use { res ->
                if (!res.isSuccessful) {
                    if (res.code == 401) throw WorkerAuthRequiredException(account.id, "/")
                    if (res.code == 503) throw WorkerMaintenanceException()
                    throw IllegalStateException("Worker search failed (HTTP ${res.code})")
                }
                val raw = res.body?.string().orEmpty()
                val parsed = parseDirectoryJson(
                    jsonText = raw,
                    workerId = account.id,
                    baseUrl = baseUrl,
                    currentFolderPath = CloudflareWorkerProtocol.buildFolderRequestPath(
                        rootPrefix = account.workerRootPrefix,
                        folderNames = emptyList(),
                        isDirectBackend = account.workerIsDirectBackend
                    ),
                    rootPrefix = account.workerRootPrefix,
                    isDirectBackend = account.workerIsDirectBackend
                )
                val resolvedNode = parsed.nodeIndex ?: nodeIndex
                parsed.items.map { item ->
                    if (item.workerNodeIndex == null && resolvedNode != null) {
                        item.copy(workerNodeIndex = resolvedNode)
                    } else {
                        item
                    }
                }
            }
        }
    }

    private fun probeMultiNodesBlocking(
        workerId: String,
        baseUrl: String,
        folderPath: String,
        rootPrefix: String,
        adminKey: String?,
        cookieHeader: String,
        isDirectBackend: Boolean,
        maxProbe: Int
    ): Result<WorkerDirectoryResult> {
        val discovered = linkedSetOf<Int>()
        var firstSuccess: WorkerDirectoryResult? = null
        var firstError: Throwable? = null
        var node0Signature: String? = null
        var consecutiveNon200 = 0

        for (candidateNode in 0 until maxProbe.coerceAtLeast(1)) {
            val apiUrl = CloudflareWorkerProtocol.buildInternalApiUrl(
                baseUrl = baseUrl,
                path = folderPath,
                nodeIndex = if (isDirectBackend && candidateNode == 0) null else candidateNode,
                adminKey = adminKey
            )
            val request = Request.Builder()
                .url(apiUrl)
                .post("{}".toRequestBody("application/json".toMediaType()))
                .header("User-Agent", CloudflareWorkerProtocol.BROWSER_USER_AGENT)
                .header("Referer", "$baseUrl/")
                .header("Origin", baseUrl)
                .header("Accept", "application/json")
                .apply {
                    if (cookieHeader.isNotBlank()) header("Cookie", cookieHeader)
                }
                .build()

            try {
                baseHttpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    when (response.code) {
                        200 -> {
                            consecutiveNon200 = 0
                            val parsed = parseDirectoryJson(
                                jsonText = rawBody,
                                workerId = workerId,
                                baseUrl = baseUrl,
                                currentFolderPath = folderPath,
                                rootPrefix = rootPrefix,
                                isDirectBackend = isDirectBackend
                            )
                            val returnedNode = parsed.nodeIndex
                            val signature = parsed.items.take(5).joinToString("|") { it.id }

                            if (candidateNode == 0) {
                                node0Signature = signature
                                discovered.add(returnedNode ?: 0)
                                firstSuccess = parsed
                            } else {
                                // Stop probing if proxy wrapped back to node 0 or ignored ?n= (direct backend)
                                val wrappedAround = (returnedNode != null && returnedNode != candidateNode)
                                val duplicateDirectBackend = (returnedNode == null && signature == node0Signature)
                                if (wrappedAround || duplicateDirectBackend) {
                                    return@probeMultiNodesBlocking buildProbeResult(
                                        firstSuccess, firstError, discovered
                                    )
                                }
                                discovered.add(candidateNode)
                                if (firstSuccess == null) firstSuccess = parsed
                            }
                        }
                        401 -> {
                            consecutiveNon200 = 0
                            discovered.add(candidateNode)
                            if (firstError == null) {
                                firstError = WorkerAuthRequiredException(
                                    workerId = workerId,
                                    folderPath = folderPath,
                                    message = "This Worker library requires node credentials or an Admin key (HTTP 401)."
                                )
                            }
                        }
                        503 -> {
                            return Result.failure(WorkerMaintenanceException())
                        }
                        else -> {
                            consecutiveNon200++
                            if (firstError == null) {
                                firstError = IllegalStateException("Worker returned HTTP ${response.code}: ${response.message}")
                            }
                            if (candidateNode == 0 || consecutiveNon200 >= 2) {
                                return buildProbeResult(firstSuccess, firstError, discovered)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (candidateNode == 0) {
                    return Result.failure(e)
                }
                consecutiveNon200++
                if (consecutiveNon200 >= 2) break
            }
        }
        return buildProbeResult(firstSuccess, firstError, discovered)
    }

    private fun buildProbeResult(
        firstSuccess: WorkerDirectoryResult?,
        firstError: Throwable?,
        discovered: Set<Int>
    ): Result<WorkerDirectoryResult> {
        val sortedNodes = discovered.toList().sorted()
        return if (firstSuccess != null) {
            Result.success(firstSuccess.copy(discoveredNodes = sortedNodes))
        } else {
            Result.failure(firstError ?: IllegalStateException("Could not connect to Worker."))
        }
    }

    private fun executeDirectoryPost(
        workerId: String,
        baseUrl: String,
        folderPath: String,
        nodeIndex: Int?,
        adminKey: String?,
        rootPrefix: String,
        isDirectBackend: Boolean,
        pageToken: String?,
        pageIndex: Int,
        forceSessionRefresh: Boolean
    ): Result<WorkerDirectoryResult> {
        val sessionCookies = obtainSessionCookieHeaderBlocking(
            cacheKey = workerId,
            baseUrl = baseUrl,
            adminKey = adminKey,
            forceRefresh = forceSessionRefresh
        ).getOrElse {
            return Result.failure(it)
        }
        val cookieHeader = combineCookieHeader(
            sessionCookies,
            tokenStorage.getWorkerNodeAuthCookieValue(workerId)
        )

        val apiUrl = CloudflareWorkerProtocol.buildInternalApiUrl(
            baseUrl = baseUrl,
            path = folderPath,
            nodeIndex = nodeIndex,
            adminKey = adminKey
        )
        val payloadJson = JSONObject().apply {
            if (!pageToken.isNullOrBlank()) put("page_token", pageToken)
            put("page_index", pageIndex)
        }.toString()

        val request = Request.Builder()
            .url(apiUrl)
            .post(payloadJson.toRequestBody("application/json".toMediaType()))
            .header("User-Agent", CloudflareWorkerProtocol.BROWSER_USER_AGENT)
            .header("Referer", "$baseUrl/")
            .header("Origin", baseUrl)
            .header("Accept", "application/json")
            .apply {
                if (cookieHeader.isNotBlank()) {
                    header("Cookie", cookieHeader)
                }
            }
            .build()

        return try {
            baseHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                when (response.code) {
                    200 -> Result.success(
                        parseDirectoryJson(
                            jsonText = rawBody,
                            workerId = workerId,
                            baseUrl = baseUrl,
                            currentFolderPath = folderPath,
                            rootPrefix = rootPrefix,
                            isDirectBackend = isDirectBackend
                        )
                    )
                    401 -> Result.failure(WorkerAuthRequiredException(workerId, folderPath))
                    403 -> {
                        sessionCache.remove(workerId)
                        if (rawBody.contains("Session Expired", ignoreCase = true)) {
                            Result.failure(WorkerSessionExpiredException())
                        } else {
                            Result.failure(
                                IllegalStateException("Worker denied access (HTTP 403). Check Admin key or domain settings.")
                            )
                        }
                    }
                    503 -> Result.failure(WorkerMaintenanceException())
                    else -> Result.failure(
                        IllegalStateException("Worker error HTTP ${response.code}: ${response.message}")
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(IllegalStateException("Cannot reach Worker: ${e.localizedMessage ?: "Network error"}", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun obtainSessionCookieHeader(
        cacheKey: String,
        baseUrl: String,
        adminKey: String?,
        forceRefresh: Boolean
    ): Result<String> = sessionMutex.withLock {
        obtainSessionCookieHeaderBlocking(cacheKey, baseUrl, adminKey, forceRefresh)
    }

    private fun obtainSessionCookieHeaderBlocking(
        cacheKey: String,
        baseUrl: String,
        adminKey: String?,
        forceRefresh: Boolean
    ): Result<String> {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = sessionCache[cacheKey]
            if (cached != null && cached.isValid(now)) {
                return Result.success(cached.toCookieHeader())
            }
        }

        val bootstrapUrl = CloudflareWorkerProtocol.buildSessionBootstrapUrl(
            baseUrl = baseUrl,
            adminKey = adminKey,
            nowEpochSeconds = now / 1000L
        )
        val request = Request.Builder()
            .url(bootstrapUrl)
            .get()
            .header("User-Agent", CloudflareWorkerProtocol.BROWSER_USER_AGENT)
            .header("Referer", "$baseUrl/")
            .header("Sec-Fetch-Site", "same-site")
            .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            .build()

        return try {
            baseHttpClient.newCall(request).execute().use { response ->
                if (response.code == 503) {
                    return Result.failure(WorkerMaintenanceException())
                }
                if (response.code >= 400 && response.code != 401) {
                    return Result.failure(
                        IllegalStateException("Worker handshake failed (HTTP ${response.code})")
                    )
                }
                val parsedCookies = mutableMapOf<String, String>()
                response.headers("Set-Cookie").forEach { setCookie ->
                    val nameValue = setCookie.substringBefore(';').trim()
                    val eqIdx = nameValue.indexOf('=')
                    if (eqIdx > 0) {
                        val name = nameValue.substring(0, eqIdx).trim()
                        val value = nameValue.substring(eqIdx + 1).trim()
                        if (name.isNotBlank() && value.isNotBlank()) {
                            parsedCookies[name] = value
                        }
                    }
                }
                if (parsedCookies.isNotEmpty()) {
                    // Cache slightly under Worker's 7200s TTL (105 minutes)
                    val ttlMs = 105L * 60L * 1000L
                    sessionCache[cacheKey] = CachedWorkerSession(
                        cookies = parsedCookies,
                        expiresAtMs = now + ttlMs
                    )
                }
                Result.success(
                    parsedCookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Could not connect to Worker ($baseUrl): ${e.localizedMessage ?: "Network error"}", e)
            )
        }
    }

    internal fun parseDirectoryJson(
        jsonText: String,
        workerId: String,
        baseUrl: String,
        currentFolderPath: String,
        rootPrefix: String = CloudflareWorkerProtocol.DEFAULT_ROOT_PREFIX,
        isDirectBackend: Boolean = false
    ): WorkerDirectoryResult {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("{")) {
            throw IllegalStateException("Unexpected non-JSON response from Cloudflare Worker.")
        }
        val root = JSONObject(trimmed)
        if (root.optString("error") == "auth_required") {
            throw WorkerAuthRequiredException(workerId, currentFolderPath)
        }
        if (root.optString("error").isNotBlank() && !root.has("files")) {
            throw IllegalStateException(root.optString("error"))
        }

        val nodeIndex = if (root.has("node_index") && !root.isNull("node_index")) {
            root.optInt("node_index", -1).takeIf { it >= 0 }
        } else {
            null
        }
        val isProtected = root.optBoolean("is_protected", false)
        val nextPageToken = root.optString("nextPageToken", "").trim().ifBlank { null }
        val filesArray = root.optJSONArray("files")
        val items = mutableListOf<DriveItem>()
        val effectiveRoot = CloudflareWorkerProtocol.extractRootPrefixFromPath(currentFolderPath) ?: rootPrefix

        if (filesArray != null) {
            for (i in 0 until filesArray.length()) {
                val obj = filesArray.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim().ifBlank { "Unnamed Item" }
                if (id.isBlank()) continue

                val rawMime = obj.optString("mimeType").trim()
                val isFolder = rawMime == "application/vnd.google-apps.folder"
                val resolvedMime = when {
                    rawMime.isNotBlank() -> rawMime
                    else -> URLConnection.guessContentTypeFromName(name) ?: "application/octet-stream"
                }

                val sizeBytes = obj.optString("size", "").trim().toLongOrNull()
                    ?: obj.optLong("size", 0L).coerceAtLeast(0L)
                val modified = obj.optString("modifiedTime", "").trim().ifBlank { null }

                val itemPath = if (isFolder) {
                    CloudflareWorkerProtocol.appendChildFolderPath(
                        parentPath = currentFolderPath,
                        childFolderName = name,
                        rootPrefix = effectiveRoot,
                        isDirectBackend = isDirectBackend
                    )
                } else {
                    currentFolderPath
                }

                val shareableUrl = if (isFolder) {
                    CloudflareWorkerProtocol.buildShareableFolderUrlFromPath(
                        baseUrl = baseUrl,
                        folderPath = itemPath,
                        includeTimeToken = false
                    )
                } else {
                    CloudflareWorkerProtocol.buildFileActionUrl(
                        baseUrl = baseUrl,
                        fileId = id,
                        fileName = name,
                        nodeIndex = nodeIndex,
                        streamMode = false,
                        includeTimeToken = false
                    )
                }

                items.add(
                    DriveItem(
                        id = id,
                        name = name,
                        mimeType = resolvedMime,
                        size = sizeBytes,
                        modifiedTime = modified,
                        createdTime = obj.optString("createdTime", "").trim().ifBlank { null },
                        thumbnailLink = obj.optString("thumbnailLink", "").trim().ifBlank { null },
                        webViewLink = shareableUrl,
                        webContentLink = if (isFolder) null else shareableUrl,
                        parentId = currentFolderPath,
                        canCopy = false,
                        canDownload = !isFolder,
                        canMove = false,
                        canRename = false,
                        canDelete = false,
                        canShare = false,
                        canAddChildren = false,
                        workerId = workerId,
                        workerPath = itemPath,
                        workerNodeIndex = nodeIndex,
                        workerBaseUrl = baseUrl
                    )
                )
            }
        }

        return WorkerDirectoryResult(
            items = items,
            nodeIndex = nodeIndex,
            isProtected = isProtected,
            nextPageToken = nextPageToken
        )
    }

    private fun buildNodeAuthToken(username: String?, password: String?): String? {
        val user = username?.trim().orEmpty()
        val pass = password.orEmpty()
        if (user.isBlank() && pass.isBlank()) return null
        return Base64.getEncoder().encodeToString("$user:$pass".toByteArray(Charsets.UTF_8))
    }

    private fun combineCookieHeader(sessionCookies: String, nodeAuthCookieValue: String?): String {
        val parts = mutableListOf<String>()
        if (sessionCookies.isNotBlank()) {
            parts.add(sessionCookies)
        }
        if (!nodeAuthCookieValue.isNullOrBlank() && !sessionCookies.contains("at_node_auth=")) {
            parts.add("at_node_auth=$nodeAuthCookieValue")
        }
        return parts.joinToString("; ")
    }
}

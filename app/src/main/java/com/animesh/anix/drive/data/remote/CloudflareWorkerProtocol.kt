package com.animesh.anix.drive.data.remote

import com.animesh.anix.drive.domain.model.DriveAccount
import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64
import java.util.Locale

sealed class ParsedWorkerTarget {
    abstract val account: DriveAccount?
    abstract val baseUrl: String
    abstract val nodeIndex: Int?

    data class DirectFileAction(
        override val account: DriveAccount?,
        override val baseUrl: String,
        val fileId: String,
        val fileName: String,
        override val nodeIndex: Int?,
        val isStreamMode: Boolean
    ) : ParsedWorkerTarget()

    data class PathTarget(
        override val account: DriveAccount?,
        override val baseUrl: String,
        val rootPrefix: String,
        val segments: List<String>,
        val hasTrailingSlash: Boolean,
        override val nodeIndex: Int?
    ) : ParsedWorkerTarget()
}

object CloudflareWorkerProtocol {

    const val DEFAULT_ROOT_PREFIX = "/0:"
    const val ALT_ROOT_PREFIX = "/1:"

    private val ROOT_PREFIX_REGEX = Regex("""^/?(\d+):?$""")
    private val PATH_ROOT_PREFIX_REGEX = Regex("""^/(\d+):(?:/(.*))?$""")

    // Clean non-blocked User-Agents derived directly from AnimeToki Cloud v3.0 Worker script
    // Avoids all BLOCKED_AGENTS ('curl', 'java', 'http-client', etc.) and in-app browser blockers ('telegram', 'facebook', 'instagram').
    const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    // Explicitly matches 'exoplayer' in Worker Download Protection allowedApps without hitting blocked tokens.
    const val PLAYER_USER_AGENT = "ExoPlayer/2.19.1 (Linux; Android 14) AniXDrive"

    fun validateAndNormalizeBaseUrl(rawUrl: String): Result<String> = runCatching {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty()) { "Enter your Cloudflare Worker URL." }

        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val uri = URI(candidate)
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        require(scheme == "https") { "Worker URL must use https://" }
        require(uri.userInfo.isNullOrBlank()) { "Do not include credentials inside the Worker URL." }
        require(uri.rawQuery.isNullOrBlank() && uri.rawFragment.isNullOrBlank()) {
            "Enter the Worker domain only without query parameters."
        }

        val host = uri.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        require(host.isNotBlank() && host.contains('.')) { "Enter a valid Cloudflare Worker domain." }
        require(!isRestrictedHost(host)) { "Private or local network hosts are not allowed." }

        val port = uri.port
        require(port == -1 || port == 443) { "Only standard HTTPS port (443) is supported." }

        "https://$host"
    }

    internal fun isRestrictedHost(host: String): Boolean {
        val lower = host.lowercase(Locale.ROOT).trim('[', ']')
        if (lower == "localhost" ||
            lower.endsWith(".local") ||
            lower.endsWith(".internal") ||
            lower == "0.0.0.0" ||
            lower == "::1"
        ) {
            return true
        }
        val ipv4Regex = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
        val match = ipv4Regex.matchEntire(lower)
        if (match != null) {
            val octets = match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size != 4 || octets.any { it !in 0..255 }) return true
            val (a, b, _, _) = octets
            if (a == 10 || a == 127 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 172 && b in 16..31) return true
            if (a == 192 && b == 168) return true
            if (a == 100 && b in 64..127) return true
        }
        if (lower.contains(':')) {
            val addr = runCatching { InetAddress.getByName(lower) }.getOrNull()
            if (addr != null && (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress)) {
                return true
            }
        }
        return false
    }

    /**
     * Normalizes drive root prefixes beyond /0: and /1: (e.g., 0:, /2:, 3 -> /2:, /3:).
     */
    fun normalizeRootPrefix(prefix: String?): String {
        val clean = prefix?.trim()?.trimEnd('/').orEmpty()
        if (clean.isBlank()) return DEFAULT_ROOT_PREFIX
        val match = ROOT_PREFIX_REGEX.matchEntire(clean) ?: return DEFAULT_ROOT_PREFIX
        val index = match.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
        return "/$index:"
    }

    fun extractRootPrefixFromPath(path: String?): String? {
        val clean = path?.trim().orEmpty()
        val match = PATH_ROOT_PREFIX_REGEX.matchEntire(clean) ?: return null
        val index = match.groupValues[1].toIntOrNull() ?: return null
        return "/$index:"
    }

    fun normalizeCustomStartPath(rawPath: String?): String? {
        val trimmed = rawPath?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == "/") return null

        val pathPart = if (trimmed.contains("://")) {
            runCatching { URI(trimmed).rawPath }.getOrNull().orEmpty()
        } else {
            trimmed.substringBefore('?').substringBefore('#')
        }

        val rootMatch = PATH_ROOT_PREFIX_REGEX.matchEntire(
            if (pathPart.startsWith('/')) pathPart else "/$pathPart"
        )
        val withoutRoot = if (rootMatch != null) rootMatch.groupValues[2] else pathPart

        val segments = withoutRoot.split('/')
            .mapNotNull { seg ->
                val cleanSeg = seg.trim()
                if (cleanSeg.isBlank()) null else decodeUrlSegmentOrNull(cleanSeg) ?: cleanSeg
            }
        if (segments.isEmpty()) return null
        return "/" + segments.joinToString("/") + "/"
    }

    fun splitSubpathSegments(rawSubpath: String?): List<String> {
        val normalized = normalizeCustomStartPath(rawSubpath) ?: return emptyList()
        return normalized.trim('/').split('/').filter { it.isNotBlank() }
    }

    fun encodeUtf8Base64(text: String): String {
        return Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
    }

    fun decodeUtf8Base64(encoded: String): String? {
        return runCatching {
            val clean = encoded.trim()
            if (clean.isEmpty() || clean.length % 4 == 1) return null
            val bytes = Base64.getDecoder().decode(clean)
            String(bytes, Charsets.UTF_8)
        }.getOrNull()
    }

    /**
     * Builds the Worker folder request path.
     * - Root uses `/0:/`, `/1:/`, `/2:/`, ... so POST hits directory API directly.
     * - On frontend proxy with `/0:`, subfolders use UTF-8 Base64 segments (`/b64(f1)/b64(f2)/`),
     *   matching AnimeToki v3.0. Falls back to `/0:/urlEncoded/` if any segment's Base64 contains `/`.
     * - On direct backend or `/1:`, `/2:`, ..., subfolders use `/<N>:/urlEncodedFolder/`.
     */
    fun buildFolderRequestPath(
        rootPrefix: String,
        folderNames: List<String>,
        isDirectBackend: Boolean = false
    ): String {
        val normalizedRoot = normalizeRootPrefix(rootPrefix)
        if (folderNames.isEmpty()) {
            return "$normalizedRoot/"
        }
        if (!isDirectBackend && normalizedRoot == DEFAULT_ROOT_PREFIX) {
            val encodedSegments = folderNames.map { encodeUtf8Base64(it) }
            if (encodedSegments.none { it.contains('/') }) {
                return "/" + encodedSegments.joinToString("/") + "/"
            }
        }
        val escaped = folderNames.joinToString("/") { segment ->
            encodePathSegment(segment)
        }
        return "$normalizedRoot/$escaped/"
    }

    fun buildInitialBrowsePath(account: DriveAccount): String {
        val root = normalizeRootPrefix(account.workerRootPrefix)
        val startSegments = splitSubpathSegments(account.workerCustomStartPath)
        return buildFolderRequestPath(
            rootPrefix = root,
            folderNames = startSegments,
            isDirectBackend = account.workerIsDirectBackend
        )
    }

    fun appendChildFolderPath(
        parentPath: String,
        childFolderName: String,
        rootPrefix: String = DEFAULT_ROOT_PREFIX,
        isDirectBackend: Boolean = false
    ): String {
        val normalizedRoot = normalizeRootPrefix(rootPrefix)
        val trimmedParent = parentPath.trim().ifBlank { "$normalizedRoot/" }
        val explicitRoot = extractRootPrefixFromPath(trimmedParent)
        val effectiveRoot = explicitRoot ?: normalizedRoot

        val isRoot = trimmedParent == "/" ||
            trimmedParent == "$effectiveRoot/" ||
            trimmedParent == effectiveRoot

        if (isRoot) {
            return buildFolderRequestPath(
                rootPrefix = effectiveRoot,
                folderNames = listOf(childFolderName),
                isDirectBackend = isDirectBackend
            )
        }

        val base64Child = encodeUtf8Base64(childFolderName)
        if (!isDirectBackend &&
            explicitRoot == null &&
            effectiveRoot == DEFAULT_ROOT_PREFIX &&
            !base64Child.contains('/')
        ) {
            val base = if (trimmedParent.endsWith('/')) trimmedParent else "$trimmedParent/"
            return "$base$base64Child/"
        }

        val escapedChild = encodePathSegment(childFolderName)
        val base = if (trimmedParent.endsWith('/')) trimmedParent else "$trimmedParent/"
        return "$base$escapedChild/"
    }

    /**
     * Generates a public, credential-free Worker folder URL (never appends admin passcodes).
     */
    fun buildShareableFolderUrl(
        baseUrl: String,
        rootPrefix: String,
        folderNames: List<String>,
        includeTimeToken: Boolean = false,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
        isDirectBackend: Boolean = false
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val path = if (folderNames.isEmpty()) {
            "/"
        } else {
            buildFolderRequestPath(rootPrefix, folderNames, isDirectBackend = isDirectBackend)
        }
        return if (includeTimeToken) {
            "$cleanBase$path?t=$nowEpochSeconds"
        } else {
            "$cleanBase$path"
        }
    }

    fun buildShareableFolderUrlFromPath(
        baseUrl: String,
        folderPath: String,
        includeTimeToken: Boolean = false,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val normalizedPath = when {
            folderPath.isBlank() || folderPath == "$DEFAULT_ROOT_PREFIX/" || folderPath == DEFAULT_ROOT_PREFIX -> "/"
            folderPath.startsWith('/') -> folderPath
            else -> "/$folderPath"
        }
        return if (includeTimeToken) {
            "$cleanBase$normalizedPath?t=$nowEpochSeconds"
        } else {
            "$cleanBase$normalizedPath"
        }
    }

    /**
     * Builds clean rootless Worker URL without `/0:`, e.g.:
     * `https://cloud.animetoki.com/Anime/Show/anime.mkv`
     */
    fun buildRootlessPathUrl(
        baseUrl: String,
        folderSegments: List<String>,
        fileName: String? = null,
        nodeIndex: Int? = null,
        includeTimeToken: Boolean = false,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanFolders = folderSegments.filter { it.isNotBlank() }.map { encodePathSegment(it) }
        val encodedFile = fileName?.trim()?.takeIf { it.isNotBlank() }?.let { encodePathSegment(it) }
        val pathBuilder = StringBuilder("/")
        if (cleanFolders.isNotEmpty()) {
            pathBuilder.append(cleanFolders.joinToString("/"))
            pathBuilder.append("/")
        }
        if (encodedFile != null) {
            pathBuilder.append(encodedFile)
        }
        val params = mutableListOf<String>()
        if (nodeIndex != null && nodeIndex >= 0) {
            params.add("n=$nodeIndex")
        }
        if (includeTimeToken) {
            params.add("t=$nowEpochSeconds")
        }
        val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        return "$cleanBase$pathBuilder$query"
    }

    /**
     * Extracts readable folder names from a Worker folderPath (handles Base64 segments, /N: prefixes, and %20).
     */
    fun extractReadableFolderSegments(folderPath: String?): List<String> {
        val clean = folderPath?.trim().orEmpty()
        if (clean.isBlank() || clean == "/") return emptyList()
        val match = PATH_ROOT_PREFIX_REGEX.matchEntire(clean)
        val body = if (match != null) match.groupValues[2] else clean.trimStart('/')
        val rawSegments = body.trim('/').split('/').filter { it.isNotBlank() }
        val usedDirectPath = match != null
        return rawSegments.mapNotNull { seg ->
            if (!usedDirectPath) {
                val decodedB64 = decodeUtf8Base64(seg)
                if (decodedB64 != null && decodedB64.isNotBlank() && encodeUtf8Base64(decodedB64) == seg) {
                    return@mapNotNull decodedB64
                }
            }
            decodeUrlSegmentOrNull(seg)?.takeIf { it.isNotBlank() } ?: seg
        }
    }

    /**
     * Builds direct AnimeToki Cloud v3.0 `?a=download` link for streaming (`&mode=stream`) or download.
     * Never includes `admin` secrets or node passwords so generated links are safe to copy or share.
     */
    fun buildFileActionUrl(
        baseUrl: String,
        fileId: String,
        fileName: String,
        nodeIndex: Int? = null,
        streamMode: Boolean = false,
        includeTimeToken: Boolean = false,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val b64Name = encodeUtf8Base64(fileName.ifBlank { "file" })
        val params = mutableListOf(
            "a=download",
            "id=${encodeQueryValue(fileId)}",
            "name=${encodeQueryValue(b64Name)}"
        )
        if (nodeIndex != null && nodeIndex >= 0) {
            params.add("n=$nodeIndex")
        }
        if (streamMode) {
            params.add("mode=stream")
        }
        if (includeTimeToken) {
            params.add("t=$nowEpochSeconds")
        }
        return "$cleanBase/?${params.joinToString("&")}"
    }

    /**
     * Builds internal OkHttp URL (optionally attaching `&admin=` for protected folders / maintenance bypass).
     */
    fun buildInternalApiUrl(
        baseUrl: String,
        path: String,
        queryAction: String? = null,
        nodeIndex: Int? = null,
        adminKey: String? = null,
        extraParams: Map<String, String> = emptyMap()
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val normalizedPath = if (path.startsWith('/')) path else "/$path"
        val params = mutableListOf<String>()
        if (!queryAction.isNullOrBlank()) {
            params.add("a=${encodeQueryValue(queryAction)}")
        }
        if (nodeIndex != null && nodeIndex >= 0) {
            params.add("n=$nodeIndex")
        }
        extraParams.forEach { (k, v) ->
            params.add("${encodeQueryValue(k)}=${encodeQueryValue(v)}")
        }
        if (!adminKey.isNullOrBlank()) {
            params.add("admin=${encodeQueryValue(adminKey.trim())}")
        }
        return if (params.isEmpty()) {
            "$cleanBase$normalizedPath"
        } else {
            "$cleanBase$normalizedPath?${params.joinToString("&")}"
        }
    }

    fun buildSessionBootstrapUrl(
        baseUrl: String,
        adminKey: String? = null,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val params = mutableListOf(
            "pass=1",
            "t=$nowEpochSeconds"
        )
        if (!adminKey.isNullOrBlank()) {
            params.add("admin=${encodeQueryValue(adminKey.trim())}")
        }
        return "$cleanBase/?${params.joinToString("&")}"
    }

    /**
     * Parses a Worker URL (e.g. `https://cloud.animetoki.com/anime.mkv` or `?a=download&id=...`)
     * or a rootless relative path (`/Folder/anime.mkv`) against configured Worker domains.
     */
    fun parseWorkerUrlOrPath(
        rawInput: String,
        workerDomains: List<DriveAccount>,
        activeWorker: DriveAccount? = null
    ): ParsedWorkerTarget? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val isRelativePath = trimmed.startsWith("/") && !trimmed.startsWith("//")
        val uri = if (isRelativePath) {
            val hostBase = activeWorker?.workerBaseUrl?.takeIf { it.isNotBlank() } ?: return null
            runCatching { URI(hostBase.trimEnd('/') + trimmed) }.getOrNull() ?: return null
        } else {
            val candidate = if (trimmed.contains("://")) trimmed else {
                val firstPart = trimmed.substringBefore('/').substringBefore('?')
                if (firstPart.contains('.') && workerDomains.any { it.workerBaseUrl?.removePrefix("https://").equals(firstPart, ignoreCase = true) }) {
                    "https://$trimmed"
                } else {
                    return null
                }
            }
            runCatching { URI(candidate) }.getOrNull() ?: return null
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        if (scheme != "https" || host.isBlank() || isRestrictedHost(host)) return null

        val matchedDomain = workerDomains.firstOrNull { account ->
            val accHost = account.workerBaseUrl?.let { runCatching { URI(it).host }.getOrNull() }
            accHost != null && accHost.equals(host, ignoreCase = true)
        }
        // Only treat URL as Worker target if it matches a configured Worker domain OR explicitly carries Worker query action
        val queryMap = parseQueryParams(uri.rawQuery)
        val action = queryMap["a"]
        val nodeIndex = queryMap["n"]?.toIntOrNull()?.takeIf { it >= 0 }

        if (matchedDomain == null && action != "download") {
            return null
        }

        val baseUrl = "https://$host"
        if (action == "download") {
            val fileId = queryMap["id"]?.takeIf { it.isNotBlank() } ?: return null
            val rawName = queryMap["name"].orEmpty()
            val decodedName = decodeUtf8Base64(rawName)?.takeIf { it.isNotBlank() }
                ?: decodeUrlSegmentOrNull(rawName)?.takeIf { it.isNotBlank() }
                ?: "Worker File"
            return ParsedWorkerTarget.DirectFileAction(
                account = matchedDomain,
                baseUrl = baseUrl,
                fileId = fileId,
                fileName = decodedName,
                nodeIndex = nodeIndex,
                isStreamMode = queryMap["mode"].equals("stream", ignoreCase = true)
            )
        }

        val rawPath = uri.rawPath.orEmpty().ifBlank { "/" }
        val hasTrailingSlash = rawPath.endsWith("/")
        val rootMatch = PATH_ROOT_PREFIX_REGEX.matchEntire(rawPath)
        val rootPrefix = if (rootMatch != null) {
            "/${rootMatch.groupValues[1]}:"
        } else {
            matchedDomain?.workerRootPrefix ?: DEFAULT_ROOT_PREFIX
        }
        val body = if (rootMatch != null) rootMatch.groupValues[2] else rawPath.trimStart('/')
        val segments = body.split('/')
            .filter { it.isNotBlank() }
            .map { seg ->
                if (rootMatch == null) {
                    val b64 = decodeUtf8Base64(seg)
                    if (b64 != null && b64.isNotBlank() && encodeUtf8Base64(b64) == seg) {
                        return@map b64
                    }
                }
                decodeUrlSegmentOrNull(seg) ?: seg
            }

        return ParsedWorkerTarget.PathTarget(
            account = matchedDomain,
            baseUrl = baseUrl,
            rootPrefix = normalizeRootPrefix(rootPrefix),
            segments = segments,
            hasTrailingSlash = hasTrailingSlash,
            nodeIndex = nodeIndex
        )
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val map = linkedMapOf<String, String>()
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = decodeUrlSegmentOrNull(key) ?: key
            val decodedVal = decodeUrlSegmentOrNull(value) ?: value
            if (decodedKey.isNotBlank()) {
                map[decodedKey] = decodedVal
            }
        }
        return map
    }

    private fun decodeUrlSegmentOrNull(segment: String): String? = runCatching {
        URLDecoder.decode(segment, "UTF-8")
    }.getOrNull()

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, "UTF-8")
}

package com.animesh.anix.drive.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.animesh.anix.drive.data.local.dao.RecentViewDao
import com.animesh.anix.drive.data.local.entity.RecentSourceKind
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.player.VideoLaunchOrigin
import com.animesh.anix.drive.ui.player.VideoPlaylistEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest

class RecentHistoryRepository(
    private val recentViewDao: RecentViewDao,
    private val context: Context? = null
) {
    fun observeRecentViews(): Flow<List<RecentViewEntity>> = recentViewDao.observeAll()

    suspend fun getAllOnce(): List<RecentViewEntity> = withContext(Dispatchers.IO) {
        recentViewDao.getAllOnce()
    }

    suspend fun recordDriveOrWorkerItem(
        item: DriveItem,
        activeAccount: DriveAccount?
    ) = withContext(Dispatchers.IO) {
        if (item.isFolder) return@withContext
        val now = System.currentTimeMillis()
        val ext = RecentViewEntity.normalizeExtension(item.name)
        val fileCategory = item.fileType.name

        val entity = if (item.isWorkerItem || activeAccount?.isCloudflareWorker == true) {
            val workerId = item.workerId ?: activeAccount?.id
            val baseUrl = item.workerBaseUrl ?: activeAccount?.workerBaseUrl
            val nodeIndex = item.workerNodeIndex ?: activeAccount?.effectiveWorkerNodeIndex
            val hostLabel = extractHost(baseUrl)
                ?: activeAccount?.workerHostLabel?.takeIf { it.isNotBlank() }
                ?: activeAccount?.displayName?.takeIf { it.isNotBlank() }
                ?: "Worker"
            RecentViewEntity(
                entryKey = RecentViewEntity.buildWorkerKey(workerId, baseUrl, nodeIndex, item.id),
                sourceKind = RecentSourceKind.WORKER_NODE.name,
                fileName = item.name,
                mimeType = item.effectiveMimeType,
                fileExtension = ext,
                fileCategory = fileCategory,
                sizeBytes = item.size,
                lastViewedAtMs = now,
                driveFileId = item.id,
                driveAccountId = workerId,
                driveAccountEmail = hostLabel,
                driveAccountDisplayName = activeAccount?.displayName,
                workerId = workerId,
                workerLabel = hostLabel,
                workerBaseUrl = baseUrl,
                workerNodeIndex = nodeIndex,
                workerPath = item.workerPath,
                shortcutTargetId = item.shortcutTargetId,
                shortcutTargetMimeType = item.shortcutTargetMimeType,
                webViewLink = item.webViewLink,
                thumbnailLink = item.thumbnailLink,
                canDownload = item.canDownload,
                canCopy = item.canCopy
            )
        } else {
            val accountId = activeAccount?.id
            val email = activeAccount?.email ?: item.ownerEmail
            val displayName = activeAccount?.displayName ?: item.ownerDisplayName
            RecentViewEntity(
                entryKey = RecentViewEntity.buildDriveKey(accountId, item.targetOrSelfId),
                sourceKind = RecentSourceKind.GOOGLE_DRIVE.name,
                fileName = item.name,
                mimeType = item.effectiveMimeType,
                fileExtension = ext,
                fileCategory = fileCategory,
                sizeBytes = item.size,
                lastViewedAtMs = now,
                driveFileId = item.id,
                driveAccountId = accountId,
                driveAccountEmail = email,
                driveAccountDisplayName = displayName,
                shortcutTargetId = item.shortcutTargetId,
                shortcutTargetMimeType = item.shortcutTargetMimeType,
                webViewLink = item.webViewLink,
                thumbnailLink = item.thumbnailLink,
                canDownload = item.canDownload,
                canCopy = item.canCopy
            )
        }
        recentViewDao.recordView(entity)
    }

    suspend fun recordLocalFile(
        uriString: String,
        displayName: String,
        mimeType: String,
        sizeBytes: Long,
        isFromDownloads: Boolean
    ) = withContext(Dispatchers.IO) {
        if (uriString.isBlank() || displayName.isBlank()) return@withContext
        val entryKey = RecentViewEntity.buildOfflineKey(uriString)
        val appContext = context?.applicationContext
        var cachedPath: String? = null
        if (appContext != null) {
            val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull()
            if (parsedUri != null) {
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        parsedUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val existing = recentViewDao.getByKey(entryKey)
                val existingCache = existing?.fallbackCachePath
                    ?.takeIf { it.isNotBlank() && File(it).let { f -> f.exists() && f.isFile && f.length() > 0L } }
                cachedPath = existingCache ?: copyToOfflineFallbackCache(
                    context = appContext,
                    uri = parsedUri,
                    uriString = uriString,
                    displayName = displayName,
                    knownSizeBytes = sizeBytes
                )
            }
        }
        val classified = DriveItem(
            id = uriString,
            name = displayName,
            mimeType = mimeType,
            size = sizeBytes
        )
        val entity = RecentViewEntity(
            entryKey = entryKey,
            sourceKind = RecentSourceKind.OFFLINE.name,
            fileName = displayName,
            mimeType = mimeType,
            fileExtension = RecentViewEntity.normalizeExtension(displayName),
            fileCategory = classified.fileType.name,
            sizeBytes = sizeBytes,
            lastViewedAtMs = System.currentTimeMillis(),
            localUri = uriString,
            isFromDownloads = isFromDownloads,
            fallbackCachePath = cachedPath
        )
        recentViewDao.recordView(entity)
    }

    suspend fun recordVideoEntry(
        entry: VideoPlaylistEntry,
        activeAccount: DriveAccount?
    ) = withContext(Dispatchers.IO) {
        val localUri = entry.localUriString?.takeIf { it.isNotBlank() }
        if (!entry.isDriveItem && localUri != null) {
            recordLocalFile(
                uriString = localUri,
                displayName = entry.name,
                mimeType = entry.mimeType,
                sizeBytes = entry.size,
                isFromDownloads = entry.launchOrigin == VideoLaunchOrigin.DOWNLOADS
            )
        } else {
            recordDriveOrWorkerItem(
                item = entry.toDriveItem(),
                activeAccount = activeAccount
            )
        }
    }

    suspend fun touchEntryViewed(entryKey: String) = withContext(Dispatchers.IO) {
        if (entryKey.isBlank()) return@withContext
        recentViewDao.touchViewed(entryKey, System.currentTimeMillis())
    }

    suspend fun removeEntry(entryKey: String) = withContext(Dispatchers.IO) {
        val existing = recentViewDao.getByKey(entryKey)
        existing?.fallbackCachePath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        recentViewDao.deleteByKey(entryKey)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        context?.applicationContext?.let { appContext ->
            runCatching {
                cacheDir(appContext).listFiles()?.forEach { it.delete() }
            }
        }
        recentViewDao.deleteAll()
    }

    private fun copyToOfflineFallbackCache(
        context: Context,
        uri: Uri,
        uriString: String,
        displayName: String,
        knownSizeBytes: Long
    ): String? {
        if (knownSizeBytes > MAX_OFFLINE_CACHE_BYTES) return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "content" && uri.authority == "${context.packageName}.fileprovider") {
            // Skip copying if this URI is already inside our own FileProvider history cache
            if (uri.path?.contains(CACHE_DIR_NAME) == true) {
                return null
            }
        }
        val dir = cacheDir(context).apply { mkdirs() }
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(64).ifBlank { "file" }
        val targetFile = File(dir, "${shortHash(uriString)}_$safeName")
        val tmpFile = File(dir, "${targetFile.name}.tmp")
        return runCatching {
            val input = when (scheme) {
                "file" -> {
                    val src = uri.path?.let { File(it) }
                    if (src != null && src.isFile && src.canRead()) FileInputStream(src) else null
                }
                "content" -> context.contentResolver.openInputStream(uri)
                else -> null
            } ?: return@runCatching null

            var totalCopied = 0L
            input.use { stream ->
                FileOutputStream(tmpFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalCopied += read
                        if (totalCopied > MAX_OFFLINE_CACHE_BYTES) {
                            tmpFile.delete()
                            return@runCatching null
                        }
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            if (totalCopied <= 0L) {
                tmpFile.delete()
                return@runCatching null
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            pruneOldCacheFilesIfNeeded(dir)
            targetFile.absolutePath
        }.getOrElse {
            runCatching { tmpFile.delete() }
            null
        }
    }

    private fun pruneOldCacheFilesIfNeeded(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_TOTAL_CACHE_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { f ->
            if (total <= MAX_TOTAL_CACHE_BYTES) return
            val len = f.length()
            if (f.delete()) {
                total -= len
            }
        }
    }

    private fun extractHost(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        return runCatching { URI(rawUrl).host }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun shortHash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val CACHE_DIR_NAME = "history_offline_cache"
        private const val MAX_OFFLINE_CACHE_BYTES = 64L * 1024L * 1024L
        private const val MAX_TOTAL_CACHE_BYTES = 256L * 1024L * 1024L

        private fun cacheDir(context: Context): File = File(context.filesDir, CACHE_DIR_NAME)

        fun resolveOpenableLocalSource(
            context: Context,
            entry: RecentViewEntity
        ): Pair<Uri, Boolean>? {
            val rawUri = entry.localUri?.takeIf { it.isNotBlank() }
            if (rawUri != null) {
                val uri = runCatching { Uri.parse(rawUri) }.getOrNull()
                if (uri != null && isUriReadable(context, uri)) {
                    return uri to entry.isFromDownloads
                }
            }
            val fallbackPath = entry.fallbackCachePath?.takeIf { it.isNotBlank() }
            if (fallbackPath != null) {
                val file = File(fallbackPath)
                if (file.exists() && file.isFile && file.length() > 0L) {
                    val providerUri = runCatching {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    }.getOrNull()
                    if (providerUri != null) {
                        return providerUri to entry.isFromDownloads
                    }
                }
            }
            return null
        }

        private fun isUriReadable(context: Context, uri: Uri): Boolean {
            return when (uri.scheme?.lowercase()) {
                "file" -> {
                    val path = uri.path ?: return false
                    File(path).let { it.exists() && it.isFile && it.canRead() }
                }
                "content" -> runCatching {
                    context.contentResolver.openInputStream(uri)?.use { true } ?: false
                }.getOrDefault(false)
                else -> false
            }
        }
    }
}

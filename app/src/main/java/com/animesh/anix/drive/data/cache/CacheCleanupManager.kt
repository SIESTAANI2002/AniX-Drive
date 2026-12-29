package com.animesh.anix.drive.data.cache

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

data class CacheCleanupReport(
    val deletedFiles: Int,
    val freedBytes: Long
)

object CacheCleanupManager {
    const val CACHE_MAX_AGE_MILLIS: Long = 24L * 60L * 60L * 1000L // 24 hours
    private const val PREFS_NAME = "cache_cleanup_prefs"
    private const val KEY_LAST_CLEANUP_AT = "last_cleanup_at"
    private const val MIN_SWEEP_INTERVAL_MILLIS: Long = 30L * 60L * 1000L

    private val TEMP_CACHE_SUBDIRS = listOf(
        "viewer_cache",
        "image_cache"
    )

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun cleanExpiredCachesAsync(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        cleanupScope.launch {
            if (!force && !shouldRunSweep(appContext)) return@launch
            cleanExpiredCaches(appContext)
            markSweepCompleted(appContext)
        }
    }

    fun cleanExpiredCaches(
        context: Context,
        maxAgeMillis: Long = CACHE_MAX_AGE_MILLIS,
        nowMillis: Long = System.currentTimeMillis()
    ): CacheCleanupReport {
        val cacheRoot = context.cacheDir ?: return CacheCleanupReport(0, 0L)
        var deletedFiles = 0
        var freedBytes = 0L

        TEMP_CACHE_SUBDIRS.forEach { dirName ->
            val targetDir = File(cacheRoot, dirName)
            if (targetDir.exists() && targetDir.isDirectory) {
                val report = sweepDirectory(
                    dir = targetDir,
                    isRoot = true,
                    maxAgeMillis = maxAgeMillis,
                    nowMillis = nowMillis
                )
                deletedFiles += report.deletedFiles
                freedBytes += report.freedBytes
            }
        }

        return CacheCleanupReport(deletedFiles = deletedFiles, freedBytes = freedBytes)
    }

    private fun sweepDirectory(
        dir: File,
        isRoot: Boolean,
        maxAgeMillis: Long,
        nowMillis: Long
    ): CacheCleanupReport {
        val children = dir.listFiles() ?: return CacheCleanupReport(0, 0L)
        var deletedFiles = 0
        var freedBytes = 0L

        for (child in children) {
            if (child.isDirectory) {
                val subReport = sweepDirectory(
                    dir = child,
                    isRoot = false,
                    maxAgeMillis = maxAgeMillis,
                    nowMillis = nowMillis
                )
                deletedFiles += subReport.deletedFiles
                freedBytes += subReport.freedBytes
                val remaining = child.listFiles()
                if (remaining != null && remaining.isEmpty()) {
                    child.delete()
                }
            } else if (child.isFile) {
                val ageMillis = (nowMillis - child.lastModified()).coerceAtLeast(0L)
                if (ageMillis >= maxAgeMillis) {
                    val fileSize = child.length().coerceAtLeast(0L)
                    if (child.delete()) {
                        deletedFiles++
                        freedBytes += fileSize
                    }
                }
            }
        }

        if (!isRoot) {
            val remaining = dir.listFiles()
            if (remaining != null && remaining.isEmpty()) {
                dir.delete()
            }
        }
        return CacheCleanupReport(deletedFiles = deletedFiles, freedBytes = freedBytes)
    }

    private fun shouldRunSweep(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastAt = prefs.getLong(KEY_LAST_CLEANUP_AT, 0L)
        return (System.currentTimeMillis() - lastAt) >= MIN_SWEEP_INTERVAL_MILLIS
    }

    private fun markSweepCompleted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_CLEANUP_AT, System.currentTimeMillis()).apply()
    }
}

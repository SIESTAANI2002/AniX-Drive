package com.animesh.anix.drive.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTargetStorage
import com.animesh.anix.drive.data.download.DriveApiErrorParser
import com.animesh.anix.drive.data.download.DriveDownloadMethod
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.download.UnsupportedWorkspaceExportException
import com.animesh.anix.drive.domain.model.AccountSourceType
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class DownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getString(KEY_DOWNLOAD_ID)
            ?: return@withContext Result.failure()
        val app = applicationContext as AniXDriveApp
        val container = app.container
        val dao = container.database.downloadTaskDao()
        val notifications = container.notificationHelper
        val task = dao.getById(id) ?: return@withContext Result.success()
        if (task.status == DownloadStatus.PAUSED.name ||
            task.status == DownloadStatus.CANCELLED.name ||
            task.status == DownloadStatus.COMPLETED.name
        ) {
            return@withContext Result.success()
        }
        val notificationId = container.downloadManager.notificationId(id)
        var lastFailure: Throwable? = null

        try {
            dao.updateStatus(id, DownloadStatus.DOWNLOADING.name, null)
            setForeground(
                notifications.createDownloadForegroundInfo(
                    notificationId = notificationId,
                    fileName = task.fileName,
                    progress = taskProgress(task.downloadedBytes, task.totalBytes),
                    message = "Preparing download"
                )
            )

            val isWorkerTask = task.sourceType == AccountSourceType.CLOUDFLARE_WORKER.name && !task.directUrl.isNullOrBlank()
            val exportSpec = if (isWorkerTask) null else DriveWorkspaceExport.resolveExportSpec(task.mimeType)
            if (!isWorkerTask && exportSpec == null && DriveWorkspaceExport.isGoogleWorkspaceMimeType(task.mimeType)) {
                throw UnsupportedWorkspaceExportException(task.mimeType)
            }
            val method: DriveDownloadMethod = exportSpec ?: DriveDownloadMethod.Media
            val isExport = method is DriveDownloadMethod.Export

            var downloadedBytes = if (!isExport) {
                val existingSize = DownloadTargetStorage.getCurrentSize(applicationContext, task.filePath)
                if (existingSize > 0L && DownloadTargetStorage.canAppend(applicationContext, task.filePath)) {
                    existingSize
                } else {
                    0L
                }
            } else {
                0L
            }
            if (isExport) {
                DownloadTargetStorage.prepareFreshOverwrite(applicationContext, task.filePath)
            }

            val response = if (isWorkerTask) {
                val workerId = task.workerId?.takeIf { it.isNotBlank() } ?: task.accountId
                val directUrl = task.directUrl!!
                val parsedUri = URI(directUrl)
                val baseUrl = "${parsedUri.scheme}://${parsedUri.host}"
                val authorizedUrl = container.cloudflareWorkerClient.appendAuthToDirectUrl(workerId, directUrl)

                fun buildWorkerReq(headers: Map<String, String>): Request {
                    val b = Request.Builder().url(authorizedUrl)
                    headers.forEach { (k, v) -> b.header(k, v) }
                    if (downloadedBytes > 0L) {
                        b.header("Range", "bytes=$downloadedBytes-")
                    }
                    return b.build()
                }

                val firstHeaders = container.cloudflareWorkerClient
                    .ensureSessionHeaders(workerId = workerId, baseUrl = baseUrl, isStreaming = false, forceRefresh = false)
                    .getOrElse { throw it }
                val firstResponse = httpClient.newCall(buildWorkerReq(firstHeaders)).execute()
                if (firstResponse.code == 403) {
                    firstResponse.close()
                    val refreshedHeaders = container.cloudflareWorkerClient
                        .ensureSessionHeaders(workerId = workerId, baseUrl = baseUrl, isStreaming = false, forceRefresh = true)
                        .getOrElse { throw it }
                    httpClient.newCall(buildWorkerReq(refreshedHeaders)).execute()
                } else {
                    firstResponse
                }
            } else {
                val auth = container.tokenManager.getValidBearerHeader(task.accountId)
                    .getOrElse { throw it }
                val downloadUrl = DriveWorkspaceExport.buildDownloadUrl(task.driveFileId, method)
                val request = Request.Builder()
                    .url(downloadUrl)
                    .header("Authorization", auth)
                    .header("Accept-Encoding", "identity")
                if (!isExport && downloadedBytes > 0) {
                    request.header("Range", "bytes=$downloadedBytes-")
                }
                httpClient.newCall(request.build()).execute()
            }
            response.use { res ->
                if (!isExport && res.code == 416 && downloadedBytes == task.totalBytes && task.totalBytes > 0) {
                    DownloadTargetStorage.markCompleted(applicationContext, task.filePath)
                    dao.updateProgress(
                        id, downloadedBytes, task.totalBytes, 0, 0,
                        DownloadStatus.COMPLETED.name, null
                    )
                    notifications.notifyDownloadCompleted(notificationId, task.fileName)
                    return@withContext Result.success()
                }
                if (!isExport && downloadedBytes > 0 && res.code == 200) {
                    DownloadTargetStorage.prepareFreshOverwrite(applicationContext, task.filePath)
                    downloadedBytes = 0L
                } else if (res.code != 200 && res.code != 206) {
                    val errorBody = runCatching { res.body?.string() }.getOrNull()
                    throw IllegalStateException(
                        DriveApiErrorParser.formatHttpError(res.code, res.message, errorBody)
                    )
                }

                val body = res.body ?: throw IllegalStateException("Google Drive returned an empty file.")
                val contentRangeTotal = res.header("Content-Range")
                    ?.substringAfterLast('/')
                    ?.toLongOrNull()
                val totalBytes = contentRangeTotal
                    ?: res.header("Content-Length")?.toLongOrNull()?.let { it + downloadedBytes }
                    ?: if (isExport) 0L else task.totalBytes
                var lastUpdateAt = System.currentTimeMillis()
                var lastUpdateBytes = downloadedBytes
                val (rawOutput, _) = DownloadTargetStorage.openOutputStream(
                    context = applicationContext,
                    filePath = task.filePath,
                    append = !isExport && downloadedBytes > 0L
                )
                body.byteStream().use { input ->
                    rawOutput.buffered(64 * 1024).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastUpdateAt >= PROGRESS_INTERVAL_MS) {
                                val elapsed = (now - lastUpdateAt).coerceAtLeast(1L)
                                val speed = ((downloadedBytes - lastUpdateBytes) * 1000L) / elapsed
                                val eta = if (speed > 0 && totalBytes > downloadedBytes) {
                                    (totalBytes - downloadedBytes) / speed
                                } else 0L
                                dao.updateProgress(
                                    id, downloadedBytes, totalBytes, speed, eta,
                                    DownloadStatus.DOWNLOADING.name, null
                                )
                                notifications.updateDownloadProgress(
                                    notificationId, task.fileName,
                                    downloadStatusText(downloadedBytes, totalBytes, speed, eta),
                                    taskProgress(downloadedBytes, totalBytes)
                                )
                                lastUpdateAt = now
                                lastUpdateBytes = downloadedBytes
                            }
                        }
                    }
                }
                if (totalBytes > 0L && downloadedBytes < totalBytes) {
                    throw IllegalStateException("Download ended early ($downloadedBytes of $totalBytes bytes).")
                }
                val finalTotal = if (totalBytes > 0L) totalBytes else downloadedBytes
                DownloadTargetStorage.markCompleted(applicationContext, task.filePath)
                dao.updateProgress(
                    id, downloadedBytes, finalTotal, 0L, 0L,
                    DownloadStatus.COMPLETED.name, null
                )
                notifications.notifyDownloadCompleted(notificationId, task.fileName)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastFailure = e
            val latest = dao.getById(id)
            if (latest?.status != DownloadStatus.PAUSED.name &&
                latest?.status != DownloadStatus.CANCELLED.name
            ) {
                dao.updateStatus(id, DownloadStatus.FAILED.name, e.localizedMessage ?: "Download failed.")
                notifications.notifyDownloadFailed(notificationId, task.fileName, e.localizedMessage ?: "Download failed.")
            }
            Log.e(TAG, "Download failed for $id", e)
            Result.failure()
        } finally {
            container.downloadManager.onWorkerFinished(id)
            if (lastFailure != null) {
                Log.d(TAG, "Partial download is retained for retry: $id")
            }
        }
    }

    private fun taskProgress(downloaded: Long, total: Long): Int =
        if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0

    private fun downloadStatusText(downloaded: Long, total: Long, speed: Long, eta: Long): String {
        val size = "${formatBytes(downloaded)} / ${if (total > 0) formatBytes(total) else "?"}"
        val speedText = "${formatBytes(speed)}/s"
        val etaText = if (eta > 0) " • ${eta}s left" else ""
        return "$size • $speedText$etaText"
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val group = (kotlin.math.ln(bytes.toDouble()) / kotlin.math.ln(1024.0)).toInt()
            .coerceIn(0, units.lastIndex)
        return String.format(
            java.util.Locale.US,
            "%.1f %s",
            bytes / Math.pow(1024.0, group.toDouble()),
            units[group]
        )
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        private const val TAG = "DownloadWorker"
        private const val PROGRESS_INTERVAL_MS = 500L
        private val httpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

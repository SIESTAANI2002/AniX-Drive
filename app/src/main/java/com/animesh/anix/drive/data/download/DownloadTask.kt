package com.animesh.anix.drive.data.download

import com.animesh.anix.drive.domain.model.AccountSourceType
import java.io.File
import java.util.Locale

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadTask(
    val id: String,
    val driveFileId: String,
    val accountId: String,
    val fileName: String,
    val mimeType: String,
    val filePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val speedBps: Long,
    val etaSeconds: Long,
    val status: DownloadStatus,
    val errorMessage: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val directUrl: String? = null,
    val workerId: String? = null,
    val sourceType: AccountSourceType = AccountSourceType.GOOGLE_OAUTH
) {
    val file: File
        get() = File(filePath)

    val isContentUri: Boolean
        get() = DownloadTargetStorage.isContentUri(filePath)

    val fileExtension: String
        get() = fileName.substringAfterLast('.', "").trim().lowercase(Locale.ROOT)

    val progress: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
        } else {
            0f
        }

    val progressFraction: Float?
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

    val progressPercent: Int
        get() = ((progressFraction ?: 0f) * 100f).toInt().coerceIn(0, 100)
}

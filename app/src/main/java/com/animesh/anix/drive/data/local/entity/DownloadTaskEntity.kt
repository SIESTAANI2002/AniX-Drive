package com.animesh.anix.drive.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.domain.model.AccountSourceType

@Entity(tableName = "downloads")
data class DownloadTaskEntity(
    @PrimaryKey val id: String,
    val driveFileId: String,
    val accountId: String,
    val fileName: String,
    val mimeType: String,
    val filePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long = 0L,
    val speedBps: Long = 0L,
    val etaSeconds: Long = 0L,
    val status: String = DownloadStatus.QUEUED.name,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val directUrl: String? = null,
    val workerId: String? = null,
    val sourceType: String = AccountSourceType.GOOGLE_OAUTH.name
) {
    fun toDownloadTask() = DownloadTask(
        id = id,
        driveFileId = driveFileId,
        accountId = accountId,
        fileName = fileName,
        mimeType = mimeType,
        filePath = filePath,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        speedBps = speedBps,
        etaSeconds = etaSeconds,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
        errorMessage = errorMessage,
        createdAt = createdAt,
        updatedAt = updatedAt,
        directUrl = directUrl,
        workerId = workerId,
        sourceType = runCatching { AccountSourceType.valueOf(sourceType) }.getOrDefault(AccountSourceType.GOOGLE_OAUTH)
    )
}

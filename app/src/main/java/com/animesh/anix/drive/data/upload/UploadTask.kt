package com.animesh.anix.drive.data.upload

import android.net.Uri
import java.util.UUID

enum class UploadStatus {
    QUEUED,
    UPLOADING,
    PAUSED,
    WAITING_FOR_NETWORK,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class UploadTask(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val targetFolderId: String,
    val targetFolderName: String,
    val status: UploadStatus = UploadStatus.QUEUED,
    val bytesUploaded: Long = 0L,
    val speedBps: Long = 0L,
    val progress: Float = 0f,
    val etaSeconds: Long = 0L,
    val errorMessage: String? = null,
    val resumableSessionUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val targetAccountId: String? = null,
    val targetAccountEmail: String? = null
)

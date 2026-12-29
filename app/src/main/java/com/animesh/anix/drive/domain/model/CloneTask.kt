package com.animesh.anix.drive.domain.model

enum class TaskStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class CloneTask(
    val id: String,
    val sourceAccountId: String,
    val sourceAccountEmail: String,
    val targetAccountId: String,
    val targetAccountEmail: String,
    val sourceFileId: String,
    val sourceFileName: String,
    val sourceMimeType: String,
    val isFolder: Boolean,
    val skipSourcePermissionGrant: Boolean = false,
    val targetFolderId: String,
    val targetFolderName: String,
    val status: TaskStatus,
    val progressPercent: Int,
    val currentStepMessage: String,
    val errorMessage: String?,
    val totalItems: Int,
    val completedItems: Int,
    val totalBytes: Long = 0L,
    val copiedBytes: Long = 0L,
    val transferSpeed: String = "",
    val etaFormatted: String = "",
    val currentAction: String = "",
    val currentFile: String = "",
    val targetCreatedItemId: String? = null,
    val failedFilesJson: String? = null,
    val createdAt: Long,
    val completedAt: Long?
) {
    val failedFiles: List<FailedCloneFile>
        get() = parseFailedFilesJson(failedFilesJson)
}

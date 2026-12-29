package com.animesh.anix.drive.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clone_tasks")
data class CloneTaskEntity(
    @PrimaryKey
    val id: String, // UUID string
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
    val status: String, // PENDING, RUNNING, COMPLETED, FAILED, CANCELLED
    val progressPercent: Int = 0,
    val currentStepMessage: String = "Queued",
    val errorMessage: String? = null,
    val totalItems: Int = 1,
    val completedItems: Int = 0,
    val totalBytes: Long = 0L,
    val copiedBytes: Long = 0L,
    val transferSpeed: String = "",
    val etaFormatted: String = "",
    val currentAction: String = "",
    val currentFile: String = "",
    val targetCreatedItemId: String? = null,
    val failedFilesJson: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

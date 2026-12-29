package com.animesh.anix.drive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.animesh.anix.drive.data.local.entity.CloneTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CloneTaskDao {

    @Query("SELECT * FROM clone_tasks ORDER BY createdAt DESC")
    fun getAllTasksFlow(): Flow<List<CloneTaskEntity>>

    @Query("SELECT * FROM clone_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): CloneTaskEntity?

    @Query("SELECT * FROM clone_tasks WHERE status IN ('PENDING', 'RUNNING') ORDER BY createdAt ASC")
    suspend fun getPendingOrRunningTasks(): List<CloneTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: CloneTaskEntity)

    @Update
    suspend fun updateTask(task: CloneTaskEntity)

    @Query("UPDATE clone_tasks SET status = :status, progressPercent = :progress, currentStepMessage = :stepMessage WHERE id = :taskId")
    suspend fun updateProgress(taskId: String, status: String, progress: Int, stepMessage: String)

    @Query("UPDATE clone_tasks SET status = :status, progressPercent = :progress, currentStepMessage = :stepMessage, totalBytes = :totalBytes, copiedBytes = :copiedBytes, transferSpeed = :transferSpeed, etaFormatted = :etaFormatted, currentAction = :currentAction, currentFile = :currentFile, failedFilesJson = COALESCE(:failedFilesJson, failedFilesJson) WHERE id = :taskId")
    suspend fun updateProgressDetails(
        taskId: String,
        status: String,
        progress: Int,
        stepMessage: String,
        totalBytes: Long,
        copiedBytes: Long,
        transferSpeed: String,
        etaFormatted: String = "",
        currentAction: String = "",
        currentFile: String = "",
        failedFilesJson: String? = null
    )

    @Query("UPDATE clone_tasks SET targetCreatedItemId = :itemId WHERE id = :taskId")
    suspend fun updateTargetCreatedItemId(taskId: String, itemId: String)

    @Query("UPDATE clone_tasks SET status = 'CANCELLED', currentStepMessage = 'Cancelled by user', completedAt = :completedAt WHERE id = :taskId")
    suspend fun cancelTask(taskId: String, completedAt: Long = System.currentTimeMillis())

    @Query("UPDATE clone_tasks SET status = 'PENDING', errorMessage = null WHERE id = :taskId")
    suspend fun resetTaskStatus(taskId: String)

    @Query("UPDATE clone_tasks SET status = 'PENDING', progressPercent = 0, currentStepMessage = 'Waiting to clone...', errorMessage = null, copiedBytes = 0, transferSpeed = '', etaFormatted = '', currentAction = '', currentFile = '', failedFilesJson = null, completedAt = null WHERE id = :taskId")
    suspend fun resetTaskForRetry(taskId: String)

    @Query("SELECT status FROM clone_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskStatus(taskId: String): String?

    @Query("UPDATE clone_tasks SET status = :status, progressPercent = CASE WHEN :status = 'COMPLETED' THEN 100 ELSE progressPercent END, errorMessage = :error, completedAt = :completedAt, failedFilesJson = COALESCE(:failedFilesJson, failedFilesJson) WHERE id = :taskId")
    suspend fun markCompletedOrFailed(taskId: String, status: String, error: String?, completedAt: Long, failedFilesJson: String? = null)

    @Query("DELETE FROM clone_tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Query("DELETE FROM clone_tasks WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearCompletedTasks()
}

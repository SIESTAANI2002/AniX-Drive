package com.animesh.anix.drive.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.animesh.anix.drive.AniXDriveApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

class CloneWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_TASK_ID = "key_clone_task_id"
        const val KEY_FILE_NAME = "key_file_name"
        const val KEY_TARGET_EMAIL = "key_target_email"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID)
            ?: return@withContext Result.failure(workDataOf("error" to "Missing task ID"))

        val fileName = inputData.getString(KEY_FILE_NAME) ?: "Drive File"
        val targetEmail = inputData.getString(KEY_TARGET_EMAIL) ?: "Drive B"

        val app = applicationContext as AniXDriveApp
        val repository = app.container.clonerRepository
        val notificationHelper = app.container.notificationHelper

        val notificationId = NotificationHelper.NOTIFICATION_ID_BASE + (taskId.hashCode() % 1000)

        if (isStopped || repository.isTaskCancelled(taskId)) {
            notificationHelper.cancelNotification(notificationId)
            return@withContext Result.success()
        }

        // Set up foreground service
        try {
            val foregroundInfo = notificationHelper.createForegroundInfo(
                notificationId = notificationId,
                title = "Cloning: $fileName",
                message = "Initiating server-side copy to $targetEmail...",
                progressPercent = 0
            )
            setForeground(foregroundInfo)
        } catch (e: Exception) {
            Log.w("CloneWorker", "Could not set foreground info", e)
        }

        val result = repository.executeClone(taskId) { percent, stepMessage ->
            if (!coroutineContext.isActive || isStopped) {
                return@executeClone
            }
            setProgress(
                workDataOf(
                    "progress" to percent,
                    "message" to stepMessage
                )
            )
            notificationHelper.updateProgress(
                notificationId = notificationId,
                title = "Cloning: $fileName ($percent%)",
                message = stepMessage,
                progressPercent = percent
            )
        }

        if (result.isSuccess) {
            notificationHelper.notifyCompleted(
                notificationId = notificationId,
                title = "Clone Finished: $fileName",
                message = "Successfully transferred to $targetEmail without downloading!"
            )
            Result.success()
        } else {
            val exception = result.exceptionOrNull()
            val isCancelled = exception is CancellationException || repository.isTaskCancelled(taskId) || isStopped

            if (isCancelled) {
                notificationHelper.cancelNotification(notificationId)
                Result.success()
            } else {
                val error = exception?.message ?: "Unknown transfer error"
                notificationHelper.notifyFailed(
                    notificationId = notificationId,
                    title = "Clone Failed: $fileName",
                    error = error
                )
                if (runAttemptCount < 2) {
                    Result.retry()
                } else {
                    Result.failure(workDataOf("error" to error))
                }
            }
        }
    }
}

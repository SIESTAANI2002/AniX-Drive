package com.animesh.anix.drive.data.repository

import android.util.Log
import com.animesh.anix.drive.data.local.dao.CloneTaskDao
import com.animesh.anix.drive.data.local.entity.CloneTaskEntity
import com.animesh.anix.drive.data.remote.DriveApiService
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.data.remote.model.CopyFileRequest
import com.animesh.anix.drive.data.remote.model.CreateFolderRequest
import com.animesh.anix.drive.data.remote.model.CreatePermissionRequest
import com.animesh.anix.drive.data.remote.model.DriveFileDto
import com.animesh.anix.drive.data.util.CloneLogManager
import com.animesh.anix.drive.data.util.DailyQuotaInfo
import com.animesh.anix.drive.data.util.DailyQuotaManager
import com.animesh.anix.drive.data.util.LogLevel
import com.animesh.anix.drive.domain.model.CloneTask
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.FailedCloneFile
import com.animesh.anix.drive.domain.model.TaskStatus
import com.animesh.anix.drive.domain.model.toJsonString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.coroutineContext

class ClonerRepository(
    private val cloneTaskDao: CloneTaskDao,
    private val driveApiService: DriveApiService,
    private val tokenManager: TokenManager,
    private val dailyQuotaManager: DailyQuotaManager
) {

    // Concurrency: 10 simultaneous API calls for fast cloning, safely protected by exponential rate-limit backoff
    private val apiSemaphore = Semaphore(10)

    // Parallel subfolder recursion concurrency: 4 permits for fast folder tree traversal
    private val folderWalkSemaphore = Semaphore(4)

    // Sizing concurrency: 15 permits to prevent Google Drive HTTP 429 Too Many Requests
    private val sizeCalcSemaphore = Semaphore(50)

    // In-memory set of cancelled tasks to avoid redundant SQLite queries inside loops
    private val cancelledTasks = ConcurrentHashMap.newKeySet<String>()

    // Per-task throttle for DB cancel checks, so concurrent clones never suppress each other's checks
    private val lastDbCancelCheckMs = ConcurrentHashMap<String, Long>()

    fun getTasksFlow(): Flow<List<CloneTask>> {
        return cloneTaskDao.getAllTasksFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getTaskById(taskId: String): CloneTask? {
        return cloneTaskDao.getTaskById(taskId)?.toDomain()
    }

    suspend fun cancelTask(taskId: String) {
        cancelledTasks.add(taskId)
        cloneTaskDao.cancelTask(taskId)
    }

    suspend fun resetTaskStatus(taskId: String) {
        cancelledTasks.remove(taskId)
        cloneTaskDao.resetTaskStatus(taskId)
    }

    suspend fun resetTaskForRetry(taskId: String) {
        cancelledTasks.remove(taskId)
        cloneTaskDao.resetTaskForRetry(taskId)
    }

    suspend fun deleteTask(taskId: String) {
        cancelledTasks.remove(taskId)
        cloneTaskDao.deleteTask(taskId)
    }

    suspend fun deleteTaskAndRevertDrive(taskId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val task = cloneTaskDao.getTaskById(taskId)
                ?: return@withContext Result.failure(IllegalArgumentException("Task not found: $taskId"))

            val createdItemId = task.targetCreatedItemId
            if (!createdItemId.isNullOrEmpty()) {
                val tokenHeaderRes = tokenManager.getValidBearerHeader(task.targetAccountId)
                if (tokenHeaderRes.isSuccess) {
                    try {
                        driveApiService.deleteFile(tokenHeaderRes.getOrThrow(), createdItemId)
                        Log.d("ClonerRepository", "Deleted partially cloned item $createdItemId from Drive B")
                    } catch (e: Exception) {
                        Log.w("ClonerRepository", "Failed to delete item $createdItemId from Drive B: ${e.message}")
                    }
                }
            }
            cancelledTasks.remove(taskId)
            cloneTaskDao.deleteTask(taskId)
            Result.success(Unit)
        } catch (e: Exception) {
            cancelledTasks.remove(taskId)
            cloneTaskDao.deleteTask(taskId)
            Result.failure(e)
        }
    }

    suspend fun isTaskCancelled(taskId: String): Boolean {
        if (cancelledTasks.contains(taskId)) return true
        val status = cloneTaskDao.getTaskStatus(taskId)
        if (status == "CANCELLED") {
            cancelledTasks.add(taskId)
            return true
        }
        return false
    }

    // Prioritize checking coroutineContext.isActive and in-memory set; throttle DB reads per task
    private suspend fun checkCancellation(taskId: String) {
        if (!coroutineContext.isActive || cancelledTasks.contains(taskId)) {
            throw CancellationException("Transfer cancelled by user")
        }
        val now = System.currentTimeMillis()
        val lastCheck = lastDbCancelCheckMs[taskId] ?: 0L
        if (now - lastCheck > 1500L) {
            lastDbCancelCheckMs[taskId] = now
            if (cloneTaskDao.getTaskStatus(taskId) == "CANCELLED") {
                cancelledTasks.add(taskId)
                throw CancellationException("Transfer cancelled by user")
            }
        }
    }

    suspend fun queueTask(
        sourceAccount: DriveAccount,
        targetAccount: DriveAccount,
        sourceItem: DriveItem,
        targetFolderId: String = "root",
        targetFolderName: String = "Root",
        knownTotalBytes: Long? = null,
        skipSourcePermissionGrant: Boolean = sourceItem.isFromLinkOrId || sourceAccount.id == targetAccount.id
    ): String {
        val taskId = UUID.randomUUID().toString()
        val initialBytes = knownTotalBytes ?: (sourceItem.size ?: 0L)
        val entity = CloneTaskEntity(
            id = taskId,
            sourceAccountId = sourceAccount.id,
            sourceAccountEmail = sourceAccount.email,
            targetAccountId = targetAccount.id,
            targetAccountEmail = targetAccount.email,
            sourceFileId = sourceItem.id,
            sourceFileName = sourceItem.name,
            sourceMimeType = sourceItem.mimeType,
            isFolder = sourceItem.isFolder,
            skipSourcePermissionGrant = skipSourcePermissionGrant,
            targetFolderId = targetFolderId,
            targetFolderName = targetFolderName,
            status = "PENDING",
            progressPercent = 0,
            currentStepMessage = "Waiting to clone...",
            totalBytes = initialBytes,
            copiedBytes = 0L,
            transferSpeed = "",
            etaFormatted = "",
            currentAction = "Queued",
            currentFile = sourceItem.name,
            targetCreatedItemId = null,
            failedFilesJson = null,
            createdAt = System.currentTimeMillis()
        )
        cloneTaskDao.insertTask(entity)
        return taskId
    }

    suspend fun executeClone(
        taskId: String,
        onProgressUpdate: suspend (percent: Int, step: String) -> Unit = { _, _ -> }
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val task = cloneTaskDao.getTaskById(taskId)
            ?: return@withContext Result.failure(IllegalArgumentException("Task not found: $taskId"))

        if (isTaskCancelled(taskId)) {
            return@withContext Result.failure(CancellationException("Task cancelled before start"))
        }

        var createdPermissionId: String? = null
        var driveAAuthHeader: String? = null

        val startTimeMs = System.currentTimeMillis()
        val copiedBytesAtomic = AtomicLong(0L)
        val currentActionRef = AtomicReference(if (task.isFolder) "Preparing" else "Copying")
        val currentFileRef = AtomicReference(task.sourceFileName)

        // Thread-safe list to log any files that fail during the clone process
        val failedFilesList = CopyOnWriteArrayList<FailedCloneFile>()

        var calculatedTotalBytes = task.totalBytes

        val tickerScope = CoroutineScope(Dispatchers.IO + Job())
        var tickerJob: Job? = null

        try {
            // Strictly 0% progress during authentication and permissions
            currentActionRef.set("Authenticating")
            currentFileRef.set("Drive A & Drive B")
            cloneTaskDao.updateProgress(taskId, "RUNNING", 0, "Authenticating Drive A & Drive B...")
            onProgressUpdate(0, "Authenticating accounts...")
            CloneLogManager.instance.log(taskId, LogLevel.INFO, "AUTH", "Authenticating source (${task.sourceAccountEmail}) & destination (${task.targetAccountEmail})...")

            // a) Authenticate with Drive A's token
            val sourceTokenRes = tokenManager.getValidBearerHeader(task.sourceAccountId)
            if (sourceTokenRes.isFailure) {
                val err = "Failed to authenticate Drive A: ${sourceTokenRes.exceptionOrNull()?.message}"
                CloneLogManager.instance.log(taskId, LogLevel.ERROR, "AUTH", err)
                throw IllegalStateException(err)
            }
            val authA = sourceTokenRes.getOrThrow()
            driveAAuthHeader = authA

            // Authenticate with Drive B's token
            val targetTokenRes = tokenManager.getValidBearerHeader(task.targetAccountId)
            if (targetTokenRes.isFailure) {
                val err = "Failed to authenticate Drive B: ${targetTokenRes.exceptionOrNull()?.message}"
                CloneLogManager.instance.log(taskId, LogLevel.ERROR, "AUTH", err)
                throw IllegalStateException(err)
            }
            val authB = targetTokenRes.getOrThrow()
            CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "AUTH", "Authenticated accounts successfully")

            // Cancellation check
            checkCancellation(taskId)

            // 1. Pre-calculate total size and check against per-account 750GB Daily Quota
            currentActionRef.set("Checking Quota")
            currentFileRef.set(task.sourceFileName)
            cloneTaskDao.updateProgress(taskId, "RUNNING", 0, "Checking size & daily quota...")
            onProgressUpdate(0, "Checking size and daily quota...")

            calculatedTotalBytes = if (task.totalBytes > 0L) {
                task.totalBytes
            } else if (!task.isFolder) {
                val fileRes = retryWithNetworkBackoff(onWaitingNetwork = { att ->
                    onProgressUpdate(0, "Waiting for network (attempt $att/3)...")
                }) {
                    driveApiService.getFile(authA, task.sourceFileId)
                }
                fileRes.body()?.size ?: task.totalBytes
            } else {
                calculateTotalSizeRecursive(authA, task.sourceFileId)
            }
            val quotaInfo = dailyQuotaManager.getQuotaInfo(task.targetAccountId)
            CloneLogManager.instance.log(taskId, LogLevel.INFO, "QUOTA", "Calculated size: ${formatBytes(calculatedTotalBytes)}. Checking ${quotaInfo.formattedLimit} daily limit...")

            // Cancellation check
            checkCancellation(taskId)

            // Copy quota is consumed by the account performing the copy (Drive B / target)
            if (calculatedTotalBytes > 0L && !dailyQuotaManager.canClone(task.targetAccountId, calculatedTotalBytes)) {
                val usedFmt = DailyQuotaInfo.formatBytes(quotaInfo.usedBytes)
                val needFmt = DailyQuotaInfo.formatBytes(calculatedTotalBytes)
                val limitFmt = quotaInfo.formattedLimit
                val errorMsg = "Daily limit exceeded! ($usedFmt used + $needFmt required > $limitFmt limit). Adjust limit in Transfers Settings or try again tomorrow."
                CloneLogManager.instance.log(taskId, LogLevel.ERROR, "QUOTA", errorMsg)
                cloneTaskDao.updateProgressDetails(
                    taskId = taskId,
                    status = "FAILED",
                    progress = 0,
                    stepMessage = errorMsg,
                    totalBytes = calculatedTotalBytes,
                    copiedBytes = 0L,
                    transferSpeed = "",
                    etaFormatted = "",
                    currentAction = "Failed",
                    currentFile = task.sourceFileName,
                    failedFilesJson = null
                )
                cloneTaskDao.markCompletedOrFailed(taskId, "FAILED", errorMsg, System.currentTimeMillis())
                onProgressUpdate(0, errorMsg)
                throw IllegalStateException(errorMsg)
            }

            if (task.skipSourcePermissionGrant) {
                CloneLogManager.instance.log(
                    taskId,
                    LogLevel.INFO,
                    "ACCESS",
                    "Skipping temporary permission grant; the destination will copy using its existing or public access."
                )
            } else {
                // b) Grant read permission on the selected file/folder to Drive B's email
                currentActionRef.set("Granting Access")
                currentFileRef.set(task.targetAccountEmail)
                cloneTaskDao.updateProgressDetails(
                    taskId = taskId,
                    status = "RUNNING",
                    progress = 0,
                    stepMessage = "Granting server-side access to ${task.targetAccountEmail}...",
                    totalBytes = calculatedTotalBytes,
                    copiedBytes = 0L,
                    transferSpeed = "Preparing...",
                    etaFormatted = "",
                    currentAction = "Granting Access",
                    currentFile = task.targetAccountEmail,
                    failedFilesJson = null
                )
                onProgressUpdate(0, "Granting server-side access...")
                CloneLogManager.instance.log(taskId, LogLevel.INFO, "ACCESS", "Granting server-side read permission to ${task.targetAccountEmail}...")

                val permRequest = CreatePermissionRequest(
                    role = "reader",
                    type = "user",
                    emailAddress = task.targetAccountEmail
                )
                val permResponse = retryWithNetworkBackoff(onWaitingNetwork = { att ->
                    onProgressUpdate(0, "Connecting to Drive servers (attempt $att/3)...")
                    CloneLogManager.instance.log(taskId, LogLevel.WARN, "NETWORK", "Connecting to Drive servers (attempt $att/3)...")
                }) {
                    driveApiService.createPermission(
                        authHeader = authA,
                        fileId = task.sourceFileId,
                        sendNotificationEmail = false,
                        request = permRequest
                    )
                }

                if (!permResponse.isSuccessful) {
                    val err = "Failed to grant access to ${task.targetAccountEmail} (HTTP ${permResponse.code()}). Check that the source file/folder is accessible and the target email is valid."
                    CloneLogManager.instance.log(taskId, LogLevel.ERROR, "ACCESS", err, permResponse.errorBody()?.string())
                    throw IllegalStateException(err)
                } else {
                    createdPermissionId = permResponse.body()?.id
                    CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "ACCESS", "Server-side access granted to ${task.targetAccountEmail}")
                }
            }

            // 2. Speed & ETA Math (1-Second Ticker): Just like the Python Bot
            val startTime = System.currentTimeMillis()

            tickerJob = tickerScope.launch {
                while (isActive) {
                    delay(1000)
                    val currentTime = System.currentTimeMillis()
                    
                    // Python bot logic: check if 3 seconds passed OR if we are 100% done
                    // Since we want 1-second UI updates in Android, we calculate the speed over the entire elapsed time.
                    val currentCopied = copiedBytesAtomic.get()
                    val elapsedTime = (currentTime - startTime) / 1000.0
                    val totalBytes = calculatedTotalBytes
                    
                    val speed = if (elapsedTime > 0.0) currentCopied / elapsedTime else 0.0
                    val eta = if (speed > 0.0) (totalBytes - currentCopied) / speed else 0.0
                    val percentage = if (totalBytes > 0L) (currentCopied.toDouble() / totalBytes) * 100 else 0.0

                    // Exact same string formatting as your python bot
                    val speedStr = if (speed > 0.0) formatSpeedFromBps(speed) else "0 B/s"
                    val etaStr = if (eta > 0.0 && currentCopied < totalBytes) formatEtaFromSeconds(eta.toLong()) else if (currentCopied >= totalBytes && totalBytes > 0L) "0s" else "Calculating..."
                    val progressPercent = percentage.toInt().coerceIn(0, 100)

                    val action = currentActionRef.get() ?: (if (task.isFolder) "Cloning" else "Copying")
                    val file = currentFileRef.get() ?: task.sourceFileName
                    val stepMsg = if (totalBytes > 0L) {
                        "$action: $file • ${formatBytes(currentCopied)} / ${formatBytes(totalBytes)}"
                    } else {
                        "$action: $file"
                    }

                    val failedJson = if (failedFilesList.isNotEmpty()) failedFilesList.toJsonString() else null

                    cloneTaskDao.updateProgressDetails(
                        taskId = taskId,
                        status = "RUNNING",
                        progress = progressPercent,
                        stepMessage = stepMsg,
                        totalBytes = totalBytes,
                        copiedBytes = currentCopied,
                        transferSpeed = speedStr,
                        etaFormatted = etaStr,
                        currentAction = action,
                        currentFile = file,
                        failedFilesJson = failedJson
                    )
                    onProgressUpdate(progressPercent, stepMsg)
                }
            }

            // c) & d) Server-side copy inside Drive B
            if (!task.isFolder) {
                checkCancellation(taskId)

                // Check if file already exists in target destination
                val existingFileId = findExistingItemInDestination(
                    authHeader = authB,
                    name = task.sourceFileName,
                    parentFolderId = task.targetFolderId,
                    isFolder = false
                )

                if (existingFileId != null) {
                    Log.d("ClonerRepository", "Duplicate prevented: File '${task.sourceFileName}' already exists ($existingFileId). Reusing.")
                    CloneLogManager.instance.log(taskId, LogLevel.WARN, "SKIP", "File '${task.sourceFileName}' already exists in destination, skipped copy.")
                    cloneTaskDao.updateTargetCreatedItemId(taskId, existingFileId)
                    copiedBytesAtomic.set(calculatedTotalBytes)
                    currentActionRef.set("Skipping")
                    currentFileRef.set(task.sourceFileName)
                    cloneTaskDao.updateProgressDetails(
                        taskId = taskId,
                        status = "RUNNING",
                        progress = 99,
                        stepMessage = "File '${task.sourceFileName}' already exists in destination, skipped copy.",
                        totalBytes = calculatedTotalBytes,
                        copiedBytes = calculatedTotalBytes,
                        transferSpeed = "Skipped",
                        etaFormatted = "00:00",
                        currentAction = "Skipping",
                        currentFile = task.sourceFileName,
                        failedFilesJson = null
                    )
                    onProgressUpdate(99, "File already exists in destination, skipping...")
                } else {
                    currentActionRef.set("Cloning")
                    currentFileRef.set(task.sourceFileName)
                    CloneLogManager.instance.log(taskId, LogLevel.INFO, "COPYING", "Copying file: '${task.sourceFileName}' (${formatBytes(calculatedTotalBytes)})...")
                    cloneTaskDao.updateProgressDetails(
                        taskId = taskId,
                        status = "RUNNING",
                        progress = 0,
                        stepMessage = "Cloning: ${task.sourceFileName} • Server-side copy in progress...",
                        totalBytes = calculatedTotalBytes,
                        copiedBytes = 0L,
                        transferSpeed = "Copying...",
                        etaFormatted = "--",
                        currentAction = "Cloning",
                        currentFile = task.sourceFileName,
                        failedFilesJson = null
                    )
                    onProgressUpdate(0, "Copying file server-side...")

                    val copyReq = CopyFileRequest(
                        name = task.sourceFileName,
                        parents = listOf(task.targetFolderId)
                    )

                    val copyRes = executeCopyFileWithRateLimitRetry(
                        authHeader = authB,
                        fileId = task.sourceFileId,
                        request = copyReq
                    )

                    if (!copyRes.isSuccessful) {
                        val err = copyRes.errorBody()?.string() ?: "Drive B Copy returned ${copyRes.code()}"
                        CloneLogManager.instance.log(taskId, LogLevel.ERROR, "FAILED", "Failed copying '${task.sourceFileName}'", "HTTP ${copyRes.code()}: $err")
                        failedFilesList.add(
                            FailedCloneFile(
                                name = task.sourceFileName,
                                folderPath = task.targetFolderName,
                                size = calculatedTotalBytes,
                                errorMessage = err
                            )
                        )
                        throw IllegalStateException("Server-side copy failed: $err")
                    }

                    val copiedId = copyRes.body()?.id
                    if (!copiedId.isNullOrEmpty()) {
                        cloneTaskDao.updateTargetCreatedItemId(taskId, copiedId)
                    }

                    // Record cloned bytes — copy is performed by Drive B, so quota counts against the target account
                    dailyQuotaManager.addClonedBytes(task.targetAccountId, calculatedTotalBytes)
                    copiedBytesAtomic.set(calculatedTotalBytes)
                    currentActionRef.set("Completed")
                    currentFileRef.set(task.sourceFileName)
                    CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "COPIED", "Successfully cloned '${task.sourceFileName}' (${formatBytes(calculatedTotalBytes)})")
                }
            } else {
                // Folder cloning: Replicate hierarchy and clone files server-side concurrently with Semaphore(10)
                cloneFolderRecursivelyConcurrent(
                    authA = authA,
                    authB = authB,
                    sourceAccountId = task.sourceAccountId,
                    targetAccountId = task.targetAccountId,
                    sourceEmail = task.sourceAccountEmail,
                    targetEmail = task.targetAccountEmail,
                    sourceFolderId = task.sourceFileId,
                    sourceFolderName = task.sourceFileName,
                    targetParentFolderId = task.targetFolderId,
                    currentFolderPath = task.sourceFileName,
                    taskId = taskId,
                    totalBytes = calculatedTotalBytes,
                    copiedBytesAtomic = copiedBytesAtomic,
                    failedFilesList = failedFilesList,
                    currentActionRef = currentActionRef,
                    currentFileRef = currentFileRef,
                    isRootFolder = true,
                    onProgress = onProgressUpdate
                )
            }

            // Stop ticker before completion
            tickerJob?.cancel()

            // e) Remove the permission granted in step (b) to keep permissions clean
            if (!createdPermissionId.isNullOrEmpty() && driveAAuthHeader != null) {
                currentActionRef.set("Cleaning")
                currentFileRef.set("Revoking Permissions")
                cloneTaskDao.updateProgress(taskId, "RUNNING", 99, "Cleaning up cross-account permissions...")
                onProgressUpdate(99, "Revoking temporary permission...")
                CloneLogManager.instance.log(taskId, LogLevel.INFO, "CLEANUP", "Revoking temporary cross-account permission...")
                try {
                    driveApiService.deletePermission(driveAAuthHeader, task.sourceFileId, createdPermissionId)
                    CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "CLEANUP", "Cross-account permission revoked")
                } catch (e: Exception) {
                    Log.w("ClonerRepository", "Could not delete temporary permission", e)
                }
            }

            // Explicitly mark 100% COMPLETED with total time taken (clone duration, not queue wait)
            val durationMs = (System.currentTimeMillis() - startTime).coerceAtLeast(0L)
            val totalSec = durationMs / 1000
            val mins = totalSec / 60
            val secs = totalSec % 60
            val hrs = mins / 60
            val timeTakenStr = if (hrs > 0) {
                String.format(Locale.US, "Time taken: %02dh %02dm %02ds", hrs, mins % 60, secs)
            } else {
                String.format(Locale.US, "Time taken: %02dm %02ds", mins, secs)
            }

            val finalElapsedSec = ((System.currentTimeMillis() - startTime) / 1000.0).coerceAtLeast(0.1)
            val finalSpeed = formatSpeed(calculatedTotalBytes, finalElapsedSec)
            val finalFailedJson = if (failedFilesList.isNotEmpty()) failedFilesList.toJsonString() else null

            cloneTaskDao.updateProgressDetails(
                taskId = taskId,
                status = "COMPLETED",
                progress = 100,
                stepMessage = "Cloned successfully ($finalSpeed)",
                totalBytes = calculatedTotalBytes,
                copiedBytes = calculatedTotalBytes,
                transferSpeed = finalSpeed,
                etaFormatted = timeTakenStr,
                currentAction = "Completed",
                currentFile = task.sourceFileName,
                failedFilesJson = finalFailedJson
            )
            cloneTaskDao.markCompletedOrFailed(taskId, "COMPLETED", null, System.currentTimeMillis(), finalFailedJson)
            onProgressUpdate(100, "Completed!")
            CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "COMPLETED", "Transfer finished successfully! Total: ${formatBytes(calculatedTotalBytes)} in $timeTakenStr ($finalSpeed)")

            return@withContext Result.success(Unit)

        } catch (e: Exception) {
            tickerJob?.cancel()
            val isCancelled = e is CancellationException || isTaskCancelled(taskId)

            // Best-effort permission cleanup on failure or cancellation
            if (!createdPermissionId.isNullOrEmpty() && driveAAuthHeader != null) {
                try {
                    driveApiService.deletePermission(driveAAuthHeader, task.sourceFileId, createdPermissionId)
                } catch (pe: Exception) {
                    Log.w("ClonerRepository", "Error cleaning up permission on failure: ${pe.message}")
                }
            }

            val finalStatus = if (isCancelled) "CANCELLED" else "FAILED"
            val friendlyMsg = toFriendlyErrorMessage(e)
            val finalFailedJson = if (failedFilesList.isNotEmpty()) failedFilesList.toJsonString() else null

            if (isCancelled) {
                CloneLogManager.instance.log(taskId, LogLevel.WARN, "CANCELLED", "Transfer cancelled by user")
            } else {
                CloneLogManager.instance.log(taskId, LogLevel.ERROR, "ERROR", "Transfer failed: $friendlyMsg", e.message)
            }

            cloneTaskDao.updateProgressDetails(
                taskId = taskId,
                status = finalStatus,
                progress = 0,
                stepMessage = friendlyMsg,
                totalBytes = calculatedTotalBytes,
                copiedBytes = copiedBytesAtomic.get(),
                transferSpeed = "",
                etaFormatted = "",
                currentAction = if (isCancelled) "Cancelled" else "Failed",
                currentFile = task.sourceFileName,
                failedFilesJson = finalFailedJson
            )
            cloneTaskDao.markCompletedOrFailed(taskId, finalStatus, friendlyMsg, System.currentTimeMillis(), finalFailedJson)
            onProgressUpdate(0, friendlyMsg)

            if (isCancelled) {
                return@withContext Result.failure(CancellationException(friendlyMsg))
            } else {
                return@withContext Result.failure(e)
            }
        }
    }

    // High-speed recursive folder size calc with Semaphore(15) and async.awaitAll()
    suspend fun calculateTotalSizeRecursive(authHeader: String, folderId: String): Long = coroutineScope {
        var directFilesBytes = 0L
        val subfolderIds = mutableListOf<String>()
        var pageToken: String? = null

        try {
            do {
                val res = sizeCalcSemaphore.withPermit {
                    driveApiService.listFiles(
                        authHeader = authHeader,
                        query = "'$folderId' in parents and trashed = false",
                        fields = "files(id, name, mimeType, size), nextPageToken",
                        pageSize = 1000,
                        pageToken = pageToken,
                        supportsAllDrives = true,
                        includeItemsFromAllDrives = true
                    )
                }
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    pageToken = body.nextPageToken
                    for (file in body.files.orEmpty()) {
                        if (file.mimeType == "application/vnd.google-apps.folder") {
                            subfolderIds.add(file.id)
                        } else {
                            directFilesBytes += (file.size ?: 0L)
                        }
                    }
                } else {
                    break
                }
            } while (!pageToken.isNullOrEmpty())
        } catch (e: Exception) {
            Log.w("ClonerRepository", "Error calculating folder size: ${e.message}")
        }

        // Concurrently size subfolders with Semaphore(15)
        val subfolderSizes = subfolderIds.map { subId ->
            async {
                calculateTotalSizeRecursive(authHeader, subId)
            }
        }.awaitAll()

        directFilesBytes + subfolderSizes.sum()
    }

    private suspend fun cloneFolderRecursivelyConcurrent(
        authA: String,
        authB: String,
        sourceAccountId: String,
        targetAccountId: String,
        sourceEmail: String,
        targetEmail: String,
        sourceFolderId: String,
        sourceFolderName: String,
        targetParentFolderId: String,
        currentFolderPath: String,
        taskId: String,
        totalBytes: Long,
        copiedBytesAtomic: AtomicLong,
        failedFilesList: CopyOnWriteArrayList<FailedCloneFile>,
        currentActionRef: AtomicReference<String>,
        currentFileRef: AtomicReference<String>,
        isRootFolder: Boolean = false,
        onProgress: suspend (Int, String) -> Unit
    ): Unit = coroutineScope {
        checkCancellation(taskId)

        val currentPct = if (totalBytes > 0L) {
            ((copiedBytesAtomic.get().toDouble() / totalBytes.toDouble()) * 100).toInt().coerceIn(0, 99)
        } else {
            0
        }

        // 1. Create or reuse the destination folder in Drive B
        val (targetSubfolderId, existingNames) = folderWalkSemaphore.withPermit {
            val existingFolderId = findExistingItemInDestination(
                authHeader = authB,
                name = sourceFolderName,
                parentFolderId = targetParentFolderId,
                isFolder = true
            )

            val folderId = if (existingFolderId != null) {
                Log.d("ClonerRepository", "Reusing existing target folder '$sourceFolderName' ($existingFolderId)")
                CloneLogManager.instance.log(taskId, LogLevel.INFO, "FOLDER", "Reusing existing folder: '$sourceFolderName'")
                currentActionRef.set("Reusing Folder")
                currentFileRef.set(sourceFolderName)
                if (isRootFolder) {
                    cloneTaskDao.updateTargetCreatedItemId(taskId, existingFolderId)
                }
                onProgress(currentPct, "Reusing existing folder '$sourceFolderName'...")
                existingFolderId
            } else {
                currentActionRef.set("Creating Folder")
                currentFileRef.set(sourceFolderName)
                onProgress(currentPct, "Creating folder '$sourceFolderName' in Drive B...")
                val createFolderReq = CreateFolderRequest(
                    name = sourceFolderName,
                    parents = listOf(targetParentFolderId)
                )
                val createdFolderRes = retryWithNetworkBackoff {
                    driveApiService.createFolder(authB, createFolderReq)
                }
                if (!createdFolderRes.isSuccessful || createdFolderRes.body() == null) {
                    val err = "Failed to create folder '$sourceFolderName' in Drive B (HTTP ${createdFolderRes.code()})"
                    CloneLogManager.instance.log(taskId, LogLevel.ERROR, "FOLDER", err)
                    throw IllegalStateException(err)
                }
                val newFolderId = createdFolderRes.body()!!.id
                CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "MKDIR", "Created target folder '$sourceFolderName'")
                if (isRootFolder) {
                    cloneTaskDao.updateTargetCreatedItemId(taskId, newFolderId)
                }
                newFolderId
            }

            val names: MutableSet<String> = Collections.synchronizedSet(
                if (existingFolderId != null) {
                    listDestinationNames(authB, folderId).toMutableSet()
                } else {
                    mutableSetOf<String>()
                }
            )

            Pair(folderId, names)
        }

        checkCancellation(taskId)

        // 2. List ALL items inside source folder (permit released immediately after listing completes)
        currentActionRef.set("Scanning Folder")
        currentFileRef.set(sourceFolderName)
        onProgress(currentPct, "Listing contents of '$sourceFolderName'...")
        CloneLogManager.instance.log(taskId, LogLevel.INFO, "SCAN", "Scanning contents of '$sourceFolderName'...")

        val children = mutableListOf<DriveFileDto>()
        folderWalkSemaphore.withPermit {
            var pageToken: String? = null
            do {
                checkCancellation(taskId)
                val listRes = retryWithNetworkBackoff {
                    driveApiService.listFiles(
                        authHeader = authA,
                        query = "'$sourceFolderId' in parents and trashed = false",
                        fields = "files(id, name, mimeType, size), nextPageToken",
                        pageSize = 1000,
                        pageToken = pageToken,
                        supportsAllDrives = true,
                        includeItemsFromAllDrives = true
                    )
                }
                if (listRes.isSuccessful && listRes.body() != null) {
                    val body = listRes.body()!!
                    children.addAll(body.files.orEmpty())
                    pageToken = body.nextPageToken
                } else {
                    break
                }
            } while (!pageToken.isNullOrEmpty())
        }

        if (children.isEmpty()) {
            currentActionRef.set("Folder Synced")
            currentFileRef.set(sourceFolderName)
            onProgress(currentPct, "Synced empty folder '$sourceFolderName'")
            CloneLogManager.instance.log(taskId, LogLevel.INFO, "FOLDER", "Empty folder '$sourceFolderName' synced")
            return@coroutineScope
        }

        // Separate subfolders and files
        val (subfolders, files) = children.partition { it.mimeType == "application/vnd.google-apps.folder" }
        CloneLogManager.instance.log(taskId, LogLevel.INFO, "SCAN", "Folder '$sourceFolderName': found ${files.size} file(s) and ${subfolders.size} subfolder(s)")

        // Process subfolders in parallel without holding any semaphore permit across recursive child calls
        subfolders.map { sub ->
            async {
                try {
                    cloneFolderRecursivelyConcurrent(
                        authA = authA,
                        authB = authB,
                        sourceAccountId = sourceAccountId,
                        targetAccountId = targetAccountId,
                        sourceEmail = sourceEmail,
                        targetEmail = targetEmail,
                        sourceFolderId = sub.id,
                        sourceFolderName = sub.name,
                        targetParentFolderId = targetSubfolderId,
                        currentFolderPath = "$currentFolderPath/${sub.name}",
                        taskId = taskId,
                        totalBytes = totalBytes,
                        copiedBytesAtomic = copiedBytesAtomic,
                        failedFilesList = failedFilesList,
                        currentActionRef = currentActionRef,
                        currentFileRef = currentFileRef,
                        isRootFolder = false,
                        onProgress = onProgress
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val err = e.message ?: "Failed subfolder"
                    CloneLogManager.instance.log(taskId, LogLevel.ERROR, "SUBFOLDER", "Failed subfolder '${sub.name}'", err)
                    Log.e("ClonerRepository", "Failed to clone subfolder '${sub.name}': $err", e)
                }
            }
        }.awaitAll()

        // Concurrently clone files with Semaphore(10), polite launch stagger, and exponential rate-limit retry
        files.mapIndexed { index, childFile ->
            async {
                try {
                    // Polite stagger between concurrent launches (40ms) to avoid simultaneous network spike
                    if (index > 0) delay((index % 5) * 40L)

                    apiSemaphore.withPermit {
                        checkCancellation(taskId)

                        val fileSize = childFile.size ?: 0L
                        val isDuplicate = childFile.name in existingNames

                        if (isDuplicate) {
                            Log.d("ClonerRepository", "File '${childFile.name}' already exists. Skipping duplicate.")
                            CloneLogManager.instance.log(taskId, LogLevel.WARN, "SKIP", "Skipping duplicate '${childFile.name}' (${formatBytes(fileSize)})")
                            copiedBytesAtomic.addAndGet(fileSize)
                            currentActionRef.set("Skipping")
                            currentFileRef.set(childFile.name)
                        } else {
                            currentActionRef.set("Cloning")
                            currentFileRef.set(childFile.name)
                            CloneLogManager.instance.log(taskId, LogLevel.INFO, "COPYING", "Copying '${childFile.name}' (${formatBytes(fileSize)})...")

                            // Copy with automatic rate-limit backoff (HTTP 429 & 403 handling)
                            val copyRes = executeCopyFileWithRateLimitRetry(
                                authHeader = authB,
                                fileId = childFile.id,
                                request = CopyFileRequest(name = childFile.name, parents = listOf(targetSubfolderId))
                            )

                            if (!copyRes.isSuccessful) {
                                val err = copyRes.errorBody()?.string() ?: "Drive returned HTTP ${copyRes.code()}"
                                Log.w("ClonerRepository", "Warning: Could not copy file ${childFile.name}: ${copyRes.code()}")
                                CloneLogManager.instance.log(
                                    taskId = taskId,
                                    level = LogLevel.ERROR,
                                    tag = "FAILED",
                                    message = "Failed to copy '${childFile.name}'",
                                    details = "HTTP ${copyRes.code()}: $err"
                                )
                                failedFilesList.add(
                                    FailedCloneFile(
                                        name = childFile.name,
                                        folderPath = currentFolderPath,
                                        size = fileSize,
                                        errorMessage = "HTTP ${copyRes.code()}: $err"
                                    )
                                )
                            } else {
                                copiedBytesAtomic.addAndGet(fileSize)
                                dailyQuotaManager.addClonedBytes(targetAccountId, fileSize)
                                existingNames.add(childFile.name)
                                CloneLogManager.instance.log(taskId, LogLevel.SUCCESS, "COPIED", "Cloned '${childFile.name}' (${formatBytes(fileSize)})")
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e // Allow CancellationException to propagate so cancellation halts immediately
                } catch (e: Exception) {
                    val err = e.message ?: "Failed to copy"
                    CloneLogManager.instance.log(taskId, LogLevel.ERROR, "ERROR", "Failed to clone file '${childFile.name}'", err)
                    Log.e("ClonerRepository", "Failed to clone file '${childFile.name}': $err", e)
                    failedFilesList.add(
                        FailedCloneFile(
                            name = childFile.name,
                            folderPath = currentFolderPath,
                            size = childFile.size ?: 0L,
                            errorMessage = err
                        )
                    )
                }
            }
        }.awaitAll()
    }

    private suspend fun executeCopyFileWithRateLimitRetry(
        authHeader: String,
        fileId: String,
        request: CopyFileRequest,
        maxRetries: Int = 4
    ): Response<DriveFileDto> {
        var delayMs = 1500L
        for (attempt in 1..maxRetries) {
            val res = retryWithNetworkBackoff {
                driveApiService.copyFile(authHeader, fileId, supportsAllDrives = true, request = request)
            }
            if (res.isSuccessful) {
                return res
            }
            val code = res.code()
            val errorBody = try { res.errorBody()?.string().orEmpty() } catch (_: Exception) { "" }
            val isRateLimit = code == 429 || (code == 403 && (
                    errorBody.contains("rateLimitExceeded", ignoreCase = true) ||
                            errorBody.contains("userRateLimitExceeded", ignoreCase = true) ||
                            errorBody.contains("quotaExceeded", ignoreCase = true)
                    ))

            if (isRateLimit && attempt < maxRetries) {
                Log.w("ClonerRepository", "Rate limit $code encountered on file $fileId. Exponential backoff for ${delayMs}ms (attempt $attempt/$maxRetries)...")
                delay(delayMs)
                delayMs *= 2
            } else {
                return res
            }
        }
        return retryWithNetworkBackoff { driveApiService.copyFile(authHeader, fileId, supportsAllDrives = true, request = request) }
    }

    private suspend fun <T> retryWithNetworkBackoff(
        maxAttempts: Int = 3,
        onWaitingNetwork: suspend (attempt: Int) -> Unit = {},
        block: suspend () -> T
    ): T {
        var delayMs = 1500L
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (e: Exception) {
                val isNetworkIssue = e is UnknownHostException ||
                        e is ConnectException ||
                        e is SocketTimeoutException ||
                        (e.message?.contains("Unable to resolve host", ignoreCase = true) == true)

                if (isNetworkIssue && attempt < maxAttempts) {
                    onWaitingNetwork(attempt)
                    delay(delayMs)
                    delayMs *= 2
                } else if (isNetworkIssue) {
                    throw IOException("Network connection unavailable. Please check your internet connection.", e)
                } else {
                    throw e
                }
            }
        }
        throw IOException("Operation timed out after retries.")
    }

    private fun toFriendlyErrorMessage(e: Throwable): String {
        return when (e) {
            is CancellationException -> "Transfer cancelled by user."
            is UnknownHostException -> "No internet connection. Please verify your network and retry."
            is SocketTimeoutException -> "Network timed out while communicating with Google Drive."
            is ConnectException -> "Could not connect to Google Drive servers. Please verify your connection."
            else -> {
                val raw = e.localizedMessage ?: e.message ?: "Unknown error"
                if (raw.contains("Unable to resolve host", ignoreCase = true)) {
                    "No internet connection. Please verify your network and retry."
                } else {
                    raw
                }
            }
        }
    }

    private suspend fun listDestinationNames(authHeader: String, folderId: String): Set<String> {
        return try {
            val names = HashSet<String>()
            var pageToken: String? = null
            do {
                val res = retryWithNetworkBackoff {
                    driveApiService.listFiles(
                        authHeader = authHeader,
                        query = "'$folderId' in parents and trashed = false",
                        fields = "files(name), nextPageToken",
                        pageSize = 1000,
                        pageToken = pageToken,
                        supportsAllDrives = true,
                        includeItemsFromAllDrives = true
                    )
                }
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    for (file in body.files.orEmpty()) {
                        names.add(file.name)
                    }
                    pageToken = body.nextPageToken
                } else {
                    break
                }
            } while (!pageToken.isNullOrEmpty())
            names
        } catch (e: Exception) {
            Log.w("ClonerRepository", "Error listing destination names in folder $folderId: ${e.message}")
            emptySet()
        }
    }

    private suspend fun findExistingItemInDestination(
        authHeader: String,
        name: String,
        parentFolderId: String,
        isFolder: Boolean? = null
    ): String? {
        return try {
            val escapedName = name.replace("'", "\\'")
            var q = "name = '$escapedName' and '$parentFolderId' in parents and trashed = false"
            if (isFolder == true) {
                q += " and mimeType = 'application/vnd.google-apps.folder'"
            } else if (isFolder == false) {
                q += " and mimeType != 'application/vnd.google-apps.folder'"
            }
            val res = driveApiService.listFiles(
                authHeader = authHeader,
                query = q,
                pageSize = 1,
                supportsAllDrives = true,
                includeItemsFromAllDrives = true
            )
            if (res.isSuccessful) {
                res.body()?.files?.firstOrNull()?.id
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("ClonerRepository", "Error checking existing item in destination: ${e.message}")
            null
        }
    }

    suspend fun clearFinishedTasks() {
        cloneTaskDao.clearCompletedTasks()
    }

    private fun formatSpeed(bytes: Long, seconds: Double): String {
        if (seconds <= 0 || bytes <= 0) return "0 MB/s"
        val bytesPerSec = bytes / seconds
        return formatSpeedFromBps(bytesPerSec)
    }

    private fun formatSpeedFromBps(bytesPerSec: Double): String {
        if (bytesPerSec <= 0) return "0 MB/s"
        val mbPerSec = bytesPerSec / (1024.0 * 1024.0)
        return if (mbPerSec >= 1000.0) {
            String.format(Locale.US, "%.1f GB/s", mbPerSec / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB/s", mbPerSec)
        }
    }

    private fun formatEta(remainingBytes: Long, bytesPerSec: Double): String {
        if (bytesPerSec <= 0 || remainingBytes <= 0) return "--"
        val etaSeconds = (remainingBytes / bytesPerSec).toLong()
        return formatEtaFromSeconds(etaSeconds)
    }

    private fun formatEtaFromSeconds(etaSec: Long): String {
        if (etaSec <= 0) return "00:00"
        val hours = etaSec / 3600
        val minutes = (etaSec % 3600) / 60
        val seconds = etaSec % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02dm %02ds", minutes, seconds)
        }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return String.format(Locale.US, "%.1f %s", value, units[digitGroups.coerceIn(0, units.size - 1)])
    }

    private fun CloneTaskEntity.toDomain() = CloneTask(
        id = id,
        sourceAccountId = sourceAccountId,
        sourceAccountEmail = sourceAccountEmail,
        targetAccountId = targetAccountId,
        targetAccountEmail = targetAccountEmail,
        sourceFileId = sourceFileId,
        sourceFileName = sourceFileName,
        sourceMimeType = sourceMimeType,
        isFolder = isFolder,
        skipSourcePermissionGrant = skipSourcePermissionGrant,
        targetFolderId = targetFolderId,
        targetFolderName = targetFolderName,
        status = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.PENDING),
        progressPercent = progressPercent,
        currentStepMessage = currentStepMessage,
        errorMessage = errorMessage,
        totalItems = totalItems,
        completedItems = completedItems,
        totalBytes = totalBytes,
        copiedBytes = copiedBytes,
        transferSpeed = transferSpeed,
        etaFormatted = etaFormatted,
        currentAction = currentAction,
        currentFile = currentFile,
        targetCreatedItemId = targetCreatedItemId,
        failedFilesJson = failedFilesJson,
        createdAt = createdAt,
        completedAt = completedAt
    )
}

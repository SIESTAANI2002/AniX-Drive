package com.animesh.anix.drive.data.download

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.animesh.anix.drive.data.local.dao.AccountDao
import com.animesh.anix.drive.data.local.dao.DownloadTaskDao
import com.animesh.anix.drive.data.local.entity.DownloadTaskEntity
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.canDownloadAsSelection
import com.animesh.anix.drive.worker.DownloadWorker
import com.animesh.anix.drive.worker.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed class DownloadFeedbackEvent {
    data class Started(val message: String) : DownloadFeedbackEvent()
    data class Failed(val message: String) : DownloadFeedbackEvent()
    data class ReadyToOpen(
        val task: DownloadTask,
        val isApkInstall: Boolean
    ) : DownloadFeedbackEvent()
}

class DownloadManager(
    private val context: Context,
    private val dao: DownloadTaskDao,
    private val tokenManager: TokenManager,
    private val workManager: WorkManager,
    private val notifications: NotificationHelper,
    private val settingsStore: DownloadSettingsStore = DownloadSettingsStore(context),
    private val accountDao: AccountDao? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueMutex = Mutex()
    private val dispatchedTaskIds = mutableSetOf<String>()
    private val autoOpenPrefs by lazy {
        context.applicationContext.getSharedPreferences(AUTO_OPEN_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _feedbackEvents = MutableSharedFlow<DownloadFeedbackEvent>(extraBufferCapacity = 16)
    val feedbackEvents: SharedFlow<DownloadFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val settings: StateFlow<DownloadSettings> = settingsStore.settings

    val tasks: StateFlow<List<DownloadTask>> = dao.observeAll()
        .map { tasks -> tasks.map(DownloadTaskEntity::toDownloadTask) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun updateLocationMode(mode: DownloadLocationMode) {
        settingsStore.setLocationMode(mode)
    }

    fun updateCustomFolder(uri: Uri, displayName: String?) {
        settingsStore.setCustomTree(uri, displayName)
    }

    fun updateMaxParallelDownloads(count: Int) {
        settingsStore.setMaxParallelDownloads(count)
        scope.launch { dispatchQueueSlots() }
    }

    fun updateTitleDisplayMode(mode: DownloadTitleDisplayMode) {
        settingsStore.setTitleDisplayMode(mode)
    }

    fun enqueueInBackground(item: DriveItem) {
        scope.launch {
            runCatching { enqueueInternal(item) }
                .onSuccess { fileName ->
                    _feedbackEvents.tryEmit(DownloadFeedbackEvent.Started("Downloading $fileName"))
                }
                .onFailure { error ->
                    _feedbackEvents.tryEmit(
                        DownloadFeedbackEvent.Failed(
                            error.localizedMessage ?: "Could not start download."
                        )
                    )
                }
        }
    }

    fun enqueueAllInBackground(items: List<DriveItem>) {
        scope.launch {
            enqueueAll(items)
                .onSuccess { count ->
                    val label = if (count == 1) {
                        "Downloading ${items.firstOrNull()?.name ?: "1 file"}"
                    } else {
                        "Downloading $count files"
                    }
                    _feedbackEvents.tryEmit(DownloadFeedbackEvent.Started(label))
                }
                .onFailure { error ->
                    _feedbackEvents.tryEmit(
                        DownloadFeedbackEvent.Failed(
                            error.localizedMessage ?: "Could not start downloads."
                        )
                    )
                }
        }
    }

    fun enqueueForExternalOpenInBackground(
        item: DriveItem,
        isApkInstall: Boolean = item.isApkFile()
    ) {
        scope.launch {
            runCatching {
                val resolved = DriveWorkspaceExport.resolve(item)
                val existingTasks = dao.getAllOnce()
                val existingActive = existingTasks.firstOrNull {
                    it.driveFileId == resolved.driveFileId &&
                        it.status in setOf(
                            DownloadStatus.QUEUED.name,
                            DownloadStatus.DOWNLOADING.name,
                            DownloadStatus.PAUSED.name
                        )
                }
                if (existingActive != null) {
                    markPendingAutoOpen(existingActive.id, isApkInstall)
                    if (existingActive.status == DownloadStatus.PAUSED.name) {
                        resume(existingActive.id)
                    }
                    return@runCatching Triple(existingActive.fileName, true, false)
                }
                val existingCompleted = existingTasks.firstOrNull {
                    it.driveFileId == resolved.driveFileId &&
                        it.status == DownloadStatus.COMPLETED.name &&
                        DownloadTargetStorage.targetExists(context, it.filePath)
                }
                if (existingCompleted != null) {
                    _feedbackEvents.tryEmit(
                        DownloadFeedbackEvent.ReadyToOpen(
                            task = existingCompleted.toDownloadTask(),
                            isApkInstall = isApkInstall
                        )
                    )
                    return@runCatching Triple(existingCompleted.fileName, false, true)
                }
                val (taskId, fileName) = enqueueInternalWithId(item)
                markPendingAutoOpen(taskId, isApkInstall)
                Triple(fileName, false, false)
            }.onSuccess { (fileName, alreadyActive, alreadyCompleted) ->
                if (!alreadyCompleted) {
                    val msg = when {
                        alreadyActive -> "$fileName is already in Downloads"
                        else -> "Downloading $fileName in Downloads"
                    }
                    _feedbackEvents.tryEmit(DownloadFeedbackEvent.Started(msg))
                }
            }.onFailure { error ->
                _feedbackEvents.tryEmit(
                    DownloadFeedbackEvent.Failed(
                        error.localizedMessage ?: "Could not start download."
                    )
                )
            }
        }
    }

    suspend fun enqueue(item: DriveItem): Result<Unit> = runCatching {
        enqueueInternal(item)
        Unit
    }

    private suspend fun enqueueInternal(item: DriveItem): String =
        enqueueInternalWithId(item).second

    private suspend fun enqueueInternalWithId(item: DriveItem): Pair<String, String> {
        require(!item.isFolder && !item.isSharedDriveRoot) { "Folders cannot be downloaded as a single file." }
        require(item.canDownload) { "You do not have permission to download this file." }

        if (item.isWorkerItem) {
            val activeWorker = accountDao?.getActiveAccount()
                ?.takeIf { it.sourceType == AccountSourceType.CLOUDFLARE_WORKER.name }
            val workerId = item.workerId?.takeIf { it.isNotBlank() }
                ?: activeWorker?.id
                ?: throw IllegalStateException("Select a Cloudflare Worker domain before downloading.")
            val workerEntity = accountDao?.getAccountById(workerId) ?: activeWorker
            val baseUrl = item.workerBaseUrl?.takeIf { it.isNotBlank() }
                ?: workerEntity?.workerBaseUrl
                ?: throw IllegalStateException("Cloudflare Worker domain URL is missing.")
            val actionUrl = CloudflareWorkerProtocol.buildFileActionUrl(
                baseUrl = baseUrl,
                fileId = item.targetOrSelfId,
                fileName = item.name,
                nodeIndex = item.workerNodeIndex ?: workerEntity?.workerLastNodeIndex,
                streamMode = false,
                includeTimeToken = false
            )
            val resolved = DriveWorkspaceExport.resolve(item)
            val currentSettings = settingsStore.current()
            val allocated = DownloadTargetStorage.allocateTarget(
                context = context,
                desiredFileName = resolved.outputFileName,
                mimeType = resolved.effectiveMimeType,
                settings = currentSettings,
                hasExistingPath = { path -> dao.hasFilePath(path) }
            )
            val id = UUID.randomUUID().toString()
            dao.insert(
                DownloadTaskEntity(
                    id = id,
                    driveFileId = resolved.driveFileId,
                    accountId = workerId,
                    fileName = allocated.fileName,
                    mimeType = resolved.effectiveMimeType,
                    filePath = allocated.filePath,
                    totalBytes = item.size.coerceAtLeast(0L),
                    directUrl = actionUrl,
                    workerId = workerId,
                    sourceType = AccountSourceType.CLOUDFLARE_WORKER.name
                )
            )
            dispatchQueueSlots()
            return id to allocated.fileName
        }

        val accountId = tokenManager.getActiveAccountEmail()
            ?: throw IllegalStateException("Connect a Google Drive account before downloading.")
        val resolved = DriveWorkspaceExport.resolve(item)
        val currentSettings = settingsStore.current()
        val allocated = DownloadTargetStorage.allocateTarget(
            context = context,
            desiredFileName = resolved.outputFileName,
            mimeType = resolved.effectiveMimeType,
            settings = currentSettings,
            hasExistingPath = { path -> dao.hasFilePath(path) }
        )
        val id = UUID.randomUUID().toString()
        dao.insert(
            DownloadTaskEntity(
                id = id,
                driveFileId = resolved.driveFileId,
                accountId = accountId,
                fileName = allocated.fileName,
                mimeType = resolved.effectiveMimeType,
                filePath = allocated.filePath,
                totalBytes = if (resolved.isExport) 0L else item.size.coerceAtLeast(0L)
            )
        )
        dispatchQueueSlots()
        return id to allocated.fileName
    }

    suspend fun enqueueAll(items: List<DriveItem>): Result<Int> = runCatching {
        require(items.isNotEmpty()) { "Select at least one file to download." }
        require(items.all { !it.isFolder && !it.isSharedDriveRoot }) {
            "Folders cannot be downloaded."
        }
        require(items.canDownloadAsSelection()) {
            "You do not have permission to download one or more selected files."
        }
        items.forEach { item ->
            enqueue(item).getOrThrow()
        }
        items.size
    }

    suspend fun pause(id: String) {
        val task = dao.getById(id) ?: return
        if (task.status == DownloadStatus.DOWNLOADING.name || task.status == DownloadStatus.QUEUED.name) {
            queueMutex.withLock {
                dispatchedTaskIds.remove(id)
            }
            dao.updateStatus(id, DownloadStatus.PAUSED.name, null)
            workManager.cancelUniqueWork(workName(id))
            notifications.notifyDownloadPaused(notificationId(id), task.fileName)
            dispatchQueueSlots()
        }
    }

    suspend fun resume(id: String) {
        val task = dao.getById(id) ?: return
        if (task.status in setOf(
                DownloadStatus.PAUSED.name,
                DownloadStatus.FAILED.name,
                DownloadStatus.CANCELLED.name
            )
        ) {
            dao.updateStatus(id, DownloadStatus.QUEUED.name, null)
            dispatchQueueSlots()
        }
    }

    suspend fun cancel(id: String) {
        val task = dao.getById(id) ?: return
        clearPendingAutoOpen(id)
        queueMutex.withLock {
            dispatchedTaskIds.remove(id)
        }
        workManager.cancelUniqueWork(workName(id))
        dao.updateStatus(id, DownloadStatus.CANCELLED.name, null)
        notifications.cancelNotification(notificationId(id))
        if (task.downloadedBytes == 0L) {
            DownloadTargetStorage.deleteTarget(context, task.filePath)
        }
        dispatchQueueSlots()
    }

    suspend fun delete(id: String) {
        val task = dao.getById(id) ?: return
        clearPendingAutoOpen(id)
        queueMutex.withLock {
            dispatchedTaskIds.remove(id)
        }
        workManager.cancelUniqueWork(workName(id))
        DownloadTargetStorage.deleteTarget(context, task.filePath)
        notifications.cancelNotification(notificationId(id))
        dao.delete(id)
        dispatchQueueSlots()
    }

    suspend fun pauseAll() {
        val activeTasks = dao.getAllOnce().filter {
            it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name
        }
        if (activeTasks.isEmpty()) return
        queueMutex.withLock {
            activeTasks.forEach { dispatchedTaskIds.remove(it.id) }
        }
        activeTasks.forEach { task ->
            dao.updateStatus(task.id, DownloadStatus.PAUSED.name, null)
            workManager.cancelUniqueWork(workName(task.id))
            notifications.notifyDownloadPaused(notificationId(task.id), task.fileName)
        }
        dispatchQueueSlots()
    }

    suspend fun resumeAll() {
        val resumableStatuses = setOf(
            DownloadStatus.PAUSED.name,
            DownloadStatus.FAILED.name,
            DownloadStatus.CANCELLED.name
        )
        val resumableTasks = dao.getAllOnce().filter { it.status in resumableStatuses }
        if (resumableTasks.isEmpty()) return
        resumableTasks.forEach { task ->
            dao.updateStatus(task.id, DownloadStatus.QUEUED.name, null)
        }
        dispatchQueueSlots()
    }

    suspend fun deleteAll(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        val tasksToDelete = dao.getAllOnce().filter { it.id in idSet }
        if (tasksToDelete.isEmpty()) return
        queueMutex.withLock {
            dispatchedTaskIds.removeAll(idSet)
        }
        tasksToDelete.forEach { task ->
            workManager.cancelUniqueWork(workName(task.id))
            DownloadTargetStorage.deleteTarget(context, task.filePath)
            notifications.cancelNotification(notificationId(task.id))
            dao.delete(task.id)
        }
        dispatchQueueSlots()
    }

    suspend fun onWorkerFinished(id: String) {
        queueMutex.withLock {
            dispatchedTaskIds.remove(id)
        }
        val latest = dao.getById(id)
        if (latest != null && latest.status == DownloadStatus.COMPLETED.name) {
            val isApkInstall = consumePendingAutoOpen(id)
            if (isApkInstall != null) {
                _feedbackEvents.tryEmit(
                    DownloadFeedbackEvent.ReadyToOpen(
                        task = latest.toDownloadTask(),
                        isApkInstall = isApkInstall
                    )
                )
            }
        }
        dispatchQueueSlots()
    }

    internal fun markPendingAutoOpen(taskId: String, isApkInstall: Boolean) {
        autoOpenPrefs.edit().putBoolean(taskId, isApkInstall).apply()
    }

    internal fun consumePendingAutoOpen(taskId: String): Boolean? {
        if (!autoOpenPrefs.contains(taskId)) return null
        val isApk = autoOpenPrefs.getBoolean(taskId, false)
        autoOpenPrefs.edit().remove(taskId).apply()
        return isApk
    }

    private fun clearPendingAutoOpen(taskId: String) {
        if (autoOpenPrefs.contains(taskId)) {
            autoOpenPrefs.edit().remove(taskId).apply()
        }
    }

    suspend fun dispatchQueueSlots() {
        val toDispatch = queueMutex.withLock {
            val allTasks = dao.getAllOnce()
            val byId = allTasks.associateBy { it.id }
            dispatchedTaskIds.removeAll { id ->
                val status = byId[id]?.status
                status != DownloadStatus.QUEUED.name
            }
            val downloadingCount = allTasks.count { it.status == DownloadStatus.DOWNLOADING.name }
            val busySlots = downloadingCount + dispatchedTaskIds.size
            val limit = settingsStore.current().sanitizedMaxParallel
            val availableSlots = (limit - busySlots).coerceAtLeast(0)
            if (availableSlots == 0) {
                emptyList()
            } else {
                allTasks
                    .asSequence()
                    .filter { it.status == DownloadStatus.QUEUED.name && it.id !in dispatchedTaskIds }
                    .take(availableSlots)
                    .map { it.id }
                    .toList()
                    .also { selected -> dispatchedTaskIds.addAll(selected) }
            }
        }
        toDispatch.forEach { id ->
            enqueueWork(id)
        }
    }

    fun notificationId(id: String): Int = NOTIFICATION_ID_BASE + (id.hashCode() and 0x7fffffff) % 100_000

    private fun enqueueWork(id: String) {
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(Data.Builder().putString(DownloadWorker.KEY_DOWNLOAD_ID, id).build())
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        workManager.enqueueUniqueWork(workName(id), ExistingWorkPolicy.REPLACE, request)
    }

    private fun workName(id: String) = "drive_download_$id"

    companion object {
        private const val NOTIFICATION_ID_BASE = 20_000
        private const val AUTO_OPEN_PREFS_NAME = "download_auto_open_prefs"
    }
}

package com.animesh.anix.drive.data.upload

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.animesh.anix.drive.data.remote.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class UploadManager(
    private val context: Context,
    private val tokenManager: TokenManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _tasks = MutableStateFlow<List<UploadTask>>(emptyList())
    val tasks: StateFlow<List<UploadTask>> = _tasks.asStateFlow()

    private val _maxConcurrent = MutableStateFlow(1) // Default 1 by 1 as requested
    val maxConcurrent: StateFlow<Int> = _maxConcurrent.asStateFlow()

    private val _uploadCompletedEvent = MutableSharedFlow<UploadTask>(extraBufferCapacity = 64)
    val uploadCompletedEvent: SharedFlow<UploadTask> = _uploadCompletedEvent.asSharedFlow()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var isNetworkAvailable = true

    init {
        setupNetworkCallback()
    }

    private fun setupNetworkCallback() {
        try {
            val builder = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            connectivityManager?.registerNetworkCallback(
                builder.build(),
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        isNetworkAvailable = true
                        Log.d("UploadManager", "Network available - checking waiting tasks")
                        scope.launch {
                            resumeWaitingTasks()
                        }
                    }

                    override fun onLost(network: Network) {
                        isNetworkAvailable = false
                        Log.d("UploadManager", "Network lost - pausing active uploads")
                        scope.launch {
                            pauseForNetwork()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("UploadManager", "Could not register network callback: ${e.message}")
        }
    }

    fun setMaxConcurrent(count: Int) {
        val safeCount = count.coerceIn(1, 4)
        _maxConcurrent.value = safeCount
        dispatchNext()
    }

    fun enqueueUploads(
        uris: List<Uri>,
        targetFolderId: String,
        targetFolderName: String,
        targetAccountId: String? = null,
        targetAccountEmail: String? = null
    ) {
        val newTasks = uris.map { uri ->
            val (name, size) = queryFileInfo(uri)
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            UploadTask(
                uri = uri,
                fileName = name,
                fileSize = size,
                mimeType = mime,
                targetFolderId = if (targetFolderId.isNotBlank()) targetFolderId else "root",
                targetFolderName = if (targetFolderName.isNotBlank()) targetFolderName else "Current folder",
                status = UploadStatus.QUEUED,
                targetAccountId = targetAccountId?.takeIf { it.isNotBlank() },
                targetAccountEmail = targetAccountEmail?.takeIf { it.isNotBlank() }
            )
        }

        _tasks.update { it + newTasks }
        dispatchNext()
    }

    fun pauseUpload(taskId: String) {
        val job = activeJobs.remove(taskId)
        job?.cancel()
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) task.copy(status = UploadStatus.PAUSED, speedBps = 0L) else task
            }
        }
        dispatchNext()
    }

    fun resumeUpload(taskId: String) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) task.copy(status = UploadStatus.QUEUED, errorMessage = null) else task
            }
        }
        dispatchNext()
    }

    fun cancelUpload(taskId: String) {
        val job = activeJobs.remove(taskId)
        job?.cancel()
        _tasks.update { list ->
            list.filterNot { it.id == taskId }
        }
        dispatchNext()
    }

    fun retryUpload(taskId: String) {
        resumeUpload(taskId)
    }

    fun pauseAll() {
        val activeIds = activeJobs.keys.toList()
        activeIds.forEach { pauseUpload(it) }
        _tasks.update { list ->
            list.map {
                if (it.status == UploadStatus.QUEUED || it.status == UploadStatus.UPLOADING) {
                    it.copy(status = UploadStatus.PAUSED, speedBps = 0L)
                } else it
            }
        }
    }

    fun resumeAll() {
        _tasks.update { list ->
            list.map {
                if (it.status == UploadStatus.PAUSED || it.status == UploadStatus.FAILED || it.status == UploadStatus.WAITING_FOR_NETWORK) {
                    it.copy(status = UploadStatus.QUEUED, errorMessage = null)
                } else it
            }
        }
        dispatchNext()
    }

    fun clearCompleted() {
        _tasks.update { list ->
            list.filterNot { it.status == UploadStatus.COMPLETED || it.status == UploadStatus.CANCELLED }
        }
    }

    private fun pauseForNetwork() {
        val activeTaskIds = activeJobs.keys.toList()
        activeTaskIds.forEach { id ->
            val job = activeJobs.remove(id)
            job?.cancel()
            _tasks.update { list ->
                list.map {
                    if (it.id == id) it.copy(status = UploadStatus.WAITING_FOR_NETWORK, speedBps = 0L) else it
                }
            }
        }
    }

    private fun resumeWaitingTasks() {
        _tasks.update { list ->
            list.map {
                if (it.status == UploadStatus.WAITING_FOR_NETWORK) it.copy(status = UploadStatus.QUEUED) else it
            }
        }
        dispatchNext()
    }

    @Synchronized
    private fun dispatchNext() {
        if (!isNetworkAvailable) return

        val currentRunning = _tasks.value.count { it.status == UploadStatus.UPLOADING }
        val max = _maxConcurrent.value
        val slotsAvailable = (max - currentRunning).coerceAtLeast(0)

        if (slotsAvailable <= 0) return

        val queuedTasks = _tasks.value.filter { it.status == UploadStatus.QUEUED }.take(slotsAvailable)
        for (task in queuedTasks) {
            startUploadTask(task)
        }
    }

    private fun startUploadTask(task: UploadTask) {
        _tasks.update { list ->
            list.map { if (it.id == task.id) it.copy(status = UploadStatus.UPLOADING, errorMessage = null) else it }
        }

        val job = scope.launch {
            try {
                executeUpload(task.id)
            } catch (e: Exception) {
                Log.e("UploadManager", "Task ${task.id} unexpected error", e)
            } finally {
                activeJobs.remove(task.id)
                dispatchNext()
            }
        }
        activeJobs[task.id] = job
    }

    private suspend fun executeUpload(taskId: String) {
        val currentTask = _tasks.value.find { it.id == taskId } ?: return
        if (currentTask.status != UploadStatus.UPLOADING) return

        val authResult = currentTask.targetAccountId
            ?.takeIf { it.isNotBlank() }
            ?.let { tokenManager.getValidBearerHeader(it) }
            ?: tokenManager.getActiveBearerHeader()
        if (authResult.isFailure) {
            failTask(taskId, "Authentication missing")
            return
        }
        val authHeader = authResult.getOrThrow()

        // 1. Initiate or reuse Resumable Upload Session URL
        var sessionUrl = currentTask.resumableSessionUrl
        if (sessionUrl.isNullOrBlank()) {
            val initResult = initiateResumableSession(currentTask, authHeader)
            if (initResult.isFailure) {
                val err = initResult.exceptionOrNull()?.message ?: "Failed to initiate session"
                if (err.contains("network", ignoreCase = true) || !isNetworkAvailable) {
                    markWaitingForNetwork(taskId)
                } else {
                    failTask(taskId, err)
                }
                return
            }
            sessionUrl = initResult.getOrThrow()
            _tasks.update { list ->
                list.map { if (it.id == taskId) it.copy(resumableSessionUrl = sessionUrl) else it }
            }
        }

        // 2. Query already uploaded bytes (if resuming)
        val startOffset = queryUploadedOffset(sessionUrl, currentTask.fileSize)

        // 3. Upload file content in chunks
        uploadChunks(taskId, sessionUrl, currentTask, startOffset)
    }

    private fun initiateResumableSession(task: UploadTask, authHeader: String): Result<String> {
        return try {
            val targetFolder = if (task.targetFolderId.isNotBlank() && task.targetFolderId != "root") task.targetFolderId else "root"
            val parentsJson = if (targetFolder == "root") "[]" else "[\"$targetFolder\"]"
            val metadataJson = """{"name":${JSONObject.quote(task.fileName)},"parents":$parentsJson}"""

            val requestBuilder = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&supportsAllDrives=true")
                .header("Authorization", authHeader)
                .header("X-Upload-Content-Type", task.mimeType)
                .post(metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaTypeOrNull()))

            if (task.fileSize > 0) {
                requestBuilder.header("X-Upload-Content-Length", task.fileSize.toString())
            }

            val response = okHttpClient.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful || response.code == 200 || response.code == 201) {
                val location = response.header("Location")
                if (!location.isNullOrBlank()) {
                    Result.success(location)
                } else {
                    Result.failure(Exception("No Location header returned"))
                }
            } else {
                Result.failure(Exception("Session init failed: HTTP ${response.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryUploadedOffset(sessionUrl: String, totalSize: Long): Long {
        if (totalSize <= 0) return 0L
        return try {
            val request = Request.Builder()
                .url(sessionUrl)
                .put(ByteArray(0).toRequestBody(null))
                .header("Content-Range", "bytes */$totalSize")
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (response.code == 308) {
                val range = response.header("Range") // e.g. "bytes=0-1048575"
                if (!range.isNullOrBlank() && range.startsWith("bytes=0-")) {
                    val endByte = range.substringAfter("bytes=0-").toLongOrNull()
                    if (endByte != null) endByte + 1L else 0L
                } else {
                    0L
                }
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    private suspend fun uploadChunks(
        taskId: String,
        sessionUrl: String,
        task: UploadTask,
        initialOffset: Long
    ) {
        val totalSize = task.fileSize
        val chunkSize = 512 * 1024 // 512 KB per chunk (Google Drive requires multiple of 256KB)
        var offset = initialOffset

        var inputStream: InputStream? = null
        try {
            inputStream = context.contentResolver.openInputStream(task.uri)
            if (inputStream == null) {
                failTask(taskId, "Could not open file input stream")
                return
            }

            // Skip already uploaded bytes
            if (offset > 0) {
                var skipped = 0L
                while (skipped < offset) {
                    val s = inputStream.skip(offset - skipped)
                    if (s <= 0) break
                    skipped += s
                }
            }

            val buffer = ByteArray(chunkSize)
            var lastTime = System.currentTimeMillis()
            var bytesSinceLastTime = 0L

            while (true) {
                // Check if task is still in UPLOADING state
                val state = _tasks.value.find { it.id == taskId }?.status
                if (state != UploadStatus.UPLOADING) {
                    Log.d("UploadManager", "Task $taskId no longer UPLOADING, current state: $state")
                    return
                }

                if (!isNetworkAvailable) {
                    markWaitingForNetwork(taskId)
                    return
                }

                val bytesRead = readFully(inputStream, buffer)
                if (bytesRead <= 0) {
                    // Reached end of file
                    break
                }

                val chunkStart = offset
                val chunkEnd = offset + bytesRead - 1L
                val totalStr = if (totalSize > 0) totalSize.toString() else "*"
                val contentRange = "bytes $chunkStart-$chunkEnd/$totalStr"

                val chunkBody = buffer.toRequestBody(null, 0, bytesRead)
                val request = Request.Builder()
                    .url(sessionUrl)
                    .put(chunkBody)
                    .header("Content-Length", bytesRead.toString())
                    .header("Content-Range", contentRange)
                    .build()

                val callStart = System.currentTimeMillis()
                val response = try {
                    okHttpClient.newCall(request).execute()
                } catch (e: IOException) {
                    if (!isNetworkAvailable) {
                        markWaitingForNetwork(taskId)
                    } else {
                        failTask(taskId, "Network interrupted: ${e.message}")
                    }
                    return
                }

                offset += bytesRead
                bytesSinceLastTime += bytesRead
                val now = System.currentTimeMillis()
                val durationMs = now - lastTime

                var currentSpeed = 0L
                var eta = 0L
                if (durationMs >= 500) {
                    currentSpeed = (bytesSinceLastTime * 1000L) / durationMs
                    val remainingBytes = if (totalSize > offset) totalSize - offset else 0L
                    if (currentSpeed > 0) {
                        eta = remainingBytes / currentSpeed
                    }
                    lastTime = now
                    bytesSinceLastTime = 0L
                }

                val currentProgress = if (totalSize > 0) (offset.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f) else 0.5f

                _tasks.update { list ->
                    list.map {
                        if (it.id == taskId) {
                            it.copy(
                                bytesUploaded = offset,
                                progress = currentProgress,
                                speedBps = if (currentSpeed > 0) currentSpeed else it.speedBps,
                                etaSeconds = eta
                            )
                        } else it
                    }
                }

                if (response.code == 200 || response.code == 201) {
                    // Upload Completed!
                    completeTask(taskId, offset, totalSize)
                    return
                } else if (response.code == 308) {
                    // Resume Incomplete - normal response for intermediate chunk
                    continue
                } else {
                    failTask(taskId, "Google Drive error HTTP ${response.code}")
                    return
                }
            }

            // In case totalSize was 0 bytes:
            completeTask(taskId, offset, totalSize)
        } catch (e: Exception) {
            failTask(taskId, e.message ?: "Upload failed")
        } finally {
            try {
                inputStream?.close()
            } catch (_: Exception) {}
        }
    }

    private fun readFully(inputStream: InputStream, buffer: ByteArray): Int {
        var totalRead = 0
        while (totalRead < buffer.size) {
            val r = inputStream.read(buffer, totalRead, buffer.size - totalRead)
            if (r == -1) break
            totalRead += r
        }
        return totalRead
    }

    private fun completeTask(taskId: String, finalBytes: Long, totalSize: Long) {
        val completedTask = _tasks.value.find { it.id == taskId }?.copy(
            status = UploadStatus.COMPLETED,
            bytesUploaded = if (totalSize > 0) totalSize else finalBytes,
            progress = 1f,
            speedBps = 0L,
            etaSeconds = 0L
        )

        _tasks.update { list ->
            list.map {
                if (it.id == taskId) completedTask ?: it else it
            }
        }

        if (completedTask != null) {
            _uploadCompletedEvent.tryEmit(completedTask)
        }
        dispatchNext()
    }

    private fun failTask(taskId: String, error: String) {
        _tasks.update { list ->
            list.map {
                if (it.id == taskId) it.copy(status = UploadStatus.FAILED, errorMessage = error, speedBps = 0L) else it
            }
        }
        dispatchNext()
    }

    private fun markWaitingForNetwork(taskId: String) {
        _tasks.update { list ->
            list.map {
                if (it.id == taskId) it.copy(status = UploadStatus.WAITING_FOR_NETWORK, speedBps = 0L) else it
            }
        }
    }

    private fun queryFileInfo(uri: Uri): Pair<String, Long> {
        var fileName = "file_${System.currentTimeMillis()}"
        var fileSize = -1L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) cursor.getString(nameIndex)?.let { fileName = it }
                    if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
                }
            }
        } catch (e: Exception) {
            Log.w("UploadManager", "Failed to query file info: ${e.message}")
        }
        return Pair(fileName, fileSize)
    }
}

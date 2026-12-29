package com.animesh.anix.drive.data.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class LogLevel {
    INFO,    // Cyan / Gray
    SUCCESS, // Green
    WARN,    // Yellow / Amber
    ERROR    // Red
}

data class CloneLogEntry(
    val id: Long,
    val taskId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val tag: String,
    val message: String,
    val details: String? = null
)

class CloneLogManager {

    companion object {
        const val MAX_LOGS_PER_TASK = 1000

        val instance: CloneLogManager by lazy { CloneLogManager() }
    }

    private val idCounter = AtomicLong(1L)
    private val taskLogsMap = ConcurrentHashMap<String, MutableStateFlow<List<CloneLogEntry>>>()

    fun getLogsFlow(taskId: String): StateFlow<List<CloneLogEntry>> {
        return taskLogsMap.getOrPut(taskId) { MutableStateFlow(emptyList()) }.asStateFlow()
    }

    fun getLogs(taskId: String): List<CloneLogEntry> {
        return taskLogsMap[taskId]?.value ?: emptyList()
    }

    fun log(taskId: String, level: LogLevel, tag: String, message: String, details: String? = null) {
        val entry = CloneLogEntry(
            id = idCounter.getAndIncrement(),
            taskId = taskId,
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message,
            details = details
        )

        val flow = taskLogsMap.getOrPut(taskId) { MutableStateFlow(emptyList()) }
        synchronized(flow) {
            val currentList = flow.value
            val updated = if (currentList.size >= MAX_LOGS_PER_TASK) {
                currentList.drop(currentList.size - MAX_LOGS_PER_TASK + 1) + entry
            } else {
                currentList + entry
            }
            flow.value = updated
        }
    }

    fun clearLogs(taskId: String) {
        taskLogsMap[taskId]?.value = emptyList()
    }
}

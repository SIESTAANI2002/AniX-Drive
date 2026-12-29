package com.animesh.anix.drive.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

enum class RecentSourceKind(val label: String) {
    OFFLINE("Offline"),
    GOOGLE_DRIVE("Online Drive"),
    WORKER_NODE("Worker Node");

    companion object {
        fun fromStorage(raw: String?): RecentSourceKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOOGLE_DRIVE
    }
}

@Entity(tableName = "recent_views")
data class RecentViewEntity(
    @PrimaryKey val entryKey: String,
    val sourceKind: String,
    val fileName: String,
    val mimeType: String,
    val fileExtension: String = "",
    val fileCategory: String = DriveFileType.OTHER.name,
    val sizeBytes: Long = 0L,
    val lastViewedAtMs: Long = System.currentTimeMillis(),
    val viewCount: Int = 1,
    val localUri: String? = null,
    val isFromDownloads: Boolean = false,
    val driveFileId: String? = null,
    val driveAccountId: String? = null,
    val driveAccountEmail: String? = null,
    val driveAccountDisplayName: String? = null,
    val workerId: String? = null,
    val workerLabel: String? = null,
    val workerBaseUrl: String? = null,
    val workerNodeIndex: Int? = null,
    val workerPath: String? = null,
    val shortcutTargetId: String? = null,
    val shortcutTargetMimeType: String? = null,
    val webViewLink: String? = null,
    val thumbnailLink: String? = null,
    val canDownload: Boolean = false,
    val canCopy: Boolean = false,
    val fallbackCachePath: String? = null
) {
    val parsedSourceKind: RecentSourceKind
        get() = RecentSourceKind.fromStorage(sourceKind)

    val parsedFileType: DriveFileType
        get() = runCatching { DriveFileType.valueOf(fileCategory) }
            .getOrElse { DriveItem(id = entryKey, name = fileName, mimeType = mimeType).fileType }

    val formattedSize: String
        get() {
            if (sizeBytes <= 0L) return "--"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (log10(sizeBytes.toDouble()) / log10(1024.0))
                .toInt()
                .coerceIn(0, units.lastIndex)
            return DecimalFormat("#,##0.#").format(sizeBytes / 1024.0.pow(digitGroups.toDouble())) + " " + units[digitGroups]
        }

    val driveFilterKey: String?
        get() = if (parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE) {
            driveAccountEmail?.takeIf { it.isNotBlank() }
                ?: driveAccountDisplayName?.takeIf { it.isNotBlank() }
                ?: driveAccountId?.takeIf { it.isNotBlank() }
        } else null

    val workerFilterKey: String?
        get() = if (parsedSourceKind == RecentSourceKind.WORKER_NODE) {
            val hostOrName = workerLabel?.takeIf { it.isNotBlank() }
                ?: workerBaseUrl?.substringAfter("://")?.substringBefore('/')?.takeIf { it.isNotBlank() }
                ?: "Worker"
            if (workerNodeIndex != null) "$hostOrName · Node $workerNodeIndex" else hostOrName
        } else null

    val originBadgeLabel: String
        get() = when (parsedSourceKind) {
            RecentSourceKind.OFFLINE -> if (isFromDownloads) "Offline · Downloads" else "Offline · Device"
            RecentSourceKind.WORKER_NODE -> workerFilterKey ?: "Worker Node"
            RecentSourceKind.GOOGLE_DRIVE -> driveAccountEmail?.takeIf { it.isNotBlank() }
                ?: driveAccountDisplayName?.takeIf { it.isNotBlank() }
                ?: "Google Drive"
        }

    fun toDriveItem(): DriveItem = DriveItem(
        id = driveFileId ?: entryKey,
        name = fileName,
        mimeType = mimeType,
        size = sizeBytes,
        thumbnailLink = thumbnailLink,
        webViewLink = webViewLink,
        canCopy = canCopy,
        canDownload = canDownload,
        shortcutTargetId = shortcutTargetId,
        shortcutTargetMimeType = shortcutTargetMimeType,
        ownerEmail = driveAccountEmail,
        ownerDisplayName = driveAccountDisplayName,
        workerId = workerId,
        workerPath = workerPath,
        workerNodeIndex = workerNodeIndex,
        workerBaseUrl = workerBaseUrl
    )

    companion object {
        fun buildOfflineKey(uriString: String): String = "offline:$uriString"

        fun buildDriveKey(accountId: String?, targetFileId: String): String =
            "drive:${accountId.orEmpty()}:$targetFileId"

        fun buildWorkerKey(workerId: String?, baseUrl: String?, nodeIndex: Int?, fileId: String): String =
            "worker:${workerId.orEmpty()}:${baseUrl.orEmpty()}:${nodeIndex ?: -1}:$fileId"

        fun normalizeExtension(fileName: String): String =
            if (fileName.contains('.')) fileName.substringAfterLast('.').lowercase(Locale.ROOT) else ""
    }
}

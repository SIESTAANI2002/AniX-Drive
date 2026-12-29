package com.animesh.anix.drive.ui.player

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import java.io.File
import java.io.Serializable
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

enum class VideoLaunchOrigin {
    DRIVE,
    DOWNLOADS,
    EXTERNAL_FILE
}

data class VideoPlaylistEntry(
    val id: String,
    val targetOrSelfId: String,
    val name: String,
    val mimeType: String,
    val shortcutTargetMimeType: String? = null,
    val size: Long = 0L,
    val canDownload: Boolean = false,
    val localUriString: String? = null,
    val isDriveItem: Boolean = true,
    val launchOrigin: VideoLaunchOrigin = VideoLaunchOrigin.DRIVE,
    val thumbnailLink: String? = null,
    val workerId: String? = null,
    val workerBaseUrl: String? = null,
    val workerNodeIndex: Int? = null
) : Serializable {
    val showExternalOpenButton: Boolean
        get() = launchOrigin != VideoLaunchOrigin.EXTERNAL_FILE

    val formattedSize: String
        get() {
            if (size <= 0L) return "--"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (log10(size.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
            return DecimalFormat("#,##0.#").format(size / 1024.0.pow(digitGroups.toDouble())) + " " + units[digitGroups]
        }

    fun toDriveItem(): DriveItem = DriveItem(
        id = id,
        name = name,
        mimeType = mimeType,
        size = size,
        canDownload = canDownload,
        shortcutTargetId = if (targetOrSelfId != id) targetOrSelfId else null,
        shortcutTargetMimeType = shortcutTargetMimeType,
        thumbnailLink = thumbnailLink,
        workerId = workerId,
        workerBaseUrl = workerBaseUrl,
        workerNodeIndex = workerNodeIndex
    )

    companion object {
        fun fromDriveItem(item: DriveItem): VideoPlaylistEntry = VideoPlaylistEntry(
            id = item.id,
            targetOrSelfId = item.targetOrSelfId,
            name = item.name,
            mimeType = item.mimeType,
            shortcutTargetMimeType = item.shortcutTargetMimeType,
            size = item.size,
            canDownload = item.canDownload,
            localUriString = null,
            isDriveItem = true,
            launchOrigin = VideoLaunchOrigin.DRIVE,
            thumbnailLink = item.thumbnailLink,
            workerId = item.workerId,
            workerBaseUrl = item.workerBaseUrl,
            workerNodeIndex = item.workerNodeIndex
        )
    }
}

data class VideoPlaylistState(
    val entries: List<VideoPlaylistEntry>,
    val currentIndex: Int = 0
) {
    val currentEntry: VideoPlaylistEntry?
        get() = entries.getOrNull(currentIndex)

    val hasPrevious: Boolean
        get() = currentIndex > 0

    val hasNext: Boolean
        get() = currentIndex in 0 until entries.lastIndex

    fun previous(): VideoPlaylistState =
        if (hasPrevious) copy(currentIndex = currentIndex - 1) else this

    fun next(): VideoPlaylistState =
        if (hasNext) copy(currentIndex = currentIndex + 1) else this
}

object VideoPlaylistBuilder {
    private val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "flv", "3gp", "ts", "m4v", "wmv", "mpg", "mpeg"
    )

    fun isVideoExtension(extension: String?): Boolean =
        !extension.isNullOrBlank() && extension.lowercase(Locale.ROOT) in VIDEO_EXTENSIONS

    fun fromDriveSelection(
        clickedItem: DriveItem,
        folderItems: List<DriveItem>
    ): VideoPlaylistState {
        val clickedEntry = VideoPlaylistEntry.fromDriveItem(clickedItem)
        val siblings = folderItems
            .filter { !it.isFolder && it.fileType == DriveFileType.VIDEO }
            .map { VideoPlaylistEntry.fromDriveItem(it) }
            .distinctBy { it.id }

        if (siblings.isEmpty()) {
            return VideoPlaylistState(entries = listOf(clickedEntry), currentIndex = 0)
        }
        val idx = siblings.indexOfFirst { it.id == clickedItem.id }
        return if (idx >= 0) {
            VideoPlaylistState(entries = siblings, currentIndex = idx)
        } else {
            VideoPlaylistState(entries = listOf(clickedEntry) + siblings, currentIndex = 0)
        }
    }

    fun fromExternalIntent(context: Context, intent: Intent?): VideoPlaylistState? {
        if (intent == null) return null
        val uri = intent.data ?: return null
        val mimeType = intent.type?.takeIf { it.isNotBlank() }
            ?: context.contentResolver.getType(uri)
            ?: "video/*"
        var resolvedName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Video"
        var resolvedSize = 0L

        if (uri.scheme == "content") {
            runCatching {
                val cursor: Cursor? = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )
                cursor?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { resolvedName = it }
                        }
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !c.isNull(sizeIdx)) {
                            resolvedSize = c.getLong(sizeIdx).coerceAtLeast(0L)
                        }
                    }
                }
            }
        } else if (uri.scheme == "file") {
            val filePath = uri.path
            if (!filePath.isNullOrBlank()) {
                val file = File(filePath)
                if (file.name.isNotBlank()) resolvedName = file.name
                if (file.isFile) resolvedSize = file.length().coerceAtLeast(0L)

                val siblingFiles = runCatching {
                    file.parentFile?.listFiles()
                        ?.filter { it.isFile && isVideoExtension(it.extension) }
                        ?.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                        .orEmpty()
                }.getOrDefault(emptyList())

                if (siblingFiles.isNotEmpty()) {
                    val entries = siblingFiles.map { sibling ->
                        VideoPlaylistEntry(
                            id = sibling.absolutePath,
                            targetOrSelfId = sibling.absolutePath,
                            name = sibling.name,
                            mimeType = mimeType,
                            size = sibling.length().coerceAtLeast(0L),
                            canDownload = false,
                            localUriString = Uri.fromFile(sibling).toString(),
                            isDriveItem = false,
                            launchOrigin = VideoLaunchOrigin.EXTERNAL_FILE
                        )
                    }
                    val idx = entries.indexOfFirst { it.id == file.absolutePath }
                    if (idx >= 0) {
                        return VideoPlaylistState(entries = entries, currentIndex = idx)
                    }
                }
            }
        }

        val entry = VideoPlaylistEntry(
            id = uri.toString(),
            targetOrSelfId = uri.toString(),
            name = resolvedName,
            mimeType = mimeType,
            size = resolvedSize,
            canDownload = false,
            localUriString = uri.toString(),
            isDriveItem = false,
            launchOrigin = VideoLaunchOrigin.EXTERNAL_FILE
        )
        return VideoPlaylistState(entries = listOf(entry), currentIndex = 0)
    }
}

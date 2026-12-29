package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.repository.ZipEntryItem
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.log10
import kotlin.math.pow

sealed class ViewerDocumentSource {
    abstract val displayName: String
    abstract val effectiveMimeType: String
    abstract val extension: String
    abstract val fileType: DriveFileType
    abstract val sizeBytes: Long
    abstract val canDownload: Boolean
    abstract val canShareOrClone: Boolean

    val formattedSize: String
        get() {
            if (sizeBytes <= 0L) return "--"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (log10(sizeBytes.toDouble()) / log10(1024.0))
                .toInt()
                .coerceIn(0, units.lastIndex)
            return DecimalFormat("#,##0.#").format(sizeBytes / 1024.0.pow(digitGroups.toDouble())) + " " + units[digitGroups]
        }

    data class DriveSource(
        val item: DriveItem
    ) : ViewerDocumentSource() {
        override val displayName: String get() = item.name
        override val effectiveMimeType: String
            get() = DriveWorkspaceExport.resolveEffectiveMimeType(
                mimeType = item.mimeType,
                shortcutTargetMimeType = item.shortcutTargetMimeType
            )
        override val extension: String get() = item.fileExtension
        override val fileType: DriveFileType get() = item.fileType
        override val sizeBytes: Long get() = item.size
        override val canDownload: Boolean get() = !item.isFolder && !item.isSharedDriveRoot && item.canDownload
        override val canShareOrClone: Boolean get() = !item.isWorkerItem
        val targetDriveFileId: String get() = item.targetOrSelfId
        val isGoogleWorkspaceDoc: Boolean
            get() = DriveWorkspaceExport.isGoogleWorkspaceMimeType(effectiveMimeType)
        val canUpdateExistingInDrive: Boolean
            get() = !isGoogleWorkspaceDoc && !item.isWorkerItem
    }

    data class LocalSource(
        val uri: Uri,
        override val displayName: String,
        val mimeType: String,
        override val sizeBytes: Long,
        val canOverwriteInPlace: Boolean,
        val isFromDownloads: Boolean = false
    ) : ViewerDocumentSource() {
        override val effectiveMimeType: String get() = mimeType
        override val extension: String
            get() = if (displayName.contains('.')) {
                displayName.substringAfterLast('.').lowercase(Locale.ROOT)
            } else {
                ""
            }
        override val fileType: DriveFileType
            get() = classifyFileType(displayName, mimeType)
        override val canDownload: Boolean get() = false
        override val canShareOrClone: Boolean get() = false
    }

    companion object {
        fun classifyFileType(name: String, mimeType: String): DriveFileType {
            return DriveItem(
                id = "local",
                name = name,
                mimeType = mimeType
            ).fileType
        }

        fun resolveFromIntent(context: Context, intent: Intent?): LocalSource? {
            if (intent == null) return null
            val uri = intent.data ?: return null
            val rawMime = intent.type?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: context.contentResolver.getType(uri)
                ?: ""

            var name = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Document"
            var size = 0L

            when (uri.scheme?.lowercase(Locale.ROOT)) {
                "content" -> {
                    runCatching {
                        context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx >= 0) {
                                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                                }
                                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                    size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                                }
                            }
                        }
                    }
                    if (size <= 0L) {
                        size = runCatching {
                            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                                pfd.statSize.coerceAtLeast(0L)
                            }
                        }.getOrNull() ?: 0L
                    }
                }
                "file" -> {
                    val path = uri.path
                    if (!path.isNullOrBlank()) {
                        val file = File(path)
                        if (file.name.isNotBlank()) name = file.name
                        if (file.isFile) size = file.length().coerceAtLeast(0L)
                    }
                }
            }

            val ext = if (name.contains('.')) name.substringAfterLast('.').lowercase(Locale.ROOT) else ""
            val resolvedMime = rawMime.ifBlank {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    ?: fallbackMimeTypeForExtension(ext)
                    ?: "*/*"
            }

            val canWrite = checkUriWritable(context, uri)
            val fromDownloads = intent.getBooleanExtra(EXTRA_FROM_DOWNLOADS, false)

            return LocalSource(
                uri = uri,
                displayName = name,
                mimeType = resolvedMime,
                sizeBytes = size,
                canOverwriteInPlace = canWrite,
                isFromDownloads = fromDownloads
            )
        }

        fun checkUriWritable(context: Context, uri: Uri): Boolean {
            return when (uri.scheme?.lowercase(Locale.ROOT)) {
                "file" -> uri.path?.let { File(it).canWrite() } ?: false
                "content" -> {
                    if (uri.authority == "${context.packageName}.fileprovider") {
                        return true
                    }
                    runCatching {
                        context.contentResolver.openFileDescriptor(uri, "rw")?.use { true } ?: false
                    }.getOrElse {
                        runCatching {
                            context.contentResolver.openFileDescriptor(uri, "w")?.use { true } ?: false
                        }.getOrDefault(false)
                    }
                }
                else -> false
            }
        }

        fun fallbackMimeTypeForExtension(ext: String): String? = when (ext.lowercase(Locale.ROOT)) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "heic" -> "image/heic"
            "heif" -> "image/heif"
            "txt", "log", "md", "markdown", "ini", "conf", "cfg", "properties", "env", "nfo" -> "text/plain"
            "xml", "xaml", "plist", "svg" -> "application/xml"
            "json", "jsonl", "ndjson", "ipynb" -> "application/json"
            "csv" -> "text/csv"
            "tsv" -> "text/tab-separated-values"
            "html", "htm" -> "text/html"
            "yml", "yaml" -> "application/yaml"
            "py", "pyw" -> "text/x-python"
            "kt", "kts" -> "text/x-kotlin"
            "java" -> "text/x-java-source"
            "js", "mjs", "cjs", "jsx" -> "application/javascript"
            "ts", "tsx" -> "text/plain"
            "css", "scss", "sass", "less" -> "text/css"
            "sql" -> "application/sql"
            "sh", "bash", "zsh" -> "application/x-sh"
            "xls", "xlt" -> "application/vnd.ms-excel"
            "xlsx", "xltx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "xlsm", "xltm" -> "application/vnd.ms-excel.sheet.macroEnabled.12"
            "xlsb" -> "application/vnd.ms-excel.sheet.binary.macroEnabled.12"
            "ods" -> "application/vnd.oasis.opendocument.spreadsheet"
            "doc", "dot" -> "application/msword"
            "docx", "dotx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "docm", "dotm" -> "application/vnd.ms-word.document.macroEnabled.12"
            "odt", "ott" -> "application/vnd.oasis.opendocument.text"
            "rtf" -> "application/rtf"
            "ppt", "pps", "pot" -> "application/vnd.ms-powerpoint"
            "pptx", "ppsx", "potx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "pptm", "ppsm", "potm" -> "application/vnd.ms-powerpoint.presentation.macroEnabled.12"
            "odp" -> "application/vnd.oasis.opendocument.presentation"
            "dwg" -> "application/acad"
            "dxf" -> "image/vnd.dxf"
            "stl" -> "model/stl"
            "obj" -> "model/obj"
            "stp", "step" -> "application/step"
            "igs", "iges" -> "model/iges"
            "3ds" -> "image/x-3ds"
            "zip" -> "application/zip"
            "rar" -> "application/vnd.rar"
            "7z" -> "application/x-7z-compressed"
            "cbr" -> "application/vnd.comicbook-rar"
            "cbz" -> "application/vnd.comicbook+zip"
            else -> null
        }

        const val EXTRA_FROM_DOWNLOADS = "extra_from_downloads"
    }
}

object ViewerSourceLoader {

    suspend fun resolveDriveShortcutIfNeeded(
        item: DriveItem,
        driveRepository: DriveRepository?
    ): DriveItem {
        if (!item.isShortcut || item.shortcutTargetId.isNullOrBlank()) return item
        if (!item.shortcutTargetMimeType.isNullOrBlank()) return item
        val repo = driveRepository ?: return item
        val targetInfo = repo.getItemInfo(item.shortcutTargetId).getOrNull() ?: return item
        return item.copy(
            shortcutTargetMimeType = targetInfo.mimeType,
            size = if (item.size > 0L) item.size else targetInfo.size,
            webViewLink = item.webViewLink ?: targetInfo.webViewLink,
            thumbnailLink = item.thumbnailLink ?: targetInfo.thumbnailLink,
            canDownload = item.canDownload || targetInfo.canDownload
        )
    }

    suspend fun loadToCacheFile(
        context: Context,
        source: ViewerDocumentSource,
        driveRepository: DriveRepository?
    ): Result<File> = withContext(Dispatchers.IO) {
        when (source) {
            is ViewerDocumentSource.DriveSource -> {
                val repo = driveRepository
                    ?: return@withContext Result.failure(IllegalStateException("Google Drive service is unavailable offline."))
                val resolvedItem = resolveDriveShortcutIfNeeded(source.item, repo)
                repo.downloadFileToTemp(
                    fileId = resolvedItem.targetOrSelfId,
                    fileName = resolvedItem.name,
                    mimeType = resolvedItem.mimeType,
                    shortcutTargetMimeType = resolvedItem.shortcutTargetMimeType,
                    workerId = resolvedItem.workerId,
                    workerBaseUrl = resolvedItem.workerBaseUrl,
                    workerNodeIndex = resolvedItem.workerNodeIndex
                )
            }
            is ViewerDocumentSource.LocalSource -> {
                runCatching {
                    val safeName = DriveWorkspaceExport.sanitizeFileName(source.displayName)
                    val cacheKey = source.uri.toString().hashCode().toUInt().toString(16)
                    val dir = File(context.cacheDir, "viewer_cache/local_$cacheKey").apply {
                        if (!exists()) mkdirs()
                    }
                    val dest = File(dir, safeName)
                    if (source.uri.scheme.equals("file", ignoreCase = true)) {
                        val srcPath = source.uri.path
                        if (!srcPath.isNullOrBlank()) {
                            val srcFile = File(srcPath)
                            if (srcFile.isFile) {
                                srcFile.copyTo(dest, overwrite = true)
                                return@runCatching dest
                            }
                        }
                    }
                    context.contentResolver.openInputStream(source.uri)?.use { input ->
                        FileOutputStream(dest).use { out ->
                            input.copyTo(out)
                        }
                    } ?: throw IllegalStateException("Could not open file stream.")
                    dest
                }
            }
        }
    }

    suspend fun loadTextContent(
        context: Context,
        source: ViewerDocumentSource,
        driveRepository: DriveRepository?,
        maxBytes: Long = 2_000_000L
    ): Result<String> = withContext(Dispatchers.IO) {
        when (source) {
            is ViewerDocumentSource.DriveSource -> {
                val repo = driveRepository
                    ?: return@withContext Result.failure(IllegalStateException("Google Drive service is unavailable offline."))
                val resolvedItem = resolveDriveShortcutIfNeeded(source.item, repo)
                repo.getFileTextContent(
                    fileId = resolvedItem.targetOrSelfId,
                    maxBytes = maxBytes,
                    fileName = resolvedItem.name,
                    workerId = resolvedItem.workerId,
                    workerBaseUrl = resolvedItem.workerBaseUrl,
                    workerNodeIndex = resolvedItem.workerNodeIndex
                )
            }
            is ViewerDocumentSource.LocalSource -> {
                runCatching {
                    val bytes = ByteArray(maxBytes.toInt())
                    var totalRead = 0
                    val stream = if (source.uri.scheme.equals("file", ignoreCase = true) && !source.uri.path.isNullOrBlank()) {
                        FileInputStream(File(source.uri.path!!))
                    } else {
                        context.contentResolver.openInputStream(source.uri)
                    } ?: throw IllegalStateException("Cannot read file contents.")
                    stream.use { input ->
                        while (totalRead < bytes.size) {
                            val read = input.read(bytes, totalRead, bytes.size - totalRead)
                            if (read == -1) break
                            totalRead += read
                        }
                    }
                    val decoded = String(bytes, 0, totalRead, Charsets.UTF_8)
                    if (totalRead >= maxBytes) {
                        "$decoded\n\n--- [TRUNCATED: File exceeds 2MB editor limit] ---"
                    } else {
                        decoded
                    }
                }
            }
        }
    }

    suspend fun loadZipEntries(
        context: Context,
        source: ViewerDocumentSource,
        driveRepository: DriveRepository?
    ): Result<List<ZipEntryItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val file = loadToCacheFile(context, source, driveRepository).getOrThrow()
            val entries = mutableListOf<ZipEntryItem>()
            ZipInputStream(FileInputStream(file)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entries.add(
                        ZipEntryItem(
                            name = entry.name,
                            isDirectory = entry.isDirectory,
                            size = entry.size,
                            compressedSize = entry.compressedSize
                        )
                    )
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            entries
        }
    }

    fun toShareableUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createCacheOutputFile(
        context: Context,
        baseName: String,
        targetExtension: String
    ): File {
        val cleanExt = targetExtension.trimStart('.').lowercase(Locale.ROOT).ifBlank { "bin" }
        val stem = DriveWorkspaceExport.sanitizeFileName(baseName).substringBeforeLast('.')
            .ifBlank { "document" }
        val dir = File(context.cacheDir, "viewer_exports").apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "${stem}_${System.currentTimeMillis()}.$cleanExt")
    }
}

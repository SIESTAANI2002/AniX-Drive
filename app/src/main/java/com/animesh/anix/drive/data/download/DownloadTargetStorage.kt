package com.animesh.anix.drive.data.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

data class AllocatedDownloadTarget(
    val fileName: String,
    val filePath: String
)

object DownloadTargetStorage {

    fun isContentUri(filePath: String): Boolean =
        filePath.startsWith("content://", ignoreCase = true)

    suspend fun saveLocalFileCopy(
        context: Context,
        sourceFile: File,
        desiredFileName: String,
        mimeType: String,
        settings: DownloadSettings = DownloadSettingsStore(context).current()
    ): Result<AllocatedDownloadTarget> {
        return runCatching {
            val target = allocateTarget(
                context = context,
                desiredFileName = DriveWorkspaceExport.sanitizeFileName(desiredFileName),
                mimeType = mimeType,
                settings = settings,
                hasExistingPath = { false }
            )
            val (outputStream, _) = openOutputStream(context, target.filePath, append = false)
            outputStream.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            markCompleted(context, target.filePath)
            target
        }
    }

    suspend fun allocateTarget(
        context: Context,
        desiredFileName: String,
        mimeType: String,
        settings: DownloadSettings,
        hasExistingPath: suspend (String) -> Boolean
    ): AllocatedDownloadTarget {
        return when (settings.locationMode) {
            DownloadLocationMode.APP_DOWNLOADS ->
                allocateAppPrivateTarget(context, desiredFileName, hasExistingPath)

            DownloadLocationMode.PUBLIC_DOWNLOADS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    allocateMediaStoreDownload(context, desiredFileName, mimeType, hasExistingPath)
                } else {
                    allocateAppPrivateTarget(context, desiredFileName, hasExistingPath)
                }
            }

            DownloadLocationMode.CUSTOM_TREE -> {
                val treeUri = settings.customTreeUri
                    ?.takeIf { it.isNotBlank() }
                    ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                if (treeUri != null) {
                    allocateSafTreeTarget(context, treeUri, desiredFileName, mimeType, hasExistingPath)
                } else {
                    allocateAppPrivateTarget(context, desiredFileName, hasExistingPath)
                }
            }
        }
    }

    private suspend fun allocateAppPrivateTarget(
        context: Context,
        desiredFileName: String,
        hasExistingPath: suspend (String) -> Boolean
    ): AllocatedDownloadTarget {
        val downloadDirectory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?.let { File(it, "AniXDrive") }
            ?: File(context.filesDir, "downloads/AniXDrive")
        if (!downloadDirectory.exists() && !downloadDirectory.mkdirs()) {
            throw IllegalStateException("Could not create the Downloads folder.")
        }
        var target = File(downloadDirectory, desiredFileName)
        var suffix = 1
        while (target.exists() || hasExistingPath(target.absolutePath)) {
            target = File(downloadDirectory, appendSuffix(desiredFileName, suffix))
            suffix++
        }
        return AllocatedDownloadTarget(
            fileName = target.name,
            filePath = target.absolutePath
        )
    }

    private suspend fun allocateMediaStoreDownload(
        context: Context,
        desiredFileName: String,
        mimeType: String,
        hasExistingPath: suspend (String) -> Boolean
    ): AllocatedDownloadTarget {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return allocateAppPrivateTarget(context, desiredFileName, hasExistingPath)
        }
        val resolver = context.contentResolver
        val safeMime = mimeType.takeIf {
            it.isNotBlank() && !it.startsWith("application/vnd.google-apps.")
        } ?: "application/octet-stream"

        var candidateName = desiredFileName
        var suffix = 1
        while (mediaStoreFileExists(context, candidateName) ||
            hasExistingPath("content://media/external/downloads/$candidateName")
        ) {
            candidateName = appendSuffix(desiredFileName, suffix)
            suffix++
        }

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, candidateName)
            put(MediaStore.Downloads.MIME_TYPE, safeMime)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/AniXDrive")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create file in Public Downloads.")

        val actualName = queryDisplayName(context, uri) ?: candidateName
        return AllocatedDownloadTarget(
            fileName = actualName,
            filePath = uri.toString()
        )
    }

    private suspend fun allocateSafTreeTarget(
        context: Context,
        treeUri: Uri,
        desiredFileName: String,
        mimeType: String,
        hasExistingPath: suspend (String) -> Boolean
    ): AllocatedDownloadTarget {
        val resolver = context.contentResolver
        val hasPersistedGrant = resolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isWritePermission
        }
        if (!hasPersistedGrant) {
            throw IllegalStateException("Folder permission expired. Please re-select the download folder in Settings.")
        }

        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val safeMime = mimeType.takeIf {
            it.isNotBlank() && !it.startsWith("application/vnd.google-apps.")
        } ?: "application/octet-stream"

        val existingNames = queryTreeChildNames(context, treeUri, parentDocId)
        var candidateName = desiredFileName
        var suffix = 1
        while (candidateName in existingNames) {
            candidateName = appendSuffix(desiredFileName, suffix)
            suffix++
        }

        val createdUri = runCatching {
            DocumentsContract.createDocument(resolver, parentDocUri, safeMime, candidateName)
        }.getOrNull()
            ?: throw IllegalStateException("Could not create \"$candidateName\" in selected folder. Re-select folder in Settings.")

        val uriStr = createdUri.toString()
        if (hasExistingPath(uriStr)) {
            val fallbackName = appendSuffix(candidateName, 1)
            val fallbackUri = DocumentsContract.createDocument(resolver, parentDocUri, safeMime, fallbackName)
                ?: createdUri
            return AllocatedDownloadTarget(
                fileName = queryDisplayName(context, fallbackUri) ?: fallbackName,
                filePath = fallbackUri.toString()
            )
        }

        return AllocatedDownloadTarget(
            fileName = queryDisplayName(context, createdUri) ?: candidateName,
            filePath = uriStr
        )
    }

    fun getCurrentSize(context: Context, filePath: String): Long {
        if (!isContentUri(filePath)) {
            val file = File(filePath)
            return if (file.exists()) file.length() else 0L
        }
        val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return 0L
        val statSize = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                pfd.statSize.takeIf { it >= 0L }
            }
        }.getOrNull()
        if (statSize != null) return statSize

        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
                } else {
                    0L
                }
            }
        }.getOrNull()?.coerceAtLeast(0L) ?: 0L
    }

    fun canAppend(context: Context, filePath: String): Boolean {
        if (!isContentUri(filePath)) return true
        val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "wa")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun openOutputStream(
        context: Context,
        filePath: String,
        append: Boolean
    ): Pair<OutputStream, Boolean> {
        if (!isContentUri(filePath)) {
            val file = File(filePath)
            file.parentFile?.let { parent ->
                if (!parent.exists() && !parent.mkdirs()) {
                    throw IllegalStateException("Could not create the download directory.")
                }
            }
            return FileOutputStream(file, append) to append
        }

        val uri = Uri.parse(filePath)
        val resolver = context.contentResolver
        if (append) {
            val appendStream = runCatching { resolver.openOutputStream(uri, "wa") }.getOrNull()
            if (appendStream != null) {
                return appendStream to true
            }
        }
        val truncateStream = resolver.openOutputStream(uri, "wt")
            ?: resolver.openOutputStream(uri, "w")
            ?: throw IllegalStateException("Cannot write to download destination.")
        return truncateStream to false
    }

    fun markCompleted(context: Context, filePath: String) {
        if (!isContentUri(filePath)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return
            if (uri.authority == MediaStore.AUTHORITY) {
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    context.contentResolver.update(uri, values, null, null)
                }
            }
        }
    }

    fun prepareFreshOverwrite(context: Context, filePath: String) {
        if (!isContentUri(filePath)) {
            val file = File(filePath)
            if (file.exists()) file.delete()
        } else {
            val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return
            runCatching {
                context.contentResolver.openOutputStream(uri, "wt")?.close()
            }
        }
    }

    fun deleteTarget(context: Context, filePath: String) {
        if (!isContentUri(filePath)) {
            File(filePath).delete()
            return
        }
        val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return
        val deletedByDocuments = runCatching {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else {
                false
            }
        }.getOrDefault(false)
        if (!deletedByDocuments) {
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
    }

    fun targetExists(context: Context, filePath: String): Boolean {
        if (!isContentUri(filePath)) {
            return File(filePath).isFile
        }
        val uri = runCatching { Uri.parse(filePath) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun toOpenableUri(context: Context, filePath: String): Uri {
        return if (isContentUri(filePath)) {
            Uri.parse(filePath)
        } else {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(filePath)
            )
        }
    }

    fun extractFolderDisplayName(context: Context, treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val suffix = docId.substringAfter(':', docId).trim('/')
            if (suffix.isNotEmpty()) {
                return suffix
            }
            if (docId.startsWith("primary:", ignoreCase = true)) {
                return "Internal Storage"
            }
        }
        return runCatching {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
            queryDisplayName(context, docUri)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom Folder"
    }

    private fun mediaStoreFileExists(context: Context, displayName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val projection = arrayOf(MediaStore.Downloads._ID)
        val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(displayName, "%AniXDrive%")
        return runCatching {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    private fun queryTreeChildNames(
        context: Context,
        treeUri: Uri,
        parentDocId: String
    ): Set<String> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val names = mutableSetOf<String>()
        runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (idx >= 0) {
                        cursor.getString(idx)?.let { names.add(it) }
                    }
                }
            }
        }
        return names
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun appendSuffix(fileName: String, suffix: Int): String {
        val dotIndex = fileName.lastIndexOf('.')
        return if (dotIndex > 0) {
            val base = fileName.substring(0, dotIndex)
            val ext = fileName.substring(dotIndex)
            "$base ($suffix)$ext"
        } else {
            "$fileName ($suffix)"
        }
    }
}

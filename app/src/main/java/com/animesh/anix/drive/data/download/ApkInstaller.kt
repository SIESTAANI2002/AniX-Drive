package com.animesh.anix.drive.data.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.animesh.anix.drive.domain.model.DriveItem
import java.io.File

const val LARGE_EXTERNAL_DOWNLOAD_THRESHOLD_BYTES: Long = 200L * 1024L * 1024L

fun shouldRouteExternalOpenThroughDownloads(sizeBytes: Long): Boolean =
    sizeBytes >= LARGE_EXTERNAL_DOWNLOAD_THRESHOLD_BYTES

fun DriveItem.isApkFile(): Boolean =
    !isFolder &&
        !isSharedDriveRoot &&
        (fileExtension.equals("apk", ignoreCase = true) ||
            mimeType.equals("application/vnd.android.package-archive", ignoreCase = true))

object ApkInstaller {
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun shareLocalFile(
        context: Context,
        file: File,
        fileName: String = file.name
    ) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            shareFile(context, uri, fileName)
        }.onFailure { error ->
            Toast.makeText(
                context,
                error.localizedMessage ?: "Unable to share $fileName.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun shareFile(
        context: Context,
        uri: Uri,
        fileName: String
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(shareIntent, "Save or share $fileName").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure { error ->
            Toast.makeText(
                context,
                error.localizedMessage ?: "No app available to handle $fileName.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openExternalUri(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String?
    ) {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext == "apk" || mimeType.equals(APK_MIME_TYPE, ignoreCase = true)) {
            Toast.makeText(
                context,
                "$fileName saved in Downloads. Open it from your device's Files app.",
                Toast.LENGTH_LONG
            ).show()
            shareFile(context, uri, fileName)
            return
        }
        val extMime = ext.takeIf { it.isNotBlank() }?.let {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(it)
                ?.takeIf { resolved -> resolved != "application/octet-stream" }
        }
        val resolvedMime = mimeType
            ?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: extMime
            ?: "*/*"
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(viewIntent, "Open with...").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            Toast.makeText(context, "No app available to open $fileName", Toast.LENGTH_SHORT).show()
        }
    }
}

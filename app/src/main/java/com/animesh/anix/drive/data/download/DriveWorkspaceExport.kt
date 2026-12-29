package com.animesh.anix.drive.data.download

import com.animesh.anix.drive.domain.model.DriveItem
import java.net.URLEncoder
import java.util.Locale

sealed class DriveDownloadMethod {
    data object Media : DriveDownloadMethod()
    data class Export(
        val exportMimeType: String,
        val fileExtension: String
    ) : DriveDownloadMethod()
}

data class ResolvedDriveDownload(
    val driveFileId: String,
    val effectiveMimeType: String,
    val outputFileName: String,
    val outputMimeType: String,
    val method: DriveDownloadMethod
) {
    val isExport: Boolean
        get() = method is DriveDownloadMethod.Export
}

class UnsupportedWorkspaceExportException(mimeType: String) : IllegalArgumentException(
    "This Google Workspace file type ($mimeType) cannot be exported or downloaded directly."
)

object DriveWorkspaceExport {
    const val GOOGLE_APPS_MIME_PREFIX = "application/vnd.google-apps."
    const val MIME_SHORTCUT = "application/vnd.google-apps.shortcut"
    const val MIME_FOLDER = "application/vnd.google-apps.folder"

    const val MIME_GOOGLE_DOC = "application/vnd.google-apps.document"
    const val MIME_GOOGLE_SHEET = "application/vnd.google-apps.spreadsheet"
    const val MIME_GOOGLE_SLIDE = "application/vnd.google-apps.presentation"
    const val MIME_GOOGLE_DRAWING = "application/vnd.google-apps.drawing"

    const val EXPORT_MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val EXPORT_MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val EXPORT_MIME_PPTX = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    const val EXPORT_MIME_PDF = "application/pdf"

    private val exportSpecs = mapOf(
        MIME_GOOGLE_DOC to DriveDownloadMethod.Export(EXPORT_MIME_DOCX, "docx"),
        MIME_GOOGLE_SHEET to DriveDownloadMethod.Export(EXPORT_MIME_XLSX, "xlsx"),
        MIME_GOOGLE_SLIDE to DriveDownloadMethod.Export(EXPORT_MIME_PPTX, "pptx"),
        MIME_GOOGLE_DRAWING to DriveDownloadMethod.Export(EXPORT_MIME_PDF, "pdf")
    )

    fun resolveEffectiveMimeType(
        mimeType: String,
        shortcutTargetMimeType: String? = null
    ): String {
        val normalized = mimeType.trim()
        return if (normalized.equals(MIME_SHORTCUT, ignoreCase = true) && !shortcutTargetMimeType.isNullOrBlank()) {
            shortcutTargetMimeType.trim()
        } else {
            normalized
        }
    }

    fun resolveExportSpec(effectiveMimeType: String): DriveDownloadMethod.Export? {
        return exportSpecs[effectiveMimeType.trim().lowercase(Locale.ROOT)]
    }

    fun isGoogleWorkspaceMimeType(mimeType: String): Boolean {
        return mimeType.trim().lowercase(Locale.ROOT).startsWith(GOOGLE_APPS_MIME_PREFIX)
    }

    fun sanitizeFileName(name: String): String {
        return name.replace("[/\\\\:*?\"<>|]".toRegex(), "_").ifBlank { "download" }
    }

    fun ensureExtension(fileName: String, extension: String): String {
        val cleanExtension = extension.trimStart('.').lowercase(Locale.ROOT)
        if (cleanExtension.isEmpty()) return fileName
        return if (fileName.endsWith(".$cleanExtension", ignoreCase = true)) {
            fileName
        } else {
            "$fileName.$cleanExtension"
        }
    }

    fun resolve(
        driveFileId: String,
        name: String,
        mimeType: String,
        shortcutTargetMimeType: String? = null
    ): ResolvedDriveDownload {
        val effectiveMime = resolveEffectiveMimeType(mimeType, shortcutTargetMimeType)
        val sanitized = sanitizeFileName(name)
        val exportSpec = resolveExportSpec(effectiveMime)
        return when {
            exportSpec != null -> {
                ResolvedDriveDownload(
                    driveFileId = driveFileId,
                    effectiveMimeType = effectiveMime,
                    outputFileName = ensureExtension(sanitized, exportSpec.fileExtension),
                    outputMimeType = exportSpec.exportMimeType,
                    method = exportSpec
                )
            }
            isGoogleWorkspaceMimeType(effectiveMime) -> {
                throw UnsupportedWorkspaceExportException(effectiveMime)
            }
            else -> {
                ResolvedDriveDownload(
                    driveFileId = driveFileId,
                    effectiveMimeType = effectiveMime,
                    outputFileName = sanitized,
                    outputMimeType = effectiveMime,
                    method = DriveDownloadMethod.Media
                )
            }
        }
    }

    fun resolve(item: DriveItem): ResolvedDriveDownload {
        return resolve(
            driveFileId = item.targetOrSelfId,
            name = item.name,
            mimeType = item.mimeType,
            shortcutTargetMimeType = item.shortcutTargetMimeType
        )
    }

    fun buildDownloadUrl(driveFileId: String, method: DriveDownloadMethod): String {
        val encodedId = URLEncoder.encode(driveFileId, "UTF-8").replace("+", "%20")
        return when (method) {
            is DriveDownloadMethod.Media -> {
                "https://www.googleapis.com/drive/v3/files/$encodedId?alt=media&supportsAllDrives=true"
            }
            is DriveDownloadMethod.Export -> {
                val encodedMime = URLEncoder.encode(method.exportMimeType, "UTF-8")
                "https://www.googleapis.com/drive/v3/files/$encodedId/export?mimeType=$encodedMime"
            }
        }
    }
}

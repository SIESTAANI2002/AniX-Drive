package com.animesh.anix.drive.data.download

object DriveDownloadFormat {
    private val workspaceExports = mapOf(
        "application/vnd.google-apps.document" to ("application/vnd.openxmlformats-officedocument.wordprocessingml.document" to "docx"),
        "application/vnd.google-apps.spreadsheet" to ("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" to "xlsx"),
        "application/vnd.google-apps.presentation" to ("application/vnd.openxmlformats-officedocument.presentationml.presentation" to "pptx"),
        "application/vnd.google-apps.drawing" to ("application/pdf" to "pdf")
    )

    fun exportMimeType(sourceMimeType: String): String? =
        workspaceExports[sourceMimeType]?.first

    fun ensureExportExtension(fileName: String, sourceMimeType: String): String {
        val extension = workspaceExports[sourceMimeType]?.second ?: return fileName
        return if (fileName.substringAfterLast('.', "").equals(extension, ignoreCase = true)) {
            fileName
        } else {
            "$fileName.$extension"
        }
    }
}

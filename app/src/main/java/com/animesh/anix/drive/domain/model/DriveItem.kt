package com.animesh.anix.drive.domain.model

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.log10
import kotlin.math.pow

enum class DriveFileType {
    FOLDER,
    PDF,
    DOCUMENT,
    SPREADSHEET,
    PRESENTATION,
    IMAGE,
    VIDEO,
    AUDIO,
    ARCHIVE,
    CODE,
    CAD,
    OTHER
}

data class DriveItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long = 0L,
    val modifiedTime: String? = null,
    val createdTime: String? = null,
    val thumbnailLink: String? = null,
    val webViewLink: String? = null,
    val webContentLink: String? = null,
    val shared: Boolean = false,
    val isPublic: Boolean = false,
    val isSharedWithPeople: Boolean = false,
    val parentId: String? = null,
    val parentName: String? = null,
    val driveId: String? = null,
    val isSharedDriveRoot: Boolean = false,
    val isSharedDriveItem: Boolean = false,
    val isSharedWithMeItem: Boolean = false,
    val isOwnedByMe: Boolean = true,
    val explicitlyTrashed: Boolean = false,
    val sharedDriveOrgName: String? = null,
    val sharedDriveStorageText: String? = null,
    val sharedDriveGroupsCount: Int = 0,
    val sharedDrivePeopleCount: Int = 0,
    val sharedDriveTotalSizeBytes: Long = 0L,
    val sharedDriveQuotaBytes: Long = 0L,
    val sharedDriveUserRole: String? = null,
    val canCopy: Boolean = true,
    val canDownload: Boolean = false,
    val isFromLinkOrId: Boolean = false,
    val canMove: Boolean = true,
    val canRename: Boolean = true,
    val canDelete: Boolean = true,
    val canShare: Boolean = true,
    val canAddChildren: Boolean = true,
    val starred: Boolean = false,
    val shortcutTargetId: String? = null,
    val shortcutTargetMimeType: String? = null,
    val ownerEmail: String? = null,
    val ownerDisplayName: String? = null,
    val ownerPhotoUrl: String? = null,
    val workerId: String? = null,
    val workerPath: String? = null,
    val workerNodeIndex: Int? = null,
    val workerBaseUrl: String? = null
) {
    val isWorkerItem: Boolean
        get() = !workerId.isNullOrBlank() || !workerBaseUrl.isNullOrBlank()

    val isShortcut: Boolean
        get() = mimeType == "application/vnd.google-apps.shortcut"

    val isFolderShortcut: Boolean
        get() = isShortcut && (
            shortcutTargetMimeType?.equals("application/vnd.google-apps.folder", ignoreCase = true) == true ||
            (shortcutTargetMimeType.isNullOrBlank() && fileExtension.isEmpty())
        )

    val isFolder: Boolean
        get() = mimeType == "application/vnd.google-apps.folder" || isFolderShortcut

    val targetOrSelfId: String
        get() = if (isShortcut && !shortcutTargetId.isNullOrBlank()) shortcutTargetId else id

    val fileExtension: String
        get() = if (name.contains('.')) name.substringAfterLast('.').lowercase() else ""

    // Formatted owner name: animesakura.co1@gmail.com -> animesakura.co1
    val shortOwnerName: String?
        get() {
            if (!ownerEmail.isNullOrBlank()) {
                val idx = ownerEmail.indexOf('@')
                return if (idx > 0) ownerEmail.substring(0, idx) else ownerEmail
            }
            if (!ownerDisplayName.isNullOrBlank()) {
                val idx = ownerDisplayName.indexOf('@')
                return if (idx > 0) ownerDisplayName.substring(0, idx) else ownerDisplayName
            }
            return null
        }

    val effectiveMimeType: String
        get() = if (isShortcut && !shortcutTargetMimeType.isNullOrBlank()) {
            shortcutTargetMimeType
        } else {
            mimeType
        }

    val fileType: DriveFileType
        get() {
            val resolvedMime = effectiveMimeType.lowercase()
            return when {
                isFolder -> DriveFileType.FOLDER
                fileExtension in CAD_AND_3D_EXTENSIONS -> DriveFileType.CAD
                resolvedMime == "application/pdf" || fileExtension == "pdf" -> DriveFileType.PDF
                resolvedMime.contains("spreadsheet") || resolvedMime.contains("sheet") ||
                    resolvedMime.contains("ms-excel") ||
                    resolvedMime == "text/csv" || resolvedMime == "text/tab-separated-values" ||
                    fileExtension in listOf("xls", "xlsx", "xlsm", "xltx", "xltm", "xlsb", "xlt", "ods", "csv", "tsv") -> DriveFileType.SPREADSHEET
                resolvedMime.contains("presentation") || resolvedMime.contains("powerpoint") ||
                    fileExtension in listOf("ppt", "pptx", "ppsx", "potx", "pptm", "ppsm", "potm", "pps", "pot", "odp") -> DriveFileType.PRESENTATION
                resolvedMime.contains("word") || resolvedMime.contains("opendocument.text") ||
                    resolvedMime == "application/rtf" || resolvedMime == "text/rtf" || resolvedMime.contains("document") ||
                    fileExtension in listOf("doc", "docx", "docm", "dotx", "dotm", "dot", "odt", "ott", "rtf") -> DriveFileType.DOCUMENT
                resolvedMime.startsWith("image/") || fileExtension in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif") -> DriveFileType.IMAGE
                resolvedMime.startsWith("video/") || fileExtension in listOf("mp4", "mkv", "webm", "avi", "mov", "flv", "3gp", "ts", "m4v") -> DriveFileType.VIDEO
                resolvedMime.startsWith("audio/") || fileExtension in listOf("mp3", "wav", "m4a", "aac", "flac", "ogg", "wma", "opus") -> DriveFileType.AUDIO
                resolvedMime.contains("zip") || resolvedMime.contains("tar") || resolvedMime.contains("rar") ||
                    resolvedMime.contains("7z") || resolvedMime.contains("compressed") ||
                    fileExtension in listOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "tgz", "cab", "cbz", "cbr") -> DriveFileType.ARCHIVE
                resolvedMime.contains("json") || resolvedMime.contains("javascript") || resolvedMime.contains("html") || resolvedMime.contains("xml") ||
                    resolvedMime.contains("yaml") || resolvedMime.contains("ipynb") ||
                    resolvedMime.startsWith("text/") || fileExtension in EDITABLE_TEXT_EXTENSIONS -> DriveFileType.CODE
                else -> DriveFileType.OTHER
            }
        }

    val formattedSize: String
        get() {
            if (isFolder) return if (isShortcut) "Shortcut" else ""
            if (isShortcut) return "Shortcut"
            if (size <= 0) return "--"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (log10(size.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.size - 1)
            return DecimalFormat("#,##0.#").format(size / 1024.0.pow(digitGroups.toDouble())) + " " + units[digitGroups]
        }

    val formattedModifiedDate: String
        get() = formatIsoDate(modifiedTime)

    val formattedBinnedDate: String
        get() {
            if (modifiedTime.isNullOrBlank()) return "Binned recently"
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = parser.parse(modifiedTime) ?: run {
                    val parser2 = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    parser2.parse(modifiedTime)
                } ?: return "Binned $modifiedTime"
                val outFormat = SimpleDateFormat("d MMM", Locale.getDefault())
                "Binned " + outFormat.format(date)
            } catch (e: Exception) {
                "Binned recently"
            }
        }

    val formattedCreatedDate: String
        get() = formatIsoDate(createdTime)

    val sharedDriveFreeBytes: Long
        get() = if (sharedDriveQuotaBytes > 0L) {
            (sharedDriveQuotaBytes - sharedDriveTotalSizeBytes.coerceAtLeast(0L)).coerceAtLeast(0L)
        } else 0L

    val sharedDriveUsedText: String
        get() = when {
            sharedDriveTotalSizeBytes > 0L -> formatDriveStorageBytes(sharedDriveTotalSizeBytes)
            !sharedDriveStorageText.isNullOrBlank() -> sharedDriveStorageText
            else -> "0 B"
        }

    val sharedDriveFreeText: String
        get() = if (sharedDriveQuotaBytes > 0L) {
            formatDriveStorageBytes(sharedDriveFreeBytes)
        } else "Unknown"

    val sharedDriveQuotaText: String
        get() = if (sharedDriveQuotaBytes > 0L) {
            formatDriveStorageBytes(sharedDriveQuotaBytes)
        } else "Auto"

    val sharedDriveStorageFraction: Float
        get() = if (sharedDriveQuotaBytes > 0L && sharedDriveTotalSizeBytes > 0L) {
            (sharedDriveTotalSizeBytes.toFloat() / sharedDriveQuotaBytes.toFloat()).coerceIn(0.04f, 1f)
        } else {
            0f
        }

    val sharedDriveSubtitle: String
        get() = if (isSharedDriveRoot) {
            val parts = mutableListOf<String>()
            if (sharedDriveGroupsCount > 0) parts.add("$sharedDriveGroupsCount group${if (sharedDriveGroupsCount > 1) "s" else ""}")
            if (sharedDrivePeopleCount > 0) parts.add("$sharedDrivePeopleCount people")
            if (!sharedDriveOrgName.isNullOrBlank()) parts.add(sharedDriveOrgName)
            parts.joinToString(" • ").ifBlank { "Shared Drive" }
        } else ""

    companion object {
        private val CAD_AND_3D_EXTENSIONS = setOf(
            "dwg", "dxf", "dgn", "dwf", "dwt", "dws", "step", "stp", "iges", "igs",
            "stl", "obj", "3ds", "3mf", "skp", "blend", "sat", "sldprt", "sldasm",
            "prt", "asm", "rvt", "rfa"
        )

        val EDITABLE_TEXT_EXTENSIONS = setOf(
            "txt", "text", "log", "json", "jsonl", "ndjson", "ipynb", "xml", "xhtml",
            "plist", "xaml", "csproj", "pom", "csv", "tsv", "html", "htm", "css",
            "scss", "sass", "less", "js", "mjs", "cjs", "ts", "tsx", "jsx", "py",
            "pyw", "java", "kt", "kts", "c", "h", "cc", "cpp", "hpp", "cs", "go",
            "rs", "swift", "php", "rb", "pl", "lua", "sql", "sh", "bash", "zsh",
            "fish", "ps1", "bat", "cmd", "yml", "yaml", "toml", "ini", "conf",
            "cfg", "config", "properties", "env", "gradle", "mk", "make", "cmake",
            "md", "markdown", "mdx", "rst", "tex", "diff", "patch", "graphql",
            "gql", "proto", "svg", "dockerfile", "srt", "vtt", "ass", "sub", "nfo"
        )

        fun formatIsoDate(isoString: String?, includeTime: Boolean = false): String {
            if (isoString.isNullOrBlank()) return ""
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = parser.parse(isoString) ?: run {
                    val parser2 = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    parser2.parse(isoString)
                } ?: return isoString

                val pattern = if (includeTime) "MMM dd, yyyy • hh:mm a" else "MMM dd, yyyy"
                val outFormat = SimpleDateFormat(pattern, Locale.getDefault())
                outFormat.format(date)
            } catch (e: Exception) {
                isoString
            }
        }

    }
}

fun List<DriveItem>.canDownloadAsSelection(): Boolean =
    isNotEmpty() && all { !it.isFolder && !it.isSharedDriveRoot && it.canDownload }

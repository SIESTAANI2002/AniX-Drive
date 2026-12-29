package com.animesh.anix.drive.ui.viewer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.animesh.anix.drive.domain.model.DriveFileType
import java.util.Locale

enum class ViewerBrandCategory(
    val brandTitle: String,
    val shortBadge: String,
    val accentColor: Color,
    val icon: ImageVector
) {
    EXCEL(
        brandTitle = "AniX Excel",
        shortBadge = "EXCEL",
        accentColor = Color(0xFF34A853),
        icon = Icons.Default.TableChart
    ),
    DOC(
        brandTitle = "AniX Doc",
        shortBadge = "DOC",
        accentColor = Color(0xFF4285F4),
        icon = Icons.Default.Description
    ),
    CODE(
        brandTitle = "AniX Code",
        shortBadge = "CODE",
        accentColor = Color(0xFF4FC3F7),
        icon = Icons.Default.Code
    ),
    TEXT(
        brandTitle = "AniX Text",
        shortBadge = "TEXT",
        accentColor = Color(0xFF9AA0A6),
        icon = Icons.Default.TextSnippet
    ),
    CAD(
        brandTitle = "AniX CAD",
        shortBadge = "CAD",
        accentColor = Color(0xFF7986CB),
        icon = Icons.Default.Architecture
    ),
    PDF(
        brandTitle = "AniX PDF",
        shortBadge = "PDF",
        accentColor = Color(0xFFEA4335),
        icon = Icons.Default.PictureAsPdf
    ),
    IMAGE(
        brandTitle = "AniX Image",
        shortBadge = "IMAGE",
        accentColor = Color(0xFFAB47BC),
        icon = Icons.Default.Image
    ),
    SLIDES(
        brandTitle = "AniX Slides",
        shortBadge = "SLIDES",
        accentColor = Color(0xFFFBBC04),
        icon = Icons.Default.Slideshow
    ),
    ARCHIVE(
        brandTitle = "AniX Archive",
        shortBadge = "ARCHIVE",
        accentColor = Color(0xFFFFB74D),
        icon = Icons.Default.FolderZip
    ),
    AUDIO(
        brandTitle = "AniX Audio",
        shortBadge = "AUDIO",
        accentColor = Color(0xFF26A69A),
        icon = Icons.Default.Audiotrack
    ),
    OTHER(
        brandTitle = "AniX Viewer",
        shortBadge = "FILE",
        accentColor = Color(0xFF8AB4F8),
        icon = Icons.Default.InsertDriveFile
    )
}

object ViewerBrandResolver {
    private val CODE_ONLY_EXTENSIONS = setOf(
        "py", "pyw", "kt", "kts", "java", "js", "mjs", "cjs", "ts", "tsx", "jsx",
        "json", "jsonl", "ndjson", "ipynb", "xml", "xhtml", "plist", "xaml",
        "csproj", "pom", "html", "htm", "css", "scss", "sass", "less",
        "c", "h", "cc", "cpp", "hpp", "cs", "go", "rs", "swift", "php", "rb",
        "pl", "lua", "sql", "sh", "bash", "zsh", "fish", "ps1", "bat", "cmd",
        "yml", "yaml", "toml", "graphql", "gql", "proto", "svg", "dockerfile",
        "gradle", "mk", "make", "cmake", "diff", "patch"
    )

    private val PLAIN_TEXT_EXTENSIONS = setOf(
        "txt", "text", "log", "ini", "conf", "cfg", "config", "properties",
        "env", "md", "markdown", "mdx", "rst", "tex", "srt", "vtt", "ass", "sub", "nfo"
    )

    fun isCodeExtension(ext: String): Boolean =
        ext.lowercase(Locale.ROOT) in CODE_ONLY_EXTENSIONS

    fun isPlainTextExtension(ext: String): Boolean =
        ext.lowercase(Locale.ROOT) in PLAIN_TEXT_EXTENSIONS

    fun resolve(
        source: ViewerDocumentSource,
        launchedAliasTitle: String? = null
    ): ViewerBrandCategory = resolve(
        fileType = source.fileType,
        extension = source.extension,
        mimeType = source.effectiveMimeType,
        launchedAliasTitle = launchedAliasTitle
    )

    fun resolve(
        fileType: DriveFileType,
        extension: String,
        mimeType: String = "",
        launchedAliasTitle: String? = null
    ): ViewerBrandCategory {
        val ext = extension.lowercase(Locale.ROOT)
        val mime = mimeType.lowercase(Locale.ROOT)

        if (!launchedAliasTitle.isNullOrBlank()) {
            when (launchedAliasTitle.trim()) {
                ViewerBrandCategory.EXCEL.brandTitle -> return ViewerBrandCategory.EXCEL
                ViewerBrandCategory.DOC.brandTitle -> return ViewerBrandCategory.DOC
                ViewerBrandCategory.CODE.brandTitle -> return ViewerBrandCategory.CODE
                ViewerBrandCategory.TEXT.brandTitle -> return ViewerBrandCategory.TEXT
                ViewerBrandCategory.CAD.brandTitle -> return ViewerBrandCategory.CAD
                ViewerBrandCategory.PDF.brandTitle -> return ViewerBrandCategory.PDF
                ViewerBrandCategory.IMAGE.brandTitle -> return ViewerBrandCategory.IMAGE
                ViewerBrandCategory.SLIDES.brandTitle -> return ViewerBrandCategory.SLIDES
                ViewerBrandCategory.ARCHIVE.brandTitle -> return ViewerBrandCategory.ARCHIVE
                ViewerBrandCategory.AUDIO.brandTitle -> return ViewerBrandCategory.AUDIO
            }
        }

        return when (fileType) {
            DriveFileType.SPREADSHEET -> ViewerBrandCategory.EXCEL
            DriveFileType.DOCUMENT -> ViewerBrandCategory.DOC
            DriveFileType.CAD -> ViewerBrandCategory.CAD
            DriveFileType.PDF -> ViewerBrandCategory.PDF
            DriveFileType.IMAGE -> ViewerBrandCategory.IMAGE
            DriveFileType.PRESENTATION -> ViewerBrandCategory.SLIDES
            DriveFileType.ARCHIVE -> ViewerBrandCategory.ARCHIVE
            DriveFileType.AUDIO -> ViewerBrandCategory.AUDIO
            DriveFileType.CODE -> {
                when {
                    isCodeExtension(ext) -> ViewerBrandCategory.CODE
                    mime.contains("json") || mime.contains("xml") || mime.contains("javascript") ||
                        mime.contains("yaml") || mime.contains("html") || mime.contains("sql") ||
                        mime.contains("python") || mime.contains("kotlin") || mime.contains("x-sh") -> ViewerBrandCategory.CODE
                    isPlainTextExtension(ext) || mime.startsWith("text/plain") -> ViewerBrandCategory.TEXT
                    ext.isBlank() -> ViewerBrandCategory.TEXT
                    else -> ViewerBrandCategory.CODE
                }
            }
            else -> ViewerBrandCategory.OTHER
        }
    }
}

package com.animesh.anix.drive.ui.viewer

import android.graphics.Bitmap
import com.chethan616.clearpdf.core.CommentInfo
import com.chethan616.clearpdf.core.DocumentInfo
import com.chethan616.clearpdf.core.LinkInfo
import com.chethan616.clearpdf.core.OutlineEntry
import com.chethan616.clearpdf.core.SearchHit
import com.chethan616.clearpdf.core.WidgetInfo
import com.animesh.anix.drive.engine.ArtefactEngineManager
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class PdfEditableParagraph(
    val paragraphNumber: Int,
    val text: String,
    val editText: String,
    val rect: List<Float>,
    val font: String,
    val sizePt: Float,
    val bold: Boolean,
    val italic: Boolean,
    val colorHex: String
)

/**
 * Stateful wrapper around an open PDF document in Artefact's LightCraft engine (`MobileSession`).
 */
class ArtefactPdfSession private constructor(
    val sourceFile: File,
    initialInfo: DocumentInfo
) {
    @Volatile
    var info: DocumentInfo = initialInfo
        private set

    val docId: ULong
        get() = info.id

    val pageCount: Int
        get() = info.pages.size

    val isDirty: Boolean
        get() = info.dirty

    val canUndo: Boolean
        get() = info.undo != null

    val canRedo: Boolean
        get() = info.redo != null

    suspend fun refreshInfo(): DocumentInfo {
        val updated = ArtefactEngineManager.documentInfo(docId)
        info = updated
        return updated
    }

    suspend fun renderPage(pageIndex: Int, scale: Float): Bitmap =
        ArtefactEngineManager.renderPageBitmap(docId, pageIndex, scale)

    suspend fun outline(): List<OutlineEntry> =
        ArtefactEngineManager.command { outline(docId) }

    suspend fun links(pageIndex: Int): List<LinkInfo> =
        ArtefactEngineManager.command { links(docId, pageIndex.toUInt()) }

    suspend fun comments(): List<CommentInfo> =
        ArtefactEngineManager.command { comments(docId) }

    suspend fun widgets(): List<WidgetInfo> =
        ArtefactEngineManager.command { widgets(docId) }

    suspend fun searchAllPages(
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): List<SearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val pages = info.pages.indices
        return ArtefactEngineManager.command {
            buildList {
                for (p in pages) {
                    addAll(findInPage(docId, p.toUInt(), trimmed, caseSensitive, wholeWords))
                }
            }
        }
    }

    suspend fun pagePlainText(pageIndex: Int): String =
        ArtefactEngineManager.command { pagePlainText(docId, pageIndex.toUInt()) }

    suspend fun listParagraphs(pageIndex: Int): List<PdfEditableParagraph> {
        val json = ArtefactEngineManager.tool(
            "text_paragraphs",
            mapOf("doc" to docId, "page" to pageIndex + 1)
        )
        val arr = json.optJSONArray("paragraphs") ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rectArr = obj.optJSONArray("rect")
                val rect = if (rectArr != null && rectArr.length() == 4) {
                    listOf(
                        rectArr.optDouble(0).toFloat(),
                        rectArr.optDouble(1).toFloat(),
                        rectArr.optDouble(2).toFloat(),
                        rectArr.optDouble(3).toFloat()
                    )
                } else {
                    listOf(0f, 0f, 0f, 0f)
                }
                add(
                    PdfEditableParagraph(
                        paragraphNumber = obj.optInt("paragraph", i + 1),
                        text = obj.optString("text"),
                        editText = obj.optString("edit_text").ifEmpty { obj.optString("text") },
                        rect = rect,
                        font = obj.optString("font", "helvetica"),
                        sizePt = obj.optDouble("size", 12.0).toFloat().coerceAtLeast(6f),
                        bold = obj.optBoolean("bold", false),
                        italic = obj.optBoolean("italic", false),
                        colorHex = obj.optString("color", "#111111")
                    )
                )
            }
        }
    }

    suspend fun editParagraph(
        pageIndex: Int,
        paragraphNumber: Int,
        newText: String,
        font: String? = null,
        bold: Boolean? = null,
        italic: Boolean? = null,
        underline: Boolean? = null,
        sizePt: Float? = null,
        colorHex: String? = null,
        align: String? = null
    ) {
        val args = mutableMapOf<String, Any?>(
            "doc" to docId,
            "page" to pageIndex + 1,
            "paragraph" to paragraphNumber,
            "text" to newText
        )
        if (!font.isNullOrBlank()) args["font"] = font.lowercase(Locale.ROOT)
        if (bold != null) args["bold"] = bold
        if (italic != null) args["italic"] = italic
        if (underline != null) args["underline"] = underline
        if (sizePt != null && sizePt > 0f) args["size"] = sizePt
        if (!colorHex.isNullOrBlank()) args["color"] = colorHex
        if (!align.isNullOrBlank()) args["align"] = align
        ArtefactEngineManager.tool("text_edit", args)
        refreshInfo()
    }

    suspend fun addInkStroke(
        pageIndex: Int,
        pointsPt: List<Pair<Float, Float>>,
        colorHex: String,
        widthPt: Float,
        opacity: Float = 1f
    ) {
        val stroke = pointsPt.map { (x, y) -> listOf(x, y) }
        ArtefactEngineManager.tool(
            "comment_add",
            mapOf(
                "doc" to docId,
                "page" to pageIndex + 1,
                "type" to "ink",
                "strokes" to listOf(stroke),
                "color" to colorHex,
                "width" to widthPt.coerceAtLeast(0.5f),
                "opacity" to opacity.coerceIn(0.05f, 1f)
            )
        )
        refreshInfo()
    }

    suspend fun addMarkup(
        pageIndex: Int,
        type: String,
        quads: List<List<Float>>,
        colorHex: String,
        opacity: Float = 0.4f,
        contents: String? = null
    ) {
        ArtefactEngineManager.tool(
            "comment_add",
            mapOf(
                "doc" to docId,
                "page" to pageIndex + 1,
                "type" to type,
                "quads" to quads,
                "color" to colorHex,
                "opacity" to opacity,
                "contents" to contents
            )
        )
        refreshInfo()
    }

    suspend fun addShapeOrTextBox(
        pageIndex: Int,
        type: String,
        rectPt: List<Float>,
        colorHex: String,
        widthPt: Float = 2f,
        contents: String? = null,
        fontSizePt: Float? = null,
        fillHex: String? = null
    ) {
        ArtefactEngineManager.tool(
            "comment_add",
            mapOf(
                "doc" to docId,
                "page" to pageIndex + 1,
                "type" to type,
                "rect" to rectPt,
                "color" to colorHex,
                "width" to widthPt,
                "contents" to contents,
                "font_size" to fontSizePt,
                "fill" to fillHex
            )
        )
        refreshInfo()
    }

    suspend fun addStickyNote(
        pageIndex: Int,
        xPt: Float,
        yPt: Float,
        contents: String,
        colorHex: String
    ) {
        ArtefactEngineManager.tool(
            "comment_add",
            mapOf(
                "doc" to docId,
                "page" to pageIndex + 1,
                "type" to "note",
                "at" to listOf(xPt, yPt),
                "contents" to contents,
                "color" to colorHex
            )
        )
        refreshInfo()
    }

    suspend fun addStamp(
        pageIndex: Int,
        xPt: Float,
        yPt: Float,
        stampName: String,
        dynamic: Boolean = true
    ) {
        ArtefactEngineManager.tool(
            "comment_add",
            mapOf(
                "doc" to docId,
                "page" to pageIndex + 1,
                "type" to "stamp",
                "at" to listOf(xPt, yPt),
                "stamp" to stampName,
                "dynamic" to dynamic
            )
        )
        refreshInfo()
    }

    suspend fun deleteComment(pageZeroBased: Int, indexZeroBased: Int) {
        ArtefactEngineManager.tool(
            "comment_delete",
            mapOf(
                "doc" to docId,
                "page" to pageZeroBased + 1,
                "index" to indexZeroBased + 1
            )
        )
        refreshInfo()
    }

    suspend fun replyToComment(pageZeroBased: Int, indexZeroBased: Int, text: String) {
        ArtefactEngineManager.tool(
            "comment_reply",
            mapOf(
                "doc" to docId,
                "page" to pageZeroBased + 1,
                "index" to indexZeroBased + 1,
                "text" to text
            )
        )
        refreshInfo()
    }

    suspend fun fillFormValues(values: Map<String, Any>) {
        ArtefactEngineManager.tool(
            "form_fill",
            mapOf("doc" to docId, "values" to values)
        )
        refreshInfo()
    }

    suspend fun detectFormFields(): JSONObject {
        val res = ArtefactEngineManager.tool("form_detect_fields", mapOf("doc" to docId))
        refreshInfo()
        return res
    }

    suspend fun resetForm() {
        ArtefactEngineManager.tool("form_reset", mapOf("doc" to docId))
        refreshInfo()
    }

    suspend fun listSignatures(): JSONObject =
        ArtefactEngineManager.tool("sign_list", mapOf("doc" to docId))

    suspend fun signDocument(
        p12File: File,
        password: String,
        outFile: File,
        pageIndex: Int,
        rectPt: List<Float>?,
        fieldName: String? = null,
        graphicText: String? = null,
        graphicStrokes: List<List<List<Float>>>? = null,
        reason: String? = null,
        location: String? = null
    ): JSONObject {
        outFile.parentFile?.mkdirs()
        val graphic = when {
            !graphicStrokes.isNullOrEmpty() -> mapOf("strokes" to graphicStrokes)
            !graphicText.isNullOrBlank() -> mapOf("text" to graphicText)
            else -> null
        }
        val res = ArtefactEngineManager.tool(
            "sign_document",
            mapOf(
                "doc" to docId,
                "id" to p12File.absolutePath,
                "password" to password,
                "out" to outFile.absolutePath,
                "page" to if (fieldName.isNullOrBlank()) pageIndex + 1 else null,
                "rect" to if (fieldName.isNullOrBlank()) rectPt else null,
                "field" to fieldName?.takeIf { it.isNotBlank() },
                "graphic" to graphic,
                "reason" to reason?.takeIf { it.isNotBlank() },
                "location" to location?.takeIf { it.isNotBlank() }
            )
        )
        refreshInfo()
        return res
    }

    suspend fun rotatePage(pageIndex: Int, degrees: Int = 90) {
        ArtefactEngineManager.tool(
            "page_rotate",
            mapOf("doc" to docId, "pages" to listOf(pageIndex + 1), "degrees" to degrees)
        )
        refreshInfo()
    }

    suspend fun movePage(fromZeroBased: Int, toZeroBased: Int) {
        ArtefactEngineManager.tool(
            "page_move",
            mapOf("doc" to docId, "pages" to listOf(fromZeroBased + 1), "to" to toZeroBased + 1)
        )
        refreshInfo()
    }

    suspend fun duplicatePage(pageIndex: Int) {
        ArtefactEngineManager.tool(
            "page_duplicate",
            mapOf("doc" to docId, "pages" to listOf(pageIndex + 1))
        )
        refreshInfo()
    }

    suspend fun deletePage(pageIndex: Int) {
        ArtefactEngineManager.tool(
            "page_delete",
            mapOf("doc" to docId, "pages" to listOf(pageIndex + 1))
        )
        refreshInfo()
    }

    suspend fun insertBlankPage(atZeroBased: Int) {
        ArtefactEngineManager.tool(
            "page_insert_blank",
            mapOf("doc" to docId, "at" to atZeroBased + 1)
        )
        refreshInfo()
    }

    suspend fun extractPage(pageIndex: Int, outFile: File) {
        outFile.parentFile?.mkdirs()
        ArtefactEngineManager.tool(
            "page_extract",
            mapOf("doc" to docId, "pages" to listOf(pageIndex + 1), "out" to outFile.absolutePath)
        )
    }

    suspend fun optimize(outFile: File, preset: String = "mobile"): JSONObject {
        outFile.parentFile?.mkdirs()
        return ArtefactEngineManager.tool(
            "doc_optimize",
            mapOf("doc" to docId, "path" to outFile.absolutePath, "preset" to preset)
        )
    }

    suspend fun protect(openPassword: String?, permissionsPassword: String?) {
        ArtefactEngineManager.tool(
            "doc_protect",
            mapOf(
                "doc" to docId,
                "open_password" to openPassword?.takeIf { it.isNotEmpty() },
                "permissions_password" to permissionsPassword?.takeIf { it.isNotEmpty() }
            )
        )
        refreshInfo()
    }

    suspend fun unprotect() {
        ArtefactEngineManager.tool("doc_unprotect", mapOf("doc" to docId))
        refreshInfo()
    }

    suspend fun splitEvery(everyPages: Int, outDir: File): List<File> {
        outDir.mkdirs()
        ArtefactEngineManager.tool(
            "doc_split",
            mapOf("doc" to docId, "every" to everyPages.coerceAtLeast(1), "out_dir" to outDir.absolutePath)
        )
        return outDir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    suspend fun undo() {
        ArtefactEngineManager.tool("edit_undo", mapOf("doc" to docId))
        refreshInfo()
    }

    suspend fun redo() {
        ArtefactEngineManager.tool("edit_redo", mapOf("doc" to docId))
        refreshInfo()
    }

    suspend fun save(outFile: File, full: Boolean = false) {
        outFile.parentFile?.mkdirs()
        ArtefactEngineManager.tool(
            "doc_save",
            mapOf("doc" to docId, "path" to outFile.absolutePath, "full" to full)
        )
        refreshInfo()
    }

    suspend fun exportAllImages(outDir: File): List<File> {
        outDir.mkdirs()
        ArtefactEngineManager.tool(
            "doc_export_all_images",
            mapOf("doc" to docId, "folder" to outDir.absolutePath)
        )
        return outDir.listFiles { f -> f.isFile }?.sortedBy { it.name }.orEmpty()
    }

    suspend fun exportPlainText(outFile: File) {
        outFile.parentFile?.mkdirs()
        ArtefactEngineManager.tool(
            "doc_export_text",
            mapOf("doc" to docId, "path" to outFile.absolutePath)
        )
    }

    suspend fun close(discardChanges: Boolean = true) {
        ArtefactEngineManager.closeDocument(docId, discardChanges)
    }

    companion object {
        suspend fun open(file: File, password: String? = null): Result<ArtefactPdfSession> =
            runCatching {
                val info = ArtefactEngineManager.openDocument(file.absolutePath, password)
                ArtefactPdfSession(file, info)
            }

        suspend fun createDigitalId(
            name: String,
            email: String?,
            organization: String?,
            password: String,
            p12File: File
        ) {
            p12File.parentFile?.mkdirs()
            ArtefactEngineManager.tool(
                "sign_id_create",
                mapOf(
                    "name" to name,
                    "email" to email?.takeIf { it.isNotBlank() },
                    "organization" to organization?.takeIf { it.isNotBlank() },
                    "password" to password,
                    "path" to p12File.absolutePath
                )
            )
        }
    }
}

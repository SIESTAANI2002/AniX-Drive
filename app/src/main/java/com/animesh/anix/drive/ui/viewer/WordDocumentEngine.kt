package com.animesh.anix.drive.ui.viewer

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

enum class DocBlockKind {
    HEADING_1,
    HEADING_2,
    PARAGRAPH,
    BULLET
}

data class DocTextRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false
)

sealed class WordBlock {
    abstract val id: String

    data class TextBlock(
        override val id: String,
        val kind: DocBlockKind,
        val runs: List<DocTextRun>
    ) : WordBlock() {
        val plainText: String get() = runs.joinToString("") { it.text }
    }

    data class TableBlock(
        override val id: String,
        val rows: List<List<String>>
    ) : WordBlock()
}

data class WordDocumentData(
    val blocks: List<WordBlock>,
    val sourceFormat: String,
    val isLegacyFallback: Boolean = false,
    val formatNote: String? = null
) {
    val wordCount: Int
        get() = blocks.sumOf { block ->
            when (block) {
                is WordBlock.TextBlock -> block.plainText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                is WordBlock.TableBlock -> block.rows.flatten().sumOf { it.trim().split(Regex("\\s+")).count { w -> w.isNotEmpty() } }
            }
        }
}

object WordDocumentEngine {

    fun loadFromFile(
        file: File,
        extension: String,
        displayName: String = file.name
    ): WordDocumentData {
        val ext = extension.lowercase(Locale.ROOT)
        return when (ext) {
            "odt" -> parseOdt(file)
            "rtf" -> parseRtf(file)
            "doc" -> parseLegacyDoc(file, displayName)
            else -> parseDocx(file)
        }
    }

    fun parseDocx(file: File): WordDocumentData {
        val blocks = mutableListOf<WordBlock>()
        var nextId = 1
        ZipFile(file).use { zip ->
            val docEntry = zip.getEntry("word/document.xml")
                ?: throw IllegalStateException("Missing word/document.xml in DOCX archive.")
            val bytes = zip.getInputStream(docEntry).use { it.readBytes() }
            val parser = newPullParser(bytes)

            var inTable = false
            var tableRows = mutableListOf<MutableList<String>>()
            var currentTableRow: MutableList<String>? = null
            var inTableCell = false
            var tableCellBuf = StringBuilder()

            var inParagraph = false
            var pStyle = ""
            var isBullet = false
            val runs = mutableListOf<DocTextRun>()
            var inRun = false
            var runBold = false
            var runItalic = false
            val runText = StringBuilder()
            var inText = false

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (localTag(parser.name)) {
                            "tbl" -> {
                                inTable = true
                                tableRows = mutableListOf()
                            }
                            "tr" -> if (inTable) currentTableRow = mutableListOf()
                            "tc" -> if (inTable) {
                                inTableCell = true
                                tableCellBuf = StringBuilder()
                            }
                            "p" -> if (!inTable) {
                                inParagraph = true
                                pStyle = ""
                                isBullet = false
                                runs.clear()
                            }
                            "pStyle" -> if (inParagraph) {
                                pStyle = parser.getAttributeValue(null, "w:val")
                                    ?: parser.getAttributeValue(null, "val")
                                    ?: ""
                            }
                            "numPr" -> if (inParagraph) {
                                isBullet = true
                            }
                            "r" -> {
                                inRun = true
                                runBold = false
                                runItalic = false
                                runText.clear()
                            }
                            "b" -> if (inRun) {
                                val v = parser.getAttributeValue(null, "w:val") ?: parser.getAttributeValue(null, "val")
                                runBold = v != "0" && v != "false"
                            }
                            "i" -> if (inRun) {
                                val v = parser.getAttributeValue(null, "w:val") ?: parser.getAttributeValue(null, "val")
                                runItalic = v != "0" && v != "false"
                            }
                            "t" -> if (inRun) inText = true
                            "tab" -> if (inRun) runText.append("\t")
                            "br" -> if (inRun) runText.append("\n")
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inRun && inText) {
                            runText.append(parser.text.orEmpty())
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (localTag(parser.name)) {
                            "t" -> inText = false
                            "r" -> {
                                val chunk = runText.toString()
                                if (chunk.isNotEmpty()) {
                                    if (inTableCell) {
                                        tableCellBuf.append(chunk)
                                    } else if (inParagraph) {
                                        runs.add(DocTextRun(chunk, bold = runBold, italic = runItalic))
                                    }
                                }
                                inRun = false
                            }
                            "p" -> {
                                if (inTableCell) {
                                    if (tableCellBuf.isNotEmpty() && !tableCellBuf.endsWith("\n")) {
                                        tableCellBuf.append(" ")
                                    }
                                } else if (inParagraph) {
                                    val fullText = runs.joinToString("") { it.text }
                                    if (fullText.isNotBlank()) {
                                        val lowerStyle = pStyle.lowercase(Locale.ROOT)
                                        val kind = when {
                                            lowerStyle.contains("title") || lowerStyle.contains("heading1") || lowerStyle == "h1" -> DocBlockKind.HEADING_1
                                            lowerStyle.contains("heading2") || lowerStyle.contains("subtitle") || lowerStyle == "h2" -> DocBlockKind.HEADING_2
                                            lowerStyle.contains("heading") -> DocBlockKind.HEADING_2
                                            isBullet || lowerStyle.contains("list") -> DocBlockKind.BULLET
                                            else -> DocBlockKind.PARAGRAPH
                                        }
                                        blocks.add(
                                            WordBlock.TextBlock(
                                                id = "b_${nextId++}",
                                                kind = kind,
                                                runs = runs.toList()
                                            )
                                        )
                                    }
                                    inParagraph = false
                                }
                            }
                            "tc" -> if (inTable && inTableCell) {
                                currentTableRow?.add(tableCellBuf.toString().trim())
                                inTableCell = false
                            }
                            "tr" -> if (inTable) {
                                currentTableRow?.let { tableRows.add(it) }
                                currentTableRow = null
                            }
                            "tbl" -> if (inTable) {
                                if (tableRows.isNotEmpty()) {
                                    val maxCols = tableRows.maxOfOrNull { it.size } ?: 1
                                    val normalized = tableRows.map { r ->
                                        if (r.size == maxCols) r else r + List(maxCols - r.size) { "" }
                                    }
                                    blocks.add(WordBlock.TableBlock(id = "b_${nextId++}", rows = normalized))
                                }
                                inTable = false
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }
        return WordDocumentData(
            blocks = blocks.ifEmpty {
                listOf(WordBlock.TextBlock("b_1", DocBlockKind.PARAGRAPH, listOf(DocTextRun(""))))
            },
            sourceFormat = "DOCX"
        )
    }

    private fun parseOdt(file: File): WordDocumentData {
        val blocks = mutableListOf<WordBlock>()
        var nextId = 1
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("content.xml")
            if (entry != null) {
                val parser = newPullParser(zip.getInputStream(entry).use { it.readBytes() })
                var event = parser.eventType
                var captureKind: DocBlockKind? = null
                val buf = StringBuilder()
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (localTag(parser.name)) {
                                "h" -> {
                                    val lvl = (0 until parser.attributeCount)
                                        .firstOrNull { localTag(parser.getAttributeName(it)) == "outline-level" }
                                        ?.let { parser.getAttributeValue(it)?.toIntOrNull() } ?: 1
                                    captureKind = if (lvl <= 1) DocBlockKind.HEADING_1 else DocBlockKind.HEADING_2
                                    buf.clear()
                                }
                                "p" -> {
                                    captureKind = DocBlockKind.PARAGRAPH
                                    buf.clear()
                                }
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (captureKind != null) buf.append(parser.text.orEmpty())
                        }
                        XmlPullParser.END_TAG -> {
                            when (localTag(parser.name)) {
                                "h", "p" -> {
                                    val txt = buf.toString().trim()
                                    if (txt.isNotEmpty()) {
                                        blocks.add(WordBlock.TextBlock("b_${nextId++}", captureKind ?: DocBlockKind.PARAGRAPH, listOf(DocTextRun(txt))))
                                    }
                                    captureKind = null
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        }
        return WordDocumentData(
            blocks = blocks.ifEmpty { listOf(WordBlock.TextBlock("b_1", DocBlockKind.PARAGRAPH, listOf(DocTextRun("")))) },
            sourceFormat = "ODT",
            formatNote = "OpenDocument Text • Edits save as .docx"
        )
    }

    private fun parseRtf(file: File): WordDocumentData {
        val raw = file.readText(Charsets.UTF_8)
        val plain = stripRtf(raw)
        val blocks = plain.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                WordBlock.TextBlock("b_${idx + 1}", DocBlockKind.PARAGRAPH, listOf(DocTextRun(line)))
            }
        return WordDocumentData(
            blocks = blocks.ifEmpty { listOf(WordBlock.TextBlock("b_1", DocBlockKind.PARAGRAPH, listOf(DocTextRun("")))) },
            sourceFormat = "RTF",
            formatNote = "Rich Text Format • Edits save as .docx"
        )
    }

    private fun stripRtf(rtf: String): String {
        val out = StringBuilder()
        var i = 0
        var depth = 0
        var skipDepth = Int.MAX_VALUE
        while (i < rtf.length) {
            val c = rtf[i]
            when (c) {
                '{' -> {
                    depth++
                    i++
                }
                '}' -> {
                    if (depth <= skipDepth) skipDepth = Int.MAX_VALUE
                    depth = (depth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    i++
                    if (i >= rtf.length) break
                    val next = rtf[i]
                    if (next == '\\' || next == '{' || next == '}') {
                        if (depth < skipDepth) out.append(next)
                        i++
                    } else if (next == '\'') {
                        val hex = if (i + 2 < rtf.length) rtf.substring(i + 1, i + 3) else "20"
                        val code = hex.toIntOrNull(16) ?: 32
                        if (depth < skipDepth) out.append(code.toChar())
                        i += 3
                    } else if (next == '*') {
                        skipDepth = minOf(skipDepth, depth)
                        i++
                    } else {
                        val wordStart = i
                        while (i < rtf.length && rtf[i].isLetter()) i++
                        val word = rtf.substring(wordStart, i)
                        while (i < rtf.length && (rtf[i].isDigit() || rtf[i] == '-')) i++
                        if (i < rtf.length && rtf[i] == ' ') i++
                        if (word in setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "object")) {
                            skipDepth = minOf(skipDepth, depth)
                        } else if (word in setOf("par", "line")) {
                            if (depth < skipDepth) out.append('\n')
                        } else if (word == "tab") {
                            if (depth < skipDepth) out.append('\t')
                        }
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (depth < skipDepth) out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun parseLegacyDoc(file: File, displayName: String): WordDocumentData {
        val raw = file.readBytes()
        val head = String(raw, 0, raw.size.coerceAtMost(512), Charsets.UTF_8).trimStart()
        if (head.startsWith("{\\rtf", ignoreCase = true)) {
            return parseRtf(file)
        }
        val lines = mutableListOf<String>()
        val ascii = StringBuilder()
        for (b in raw) {
            val ch = b.toInt() and 0xFF
            if (ch in 32..126) {
                ascii.append(ch.toChar())
            } else {
                val s = ascii.toString().trim()
                if (s.length >= 6 && s.count { it.isLetter() } >= 4 &&
                    !s.contains("Microsoft Word", ignoreCase = true) &&
                    !s.contains("Root Entry", ignoreCase = true)
                ) {
                    lines.add(s)
                }
                ascii.clear()
            }
            if (lines.size >= 250) break
        }
        val blocks = if (lines.isEmpty()) {
            listOf(
                WordBlock.TextBlock(
                    "b_1",
                    DocBlockKind.PARAGRAPH,
                    listOf(DocTextRun("Legacy binary .doc file ($displayName). Tap Open External for full MS Word layout, or edit text here and save as modern .docx."))
                )
            )
        } else {
            lines.mapIndexed { idx, s ->
                WordBlock.TextBlock("b_${idx + 1}", DocBlockKind.PARAGRAPH, listOf(DocTextRun(s)))
            }
        }
        return WordDocumentData(
            blocks = blocks,
            sourceFormat = "DOC",
            isLegacyFallback = true,
            formatNote = "Legacy binary .doc preview • Edits save as modern .docx"
        )
    }

    fun saveToDocx(doc: WordDocumentData, originalFile: File?, outFile: File) {
        val documentXmlBytes = buildDocumentXml(doc.blocks).toByteArray(Charsets.UTF_8)
        val isOriginalZip = originalFile != null && originalFile.exists() && runCatching {
            ZipFile(originalFile).use { zip -> zip.getEntry("word/document.xml") != null }
        }.getOrDefault(false)

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            if (isOriginalZip && originalFile != null) {
                ZipFile(originalFile).use { origZip ->
                    val entries = origZip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        if (entry.isDirectory || entry.name == "word/document.xml") continue
                        zos.putNextEntry(ZipEntry(entry.name))
                        origZip.getInputStream(entry).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } else {
                writeZipEntry(zos, "[Content_Types].xml", buildMinimalContentTypesXml().toByteArray(Charsets.UTF_8))
                writeZipEntry(zos, "_rels/.rels", buildMinimalRootRelsXml().toByteArray(Charsets.UTF_8))
                writeZipEntry(zos, "word/_rels/document.xml.rels", buildMinimalDocRelsXml().toByteArray(Charsets.UTF_8))
            }
            writeZipEntry(zos, "word/document.xml", documentXmlBytes)
        }
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }

    private fun buildDocumentXml(blocks: List<WordBlock>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
        for (block in blocks) {
            when (block) {
                is WordBlock.TextBlock -> {
                    sb.append("<w:p>")
                    when (block.kind) {
                        DocBlockKind.HEADING_1 -> sb.append("""<w:pPr><w:pStyle w:val="Heading1"/></w:pPr>""")
                        DocBlockKind.HEADING_2 -> sb.append("""<w:pPr><w:pStyle w:val="Heading2"/></w:pPr>""")
                        DocBlockKind.BULLET -> sb.append("""<w:pPr><w:numPr><w:ilvl w:val="0"/><w:numId w:val="1"/></w:numPr></w:pPr>""")
                        DocBlockKind.PARAGRAPH -> Unit
                    }
                    val safeRuns = block.runs.ifEmpty { listOf(DocTextRun("")) }
                    for (run in safeRuns) {
                        sb.append("<w:r>")
                        if (run.bold || run.italic) {
                            sb.append("<w:rPr>")
                            if (run.bold) sb.append("<w:b/>")
                            if (run.italic) sb.append("<w:i/>")
                            sb.append("</w:rPr>")
                        }
                        sb.append("""<w:t xml:space="preserve">${DocumentPrintHelper.escapeHtml(run.text)}</w:t>""")
                        sb.append("</w:r>")
                    }
                    sb.append("</w:p>")
                }
                is WordBlock.TableBlock -> {
                    sb.append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/></w:tblPr>")
                    for (row in block.rows) {
                        sb.append("<w:tr>")
                        for (cell in row) {
                            sb.append("<w:tc><w:p><w:r><w:t xml:space=\"preserve\">${DocumentPrintHelper.escapeHtml(cell)}</w:t></w:r></w:p></w:tc>")
                        }
                        sb.append("</w:tr>")
                    }
                    sb.append("</w:tbl>")
                }
            }
        }
        sb.append("<w:sectPr/></w:body></w:document>")
        return sb.toString()
    }

    private fun buildMinimalContentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    private fun buildMinimalRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private fun buildMinimalDocRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>"""

    fun toPrintHtml(title: String, doc: WordDocumentData): String {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"/>")
        sb.append("<style>")
        sb.append("body{font-family:Georgia,serif;font-size:13px;line-height:1.55;margin:28px;color:#111827;}")
        sb.append("h1{font-size:22px;margin:14px 0 8px 0;color:#1a73e8;}")
        sb.append("h2{font-size:17px;margin:12px 0 6px 0;color:#1e293b;}")
        sb.append("p{margin:6px 0;}")
        sb.append("li{margin:4px 0 4px 18px;}")
        sb.append("table{border-collapse:collapse;width:100%;margin:12px 0;font-family:sans-serif;font-size:12px;}")
        sb.append("td{border:1px solid #cbd5e1;padding:6px 8px;vertical-align:top;}")
        sb.append("</style></head><body>")
        for (block in doc.blocks) {
            when (block) {
                is WordBlock.TextBlock -> {
                    val inner = block.runs.joinToString("") { run ->
                        var chunk = DocumentPrintHelper.escapeHtml(run.text)
                        if (run.bold) chunk = "<strong>$chunk</strong>"
                        if (run.italic) chunk = "<em>$chunk</em>"
                        chunk
                    }
                    when (block.kind) {
                        DocBlockKind.HEADING_1 -> sb.append("<h1>$inner</h1>")
                        DocBlockKind.HEADING_2 -> sb.append("<h2>$inner</h2>")
                        DocBlockKind.BULLET -> sb.append("<ul><li>$inner</li></ul>")
                        DocBlockKind.PARAGRAPH -> sb.append("<p>$inner</p>")
                    }
                }
                is WordBlock.TableBlock -> {
                    sb.append("<table>")
                    for (row in block.rows) {
                        sb.append("<tr>")
                        for (cell in row) {
                            sb.append("<td>").append(DocumentPrintHelper.escapeHtml(cell)).append("</td>")
                        }
                        sb.append("</tr>")
                    }
                    sb.append("</table>")
                }
            }
        }
        sb.append("</body></html>")
        return sb.toString()
    }

    private fun localTag(name: String?): String = name?.substringAfter(':') ?: ""

    private fun newPullParser(bytes: ByteArray): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newPullParser().apply {
            setInput(StringReader(String(bytes, Charset.forName("UTF-8"))))
        }
    }
}

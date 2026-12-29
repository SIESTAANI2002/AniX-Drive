package com.animesh.anix.drive.ui.viewer

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class SpreadsheetCell(
    val value: String,
    val formula: String? = null
)

data class SpreadsheetSheet(
    val name: String,
    val rows: List<List<SpreadsheetCell>>
) {
    val maxColumns: Int
        get() = (rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)

    val maxRows: Int
        get() = rows.size.coerceAtLeast(1)
}

data class SpreadsheetWorkbook(
    val sheets: List<SpreadsheetSheet>,
    val sourceFormat: String,
    val isLegacyReadOnlyFallback: Boolean = false,
    val formatNote: String? = null
)

object SpreadsheetEngine {

    fun columnIndexToName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    fun columnNameToIndex(colRef: String): Int {
        var result = 0
        for (ch in colRef) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                result = result * 26 + (ch - 'a' + 1)
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    fun parseCellReference(ref: String): Pair<Int, Int>? {
        val letters = ref.takeWhile { it.isLetter() }
        val digits = ref.drop(letters.length)
        val row = digits.toIntOrNull() ?: return null
        if (letters.isEmpty() || row <= 0) return null
        return (row - 1) to columnNameToIndex(letters)
    }

    fun loadFromFile(
        file: File,
        extension: String,
        displayName: String = file.name
    ): SpreadsheetWorkbook {
        val ext = extension.lowercase(Locale.ROOT)
        return when (ext) {
            "csv" -> parseDelimitedFile(file, ',', "CSV")
            "tsv" -> parseDelimitedFile(file, '\t', "TSV")
            "ods" -> parseOds(file)
            "xls" -> parseLegacyOrXmlXls(file, displayName)
            else -> parseXlsx(file)
        }
    }

    private fun parseDelimitedFile(file: File, delimiter: Char, formatName: String): SpreadsheetWorkbook {
        val text = file.readText(Charsets.UTF_8)
        val parsedRows = parseDelimitedText(text, delimiter)
        val sheet = SpreadsheetSheet(
            name = file.nameWithoutExtension.ifBlank { "Sheet1" },
            rows = if (parsedRows.isEmpty()) listOf(listOf(SpreadsheetCell(""))) else parsedRows
        )
        return SpreadsheetWorkbook(
            sheets = listOf(sheet),
            sourceFormat = formatName
        )
    }

    fun parseDelimitedText(content: String, delimiter: Char): List<List<SpreadsheetCell>> {
        val rows = mutableListOf<List<SpreadsheetCell>>()
        var currentRow = mutableListOf<SpreadsheetCell>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val clean = content.removePrefix("\uFEFF")
        while (i < clean.length) {
            val c = clean[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < clean.length && clean[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(cellFromRaw(field.toString()))
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < clean.length && clean[i + 1] == '\n') i++
                        currentRow.add(cellFromRaw(field.toString()))
                        field.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(cellFromRaw(field.toString()))
                        field.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cellFromRaw(field.toString()))
            rows.add(currentRow)
        }
        return rows
    }

    private fun cellFromRaw(raw: String): SpreadsheetCell {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("=")) {
            SpreadsheetCell(value = raw, formula = trimmed.drop(1))
        } else {
            SpreadsheetCell(value = raw)
        }
    }

    fun parseXlsx(file: File): SpreadsheetWorkbook {
        ZipFile(file).use { zip ->
            val sharedStrings = zip.getEntry("xl/sharedStrings.xml")?.let { entry ->
                zip.getInputStream(entry).use { parseSharedStringsXml(it.readBytes()) }
            } ?: emptyList()

            val relsMap = zip.getEntry("xl/_rels/workbook.xml.rels")?.let { entry ->
                zip.getInputStream(entry).use { parseWorkbookRels(it.readBytes()) }
            } ?: emptyMap()

            val sheetSpecs = zip.getEntry("xl/workbook.xml")?.let { entry ->
                zip.getInputStream(entry).use { parseWorkbookSheets(it.readBytes()) }
            } ?: emptyList()

            val resolvedSheets = mutableListOf<SpreadsheetSheet>()
            if (sheetSpecs.isNotEmpty()) {
                sheetSpecs.forEachIndexed { idx, (name, relId) ->
                    val rawTarget = relId?.let { relsMap[it] } ?: "worksheets/sheet${idx + 1}.xml"
                    val normalizedPath = normalizeXlPath(rawTarget)
                    val entry = zip.getEntry(normalizedPath)
                        ?: zip.getEntry("xl/worksheets/sheet${idx + 1}.xml")
                    if (entry != null) {
                        val rows = zip.getInputStream(entry).use {
                            parseWorksheetXml(it.readBytes(), sharedStrings)
                        }
                        resolvedSheets.add(
                            SpreadsheetSheet(
                                name = name.ifBlank { "Sheet${idx + 1}" },
                                rows = normalizeGrid(rows)
                            )
                        )
                    }
                }
            }

            if (resolvedSheets.isEmpty()) {
                val fallbackEntries = zip.entries().asSequence()
                    .filter { !it.isDirectory && it.name.startsWith("xl/worksheets/sheet") && it.name.endsWith(".xml") }
                    .sortedBy { it.name }
                    .toList()
                fallbackEntries.forEachIndexed { idx, entry ->
                    val rows = zip.getInputStream(entry).use {
                        parseWorksheetXml(it.readBytes(), sharedStrings)
                    }
                    resolvedSheets.add(
                        SpreadsheetSheet(
                            name = "Sheet${idx + 1}",
                            rows = normalizeGrid(rows)
                        )
                    )
                }
            }

            if (resolvedSheets.isEmpty()) {
                resolvedSheets.add(SpreadsheetSheet("Sheet1", listOf(listOf(SpreadsheetCell("")))))
            }

            return SpreadsheetWorkbook(
                sheets = resolvedSheets,
                sourceFormat = "XLSX"
            )
        }
    }

    private fun normalizeXlPath(target: String): String {
        val clean = target.trimStart('/')
        return if (clean.startsWith("xl/")) clean else "xl/$clean"
    }

    private fun parseSharedStringsXml(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = newPullParser(bytes)
        var inSi = false
        var inT = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "si" -> {
                            inSi = true
                            current.clear()
                        }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "t" -> inT = false
                        "si" -> {
                            list.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = newPullParser(bytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localTag(parser.name) == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    map[id] = target
                }
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray): List<Pair<String, String?>> {
        val result = mutableListOf<Pair<String, String?>>()
        val parser = newPullParser(bytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localTag(parser.name) == "sheet") {
                val name = parser.getAttributeValue(null, "name").orEmpty()
                val relId = (0 until parser.attributeCount)
                    .firstOrNull { localTag(parser.getAttributeName(it)) == "id" }
                    ?.let { parser.getAttributeValue(it) }
                result.add(name to relId)
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<SpreadsheetCell>> {
        val sparseRows = sortedMapOf<Int, MutableMap<Int, SpreadsheetCell>>()
        val parser = newPullParser(bytes)
        var event = parser.eventType
        var currentRowIdx = 0
        var currentColIdx = 0
        var currentCellType: String? = null
        var inCell = false
        var inV = false
        var inT = false
        var inF = false
        val valueBuf = StringBuilder()
        val formulaBuf = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "row" -> {
                            val r = parser.getAttributeValue(null, "r")?.toIntOrNull()
                            currentRowIdx = if (r != null && r > 0) r - 1 else (sparseRows.keys.maxOrNull()?.plus(1) ?: 0)
                            currentColIdx = 0
                        }
                        "c" -> {
                            inCell = true
                            val ref = parser.getAttributeValue(null, "r")
                            val parsed = ref?.let { parseCellReference(it) }
                            if (parsed != null) {
                                currentRowIdx = parsed.first
                                currentColIdx = parsed.second
                            }
                            currentCellType = parser.getAttributeValue(null, "t")
                            valueBuf.clear()
                            formulaBuf.clear()
                        }
                        "v" -> if (inCell) inV = true
                        "t" -> if (inCell) inT = true
                        "f" -> if (inCell) inF = true
                    }
                }
                XmlPullParser.TEXT -> {
                    val txt = parser.text.orEmpty()
                    if (inCell && (inV || inT)) valueBuf.append(txt)
                    if (inCell && inF) formulaBuf.append(txt)
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "v" -> inV = false
                        "t" -> inT = false
                        "f" -> inF = false
                        "c" -> {
                            val rawV = valueBuf.toString()
                            val displayVal = when (currentCellType) {
                                "s" -> rawV.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: rawV
                                "b" -> if (rawV == "1") "TRUE" else "FALSE"
                                else -> rawV
                            }
                            val formula = formulaBuf.toString().takeIf { it.isNotBlank() }
                            val finalDisplay = if (displayVal.isBlank() && formula != null) "=$formula" else displayVal
                            if (finalDisplay.isNotEmpty() || formula != null) {
                                sparseRows.getOrPut(currentRowIdx) { mutableMapOf() }[currentColIdx] =
                                    SpreadsheetCell(value = finalDisplay, formula = formula)
                            }
                            currentColIdx++
                            inCell = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        if (sparseRows.isEmpty()) return emptyList()
        val maxRow = sparseRows.keys.maxOrNull()?.coerceAtMost(5000) ?: 0
        val maxCol = sparseRows.values.flatMap { it.keys }.maxOrNull()?.coerceAtMost(200) ?: 0
        val result = ArrayList<List<SpreadsheetCell>>(maxRow + 1)
        for (r in 0..maxRow) {
            val rowMap = sparseRows[r]
            val rowList = ArrayList<SpreadsheetCell>(maxCol + 1)
            for (c in 0..maxCol) {
                rowList.add(rowMap?.get(c) ?: SpreadsheetCell(""))
            }
            result.add(rowList)
        }
        return result
    }

    private fun parseOds(file: File): SpreadsheetWorkbook {
        val sheets = mutableListOf<SpreadsheetSheet>()
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("content.xml")
            if (entry != null) {
                val parser = newPullParser(zip.getInputStream(entry).use { it.readBytes() })
                var currentSheetName = "Sheet1"
                val currentRows = mutableListOf<MutableList<SpreadsheetCell>>()
                var currentRow: MutableList<SpreadsheetCell>? = null
                var cellBuf = StringBuilder()
                var inCell = false
                var inP = false
                var repeatCols = 1
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (localTag(parser.name)) {
                                "table" -> {
                                    currentSheetName = parser.getAttributeValue(null, "table:name")
                                        ?: parser.getAttributeValue(null, "name")
                                        ?: "Sheet${sheets.size + 1}"
                                    currentRows.clear()
                                }
                                "table-row" -> currentRow = mutableListOf()
                                "table-cell" -> {
                                    inCell = true
                                    cellBuf = StringBuilder()
                                    val rep = (0 until parser.attributeCount)
                                        .firstOrNull { localTag(parser.getAttributeName(it)) == "number-columns-repeated" }
                                        ?.let { parser.getAttributeValue(it)?.toIntOrNull() } ?: 1
                                    repeatCols = rep.coerceIn(1, 32)
                                }
                                "p" -> if (inCell) inP = true
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inCell && inP) cellBuf.append(parser.text.orEmpty())
                        }
                        XmlPullParser.END_TAG -> {
                            when (localTag(parser.name)) {
                                "p" -> inP = false
                                "table-cell" -> {
                                    val text = cellBuf.toString()
                                    if (text.isNotEmpty() || (currentRow?.size ?: 0) < 24) {
                                        val count = if (text.isEmpty() && repeatCols > 8) 1 else repeatCols
                                        repeat(count) { currentRow?.add(SpreadsheetCell(text)) }
                                    }
                                    inCell = false
                                }
                                "table-row" -> {
                                    currentRow?.let { row ->
                                        if (row.any { it.value.isNotEmpty() } || currentRows.size < 200) {
                                            currentRows.add(row)
                                        }
                                    }
                                    currentRow = null
                                }
                                "table" -> {
                                    sheets.add(SpreadsheetSheet(currentSheetName, normalizeGrid(currentRows)))
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        }
        return SpreadsheetWorkbook(
            sheets = sheets.ifEmpty { listOf(SpreadsheetSheet("Sheet1", listOf(listOf(SpreadsheetCell(""))))) },
            sourceFormat = "ODS"
        )
    }

    private fun parseLegacyOrXmlXls(file: File, displayName: String): SpreadsheetWorkbook {
        val rawBytes = file.readBytes()
        val head = String(rawBytes, 0, rawBytes.size.coerceAtMost(512), Charsets.UTF_8).trimStart()
        if (head.startsWith("<") && (head.contains("<Workbook", ignoreCase = true) || head.contains("<html", ignoreCase = true) || head.contains("<table", ignoreCase = true))) {
            // XML Spreadsheet 2003 or HTML export masquerading as .xls
            val rows = extractSimpleHtmlOrXmlTableRows(String(rawBytes, Charsets.UTF_8))
            return SpreadsheetWorkbook(
                sheets = listOf(SpreadsheetSheet("Sheet1", normalizeGrid(rows))),
                sourceFormat = "XLS",
                formatNote = "Opened XML/HTML spreadsheet • Edits save as .xlsx"
            )
        }
        // Binary OLE2 .xls fallback: extract readable ASCII/UTF-16LE strings into clean preview rows
        val extractedStrings = extractBinaryStrings(rawBytes)
        val previewRows = if (extractedStrings.isEmpty()) {
            listOf(listOf(SpreadsheetCell("Legacy binary .xls file ($displayName) — tap Open External for full Excel formatting or edit cells below to save as .xlsx.")))
        } else {
            extractedStrings.chunked(4).take(120).map { chunk ->
                chunk.map { SpreadsheetCell(it) }
            }
        }
        return SpreadsheetWorkbook(
            sheets = listOf(SpreadsheetSheet("Preview", normalizeGrid(previewRows))),
            sourceFormat = "XLS",
            isLegacyReadOnlyFallback = true,
            formatNote = "Legacy binary .xls preview • Edits save as modern .xlsx"
        )
    }

    private fun extractSimpleHtmlOrXmlTableRows(content: String): List<List<SpreadsheetCell>> {
        val rowMatches = Regex("<(?:tr|Row)[^>]*>(.*?)</(?:tr|Row)>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(content)
        val out = mutableListOf<List<SpreadsheetCell>>()
        for (rm in rowMatches) {
            val cells = Regex("<(?:td|th|Cell|Data)[^>]*>(.*?)</(?:td|th|Cell|Data)>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .findAll(rm.groupValues[1])
                .map { SpreadsheetCell(it.groupValues[1].replace(Regex("<[^>]+>"), "").trim()) }
                .toList()
            if (cells.isNotEmpty()) out.add(cells)
        }
        return out
    }

    private fun extractBinaryStrings(bytes: ByteArray): List<String> {
        val out = LinkedHashSet<String>()
        val ascii = StringBuilder()
        for (b in bytes) {
            val ch = b.toInt() and 0xFF
            if (ch in 32..126) {
                ascii.append(ch.toChar())
            } else {
                val s = ascii.toString().trim()
                if (s.length >= 3 && s.any { it.isLetterOrDigit() } && !s.startsWith("Microsoft") && !s.contains("Root Entry")) {
                    out.add(s)
                }
                ascii.clear()
            }
            if (out.size >= 400) break
        }
        return out.toList()
    }

    private fun normalizeGrid(rows: List<List<SpreadsheetCell>>): List<List<SpreadsheetCell>> {
        if (rows.isEmpty()) return listOf(listOf(SpreadsheetCell("")))
        val cols = (rows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
        return rows.map { row ->
            if (row.size == cols) row
            else row + List(cols - row.size) { SpreadsheetCell("") }
        }
    }

    fun saveToCsv(sheet: SpreadsheetSheet, delimiter: Char, outFile: File) {
        val sb = StringBuilder()
        sheet.rows.forEachIndexed { rowIdx, row ->
            val lastNonEmpty = row.indexOfLast { it.value.isNotEmpty() || !it.formula.isNullOrBlank() }
            val cols = if (lastNonEmpty >= 0) row.subList(0, lastNonEmpty + 1) else emptyList()
            cols.forEachIndexed { colIdx, cell ->
                if (colIdx > 0) sb.append(delimiter)
                val raw = if (!cell.formula.isNullOrBlank()) "=${cell.formula}" else cell.value
                val needsQuotes = raw.contains(delimiter) || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
                if (needsQuotes) {
                    sb.append('"').append(raw.replace("\"", "\"\"")).append('"')
                } else {
                    sb.append(raw)
                }
            }
            if (rowIdx < sheet.rows.lastIndex) sb.append('\n')
        }
        outFile.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun saveToXlsx(workbook: SpreadsheetWorkbook, originalFile: File?, outFile: File) {
        val sheets = workbook.sheets.ifEmpty { listOf(SpreadsheetSheet("Sheet1", listOf(listOf(SpreadsheetCell(""))))) }
        val sharedStringsList = mutableListOf<String>()
        val sharedStringIndex = mutableMapOf<String, Int>()

        fun internString(s: String): Int {
            return sharedStringIndex.getOrPut(s) {
                sharedStringsList.add(s)
                sharedStringsList.lastIndex
            }
        }

        val sheetXmlBytes = sheets.map { sheet ->
            buildWorksheetXml(sheet, ::internString).toByteArray(Charsets.UTF_8)
        }
        val sharedStringsBytes = buildSharedStringsXml(sharedStringsList).toByteArray(Charsets.UTF_8)
        val workbookXmlBytes = buildWorkbookXml(sheets).toByteArray(Charsets.UTF_8)
        val workbookRelsBytes = buildWorkbookRelsXml(sheets.size).toByteArray(Charsets.UTF_8)
        val contentTypesBytes = buildContentTypesXml(sheets.size).toByteArray(Charsets.UTF_8)
        val rootRelsBytes = buildRootRelsXml().toByteArray(Charsets.UTF_8)
        val stylesBytes = buildMinimalStylesXml().toByteArray(Charsets.UTF_8)

        val isOriginalZip = originalFile != null && originalFile.exists() && runCatching {
            ZipFile(originalFile).use { true }
        }.getOrDefault(false)

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            val replaced = setOf(
                "[Content_Types].xml",
                "_rels/.rels",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/sharedStrings.xml"
            )
            if (isOriginalZip && originalFile != null) {
                ZipFile(originalFile).use { origZip ->
                    val entries = origZip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        val name = entry.name
                        if (entry.isDirectory) continue
                        if (name in replaced || name.startsWith("xl/worksheets/sheet")) continue
                        zos.putNextEntry(ZipEntry(name))
                        origZip.getInputStream(entry).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } else {
                writeZipEntry(zos, "xl/styles.xml", stylesBytes)
            }

            writeZipEntry(zos, "[Content_Types].xml", contentTypesBytes)
            writeZipEntry(zos, "_rels/.rels", rootRelsBytes)
            writeZipEntry(zos, "xl/workbook.xml", workbookXmlBytes)
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsBytes)
            writeZipEntry(zos, "xl/sharedStrings.xml", sharedStringsBytes)
            sheetXmlBytes.forEachIndexed { idx, bytes ->
                writeZipEntry(zos, "xl/worksheets/sheet${idx + 1}.xml", bytes)
            }
        }
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }

    private fun buildWorksheetXml(sheet: SpreadsheetSheet, internString: (String) -> Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        sheet.rows.forEachIndexed { rIdx, row ->
            val hasAny = row.any { it.value.isNotEmpty() || !it.formula.isNullOrBlank() }
            if (!hasAny) return@forEachIndexed
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${columnIndexToName(cIdx)}$rowNum"
                val formula = cell.formula?.takeIf { it.isNotBlank() }
                val value = cell.value
                if (formula != null) {
                    val numeric = value.toDoubleOrNull()
                    if (numeric != null) {
                        sb.append("""<c r="$ref"><f>${escapeXml(formula)}</f><v>$value</v></c>""")
                    } else {
                        sb.append("""<c r="$ref" t="str"><f>${escapeXml(formula)}</f><v>${escapeXml(value)}</v></c>""")
                    }
                } else if (value.isNotEmpty()) {
                    val numeric = value.toDoubleOrNull()
                    if (numeric != null && !value.startsWith("0") || value == "0") {
                        sb.append("""<c r="$ref"><v>$value</v></c>""")
                    } else {
                        val ssIdx = internString(value)
                        sb.append("""<c r="$ref" t="s"><v>$ssIdx</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildSharedStringsXml(strings: List<String>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${strings.size}" uniqueCount="${strings.size}">""")
        for (s in strings) {
            sb.append("""<si><t xml:space="preserve">${escapeXml(s)}</t></si>""")
        }
        sb.append("</sst>")
        return sb.toString()
    }

    private fun buildWorkbookXml(sheets: List<SpreadsheetSheet>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
        sheets.forEachIndexed { idx, sheet ->
            sb.append("""<sheet name="${escapeXml(sheet.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        sb.append("</sheets></workbook>")
        return sb.toString()
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            sb.append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        sb.append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>""")
        sb.append("""<Relationship Id="rId${sheetCount + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        sb.append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        sb.append("""<Default Extension="xml" ContentType="application/xml"/>""")
        sb.append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        sb.append("""<Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>""")
        sb.append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            sb.append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        sb.append("</Types>")
        return sb.toString()
    }

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildMinimalStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>
  <fills count="1"><fill><patternFill patternType="none"/></fill></fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/></cellXfs>
</styleSheet>"""

    fun toPrintHtml(title: String, sheet: SpreadsheetSheet): String {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"/>")
        sb.append("<style>")
        sb.append("body{font-family:sans-serif;font-size:11px;margin:16px;color:#111;}")
        sb.append("h2{font-size:15px;margin:0 0 8px 0;color:#1e8e3e;}")
        sb.append("table{border-collapse:collapse;width:100%;}")
        sb.append("th,td{border:1px solid #cbd5e1;padding:5px 7px;text-align:left;vertical-align:top;}")
        sb.append("th{background:#f1f5f9;font-weight:700;font-size:10px;color:#475569;}")
        sb.append("tr:nth-child(even) td{background:#f8fafc;}")
        sb.append("</style></head><body>")
        sb.append("<h2>").append(DocumentPrintHelper.escapeHtml(title))
            .append(" &mdash; ").append(DocumentPrintHelper.escapeHtml(sheet.name)).append("</h2>")
        sb.append("<table><thead><tr><th>#</th>")
        val cols = sheet.maxColumns
        for (c in 0 until cols) {
            sb.append("<th>").append(columnIndexToName(c)).append("</th>")
        }
        sb.append("</tr></thead><tbody>")
        sheet.rows.forEachIndexed { rIdx, row ->
            sb.append("<tr><th>").append(rIdx + 1).append("</th>")
            for (c in 0 until cols) {
                val cellText = row.getOrNull(c)?.value.orEmpty()
                sb.append("<td>").append(DocumentPrintHelper.escapeHtml(cellText)).append("</td>")
            }
            sb.append("</tr>")
        }
        sb.append("</tbody></table></body></html>")
        return sb.toString()
    }

    private fun escapeXml(s: String): String = DocumentPrintHelper.escapeHtml(s)

    private fun localTag(name: String?): String = name?.substringAfter(':') ?: ""

    private fun newPullParser(bytes: ByteArray): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newPullParser().apply {
            setInput(StringReader(String(bytes, Charset.forName("UTF-8"))))
        }
    }
}

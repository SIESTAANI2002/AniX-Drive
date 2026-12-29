package com.animesh.anix.drive.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DriveItemExtensionTest {

    @Test
    fun pdfExtensionMapsToPdfType() {
        val item = DriveItem(id = "pdf-1", name = "contract.pdf", mimeType = "application/octet-stream")
        assertEquals(DriveFileType.PDF, item.fileType)
    }

    @Test
    fun wordExtensionsMapToDocumentOrTextTypes() {
        listOf("report.docx", "macro.docm", "template.dotx", "legacy.doc", "writer.odt", "note.rtf", "dot.dotm", "tpl.dot", "open.ott")
            .forEach { fileName ->
                val item = DriveItem(id = fileName, name = fileName, mimeType = "application/octet-stream")
                assertEquals(fileName, DriveFileType.DOCUMENT, item.fileType)
            }

        listOf("readme.md", "plain.txt").forEach { fileName ->
            val item = DriveItem(id = fileName, name = fileName, mimeType = "application/octet-stream")
            assertEquals(fileName, DriveFileType.CODE, item.fileType)
        }
    }

    @Test
    fun spreadsheetExtensionsMapToSpreadsheetType() {
        listOf("budget.xlsx", "macro.xlsm", "binary.xlsb", "legacy.xls", "calc.ods", "data.csv", "tab.tsv", "tpl.xltx", "tplm.xltm", "old.xlt")
            .forEach { fileName ->
                val item = DriveItem(id = fileName, name = fileName, mimeType = "application/octet-stream")
                assertEquals(fileName, DriveFileType.SPREADSHEET, item.fileType)
            }
    }

    @Test
    fun presentationExtensionsMapToPresentationType() {
        listOf("deck.pptx", "show.ppsx", "template.potx", "legacy.ppt", "show97.pps", "tpl97.pot", "macro.pptm", "impress.odp")
            .forEach { fileName ->
                val item = DriveItem(id = fileName, name = fileName, mimeType = "application/octet-stream")
                assertEquals(fileName, DriveFileType.PRESENTATION, item.fileType)
            }
    }
}

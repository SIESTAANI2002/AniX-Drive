package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfficeCadAndBrandTests {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "office_cad_brand_tests").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @Test
    fun spreadsheetEngine_xlsxRoundTrip_csvAndPrintHtmlWork() {
        val outXlsx = File(tempDir, "budget.xlsx")
        val workbook = SpreadsheetWorkbook(
            sheets = listOf(
                SpreadsheetSheet(
                    name = "Q1 Budget",
                    rows = listOf(
                        listOf(SpreadsheetCell("Item"), SpreadsheetCell("Cost")),
                        listOf(SpreadsheetCell("Server"), SpreadsheetCell("120", "=60*2"))
                    )
                )
            ),
            sourceFormat = "XLSX"
        )
        SpreadsheetEngine.saveToXlsx(workbook, originalFile = null, outFile = outXlsx)

        val reloaded = SpreadsheetEngine.loadFromFile(outXlsx, "xlsx", outXlsx.name)
        assertEquals(1, reloaded.sheets.size)
        assertEquals("Q1 Budget", reloaded.sheets[0].name)
        assertEquals("Item", reloaded.sheets[0].rows[0][0].value)
        assertEquals("Cost", reloaded.sheets[0].rows[0][1].value)
        assertEquals("Server", reloaded.sheets[0].rows[1][0].value)
        assertEquals("120", reloaded.sheets[0].rows[1][1].value)

        val printHtml = SpreadsheetEngine.toPrintHtml("budget.xlsx", reloaded.sheets[0])
        assertTrue(printHtml.contains("<table"))
        assertTrue(printHtml.contains("Server"))
    }

    @Test
    fun wordDocumentEngine_docxRoundTrip_rtfAndPrintHtmlWork() {
        val outDocx = File(tempDir, "spec.docx")
        val doc = WordDocumentData(
            blocks = listOf(
                WordBlock.TextBlock(
                    id = "b1",
                    kind = DocBlockKind.HEADING_1,
                    runs = listOf(DocTextRun("Project Overview", bold = true))
                ),
                WordBlock.TextBlock(
                    id = "b2",
                    kind = DocBlockKind.PARAGRAPH,
                    runs = listOf(DocTextRun("This document supports AniX Doc editing and printing."))
                ),
                WordBlock.TableBlock(
                    id = "t1",
                    rows = listOf(
                        listOf("Module", "Status"),
                        listOf("AniX Excel", "Ready")
                    )
                )
            ),
            sourceFormat = "DOCX"
        )
        WordDocumentEngine.saveToDocx(doc, originalFile = null, outFile = outDocx)

        val reloaded = WordDocumentEngine.loadFromFile(outDocx, "docx", outDocx.name)
        assertTrue(reloaded.blocks.isNotEmpty())
        val firstHeading = reloaded.blocks.first() as WordBlock.TextBlock
        assertEquals("Project Overview", firstHeading.plainText)
        assertTrue(reloaded.blocks.any { it is WordBlock.TableBlock })

        val rtfFile = File(tempDir, "notes.rtf").apply {
            writeText("""{\rtf1\ansi {\b Hello}\par World}""", StandardCharsets.UTF_8)
        }
        val rtfDoc = WordDocumentEngine.loadFromFile(rtfFile, "rtf", rtfFile.name)
        val rtfCombined = rtfDoc.blocks.filterIsInstance<WordBlock.TextBlock>().joinToString(" ") { it.plainText }
        assertTrue(rtfCombined.contains("Hello"))
        assertTrue(rtfCombined.contains("World"))

        val html = WordDocumentEngine.toPrintHtml("spec.docx", reloaded)
        assertTrue(html.contains("Project Overview"))
        assertTrue(html.contains("<table"))
    }

    @Test
    fun cadEngine_parsesDxfEntitiesAndInspectsDwgHeader() {
        val dxfContent = """
            0
            SECTION
            2
            TABLES
            0
            TABLE
            2
            LAYER
            0
            LAYER
            2
            WALLS
            62
            1
            0
            ENDTAB
            0
            ENDSEC
            0
            SECTION
            2
            ENTITIES
            0
            LINE
            8
            WALLS
            10
            0.0
            20
            0.0
            11
            100.0
            21
            0.0
            0
            CIRCLE
            8
            WALLS
            10
            50.0
            20
            50.0
            40
            25.0
            0
            TEXT
            8
            0
            10
            10.0
            20
            20.0
            40
            5.0
            1
            FLOOR_PLAN
            0
            ENDSEC
            0
            EOF
        """.trimIndent()

        val drawing = CadEngine.parseAsciiDxf(dxfContent)
        assertEquals(3, drawing.entities.size)
        assertNotNull(drawing.bounds)
        assertTrue(drawing.layers.any { it.name == "WALLS" })
        assertTrue(drawing.entities.any { it is DxfEntity.TextLabel && it.text == "FLOOR_PLAN" })

        val dwgFile = File(tempDir, "blueprint.dwg")
        val header = "AC1032".toByteArray(StandardCharsets.US_ASCII) + ByteArray(64)
        dwgFile.writeBytes(header)

        val dwgResult = CadEngine.inspectDwg(dwgFile)
        assertEquals("AC1032", dwgResult.versionCode)
        assertTrue(dwgResult.versionLabel.contains("2018"))
    }

    @Test
    fun viewerBrandResolver_assignsDistinctTitlesForExcelDocCodeTextAndCad() {
        assertEquals(
            ViewerBrandCategory.EXCEL,
            ViewerBrandResolver.resolve(DriveFileType.SPREADSHEET, "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        )
        assertEquals(
            ViewerBrandCategory.DOC,
            ViewerBrandResolver.resolve(DriveFileType.DOCUMENT, "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        )
        assertEquals(
            ViewerBrandCategory.CODE,
            ViewerBrandResolver.resolve(DriveFileType.CODE, "py", "text/x-python")
        )
        assertEquals(
            ViewerBrandCategory.CODE,
            ViewerBrandResolver.resolve(DriveFileType.CODE, "kt", "text/x-kotlin")
        )
        assertEquals(
            ViewerBrandCategory.TEXT,
            ViewerBrandResolver.resolve(DriveFileType.CODE, "txt", "text/plain")
        )
        assertEquals(
            ViewerBrandCategory.CAD,
            ViewerBrandResolver.resolve(DriveFileType.CAD, "dxf", "image/vnd.dxf")
        )
        assertEquals(
            ViewerBrandCategory.CODE,
            ViewerBrandResolver.resolve(DriveFileType.CODE, "txt", "text/plain", launchedAliasTitle = "AniX Code")
        )
    }

    @Test
    fun spreadsheetViewerEditor_displaysAtExcelHeaderAndCells() {
        val csvFile = File(tempDir, "sales.csv").apply {
            writeText("Month,Revenue\nJan,4500\n", StandardCharsets.UTF_8)
        }
        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(csvFile),
            displayName = csvFile.name,
            mimeType = "text/csv",
            sizeBytes = csvFile.length(),
            canOverwriteInPlace = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                SpreadsheetViewerEditor(
                    source = source,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.EXCEL,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithText("Revenue", substring = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("AniX Excel", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("excel_print_button").assertIsDisplayed()
        composeRule.onNodeWithText("Revenue", substring = true).assertIsDisplayed()
    }

    @Test
    fun wordDocumentViewerEditor_displaysAtDocHeaderAndContent() {
        val outDocx = File(tempDir, "memo.docx")
        val doc = WordDocumentData(
            blocks = listOf(
                WordBlock.TextBlock(
                    id = "1",
                    kind = DocBlockKind.HEADING_1,
                    runs = listOf(DocTextRun("Quarterly Memo"))
                )
            ),
            sourceFormat = "DOCX"
        )
        WordDocumentEngine.saveToDocx(doc, null, outDocx)

        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(outDocx),
            displayName = outDocx.name,
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            sizeBytes = outDocx.length(),
            canOverwriteInPlace = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                WordDocumentViewerEditor(
                    source = source,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.DOC,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithText("Quarterly Memo", substring = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("AniX Doc", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("doc_print_button").assertIsDisplayed()
    }

    @Test
    fun editableTextCodeViewer_displaysAtCodeForPythonAndAtTextForTxt() {
        val pyFile = File(tempDir, "main.py").apply {
            writeText("def greet(name: str):\n    return f'Hi {name}'\n", StandardCharsets.UTF_8)
        }
        val pySource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(pyFile),
            displayName = pyFile.name,
            mimeType = "text/x-python",
            sizeBytes = pyFile.length(),
            canOverwriteInPlace = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                EditableTextCodeViewer(
                    source = pySource,
                    driveRepository = null,
                    brandSpec = ViewerBrandResolver.resolve(pySource),
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithText("AniX Code", substring = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("AniX Code", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("text_print_button").assertIsDisplayed()
    }

    @Test
    fun cadViewer_displaysAtCadForDxfDrawing() {
        val dxfFile = File(tempDir, "plan.dxf").apply {
            writeText(
                "0\nSECTION\n2\nENTITIES\n0\nLINE\n8\n0\n10\n0\n20\n0\n11\n50\n21\n50\n0\nENDSEC\n0\nEOF\n",
                StandardCharsets.UTF_8
            )
        }
        val dxfSource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(dxfFile),
            displayName = dxfFile.name,
            mimeType = "image/vnd.dxf",
            sizeBytes = dxfFile.length(),
            canOverwriteInPlace = false
        )

        composeRule.setContent {
            MyApplicationTheme {
                CadViewer(
                    source = dxfSource,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.CAD,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("cad_print_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("AniX CAD", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("cad_print_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cad_mode_coord").performClick()
        composeRule.onNodeWithTag("cad_coord_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("cad_mode_measure").performClick()
        composeRule.onNodeWithTag("cad_measure_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("cad_mode_draw_line").performClick()
        composeRule.onNodeWithTag("cad_draw_hud").assertIsDisplayed()
    }

    @Test
    fun cadEngine_parsesLibreDwgJson_exportsDxf_snapsAndMeasures() {
        val sampleJson = """
            {
              "acadVersion": "AC1032",
              "layers": [{"name": "WALLS", "colorIndex": 1}],
              "entities": [
                {"t": "LINE", "l": "WALLS", "c": 1, "s": {"x": 0, "y": 0}, "e": {"x": 3, "y": 4}},
                {"t": "CIRCLE", "l": "0", "pt": {"x": 10, "y": 10}, "r": 5},
                {"t": "ARC", "l": "0", "pt": {"x": 0, "y": 0}, "r": 2, "sa": 0, "ea": 90},
                {"t": "POLYLINE", "l": "WALLS", "cl": true, "p": [{"x":0,"y":0},{"x":10,"y":0},{"x":10,"y":10}]},
                {"t": "TEXT", "l": "0", "pt": {"x": 5, "y": 5}, "h": 2.5, "txt": "ROOM_A"}
              ]
            }
        """.trimIndent()

        val drawing = CadEngine.parseLibreDwgJson(sampleJson)
        assertEquals(5, drawing.entities.size)
        assertTrue(drawing.sourceFormat.contains("DWG"))
        assertTrue(drawing.layers.any { it.name == "WALLS" })

        val edited = CadEngine.appendLine(
            drawing = drawing,
            start = CadPoint(3.0, 4.0),
            end = CadPoint(10.0, 4.0),
            layerName = "USER_LINES"
        )
        assertEquals(6, edited.entities.size)
        assertTrue(edited.layers.any { it.name == "USER_LINES" })

        val dxfOut = CadEngine.exportToDxf(edited)
        val reparsed = CadEngine.parseAsciiDxf(dxfOut)
        assertTrue(reparsed.entities.size >= 5)

        val snapVertices = CadEngine.collectSnapVertices(edited.entities)
        val snap = CadEngine.findNearestSnapPoint(
            worldPoint = CadPoint(3.05, 3.95),
            snapVertices = snapVertices,
            maxWorldRadius = 0.5
        )
        assertTrue(snap.snappedToVertex)
        assertEquals(3.0, snap.point.x, 0.01)
        assertEquals(4.0, snap.point.y, 0.01)

        val measure = CadEngine.measureDistance(CadPoint(0.0, 0.0), CadPoint(3.0, 4.0))
        assertEquals(5.0, measure.distance, 0.001)
        assertEquals(3.0, measure.deltaX, 0.001)
        assertEquals(4.0, measure.deltaY, 0.001)
    }

    @Test
    fun offlineAssetWebViewHelper_servesLocalMimeTypesAndBlocksExternalUrls() {
        assertEquals("application/wasm", OfflineAssetWebViewHelper.mimeTypeForAsset("cad/libredwg-web.wasm"))
        assertEquals("application/javascript", OfflineAssetWebViewHelper.mimeTypeForAsset("office/xspreadsheet.js"))
        assertEquals("text/css", OfflineAssetWebViewHelper.mimeTypeForAsset("office/quill.snow.css"))
        assertEquals("image/svg+xml", OfflineAssetWebViewHelper.mimeTypeForAsset("office/icon.svg"))

        val blocked = OfflineAssetWebViewHelper.interceptAssetUri(context, Uri.parse("https://evil.example.com/payload.js"))
        assertNotNull(blocked)
        assertEquals(403, blocked!!.statusCode)

        val localExcel = OfflineAssetWebViewHelper.interceptAssetUri(context, Uri.parse(OfflineAssetWebViewHelper.EXCEL_HOST_URL))
        assertNotNull(localExcel)
        assertEquals(200, localExcel!!.statusCode)
        localExcel.data?.close()

        val localDoc = OfflineAssetWebViewHelper.interceptAssetUri(context, Uri.parse(OfflineAssetWebViewHelper.DOC_HOST_URL))
        assertNotNull(localDoc)
        assertEquals(200, localDoc!!.statusCode)
        localDoc.data?.close()
    }

    @Test
    fun officeViewers_displayZoomControlsForPinchAndStepZoom() {
        val csvFile = File(tempDir, "zoom_test.csv").apply {
            writeText("A,B\n1,2\n", StandardCharsets.UTF_8)
        }
        val csvSource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(csvFile),
            displayName = csvFile.name,
            mimeType = "text/csv",
            sizeBytes = csvFile.length(),
            canOverwriteInPlace = false
        )
        composeRule.setContent {
            MyApplicationTheme {
                SpreadsheetViewerEditor(
                    source = csvSource,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.EXCEL,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("excel_zoom_in_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("excel_zoom_in_button").performClick()
        composeRule.onNodeWithText("120%").assertIsDisplayed()
        composeRule.onNodeWithTag("excel_zoom_fit_button").performClick()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
    }

    @Test
    fun spreadsheetViewerEditor_selectsWholeColumnAndWholeRowOnHeaderTap() {
        val csvFile = File(tempDir, "coords.csv").apply {
            writeText("Chainage,X,Y\n77500,468793.9,2682163.5\n", StandardCharsets.UTF_8)
        }
        val csvSource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(csvFile),
            displayName = csvFile.name,
            mimeType = "text/csv",
            sizeBytes = csvFile.length(),
            canOverwriteInPlace = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                SpreadsheetViewerEditor(
                    source = csvSource,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.EXCEL,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("excel_col_header_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("excel_col_header_1").performClick()
        composeRule.onNodeWithText("Col B", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("excel_row_header_1").performClick()
        composeRule.onNodeWithText("Row 2", substring = true).assertIsDisplayed()
    }

    @Test
    fun evaluateSimpleFormula_computesSumAverageAndBinaryMath() {
        val sheet = SpreadsheetSheet(
            name = "Calc",
            rows = listOf(
                listOf(SpreadsheetCell("10"), SpreadsheetCell("25")),
                listOf(SpreadsheetCell("20"), SpreadsheetCell("5"))
            )
        )
        assertEquals("30", evaluateSimpleFormula("SUM(A1:A2)", sheet))
        assertEquals("15", evaluateSimpleFormula("AVERAGE(B1:B2)", sheet))
        assertEquals("50", evaluateSimpleFormula("B1*2", sheet))
        assertEquals("#DIV/0!", evaluateSimpleFormula("A1/0", sheet))
    }

    @Test
    fun offlineAssetWebViewHelper_streamsRegisteredLocalFileAndUnregistersCleanly() {
        val dwgFile = File(tempDir, "sample.dwg").apply {
            writeBytes("AC1032".toByteArray(StandardCharsets.US_ASCII) + ByteArray(32))
        }
        val localUrl = OfflineAssetWebViewHelper.registerLocalFile(dwgFile)
        val resp = OfflineAssetWebViewHelper.interceptAssetUri(context, Uri.parse(localUrl))
        assertNotNull(resp)
        assertEquals(200, resp!!.statusCode)
        val bytes = resp.data?.readBytes()
        assertEquals(dwgFile.length().toInt(), bytes?.size ?: -1)

        OfflineAssetWebViewHelper.unregisterLocalFile(localUrl)
        val gone = OfflineAssetWebViewHelper.interceptAssetUri(context, Uri.parse(localUrl))
        assertNotNull(gone)
        assertEquals(404, gone!!.statusCode)
    }

    @Test
    fun wordDocumentViewerEditor_supportsZoomEditModeAndBoldToggle() {
        val outDocx = File(tempDir, "pure_doc.docx")
        val doc = WordDocumentData(
            blocks = listOf(
                WordBlock.TextBlock(
                    id = "1",
                    kind = DocBlockKind.PARAGRAPH,
                    runs = listOf(DocTextRun("Editable Paragraph"))
                )
            ),
            sourceFormat = "DOCX"
        )
        WordDocumentEngine.saveToDocx(doc, null, outDocx)

        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(outDocx),
            displayName = outDocx.name,
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            sizeBytes = outDocx.length(),
            canOverwriteInPlace = true
        )

        composeRule.setContent {
            MyApplicationTheme {
                WordDocumentViewerEditor(
                    source = source,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.DOC,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("doc_zoom_in_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("doc_zoom_in_button").performClick()
        composeRule.onNodeWithText("120%").assertIsDisplayed()
        composeRule.onNodeWithTag("doc_zoom_fit_button").performClick()
        composeRule.onNodeWithText("100%").assertIsDisplayed()

        composeRule.onNodeWithTag("doc_edit_toggle").performClick()
        composeRule.onNodeWithTag("doc_block_field_0").assertIsDisplayed()
        composeRule.onNodeWithTag("doc_bold_chip_0").assertIsDisplayed()
    }

    @Test
    fun cadViewer_dwgLoadingShowsExternalOpenFallbackButton() {
        val dwgFile = File(tempDir, "highway.dwg").apply {
            writeBytes("AC1032".toByteArray(StandardCharsets.US_ASCII) + ByteArray(128))
        }
        val dwgSource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(dwgFile),
            displayName = dwgFile.name,
            mimeType = "application/acad",
            sizeBytes = dwgFile.length(),
            canOverwriteInPlace = false
        )

        composeRule.setContent {
            MyApplicationTheme {
                CadViewer(
                    source = dwgSource,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.CAD,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("cad_loading_open_external_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("cad_loading_open_external_button").assertIsDisplayed()
    }

    @Test
    fun docxionRouting_handlesOfficeAndGoogleWorkspaceWhilePreservingFallbacks() {
        listOf("doc", "docx", "xls", "xlsx", "ppt", "pptx").forEach { ext ->
            val src = ViewerDocumentSource.LocalSource(
                uri = Uri.fromFile(File(tempDir, "sample.$ext")),
                displayName = "sample.$ext",
                mimeType = "",
                sizeBytes = 100L,
                canOverwriteInPlace = false
            )
            assertTrue("Expected Docxion support for .$ext", isDocxionSupportedOfficeFile(src))
        }

        listOf("csv", "tsv", "ods", "xlsm", "odt", "rtf", "odp").forEach { ext ->
            val src = ViewerDocumentSource.LocalSource(
                uri = Uri.fromFile(File(tempDir, "sample.$ext")),
                displayName = "sample.$ext",
                mimeType = "",
                sizeBytes = 100L,
                canOverwriteInPlace = false
            )
            assertTrue("Expected fallback editor/launcher for .$ext", !isDocxionSupportedOfficeFile(src))
        }

        val googleSheetItem = com.animesh.anix.drive.domain.model.DriveItem(
            id = "gsheet1",
            name = "Project Budget",
            mimeType = "application/vnd.google-apps.spreadsheet"
        )
        assertTrue(isDocxionSupportedOfficeFile(ViewerDocumentSource.DriveSource(googleSheetItem)))
    }

    @Test
    fun sikkatuCadPort_aci256Palette_drawShapesAndMultiModeMeasureWork() {
        assertEquals(256, CadEngine.ACI_RGB.size)
        assertEquals(0xFFFF0000.toInt(), CadEngine.aciToArgb(1))
        assertEquals(0xFF00FFFF.toInt(), CadEngine.aciToArgb(4))
        // White on light paper flips to dark ink for legibility
        assertEquals(0xFF0F172A.toInt(), CadEngine.adaptColorForBackground(0xFFFFFFFF.toInt(), isDarkBg = false))

        // Measure Polyline, Closed Area (4x3 rectangle = 12 area, 14 perimeter), and 90-degree Angle
        val polyPts = listOf(CadPoint(0.0, 0.0), CadPoint(4.0, 0.0), CadPoint(4.0, 3.0))
        val polyRes = CadEngine.measurePolylineLength(polyPts, closed = false)
        assertEquals(7.0, polyRes.totalLength, 0.001)

        val rectPts = listOf(
            CadPoint(0.0, 0.0),
            CadPoint(4.0, 0.0),
            CadPoint(4.0, 3.0),
            CadPoint(0.0, 3.0)
        )
        val areaRes = CadEngine.measurePolygonArea(rectPts)
        assertEquals(12.0, areaRes.area, 0.001)
        assertEquals(14.0, areaRes.perimeter, 0.001)
        assertEquals(2.0, areaRes.centroid.x, 0.001)
        assertEquals(1.5, areaRes.centroid.y, 0.001)

        val angle = CadEngine.measureAngleDeg(CadPoint(4.0, 0.0), CadPoint(0.0, 0.0), CadPoint(0.0, 3.0))
        assertEquals(90.0, angle, 0.001)

        // DrawTool Primitives -> DxfEntity -> DXF export/import round-trip
        val baseDrawing = CadEngine.parseAsciiDxf("0\nSECTION\n2\nENTITIES\n0\nENDSEC\n0\nEOF\n")
        val rectEntity = CadDrawSession(kind = CadDrawToolKind.RECT, aciIndex = 1)
            .withAddedPoint(CadPoint(0.0, 0.0))
            .withAddedPoint(CadPoint(10.0, 5.0))
            .buildEntity()
        assertNotNull(rectEntity)

        val circleEntity = CadDrawSession(kind = CadDrawToolKind.CIRCLE, aciIndex = 3)
            .withAddedPoint(CadPoint(5.0, 5.0))
            .withAddedPoint(CadPoint(8.0, 5.0))
            .buildEntity()
        assertTrue(circleEntity is DxfEntity.Circle && circleEntity.radius == 3.0)

        val arcEntity = CadDrawSession(kind = CadDrawToolKind.ARC, aciIndex = 5)
            .withAddedPoint(CadPoint(0.0, 0.0))
            .withAddedPoint(CadPoint(5.0, 0.0))
            .withAddedPoint(CadPoint(0.0, 5.0))
            .buildEntity()
        assertTrue(arcEntity is DxfEntity.Arc)

        val textEntity = CadDrawSession(kind = CadDrawToolKind.TEXT, textValue = "AXIS A", aciIndex = 2)
            .withAddedPoint(CadPoint(2.0, 2.0))
            .buildEntity()
        assertTrue(textEntity is DxfEntity.TextLabel && textEntity.text == "AXIS A")

        var updated = baseDrawing
        listOfNotNull(rectEntity, circleEntity, arcEntity, textEntity).forEach { ent ->
            updated = CadEngine.appendEntity(updated, ent)
        }
        assertEquals(4, updated.entities.size)
        val exported = CadEngine.exportToDxf(updated)
        val parsedBack = CadEngine.parseAsciiDxf(exported)
        assertEquals(4, parsedBack.entities.size)
    }

    @Test
    fun cadViewer_displaysSikkatuMeasureModesAndDrawShapeSelectors() {
        val dxfFile = File(tempDir, "sikkatu_ui.dxf").apply {
            writeText(
                "0\nSECTION\n2\nENTITIES\n0\nLINE\n8\n0\n10\n0\n20\n0\n11\n100\n21\n100\n0\nENDSEC\n0\nEOF\n",
                StandardCharsets.UTF_8
            )
        }
        val dxfSource = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(dxfFile),
            displayName = dxfFile.name,
            mimeType = "image/vnd.dxf",
            sizeBytes = dxfFile.length(),
            canOverwriteInPlace = false
        )

        composeRule.setContent {
            MyApplicationTheme {
                CadViewer(
                    source = dxfSource,
                    driveRepository = null,
                    brandSpec = ViewerBrandCategory.CAD,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("cad_dxf_canvas").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("cad_mode_measure").performClick()
        composeRule.onNodeWithTag("cad_measure_mode_polyline").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cad_measure_mode_area").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cad_measure_mode_angle").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("cad_mode_draw_line").performClick()
        composeRule.onNodeWithTag("cad_draw_color_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("cad_draw_tool_rect").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cad_draw_tool_circle").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cad_draw_tool_arc").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cad_draw_tool_text").performScrollTo().assertIsDisplayed()

        // Verify Coordinates strip exposes Arrow Callout, A-/A+ text scaling, and color swatches
        composeRule.onNodeWithTag("cad_mode_coord").performClick()
        composeRule.onNodeWithTag("cad_coord_callout_toggle").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cad_coord_text_smaller").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cad_coord_text_larger").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cad_coord_color_Sky").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cadDrawSession_formatsLiveDimensionsToThreeDecimals() {
        val session = CadDrawSession(
            kind = CadDrawToolKind.LINE,
            points = listOf(CadPoint(0.0, 0.0), CadPoint(12.3456, 0.0))
        )
        val live = session.liveLabel(cursor = null)
        assertNotNull(live)
        assertTrue(live!!.contains("12.346"))
        assertTrue(live.contains("0.000°"))
    }

    @Test
    fun spreadsheetFormulaParser_highlightsMultipleCellReferencesFromIfFormula() {
        val formula = "=IF(\$G\$1=\"SUBGRADE TOP\",\$D5-0.52,IF(\$G\$1=\"GSB TOP\",\$D5-0.32,\"\"))"
        val refs = parseFormulaReferences(formula = formula, currentSheetName = "Sheet1")
        val labels = refs.map { it.label }
        assertTrue(labels.contains("\$G\$1"))
        assertTrue(labels.contains("\$D5"))
        assertEquals(2, refs.size)
        assertEquals(0, refs[0].span.row0.toInt())
        assertEquals(6, refs[0].span.col0.toInt())
        assertEquals(4, refs[1].span.row0.toInt())
        assertEquals(3, refs[1].span.col0.toInt())
    }

    @Test
    fun sheetValidationBadge_clampsInsideVisibleViewportWhenMergedCellExtendsOffscreen() {
        // Simulates G1:O1 merged header extending from x=120..2200 while viewport width is 1080
        val badge = computeClampedValidationBadgeRect(
            cellLeft = 120f,
            cellTop = 80f,
            cellRight = 2200f,
            cellBottom = 148f,
            visLeftBound = 96f,
            visRightBound = 1056f,
            visTopBound = 64f,
            visBottomBound = 1920f,
            badgeSizePx = 44f,
            marginPx = 6f
        )
        assertNotNull(badge)
        assertTrue(badge!!.left >= 96f)
        assertTrue(badge.right <= 1056f)
        assertEquals(1056f - 6f, badge.right, 0.01f)
    }

    @Test
    fun cadEngine_expandsDxfBlocksAndResistsZeroOriginOutliers() {
        val dxfContent = """
            0
            SECTION
            2
            BLOCKS
            0
            BLOCK
            2
            PILLAR
            10
            0.0
            20
            0.0
            0
            LINE
            8
            STRUCT
            10
            0.0
            20
            0.0
            11
            10.0
            21
            0.0
            0
            LINE
            8
            STRUCT
            10
            10.0
            20
            0.0
            11
            10.0
            21
            10.0
            0
            ENDBLK
            0
            ENDSEC
            0
            SECTION
            2
            ENTITIES
            0
            POINT
            8
            ORIGIN_OUTLIER
            10
            0.0
            20
            0.0
            0
            INSERT
            2
            PILLAR
            10
            468700.0
            20
            2682100.0
            41
            1.0
            42
            1.0
            0
            INSERT
            2
            PILLAR
            10
            468720.0
            20
            2682120.0
            41
            1.0
            42
            1.0
            0
            INSERT
            2
            PILLAR
            10
            468740.0
            20
            2682140.0
            41
            1.0
            42
            1.0
            0
            INSERT
            2
            PILLAR
            10
            468760.0
            20
            2682160.0
            41
            1.0
            42
            1.0
            0
            ENDSEC
            0
            EOF
        """.trimIndent()

        val drawing = CadEngine.parseAsciiDxf(dxfContent)
        assertTrue(drawing.entities.count { it is DxfEntity.Line } >= 8)
        val bounds = drawing.bounds
        assertNotNull(bounds)
        assertTrue("Expected outlier-resistant cluster bounds near UTM X, got ${bounds!!.minX}", bounds.minX > 400_000.0)
        assertTrue("Expected outlier-resistant cluster bounds near UTM Y, got ${bounds.minY}", bounds.minY > 2_000_000.0)
    }

    @Test
    fun cadCanvas_supportsUltraHighZoomAndTypedOsnapTargets() {
        assertEquals(5000f, SikkatuCadCanvasView.MAX_ZOOM, 0.01f)

        val entities = listOf(
            DxfEntity.Line(layer = "0", colorArgb = 0xFFFFFFFF.toInt(), start = CadPoint(0.0, 0.0), end = CadPoint(10.0, 0.0)),
            DxfEntity.Line(layer = "0", colorArgb = 0xFFFFFFFF.toInt(), start = CadPoint(5.0, -5.0), end = CadPoint(5.0, 5.0)),
            DxfEntity.Polyline(
                layer = "0",
                colorArgb = 0xFFFFFFFF.toInt(),
                points = listOf(CadPoint(20.0, 0.0), CadPoint(30.0, 0.0), CadPoint(30.0, 10.0)),
                closed = false
            ),
            DxfEntity.Circle(layer = "0", colorArgb = 0xFFFFFFFF.toInt(), center = CadPoint(50.0, 50.0), radius = 4.0)
        )
        val targets = CadEngine.collectSnapTargets(entities)
        assertTrue(targets.any { it.kind == CadSnapKind.ENDPOINT })
        assertTrue(targets.any { it.kind == CadSnapKind.MIDPOINT })
        assertTrue(targets.any { it.kind == CadSnapKind.CORNER })
        assertTrue(targets.any { it.kind == CadSnapKind.CENTER })

        // Midpoint / Intersection around (5, 0)
        val midSnap = CadEngine.findNearestSnapTarget(
            worldPoint = CadPoint(5.02, 0.02),
            snapTargets = targets,
            maxWorldRadius = 0.5,
            entities = entities
        )
        assertTrue(midSnap.snappedToVertex)
        assertTrue(midSnap.snapKind == CadSnapKind.MIDPOINT || midSnap.snapKind == CadSnapKind.INTERSECTION)

        // Corner at (30, 0)
        val cornerSnap = CadEngine.findNearestSnapTarget(
            worldPoint = CadPoint(30.05, 0.05),
            snapTargets = targets,
            maxWorldRadius = 0.5,
            entities = entities
        )
        assertTrue(cornerSnap.snappedToVertex)
        assertEquals(CadSnapKind.CORNER, cornerSnap.snapKind)

        // Center at (50, 50)
        val centerSnap = CadEngine.findNearestSnapTarget(
            worldPoint = CadPoint(50.05, 49.95),
            snapTargets = targets,
            maxWorldRadius = 0.5,
            entities = entities
        )
        assertTrue(centerSnap.snappedToVertex)
        assertEquals(CadSnapKind.CENTER, centerSnap.snapKind)
    }

    @Test
    fun viewerBrandResolver_returnsAnixTitles() {
        assertEquals("AniX Excel", ViewerBrandResolver.resolve(DriveFileType.SPREADSHEET, "xlsx", "").brandTitle)
        assertEquals("AniX Doc", ViewerBrandResolver.resolve(DriveFileType.DOCUMENT, "docx", "").brandTitle)
        assertEquals("AniX PDF", ViewerBrandResolver.resolve(DriveFileType.PDF, "pdf", "").brandTitle)
        assertEquals("AniX CAD", ViewerBrandResolver.resolve(DriveFileType.CAD, "dwg", "").brandTitle)
        assertEquals("AniX Slides", ViewerBrandResolver.resolve(DriveFileType.PRESENTATION, "pptx", "").brandTitle)
    }
}



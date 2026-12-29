package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.DriveFileGridItem
import com.animesh.anix.drive.ui.components.DriveFileListItem
import com.animesh.anix.drive.ui.explorer.DriveTab
import com.animesh.anix.drive.ui.explorer.LastOpenedMarkerStore
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.ui.theme.ThemeAppearanceMode
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnifiedFileViewerEditorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ThemeManager.init(context)
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.SYSTEM)
        ThemeManager.setAmoledBlack(false)
        tempDir = File(context.cacheDir, "viewer_unit_tests").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        ThemeManager.setThemeMode(AppThemeMode.COBALT_MERIDIAN)
        ThemeManager.setAppearanceMode(ThemeAppearanceMode.SYSTEM)
        ThemeManager.setAmoledBlack(false)
    }

    private fun createSamplePngFile(name: String = "photo.png", width: Int = 120, height: Int = 80): File {
        val file = File(tempDir, name)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.rgb(40, 120, 210))
        val paint = Paint().apply { color = AndroidColor.YELLOW }
        canvas.drawCircle(width / 2f, height / 2f, 20f, paint)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    private fun createSamplePdfFile(name: String = "document.pdf", pageCount: Int = 2): File {
        val file = File(tempDir, name)
        val objects = mutableListOf<String>()
        val pageIds = (0 until pageCount).map { 3 + it * 2 }
        val kids = pageIds.joinToString(" ") { "$it 0 R" }
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kids] /Count $pageCount >>\nendobj\n")
        for (i in 0 until pageCount) {
            val pageObjId = 3 + i * 2
            val contentObjId = pageObjId + 1
            val stream = "BT /F1 18 Tf 40 720 Td (DriveCloner Page ${i + 1}) Tj ET"
            objects.add(
                "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] " +
                    "/Contents $contentObjId 0 R /Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> >> >>\nendobj\n"
            )
            objects.add(
                "$contentObjId 0 obj\n<< /Length ${stream.length} >>\nstream\n$stream\nendstream\nendobj\n"
            )
        }
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        for (obj in objects) {
            offsets.add(sb.toString().toByteArray(Charsets.US_ASCII).size)
            sb.append(obj)
        }
        val xrefOffset = sb.toString().toByteArray(Charsets.US_ASCII).size
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        for (i in 1 until offsets.size) {
            sb.append(String.format("%010d 00000 n \n", offsets[i]))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        file.writeBytes(sb.toString().toByteArray(Charsets.US_ASCII))
        return file
    }

    @Test
    fun driveItemResolvesShortcutsAndExtraExtensionsProperly() {
        val notebookShortcut = DriveItem(
            id = "shortcut-1",
            name = "AT Drive 2.ipynb",
            mimeType = "application/vnd.google-apps.shortcut",
            shortcutTargetId = "target-123",
            shortcutTargetMimeType = "application/x-ipynb+json"
        )
        assertEquals(DriveFileType.CODE, notebookShortcut.fileType)
        assertEquals("target-123", notebookShortcut.targetOrSelfId)

        val xmlFile = DriveItem(id = "xml-1", name = "AndroidManifest.xml", mimeType = "application/xml")
        assertEquals(DriveFileType.CODE, xmlFile.fileType)

        val excelFile = DriveItem(
            id = "xls-1",
            name = "budget.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
        assertEquals(DriveFileType.SPREADSHEET, excelFile.fileType)

        val wordFile = DriveItem(
            id = "doc-1",
            name = "notes.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
        assertEquals(DriveFileType.DOCUMENT, wordFile.fileType)
    }

    @Test
    fun resolveFromIntentClassifiesLocalFilesForOfflineViewing() {
        val xmlFile = File(tempDir, "config.xml").apply { writeText("<root><item>1</item></root>") }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.fromFile(xmlFile), "application/xml")
        }
        val source = ViewerDocumentSource.resolveFromIntent(context, intent)
        assertNotNull(source)
        assertEquals("config.xml", source!!.displayName)
        assertEquals(DriveFileType.CODE, source.fileType)
        assertTrue(source.canOverwriteInPlace)

        val pdfFile = createSamplePdfFile()
        val pdfSource = ViewerDocumentSource.resolveFromIntent(
            context,
            Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(pdfFile), "application/pdf")
        )
        assertNotNull(pdfSource)
        assertEquals(DriveFileType.PDF, pdfSource!!.fileType)
    }

    @Test
    fun imageEditorEngineExportsCroppedFilteredAndMarkedUpImage() = runBlocking {
        val pngFile = createSamplePngFile("input.png", 120, 80)
        val decoded = ImageEditorEngine.decodeBoundedBitmap(pngFile).getOrThrow()
        val snapshot = ImageEditSnapshot(
            cropRect = NormalizedCropRect(left = 0f, top = 0f, right = 0.5f, bottom = 1f),
            rotation90 = 90,
            adjustments = ImageAdjustments(brightness = 0.25f, contrast = 0.2f),
            filterPreset = ImageFilterPreset.VIVID,
            markups = listOf(
                ImageMarkupItem.Stroke(
                    id = 1L,
                    points = listOf(Offset(0.1f, 0.1f), Offset(0.9f, 0.9f)),
                    colorArgb = AndroidColor.RED,
                    widthFraction = 0.02f,
                    isHighlighter = false
                ),
                ImageMarkupItem.TextOverlay(
                    id = 2L,
                    x = 0.2f,
                    y = 0.5f,
                    text = "Edited",
                    colorArgb = AndroidColor.WHITE
                )
            )
        )
        val outputFile = File(tempDir, "exported.png")
        val exported = ImageEditorEngine.exportEditedImage(
            sourceBitmap = decoded,
            snapshot = snapshot,
            outputFile = outputFile,
            isPng = true
        )
        assertTrue(exported.isSuccess)
        assertTrue(outputFile.exists() && outputFile.length() > 0L)
        decoded.recycle()
    }

    @Test
    fun imageEditorEngineAppliesProGradingCurveHslWheelsAndCinematicFilter() = runBlocking {
        val pngFile = createSamplePngFile("pro_grade_in.png", 100, 80)
        val decoded = ImageEditorEngine.decodeBoundedBitmap(pngFile).getOrThrow()
        val proSnapshot = ImageEditSnapshot(
            adjustments = ImageAdjustments(
                denoise = 0.45f,
                vintage = 0.35f,
                clarity = 0.4f,
                grain = 0.25f
            ),
            toneCurve = ToneCurveState(rgb = listOf(0.05f, 0.20f, 0.55f, 0.84f, 0.96f)),
            hsl = HslState(
                mapOf(
                    HslColorBand.BLUE to HslBandAdjustment(hue = 15f, saturation = 0.35f, luminance = -0.1f)
                )
            ),
            colorWheels = ColorWheelsState(
                shadows = ColorWheelVector(dx = -0.4f, dy = 0.2f, luma = -0.1f),
                highlights = ColorWheelVector(dx = 0.5f, dy = 0.3f, luma = 0.15f),
                temperature = 0.25f,
                vibrance = 0.35f
            ),
            filterPreset = ImageFilterPreset.TEAL_ORANGE,
            filterIntensity = 0.85f
        )
        assertTrue(ImageEditorEngine.needsPixelGradingPass(proSnapshot))
        val previewProxy = ImageEditorEngine.createGradingPreviewProxy(decoded, maxDimension = 80)
        val gradedPreview = ImageEditorEngine.renderGradedPreviewBitmap(previewProxy, proSnapshot)
        assertTrue(gradedPreview.getPixel(5, 5) != previewProxy.getPixel(5, 5))

        val outFile = File(tempDir, "pro_grade_out.png")
        val exportResult = ImageEditorEngine.exportEditedImage(decoded, proSnapshot, outFile, isPng = true)
        assertTrue(exportResult.isSuccess)
        assertTrue(outFile.exists() && outFile.length() > 0L)
        decoded.recycle()
    }

    private fun createInMemoryPdfSession(pageCount: Int = 2): PdfRenderSession {
        val backend = object : PdfRenderBackend {
            override val pageDimensions: List<PdfPageDimension> = List(pageCount) {
                PdfPageDimension(widthPt = 612, heightPt = 792)
            }

            override fun renderRawPage(pageIndex: Int, targetBitmap: Bitmap, forPrint: Boolean) {
                val canvas = Canvas(targetBitmap)
                canvas.drawColor(AndroidColor.WHITE)
                val p = Paint().apply { color = AndroidColor.DKGRAY; textSize = 24f }
                canvas.drawText("Page ${pageIndex + 1}", 20f, 40f, p)
            }

            override fun close() = Unit
        }
        return PdfRenderSession.openWithBackend(backend)
    }

    @Test
    fun pdfRenderSessionRendersWithRotationAndCachesPages() = runBlocking {
        val session = createInMemoryPdfSession(pageCount = 2)
        assertEquals(2, session.pageCount)

        val page0 = session.renderPage(pageIndex = 0, targetWidthPx = 400, rotationDegrees = 0)
        assertNotNull(page0)
        assertEquals(400, page0!!.width)

        val rotatedPage1 = session.renderPage(pageIndex = 1, targetWidthPx = 400, rotationDegrees = 90)
        assertNotNull(rotatedPage1)
        assertTrue(rotatedPage1!!.width > rotatedPage1.height)
        session.close()
    }

    @Test
    fun imageViewerOpensGooglePhotosEditorWithColorTabAndGradingControls() {
        val pngFile = createSamplePngFile("offline_photo.png")
        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(pngFile),
            displayName = "offline_photo.png",
            mimeType = "image/png",
            sizeBytes = pngFile.length(),
            canOverwriteInPlace = true
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DriveStyleImageViewerAndEditor(
                    source = source,
                    driveRepository = null,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithTag("image_edit_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("image_edit_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("image_editor_studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_editor_tab_crop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_editor_tab_adjust").assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_editor_tab_color").assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_editor_tab_filters").assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_editor_tab_markup").assertIsDisplayed()

        // Verify Adjust sub-tabs: Detail & Vintage + Tone Curve
        composeTestRule.onNodeWithTag("adjust_subtab_detail").performClick()
        composeTestRule.onNodeWithTag("slider_denoise").assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_vintage").assertIsDisplayed()
        composeTestRule.onNodeWithTag("adjust_subtab_curve").performClick()
        composeTestRule.onNodeWithTag("tone_curve_canvas").assertIsDisplayed()

        // Verify Color tab: HSL + Color Wheels
        composeTestRule.onNodeWithTag("image_editor_tab_color").performClick()
        composeTestRule.onNodeWithTag("color_grading_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hsl_band_red").assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_subtab_wheels").performClick()
        composeTestRule.onNodeWithTag("color_wheel_shadows").assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_wheel_midtones").assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_wheel_highlights").assertIsDisplayed()

        // Verify Save dialog for local file
        composeTestRule.onNodeWithTag("image_editor_save_button").performClick()
        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithTag("save_option_overwrite_local").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("save_option_overwrite_local").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_option_save_as").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_option_save_downloads").assertIsDisplayed()
    }

    @Test
    fun saveDialogShowsThreeDriveOptionsForDriveSource() {
        val editedTmp = createSamplePngFile("edited_tmp.png")
        val driveSource = ViewerDocumentSource.DriveSource(
            DriveItem(
                id = "img-drive-1",
                name = "diagram.png",
                mimeType = "image/png",
                size = editedTmp.length()
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                UnifiedSaveCoordinatorDialog(
                    payload = PendingSavePayload(
                        editedFile = editedTmp,
                        suggestedFileName = "diagram.png",
                        mimeType = "image/png"
                    ),
                    source = driveSource,
                    driveRepository = null,
                    onDismiss = {},
                    onSaved = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("save_option_update_drive").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_option_local_copy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_option_both").assertIsDisplayed()
    }

    @Test
    fun textXmlViewerSupportsEditingAndSavingOffline() {
        val xmlFile = File(tempDir, "strings.xml").apply {
            writeText("<resources><string name=\"app\">DriveCloner</string></resources>")
        }
        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(xmlFile),
            displayName = "strings.xml",
            mimeType = "application/xml",
            sizeBytes = xmlFile.length(),
            canOverwriteInPlace = true
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                EditableTextCodeViewer(
                    source = source,
                    driveRepository = null,
                    onDismiss = {},
                    onOpenExternal = {}
                )
            }
        }

        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithTag("text_edit_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("text_edit_button").performClick()
        composeTestRule.onNodeWithTag("text_editor_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("text_editor_field")
            .performTextReplacement("<resources><string name=\"app\">Updated</string></resources>")

        composeTestRule.onNodeWithTag("text_save_button").performClick()
        composeTestRule.onNodeWithTag("save_option_overwrite_local").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_option_save_as").assertIsDisplayed()
    }

    @Test
    fun pdfViewerSyncsWithAppThemeAndSupportsHorizontalPagerGridAndSeparatedEditActions() {
        val pdfFile = createSamplePdfFile("manual.pdf", pageCount = 3)
        val source = ViewerDocumentSource.LocalSource(
            uri = Uri.fromFile(pdfFile),
            displayName = "manual.pdf",
            mimeType = "application/pdf",
            sizeBytes = pdfFile.length(),
            canOverwriteInPlace = true
        )

        ThemeManager.setAppearanceMode(ThemeAppearanceMode.LIGHT)

        composeTestRule.setContent {
            MyApplicationTheme {
                ProPdfViewerAndEditor(
                    source = source,
                    driveRepository = null,
                    onDismiss = {},
                    onOpenExternal = {},
                    sessionOpener = { Result.success(createInMemoryPdfSession(pageCount = 3)) }
                )
            }
        }

        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithTag("pdf_edit_fab").fetchSemanticsNodes().isNotEmpty()
        }

        // Theme sync: light mode -> pdf_theme_light; dark mode -> pdf_theme_dark
        composeTestRule.onNodeWithTag("pdf_theme_light").assertExists()
        composeTestRule.runOnUiThread { ThemeManager.setAppearanceMode(ThemeAppearanceMode.DARK) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pdf_theme_dark").assertExists()

        // Continuous mode -> toggle to Horizontal Swipe Pager
        composeTestRule.onNodeWithTag("pdf_continuous_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_print_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_zoom_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_layout_toggle").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_horizontal_pager").assertIsDisplayed()

        // Grid thumbnails sheet opens and allows page jump
        composeTestRule.onNodeWithTag("pdf_grid_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_page_grid_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_grid_tile_1").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Enter Edit mode -> verify separated quick actions + edit zoom pill + drawing tools
        composeTestRule.onNodeWithTag("pdf_edit_fab").performClick()
        composeTestRule.onNodeWithTag("pdf_annotation_toolbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_editor_quick_actions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_action_undo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_action_redo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_action_rotate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_action_delete").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_edit_zoom_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_edit_zoom_in").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("pdf_tool_pen").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tool_highlighter").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_tool_text").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun lastOpenedMarkerStorePersistsPerFolderAcrossSessionsAndRendersMarkerBadge() {
        val storeA = LastOpenedMarkerStore(context).apply { clearAll() }
        storeA.recordLastOpened(
            accountId = "acc-1",
            tab = DriveTab.MY_DRIVE,
            folderId = "root",
            itemId = "folder-design"
        )
        storeA.recordLastOpened(
            accountId = "acc-1",
            tab = DriveTab.MY_DRIVE,
            folderId = "folder-design",
            itemId = "file-blueprint"
        )
        storeA.recordLastOpened(
            accountId = "acc-1",
            tab = DriveTab.SHARED_DRIVES,
            folderId = "root",
            itemId = "sd-team"
        )

        // Fresh store simulates app restart reading from SharedPreferences
        val storeB = LastOpenedMarkerStore(context)
        assertEquals("folder-design", storeB.getLastOpenedItemId("acc-1", DriveTab.MY_DRIVE, "root"))
        assertEquals("file-blueprint", storeB.getLastOpenedItemId("acc-1", DriveTab.MY_DRIVE, "folder-design"))
        assertEquals("sd-team", storeB.getLastOpenedItemId("acc-1", DriveTab.SHARED_DRIVES, "root"))
        assertNull(storeB.getLastOpenedItemId("acc-2", DriveTab.MY_DRIVE, "root"))

        val markedItem = DriveItem(id = "file-blueprint", name = "Blueprint.pdf", mimeType = "application/pdf", size = 1024L)
        composeTestRule.setContent {
            MyApplicationTheme {
                DriveFileListItem(
                    item = markedItem,
                    onClick = {},
                    onCloneClick = {},
                    onRenameClick = {},
                    onTrashClick = {},
                    isLastOpened = true
                )
            }
        }
        composeTestRule.onNodeWithTag("last_opened_mark_file-blueprint").assertIsDisplayed()
        storeB.clearAll()
    }

    @Test
    fun officeLauncherDisplaysGoogleSheetsAndGoogleDocsTargets() {
        val xlsxSource = ViewerDocumentSource.DriveSource(
            DriveItem(
                id = "sheet-1",
                name = "Report.xlsx",
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                size = 24_000L
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                OfficeDocumentLauncherView(
                    source = xlsxSource,
                    driveRepository = null,
                    autoLaunchOnStart = false
                )
            }
        }

        composeTestRule.onNodeWithTag("office_launcher_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report.xlsx").assertIsDisplayed()
        composeTestRule.onNodeWithTag("office_primary_open_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("office_chooser_button").assertIsDisplayed()
    }

    @Test
    fun manifestRegistersFileViewerActivityForOfflineMimeTypes() {
        val pm = context.packageManager
        val pdfIntent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://authority/doc.pdf"), "application/pdf")
        val pdfResolved = pm.queryIntentActivities(pdfIntent, 0)
        assertTrue(pdfResolved.any { it.activityInfo.targetActivity?.endsWith("FileViewerActivity") == true || it.activityInfo.name.endsWith("FileViewerActivity") })
        assertTrue(pdfResolved.any { it.activityInfo.name.endsWith("AnixPdfViewerAlias") })

        val xmlIntent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://authority/data.xml"), "application/xml")
        val xmlResolved = pm.queryIntentActivities(xmlIntent, 0)
        assertTrue(xmlResolved.any { it.activityInfo.targetActivity?.endsWith("FileViewerActivity") == true || it.activityInfo.name.endsWith("FileViewerActivity") })
        assertTrue(xmlResolved.any { it.activityInfo.name.endsWith("AnixCodeViewerAlias") })

        val xlsxIntent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://authority/sheet.xlsx"), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        val xlsxResolved = pm.queryIntentActivities(xlsxIntent, 0)
        assertTrue(xlsxResolved.any { it.activityInfo.name.endsWith("AnixExcelViewerAlias") })

        val docxIntent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://authority/doc.docx"), "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        val docxResolved = pm.queryIntentActivities(docxIntent, 0)
        assertTrue(docxResolved.any { it.activityInfo.name.endsWith("AnixDocViewerAlias") })
    }
}

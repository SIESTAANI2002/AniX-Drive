package com.animesh.anix.drive.data.download

import com.animesh.anix.drive.data.remote.DriveApiService
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class DriveWorkspaceExportAndErrorTest {

    @Test
    fun googleDocsExportsToDocxAndUsesExportEndpoint() {
        val doc = DriveItem(
            id = "doc-1",
            name = "Quarterly Report",
            mimeType = DriveWorkspaceExport.MIME_GOOGLE_DOC,
            canDownload = true
        )

        val resolved = DriveWorkspaceExport.resolve(doc)
        val url = DriveWorkspaceExport.buildDownloadUrl(resolved.driveFileId, resolved.method)

        assertTrue(resolved.isExport)
        assertEquals("Quarterly Report.docx", resolved.outputFileName)
        assertEquals(DriveWorkspaceExport.EXPORT_MIME_DOCX, resolved.outputMimeType)
        assertEquals(
            "https://www.googleapis.com/drive/v3/files/doc-1/export?mimeType=application%2Fvnd.openxmlformats-officedocument.wordprocessingml.document",
            url
        )
    }

    @Test
    fun googleSheetsSlidesAndDrawingsExportToExpectedFormatsAndExtensions() {
        val sheet = DriveItem(id = "s1", name = "Budget 2026", mimeType = DriveWorkspaceExport.MIME_GOOGLE_SHEET)
        val slide = DriveItem(id = "p1", name = "Roadmap", mimeType = DriveWorkspaceExport.MIME_GOOGLE_SLIDE)
        val drawing = DriveItem(id = "d1", name = "Architecture", mimeType = DriveWorkspaceExport.MIME_GOOGLE_DRAWING)

        val resolvedSheet = DriveWorkspaceExport.resolve(sheet)
        val resolvedSlide = DriveWorkspaceExport.resolve(slide)
        val resolvedDrawing = DriveWorkspaceExport.resolve(drawing)

        assertEquals("Budget 2026.xlsx", resolvedSheet.outputFileName)
        assertEquals(DriveWorkspaceExport.EXPORT_MIME_XLSX, resolvedSheet.outputMimeType)

        assertEquals("Roadmap.pptx", resolvedSlide.outputFileName)
        assertEquals(DriveWorkspaceExport.EXPORT_MIME_PPTX, resolvedSlide.outputMimeType)

        assertEquals("Architecture.pdf", resolvedDrawing.outputFileName)
        assertEquals(DriveWorkspaceExport.EXPORT_MIME_PDF, resolvedDrawing.outputMimeType)
    }

    @Test
    fun exportDoesNotDuplicateExistingExtension() {
        val doc = DriveItem(
            id = "doc-ext",
            name = "Notes.DOCX",
            mimeType = DriveWorkspaceExport.MIME_GOOGLE_DOC
        )

        val resolved = DriveWorkspaceExport.resolve(doc)
        assertEquals("Notes.DOCX", resolved.outputFileName)
    }

    @Test
    fun shortcutToGoogleSheetResolvesTargetIdAndExportsXlsx() {
        val shortcut = DriveItem(
            id = "shortcut-1",
            name = "Shared Tracker",
            mimeType = DriveWorkspaceExport.MIME_SHORTCUT,
            shortcutTargetId = "target-sheet-9",
            shortcutTargetMimeType = DriveWorkspaceExport.MIME_GOOGLE_SHEET,
            canDownload = true
        )

        val resolved = DriveWorkspaceExport.resolve(shortcut)

        assertEquals("target-sheet-9", resolved.driveFileId)
        assertEquals("Shared Tracker.xlsx", resolved.outputFileName)
        assertTrue(resolved.isExport)
    }

    @Test
    fun regularBinaryFileUsesMediaEndpointAndPreservesName() {
        val video = DriveItem(
            id = "vid-42",
            name = "demo.mp4",
            mimeType = "video/mp4",
            size = 1024L,
            canDownload = true
        )

        val resolved = DriveWorkspaceExport.resolve(video)
        val url = DriveWorkspaceExport.buildDownloadUrl(resolved.driveFileId, resolved.method)

        assertFalse(resolved.isExport)
        assertEquals("demo.mp4", resolved.outputFileName)
        assertEquals(DriveDownloadMethod.Media, resolved.method)
        assertEquals("https://www.googleapis.com/drive/v3/files/vid-42?alt=media&supportsAllDrives=true", url)
    }

    @Test(expected = UnsupportedWorkspaceExportException::class)
    fun unsupportedGoogleWorkspaceTypeThrowsClearException() {
        val form = DriveItem(
            id = "form-1",
            name = "Feedback Form",
            mimeType = "application/vnd.google-apps.form"
        )
        DriveWorkspaceExport.resolve(form)
    }

    @Test
    fun driveApiServiceExportAndMediaEndpointsRouteCorrectlyAndFormatApiErrors() = runTest {
        val capturedUrls = mutableListOf<String>()
        val fakeInterceptor = Interceptor { chain ->
            val request = chain.request()
            capturedUrls.add(request.url.toString())
            if (request.url.encodedPath.endsWith("/export") && request.url.encodedPath.contains("fail-doc")) {
                val errorJson = """
                    {
                      "error": {
                        "code": 403,
                        "message": "Export only supports Docs Editors files.",
                        "errors": [
                          {
                            "domain": "global",
                            "reason": "exportSizeLimitExceeded",
                            "message": "This file is too large to be exported."
                          }
                        ],
                        "status": "PERMISSION_DENIED"
                      }
                    }
                """.trimIndent()
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(403)
                    .message("Forbidden")
                    .body(errorJson.toResponseBody("application/json".toMediaType()))
                    .build()
            } else {
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok-bytes".toResponseBody("application/octet-stream".toMediaType()))
                    .build()
            }
        }
        val service = Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(OkHttpClient.Builder().addInterceptor(fakeInterceptor).build())
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(DriveApiService::class.java)

        val exportRes = service.exportFile("Bearer tok", "doc-9", DriveWorkspaceExport.EXPORT_MIME_DOCX)
        assertTrue(exportRes.isSuccessful)

        val mediaRes = service.downloadFile("Bearer tok", "bin-9")
        assertTrue(mediaRes.isSuccessful)

        val failedRes = service.exportFile("Bearer tok", "fail-doc", DriveWorkspaceExport.EXPORT_MIME_DOCX)
        assertFalse(failedRes.isSuccessful)
        val formattedError = DriveApiErrorParser.formatHttpError(
            failedRes.code(),
            failedRes.message(),
            failedRes.errorBody()?.string()
        )
        assertTrue(formattedError.contains("HTTP 403"))
        assertTrue(formattedError.contains("exportSizeLimitExceeded"))
        assertTrue(formattedError.contains("This file is too large to be exported."))

        assertTrue(capturedUrls[0].contains("/drive/v3/files/doc-9/export?mimeType="))
        assertTrue(capturedUrls[1].contains("/drive/v3/files/bin-9?alt=media&supportsAllDrives=true"))
    }

    @Test
    fun errorParserExtractsDriveApiReasonAndMessageFromJson() {
        val json = """
            {
              "error": {
                "code": 403,
                "message": "Export only supports Docs Editors files.",
                "errors": [
                  {
                    "domain": "global",
                    "reason": "exportSizeLimitExceeded",
                    "message": "This file is too large to be exported."
                  }
                ],
                "status": "PERMISSION_DENIED"
              }
            }
        """.trimIndent()

        val formatted = DriveApiErrorParser.formatHttpError(403, "Forbidden", json)

        assertTrue(formatted.contains("HTTP 403"))
        assertTrue(formatted.contains("exportSizeLimitExceeded"))
        assertTrue(formatted.contains("This file is too large to be exported."))
    }

    @Test
    fun errorParserFallsBackToPlainTextOrStatus() {
        val rawFormatted = DriveApiErrorParser.formatHttpError(404, "Not Found", "File not found: abc")
        assertTrue(rawFormatted.contains("HTTP 404"))
        assertTrue(rawFormatted.contains("File not found: abc"))

        val emptyFormatted = DriveApiErrorParser.formatHttpError(503, "Service Unavailable", "")
        assertEquals("Google Drive download failed (HTTP 503 Service Unavailable).", emptyFormatted)
    }
}

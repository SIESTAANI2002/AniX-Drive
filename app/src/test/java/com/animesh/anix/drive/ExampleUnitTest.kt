package com.animesh.anix.drive

import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.canDownloadAsSelection
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testDriveItemMimeClassification() {
    val folder = DriveItem(id = "1", name = "Documents", mimeType = "application/vnd.google-apps.folder")
    assertTrue(folder.isFolder)
    assertEquals(DriveFileType.FOLDER, folder.fileType)
    assertEquals("", folder.formattedSize)

    val pdf = DriveItem(id = "2", name = "report.pdf", mimeType = "application/pdf", size = 1048576)
    assertFalse(pdf.isFolder)
    assertEquals(DriveFileType.PDF, pdf.fileType)
    assertEquals("1 MB", pdf.formattedSize)

    val image = DriveItem(id = "3", name = "photo.jpg", mimeType = "image/jpeg", size = 2048)
    assertEquals(DriveFileType.IMAGE, image.fileType)
    assertEquals("2 KB", image.formattedSize)
  }

  @Test
  fun textAndMarkupExtensionsOpenInTheBuiltInViewer() {
    listOf("notes.txt", "config.toml", "layout.xml", "schema.json", "drawing.svg").forEachIndexed { index, name ->
      val item = DriveItem(
        id = "text-$index",
        name = name,
        mimeType = "application/octet-stream"
      )
      assertEquals(name, DriveFileType.CODE, item.fileType)
    }
  }

  @Test
  fun compressedAndCadFilesClassifyProperly() {
    val archive = DriveItem(id = "archive", name = "backup.7z", mimeType = "application/octet-stream")
    val cad = DriveItem(id = "cad", name = "model.dwg", mimeType = "image/vnd.dwg")

    assertEquals(DriveFileType.ARCHIVE, archive.fileType)
    assertEquals(DriveFileType.CAD, cad.fileType)
  }

  @Test
  fun bulkDownloadRequiresOnlyPermittedFiles() {
    val downloadable = DriveItem(
      id = "downloadable",
      name = "report.pdf",
      mimeType = "application/pdf",
      canDownload = true
    )
    val forbidden = downloadable.copy(id = "forbidden", canDownload = false)
    val folder = DriveItem(
      id = "folder",
      name = "Folder",
      mimeType = "application/vnd.google-apps.folder",
      canDownload = true
    )

    assertTrue(listOf(downloadable).canDownloadAsSelection())
    assertFalse(listOf(downloadable, forbidden).canDownloadAsSelection())
    assertFalse(listOf(downloadable, folder).canDownloadAsSelection())
    assertFalse(emptyList<DriveItem>().canDownloadAsSelection())
  }

  @Test
  fun testDriveAccountQuotaCalculation() {
    val account = DriveAccount(
      id = "user@gmail.com",
      email = "user@gmail.com",
      displayName = "User",
      photoUrl = null,
      isActive = true,
      totalQuotaBytes = 15L * 1024 * 1024 * 1024,
      usedQuotaBytes = 7500L * 1024 * 1024
    )
    val percentage = account.usedPercentage
    assertTrue(percentage in 0.48f..0.52f)
    assertTrue(account.formattedQuota.contains("GB of"))
  }
}

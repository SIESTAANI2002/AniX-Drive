package com.animesh.anix.drive.ui

import android.content.pm.ActivityInfo
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTask
import com.animesh.anix.drive.ui.downloads.DownloadsTab
import com.animesh.anix.drive.ui.downloads.resolveInitialDownloadsTab
import com.animesh.anix.drive.ui.viewer.VideoPresentationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class VideoPresentationStateTest {

    @Test
    fun mainActivityManifestDeclaresRotationConfigChanges() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).first { it.exists() }
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifestFile)
        val activities = doc.getElementsByTagName("activity")
        var mainActivityConfigChanges = ""
        for (i in 0 until activities.length) {
            val node = activities.item(i)
            val name = node.attributes.getNamedItem("android:name")?.nodeValue
            if (name == ".MainActivity") {
                mainActivityConfigChanges =
                    node.attributes.getNamedItem("android:configChanges")?.nodeValue.orEmpty()
            }
        }
        assertTrue(mainActivityConfigChanges.contains("orientation"))
        assertTrue(mainActivityConfigChanges.contains("screenSize"))
        assertTrue(mainActivityConfigChanges.contains("screenLayout"))
        assertTrue(mainActivityConfigChanges.contains("smallestScreenSize"))
    }

    @Test
    fun startsInInitialOrientationAndSupportsSensorRotation() {
        val initial = VideoPresentationState(
            initialHostOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        )

        assertFalse(initial.isLandscapeLockActive)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, initial.resolveRequestedOrientation())
    }

    @Test
    fun rotateButtonTogglesLandscapeAndBackToPortrait() {
        val initial = VideoPresentationState(
            initialHostOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        )

        val landscape = initial.toggleRotate(isCurrentlyLandscape = false)
        assertTrue(landscape.isLandscapeLockActive)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            landscape.resolveRequestedOrientation()
        )

        val portrait = landscape.toggleRotate(isCurrentlyLandscape = true)
        assertFalse(portrait.isLandscapeLockActive)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT,
            portrait.resolveRequestedOrientation()
        )
    }

    @Test
    fun exitLandscapeReturnsToPortraitOrientation() {
        val landscape = VideoPresentationState(
            initialHostOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        ).toggleRotate(isCurrentlyLandscape = false)

        assertTrue(landscape.isLandscapeLockActive)
        val exited = landscape.exitLandscape()
        assertFalse(exited.isLandscapeLockActive)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT,
            exited.resolveRequestedOrientation()
        )
    }

    @Test
    fun resolveInitialDownloadsTabSelectsDownloadingWhenActivePausedOrRetryableExists() {
        assertEquals(DownloadsTab.FINISHED, resolveInitialDownloadsTab(emptyList()))
        assertEquals(
            DownloadsTab.FINISHED,
            resolveInitialDownloadsTab(listOf(sampleTask("1", DownloadStatus.COMPLETED)))
        )
        assertEquals(
            DownloadsTab.DOWNLOADING,
            resolveInitialDownloadsTab(listOf(sampleTask("2", DownloadStatus.DOWNLOADING)))
        )
        assertEquals(
            DownloadsTab.DOWNLOADING,
            resolveInitialDownloadsTab(listOf(sampleTask("3", DownloadStatus.PAUSED)))
        )
        assertEquals(
            DownloadsTab.DOWNLOADING,
            resolveInitialDownloadsTab(
                listOf(
                    sampleTask("1", DownloadStatus.COMPLETED),
                    sampleTask("4", DownloadStatus.FAILED)
                )
            )
        )
    }

    private fun sampleTask(id: String, status: DownloadStatus) = DownloadTask(
        id = id,
        driveFileId = "drive-$id",
        accountId = "user@gmail.com",
        fileName = "file-$id.mp4",
        mimeType = "video/mp4",
        filePath = "/tmp/file-$id.mp4",
        totalBytes = 100L,
        downloadedBytes = 0L,
        speedBps = 0L,
        etaSeconds = 0L,
        status = status,
        errorMessage = null,
        createdAt = 0L,
        updatedAt = 0L
    )
}

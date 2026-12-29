package com.animesh.anix.drive.ui.player

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPlaybackErrorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun makePlaybackException(
        message: String?,
        cause: Throwable? = null,
        errorCode: Int = PlaybackException.ERROR_CODE_UNSPECIFIED
    ): PlaybackException {
        return PlaybackException(message, cause, errorCode)
    }

    private fun makeHttpException(responseCode: Int, body: String): HttpDataSource.InvalidResponseCodeException {
        val dataSpec = DataSpec.Builder().setUri(Uri.parse("https://www.googleapis.com/drive/v3/files/abc?alt=media")).build()
        return HttpDataSource.InvalidResponseCodeException(
            responseCode,
            "HTTP $responseCode",
            IOException("HTTP $responseCode"),
            emptyMap(),
            dataSpec,
            body.toByteArray(Charsets.UTF_8)
        )
    }

    @Test
    fun classify_tenBitH264MkvExceedsCapabilities_returnsFriendlyCodecInfoWithTags() {
        val raw = "MediaCodecVideoRenderer error, index=0, format=Format(1, Presented By AnimeToki, video/x-matroska, video/avc, avc1.6E0032, -1, en, [1280, 720, -1.0, null], [-1, -1]), format_supported=NO_EXCEEDS_CAPABILITIES"
        val error = makePlaybackException(
            message = raw,
            errorCode = PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
        )

        assertTrue(VideoPlaybackErrorClassifier.isDecoderError(error))
        val info = VideoPlaybackErrorClassifier.classify(error)

        assertEquals(VideoPlaybackErrorCategory.CODEC_UNSUPPORTED, info.category)
        assertEquals("10-bit video not supported", info.title)
        assertFalse(info.message.contains("Format("))
        assertFalse(info.message.contains("MediaCodec"))
        assertEquals(listOf("MKV", "720p", "H.264 10-bit"), info.formatTags)
    }

    @Test
    fun classify_http403WithDownloadQuotaExceeded_returnsQuotaError() {
        val body = """{"error":{"code":403,"errors":[{"reason":"downloadQuotaExceeded","message":"The download quota for this file has been exceeded."}]}}"""
        val error = makePlaybackException(
            message = "Source error",
            cause = makeHttpException(403, body),
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        )

        assertFalse(VideoPlaybackErrorClassifier.isDecoderError(error))
        val info = VideoPlaybackErrorClassifier.classify(error)

        assertEquals(VideoPlaybackErrorCategory.DRIVE_QUOTA_EXCEEDED, info.category)
        assertEquals("Google Drive download limit reached", info.title)
    }

    @Test
    fun classify_http403Plain_returnsAccessDenied() {
        val body = """{"error":{"code":403,"message":"Insufficient Permission"}}"""
        val error = makePlaybackException(
            message = "Source error",
            cause = makeHttpException(403, body),
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        )

        val info = VideoPlaybackErrorClassifier.classify(error)
        assertEquals(VideoPlaybackErrorCategory.ACCESS_DENIED, info.category)
    }

    @Test
    fun classify_http429_401_404_andNetworkErrors() {
        val e429 = makePlaybackException("err", makeHttpException(429, "rate limit"), PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        assertEquals(VideoPlaybackErrorCategory.RATE_LIMITED, VideoPlaybackErrorClassifier.classify(e429).category)

        val e401 = makePlaybackException("err", makeHttpException(401, "unauthorized"), PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        assertEquals(VideoPlaybackErrorCategory.AUTH_EXPIRED, VideoPlaybackErrorClassifier.classify(e401).category)

        val e404 = makePlaybackException("err", makeHttpException(404, "not found"), PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        assertEquals(VideoPlaybackErrorCategory.FILE_NOT_FOUND, VideoPlaybackErrorClassifier.classify(e404).category)

        val eNet = makePlaybackException("network", UnknownHostException("Unable to resolve host"), PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        assertEquals(VideoPlaybackErrorCategory.NETWORK_ERROR, VideoPlaybackErrorClassifier.classify(eNet).category)
    }

    @Test
    fun classify_unknownError_neverLeaksRawFormatDump() {
        val rawDump = "Format(1, title, video/mp4, avc1.4D401F) index=0 SomeWeirdException"
        val info = VideoPlaybackErrorClassifier.classify(error = null, fallbackMessage = rawDump)

        assertEquals(VideoPlaybackErrorCategory.UNKNOWN, info.category)
        assertFalse(info.message.contains("Format("))
        assertFalse(info.message.contains("index="))
        assertFalse(info.message.contains("Exception"))
    }

    @Test
    fun videoErrorCard_displaysDetailsFormatChipsAndExternalOpenAction() {
        var openExternalClicks = 0
        val errorInfo = VideoPlaybackErrorInfo(
            category = VideoPlaybackErrorCategory.CODEC_UNSUPPORTED,
            title = "10-bit video not supported",
            message = "This video uses a 10-bit H.264 profile that your device's built-in decoders cannot play.",
            formatTags = listOf("MKV", "720p", "H.264 10-bit")
        )

        composeRule.setContent {
            MyApplicationTheme {
                VideoErrorCard(
                    errorInfo = errorInfo,
                    showExternalOpenButton = true,
                    onOpenExternal = { openExternalClicks++ }
                )
            }
        }

        composeRule.onNodeWithTag("video_error_card").assertIsDisplayed()
        composeRule.onNodeWithTag("video_error_title").assertIsDisplayed()
        composeRule.onNodeWithTag("video_error_message").assertIsDisplayed()
        composeRule.onNodeWithText("MKV").assertIsDisplayed()
        composeRule.onNodeWithText("720p").assertIsDisplayed()
        composeRule.onNodeWithText("H.264 10-bit").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_open_external_player").assertIsDisplayed().performClick()
        assertEquals(1, openExternalClicks)
    }

    @Test
    fun videoErrorCard_hidesExternalOpenButtonWhenDisabled() {
        val errorInfo = VideoPlaybackErrorInfo(
            category = VideoPlaybackErrorCategory.DRIVE_QUOTA_EXCEEDED,
            title = "Google Drive download limit reached",
            message = "Too many people have viewed or downloaded this file recently. Please try again later."
        )

        composeRule.setContent {
            MyApplicationTheme {
                VideoErrorCard(
                    errorInfo = errorInfo,
                    showExternalOpenButton = false,
                    onOpenExternal = {}
                )
            }
        }

        composeRule.onNodeWithTag("video_error_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_open_external_player").assertDoesNotExist()
    }

    @Test
    fun fallbackPolicy_escalatesHardwareToSoftwareToFfmpegForCodecErrorsOnly() {
        val tenBitError = makePlaybackException(
            message = "MediaCodecVideoRenderer error, format=Format(1, video/x-matroska, video/avc, avc1.6E0032), format_supported=NO_EXCEEDS_CAPABILITIES",
            errorCode = PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
        )
        val containerError = makePlaybackException(
            message = "UnrecognizedInputFormatException",
            errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
        )
        val quotaError = makePlaybackException(
            message = "Source error",
            cause = makeHttpException(403, """{"error":{"errors":[{"reason":"downloadQuotaExceeded"}]}}"""),
            errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        )
        val networkError = makePlaybackException(
            message = "offline",
            cause = UnknownHostException("Unable to resolve host"),
            errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        )

        assertTrue(VideoFallbackPolicy.shouldFallbackToSoftware(VideoDecoderMode.HARDWARE, false, tenBitError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToSoftware(VideoDecoderMode.SOFTWARE, true, tenBitError))
        assertTrue(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.SOFTWARE, false, tenBitError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.FFMPEG, false, tenBitError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.SOFTWARE, true, tenBitError))
        assertTrue(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.HARDWARE, false, containerError))

        // Non-codec errors must skip fallback and show friendly VideoErrorCard right away
        assertFalse(VideoFallbackPolicy.shouldFallbackToSoftware(VideoDecoderMode.HARDWARE, false, quotaError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.SOFTWARE, false, quotaError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToSoftware(VideoDecoderMode.HARDWARE, false, networkError))
        assertFalse(VideoFallbackPolicy.shouldFallbackToFfmpeg(VideoDecoderMode.SOFTWARE, false, networkError))
    }

    @Test
    fun decoderModeCyclesThroughHwSwAndFfmpeg() {
        assertEquals(VideoDecoderMode.SOFTWARE, VideoDecoderMode.HARDWARE.toggled())
        assertEquals(VideoDecoderMode.FFMPEG, VideoDecoderMode.SOFTWARE.toggled())
        assertEquals(VideoDecoderMode.HARDWARE, VideoDecoderMode.FFMPEG.toggled())
        assertEquals("FF", VideoDecoderMode.FFMPEG.label)
    }
}

package com.animesh.anix.drive.ui.player

import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

enum class VideoPlaybackErrorCategory {
    CODEC_UNSUPPORTED,
    DRIVE_QUOTA_EXCEEDED,
    RATE_LIMITED,
    ACCESS_DENIED,
    AUTH_EXPIRED,
    FILE_NOT_FOUND,
    NETWORK_ERROR,
    UNSUPPORTED_FORMAT,
    UNKNOWN
}

data class VideoPlaybackErrorInfo(
    val category: VideoPlaybackErrorCategory,
    val title: String,
    val message: String,
    val formatTags: List<String> = emptyList()
)

object VideoPlaybackErrorClassifier {

    private val resolutionRegex = Regex("""\[(\d{3,4}),\s*(\d{3,4})""")
    private val avcProfileRegex = Regex("""avc1\.([0-9a-fA-F]{2})[0-9a-fA-F]{4}""")

    fun isDecoderError(error: PlaybackException): Boolean {
        val code = error.errorCode
        if (code == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
            code == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
            code == PlaybackException.ERROR_CODE_DECODING_FAILED ||
            code == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
            code == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
        ) {
            return true
        }
        val combined = buildCombinedErrorText(error, null)
        return combined.contains("mediacodecvideorenderer") ||
            combined.contains("no_exceeds_capabilities") ||
            combined.contains("decoderinitializationexception") ||
            combined.contains("mediacodecdecoderexception") ||
            combined.contains("format_supported=no")
    }

    fun isContainerOrFormatError(error: PlaybackException): Boolean {
        val code = error.errorCode
        if (code == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
            code == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            code == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ||
            code == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
            code == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
            code == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
        ) {
            return true
        }
        val combined = buildCombinedErrorText(error, null)
        return combined.contains("unrecognizedinputformatexception") ||
            combined.contains("unsupported") ||
            combined.contains("mkv") && combined.contains("error")
    }

    fun classify(
        error: PlaybackException?,
        fallbackMessage: String? = null
    ): VideoPlaybackErrorInfo {
        val causes = collectCauses(error)
        val httpError = causes.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()
        val httpBody = httpError?.responseBody?.let { bytes ->
            runCatching { String(bytes, Charsets.UTF_8) }.getOrNull()
        }.orEmpty()
        val combinedLower = buildCombinedErrorText(error, fallbackMessage, httpBody)
        val rawForTags = listOfNotNull(
            error?.message,
            error?.localizedMessage,
            causes.mapNotNull { it.message }.joinToString(" "),
            fallbackMessage
        ).joinToString(" ")

        // 1. HTTP status + Drive error body inspection (distinguishes quota vs permission!)
        if (httpError != null) {
            when (httpError.responseCode) {
                403 -> {
                    return if (looksLikeQuotaExceeded(combinedLower)) {
                        quotaExceededInfo()
                    } else if (looksLikeRateLimit(combinedLower)) {
                        rateLimitedInfo()
                    } else {
                        accessDeniedInfo()
                    }
                }
                429 -> return rateLimitedInfo()
                401 -> return authExpiredInfo()
                404 -> return fileNotFoundInfo()
                in 500..599 -> return VideoPlaybackErrorInfo(
                    category = VideoPlaybackErrorCategory.NETWORK_ERROR,
                    title = "Drive server error",
                    message = "Google Drive had a temporary problem serving this video (${httpError.responseCode}). Please try again shortly."
                )
            }
        }

        // 2. Drive quota / rate limit / auth / access / missing from text messages
        if (looksLikeQuotaExceeded(combinedLower)) return quotaExceededInfo()
        if (looksLikeRateLimit(combinedLower)) return rateLimitedInfo()
        if (combinedLower.contains("unauthorized") ||
            combinedLower.contains("invalid_grant") ||
            combinedLower.contains("token expired") ||
            combinedLower.contains("not authenticated") ||
            combinedLower.contains("no authenticated account") ||
            combinedLower.contains("http 401")
        ) {
            return authExpiredInfo()
        }
        if (combinedLower.contains("access denied") ||
            combinedLower.contains("forbidden") ||
            combinedLower.contains("insufficient permissions") ||
            combinedLower.contains("permission denied") ||
            combinedLower.contains("http 403")
        ) {
            return accessDeniedInfo()
        }
        if (combinedLower.contains("file not found") ||
            combinedLower.contains("notfound") ||
            combinedLower.contains("http 404")
        ) {
            return fileNotFoundInfo()
        }

        // 3. Hardware/software video decoder limits (e.g., 10-bit H.264 High 10 MKV)
        val isDecoderFailure = (error != null && isDecoderError(error)) ||
            combinedLower.contains("no_exceeds_capabilities") ||
            combinedLower.contains("mediacodecvideorenderer") ||
            combinedLower.contains("decoderinitializationexception") ||
            combinedLower.contains("format_supported=no")
        if (isDecoderFailure) {
            val tags = extractFormatTags(rawForTags)
            val is10BitH264 = tags.any { it.contains("10-bit", ignoreCase = true) }
            return if (is10BitH264) {
                VideoPlaybackErrorInfo(
                    category = VideoPlaybackErrorCategory.CODEC_UNSUPPORTED,
                    title = "10-bit video not supported",
                    message = "This video uses a 10-bit H.264 profile that your device's built-in decoders cannot play. Open it in an external player such as VLC or MPV.",
                    formatTags = tags
                )
            } else {
                VideoPlaybackErrorInfo(
                    category = VideoPlaybackErrorCategory.CODEC_UNSUPPORTED,
                    title = "Video codec not supported",
                    message = "Your device could not decode this video format even after trying software decoding. Try opening it in an external player.",
                    formatTags = tags
                )
            }
        }

        // 4. Unsupported container / corrupted file
        val errCode = error?.errorCode
        if (errCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
            errCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            errCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
            errCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ||
            combinedLower.contains("unrecognizedinputformatexception") ||
            combinedLower.contains("malformed")
        ) {
            return VideoPlaybackErrorInfo(
                category = VideoPlaybackErrorCategory.UNSUPPORTED_FORMAT,
                title = "Format not supported",
                message = "This video file format is unsupported or appears damaged. Try opening it in an external player.",
                formatTags = extractFormatTags(rawForTags)
            )
        }

        // 5. Network / offline / timeout errors
        val hasNetworkCause = causes.any {
            it is UnknownHostException ||
                it is SocketTimeoutException ||
                it is ConnectException ||
                it is SSLException ||
                it is InterruptedIOException
        }
        if (hasNetworkCause ||
            errCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            errCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            combinedLower.contains("failed to connect") ||
            combinedLower.contains("network is unreachable") ||
            combinedLower.contains("unable to resolve host") ||
            combinedLower.contains("timeout") ||
            combinedLower.contains("offline")
        ) {
            return VideoPlaybackErrorInfo(
                category = VideoPlaybackErrorCategory.NETWORK_ERROR,
                title = "Connection lost",
                message = "Check your internet connection and try playing this video again."
            )
        }

        // 6. Clean generic fallback (never dumps raw ExoPlayer Format strings or stack traces)
        val cleanFallback = fallbackMessage
            ?.takeIf { msg ->
                msg.isNotBlank() &&
                    !msg.contains("Format(", ignoreCase = true) &&
                    !msg.contains("MediaCodec", ignoreCase = true) &&
                    !msg.contains("Exception", ignoreCase = true) &&
                    !msg.contains("index=", ignoreCase = true) &&
                    msg.length <= 140
            }

        return VideoPlaybackErrorInfo(
            category = VideoPlaybackErrorCategory.UNKNOWN,
            title = "Unable to play video",
            message = cleanFallback ?: "Something went wrong while playing this video. Try opening it in an external player."
        )
    }

    internal fun extractFormatTags(rawText: String): List<String> {
        val lower = rawText.lowercase(Locale.ROOT)
        val tags = mutableListOf<String>()

        when {
            lower.contains("x-matroska") || lower.contains("mkv") -> tags.add("MKV")
            lower.contains("video/mp4") || lower.contains("mp4") -> tags.add("MP4")
            lower.contains("webm") -> tags.add("WEBM")
            lower.contains("x-msvideo") || lower.contains(".avi") -> tags.add("AVI")
            lower.contains("quicktime") -> tags.add("MOV")
        }

        resolutionRegex.find(rawText)?.let { match ->
            val height = match.groupValues[2].toIntOrNull()
            if (height != null && height > 0) {
                val resLabel = when {
                    height >= 2100 -> "4K"
                    height >= 1400 -> "1440p"
                    height >= 1000 -> "1080p"
                    height >= 700 -> "720p"
                    height >= 460 -> "480p"
                    else -> "${height}p"
                }
                tags.add(resLabel)
            }
        }

        val avcMatch = avcProfileRegex.find(rawText)
        val avcProfileHex = avcMatch?.groupValues?.get(1)?.uppercase(Locale.ROOT)
        when {
            avcProfileHex == "6E" -> tags.add("H.264 10-bit")
            avcProfileHex == "7A" -> tags.add("H.264 High 4:2:2")
            avcProfileHex == "F4" -> tags.add("H.264 High 4:4:4")
            lower.contains("hvc1") || lower.contains("hev1") || lower.contains("video/hevc") -> tags.add("HEVC / H.265")
            lower.contains("av01") -> tags.add("AV1")
            lower.contains("vp09") || lower.contains("vp9") -> tags.add("VP9")
            lower.contains("avc1") || lower.contains("video/avc") -> tags.add("H.264")
        }

        return tags.distinct().take(4)
    }

    private fun looksLikeQuotaExceeded(lower: String): Boolean {
        return lower.contains("downloadquotaexceeded") ||
            lower.contains("download quota") ||
            lower.contains("quota exceeded") ||
            lower.contains("exceeded the quota") ||
            lower.contains("too many users have viewed or downloaded")
    }

    private fun looksLikeRateLimit(lower: String): Boolean {
        return lower.contains("ratelimitexceeded") ||
            lower.contains("userratelimitexceeded") ||
            lower.contains("rate limit") ||
            lower.contains("too many requests") ||
            lower.contains("http 429")
    }

    private fun quotaExceededInfo() = VideoPlaybackErrorInfo(
        category = VideoPlaybackErrorCategory.DRIVE_QUOTA_EXCEEDED,
        title = "Google Drive download limit reached",
        message = "Too many people have viewed or downloaded this file recently. Please try again later."
    )

    private fun rateLimitedInfo() = VideoPlaybackErrorInfo(
        category = VideoPlaybackErrorCategory.RATE_LIMITED,
        title = "Too many requests",
        message = "Google Drive temporarily limited streaming requests for this account. Please wait a moment and try again."
    )

    private fun accessDeniedInfo() = VideoPlaybackErrorInfo(
        category = VideoPlaybackErrorCategory.ACCESS_DENIED,
        title = "Access denied",
        message = "Your Google account does not have permission to stream this video."
    )

    private fun authExpiredInfo() = VideoPlaybackErrorInfo(
        category = VideoPlaybackErrorCategory.AUTH_EXPIRED,
        title = "Session expired",
        message = "Please reconnect or refresh your Google account, then try playing again."
    )

    private fun fileNotFoundInfo() = VideoPlaybackErrorInfo(
        category = VideoPlaybackErrorCategory.FILE_NOT_FOUND,
        title = "Video not found",
        message = "This file may have been moved, renamed, or deleted from Google Drive."
    )

    private fun collectCauses(error: Throwable?): List<Throwable> {
        val list = mutableListOf<Throwable>()
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            list.add(current)
            current = current.cause
            depth++
        }
        return list
    }

    private fun buildCombinedErrorText(
        error: PlaybackException?,
        fallbackMessage: String?,
        extraBody: String = ""
    ): String {
        val causes = collectCauses(error)
        return buildString {
            error?.message?.let { append(it).append(' ') }
            error?.localizedMessage?.let { append(it).append(' ') }
            causes.forEach { cause ->
                cause.message?.let { append(it).append(' ') }
                append(cause::class.java.simpleName).append(' ')
            }
            fallbackMessage?.let { append(it).append(' ') }
            if (extraBody.isNotBlank()) append(extraBody)
        }.lowercase(Locale.ROOT)
    }
}

object VideoFallbackPolicy {
    fun shouldFallbackToSoftware(
        currentMode: VideoDecoderMode,
        hasAttemptedSoftware: Boolean,
        error: PlaybackException
    ): Boolean {
        return currentMode == VideoDecoderMode.HARDWARE &&
            !hasAttemptedSoftware &&
            VideoPlaybackErrorClassifier.isDecoderError(error)
    }

    fun shouldFallbackToFfmpeg(
        currentMode: VideoDecoderMode,
        hasAttemptedFfmpeg: Boolean,
        error: PlaybackException
    ): Boolean {
        if (currentMode == VideoDecoderMode.FFMPEG || hasAttemptedFfmpeg) return false
        return VideoPlaybackErrorClassifier.isDecoderError(error) ||
            VideoPlaybackErrorClassifier.isContainerOrFormatError(error)
    }
}


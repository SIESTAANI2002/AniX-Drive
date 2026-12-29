package com.animesh.anix.drive.ui.player

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

data class CodecSelectionCandidate<T>(
    val value: T,
    val name: String,
    val isSoftwareOnlyFlag: Boolean?
)

object VideoCodecSelectionPolicy {
    fun isSoftwareCodecName(name: String, isSoftwareOnlyFlag: Boolean? = null): Boolean {
        if (isSoftwareOnlyFlag != null) return isSoftwareOnlyFlag
        val lower = name.lowercase(Locale.ROOT)
        return lower.startsWith("c2.android.") ||
            lower.startsWith("omx.google.") ||
            lower.contains(".sw.") ||
            lower.endsWith(".sw") ||
            lower.contains("ffmpeg")
    }

    /**
     * Orders decoders safely so both HW and SW modes retain fallback candidates at the tail
     * instead of leaving MediaCodecVideoRenderer stalled with an empty fallback list on 10-bit streams.
     */
    fun <T> orderCodecs(
        candidates: List<CodecSelectionCandidate<T>>,
        mode: VideoDecoderMode,
        mimeType: String = "video/avc"
    ): List<T> {
        if (candidates.isEmpty()) return emptyList()
        if (!mimeType.startsWith("video/", ignoreCase = true)) {
            return candidates.map { it.value }
        }
        val (software, hardware) = candidates.partition {
            isSoftwareCodecName(it.name, it.isSoftwareOnlyFlag)
        }
        return when (mode) {
            VideoDecoderMode.HARDWARE -> (hardware + software).map { it.value }
            VideoDecoderMode.SOFTWARE, VideoDecoderMode.FFMPEG -> (software + hardware).map { it.value }
        }
    }
}

@OptIn(UnstableApi::class)
class VideoDecoderCodecSelector(
    private val mode: VideoDecoderMode,
    private val delegate: MediaCodecSelector = MediaCodecSelector.DEFAULT
) : MediaCodecSelector {
    override fun getDecoderInfos(
        mimeType: String,
        requiresSecureDecoder: Boolean,
        requiresTunnelingDecoder: Boolean
    ): MutableList<MediaCodecInfo> {
        val raw = delegate.getDecoderInfos(
            mimeType,
            requiresSecureDecoder,
            requiresTunnelingDecoder
        )
        val candidates = raw.map { info ->
            val swFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.softwareOnly
            } else {
                null
            }
            CodecSelectionCandidate(
                value = info,
                name = info.name,
                isSoftwareOnlyFlag = swFlag
            )
        }
        return VideoCodecSelectionPolicy.orderCodecs(
            candidates = candidates,
            mode = mode,
            mimeType = mimeType
        ).toMutableList()
    }
}

@OptIn(UnstableApi::class)
fun buildConfiguredRenderersFactory(
    context: Context,
    decoderMode: VideoDecoderMode
): DefaultRenderersFactory {
    val extensionMode = when (decoderMode) {
        VideoDecoderMode.HARDWARE,
        VideoDecoderMode.SOFTWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        VideoDecoderMode.FFMPEG -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
    }
    return NextRenderersFactory(context.applicationContext)
        .setExtensionRendererMode(extensionMode)
        .setEnableDecoderFallback(true)
        .setMediaCodecSelector(VideoDecoderCodecSelector(decoderMode))
}

@OptIn(UnstableApi::class)
fun applyTransparentSubtitleStyling(
    subtitleView: SubtitleView?,
    subtitleScale: Float = 1.0f,
    subtitleBottomFraction: Float = 0.08f,
    containerHeightPx: Int = 0
) {
    subtitleView ?: return
    val clampedScale = subtitleScale.coerceIn(0.5f, 2.2f)
    val clampedBottom = subtitleBottomFraction.coerceIn(0.02f, 0.55f)
    val useEmbeddedSizes = abs(clampedScale - 1.0f) < 0.02f

    subtitleView.setApplyEmbeddedStyles(true)
    subtitleView.setApplyEmbeddedFontSizes(useEmbeddedSizes)
    subtitleView.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * clampedScale)
    subtitleView.setBottomPaddingFraction(0.06f)
    subtitleView.setStyle(
        CaptionStyleCompat(
            AndroidColor.WHITE,
            AndroidColor.TRANSPARENT,
            AndroidColor.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            AndroidColor.BLACK,
            null
        )
    )

    val refHeightPx = when {
        containerHeightPx > 0 -> containerHeightPx
        subtitleView.height > 0 -> subtitleView.height
        (subtitleView.parent as? android.view.View)?.height ?: 0 > 0 -> (subtitleView.parent as android.view.View).height
        else -> 0
    }
    if (refHeightPx > 0) {
        subtitleView.translationY = -((clampedBottom - 0.06f) * refHeightPx)
    } else {
        subtitleView.post {
            val h = subtitleView.height
            if (h > 0) {
                subtitleView.translationY = -((clampedBottom - 0.06f) * h)
            }
        }
    }
}

@OptIn(UnstableApi::class)
class NetworkSpeedTracker : TransferListener {
    private val transferredBytes = AtomicLong(0L)
    private var lastSampleTimeMs: Long = 0L
    private var lastSampleBytes: Long = 0L
    private var lastComputedBps: Long = 0L

    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

    override fun onBytesTransferred(
        source: DataSource,
        dataSpec: DataSpec,
        isNetwork: Boolean,
        bytesTransferred: Int
    ) {
        if (isNetwork && bytesTransferred > 0) {
            transferredBytes.addAndGet(bytesTransferred.toLong())
        }
    }

    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

    fun sampleBytesPerSecond(nowMs: Long): Long {
        val currentBytes = transferredBytes.get()
        if (lastSampleTimeMs == 0L) {
            lastSampleTimeMs = nowMs
            lastSampleBytes = currentBytes
            return 0L
        }
        val elapsedMs = (nowMs - lastSampleTimeMs).coerceAtLeast(1L)
        if (elapsedMs < 350L) {
            return lastComputedBps
        }
        val deltaBytes = (currentBytes - lastSampleBytes).coerceAtLeast(0L)
        val instantBps = (deltaBytes * 1000L) / elapsedMs
        lastComputedBps = if (deltaBytes == 0L) {
            0L
        } else if (lastComputedBps > 0L) {
            ((lastComputedBps * 3L) + (instantBps * 7L)) / 10L
        } else {
            instantBps
        }
        lastSampleTimeMs = nowMs
        lastSampleBytes = currentBytes
        return lastComputedBps
    }

    fun reset() {
        transferredBytes.set(0L)
        lastSampleTimeMs = 0L
        lastSampleBytes = 0L
        lastComputedBps = 0L
    }

    companion object {
        fun formatSpeed(bytesPerSecond: Long): String {
            if (bytesPerSecond <= 0L) return "0 KB/s"
            val kbps = bytesPerSecond / 1024.0
            if (kbps < 1024.0) {
                return String.format(Locale.US, "%d KB/s", kbps.toLong().coerceAtLeast(1L))
            }
            val mbps = kbps / 1024.0
            return String.format(Locale.US, "%.1f MB/s", mbps)
        }
    }
}

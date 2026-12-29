package com.animesh.anix.drive.ui.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.R
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.repository.DriveVideoStreamSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ExoTrackRef(
    val group: Tracks.Group?,
    val index: Int,
    val label: String,
    val selected: Boolean
)

data class VideoPlaybackStatus(
    val isConnecting: Boolean = false,
    val isBuffering: Boolean = false,
    val isLocalOffline: Boolean = false,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 1,
    val playbackSpeed: Float = 1f,
    val networkSpeedBps: Long = 0L,
    val decoderMode: VideoDecoderMode = VideoDecoderMode.HARDWARE,
    val errorMessage: String? = null,
    val errorInfo: VideoPlaybackErrorInfo? = null,
    val fallbackNotice: String? = null,
    val videoWidthPx: Int = 16,
    val videoHeightPx: Int = 9,
    val audioTrackRefs: List<ExoTrackRef> = emptyList(),
    val subtitleTrackRefs: List<ExoTrackRef> = emptyList()
)

data class BackgroundPlaybackSnapshot(
    val title: String = "Video Player",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val thumbnail: Bitmap? = null
)

@OptIn(UnstableApi::class)
object VideoPlaybackManager {
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playlistState = MutableStateFlow(VideoPlaylistState(emptyList(), 0))
    val playlistState: StateFlow<VideoPlaylistState> = _playlistState.asStateFlow()

    private val _exoPlayer = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayer: StateFlow<ExoPlayer?> = _exoPlayer.asStateFlow()

    private val _status = MutableStateFlow(VideoPlaybackStatus())
    val status: StateFlow<VideoPlaybackStatus> = _status.asStateFlow()

    private val _isBackgroundPlayEnabled = MutableStateFlow(false)
    val isBackgroundPlayEnabled: StateFlow<Boolean> = _isBackgroundPlayEnabled.asStateFlow()

    private val _snapshot = MutableStateFlow(BackgroundPlaybackSnapshot())
    val snapshot: StateFlow<BackgroundPlaybackSnapshot> = _snapshot.asStateFlow()

    private val _closeActivitySignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closeActivitySignal: SharedFlow<Unit> = _closeActivitySignal.asSharedFlow()

    private var activeOkHttpClient: OkHttpClient? = null
    private var activeStreamSource: DriveVideoStreamSource? = null
    private var activeThumbnail: Bitmap? = null
    private var loadJob: Job? = null
    private var pollingJob: Job? = null
    private var thumbnailJob: Job? = null
    private val speedTracker = NetworkSpeedTracker()

    private var lastNotifiedTitle: String? = null
    private var lastNotifiedPlaying: Boolean? = null
    private var lastNotifiedPrev: Boolean? = null
    private var lastNotifiedNext: Boolean? = null
    private var isScrubbingActive: Boolean = false
    private var hasPreparedCurrentItem: Boolean = false
    private var hasAttemptedSoftwareFallback: Boolean = false
    private var hasAttemptedFfmpegFallback: Boolean = false

    fun openPlaylist(
        context: Context,
        newPlaylist: VideoPlaylistState,
        decoderMode: VideoDecoderMode,
        driveRepository: DriveRepository
    ) {
        val nextEntry = newPlaylist.currentEntry ?: return
        val currentEntry = _playlistState.value.currentEntry
        if (currentEntry?.id == nextEntry.id &&
            (_exoPlayer.value != null || _status.value.isConnecting)
        ) {
            _playlistState.value = newPlaylist
            syncSnapshot(context)
            return
        }

        hasAttemptedSoftwareFallback = false
        hasAttemptedFfmpegFallback = false
        _playlistState.value = newPlaylist
        _status.value = _status.value.copy(
            decoderMode = decoderMode,
            playbackSpeed = 1f,
            currentPositionMs = 0,
            durationMs = 1,
            errorMessage = null,
            errorInfo = null,
            fallbackNotice = null
        )
        loadCurrentEntry(
            context = context.applicationContext,
            driveRepository = driveRepository,
            resumePositionMs = 0L,
            playWhenReady = true,
            decoderMode = decoderMode
        )
    }

    fun switchDecoderMode(
        context: Context,
        newDecoderMode: VideoDecoderMode,
        driveRepository: DriveRepository
    ) {
        val exo = _exoPlayer.value
        val resumePos = exo?.currentPosition?.coerceAtLeast(0L)
            ?: _status.value.currentPositionMs.toLong()
        val playWhenReady = exo?.playWhenReady ?: true
        hasAttemptedSoftwareFallback = newDecoderMode != VideoDecoderMode.HARDWARE
        hasAttemptedFfmpegFallback = newDecoderMode == VideoDecoderMode.FFMPEG
        _status.value = _status.value.copy(
            decoderMode = newDecoderMode,
            fallbackNotice = null,
            errorMessage = null,
            errorInfo = null
        )
        loadCurrentEntry(
            context = context.applicationContext,
            driveRepository = driveRepository,
            resumePositionMs = resumePos,
            playWhenReady = playWhenReady,
            decoderMode = newDecoderMode
        )
    }

    fun previousTrack(context: Context, driveRepository: DriveRepository) {
        val cur = _playlistState.value
        if (!cur.hasPrevious) return
        hasAttemptedSoftwareFallback = false
        hasAttemptedFfmpegFallback = false
        _playlistState.value = cur.previous()
        speedTracker.reset()
        _status.value = _status.value.copy(
            currentPositionMs = 0,
            durationMs = 1,
            errorMessage = null,
            errorInfo = null,
            fallbackNotice = null
        )
        loadCurrentEntry(
            context = context.applicationContext,
            driveRepository = driveRepository,
            resumePositionMs = 0L,
            playWhenReady = true,
            decoderMode = _status.value.decoderMode
        )
    }

    fun nextTrack(context: Context, driveRepository: DriveRepository) {
        val cur = _playlistState.value
        if (!cur.hasNext) return
        hasAttemptedSoftwareFallback = false
        hasAttemptedFfmpegFallback = false
        _playlistState.value = cur.next()
        speedTracker.reset()
        _status.value = _status.value.copy(
            currentPositionMs = 0,
            durationMs = 1,
            errorMessage = null,
            errorInfo = null,
            fallbackNotice = null
        )
        loadCurrentEntry(
            context = context.applicationContext,
            driveRepository = driveRepository,
            resumePositionMs = 0L,
            playWhenReady = true,
            decoderMode = _status.value.decoderMode
        )
    }

    fun togglePlayPause(context: Context) {
        val exo = _exoPlayer.value ?: return
        if (exo.isPlaying) {
            exo.pause()
        } else {
            val dur = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
            if (exo.currentPosition >= dur) {
                exo.seekTo(0L)
            }
            exo.play()
        }
        val playing = exo.isPlaying
        _status.value = _status.value.copy(isPlaying = playing)
        syncSnapshot(context, forceServiceUpdate = true)
    }

    fun beginScrub(isLocalOffline: Boolean) {
        isScrubbingActive = true
        val exo = _exoPlayer.value ?: return
        if (isLocalOffline || activeStreamSource == null) {
            exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)
            _status.value = _status.value.copy(isBuffering = false)
        }
    }

    fun scrubTo(targetMs: Long) {
        val exo = _exoPlayer.value ?: return
        val dur = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val clamped = targetMs.coerceIn(0L, dur)
        exo.seekTo(clamped)
        _status.value = _status.value.copy(
            currentPositionMs = clamped.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            isBuffering = if (activeStreamSource == null) false else _status.value.isBuffering
        )
    }

    fun endScrub(finalTargetMs: Long?) {
        val exo = _exoPlayer.value
        val isLocal = activeStreamSource == null
        if (exo != null) {
            if (finalTargetMs != null) {
                val dur = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                val clamped = finalTargetMs.coerceIn(0L, dur)
                exo.seekTo(clamped)
                _status.value = _status.value.copy(
                    currentPositionMs = clamped.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    isBuffering = if (isLocal) false else _status.value.isBuffering
                )
            }
            exo.setSeekParameters(if (isLocal) SeekParameters.CLOSEST_SYNC else SeekParameters.DEFAULT)
        }
        isScrubbingActive = false
    }

    fun seekTo(targetMs: Long) {
        val clamped = targetMs.coerceAtLeast(0L)
        val exo = _exoPlayer.value ?: return
        if (activeStreamSource == null) {
            exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        }
        exo.seekTo(clamped)
        _status.value = _status.value.copy(
            currentPositionMs = clamped.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            isBuffering = if (activeStreamSource == null && hasPreparedCurrentItem) false else _status.value.isBuffering
        )
    }

    fun seekBy(deltaMs: Long, exactReverseStep: Boolean = false) {
        val isLocal = activeStreamSource == null
        val exo = _exoPlayer.value ?: return
        val dur = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (exo.currentPosition + deltaMs).coerceIn(0L, dur)
        if (isLocal) {
            exo.setSeekParameters(
                if (exactReverseStep) SeekParameters.PREVIOUS_SYNC else SeekParameters.CLOSEST_SYNC
            )
        }
        exo.seekTo(target)
        _status.value = _status.value.copy(
            currentPositionMs = target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            isBuffering = if (isLocal && hasPreparedCurrentItem) false else _status.value.isBuffering
        )
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _exoPlayer.value?.playbackParameters = PlaybackParameters(clamped)
        _status.value = _status.value.copy(playbackSpeed = clamped)
    }

    fun toggleMute() {
        val nextMuted = !_status.value.isMuted
        _exoPlayer.value?.volume = if (nextMuted) 0f else 1f
        _status.value = _status.value.copy(isMuted = nextMuted)
    }

    fun selectAudioTrack(listIndex: Int) {
        val track = _status.value.audioTrackRefs.getOrNull(listIndex) ?: return
        val exo = _exoPlayer.value ?: return
        val group = track.group ?: return
        exo.trackSelectionParameters = exo.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.index))
            .build()
    }

    fun selectSubtitleTrack(listIndex: Int) {
        val track = _status.value.subtitleTrackRefs.getOrNull(listIndex) ?: return
        val exo = _exoPlayer.value ?: return
        val builder = exo.trackSelectionParameters.buildUpon()
        if (track.group == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(track.group.mediaTrackGroup, track.index))
        }
        exo.trackSelectionParameters = builder.build()
    }

    fun setBackgroundPlayEnabled(context: Context, enabled: Boolean) {
        val wasEnabled = _isBackgroundPlayEnabled.value
        _isBackgroundPlayEnabled.value = enabled
        if (enabled) {
            syncSnapshot(context, forceServiceUpdate = true)
            VideoPlaybackService.startOrUpdate(context.applicationContext)
        } else if (wasEnabled) {
            VideoPlaybackService.stopService(context.applicationContext)
        }
    }

    fun stopPlaybackOnly(context: Context) {
        _exoPlayer.value?.let {
            it.pause()
            it.seekTo(0L)
        }
        _isBackgroundPlayEnabled.value = false
        _status.value = _status.value.copy(isPlaying = false, currentPositionMs = 0)
        syncSnapshot(context)
        VideoPlaybackService.stopService(context.applicationContext)
    }

    fun stopAndRelease(context: Context, emitCloseSignal: Boolean = false) {
        loadJob?.cancel()
        loadJob = null
        pollingJob?.cancel()
        pollingJob = null
        thumbnailJob?.cancel()
        thumbnailJob = null
        _isBackgroundPlayEnabled.value = false
        hasAttemptedSoftwareFallback = false
        hasAttemptedFfmpegFallback = false
        releasePlayerInternal()
        activeStreamSource = null
        activeThumbnail = null
        speedTracker.reset()
        _status.value = VideoPlaybackStatus(decoderMode = _status.value.decoderMode)
        VideoPlaybackService.stopService(context.applicationContext)
        if (emitCloseSignal) {
            _closeActivitySignal.tryEmit(Unit)
        }
    }

    private fun loadCurrentEntry(
        context: Context,
        driveRepository: DriveRepository,
        resumePositionMs: Long,
        playWhenReady: Boolean,
        decoderMode: VideoDecoderMode
    ) {
        val entry = _playlistState.value.currentEntry ?: return
        loadJob?.cancel()
        thumbnailJob?.cancel()
        activeThumbnail = null

        loadJob = mainScope.launch {
            releasePlayerInternal()
            speedTracker.reset()
            activeStreamSource = null

            val localUri = if (!entry.isDriveItem) entry.localUriString else null
            isScrubbingActive = false
            hasPreparedCurrentItem = false
            if (!entry.isDriveItem && !localUri.isNullOrBlank()) {
                _status.value = _status.value.copy(
                    isConnecting = false,
                    isBuffering = false,
                    isLocalOffline = true,
                    errorMessage = null,
                    errorInfo = null,
                    fallbackNotice = null,
                    audioTrackRefs = emptyList(),
                    subtitleTrackRefs = emptyList()
                )
                fetchThumbnailAsync(context, entry, null)
                buildAndStartPlayer(
                    context = context,
                    sourceUri = Uri.parse(localUri),
                    remoteSource = null,
                    resumePositionMs = resumePositionMs,
                    playWhenReady = playWhenReady,
                    decoderMode = decoderMode
                )
            } else {
                _status.value = _status.value.copy(
                    isConnecting = true,
                    isBuffering = true,
                    isLocalOffline = false,
                    errorMessage = null,
                    errorInfo = null,
                    fallbackNotice = null,
                    audioTrackRefs = emptyList(),
                    subtitleTrackRefs = emptyList()
                )
                syncSnapshot(context, forceServiceUpdate = _isBackgroundPlayEnabled.value)

                val result = driveRepository.getVideoStreamSource(
                    fileId = entry.targetOrSelfId,
                    fileName = entry.name,
                    workerId = entry.workerId,
                    workerBaseUrl = entry.workerBaseUrl,
                    workerNodeIndex = entry.workerNodeIndex
                )
                if (result.isSuccess) {
                    val stream = result.getOrNull()
                    if (stream != null) {
                        activeStreamSource = stream
                        _status.value = _status.value.copy(isConnecting = false, isBuffering = true)
                        fetchThumbnailAsync(context, entry, stream.authorizationHeader)
                        buildAndStartPlayer(
                            context = context,
                            sourceUri = Uri.parse(stream.url),
                            remoteSource = stream,
                            resumePositionMs = resumePositionMs,
                            playWhenReady = playWhenReady,
                            decoderMode = decoderMode
                        )
                    } else {
                        val info = VideoPlaybackErrorClassifier.classify(null, "Empty video stream URL")
                        _status.value = _status.value.copy(
                            isConnecting = false,
                            isBuffering = false,
                            fallbackNotice = null,
                            errorMessage = info.title,
                            errorInfo = info
                        )
                    }
                } else {
                    val info = VideoPlaybackErrorClassifier.classify(
                        error = null,
                        fallbackMessage = result.exceptionOrNull()?.message ?: "Failed to connect to Google Drive"
                    )
                    _status.value = _status.value.copy(
                        isConnecting = false,
                        isBuffering = false,
                        fallbackNotice = null,
                        errorMessage = info.title,
                        errorInfo = info
                    )
                }
            }
        }
    }

    private fun fetchThumbnailAsync(
        context: Context,
        entry: VideoPlaylistEntry,
        authHeader: String?
    ) {
        thumbnailJob?.cancel()
        thumbnailJob = mainScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                extractEntryThumbnail(context, entry, authHeader)
            }
            if (_playlistState.value.currentEntry?.id == entry.id && bmp != null) {
                activeThumbnail = bmp
                syncSnapshot(context, forceServiceUpdate = _isBackgroundPlayEnabled.value)
            }
        }
    }

    private fun extractEntryThumbnail(
        context: Context,
        entry: VideoPlaylistEntry,
        authHeader: String?
    ): Bitmap? {
        if (!entry.isDriveItem && !entry.localUriString.isNullOrBlank()) {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, Uri.parse(entry.localUriString))
                val frame = retriever.getFrameAtTime(2_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                frame?.let { scaleBitmapDown(it, 320) }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

        val thumbUrl = entry.thumbnailLink?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            val reqBuilder = Request.Builder().url(thumbUrl)
            if (!authHeader.isNullOrBlank() && thumbUrl.contains("googleapis.com", ignoreCase = true)) {
                reqBuilder.header("Authorization", authHeader)
            }
            val resp = client.newCall(reqBuilder.build()).execute()
            resp.use { r ->
                if (!r.isSuccessful) return@use null
                val bytes = r.body?.bytes() ?: return@use null
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                scaleBitmapDown(decoded, 320)
            }
        }.getOrNull()
    }

    private fun scaleBitmapDown(source: Bitmap, maxEdgePx: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxEdgePx && h <= maxEdgePx) return source
        val scale = maxEdgePx.toFloat() / maxOf(w, h).toFloat()
        val dstW = (w * scale).roundToInt().coerceAtLeast(1)
        val dstH = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, dstW, dstH, true)
    }

    private fun buildAndStartPlayer(
        context: Context,
        sourceUri: Uri,
        remoteSource: DriveVideoStreamSource?,
        resumePositionMs: Long,
        playWhenReady: Boolean,
        decoderMode: VideoDecoderMode
    ) {
        val okHttpClient = remoteSource?.let { source ->
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addNetworkInterceptor { chain ->
                    val request = chain.request()
                    val requestBuilder = request.newBuilder()
                    if (source.isWorkerSource) {
                        requestBuilder.removeHeader("Authorization")
                        source.customHeaders.forEach { (headerName, headerValue) ->
                            requestBuilder.header(headerName, headerValue)
                        }
                    } else if (request.url.host == "www.googleapis.com" && source.authorizationHeader.isNotBlank()) {
                        requestBuilder.header("Authorization", source.authorizationHeader)
                    } else {
                        requestBuilder.removeHeader("Authorization")
                    }
                    chain.proceed(requestBuilder.build())
                }
                .build()
        }
        activeOkHttpClient = okHttpClient

        val mediaSourceFactory = if (okHttpClient != null) {
            val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
                .setTransferListener(speedTracker)
            DefaultMediaSourceFactory(okHttpFactory)
        } else {
            val localDataSourceFactory = DefaultDataSource.Factory(context)
            DefaultMediaSourceFactory(localDataSourceFactory)
        }

        val renderersFactory = buildConfiguredRenderersFactory(
            context = context,
            decoderMode = decoderMode
        )

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val isLocal = remoteSource == null
        val player = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        if (isLocal) {
            player.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasPreparedCurrentItem = true
                }
                val rawBuffering = playbackState == Player.STATE_BUFFERING
                val effectiveBuffering = if (isLocal && (hasPreparedCurrentItem || isScrubbingActive)) {
                    false
                } else {
                    rawBuffering
                }
                val ended = playbackState == Player.STATE_ENDED
                _status.value = _status.value.copy(
                    isBuffering = effectiveBuffering,
                    isLocalOffline = isLocal,
                    fallbackNotice = if (playbackState == Player.STATE_READY) null else _status.value.fallbackNotice,
                    isPlaying = if (ended) false else player.isPlaying
                )
                syncSnapshot(context)
            }

            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                _status.value = _status.value.copy(isPlaying = isPlayingNow)
                syncSnapshot(context, forceServiceUpdate = true)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    _status.value = _status.value.copy(
                        videoWidthPx = videoSize.width,
                        videoHeightPx = videoSize.height
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val resumePos = player.currentPosition.coerceAtLeast(0L)
                val shouldPlay = player.playWhenReady
                val entryId = _playlistState.value.currentEntry?.id

                if (VideoFallbackPolicy.shouldFallbackToSoftware(decoderMode, hasAttemptedSoftwareFallback, error)) {
                    hasAttemptedSoftwareFallback = true
                    _status.value = _status.value.copy(
                        isBuffering = true,
                        isPlaying = false,
                        errorMessage = null,
                        errorInfo = null,
                        decoderMode = VideoDecoderMode.SOFTWARE,
                        fallbackNotice = "Trying software decoder…"
                    )
                    syncSnapshot(context, forceServiceUpdate = true)
                    mainScope.launch {
                        if (_playlistState.value.currentEntry?.id != entryId) return@launch
                        releasePlayerInternal()
                        buildAndStartPlayer(
                            context = context,
                            sourceUri = sourceUri,
                            remoteSource = remoteSource,
                            resumePositionMs = resumePos,
                            playWhenReady = shouldPlay,
                            decoderMode = VideoDecoderMode.SOFTWARE
                        )
                    }
                    return
                }

                if (VideoFallbackPolicy.shouldFallbackToFfmpeg(decoderMode, hasAttemptedFfmpegFallback, error)) {
                    hasAttemptedFfmpegFallback = true
                    _status.value = _status.value.copy(
                        isBuffering = true,
                        isPlaying = false,
                        errorMessage = null,
                        errorInfo = null,
                        decoderMode = VideoDecoderMode.FFMPEG,
                        fallbackNotice = "Trying FFmpeg decoder…"
                    )
                    syncSnapshot(context, forceServiceUpdate = true)
                    mainScope.launch {
                        if (_playlistState.value.currentEntry?.id != entryId) return@launch
                        releasePlayerInternal()
                        buildAndStartPlayer(
                            context = context,
                            sourceUri = sourceUri,
                            remoteSource = remoteSource,
                            resumePositionMs = resumePos,
                            playWhenReady = shouldPlay,
                            decoderMode = VideoDecoderMode.FFMPEG
                        )
                    }
                    return
                }

                val info = VideoPlaybackErrorClassifier.classify(error)
                _status.value = _status.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    fallbackNotice = null,
                    errorMessage = info.title,
                    errorInfo = info
                )
                syncSnapshot(context, forceServiceUpdate = true)
            }
        })

        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                if (player.playbackState == Player.STATE_READY) {
                    _status.value = _status.value.copy(
                        isBuffering = false,
                        fallbackNotice = null
                    )
                }
            }
        })

        player.setMediaItem(MediaItem.fromUri(sourceUri), resumePositionMs.coerceAtLeast(0L))
        player.playbackParameters = PlaybackParameters(_status.value.playbackSpeed)
        player.volume = if (_status.value.isMuted) 0f else 1f
        player.playWhenReady = playWhenReady
        player.prepare()

        _exoPlayer.value = player
        syncSnapshot(context, forceServiceUpdate = true)
        startPollingLoop(context)
    }

    private fun startPollingLoop(context: Context) {
        pollingJob?.cancel()
        pollingJob = mainScope.launch {
            while (true) {
                val player = _exoPlayer.value ?: break
                val entry = _playlistState.value.currentEntry
                val dur = player.duration.coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val pos = player.currentPosition.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val speedBps = if (entry?.isDriveItem == true) {
                    speedTracker.sampleBytesPerSecond(System.currentTimeMillis())
                } else {
                    0L
                }

                val groups = player.currentTracks.groups
                val nextAudio = groups
                    .filter { it.type == C.TRACK_TYPE_AUDIO }
                    .flatMap { group ->
                        (0 until group.length)
                            .filter { group.isTrackSupported(it) }
                            .map { idx ->
                                val fmt = group.getTrackFormat(idx)
                                ExoTrackRef(
                                    group = group,
                                    index = idx,
                                    label = fmt.label?.takeIf { it.isNotBlank() }
                                        ?: fmt.language?.takeIf { it.isNotBlank() }
                                        ?: "Audio ${idx + 1}",
                                    selected = group.isTrackSelected(idx)
                                )
                            }
                    }

                val textTracks = groups
                    .filter { it.type == C.TRACK_TYPE_TEXT }
                    .flatMap { group ->
                        (0 until group.length)
                            .filter { group.isTrackSupported(it) }
                            .map { idx ->
                                val fmt = group.getTrackFormat(idx)
                                ExoTrackRef(
                                    group = group,
                                    index = idx,
                                    label = fmt.label?.takeIf { it.isNotBlank() }
                                        ?: fmt.language?.takeIf { it.isNotBlank() }
                                        ?: "Subtitle ${idx + 1}",
                                    selected = group.isTrackSelected(idx)
                                )
                            }
                    }
                val nextSubs = listOf(
                    ExoTrackRef(
                        group = null,
                        index = -1,
                        label = "Off",
                        selected = textTracks.none { it.selected }
                    )
                ) + textTracks

                val cur = _status.value
                val rawBuffering = player.playbackState == Player.STATE_BUFFERING
                val effectiveBuffering = if (cur.isLocalOffline && (hasPreparedCurrentItem || isScrubbingActive)) {
                    false
                } else {
                    rawBuffering
                }
                _status.value = cur.copy(
                    currentPositionMs = pos,
                    durationMs = dur,
                    isPlaying = player.isPlaying,
                    isBuffering = effectiveBuffering,
                    networkSpeedBps = speedBps,
                    audioTrackRefs = if (nextAudio != cur.audioTrackRefs) nextAudio else cur.audioTrackRefs,
                    subtitleTrackRefs = if (nextSubs != cur.subtitleTrackRefs) nextSubs else cur.subtitleTrackRefs
                )
                syncSnapshot(context, forceServiceUpdate = false)
                delay(500)
            }
        }
    }

    private fun syncSnapshot(context: Context, forceServiceUpdate: Boolean = false) {
        val state = _playlistState.value
        val entry = state.currentEntry
        val cur = _status.value
        val snap = BackgroundPlaybackSnapshot(
            title = entry?.name ?: "Video Player",
            subtitle = if (entry != null) "${entry.formattedSize} • ${cur.decoderMode.label}" else "",
            isPlaying = cur.isPlaying,
            hasPrevious = state.hasPrevious,
            hasNext = state.hasNext,
            durationMs = cur.durationMs.toLong(),
            positionMs = cur.currentPositionMs.toLong(),
            thumbnail = activeThumbnail
        )
        _snapshot.value = snap

        val metadataChanged = lastNotifiedTitle != snap.title ||
            lastNotifiedPlaying != snap.isPlaying ||
            lastNotifiedPrev != snap.hasPrevious ||
            lastNotifiedNext != snap.hasNext

        if (_isBackgroundPlayEnabled.value && (forceServiceUpdate || metadataChanged)) {
            lastNotifiedTitle = snap.title
            lastNotifiedPlaying = snap.isPlaying
            lastNotifiedPrev = snap.hasPrevious
            lastNotifiedNext = snap.hasNext
            VideoPlaybackService.startOrUpdate(context.applicationContext)
        }
    }

    private fun releasePlayerInternal() {
        val oldPlayer = _exoPlayer.value
        _exoPlayer.value = null
        oldPlayer?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        val oldClient = activeOkHttpClient
        activeOkHttpClient = null
        if (oldClient != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { oldClient.connectionPool.evictAll() }
                runCatching { oldClient.dispatcher.executorService.shutdown() }
            }
        }
    }
}

class VideoPlaybackService : Service() {

    private var mediaSession: MediaSession? = null
    private lateinit var notificationManager: NotificationManager

    private val driveRepository: DriveRepository?
        get() = (application as? AniXDriveApp)?.container?.driveRepository

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel()
        mediaSession = MediaSession(this, "AniXDriveVideoSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    VideoPlaybackManager.togglePlayPause(this@VideoPlaybackService)
                }

                override fun onPause() {
                    VideoPlaybackManager.togglePlayPause(this@VideoPlaybackService)
                }

                override fun onRewind() {
                    VideoPlaybackManager.seekBy(-10_000L)
                }

                override fun onFastForward() {
                    VideoPlaybackManager.seekBy(10_000L)
                }

                override fun onSkipToPrevious() {
                    driveRepository?.let { repo ->
                        VideoPlaybackManager.previousTrack(this@VideoPlaybackService, repo)
                    }
                }

                override fun onSkipToNext() {
                    driveRepository?.let { repo ->
                        VideoPlaybackManager.nextTrack(this@VideoPlaybackService, repo)
                    }
                }

                override fun onCustomAction(action: String, extras: Bundle?) {
                    when (action) {
                        CUSTOM_ACTION_REWIND -> VideoPlaybackManager.seekBy(-10_000L)
                        CUSTOM_ACTION_FORWARD -> VideoPlaybackManager.seekBy(10_000L)
                    }
                }

                override fun onStop() {
                    VideoPlaybackManager.stopPlaybackOnly(this@VideoPlaybackService)
                    stopForegroundAndSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> VideoPlaybackManager.togglePlayPause(this)
            ACTION_REWIND -> VideoPlaybackManager.seekBy(-10_000L)
            ACTION_FORWARD -> VideoPlaybackManager.seekBy(10_000L)
            ACTION_PREV -> driveRepository?.let { VideoPlaybackManager.previousTrack(this, it) }
            ACTION_NEXT -> driveRepository?.let { VideoPlaybackManager.nextTrack(this, it) }
            ACTION_STOP -> {
                VideoPlaybackManager.stopPlaybackOnly(this)
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            ACTION_CANCEL -> {
                VideoPlaybackManager.stopAndRelease(this, emitCloseSignal = true)
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
        }

        if (!VideoPlaybackManager.isBackgroundPlayEnabled.value) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        val snap = VideoPlaybackManager.snapshot.value
        updateMediaSessionState(snap)
        val notification = buildNotification(snap)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun stopForegroundAndSelf() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Background Video Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls for background video playback"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateMediaSessionState(snap: BackgroundPlaybackSnapshot) {
        val session = mediaSession ?: return
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_REWIND or
            PlaybackState.ACTION_FAST_FORWARD or
            PlaybackState.ACTION_STOP or
            (if (snap.hasPrevious) PlaybackState.ACTION_SKIP_TO_PREVIOUS else 0L) or
            (if (snap.hasNext) PlaybackState.ACTION_SKIP_TO_NEXT else 0L)

        val stateBuilder = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                if (snap.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                snap.positionMs,
                1f
            )
            .addCustomAction(CUSTOM_ACTION_REWIND, "Rewind 10s", R.drawable.ic_media_rewind)
            .addCustomAction(CUSTOM_ACTION_FORWARD, "Forward 10s", R.drawable.ic_media_forward)

        session.setPlaybackState(stateBuilder.build())

        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, snap.subtitle.ifBlank { "Video Player" })
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs)
        snap.thumbnail?.let { bmp ->
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bmp)
        }
        session.setMetadata(metaBuilder.build())
    }

    private fun buildNotification(snap: BackgroundPlaybackSnapshot): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, VideoPlayerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(VideoPlayerActivity.EXTRA_RESUME_ACTIVE_SESSION, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = servicePendingIntent(ACTION_PREV, 11)
        val rewindPending = servicePendingIntent(ACTION_REWIND, 12)
        val playPausePending = servicePendingIntent(ACTION_PLAY_PAUSE, 13)
        val forwardPending = servicePendingIntent(ACTION_FORWARD, 14)
        val nextPending = servicePendingIntent(ACTION_NEXT, 15)

        val playPauseIconRes = if (snap.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
        val playPauseLabel = if (snap.isPlaying) "Pause" else "Play"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val builder = Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(snap.title)
                .setContentText(
                    buildString {
                        append(if (snap.isPlaying) "Playing in background" else "Paused")
                        if (snap.subtitle.isNotBlank()) append(" • ").append(snap.subtitle)
                    }
                )
                .setSmallIcon(playPauseIconRes)
                .setContentIntent(contentIntent)
                .setOngoing(snap.isPlaying)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)

            snap.thumbnail?.let { bmp ->
                builder.setLargeIcon(bmp)
            }

            val compactIndices = mutableListOf<Int>()
            var idx = 0
            if (snap.hasPrevious) {
                builder.addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_media_prev),
                        "Previous",
                        prevPending
                    ).build()
                )
                idx++
            }
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_media_rewind),
                    "Rewind 10s",
                    rewindPending
                ).build()
            )
            compactIndices.add(idx++)

            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, playPauseIconRes),
                    playPauseLabel,
                    playPausePending
                ).build()
            )
            compactIndices.add(idx++)

            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_media_forward),
                    "Forward 10s",
                    forwardPending
                ).build()
            )
            compactIndices.add(idx++)

            if (snap.hasNext) {
                builder.addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_media_next),
                        "Next",
                        nextPending
                    ).build()
                )
            }

            mediaSession?.sessionToken?.let { token ->
                builder.style = Notification.MediaStyle()
                    .setMediaSession(token)
                    .setShowActionsInCompactView(*compactIndices.toIntArray())
            }
            builder.build()
        } else {
            val compat = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(snap.title)
                .setContentText(if (snap.isPlaying) "Playing in background" else "Paused")
                .setSmallIcon(playPauseIconRes)
                .setContentIntent(contentIntent)
                .setOngoing(snap.isPlaying)
                .setOnlyAlertOnce(true)
            snap.thumbnail?.let { compat.setLargeIcon(it) }
            if (snap.hasPrevious) compat.addAction(R.drawable.ic_media_prev, "Previous", prevPending)
            compat.addAction(R.drawable.ic_media_rewind, "Rewind 10s", rewindPending)
            compat.addAction(playPauseIconRes, playPauseLabel, playPausePending)
            compat.addAction(R.drawable.ic_media_forward, "Forward 10s", forwardPending)
            if (snap.hasNext) compat.addAction(R.drawable.ic_media_next, "Next", nextPending)
            compat.build()
        }
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, VideoPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val CHANNEL_ID = "video_background_playback_channel"
        private const val NOTIFICATION_ID = 4401

        private const val ACTION_PLAY_PAUSE = "com.animesh.anix.drive.ui.player.action.PLAY_PAUSE"
        private const val ACTION_REWIND = "com.animesh.anix.drive.ui.player.action.REWIND"
        private const val ACTION_FORWARD = "com.animesh.anix.drive.ui.player.action.FORWARD"
        private const val ACTION_PREV = "com.animesh.anix.drive.ui.player.action.PREV"
        private const val ACTION_NEXT = "com.animesh.anix.drive.ui.player.action.NEXT"
        private const val ACTION_STOP = "com.animesh.anix.drive.ui.player.action.STOP"
        private const val ACTION_CANCEL = "com.animesh.anix.drive.ui.player.action.CANCEL"

        private const val CUSTOM_ACTION_REWIND = "com.animesh.anix.drive.ui.player.media.CUSTOM_REWIND"
        private const val CUSTOM_ACTION_FORWARD = "com.animesh.anix.drive.ui.player.media.CUSTOM_FORWARD"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, VideoPlaybackService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, VideoPlaybackService::class.java))
        }
    }
}

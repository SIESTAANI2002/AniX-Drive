package com.animesh.anix.drive.ui.player

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.graphics.drawable.Icon as AndroidIcon
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.view.Window
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.R
import com.animesh.anix.drive.data.download.DownloadManager
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class StandaloneTouchMode {
    NONE,
    SEEK,
    BRIGHTNESS,
    VOLUME
}

class VideoPlayerActivity : ComponentActivity() {

    private var isInPipMode by mutableStateOf(false)
    private var videoSourceRect: Rect? = null

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_REWIND -> VideoPlaybackManager.seekBy(-10_000L)
                ACTION_PIP_PLAY_PAUSE -> {
                    VideoPlaybackManager.togglePlayPause(this@VideoPlayerActivity)
                    val st = VideoPlaybackManager.status.value
                    syncPipParams(st.isPlaying, st.videoWidthPx, st.videoHeightPx)
                }
                ACTION_PIP_FORWARD -> VideoPlaybackManager.seekBy(10_000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureSlideTransitions()

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        isInPipMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            isInPictureInPictureMode
        } else {
            false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val filter = IntentFilter().apply {
                addAction(ACTION_PIP_REWIND)
                addAction(ACTION_PIP_PLAY_PAUSE)
                addAction(ACTION_PIP_FORWARD)
            }
            ContextCompat.registerReceiver(this, pipActionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }

        handleIncomingIntent(intent)

        setContent {
            MyApplicationTheme {
                val app = application as AniXDriveApp
                val container = app.container
                StandaloneVideoPlayerScreen(
                    isInPipMode = isInPipMode,
                    isPipSupported = isPipSupportedOnDevice(),
                    driveRepository = container.driveRepository,
                    downloadManager = container.downloadManager,
                    onSyncPipParams = { playing, w, h -> syncPipParams(playing, w, h) },
                    onVideoBoundsChanged = { rect -> videoSourceRect = rect },
                    onRequestEnterPip = { enterSystemPipMode() },
                    onBackExit = { finishWithSlideDown() },
                    onCloneExit = { itemId ->
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putExtra(EXTRA_CLONE_ITEM_ID, itemId)
                        )
                        finishWithSlideDown()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onRestart() {
        super.onRestart()
        if (VideoPlaybackManager.isBackgroundPlayEnabled.value) {
            VideoPlaybackManager.setBackgroundPlayEnabled(this, false)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (VideoPlaybackManager.isBackgroundPlayEnabled.value) {
            VideoPlaybackManager.setBackgroundPlayEnabled(this, false)
        }
        if (intent?.getBooleanExtra(EXTRA_RESUME_ACTIVE_SESSION, false) == true) {
            return
        }
        val resolved = resolvePlaylistFromIntent(intent)
        if (resolved != null && resolved.entries.isNotEmpty()) {
            val container = (application as AniXDriveApp).container
            val prefs = VideoPlayerPreferences(this)
            val skipRecentRecord = intent?.getBooleanExtra(EXTRA_SKIP_RECENT_RECORD, false) == true
            val entryToRecord = resolved.currentEntry
            if (!skipRecentRecord && entryToRecord != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val activeAcc = container.authRepository.getActiveAccount()
                    container.recentHistoryRepository.recordVideoEntry(entryToRecord, activeAcc)
                }
            }
            VideoPlaybackManager.openPlaylist(
                context = this,
                newPlaylist = resolved,
                decoderMode = prefs.load().decoderMode,
                driveRepository = container.driveRepository
            )
        }
    }

    override fun onStop() {
        super.onStop()
        val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        val bgEnabled = VideoPlaybackManager.isBackgroundPlayEnabled.value
        if (!inPip && !bgEnabled && !isChangingConfigurations) {
            VideoPlaybackManager.exoPlayer.value?.pause()
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { unregisterReceiver(pipActionReceiver) }
        }
        // Only tear down playback if Background Play is OFF; when ON, VideoPlaybackService keeps audio alive
        if (isFinishing && !VideoPlaybackManager.isBackgroundPlayEnabled.value) {
            VideoPlaybackManager.stopAndRelease(this)
        }
        super.onDestroy()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        val st = VideoPlaybackManager.status.value
        syncPipParams(st.isPlaying, st.videoWidthPx, st.videoHeightPx)
    }

    private fun isPipSupportedOnDevice(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    private fun enterSystemPipMode() {
        if (!isPipSupportedOnDevice()) {
            Toast.makeText(this, "Picture-in-Picture is not supported on this device", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val st = VideoPlaybackManager.status.value
            val params = buildPipParams(st.isPlaying, st.videoWidthPx, st.videoHeightPx)
            runCatching {
                enterPictureInPictureMode(params)
            }.onFailure {
                Toast.makeText(this, "Could not enter Picture-in-Picture", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun syncPipParams(isPlaying: Boolean, widthPx: Int, heightPx: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isPipSupportedOnDevice()) {
            runCatching {
                setPictureInPictureParams(buildPipParams(isPlaying, widthPx, heightPx))
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(isPlaying: Boolean, widthPx: Int, heightPx: Int): PictureInPictureParams {
        val ratio = computeClampedPipRational(widthPx, heightPx)
        val rewindAction = RemoteAction(
            AndroidIcon.createWithResource(this, R.drawable.ic_media_rewind),
            "Rewind 10s",
            "Rewind 10 seconds",
            PendingIntent.getBroadcast(
                this,
                301,
                Intent(ACTION_PIP_REWIND).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        val playPauseAction = RemoteAction(
            AndroidIcon.createWithResource(
                this,
                if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            ),
            if (isPlaying) "Pause" else "Play",
            if (isPlaying) "Pause video" else "Play video",
            PendingIntent.getBroadcast(
                this,
                302,
                Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        val forwardAction = RemoteAction(
            AndroidIcon.createWithResource(this, R.drawable.ic_media_forward),
            "Forward 10s",
            "Forward 10 seconds",
            PendingIntent.getBroadcast(
                this,
                303,
                Intent(ACTION_PIP_FORWARD).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
            .setActions(listOf(rewindAction, playPauseAction, forwardAction))

        videoSourceRect?.let { rect ->
            if (!rect.isEmpty) {
                builder.setSourceRectHint(rect)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun computeClampedPipRational(width: Int, height: Int): Rational {
        if (width <= 0 || height <= 0) return Rational(16, 9)
        val rawRatio = width.toFloat() / height.toFloat()
        val minRatio = 100f / 239f
        val maxRatio = 239f / 100f
        return when {
            rawRatio < minRatio -> Rational(100, 239)
            rawRatio > maxRatio -> Rational(239, 100)
            else -> Rational(width, height)
        }
    }

    private fun configureSlideTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                R.anim.player_slide_in_bottom,
                R.anim.player_host_stay
            )
            overrideActivityTransition(
                OVERRIDE_TRANSITION_CLOSE,
                R.anim.player_host_stay,
                R.anim.player_slide_out_bottom
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun finishWithSlideDown() {
        finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overridePendingTransition(R.anim.player_host_stay, R.anim.player_slide_out_bottom)
        }
    }

    private fun resolvePlaylistFromIntent(intent: Intent?): VideoPlaylistState? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            return VideoPlaylistBuilder.fromExternalIntent(this, intent)
        }
        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        val entries = intent.getSerializableExtra(EXTRA_PLAYLIST_ENTRIES) as? ArrayList<VideoPlaylistEntry>
        val startIndex = intent.getIntExtra(EXTRA_START_INDEX, 0)
        if (!entries.isNullOrEmpty()) {
            return VideoPlaylistState(
                entries = entries,
                currentIndex = startIndex.coerceIn(0, entries.lastIndex)
            )
        }
        return null
    }

    companion object {
        const val EXTRA_PLAYLIST_ENTRIES = "extra_playlist_entries"
        const val EXTRA_START_INDEX = "extra_start_index"
        const val EXTRA_CLONE_ITEM_ID = "extra_clone_item_id"
        const val EXTRA_RESUME_ACTIVE_SESSION = "extra_resume_active_session"
        const val EXTRA_SKIP_RECENT_RECORD = "extra_skip_recent_record"

        private const val ACTION_PIP_REWIND = "com.animesh.anix.drive.ui.player.pip.REWIND"
        private const val ACTION_PIP_PLAY_PAUSE = "com.animesh.anix.drive.ui.player.pip.PLAY_PAUSE"
        private const val ACTION_PIP_FORWARD = "com.animesh.anix.drive.ui.player.pip.FORWARD"

        fun createIntent(
            context: Context,
            entries: List<VideoPlaylistEntry>,
            startIndex: Int,
            skipRecentRecord: Boolean = false
        ): Intent {
            val boundedStart = startIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
            val maxEntries = 200
            val (windowedEntries, adjustedIndex) = if (entries.size <= maxEntries) {
                entries to boundedStart
            } else {
                val half = maxEntries / 2
                val from = (boundedStart - half).coerceAtLeast(0)
                val to = (from + maxEntries).coerceAtMost(entries.size)
                entries.subList(from, to) to (boundedStart - from)
            }
            return Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_PLAYLIST_ENTRIES, ArrayList(windowedEntries))
                putExtra(EXTRA_START_INDEX, adjustedIndex)
                putExtra(EXTRA_SKIP_RECENT_RECORD, skipRecentRecord)
            }
        }

        fun launch(
            context: Context,
            entries: List<VideoPlaylistEntry>,
            startIndex: Int,
            launcher: ActivityResultLauncher<Intent>? = null,
            skipRecentRecord: Boolean = false
        ) {
            if (entries.isEmpty()) return
            val intent = createIntent(context, entries, startIndex, skipRecentRecord = skipRecentRecord)
            val options = ActivityOptionsCompat.makeCustomAnimation(
                context,
                R.anim.player_slide_in_bottom,
                R.anim.player_host_stay
            )
            if (launcher != null) {
                launcher.launch(intent, options)
            } else {
                if (context !is Activity) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent, options.toBundle())
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun StandaloneVideoPlayerScreen(
    isInPipMode: Boolean,
    isPipSupported: Boolean,
    driveRepository: DriveRepository,
    downloadManager: DownloadManager,
    onSyncPipParams: (Boolean, Int, Int) -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    onRequestEnterPip: () -> Unit,
    onBackExit: () -> Unit,
    onCloneExit: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }
    val activityWindow = activity?.window
    val hostView = LocalView.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()

    val playlistState by VideoPlaybackManager.playlistState.collectAsState()
    val player by VideoPlaybackManager.exoPlayer.collectAsState()
    val playbackStatus by VideoPlaybackManager.status.collectAsState()
    val isBackgroundPlayEnabled by VideoPlaybackManager.isBackgroundPlayEnabled.collectAsState()

    val playerPrefs = remember(context) { VideoPlayerPreferences(context) }
    var themeConfig by remember { mutableStateOf(playerPrefs.load()) }
    val dynamicPrimaryArgb = (MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL)
    val effectiveThemeConfig = remember(themeConfig, dynamicPrimaryArgb) {
        themeConfig.resolvedEffectiveConfig(dynamicPrimaryArgb)
    }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var orientationMode by remember { mutableStateOf(VideoOrientationMode.PORTRAIT) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showSpeedSlider by remember { mutableStateOf(false) }
    var showSubtitleAdjust by remember { mutableStateOf(false) }

    // Close player activity if user taps Cancel in notification while player screen is visible
    LaunchedEffect(Unit) {
        VideoPlaybackManager.closeActivitySignal.collect {
            onBackExit()
        }
    }

    val entry = playlistState.currentEntry
    if (entry == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No playable video found", color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBackExit) { Text("Back") }
            }
        }
        return
    }

    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableIntStateOf(0) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var isDownloadingToDevice by remember(entry.id) { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var activeGestureHud by remember { mutableStateOf<VideoGestureHud?>(null) }
    var statusBadgeText by remember { mutableStateOf<String?>(null) }
    var pinchScale by remember(entry.id) { mutableFloatStateOf(1f) }
    var pinchOffset by remember(entry.id) { mutableStateOf(Offset.Zero) }

    // Live Battery & Clock Telemetry
    var batteryPercent by remember { mutableIntStateOf(100) }
    var isBatteryCharging by remember { mutableStateOf(false) }
    var clockText by remember { mutableStateOf("") }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent ?: return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) {
                    batteryPercent = ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isBatteryCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        val sticky = ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        sticky?.let { receiver.onReceive(context, it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(effectiveThemeConfig.showBatteryTimeOverlay) {
        if (effectiveThemeConfig.showBatteryTimeOverlay) {
            val fmt = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
            while (true) {
                clockText = fmt.format(Date())
                delay(5000L)
            }
        }
    }

    val initialWindowBrightness = remember(activityWindow) {
        activityWindow?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    var userScreenBrightness by remember { mutableStateOf<Float?>(null) }
    val latestUserBrightness by rememberUpdatedState(userScreenBrightness)
    val keepScreenAwake = playbackStatus.isPlaying && !isInPipMode
    val latestKeepScreenAwake by rememberUpdatedState(keepScreenAwake)
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (VideoPlaybackManager.isBackgroundPlayEnabled.value) {
            VideoPlaybackService.startOrUpdate(context)
        }
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission denied; media controls won't appear in shade",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    BackHandler {
        when {
            showThemeSheet -> showThemeSheet = false
            showSpeedSlider -> showSpeedSlider = false
            showSubtitleAdjust -> showSubtitleAdjust = false
            else -> onBackExit()
        }
    }

    // Sync PiP remote action play/pause icon & aspect ratio when playback status updates
    LaunchedEffect(playbackStatus.isPlaying, playbackStatus.videoWidthPx, playbackStatus.videoHeightPx) {
        onSyncPipParams(playbackStatus.isPlaying, playbackStatus.videoWidthPx, playbackStatus.videoHeightPx)
    }

    val shouldHideSystemBars = shouldHidePlayerSystemBars(
        isLandscape = isLandscape,
        isInPipMode = isInPipMode,
        controlsVisible = controlsVisible,
        showThemeSheet = showThemeSheet
    )
    val latestHideSystemBars by rememberUpdatedState(shouldHideSystemBars)

    // Keep screen awake during active video playback so system timeout does not dim brightness
    LaunchedEffect(keepScreenAwake, activityWindow, hostView) {
        applyPlayerKeepScreenOn(
            window = activityWindow,
            hostView = hostView,
            keepOn = keepScreenAwake
        )
    }

    // Hide status & navigation bars in landscape, PiP, or portrait when controls are hidden
    LaunchedEffect(shouldHideSystemBars, userScreenBrightness, activityWindow) {
        applyPlayerSystemBars(
            window = activityWindow,
            hostView = hostView,
            immersive = shouldHideSystemBars
        )
        applyPlayerWindowBrightness(activityWindow, userScreenBrightness)
    }

    DisposableEffect(lifecycleOwner, activityWindow, hostView) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                applyPlayerKeepScreenOn(
                    window = activityWindow,
                    hostView = hostView,
                    keepOn = latestKeepScreenAwake
                )
                applyPlayerSystemBars(
                    window = activityWindow,
                    hostView = hostView,
                    immersive = latestHideSystemBars
                )
                applyPlayerWindowBrightness(activityWindow, latestUserBrightness)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(activityWindow, initialWindowBrightness) {
        onDispose {
            applyPlayerKeepScreenOn(
                window = activityWindow,
                hostView = hostView,
                keepOn = false
            )
            applyPlayerSystemBars(
                window = activityWindow,
                hostView = hostView,
                immersive = false
            )
            activityWindow?.let { window ->
                val attrs = window.attributes
                if (attrs.screenBrightness != initialWindowBrightness) {
                    attrs.screenBrightness = initialWindowBrightness
                    window.attributes = attrs
                }
            }
        }
    }

    LaunchedEffect(controlsVisible, isInPipMode) {
        if (!controlsVisible || isInPipMode) {
            showSpeedSlider = false
            showSubtitleAdjust = false
            if (isInPipMode) showThemeSheet = false
        }
    }

    LaunchedEffect(statusBadgeText) {
        if (statusBadgeText != null) {
            delay(1400)
            statusBadgeText = null
        }
    }

    LaunchedEffect(
        controlsVisible,
        playbackStatus.isPlaying,
        activeGestureHud,
        showThemeSheet,
        showSpeedSlider,
        showSubtitleAdjust,
        isInPipMode
    ) {
        if (
            controlsVisible &&
            playbackStatus.isPlaying &&
            activeGestureHud == null &&
            !showThemeSheet &&
            !showSpeedSlider &&
            !showSubtitleAdjust &&
            !isInPipMode
        ) {
            delay(4000)
            controlsVisible = false
        }
    }

    val displayPositionMs = if (isSeeking) scrubPositionMs else playbackStatus.currentPositionMs
    val displayDurationMs = playbackStatus.durationMs.coerceAtLeast(1)
    val displaySeekFraction = if (isSeeking) {
        scrubFraction
    } else {
        (displayPositionMs.toFloat() / displayDurationMs).coerceIn(0f, 1f)
    }

    val latestPlaybackStatus by rememberUpdatedState(playbackStatus)
    val accentColor = Color(effectiveThemeConfig.resolvedAccentArgb)
    val openExternalAction: () -> Unit = {
        openEntryWithExternalPlayer(
            context = context,
            entry = entry,
            driveRepository = driveRepository,
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .testTag("standalone_video_player_root"),
        contentAlignment = Alignment.Center
    ) {
        if (playbackStatus.isConnecting) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.testTag("video_connecting_indicator")
            ) {
                CircularProgressIndicator(color = accentColor)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Connecting to Drive video stream...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.formattedSize,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9AA0A6)
                )
            }
        } else if (player != null) {
            val activePlayer = player!!
            val targetResizeMode = if (isInPipMode) {
                AspectRatioFrameLayout.RESIZE_MODE_FIT
            } else {
                when (aspectMode) {
                    VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    VideoAspectMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    VideoAspectMode.STRETCH,
                    VideoAspectMode.RATIO_16_9,
                    VideoAspectMode.RATIO_1_1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = if (isInPipMode) {
                    Modifier.fillMaxSize()
                } else {
                    when (aspectMode) {
                        VideoAspectMode.FIT,
                        VideoAspectMode.CROP,
                        VideoAspectMode.STRETCH -> Modifier.fillMaxSize()
                        VideoAspectMode.RATIO_16_9 -> {
                            val targetRatio = 16f / 9f
                            val availW = maxWidth
                            val availH = maxHeight
                            if (availW / availH > targetRatio) {
                                Modifier.height(availH).width(availH * targetRatio)
                            } else {
                                Modifier.width(availW).height(availW / targetRatio)
                            }
                        }
                        VideoAspectMode.RATIO_1_1 -> {
                            val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                            Modifier.size(side)
                        }
                    }
                }

                Box(
                    modifier = frameModifier
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            onVideoBoundsChanged(
                                Rect(
                                    b.left.roundToInt(),
                                    b.top.roundToInt(),
                                    b.right.roundToInt(),
                                    b.bottom.roundToInt()
                                )
                            )
                        }
                        .graphicsLayer {
                            scaleX = if (isInPipMode) 1f else pinchScale
                            scaleY = if (isInPipMode) 1f else pinchScale
                            translationX = if (isInPipMode) 0f else pinchOffset.x
                            translationY = if (isInPipMode) 0f else pinchOffset.y
                        }
                ) {
                    key(activePlayer) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    keepScreenOn = keepScreenAwake
                                    resizeMode = targetResizeMode
                                    setShutterBackgroundColor(AndroidColor.BLACK)
                                    setBackgroundColor(AndroidColor.BLACK)
                                    applyTransparentSubtitleStyling(
                                        subtitleView = subtitleView,
                                        subtitleScale = themeConfig.sanitizedSubtitleScale,
                                        subtitleBottomFraction = themeConfig.sanitizedSubtitleBottomFraction,
                                        containerHeightPx = containerSize.height
                                    )
                                    this.player = activePlayer
                                }
                            },
                            update = { pv ->
                                if (pv.keepScreenOn != keepScreenAwake) {
                                    pv.keepScreenOn = keepScreenAwake
                                }
                                if (pv.player !== activePlayer) {
                                    pv.player = activePlayer
                                }
                                if (pv.resizeMode != targetResizeMode) {
                                    pv.resizeMode = targetResizeMode
                                }
                                applyTransparentSubtitleStyling(
                                    subtitleView = pv.subtitleView,
                                    subtitleScale = themeConfig.sanitizedSubtitleScale,
                                    subtitleBottomFraction = themeConfig.sanitizedSubtitleBottomFraction,
                                    containerHeightPx = containerSize.height
                                )
                            },
                            onRelease = { pv ->
                                // Only detach UI surface; service owns ExoPlayer when BG is enabled
                                pv.player = null
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (!isInPipMode) {
                var lastSingleTapMs by remember { mutableLongStateOf(0L) }
                var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }

                // Unified Gesture Surface:
                // 1-Tap HUD toggle | 2-Tap Play/Pause | Hold Left/Right 2x Reverse/Forward
                // Horizontal Seek | Left Brightness | Right Volume | 2-Finger Pinch Zoom
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activePlayer, containerSize, activityWindow) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startPos = down.position
                                var totalDx = 0f
                                var totalDy = 0f
                                var mode = StandaloneTouchMode.NONE
                                var moved = false
                                var isMultiTouchZoom = false
                                var isHoldActive = false
                                var holdWasForward = true
                                var preHoldSpeed = latestPlaybackStatus.playbackSpeed
                                var holdJob: Job? = null
                                var reverseScrubJob: Job? = null

                                var seekStartMs = latestPlaybackStatus.currentPositionMs.toLong()
                                var targetSeekMs = seekStartMs
                                var lastLiveScrubDispatchAt = 0L
                                var lastLiveScrubTargetMs = seekStartMs
                                var brightnessStart = latestUserBrightness
                                    ?: readPlayerWindowBrightness(context, activityWindow)
                                val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                                var volumeStart = audioManager?.let {
                                    it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                } ?: 0.5f
                                var lastVolStep = -1

                                holdJob = scope.launch {
                                    delay(320L)
                                    if (!moved && !isMultiTouchZoom && mode == StandaloneTouchMode.NONE) {
                                        isHoldActive = true
                                        pendingSingleTapJob?.cancel()
                                        controlsVisible = false
                                        showSpeedSlider = false
                                        showSubtitleAdjust = false
                                        showThemeSheet = false
                                        holdWasForward = startPos.x >= containerSize.width / 2f
                                        if (holdWasForward) {
                                            preHoldSpeed = latestPlaybackStatus.playbackSpeed
                                            if (!activePlayer.isPlaying) {
                                                activePlayer.play()
                                            }
                                            VideoPlaybackManager.setPlaybackSpeed(2.0f)
                                            activeGestureHud = VideoGestureHud.HoldSpeed(
                                                isForward = true,
                                                speedText = "2.0x"
                                            )
                                        } else {
                                            activeGestureHud = VideoGestureHud.HoldSpeed(
                                                isForward = false,
                                                speedText = "2.0x"
                                            )
                                            reverseScrubJob = scope.launch {
                                                while (true) {
                                                    VideoPlaybackManager.seekBy(-600L, exactReverseStep = true)
                                                    delay(200L)
                                                }
                                            }
                                        }
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        if (pressed.size >= 2) {
                                            holdJob.cancel()
                                            reverseScrubJob?.cancel()
                                            if (isHoldActive && holdWasForward) {
                                                VideoPlaybackManager.setPlaybackSpeed(preHoldSpeed)
                                            }
                                            isHoldActive = false
                                            if (!isMultiTouchZoom) {
                                                isMultiTouchZoom = true
                                                if (mode == StandaloneTouchMode.SEEK) isSeeking = false
                                                mode = StandaloneTouchMode.NONE
                                            }
                                            val zoomDelta = event.calculateZoom()
                                            val panDelta = event.calculatePan()
                                            if (zoomDelta != 1f || panDelta != Offset.Zero) {
                                                val nextScale = (pinchScale * zoomDelta).coerceIn(1f, 4f)
                                                pinchScale = nextScale
                                                if (nextScale > 1.01f) {
                                                    val maxOffX = (containerSize.width * (nextScale - 1f)) / 2f
                                                    val maxOffY = (containerSize.height * (nextScale - 1f)) / 2f
                                                    pinchOffset = Offset(
                                                        x = (pinchOffset.x + panDelta.x).coerceIn(-maxOffX, maxOffX),
                                                        y = (pinchOffset.y + panDelta.y).coerceIn(-maxOffY, maxOffY)
                                                    )
                                                } else {
                                                    pinchOffset = Offset.Zero
                                                }
                                                activeGestureHud = VideoGestureHud.Zoom((nextScale * 100f).roundToInt())
                                            }
                                            event.changes.forEach { it.consume() }
                                            moved = true
                                            continue
                                        }

                                        if (isMultiTouchZoom) {
                                            continue
                                        }

                                        val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                                        val delta = change.positionChange()
                                        totalDx += delta.x
                                        totalDy += delta.y

                                        if (isHoldActive) {
                                            // Keep consuming slight finger jitter while holding 2x forward/reverse
                                            change.consume()
                                            continue
                                        }

                                        if (mode == StandaloneTouchMode.NONE) {
                                            val moveDist = hypot(totalDx, totalDy)
                                            if (moveDist > touchSlop) {
                                                holdJob.cancel()
                                                moved = true
                                                mode = if (abs(totalDx) > abs(totalDy)) {
                                                    isSeeking = true
                                                    seekStartMs = activePlayer.currentPosition.coerceAtLeast(0L)
                                                    targetSeekMs = seekStartMs
                                                    lastLiveScrubTargetMs = seekStartMs
                                                    lastLiveScrubDispatchAt = 0L
                                                    VideoPlaybackManager.beginScrub(isLocalOffline = !entry.isDriveItem)
                                                    StandaloneTouchMode.SEEK
                                                } else if (startPos.x < containerSize.width / 2f) {
                                                    brightnessStart = latestUserBrightness
                                                        ?: readPlayerWindowBrightness(context, activityWindow)
                                                    StandaloneTouchMode.BRIGHTNESS
                                                } else {
                                                    volumeStart = audioManager?.let {
                                                        it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                                    } ?: 0.5f
                                                    StandaloneTouchMode.VOLUME
                                                }
                                            }
                                        }

                                        if (mode != StandaloneTouchMode.NONE) {
                                            change.consume()
                                            val totalDurMs = latestPlaybackStatus.durationMs.toLong().coerceAtLeast(1L)
                                            when (mode) {
                                                StandaloneTouchMode.SEEK -> {
                                                    val widthPx = containerSize.width.coerceAtLeast(1).toFloat()
                                                    val scrubSpanMs = min(totalDurMs, 90_000L)
                                                    val deltaMs = ((totalDx / widthPx) * scrubSpanMs).toLong()
                                                    targetSeekMs = (seekStartMs + deltaMs).coerceIn(0L, totalDurMs)
                                                    scrubPositionMs = targetSeekMs.toInt()
                                                    scrubFraction = (targetSeekMs.toFloat() / totalDurMs).coerceIn(0f, 1f)
                                                    if (!entry.isDriveItem) {
                                                        val nowMs = android.os.SystemClock.uptimeMillis()
                                                        if (nowMs - lastLiveScrubDispatchAt >= 50L && abs(targetSeekMs - lastLiveScrubTargetMs) >= 100L) {
                                                            lastLiveScrubDispatchAt = nowMs
                                                            lastLiveScrubTargetMs = targetSeekMs
                                                            VideoPlaybackManager.scrubTo(targetSeekMs)
                                                        }
                                                    }
                                                    activeGestureHud = VideoGestureHud.Seek(
                                                        targetMs = targetSeekMs,
                                                        deltaMs = targetSeekMs - seekStartMs,
                                                        durationMs = totalDurMs
                                                    )
                                                }
                                                StandaloneTouchMode.BRIGHTNESS -> {
                                                    val heightPx = (containerSize.height * 0.7f).coerceAtLeast(1f)
                                                    val nextBrightness = (brightnessStart - totalDy / heightPx).coerceIn(0.01f, 1f)
                                                    userScreenBrightness = nextBrightness
                                                    applyPlayerWindowBrightness(activityWindow, nextBrightness)
                                                    activeGestureHud = VideoGestureHud.Brightness(
                                                        percent = (nextBrightness * 100f).roundToInt().coerceIn(1, 100)
                                                    )
                                                }
                                                StandaloneTouchMode.VOLUME -> {
                                                    val heightPx = (containerSize.height * 0.7f).coerceAtLeast(1f)
                                                    val nextVolFrac = (volumeStart - totalDy / heightPx).coerceIn(0f, 1f)
                                                    val step = (nextVolFrac * maxVol).roundToInt().coerceIn(0, maxVol)
                                                    if (step != lastVolStep) {
                                                        lastVolStep = step
                                                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
                                                    }
                                                    activeGestureHud = VideoGestureHud.Volume(
                                                        percent = (nextVolFrac * 100f).roundToInt().coerceIn(0, 100)
                                                    )
                                                }
                                                StandaloneTouchMode.NONE -> Unit
                                            }
                                        }
                                    }
                                } finally {
                                    holdJob.cancel()
                                    reverseScrubJob?.cancel()
                                    if (isHoldActive && holdWasForward) {
                                        VideoPlaybackManager.setPlaybackSpeed(preHoldSpeed)
                                    }
                                }

                                when {
                                    isHoldActive -> activeGestureHud = null
                                    isMultiTouchZoom -> activeGestureHud = null
                                    mode == StandaloneTouchMode.SEEK -> {
                                        VideoPlaybackManager.endScrub(targetSeekMs)
                                        isSeeking = false
                                        activeGestureHud = null
                                    }
                                    mode == StandaloneTouchMode.BRIGHTNESS || mode == StandaloneTouchMode.VOLUME -> {
                                        activeGestureHud = null
                                    }
                                    mode == StandaloneTouchMode.NONE && !moved -> {
                                        val now = System.currentTimeMillis()
                                        if (now - lastSingleTapMs <= 260L) {
                                            pendingSingleTapJob?.cancel()
                                            lastSingleTapMs = 0L
                                            val wasPlaying = activePlayer.isPlaying
                                            VideoPlaybackManager.togglePlayPause(context)
                                            activeGestureHud = VideoGestureHud.DoubleTapToggle(isNowPlaying = !wasPlaying)
                                            scope.launch {
                                                delay(650L)
                                                if (activeGestureHud is VideoGestureHud.DoubleTapToggle) {
                                                    activeGestureHud = null
                                                }
                                            }
                                        } else {
                                            lastSingleTapMs = now
                                            pendingSingleTapJob?.cancel()
                                            pendingSingleTapJob = scope.launch {
                                                delay(270L)
                                                controlsVisible = !controlsVisible
                                            }
                                        }
                                    }
                                }
                            }
                        }
                )
            }
        } else {
            val errorInfo = playbackStatus.errorInfo
                ?: VideoPlaybackErrorClassifier.classify(null, playbackStatus.errorMessage)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                VideoErrorCard(
                    errorInfo = errorInfo,
                    showExternalOpenButton = entry.showExternalOpenButton,
                    onOpenExternal = openExternalAction
                )
            }
        }

        // Centered Buffering Indicator (suppressed during instant offline scrubbing)
        if (!playbackStatus.isConnecting &&
            playbackStatus.isBuffering &&
            playbackStatus.errorMessage == null &&
            !(playbackStatus.isLocalOffline && isSeeking)
        ) {
            val spinnerBoxSize = if (isInPipMode) 40.dp else 64.dp
            val spinnerStrokeSize = if (isInPipMode) 22.dp else 36.dp
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = CircleShape,
                modifier = Modifier
                    .size(spinnerBoxSize)
                    .align(Alignment.Center)
                    .testTag("video_buffering_indicator")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = accentColor,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(spinnerStrokeSize)
                    )
                }
            }
        }

        if (!isInPipMode) {
            // Battery & Time Overlay (shown during unobscured playback OR live preview while editing Theme)
            val showOverlayNow = effectiveThemeConfig.showBatteryTimeOverlay && (!controlsVisible || showThemeSheet)
            AnimatedVisibility(
                visible = showOverlayNow,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(
                        if (effectiveThemeConfig.batteryOverlayPlacement == OverlayPlacement.TOP) {
                            Alignment.TopCenter
                        } else {
                            Alignment.BottomCenter
                        }
                    )
                    .fillMaxWidth()
            ) {
                BatteryTimeOverlayBar(
                    currentPositionMs = displayPositionMs,
                    durationMs = displayDurationMs,
                    clockText = clockText,
                    batteryPercent = batteryPercent,
                    isCharging = isBatteryCharging,
                    themeConfig = effectiveThemeConfig,
                    isLandscape = isLandscape
                )
            }

            // Active Gesture HUD (Brightness / Volume / Seek / Zoom / DoubleTap / 2x Hold)
            activeGestureHud?.let { hud ->
                VideoGestureHudOverlay(
                    hud = hud,
                    themeConfig = effectiveThemeConfig,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Transient Status Badge
            statusBadgeText?.let { badge ->
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("video_status_badge")
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Subtle software decoder fallback pill while retrying automatically
            playbackStatus.fallbackNotice?.let { notice ->
                if (!playbackStatus.isBuffering && playbackStatus.errorMessage == null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .testTag("video_fallback_notice")
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Playback error overlay (clean human-readable card)
            if (player != null && playbackStatus.errorMessage != null) {
                val errorInfo = playbackStatus.errorInfo
                    ?: VideoPlaybackErrorClassifier.classify(null, playbackStatus.errorMessage)
                VideoErrorCard(
                    errorInfo = errorInfo,
                    showExternalOpenButton = entry.showExternalOpenButton,
                    onOpenExternal = openExternalAction,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            val trackCounter = if (playlistState.entries.size > 1) {
                " • ${playlistState.currentIndex + 1}/${playlistState.entries.size}"
            } else {
                ""
            }
            val originTag = when (entry.launchOrigin) {
                VideoLaunchOrigin.DRIVE -> "VIDEO"
                VideoLaunchOrigin.DOWNLOADS -> "DOWNLOADS"
                VideoLaunchOrigin.EXTERNAL_FILE -> "LOCAL"
            }
            val subtitle = "${entry.formattedSize} • $originTag • ${playbackStatus.decoderMode.label}$trackCounter"

            ThemedPlayerControlsOverlay(
                state = PlayerControlsOverlayState(
                    controlsVisible = controlsVisible,
                    title = entry.name,
                    subtitle = subtitle,
                    isDriveItem = entry.isDriveItem,
                    showExternalOpen = entry.showExternalOpenButton,
                    canDownload = entry.canDownload,
                    isDownloadingToDevice = isDownloadingToDevice,
                    audioTracks = playbackStatus.audioTrackRefs.map { VideoTrackChoice(it.index.toString(), it.label, it.selected) },
                    subtitleTracks = playbackStatus.subtitleTrackRefs.map { VideoTrackChoice(it.index.toString(), it.label, it.selected) },
                    isMuted = playbackStatus.isMuted,
                    isBackgroundPlayEnabled = isBackgroundPlayEnabled,
                    orientationMode = orientationMode,
                    currentPositionMs = displayPositionMs,
                    durationMs = displayDurationMs,
                    seekFraction = displaySeekFraction,
                    isPlaying = playbackStatus.isPlaying,
                    isLandscape = isLandscape,
                    hasPrevious = playlistState.hasPrevious,
                    hasNext = playlistState.hasNext,
                    networkSpeedBps = playbackStatus.networkSpeedBps,
                    playbackSpeed = playbackStatus.playbackSpeed,
                    showSpeedSlider = showSpeedSlider,
                    showSubtitleAdjust = showSubtitleAdjust,
                    isPipSupported = isPipSupported,
                    decoderMode = playbackStatus.decoderMode,
                    aspectMode = aspectMode,
                    themeConfig = effectiveThemeConfig
                ),
                callbacks = PlayerControlsOverlayCallbacks(
                    onBackClick = onBackExit,
                    onOpenExternal = openExternalAction,
                    onDownloadClick = {
                        if (!isDownloadingToDevice && entry.isDriveItem && entry.canDownload) {
                            isDownloadingToDevice = true
                            downloadManager.enqueueInBackground(entry.toDriveItem())
                            Toast.makeText(context, "Downloading ${entry.name}", Toast.LENGTH_SHORT).show()
                            scope.launch {
                                delay(900)
                                isDownloadingToDevice = false
                            }
                        }
                    },
                    onCloneClick = {
                        if (entry.isDriveItem) {
                            onCloneExit(entry.id)
                        }
                    },
                    onSelectAudioTrack = { listIndex -> VideoPlaybackManager.selectAudioTrack(listIndex) },
                    onSelectSubtitleTrack = { listIndex -> VideoPlaybackManager.selectSubtitleTrack(listIndex) },
                    onToggleSubtitleAdjust = {
                        val next = !showSubtitleAdjust
                        showSubtitleAdjust = next
                        if (next) {
                            showSpeedSlider = false
                            showThemeSheet = false
                        }
                    },
                    onToggleMute = { VideoPlaybackManager.toggleMute() },
                    onToggleBackgroundPlay = {
                        val nextEnabled = !isBackgroundPlayEnabled
                        if (nextEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        VideoPlaybackManager.setBackgroundPlayEnabled(context, nextEnabled)
                        statusBadgeText = if (nextEnabled) "Background Play: On" else "Background Play: Off"
                    },
                    onCycleOrientation = {
                        val nextMode = orientationMode.next()
                        orientationMode = nextMode
                        activity?.requestedOrientation = when (nextMode) {
                            VideoOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            VideoOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            VideoOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                        }
                        statusBadgeText = "Orientation: ${nextMode.label}"
                    },
                    onSeekChange = { fraction ->
                        if (!isSeeking) {
                            VideoPlaybackManager.beginScrub(isLocalOffline = !entry.isDriveItem)
                        }
                        isSeeking = true
                        scrubFraction = fraction
                        val nextPosMs = (fraction * displayDurationMs).toLong()
                        scrubPositionMs = nextPosMs.toInt()
                        if (!entry.isDriveItem) {
                            VideoPlaybackManager.scrubTo(nextPosMs)
                        }
                    },
                    onSeekFinished = {
                        VideoPlaybackManager.endScrub(scrubPositionMs.toLong())
                        isSeeking = false
                    },
                    onPreviousClick = { VideoPlaybackManager.previousTrack(context, driveRepository) },
                    onRewindClick = { VideoPlaybackManager.seekBy(-10_000L) },
                    onTogglePlayPause = { VideoPlaybackManager.togglePlayPause(context) },
                    onForwardClick = { VideoPlaybackManager.seekBy(10_000L) },
                    onNextClick = { VideoPlaybackManager.nextTrack(context, driveRepository) },
                    onSpeedChange = { newSpeed -> VideoPlaybackManager.setPlaybackSpeed(newSpeed) },
                    onResetSpeed = { VideoPlaybackManager.setPlaybackSpeed(1.0f) },
                    onDismissSpeed = { showSpeedSlider = false },
                    onSubtitleScaleChange = { nextScale ->
                        val updated = themeConfig.copy(subtitleScale = nextScale.coerceIn(0.5f, 2.2f))
                        themeConfig = updated
                        playerPrefs.saveThemeConfig(updated)
                    },
                    onSubtitleBottomFractionChange = { nextBottom ->
                        val updated = themeConfig.copy(subtitleBottomFraction = nextBottom.coerceIn(0.02f, 0.55f))
                        themeConfig = updated
                        playerPrefs.saveThemeConfig(updated)
                    },
                    onResetSubtitle = {
                        val updated = themeConfig.copy(subtitleScale = 1.0f, subtitleBottomFraction = 0.08f)
                        themeConfig = updated
                        playerPrefs.saveThemeConfig(updated)
                    },
                    onDismissSubtitle = { showSubtitleAdjust = false },
                    onToggleSpeedSlider = {
                        val next = !showSpeedSlider
                        showSpeedSlider = next
                        if (next) {
                            showSubtitleAdjust = false
                            showThemeSheet = false
                        }
                    },
                    onEnterPip = {
                        showSpeedSlider = false
                        showSubtitleAdjust = false
                        showThemeSheet = false
                        onRequestEnterPip()
                    },
                    onToggleDecoder = {
                        val nextDecoder = playbackStatus.decoderMode.toggled()
                        val updated = themeConfig.copy(decoderMode = nextDecoder)
                        themeConfig = updated
                        playerPrefs.saveDecoderMode(nextDecoder)
                        VideoPlaybackManager.switchDecoderMode(context, nextDecoder, driveRepository)
                        statusBadgeText = "Decoder: ${nextDecoder.label}"
                    },
                    onCycleAspectMode = {
                        val nextMode = aspectMode.next()
                        aspectMode = nextMode
                        pinchScale = 1f
                        pinchOffset = Offset.Zero
                        statusBadgeText = "Aspect: ${nextMode.label}"
                    },
                    onOpenThemeSheet = {
                        showSpeedSlider = false
                        showSubtitleAdjust = false
                        showThemeSheet = true
                    }
                )
            )

            // Scrollable Theme & HUD Customizer Sheet
            AnimatedVisibility(
                visible = showThemeSheet,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                VideoPlayerThemeSheet(
                    config = themeConfig,
                    onConfigChange = { updated ->
                        themeConfig = updated
                        playerPrefs.saveThemeConfig(updated)
                    },
                    onReset = {
                        val defaults = VideoPlayerThemeConfig(
                            decoderMode = themeConfig.decoderMode,
                            subtitleScale = themeConfig.subtitleScale,
                            subtitleBottomFraction = themeConfig.subtitleBottomFraction
                        )
                        themeConfig = defaults
                        playerPrefs.saveThemeConfig(defaults)
                    },
                    onDismiss = { showThemeSheet = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

internal fun shouldHidePlayerSystemBars(
    isLandscape: Boolean,
    isInPipMode: Boolean,
    controlsVisible: Boolean,
    showThemeSheet: Boolean
): Boolean = isLandscape || isInPipMode || (!controlsVisible && !showThemeSheet)

private fun applyPlayerSystemBars(
    window: Window?,
    hostView: android.view.View,
    immersive: Boolean
) {
    window ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val cutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (window.attributes.layoutInDisplayCutoutMode != cutoutMode) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = cutoutMode
            }
        }
    }
    val targetView = window.peekDecorView() ?: hostView
    val controller = WindowCompat.getInsetsController(window, targetView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.isAppearanceLightStatusBars = false
    controller.isAppearanceLightNavigationBars = false
    if (immersive) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

private fun applyPlayerKeepScreenOn(
    window: Window?,
    hostView: android.view.View,
    keepOn: Boolean
) {
    if (hostView.keepScreenOn != keepOn) {
        hostView.keepScreenOn = keepOn
    }
    window ?: return
    if (keepOn) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

private fun applyPlayerWindowBrightness(
    window: Window?,
    brightness: Float?
) {
    window ?: return
    brightness ?: return
    val clamped = brightness.coerceIn(0.01f, 1f)
    val attrs = window.attributes
    if (abs(attrs.screenBrightness - clamped) > 0.001f) {
        attrs.screenBrightness = clamped
        window.attributes = attrs
    }
}

private fun readPlayerWindowBrightness(context: Context, window: Window?): Float {
    val windowVal = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    if (windowVal in 0f..1f) return windowVal.coerceIn(0.01f, 1f)
    return runCatching {
        val sysVal = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        (sysVal / 255f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.5f)
}

private fun openEntryWithExternalPlayer(
    context: Context,
    entry: VideoPlaylistEntry,
    driveRepository: DriveRepository,
    scope: CoroutineScope
) {
    if (!entry.isDriveItem && !entry.localUriString.isNullOrBlank()) {
        runCatching {
            val uri = Uri.parse(entry.localUriString)
            val resolvedMime = entry.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(entry.name.substringAfterLast('.', "").lowercase(Locale.ROOT))
                ?: "video/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with..."))
        }.onFailure {
            Toast.makeText(context, "No external video player found", Toast.LENGTH_SHORT).show()
        }
        return
    }

    val safeName = DriveWorkspaceExport.sanitizeFileName(entry.name)
    val cacheFile = File(context.cacheDir, "viewer_cache/${entry.targetOrSelfId}/$safeName")

    fun launchCachedFile(file: File) {
        runCatching {
            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val extMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT))
            val mime = extMime?.takeIf { it != "application/octet-stream" }
                ?: entry.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                ?: "video/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with..."))
        }.onFailure {
            Toast.makeText(context, "No external video player found", Toast.LENGTH_SHORT).show()
        }
    }

    if (cacheFile.exists()) {
        launchCachedFile(cacheFile)
    } else {
        Toast.makeText(context, "Preparing video for external player...", Toast.LENGTH_SHORT).show()
        scope.launch {
            val res = driveRepository.downloadFileToTemp(
                fileId = entry.targetOrSelfId,
                fileName = entry.name,
                mimeType = entry.mimeType,
                shortcutTargetMimeType = entry.shortcutTargetMimeType,
                workerId = entry.workerId,
                workerBaseUrl = entry.workerBaseUrl,
                workerNodeIndex = entry.workerNodeIndex
            )
            if (res.isSuccess) {
                launchCachedFile(res.getOrThrow())
            } else {
                Toast.makeText(context, "Failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}

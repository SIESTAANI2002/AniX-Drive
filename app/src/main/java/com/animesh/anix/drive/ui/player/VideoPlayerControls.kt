package com.animesh.anix.drive.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop169
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FeaturedVideo
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.SettingsOverscan
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.West
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SpeakerNotes
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

data class VideoTrackChoice(
    val id: String,
    val name: String,
    val selected: Boolean
)

sealed class VideoGestureHud {
    data class Seek(val targetMs: Long, val deltaMs: Long, val durationMs: Long) : VideoGestureHud()
    data class Brightness(val percent: Int) : VideoGestureHud()
    data class Volume(val percent: Int) : VideoGestureHud()
    data class Zoom(val percent: Int) : VideoGestureHud()
    data class HoldSpeed(val isForward: Boolean, val speedText: String) : VideoGestureHud()
    data class DoubleTapToggle(val isNowPlaying: Boolean) : VideoGestureHud()
}

internal data class ResolvedPlayerIcons(
    val back: ImageVector,
    val movie: ImageVector,
    val openExternal: ImageVector,
    val download: ImageVector,
    val cloudSync: ImageVector,
    val headphones: ImageVector,
    val subtitles: ImageVector,
    val volumeUp: ImageVector,
    val volumeOff: ImageVector,
    val backgroundPlay: ImageVector,
    val portrait: ImageVector,
    val landscape: ImageVector,
    val autoRotate: ImageVector,
    val subtitleSize: ImageVector,
    val speed: ImageVector,
    val pip: ImageVector,
    val decoderChip: ImageVector,
    val aspect: ImageVector,
    val palette: ImageVector,
    val prev: ImageVector,
    val rewind: ImageVector,
    val play: ImageVector,
    val pause: ImageVector,
    val forward: ImageVector,
    val next: ImageVector
)

internal fun resolvePlayerIcons(style: PlayerIconStyle): ResolvedPlayerIcons = when (style) {
    PlayerIconStyle.CLASSIC -> ResolvedPlayerIcons(
        back = Icons.AutoMirrored.Filled.ArrowBack,
        movie = Icons.Filled.Movie,
        openExternal = Icons.Filled.OpenInNew,
        download = Icons.Filled.Download,
        cloudSync = Icons.Filled.CloudSync,
        headphones = Icons.Filled.Headphones,
        subtitles = Icons.Filled.Subtitles,
        volumeUp = Icons.Filled.VolumeUp,
        volumeOff = Icons.Filled.VolumeOff,
        backgroundPlay = Icons.Filled.GraphicEq,
        portrait = Icons.Filled.StayCurrentPortrait,
        landscape = Icons.Filled.StayCurrentLandscape,
        autoRotate = Icons.Filled.ScreenRotation,
        subtitleSize = Icons.Filled.FormatSize,
        speed = Icons.Filled.Speed,
        pip = Icons.Filled.PictureInPictureAlt,
        decoderChip = Icons.Filled.Memory,
        aspect = Icons.Filled.AspectRatio,
        palette = Icons.Filled.Palette,
        prev = Icons.Filled.SkipPrevious,
        rewind = Icons.Filled.FastRewind,
        play = Icons.Filled.PlayArrow,
        pause = Icons.Filled.Pause,
        forward = Icons.Filled.FastForward,
        next = Icons.Filled.SkipNext
    )
    PlayerIconStyle.CINEMA_10S -> ResolvedPlayerIcons(
        back = Icons.Filled.ArrowBackIosNew,
        movie = Icons.Filled.Theaters,
        openExternal = Icons.Filled.Launch,
        download = Icons.Filled.FileDownload,
        cloudSync = Icons.Filled.Sync,
        headphones = Icons.Filled.SurroundSound,
        subtitles = Icons.Filled.ClosedCaption,
        volumeUp = Icons.Filled.Campaign,
        volumeOff = Icons.Filled.VolumeOff,
        backgroundPlay = Icons.Filled.Equalizer,
        portrait = Icons.Filled.PhoneAndroid,
        landscape = Icons.Rounded.CropLandscape,
        autoRotate = Icons.Outlined.Autorenew,
        subtitleSize = Icons.Filled.TextFields,
        speed = Icons.Filled.SlowMotionVideo,
        pip = Icons.Filled.FeaturedVideo,
        decoderChip = Icons.Filled.DeveloperBoard,
        aspect = Icons.Filled.CropFree,
        palette = Icons.Filled.Brush,
        prev = Icons.Filled.FirstPage,
        rewind = Icons.Filled.Replay10,
        play = Icons.Filled.PlayCircle,
        pause = Icons.Filled.PauseCircle,
        forward = Icons.Filled.Forward10,
        next = Icons.Filled.LastPage
    )
    PlayerIconStyle.MINIMAL_LINE -> ResolvedPlayerIcons(
        back = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        movie = Icons.Filled.LiveTv,
        openExternal = Icons.AutoMirrored.Rounded.ExitToApp,
        download = Icons.Filled.SaveAlt,
        cloudSync = Icons.Outlined.Backup,
        headphones = Icons.Filled.Hearing,
        subtitles = Icons.Outlined.SpeakerNotes,
        volumeUp = Icons.Filled.VolumeDown,
        volumeOff = Icons.Filled.VolumeMute,
        backgroundPlay = Icons.Filled.MusicNote,
        portrait = Icons.Filled.CropPortrait,
        landscape = Icons.Filled.Crop169,
        autoRotate = Icons.Filled.Sync,
        subtitleSize = Icons.Filled.Height,
        speed = Icons.Filled.ShutterSpeed,
        pip = Icons.Filled.FilterNone,
        decoderChip = Icons.Filled.Dns,
        aspect = Icons.Filled.SettingsOverscan,
        palette = Icons.Filled.ColorLens,
        prev = Icons.Filled.SkipPrevious,
        rewind = Icons.Filled.Replay,
        play = Icons.Outlined.PlayCircle,
        pause = Icons.Outlined.PauseCircle,
        forward = Icons.Filled.Forward5,
        next = Icons.Filled.SkipNext
    )
    PlayerIconStyle.TECH_STUDIO -> ResolvedPlayerIcons(
        back = Icons.Filled.West,
        movie = Icons.Filled.VideoLibrary,
        openExternal = Icons.Filled.Cast,
        download = Icons.Filled.CloudDownload,
        cloudSync = Icons.Filled.CloudUpload,
        headphones = Icons.Filled.Equalizer,
        subtitles = Icons.Outlined.ChatBubbleOutline,
        volumeUp = Icons.Filled.VolumeUp,
        volumeOff = Icons.Filled.VolumeOff,
        backgroundPlay = Icons.Filled.Radio,
        portrait = Icons.Filled.TabletAndroid,
        landscape = Icons.Filled.Monitor,
        autoRotate = Icons.Filled.Loop,
        subtitleSize = Icons.Filled.FormatSize,
        speed = Icons.Filled.AvTimer,
        pip = Icons.Filled.PictureInPicture,
        decoderChip = Icons.Filled.SettingsInputComponent,
        aspect = Icons.Filled.Fullscreen,
        palette = Icons.Filled.Tune,
        prev = Icons.Filled.FirstPage,
        rewind = Icons.Filled.Replay5,
        play = Icons.Filled.PlayArrow,
        pause = Icons.Filled.Pause,
        forward = Icons.Filled.Forward5,
        next = Icons.Filled.LastPage
    )
    PlayerIconStyle.RETRO_BOLD -> ResolvedPlayerIcons(
        back = Icons.AutoMirrored.Rounded.Reply,
        movie = Icons.Filled.LocalMovies,
        openExternal = Icons.Filled.PresentToAll,
        download = Icons.Filled.Download,
        cloudSync = Icons.Filled.CloudDone,
        headphones = Icons.Filled.SurroundSound,
        subtitles = Icons.Filled.ClosedCaption,
        volumeUp = Icons.Filled.Campaign,
        volumeOff = Icons.Filled.VolumeOff,
        backgroundPlay = Icons.Filled.MusicNote,
        portrait = Icons.Filled.Smartphone,
        landscape = Icons.Filled.Tv,
        autoRotate = Icons.Filled.Cached,
        subtitleSize = Icons.Filled.TextFields,
        speed = Icons.Filled.Bolt,
        pip = Icons.Filled.FeaturedVideo,
        decoderChip = Icons.Filled.SdCard,
        aspect = Icons.Filled.ZoomOutMap,
        palette = Icons.Filled.InvertColors,
        prev = Icons.Filled.SkipPrevious,
        rewind = Icons.Filled.Replay10,
        play = Icons.Filled.PlayArrow,
        pause = Icons.Filled.Pause,
        forward = Icons.Filled.Forward10,
        next = Icons.Filled.SkipNext
    )
}

internal fun resolveBarShape(
    buttonStyle: PlayerTopBarButtonStyle,
    defaultPillCorner: Dp = 18.dp,
    circularWhenPill: Boolean = false
): Shape = when (buttonStyle) {
    PlayerTopBarButtonStyle.PILL -> if (circularWhenPill) CircleShape else RoundedCornerShape(defaultPillCorner)
    PlayerTopBarButtonStyle.FLAT -> RoundedCornerShape(defaultPillCorner)
    PlayerTopBarButtonStyle.OUTLINED -> RoundedCornerShape(14.dp)
    PlayerTopBarButtonStyle.SHARP_BOX -> RoundedCornerShape(4.dp)
    PlayerTopBarButtonStyle.ACCENT_TINT -> if (circularWhenPill) RoundedCornerShape(14.dp) else RoundedCornerShape(defaultPillCorner)
}

internal fun resolveBarContainerColor(
    buttonStyle: PlayerTopBarButtonStyle,
    opacity: Float,
    highlighted: Boolean = false,
    accent: Color = Color.White
): Color {
    if (highlighted) return accent.copy(alpha = 0.94f)
    return when (buttonStyle) {
        PlayerTopBarButtonStyle.PILL -> Color.Black.copy(alpha = opacity)
        PlayerTopBarButtonStyle.FLAT -> Color.Transparent
        PlayerTopBarButtonStyle.OUTLINED -> Color(0xFF0C1018).copy(alpha = (opacity * 0.45f).coerceIn(0.08f, 0.55f))
        PlayerTopBarButtonStyle.SHARP_BOX -> Color(0xFF0A0D12).copy(alpha = (0.18f + opacity * 0.72f).coerceIn(0.18f, 0.90f))
        PlayerTopBarButtonStyle.ACCENT_TINT -> accent.copy(alpha = (0.18f + opacity * 0.34f).coerceIn(0.16f, 0.52f))
    }
}

internal fun resolveBarBorder(
    borderStyle: PlayerTopBarBorderStyle,
    buttonStyle: PlayerTopBarButtonStyle,
    accent: Color,
    highlighted: Boolean = false
): BorderStroke? {
    if (highlighted) {
        val contrastEdge = if (accent.luminance() > 0.55f) Color.Black.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.80f)
        return BorderStroke(1.5.dp, contrastEdge)
    }
    return when (borderStyle) {
        PlayerTopBarBorderStyle.NONE -> null
        PlayerTopBarBorderStyle.SUBTLE -> BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
        PlayerTopBarBorderStyle.ACCENT -> BorderStroke(1.5.dp, accent.copy(alpha = 0.92f))
        PlayerTopBarBorderStyle.BOLD_DOUBLE -> BorderStroke(2.2.dp, accent)
        PlayerTopBarBorderStyle.NEON_GLOW -> BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(
                colors = listOf(accent, Color.White.copy(alpha = 0.95f), accent)
            )
        )
    }
}

internal fun Modifier.darkRadialContrastHalo(
    alpha: Float = 0.56f,
    radiusFactor: Float = 0.72f
): Modifier = drawBehind {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = alpha),
                Color.Black.copy(alpha = alpha * 0.42f),
                Color.Transparent
            )
        ),
        radius = size.minDimension * radiusFactor
    )
}

@Composable
fun VideoPlayerTopBar(
    title: String,
    subtitle: String,
    isDriveItem: Boolean,
    showExternalOpen: Boolean,
    canDownload: Boolean,
    isDownloadingToDevice: Boolean,
    themeConfig: VideoPlayerThemeConfig,
    isLandscape: Boolean,
    onBackClick: () -> Unit,
    onOpenExternal: () -> Unit,
    onDownloadClick: () -> Unit,
    onCloneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icons = remember(themeConfig.iconStyle) { resolvePlayerIcons(themeConfig.iconStyle) }
    val accent = Color(themeConfig.resolvedAccentArgb)
    val topIconTint = Color(themeConfig.topBarIconColor.colorArgb)
    val frostedAlpha = themeConfig.sanitizedOpacity
    val btnBg = resolveBarContainerColor(themeConfig.topBarButtonStyle, frostedAlpha, accent = accent)
    val btnShape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 14.dp, circularWhenPill = true)
    val titleShape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 14.dp)
    val titleBg = when (themeConfig.topBarButtonStyle) {
        PlayerTopBarButtonStyle.FLAT -> Color.Black.copy(alpha = (frostedAlpha * 0.42f).coerceIn(0f, 0.52f))
        else -> btnBg
    }
    val sharedBorder = resolveBarBorder(themeConfig.topBarBorderStyle, themeConfig.topBarButtonStyle, accent)
    val useFlatHalo = themeConfig.topBarButtonStyle == PlayerTopBarButtonStyle.FLAT

    // Transparent top bar container; only title pill & action buttons carry chosen bar style & opacity
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                if (isLandscape) {
                    WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                } else {
                    WindowInsets.statusBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                }
            )
            .padding(horizontal = 10.dp, vertical = if (isLandscape) 6.dp else 8.dp)
            .testTag("video_player_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopBarActionIconButton(
            onClick = onBackClick,
            surfaceColor = btnBg,
            shape = btnShape,
            border = sharedBorder,
            useContrastHalo = useFlatHalo,
            modifier = Modifier.testTag("video_back_button")
        ) {
            Icon(
                imageVector = icons.back,
                contentDescription = "Back",
                tint = topIconTint
            )
        }

        // Frosted Title & Metadata Pill
        Surface(
            color = titleBg,
            shape = titleShape,
            border = sharedBorder,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isLandscape) 5.dp else 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.22f),
                    shape = if (themeConfig.topBarButtonStyle == PlayerTopBarButtonStyle.SHARP_BOX) {
                        RoundedCornerShape(3.dp)
                    } else {
                        RoundedCornerShape(8.dp)
                    },
                    modifier = Modifier.size(if (isLandscape) 26.dp else 30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icons.movie,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB0BEC5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showExternalOpen) {
            TopBarActionIconButton(
                onClick = onOpenExternal,
                surfaceColor = btnBg,
                shape = btnShape,
                border = sharedBorder,
                useContrastHalo = useFlatHalo,
                modifier = Modifier.testTag("video_open_external_button")
            ) {
                Icon(
                    imageVector = icons.openExternal,
                    contentDescription = "Open with external player",
                    tint = topIconTint
                )
            }
        }

        if (isDriveItem && canDownload) {
            TopBarActionIconButton(
                onClick = onDownloadClick,
                surfaceColor = btnBg,
                shape = btnShape,
                border = sharedBorder,
                useContrastHalo = useFlatHalo,
                modifier = Modifier.testTag("video_download_button")
            ) {
                if (isDownloadingToDevice) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                } else {
                    Icon(
                        imageVector = icons.download,
                        contentDescription = "Download video",
                        tint = topIconTint
                    )
                }
            }
        }

        if (isDriveItem) {
            TopBarActionIconButton(
                onClick = onCloneClick,
                surfaceColor = btnBg,
                shape = btnShape,
                border = sharedBorder,
                useContrastHalo = useFlatHalo,
                modifier = Modifier.testTag("video_clone_button")
            ) {
                Icon(
                    imageVector = icons.cloudSync,
                    contentDescription = "Clone to Another Drive",
                    tint = accent
                )
            }
        }
    }
}

@Composable
internal fun TopBarActionIconButton(
    onClick: () -> Unit,
    surfaceColor: Color,
    shape: Shape,
    border: BorderStroke?,
    useContrastHalo: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = surfaceColor,
        shape = shape,
        border = border,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (useContrastHalo) Modifier.darkRadialContrastHalo(alpha = 0.52f) else Modifier)
            .size(42.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun VideoPlayerUtilityStrip(
    audioTracks: List<VideoTrackChoice>,
    subtitleTracks: List<VideoTrackChoice>,
    isMuted: Boolean,
    isBackgroundPlayEnabled: Boolean,
    orientationMode: VideoOrientationMode,
    themeConfig: VideoPlayerThemeConfig,
    onSelectAudioTrack: (Int) -> Unit,
    onSelectSubtitleTrack: (Int) -> Unit,
    onToggleSubtitleAdjust: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBackgroundPlay: () -> Unit,
    onCycleOrientation: () -> Unit,
    modifier: Modifier = Modifier,
    showBackgroundPlay: Boolean = true
) {
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    val icons = remember(themeConfig.iconStyle) { resolvePlayerIcons(themeConfig.iconStyle) }
    val accent = Color(themeConfig.resolvedAccentArgb)
    val iconTint = Color(themeConfig.topBarIconColor.colorArgb)
    val activeContentTint = if (accent.luminance() > 0.55f) Color.Black else Color.White
    val showLabels = themeConfig.showButtonLabels

    val stripBg = resolveBarContainerColor(themeConfig.topBarButtonStyle, themeConfig.sanitizedOpacity, accent = accent)
    val stripShape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 24.dp)
    val stripBorder = resolveBarBorder(themeConfig.topBarBorderStyle, themeConfig.topBarButtonStyle, accent)
    val flatMode = themeConfig.topBarButtonStyle == PlayerTopBarButtonStyle.FLAT

    val orientationIcon = when (orientationMode) {
        VideoOrientationMode.PORTRAIT -> icons.portrait
        VideoOrientationMode.LANDSCAPE -> icons.landscape
        VideoOrientationMode.AUTO -> icons.autoRotate
    }

    Surface(
        color = stripBg,
        shape = stripShape,
        border = stripBorder,
        modifier = modifier.windowInsetsPadding(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
        )
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .then(
                    if (flatMode) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(
                    onClick = { showAudioMenu = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(icons.headphones, contentDescription = "Audio track", tint = iconTint)
                }
                DropdownMenu(
                    expanded = showAudioMenu,
                    onDismissRequest = { showAudioMenu = false }
                ) {
                    if (audioTracks.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No audio tracks") },
                            onClick = { showAudioMenu = false },
                            enabled = false
                        )
                    } else {
                        audioTracks.forEachIndexed { index, track ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = track.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    onSelectAudioTrack(index)
                                    showAudioMenu = false
                                },
                                trailingIcon = {
                                    if (track.selected) Text("✓", color = accent)
                                }
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { showSubtitleMenu = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(icons.subtitles, contentDescription = "Subtitle track", tint = iconTint)
                }
                DropdownMenu(
                    expanded = showSubtitleMenu,
                    onDismissRequest = { showSubtitleMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Adjust Size & Position",
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        },
                        leadingIcon = {
                            Icon(icons.subtitleSize, contentDescription = null, tint = accent)
                        },
                        onClick = {
                            showSubtitleMenu = false
                            onToggleSubtitleAdjust()
                        }
                    )
                    HorizontalDivider()
                    subtitleTracks.forEachIndexed { index, track ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = track.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            onClick = {
                                onSelectSubtitleTrack(index)
                                showSubtitleMenu = false
                            },
                            trailingIcon = {
                                if (track.selected) Text("✓", color = accent)
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isMuted) icons.volumeOff else icons.volumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = iconTint
                )
            }

            if (showBackgroundPlay) {
                // Icon-only by default; shows "BG" label when Show Button Labels is enabled
                Surface(
                    color = if (isBackgroundPlayEnabled) accent.copy(alpha = 0.94f) else Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    border = if (isBackgroundPlayEnabled) BorderStroke(1.2.dp, activeContentTint.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onToggleBackgroundPlay)
                        .minimumInteractiveComponentSize()
                        .testTag("video_bg_play_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icons.backgroundPlay,
                            contentDescription = "Background Play",
                            tint = if (isBackgroundPlayEnabled) activeContentTint else iconTint,
                            modifier = Modifier.size(19.dp)
                        )
                        if (showLabels) {
                            Text(
                                text = "BG",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isBackgroundPlayEnabled) activeContentTint else iconTint
                            )
                        }
                    }
                }
            }

            // Icon-only by default; shows Portrait/Landscape/Auto when Show Button Labels is enabled
            Surface(
                color = if (orientationMode == VideoOrientationMode.AUTO) accent.copy(alpha = 0.94f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = if (orientationMode == VideoOrientationMode.AUTO) BorderStroke(1.2.dp, activeContentTint.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onCycleOrientation)
                    .minimumInteractiveComponentSize()
                    .testTag("video_rotate_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = orientationIcon,
                        contentDescription = "Rotate: ${orientationMode.label}",
                        tint = if (orientationMode == VideoOrientationMode.AUTO) activeContentTint else iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                    if (showLabels) {
                        Text(
                            text = orientationMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (orientationMode == VideoOrientationMode.AUTO) activeContentTint else iconTint
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactSpeedSliderPopover(
    playbackSpeed: Float,
    accentColor: Color,
    onSpeedChange: (Float) -> Unit,
    onResetSpeed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0A0C10).copy(alpha = 0.90f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .widthIn(max = 310.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("video_speed_slider_popover")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Speed ${formatSpeedText(playbackSpeed)}x",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = accentColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onResetSpeed)
                            .testTag("video_speed_reset")
                    ) {
                        Text(
                            text = "1.0x",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close speed slider",
                            tint = Color(0xFFB0BEC5),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Slider(
                value = playbackSpeed.coerceIn(0.25f, 3.0f),
                onValueChange = { raw ->
                    val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.25f, 3.0f)
                    onSpeedChange(snapped)
                },
                valueRange = 0.25f..3.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("video_speed_slider")
            )
        }
    }
}

@Composable
fun SubtitleAdjustPopover(
    subtitleScale: Float,
    subtitleBottomFraction: Float,
    accentColor: Color,
    onScaleChange: (Float) -> Unit,
    onBottomFractionChange: (Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0A0C10).copy(alpha = 0.90f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("video_subtitle_adjust_popover")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Subtitle Size & Position",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = accentColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onReset)
                            .testTag("video_subtitle_reset")
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close subtitle adjust",
                            tint = Color(0xFFB0BEC5),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.FormatSize, contentDescription = "Size", tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    text = "Size ${(subtitleScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.width(68.dp)
                )
                Slider(
                    value = subtitleScale.coerceIn(0.5f, 2.2f),
                    onValueChange = onScaleChange,
                    valueRange = 0.5f..2.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .testTag("video_subtitle_size_slider")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Height, contentDescription = "Position", tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    text = "Height ${(subtitleBottomFraction * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.width(68.dp)
                )
                Slider(
                    value = subtitleBottomFraction.coerceIn(0.02f, 0.55f),
                    onValueChange = onBottomFractionChange,
                    valueRange = 0.02f..0.55f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .testTag("video_subtitle_height_slider")
                )
            }
        }
    }
}

@Composable
fun VideoPlayerBottomControls(
    currentPositionMs: Int,
    durationMs: Int,
    seekFraction: Float,
    isPlaying: Boolean,
    isLandscape: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    isDriveStream: Boolean,
    networkSpeedBps: Long,
    playbackSpeed: Float,
    showSpeedSlider: Boolean,
    showSubtitleAdjust: Boolean,
    isPipSupported: Boolean,
    decoderMode: VideoDecoderMode,
    aspectMode: VideoAspectMode,
    themeConfig: VideoPlayerThemeConfig,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onPreviousClick: () -> Unit,
    onRewindClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForwardClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleSubtitleAdjust: () -> Unit,
    onToggleSpeedSlider: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleDecoder: () -> Unit,
    onCycleAspectMode: () -> Unit,
    onOpenThemeSheet: () -> Unit,
    modifier: Modifier = Modifier,
    isBackgroundPlayEnabled: Boolean = false,
    onToggleBackgroundPlay: () -> Unit = {}
) {
    val icons = remember(themeConfig.iconStyle) { resolvePlayerIcons(themeConfig.iconStyle) }
    val accent = Color(themeConfig.resolvedAccentArgb)
    val iconTint = Color(themeConfig.topBarIconColor.colorArgb)
    val frostedAlpha = themeConfig.sanitizedOpacity
    val showLabels = themeConfig.showButtonLabels

    val playSizeDp = if (isLandscape) {
        (themeConfig.buttonSize.playButtonDp - 6f).coerceAtLeast(38f).dp
    } else {
        themeConfig.buttonSize.playButtonDp.dp
    }
    val playIconDp = if (isLandscape) {
        (themeConfig.buttonSize.playIconDp - 4f).coerceAtLeast(22f).dp
    } else {
        themeConfig.buttonSize.playIconDp.dp
    }
    val secondaryIconDp = if (isLandscape) {
        (themeConfig.buttonSize.secondaryIconDp - 2f).coerceAtLeast(18f).dp
    } else {
        themeConfig.buttonSize.secondaryIconDp.dp
    }

    val seekCapsuleBorder = resolveBarBorder(themeConfig.topBarBorderStyle, themeConfig.topBarButtonStyle, accent)

    // Transparent bottom container: only pills, seekbar capsule, and buttons receive frosted opacity
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
            .padding(
                horizontal = if (isLandscape) 16.dp else 12.dp,
                vertical = if (isLandscape) 6.dp else 10.dp
            )
            .testTag(if (isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard")
    ) {
        if (!isLandscape) {
            // Portrait Row 1: Subtitle Pos | Speed | PiP neatly above SW | Aspect | Theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlBarPillButton(
                    icon = icons.subtitleSize,
                    contentDescription = "Subtitle size and height",
                    label = if (showLabels) "Sub Pos" else null,
                    themeConfig = themeConfig,
                    highlighted = showSubtitleAdjust,
                    onClick = onToggleSubtitleAdjust,
                    testTag = "video_subtitle_adjust_button"
                )
                ControlBarPillButton(
                    icon = icons.speed,
                    contentDescription = "Speed ${formatSpeedText(playbackSpeed)}x",
                    label = if (showLabels) "${formatSpeedText(playbackSpeed)}x" else null,
                    themeConfig = themeConfig,
                    highlighted = showSpeedSlider,
                    onClick = onToggleSpeedSlider,
                    testTag = "video_speed_button"
                )
                if (isPipSupported) {
                    ControlBarPillButton(
                        icon = icons.pip,
                        contentDescription = "Picture in Picture",
                        label = if (showLabels) "PiP" else null,
                        themeConfig = themeConfig,
                        highlighted = false,
                        onClick = onEnterPip,
                        testTag = "video_pip_button"
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Portrait Row 2: Network Speed + [SW, Aspect, Theme]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NetworkSpeedBadge(
                    isDriveStream = isDriveStream,
                    networkSpeedBps = networkSpeedBps,
                    icon = icons.speed,
                    themeConfig = themeConfig
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ControlBarPillButton(
                        icon = icons.decoderChip,
                        contentDescription = "Decoder ${decoderMode.label}",
                        label = if (showLabels) decoderMode.label else null,
                        themeConfig = themeConfig,
                        highlighted = decoderMode != VideoDecoderMode.HARDWARE,
                        onClick = onToggleDecoder,
                        testTag = "video_decoder_toggle"
                    )
                    ControlBarPillButton(
                        icon = icons.aspect,
                        contentDescription = "Aspect ${aspectMode.label}",
                        label = if (showLabels) aspectMode.label else null,
                        themeConfig = themeConfig,
                        highlighted = aspectMode != VideoAspectMode.FIT,
                        onClick = onCycleAspectMode,
                        testTag = "video_aspect_toggle"
                    )
                    ControlBarPillButton(
                        icon = icons.palette,
                        contentDescription = "Player Theme",
                        label = if (showLabels) "Theme" else null,
                        themeConfig = themeConfig,
                        highlighted = false,
                        onClick = onOpenThemeSheet,
                        testTag = "video_theme_button"
                    )
                }
            }
        } else {
            // Landscape Single Row above Seekbar: [NetworkSpeed] | [Speed, SW, Theme]
            // (Sub Pos & BG move to bottom-left corner; Aspect & PiP move to bottom-right corner)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NetworkSpeedBadge(
                    isDriveStream = isDriveStream,
                    networkSpeedBps = networkSpeedBps,
                    icon = icons.speed,
                    themeConfig = themeConfig
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ControlBarPillButton(
                        icon = icons.speed,
                        contentDescription = "Speed ${formatSpeedText(playbackSpeed)}x",
                        label = if (showLabels) "${formatSpeedText(playbackSpeed)}x" else null,
                        themeConfig = themeConfig,
                        highlighted = showSpeedSlider,
                        onClick = onToggleSpeedSlider,
                        testTag = "video_speed_button"
                    )
                    ControlBarPillButton(
                        icon = icons.decoderChip,
                        contentDescription = "Decoder ${decoderMode.label}",
                        label = if (showLabels) decoderMode.label else null,
                        themeConfig = themeConfig,
                        highlighted = decoderMode != VideoDecoderMode.HARDWARE,
                        onClick = onToggleDecoder,
                        testTag = "video_decoder_toggle"
                    )
                    ControlBarPillButton(
                        icon = icons.palette,
                        contentDescription = "Player Theme",
                        label = if (showLabels) "Theme" else null,
                        themeConfig = themeConfig,
                        highlighted = false,
                        onClick = onOpenThemeSheet,
                        testTag = "video_theme_button"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 10.dp))

        val seekCapsuleShape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 16.dp)
        val seekCapsuleBg = when (themeConfig.topBarButtonStyle) {
            PlayerTopBarButtonStyle.FLAT -> Color.Black.copy(alpha = (frostedAlpha * 0.42f).coerceIn(0f, 0.52f))
            else -> resolveBarContainerColor(themeConfig.topBarButtonStyle, frostedAlpha, accent = accent)
        }

        // Frosted Seekbar + Timestamps Pill Capsule
        Surface(
            color = seekCapsuleBg,
            shape = seekCapsuleShape,
            border = seekCapsuleBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatVideoDuration(currentPositionMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White
                    )
                    ThemedSeekbar(
                        seekFraction = seekFraction,
                        style = themeConfig.seekbarStyle,
                        accentColor = accent,
                        onSeekChange = onSeekChange,
                        onSeekFinished = onSeekFinished,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatVideoDuration(durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFB0BEC5)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    ThemedSeekbar(
                        seekFraction = seekFraction,
                        style = themeConfig.seekbarStyle,
                        accentColor = accent,
                        onSeekChange = onSeekChange,
                        onSeekFinished = onSeekFinished,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatVideoDuration(currentPositionMs),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White
                        )
                        Text(
                            text = formatVideoDuration(durationMs),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color(0xFFB0BEC5)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 8.dp))

        // Transport Controls Row:
        // Portrait -> centered deck; Landscape -> [Sub Pos, BG] left | centered deck | [Aspect, PiP] right
        val playShape = when (themeConfig.buttonStyle) {
            PlayerButtonStyle.SQUIRCLE -> RoundedCornerShape(14.dp)
            PlayerButtonStyle.SOFT_PILL -> RoundedCornerShape(18.dp)
            else -> CircleShape
        }
        val playBg = when (themeConfig.buttonStyle) {
            PlayerButtonStyle.FILLED_CIRCLE,
            PlayerButtonStyle.SQUIRCLE -> accent.copy(alpha = 0.96f)
            PlayerButtonStyle.GLASS -> Color(0xD90A0D14)
            PlayerButtonStyle.OUTLINE -> Color(0xBF0A0D14)
            PlayerButtonStyle.MINIMAL_GHOST -> Color.Transparent
            PlayerButtonStyle.SOFT_PILL -> Color(0xCC0D1219)
        }
        val playIconTint = when (themeConfig.buttonStyle) {
            PlayerButtonStyle.FILLED_CIRCLE,
            PlayerButtonStyle.SQUIRCLE -> if (accent.luminance() > 0.55f) Color.Black else Color.White
            PlayerButtonStyle.GLASS -> Color.White
            PlayerButtonStyle.SOFT_PILL,
            PlayerButtonStyle.OUTLINE,
            PlayerButtonStyle.MINIMAL_GHOST -> accent
        }
        val playBorder = when (themeConfig.buttonStyle) {
            PlayerButtonStyle.OUTLINE -> BorderStroke(2.dp, accent)
            PlayerButtonStyle.GLASS -> BorderStroke(1.2.dp, Color.White.copy(alpha = 0.52f))
            PlayerButtonStyle.SOFT_PILL -> BorderStroke(1.5.dp, accent.copy(alpha = 0.90f))
            PlayerButtonStyle.FILLED_CIRCLE,
            PlayerButtonStyle.SQUIRCLE -> BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            PlayerButtonStyle.MINIMAL_GHOST -> null
        }

        val transportDeck: @Composable () -> Unit = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportSecondaryButton(
                    icon = icons.prev,
                    contentDescription = "Previous video",
                    enabled = hasPrevious,
                    iconSizeDp = secondaryIconDp,
                    buttonStyle = themeConfig.buttonStyle,
                    accentColor = accent,
                    iconTint = iconTint,
                    frostedAlpha = frostedAlpha,
                    onClick = onPreviousClick,
                    testTag = "video_prev_button"
                )

                TransportSecondaryButton(
                    icon = icons.rewind,
                    contentDescription = "Rewind 10 seconds",
                    enabled = true,
                    iconSizeDp = secondaryIconDp,
                    buttonStyle = themeConfig.buttonStyle,
                    accentColor = accent,
                    iconTint = iconTint,
                    frostedAlpha = frostedAlpha,
                    onClick = onRewindClick,
                    testTag = "video_rewind_button"
                )

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .darkRadialContrastHalo(
                            alpha = if (themeConfig.buttonStyle == PlayerButtonStyle.MINIMAL_GHOST) 0.78f else 0.58f,
                            radiusFactor = 0.80f
                        )
                        .size(playSizeDp + 6.dp)
                        .testTag("video_play_pause_button")
                ) {
                    Surface(
                        color = playBg,
                        shape = playShape,
                        border = playBorder,
                        modifier = Modifier.size(playSizeDp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) icons.pause else icons.play,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = playIconTint,
                                modifier = Modifier.size(playIconDp)
                            )
                        }
                    }
                }

                TransportSecondaryButton(
                    icon = icons.forward,
                    contentDescription = "Forward 10 seconds",
                    enabled = true,
                    iconSizeDp = secondaryIconDp,
                    buttonStyle = themeConfig.buttonStyle,
                    accentColor = accent,
                    iconTint = iconTint,
                    frostedAlpha = frostedAlpha,
                    onClick = onForwardClick,
                    testTag = "video_forward_button"
                )

                TransportSecondaryButton(
                    icon = icons.next,
                    contentDescription = "Next video",
                    enabled = hasNext,
                    iconSizeDp = secondaryIconDp,
                    buttonStyle = themeConfig.buttonStyle,
                    accentColor = accent,
                    iconTint = iconTint,
                    frostedAlpha = frostedAlpha,
                    onClick = onNextClick,
                    testTag = "video_next_button"
                )
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControlBarPillButton(
                        icon = icons.subtitleSize,
                        contentDescription = "Subtitle size and height",
                        label = if (showLabels) "Sub Pos" else null,
                        themeConfig = themeConfig,
                        highlighted = showSubtitleAdjust,
                        onClick = onToggleSubtitleAdjust,
                        testTag = "video_subtitle_adjust_button"
                    )
                    ControlBarPillButton(
                        icon = icons.backgroundPlay,
                        contentDescription = "Background Play",
                        label = if (showLabels) "BG" else null,
                        themeConfig = themeConfig,
                        highlighted = isBackgroundPlayEnabled,
                        onClick = onToggleBackgroundPlay,
                        testTag = "video_bg_play_button"
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                transportDeck()

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControlBarPillButton(
                        icon = icons.aspect,
                        contentDescription = "Aspect ${aspectMode.label}",
                        label = if (showLabels) aspectMode.label else null,
                        themeConfig = themeConfig,
                        highlighted = aspectMode != VideoAspectMode.FIT,
                        onClick = onCycleAspectMode,
                        testTag = "video_aspect_toggle"
                    )
                    if (isPipSupported) {
                        ControlBarPillButton(
                            icon = icons.pip,
                            contentDescription = "Picture in Picture",
                            label = if (showLabels) "PiP" else null,
                            themeConfig = themeConfig,
                            highlighted = false,
                            onClick = onEnterPip,
                            testTag = "video_pip_button"
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                transportDeck()
            }
        }
    }
}

@Composable
internal fun NetworkSpeedBadge(
    isDriveStream: Boolean,
    networkSpeedBps: Long,
    icon: ImageVector,
    themeConfig: VideoPlayerThemeConfig
) {
    val accent = Color(themeConfig.resolvedAccentArgb)
    val bg = resolveBarContainerColor(themeConfig.topBarButtonStyle, themeConfig.sanitizedOpacity, accent = accent)
    val shape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 14.dp)
    val border = resolveBarBorder(themeConfig.topBarBorderStyle, themeConfig.topBarButtonStyle, accent)
    val flatHalo = themeConfig.topBarButtonStyle == PlayerTopBarButtonStyle.FLAT
    Surface(
        color = bg,
        shape = shape,
        border = border,
        modifier = Modifier
            .then(if (flatHalo) Modifier.darkRadialContrastHalo(alpha = 0.48f, radiusFactor = 0.90f) else Modifier)
            .testTag("video_network_speed_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Data load speed",
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isDriveStream) NetworkSpeedTracker.formatSpeed(networkSpeedBps) else "Offline",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
internal fun ControlBarPillButton(
    icon: ImageVector,
    contentDescription: String,
    label: String?,
    themeConfig: VideoPlayerThemeConfig,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val accent = Color(themeConfig.resolvedAccentArgb)
    val highContrastContent = if (accent.luminance() > 0.55f) Color.Black else Color.White
    val iconTint = if (highlighted) highContrastContent else Color(themeConfig.topBarIconColor.colorArgb)
    val labelTint = if (highlighted) highContrastContent else Color.White
    val bg = resolveBarContainerColor(
        buttonStyle = themeConfig.topBarButtonStyle,
        opacity = themeConfig.sanitizedOpacity,
        highlighted = highlighted,
        accent = accent
    )
    val shape = resolveBarShape(themeConfig.topBarButtonStyle, defaultPillCorner = 16.dp)
    val border = resolveBarBorder(
        borderStyle = themeConfig.topBarBorderStyle,
        buttonStyle = themeConfig.topBarButtonStyle,
        accent = accent,
        highlighted = highlighted
    )
    val flatHalo = themeConfig.topBarButtonStyle == PlayerTopBarButtonStyle.FLAT && !highlighted

    Surface(
        color = bg,
        shape = shape,
        border = border,
        modifier = Modifier
            .then(if (flatHalo) Modifier.darkRadialContrastHalo(alpha = 0.50f, radiusFactor = 0.85f) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (label != null) 10.dp else 9.dp,
                vertical = 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = labelTint,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun TransportSecondaryButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    iconSizeDp: Dp,
    buttonStyle: PlayerButtonStyle,
    accentColor: Color,
    iconTint: Color,
    frostedAlpha: Float,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = when (buttonStyle) {
        PlayerButtonStyle.SQUIRCLE -> RoundedCornerShape(12.dp)
        PlayerButtonStyle.SOFT_PILL -> RoundedCornerShape(14.dp)
        else -> CircleShape
    }
    val containerColor = when (buttonStyle) {
        PlayerButtonStyle.FILLED_CIRCLE,
        PlayerButtonStyle.SQUIRCLE,
        PlayerButtonStyle.GLASS -> Color(0xFF0A0D14).copy(alpha = frostedAlpha.coerceIn(0.56f, 0.90f))
        PlayerButtonStyle.OUTLINE -> Color.Black.copy(alpha = 0.45f)
        PlayerButtonStyle.MINIMAL_GHOST -> Color.Transparent
        PlayerButtonStyle.SOFT_PILL -> Color(0xCC0D1219)
    }
    val border = when (buttonStyle) {
        PlayerButtonStyle.OUTLINE -> BorderStroke(1.2.dp, accentColor.copy(alpha = 0.78f))
        PlayerButtonStyle.GLASS -> BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
        PlayerButtonStyle.SOFT_PILL -> BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
        PlayerButtonStyle.FILLED_CIRCLE,
        PlayerButtonStyle.SQUIRCLE,
        PlayerButtonStyle.MINIMAL_GHOST -> null
    }
    val haloAlpha = if (buttonStyle == PlayerButtonStyle.MINIMAL_GHOST) {
        if (enabled) 0.74f else 0.42f
    } else {
        if (enabled) 0.56f else 0.34f
    }

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .darkRadialContrastHalo(alpha = haloAlpha, radiusFactor = 0.74f)
            .alpha(if (enabled) 1f else 0.50f)
            .testTag(testTag)
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            border = border,
            modifier = Modifier.size((iconSizeDp.value + 16f).dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSizeDp)
                )
            }
        }
    }
}

@Composable
internal fun ThemedSeekbar(
    seekFraction: Float,
    style: PlayerSeekbarStyle,
    accentColor: Color,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = seekFraction.coerceIn(0f, 1f)
    if (style == PlayerSeekbarStyle.STANDARD) {
        Slider(
            value = clamped,
            onValueChange = onSeekChange,
            onValueChangeFinished = onSeekFinished,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
            ),
            modifier = modifier.height(30.dp)
        )
        return
    }

    val scrubModifier = modifier
        .height(30.dp)
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                val frac = (offset.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                onSeekChange(frac)
                onSeekFinished()
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = { onSeekFinished() },
                onDragCancel = { onSeekFinished() },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    onSeekChange(frac)
                }
            )
        }

    when (style) {
        PlayerSeekbarStyle.THICK_PILL,
        PlayerSeekbarStyle.SLIM -> {
            val trackHeight = if (style == PlayerSeekbarStyle.THICK_PILL) 10.dp else 3.dp
            val thumbSize = if (style == PlayerSeekbarStyle.THICK_PILL) 15.dp else 11.dp
            BoxWithConstraints(
                modifier = scrubModifier,
                contentAlignment = Alignment.CenterStart
            ) {
                val trackCorner = trackHeight / 2
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeight)
                        .clip(RoundedCornerShape(trackCorner))
                        .background(Color.White.copy(alpha = 0.26f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clamped)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(trackCorner))
                            .background(accentColor)
                    )
                }
                val thumbX = (maxWidth - thumbSize) * clamped
                Box(
                    modifier = Modifier
                        .padding(start = thumbX.coerceAtLeast(0.dp))
                        .size(thumbSize)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.5.dp, accentColor, CircleShape)
                )
            }
        }
        PlayerSeekbarStyle.WAVE -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val activeX = size.width * clamped
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(activeX, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (activeX > 1f) {
                    val path = Path()
                    val ampPx = 4.2.dp.toPx()
                    val wavelengthPx = 18.dp.toPx()
                    val stepPx = 3f
                    path.moveTo(0f, centerY)
                    var x = 0f
                    while (x <= activeX) {
                        val y = centerY + sin((x / wavelengthPx) * 2.0 * PI).toFloat() * ampPx
                        path.lineTo(x, y)
                        x += stepPx
                    }
                    val endY = centerY + sin((activeX / wavelengthPx) * 2.0 * PI).toFloat() * ampPx
                    path.lineTo(activeX, endY)
                    drawPath(
                        path = path,
                        color = accentColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawCircle(color = accentColor, radius = 7.dp.toPx(), center = Offset(activeX, centerY))
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(activeX, centerY))
            }
        }
        PlayerSeekbarStyle.DOTTED -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val totalDots = ((size.width / 10.dp.toPx()).toInt()).coerceIn(12, 48)
                val activeX = size.width * clamped
                val step = size.width / totalDots
                for (i in 0..totalDots) {
                    val x = (i * step).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                    val isPlayed = x <= activeX
                    drawCircle(
                        color = if (isPlayed) accentColor else Color.White.copy(alpha = 0.28f),
                        radius = if (isPlayed) 3.dp.toPx() else 2.dp.toPx(),
                        center = Offset(x, centerY)
                    )
                }
                val thumbX = activeX.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
                drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(thumbX, centerY))
                drawCircle(color = accentColor, radius = 3.dp.toPx(), center = Offset(thumbX, centerY))
            }
        }
        PlayerSeekbarStyle.GLOW -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val activeX = size.width * clamped
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (activeX > 1f) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.38f),
                        start = Offset(0f, centerY),
                        end = Offset(activeX, centerY),
                        strokeWidth = 11.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(0f, centerY),
                        end = Offset(activeX, centerY),
                        strokeWidth = 4.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = accentColor.copy(alpha = 0.45f), radius = 10.dp.toPx(), center = Offset(activeX, centerY))
                drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = Offset(activeX, centerY))
            }
        }
        PlayerSeekbarStyle.DASHED -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val dashLen = 10.dp.toPx()
                val gapLen = 5.dp.toPx()
                val step = dashLen + gapLen
                val activeX = size.width * clamped
                var x = 0f
                while (x < size.width) {
                    val end = (x + dashLen).coerceAtMost(size.width)
                    val played = x <= activeX
                    drawLine(
                        color = if (played) accentColor else Color.White.copy(alpha = 0.24f),
                        start = Offset(x, centerY),
                        end = Offset(end, centerY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    x += step
                }
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset((activeX - 3.dp.toPx()).coerceIn(0f, size.width - 6.dp.toPx()), centerY - 8.dp.toPx()),
                    size = Size(6.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
        PlayerSeekbarStyle.NEON_GRADIENT -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val activeX = size.width * clamped
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (activeX > 1f) {
                    val brush = Brush.horizontalGradient(
                        colors = listOf(accentColor, Color.White, accentColor),
                        startX = 0f,
                        endX = activeX.coerceAtLeast(10f)
                    )
                    drawLine(
                        brush = brush,
                        start = Offset(0f, centerY),
                        end = Offset(activeX, centerY),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(activeX, centerY))
                drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = Offset(activeX, centerY))
            }
        }
        PlayerSeekbarStyle.SEGMENTED -> {
            Canvas(modifier = scrubModifier) {
                val centerY = size.height / 2f
                val segCount = 14
                val gap = 3.dp.toPx()
                val segWidth = ((size.width - gap * (segCount - 1)) / segCount).coerceAtLeast(4f)
                val activeX = size.width * clamped
                for (i in 0 until segCount) {
                    val startX = i * (segWidth + gap)
                    val endX = startX + segWidth
                    val midX = (startX + endX) / 2f
                    val isPlayed = midX <= activeX
                    drawRoundRect(
                        color = if (isPlayed) accentColor else Color.White.copy(alpha = 0.24f),
                        topLeft = Offset(startX, centerY - 3.5.dp.toPx()),
                        size = Size(segWidth, 7.dp.toPx()),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    )
                }
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(activeX, centerY))
                drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = Offset(activeX, centerY))
            }
        }
        PlayerSeekbarStyle.STANDARD -> Unit
    }
}

@Composable
fun BatteryTimeOverlayBar(
    currentPositionMs: Int,
    durationMs: Int,
    clockText: String,
    batteryPercent: Int,
    isCharging: Boolean,
    themeConfig: VideoPlayerThemeConfig,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    if (!themeConfig.showBatteryTimeOverlay) return

    val textColor = Color(themeConfig.batteryOverlayTextColor.colorArgb)
    val textAlpha = themeConfig.sanitizedBatteryOverlayOpacity.coerceIn(0.05f, 1.0f)
    val fontSizeSp = themeConfig.sanitizedBatteryOverlayTextSizeSp.sp
    val iconSizeDp = (themeConfig.sanitizedBatteryOverlayTextSizeSp + 2f).dp
    val remainingMs = (durationMs - currentPositionMs).coerceAtLeast(0)

    // Supports -10%..50% vertical offset safely via offset(y = ...) without crashing Modifier.padding
    val verticalShiftDp = (themeConfig.sanitizedBatteryOverlayPosition * 180f).dp
    val yOffsetDp = if (themeConfig.batteryOverlayPlacement == OverlayPlacement.TOP) {
        verticalShiftDp
    } else {
        -verticalShiftDp
    }
    val horizontalEdgePadding = 14.dp + (themeConfig.sanitizedBatteryOverlayHorizontalPadding * 240f).dp

    val insetMod = if (themeConfig.batteryOverlayPlacement == OverlayPlacement.TOP) {
        Modifier
            .windowInsetsPadding(
                if (isLandscape) {
                    WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                } else {
                    WindowInsets.statusBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                }
            )
            .padding(top = 8.dp, start = horizontalEdgePadding, end = horizontalEdgePadding)
            .offset(y = yOffsetDp)
    } else {
        Modifier
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
            .padding(bottom = 12.dp, start = horizontalEdgePadding, end = horizontalEdgePadding)
            .offset(y = yOffsetDp)
    }

    // Transparent plain-text overlay with no background box, shadow, or outline
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(insetMod)
            .testTag("video_battery_time_overlay"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${formatVideoDuration(currentPositionMs)} / -${formatVideoDuration(remainingMs)}",
            fontFamily = FontFamily.Monospace,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.SemiBold,
            color = textColor.copy(alpha = textAlpha)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = clockText,
                fontFamily = FontFamily.Monospace,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.SemiBold,
                color = textColor.copy(alpha = textAlpha)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isCharging) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Charging",
                        tint = Color(0xFF00E676).copy(alpha = textAlpha),
                        modifier = Modifier.size(iconSizeDp + 1.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.BatteryStd,
                        contentDescription = "Battery",
                        tint = textColor.copy(alpha = textAlpha),
                        modifier = Modifier.size(iconSizeDp)
                    )
                }
                Text(
                    text = "$batteryPercent%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.Bold,
                    color = textColor.copy(alpha = textAlpha)
                )
            }
        }
    }
}

@Composable
fun VideoGestureHudOverlay(
    hud: VideoGestureHud,
    themeConfig: VideoPlayerThemeConfig,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(themeConfig.resolvedAccentArgb)
    val brightnessColor = Color(themeConfig.brightnessHudColor.colorArgb)
    val volumeColor = Color(themeConfig.volumeHudColor.colorArgb)

    Box(modifier = modifier.fillMaxSize()) {
        when (hud) {
            is VideoGestureHud.Brightness -> {
                when (themeConfig.gestureHudStyle) {
                    PlayerGestureHudStyle.SIDE_VERTICAL -> {
                        SideVerticalHudBar(
                            icon = Icons.Default.Brightness6,
                            label = "${hud.percent}%",
                            fraction = hud.percent / 100f,
                            color = brightnessColor,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 24.dp)
                        )
                    }
                    PlayerGestureHudStyle.MINIMAL_RING -> {
                        MinimalRingHudBadge(
                            icon = Icons.Default.Brightness6,
                            percent = hud.percent,
                            color = brightnessColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    PlayerGestureHudStyle.CENTER_PILL -> {
                        CenterBarHudPill(
                            icon = Icons.Default.Brightness6,
                            title = "Brightness ${hud.percent}%",
                            fraction = hud.percent / 100f,
                            color = brightnessColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            is VideoGestureHud.Volume -> {
                val volIcon = if (hud.percent == 0) Icons.Default.VolumeOff else Icons.Default.VolumeUp
                when (themeConfig.gestureHudStyle) {
                    PlayerGestureHudStyle.SIDE_VERTICAL -> {
                        SideVerticalHudBar(
                            icon = volIcon,
                            label = "${hud.percent}%",
                            fraction = hud.percent / 100f,
                            color = volumeColor,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 24.dp)
                        )
                    }
                    PlayerGestureHudStyle.MINIMAL_RING -> {
                        MinimalRingHudBadge(
                            icon = volIcon,
                            percent = hud.percent,
                            color = volumeColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    PlayerGestureHudStyle.CENTER_PILL -> {
                        CenterBarHudPill(
                            icon = volIcon,
                            title = "Volume ${hud.percent}%",
                            fraction = hud.percent / 100f,
                            color = volumeColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            is VideoGestureHud.Seek -> {
                val deltaSeconds = hud.deltaMs / 1000L
                val sign = if (deltaSeconds >= 0) "+" else "-"
                val absSeconds = abs(deltaSeconds)
                val deltaFormatted = String.format(Locale.US, "%s%02d:%02d", sign, absSeconds / 60, absSeconds % 60)
                Surface(
                    color = Color.Black.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .testTag("video_gesture_hud")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = deltaFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatVideoDuration(hud.targetMs.toInt())} / ${formatVideoDuration(hud.durationMs.toInt())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFB0BEC5)
                        )
                    }
                }
            }
            is VideoGestureHud.Zoom -> {
                Surface(
                    color = Color.Black.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .testTag("video_gesture_hud")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom", tint = accentColor, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Zoom ${hud.percent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            is VideoGestureHud.HoldSpeed -> {
                Surface(
                    color = Color.Black.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 56.dp)
                        .testTag("video_hold_speed_hud")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (hud.isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (hud.isForward) "${hud.speedText} Forward" else "${hud.speedText} Rewind",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            is VideoGestureHud.DoubleTapToggle -> {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .size(64.dp)
                        .align(Alignment.Center)
                        .testTag("video_double_tap_hud")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hud.isNowPlaying) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (hud.isNowPlaying) "Playing" else "Paused",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterBarHudPill(
    icon: ImageVector,
    title: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.80f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .testTag("video_gesture_hud")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.width(120.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    color = color,
                    trackColor = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun SideVerticalHudBar(
    icon: ImageVector,
    label: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier.testTag("video_gesture_hud")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun MinimalRingHudBadge(
    icon: ImageVector,
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.80f),
        shape = CircleShape,
        modifier = modifier
            .size(84.dp)
            .testTag("video_gesture_hud")
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { (percent / 100f).coerceIn(0f, 1f) },
                color = color,
                trackColor = Color.White.copy(alpha = 0.18f),
                strokeWidth = 4.dp,
                modifier = Modifier.size(72.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

fun formatSpeedText(speed: Float): String {
    val rounded = (speed * 100f).roundToInt() / 100f
    return if (rounded == rounded.toInt().toFloat()) {
        "${rounded.toInt()}.0"
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

fun formatVideoDuration(millis: Int): String {
    val safeMillis = millis.coerceAtLeast(0)
    val totalSeconds = safeMillis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

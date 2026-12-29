package com.animesh.anix.drive.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class PlayerControlsOverlayState(
    val controlsVisible: Boolean,
    val title: String,
    val subtitle: String,
    val isDriveItem: Boolean,
    val showExternalOpen: Boolean,
    val canDownload: Boolean,
    val isDownloadingToDevice: Boolean,
    val audioTracks: List<VideoTrackChoice>,
    val subtitleTracks: List<VideoTrackChoice>,
    val isMuted: Boolean,
    val isBackgroundPlayEnabled: Boolean,
    val orientationMode: VideoOrientationMode,
    val currentPositionMs: Int,
    val durationMs: Int,
    val seekFraction: Float,
    val isPlaying: Boolean,
    val isLandscape: Boolean,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val networkSpeedBps: Long,
    val playbackSpeed: Float,
    val showSpeedSlider: Boolean,
    val showSubtitleAdjust: Boolean,
    val isPipSupported: Boolean,
    val decoderMode: VideoDecoderMode,
    val aspectMode: VideoAspectMode,
    val themeConfig: VideoPlayerThemeConfig
)

internal data class PlayerControlsOverlayCallbacks(
    val onBackClick: () -> Unit,
    val onOpenExternal: () -> Unit,
    val onDownloadClick: () -> Unit,
    val onCloneClick: () -> Unit,
    val onSelectAudioTrack: (Int) -> Unit,
    val onSelectSubtitleTrack: (Int) -> Unit,
    val onToggleSubtitleAdjust: () -> Unit,
    val onToggleMute: () -> Unit,
    val onToggleBackgroundPlay: () -> Unit,
    val onCycleOrientation: () -> Unit,
    val onSeekChange: (Float) -> Unit,
    val onSeekFinished: () -> Unit,
    val onPreviousClick: () -> Unit,
    val onRewindClick: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onForwardClick: () -> Unit,
    val onNextClick: () -> Unit,
    val onSpeedChange: (Float) -> Unit,
    val onResetSpeed: () -> Unit,
    val onDismissSpeed: () -> Unit,
    val onSubtitleScaleChange: (Float) -> Unit,
    val onSubtitleBottomFractionChange: (Float) -> Unit,
    val onResetSubtitle: () -> Unit,
    val onDismissSubtitle: () -> Unit,
    val onToggleSpeedSlider: () -> Unit,
    val onEnterPip: () -> Unit,
    val onToggleDecoder: () -> Unit,
    val onCycleAspectMode: () -> Unit,
    val onOpenThemeSheet: () -> Unit
)

@Composable
internal fun ThemedPlayerControlsOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.controlsVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        when (state.themeConfig.themePreset.layoutMode) {
            PlayerLayoutMode.CLASSIC -> ClassicPlayerOverlay(state = state, callbacks = callbacks)
            PlayerLayoutMode.DARK_CINEMA_THEATER -> DarkCinemaPlayerOverlay(state = state, callbacks = callbacks)
            PlayerLayoutMode.FROSTED_NEON_GLASS_DOCK -> FrostedNeonPlayerOverlay(state = state, callbacks = callbacks)
            PlayerLayoutMode.SUNSET_ANIME_SPLIT -> SunsetAnimePlayerOverlay(state = state, callbacks = callbacks)
            PlayerLayoutMode.MONOCHROME_STUDIO_GRID -> MonochromePlayerOverlay(state = state, callbacks = callbacks)
            PlayerLayoutMode.EMERALD_OLED_HUD -> EmeraldOledPlayerOverlay(state = state, callbacks = callbacks)
        }
    }
}

@Composable
private fun ClassicPlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val accentColor = Color(state.themeConfig.resolvedAccentArgb)
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            VideoPlayerTopBar(
                title = state.title,
                subtitle = state.subtitle,
                isDriveItem = state.isDriveItem,
                showExternalOpen = state.showExternalOpen,
                canDownload = state.canDownload,
                isDownloadingToDevice = state.isDownloadingToDevice,
                themeConfig = state.themeConfig,
                isLandscape = state.isLandscape,
                onBackClick = callbacks.onBackClick,
                onOpenExternal = callbacks.onOpenExternal,
                onDownloadClick = callbacks.onDownloadClick,
                onCloneClick = callbacks.onCloneClick
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, end = 12.dp, start = 12.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                VideoPlayerUtilityStrip(
                    audioTracks = state.audioTracks,
                    subtitleTracks = state.subtitleTracks,
                    isMuted = state.isMuted,
                    isBackgroundPlayEnabled = state.isBackgroundPlayEnabled,
                    orientationMode = state.orientationMode,
                    themeConfig = state.themeConfig,
                    showBackgroundPlay = !state.isLandscape,
                    onSelectAudioTrack = callbacks.onSelectAudioTrack,
                    onSelectSubtitleTrack = callbacks.onSelectSubtitleTrack,
                    onToggleSubtitleAdjust = callbacks.onToggleSubtitleAdjust,
                    onToggleMute = callbacks.onToggleMute,
                    onToggleBackgroundPlay = callbacks.onToggleBackgroundPlay,
                    onCycleOrientation = callbacks.onCycleOrientation
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(
                state = state,
                callbacks = callbacks,
                accentColor = accentColor
            )
            VideoPlayerBottomControls(
                currentPositionMs = state.currentPositionMs,
                durationMs = state.durationMs,
                seekFraction = state.seekFraction,
                isPlaying = state.isPlaying,
                isLandscape = state.isLandscape,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                isDriveStream = state.isDriveItem,
                networkSpeedBps = state.networkSpeedBps,
                playbackSpeed = state.playbackSpeed,
                showSpeedSlider = state.showSpeedSlider,
                showSubtitleAdjust = state.showSubtitleAdjust,
                isBackgroundPlayEnabled = state.isBackgroundPlayEnabled,
                isPipSupported = state.isPipSupported,
                decoderMode = state.decoderMode,
                aspectMode = state.aspectMode,
                themeConfig = state.themeConfig,
                onSeekChange = callbacks.onSeekChange,
                onSeekFinished = callbacks.onSeekFinished,
                onPreviousClick = callbacks.onPreviousClick,
                onRewindClick = callbacks.onRewindClick,
                onTogglePlayPause = callbacks.onTogglePlayPause,
                onForwardClick = callbacks.onForwardClick,
                onNextClick = callbacks.onNextClick,
                onToggleSubtitleAdjust = callbacks.onToggleSubtitleAdjust,
                onToggleBackgroundPlay = callbacks.onToggleBackgroundPlay,
                onToggleSpeedSlider = callbacks.onToggleSpeedSlider,
                onEnterPip = callbacks.onEnterPip,
                onToggleDecoder = callbacks.onToggleDecoder,
                onCycleAspectMode = callbacks.onCycleAspectMode,
                onOpenThemeSheet = callbacks.onOpenThemeSheet
            )
        }
    }
}

@Composable
internal fun PlayerPopoversCluster(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = state.showSpeedSlider,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CompactSpeedSliderPopover(
                playbackSpeed = state.playbackSpeed,
                accentColor = accentColor,
                onSpeedChange = callbacks.onSpeedChange,
                onResetSpeed = callbacks.onResetSpeed,
                onDismiss = callbacks.onDismissSpeed,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        AnimatedVisibility(
            visible = state.showSubtitleAdjust,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SubtitleAdjustPopover(
                subtitleScale = state.themeConfig.sanitizedSubtitleScale,
                subtitleBottomFraction = state.themeConfig.sanitizedSubtitleBottomFraction,
                accentColor = accentColor,
                onScaleChange = callbacks.onSubtitleScaleChange,
                onBottomFractionChange = callbacks.onSubtitleBottomFractionChange,
                onReset = callbacks.onResetSubtitle,
                onDismiss = callbacks.onDismissSubtitle,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
internal fun AudioTrackDropdownIconButton(
    audioTracks: List<VideoTrackChoice>,
    icons: ResolvedPlayerIcons,
    iconTint: Color,
    accent: Color,
    onSelectAudioTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(icons.headphones, contentDescription = "Audio track", tint = iconTint)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (audioTracks.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No audio tracks") },
                    onClick = { expanded = false },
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
                            expanded = false
                        },
                        trailingIcon = {
                            if (track.selected) Text("✓", color = accent)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SubtitleTrackDropdownIconButton(
    subtitleTracks: List<VideoTrackChoice>,
    icons: ResolvedPlayerIcons,
    iconTint: Color,
    accent: Color,
    onSelectSubtitleTrack: (Int) -> Unit,
    onToggleSubtitleAdjust: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(icons.subtitles, contentDescription = "Subtitle track", tint = iconTint)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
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
                    expanded = false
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
                        expanded = false
                    },
                    trailingIcon = {
                        if (track.selected) Text("✓", color = accent)
                    }
                )
            }
        }
    }
}

@Composable
internal fun VerticalUtilityRail(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    containerColor: Color,
    shape: Shape,
    border: BorderStroke?,
    showDividers: Boolean,
    dividerColor: Color,
    modifier: Modifier = Modifier
) {
    val icons = remember(state.themeConfig.iconStyle) { resolvePlayerIcons(state.themeConfig.iconStyle) }
    val accent = Color(state.themeConfig.resolvedAccentArgb)
    val iconTint = Color(state.themeConfig.topBarIconColor.colorArgb)
    val activeContentTint = contrastOn(accent)
    val showLabels = state.themeConfig.showButtonLabels
    val orientationIcon = when (state.orientationMode) {
        VideoOrientationMode.PORTRAIT -> icons.portrait
        VideoOrientationMode.LANDSCAPE -> icons.landscape
        VideoOrientationMode.AUTO -> icons.autoRotate
    }

    Surface(
        color = containerColor,
        shape = shape,
        border = border,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .testTag("video_vertical_utility_rail")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (showDividers) 0.dp else 4.dp)
        ) {
            AudioTrackDropdownIconButton(
                audioTracks = state.audioTracks,
                icons = icons,
                iconTint = iconTint,
                accent = accent,
                onSelectAudioTrack = callbacks.onSelectAudioTrack
            )
            if (showDividers) {
                HorizontalDivider(color = dividerColor, modifier = Modifier.width(34.dp))
            }
            SubtitleTrackDropdownIconButton(
                subtitleTracks = state.subtitleTracks,
                icons = icons,
                iconTint = iconTint,
                accent = accent,
                onSelectSubtitleTrack = callbacks.onSelectSubtitleTrack,
                onToggleSubtitleAdjust = callbacks.onToggleSubtitleAdjust
            )
            if (showDividers) {
                HorizontalDivider(color = dividerColor, modifier = Modifier.width(34.dp))
            }
            IconButton(
                onClick = callbacks.onToggleMute,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (state.isMuted) icons.volumeOff else icons.volumeUp,
                    contentDescription = if (state.isMuted) "Unmute" else "Mute",
                    tint = iconTint
                )
            }
            if (showDividers) {
                HorizontalDivider(color = dividerColor, modifier = Modifier.width(34.dp))
            }
            Surface(
                color = if (state.isBackgroundPlayEnabled) accent.copy(alpha = 0.94f) else Color.Transparent,
                shape = RoundedCornerShape(if (showDividers) 4.dp else 12.dp),
                border = if (state.isBackgroundPlayEnabled) BorderStroke(1.2.dp, activeContentTint.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(if (showDividers) 4.dp else 12.dp))
                    .clickable(onClick = callbacks.onToggleBackgroundPlay)
                    .minimumInteractiveComponentSize()
                    .testTag("video_bg_play_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icons.backgroundPlay,
                        contentDescription = "Background Play",
                        tint = if (state.isBackgroundPlayEnabled) activeContentTint else iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                    if (showLabels) {
                        Text(
                            text = "BG",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isBackgroundPlayEnabled) activeContentTint else iconTint
                        )
                    }
                }
            }
            if (showDividers) {
                HorizontalDivider(color = dividerColor, modifier = Modifier.width(34.dp))
            }
            val isAutoOrientation = state.orientationMode == VideoOrientationMode.AUTO
            Surface(
                color = if (isAutoOrientation) accent.copy(alpha = 0.94f) else Color.Transparent,
                shape = RoundedCornerShape(if (showDividers) 4.dp else 12.dp),
                border = if (isAutoOrientation) BorderStroke(1.2.dp, activeContentTint.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(if (showDividers) 4.dp else 12.dp))
                    .clickable(onClick = callbacks.onCycleOrientation)
                    .minimumInteractiveComponentSize()
                    .testTag("video_rotate_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = orientationIcon,
                        contentDescription = "Rotate: ${state.orientationMode.label}",
                        tint = if (isAutoOrientation) activeContentTint else iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                    if (showLabels) {
                        Text(
                            text = state.orientationMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAutoOrientation) activeContentTint else iconTint
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CenterTransportCluster(
    icons: ResolvedPlayerIcons,
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    includePrevNext: Boolean,
    accentColor: Color,
    iconTint: Color,
    playContainerColor: Color,
    playIconTint: Color,
    playBorder: BorderStroke?,
    playShape: Shape,
    secondaryContainerColor: Color,
    secondaryBorder: BorderStroke?,
    secondaryShape: Shape,
    playSizeDp: Dp,
    playIconDp: Dp,
    secondaryIconDp: Dp,
    callbacks: PlayerControlsOverlayCallbacks,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (includePrevNext) {
            CenterActionCircle(
                icon = icons.prev,
                contentDescription = "Previous video",
                enabled = hasPrevious,
                iconSize = secondaryIconDp,
                containerSize = secondaryIconDp + 16.dp,
                containerColor = secondaryContainerColor,
                iconTint = iconTint,
                shape = secondaryShape,
                border = secondaryBorder,
                onClick = callbacks.onPreviousClick,
                testTag = "video_prev_button"
            )
        }
        CenterActionCircle(
            icon = icons.rewind,
            contentDescription = "Rewind 10 seconds",
            enabled = true,
            iconSize = secondaryIconDp + 4.dp,
            containerSize = secondaryIconDp + 22.dp,
            containerColor = secondaryContainerColor,
            iconTint = iconTint,
            shape = secondaryShape,
            border = secondaryBorder,
            onClick = callbacks.onRewindClick,
            testTag = "video_rewind_button"
        )
        IconButton(
            onClick = callbacks.onTogglePlayPause,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .darkRadialContrastHalo(alpha = 0.72f, radiusFactor = 0.85f)
                .size(playSizeDp + 10.dp)
                .testTag("video_play_pause_button")
        ) {
            Surface(
                color = playContainerColor,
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
        CenterActionCircle(
            icon = icons.forward,
            contentDescription = "Forward 10 seconds",
            enabled = true,
            iconSize = secondaryIconDp + 4.dp,
            containerSize = secondaryIconDp + 22.dp,
            containerColor = secondaryContainerColor,
            iconTint = iconTint,
            shape = secondaryShape,
            border = secondaryBorder,
            onClick = callbacks.onForwardClick,
            testTag = "video_forward_button"
        )
        if (includePrevNext) {
            CenterActionCircle(
                icon = icons.next,
                contentDescription = "Next video",
                enabled = hasNext,
                iconSize = secondaryIconDp,
                containerSize = secondaryIconDp + 16.dp,
                containerColor = secondaryContainerColor,
                iconTint = iconTint,
                shape = secondaryShape,
                border = secondaryBorder,
                onClick = callbacks.onNextClick,
                testTag = "video_next_button"
            )
        }
    }
}

@Composable
private fun CenterActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    iconSize: Dp,
    containerSize: Dp,
    containerColor: Color,
    iconTint: Color,
    shape: Shape,
    border: BorderStroke?,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .darkRadialContrastHalo(alpha = if (enabled) 0.66f else 0.35f, radiusFactor = 0.78f)
            .alpha(if (enabled) 1f else 0.45f)
            .testTag(testTag)
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            border = border,
            modifier = Modifier.size(containerSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
internal fun TopStatusInsetPadding(isLandscape: Boolean): Modifier =
    Modifier.windowInsetsPadding(
        if (isLandscape) {
            WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        } else {
            WindowInsets.statusBars.union(
                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
            )
        }
    )

@Composable
internal fun BottomNavInsetPadding(): Modifier =
    Modifier.windowInsetsPadding(
        WindowInsets.navigationBars.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
        )
    )

internal fun contrastOn(color: Color): Color =
    if (color.luminance() > 0.55f) Color.Black else Color.White

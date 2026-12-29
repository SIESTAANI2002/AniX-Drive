package com.animesh.anix.drive.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Theme 1: Dark Cinema
 * Theater vertical gradient scrims, center-screen ghost Play/Seek halo deck,
 * integrated top-right utility icons, and edge-to-edge slim seekbar.
 */
@Composable
internal fun DarkCinemaPlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val cfg = state.themeConfig
    val icons = remember(cfg.iconStyle) { resolvePlayerIcons(cfg.iconStyle) }
    val accent = Color(cfg.resolvedAccentArgb)
    val iconTint = Color(cfg.topBarIconColor.colorArgb)
    val showLabels = cfg.showButtonLabels

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Theater Scrim Header + Integrated Utility Icons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.84f),
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
                .then(TopStatusInsetPadding(state.isLandscape))
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_player_top_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopBarActionIconButton(
                    onClick = callbacks.onBackClick,
                    surfaceColor = Color.Transparent,
                    shape = CircleShape,
                    border = null,
                    useContrastHalo = true,
                    modifier = Modifier.testTag("video_back_button")
                ) {
                    Icon(icons.back, contentDescription = "Back", tint = iconTint)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = if (state.isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DriveHeaderActionsRow(
                    state = state,
                    callbacks = callbacks,
                    icons = icons,
                    iconTint = iconTint,
                    accent = accent,
                    surfaceColor = Color.Transparent,
                    shape = CircleShape,
                    border = null,
                    useHalo = true
                )
            }

            // Quiet scrimmed top-right utility row (no heavy pill box)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineUtilityControlsRow(
                    state = state,
                    callbacks = callbacks,
                    icons = icons,
                    iconTint = iconTint,
                    accent = accent,
                    showLabels = showLabels
                )
            }
        }

        // Center Theater Transport Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            CenterTransportCluster(
                icons = icons,
                isPlaying = state.isPlaying,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                includePrevNext = true,
                accentColor = accent,
                iconTint = iconTint,
                playContainerColor = Color.Black.copy(alpha = 0.36f),
                playIconTint = accent,
                playBorder = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                playShape = CircleShape,
                secondaryContainerColor = Color.Transparent,
                secondaryBorder = null,
                secondaryShape = CircleShape,
                playSizeDp = if (state.isLandscape) 56.dp else 66.dp,
                playIconDp = if (state.isLandscape) 32.dp else 38.dp,
                secondaryIconDp = if (state.isLandscape) 22.dp else 25.dp,
                callbacks = callbacks
            )
        }

        // Bottom Theater Scrim + Slim Edge-to-Edge Seekbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.62f),
                            Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
                .then(BottomNavInsetPadding())
                .padding(horizontal = 14.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag(if (state.isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(state = state, callbacks = callbacks, accentColor = accent)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatVideoDuration(state.currentPositionMs)}  /  ${formatVideoDuration(state.durationMs)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                NetworkSpeedBadge(
                    isDriveStream = state.isDriveItem,
                    networkSpeedBps = state.networkSpeedBps,
                    icon = icons.speed,
                    themeConfig = cfg
                )
            }

            ThemedSeekbar(
                seekFraction = state.seekFraction,
                style = PlayerSeekbarStyle.SLIM,
                accentColor = accent,
                onSeekChange = callbacks.onSeekChange,
                onSeekFinished = callbacks.onSeekFinished,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryToolChipsRow(state = state, callbacks = callbacks, icons = icons, showLabels = showLabels)
            }
        }
    }
}

/**
 * Theme 2: Frosted Neon
 * Floating translucent glass title island, right-edge vertical thumb utility rail,
 * and an inset floating glass bottom deck with Neon Gradient seekbar.
 */
@Composable
internal fun FrostedNeonPlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val cfg = state.themeConfig
    val icons = remember(cfg.iconStyle) { resolvePlayerIcons(cfg.iconStyle) }
    val accent = Color(cfg.resolvedAccentArgb)
    val iconTint = Color(cfg.topBarIconColor.colorArgb)
    val showLabels = cfg.showButtonLabels
    val glassBg = Color(0xFF0A101A).copy(alpha = cfg.sanitizedOpacity.coerceIn(0.45f, 0.90f))
    val neonBorder = BorderStroke(
        width = 1.3.dp,
        brush = Brush.linearGradient(listOf(accent, Color.White.copy(alpha = 0.80f), accent))
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating Frosted Title Island + Separate Glass Action Cluster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(TopStatusInsetPadding(state.isLandscape))
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag("video_player_top_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TopBarActionIconButton(
                onClick = callbacks.onBackClick,
                surfaceColor = glassBg,
                shape = RoundedCornerShape(14.dp),
                border = neonBorder,
                useContrastHalo = false,
                modifier = Modifier.testTag("video_back_button")
            ) {
                Icon(icons.back, contentDescription = "Back", tint = iconTint)
            }

            Surface(
                color = glassBg,
                shape = RoundedCornerShape(16.dp),
                border = neonBorder,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            DriveHeaderActionsRow(
                state = state,
                callbacks = callbacks,
                icons = icons,
                iconTint = iconTint,
                accent = accent,
                surfaceColor = glassBg,
                shape = RoundedCornerShape(14.dp),
                border = neonBorder,
                useHalo = false
            )
        }

        // Right-Edge Vertical Thumb Utility Rail
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            VerticalUtilityRail(
                state = state,
                callbacks = callbacks,
                containerColor = glassBg,
                shape = RoundedCornerShape(22.dp),
                border = neonBorder,
                showDividers = false,
                dividerColor = Color.Transparent
            )
        }

        // Bottom Popovers + Inset Floating Glass Control Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(BottomNavInsetPadding())
                .padding(horizontal = 14.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag(if (state.isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(state = state, callbacks = callbacks, accentColor = accent)

            Surface(
                color = glassBg,
                shape = RoundedCornerShape(22.dp),
                border = neonBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        NetworkSpeedBadge(
                            isDriveStream = state.isDriveItem,
                            networkSpeedBps = state.networkSpeedBps,
                            icon = icons.speed,
                            themeConfig = cfg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryToolChipsRow(state = state, callbacks = callbacks, icons = icons, showLabels = showLabels)
                        }
                    }

                    Spacer(modifier = Modifier.height(if (state.isLandscape) 4.dp else 6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatVideoDuration(state.currentPositionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White
                        )
                        ThemedSeekbar(
                            seekFraction = state.seekFraction,
                            style = PlayerSeekbarStyle.NEON_GRADIENT,
                            accentColor = accent,
                            onSeekChange = callbacks.onSeekChange,
                            onSeekFinished = callbacks.onSeekFinished,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatVideoDuration(state.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = accent
                        )
                    }

                    Spacer(modifier = Modifier.height(if (state.isLandscape) 4.dp else 6.dp))

                    ClassicTransportDeckRow(
                        state = state,
                        callbacks = callbacks,
                        icons = icons,
                        accent = accent,
                        iconTint = iconTint,
                        playSizeDp = if (state.isLandscape) 44.dp else 52.dp,
                        playIconDp = if (state.isLandscape) 26.dp else 30.dp,
                        secondaryIconDp = if (state.isLandscape) 20.dp else 22.dp,
                        playShape = CircleShape,
                        playBg = accent.copy(alpha = 0.22f),
                        playIconTint = Color.White,
                        playBorder = neonBorder
                    )
                }
            }
        }
    }
}

/**
 * Theme 4: Sunset Anime
 * Center Play + 10s skip overlay with warm sunset glow, paired with a dual-tier bottom
 * episode bar (Prev Ep / Next Ep + Wave seekbar + unified warm tool pill dock).
 */
@Composable
internal fun SunsetAnimePlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val cfg = state.themeConfig
    val icons = remember(cfg.iconStyle) { resolvePlayerIcons(cfg.iconStyle) }
    val accent = Color(cfg.resolvedAccentArgb)
    val iconTint = Color(cfg.topBarIconColor.colorArgb)
    val showLabels = cfg.showButtonLabels
    val warmScrim = Color(0xFF160B04)
    val pillBg = Color(0xFF1A0E07).copy(alpha = cfg.sanitizedOpacity.coerceIn(0.45f, 0.90f))
    val pillBorder = BorderStroke(1.2.dp, accent.copy(alpha = 0.78f))

    Column(modifier = Modifier.fillMaxSize()) {
        // Warm Sunset Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(warmScrim.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
                .then(TopStatusInsetPadding(state.isLandscape))
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag("video_player_top_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TopBarActionIconButton(
                onClick = callbacks.onBackClick,
                surfaceColor = pillBg,
                shape = CircleShape,
                border = pillBorder,
                useContrastHalo = false,
                modifier = Modifier.testTag("video_back_button")
            ) {
                Icon(icons.back, contentDescription = "Back", tint = iconTint)
            }

            Surface(
                color = pillBg,
                shape = RoundedCornerShape(22.dp),
                border = pillBorder,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.24f),
                        shape = CircleShape,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icons.movie, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFCC80),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            DriveHeaderActionsRow(
                state = state,
                callbacks = callbacks,
                icons = icons,
                iconTint = iconTint,
                accent = accent,
                surfaceColor = pillBg,
                shape = CircleShape,
                border = pillBorder,
                useHalo = false
            )
        }

        // Center Stream Deck: Rewind 10s • Play/Pause • Forward 10s
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            CenterTransportCluster(
                icons = icons,
                isPlaying = state.isPlaying,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                includePrevNext = false,
                accentColor = accent,
                iconTint = iconTint,
                playContainerColor = accent.copy(alpha = 0.94f),
                playIconTint = contrastOn(accent),
                playBorder = BorderStroke(2.dp, Color.White.copy(alpha = 0.45f)),
                playShape = CircleShape,
                secondaryContainerColor = warmScrim.copy(alpha = 0.68f),
                secondaryBorder = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                secondaryShape = CircleShape,
                playSizeDp = if (state.isLandscape) 58.dp else 68.dp,
                playIconDp = if (state.isLandscape) 34.dp else 40.dp,
                secondaryIconDp = if (state.isLandscape) 22.dp else 26.dp,
                callbacks = callbacks
            )
        }

        // Dual-Tier Anime Episode Bottom Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, warmScrim.copy(alpha = 0.72f), warmScrim.copy(alpha = 0.94f))
                    )
                )
                .then(BottomNavInsetPadding())
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag(if (state.isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(state = state, callbacks = callbacks, accentColor = accent)

            // Tier 1: Wave Seekbar + Episode Skip Row
            ThemedSeekbar(
                seekFraction = state.seekFraction,
                style = PlayerSeekbarStyle.WAVE,
                accentColor = accent,
                onSeekChange = callbacks.onSeekChange,
                onSeekFinished = callbacks.onSeekFinished,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EpisodeNavChip(
                        icon = icons.prev,
                        label = "Prev",
                        enabled = state.hasPrevious,
                        accent = accent,
                        bg = pillBg,
                        onClick = callbacks.onPreviousClick,
                        testTag = "video_prev_button"
                    )
                    Text(
                        text = formatVideoDuration(state.currentPositionMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                NetworkSpeedBadge(
                    isDriveStream = state.isDriveItem,
                    networkSpeedBps = state.networkSpeedBps,
                    icon = icons.speed,
                    themeConfig = cfg
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatVideoDuration(state.durationMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFFFCC80)
                    )
                    EpisodeNavChip(
                        icon = icons.next,
                        label = "Next",
                        enabled = state.hasNext,
                        accent = accent,
                        bg = pillBg,
                        onClick = callbacks.onNextClick,
                        testTag = "video_next_button"
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tier 2: Unified Warm Anime Utility & Tool Capsule
            Surface(
                color = pillBg,
                shape = RoundedCornerShape(22.dp),
                border = pillBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineUtilityControlsRow(
                        state = state,
                        callbacks = callbacks,
                        icons = icons,
                        iconTint = iconTint,
                        accent = accent,
                        showLabels = showLabels
                    )
                    SecondaryToolChipsRow(state = state, callbacks = callbacks, icons = icons, showLabels = showLabels)
                }
            }
        }
    }
}

/**
 * Theme 5: Monochrome
 * Crisp Swiss black-and-white editorial grid with a left-edge vertical studio rail,
 * hairline white dividers, sharp 4.dp rectangles, and Dashed precision seekbar.
 */
@Composable
internal fun MonochromePlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val cfg = state.themeConfig
    val icons = remember(cfg.iconStyle) { resolvePlayerIcons(cfg.iconStyle) }
    val accent = Color.White
    val iconTint = Color(cfg.topBarIconColor.colorArgb)
    val showLabels = cfg.showButtonLabels
    val studioBg = Color(0xFF090B0E).copy(alpha = 0.90f)
    val hairline = Color.White.copy(alpha = 0.65f)
    val sharpShape = RoundedCornerShape(4.dp)
    val sharpBorder = BorderStroke(1.dp, hairline)

    Column(modifier = Modifier.fillMaxSize()) {
        // Full-Width Architectural Top Header with 1.dp White Bottom Rule
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(studioBg)
                .then(TopStatusInsetPadding(state.isLandscape))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = if (state.isLandscape) 6.dp else 8.dp)
                    .testTag("video_player_top_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopBarActionIconButton(
                    onClick = callbacks.onBackClick,
                    surfaceColor = Color.Black,
                    shape = sharpShape,
                    border = sharpBorder,
                    useContrastHalo = false,
                    modifier = Modifier.testTag("video_back_button")
                ) {
                    Icon(icons.back, contentDescription = "Back", tint = iconTint)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.subtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFFB0BEC5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DriveHeaderActionsRow(
                    state = state,
                    callbacks = callbacks,
                    icons = icons,
                    iconTint = iconTint,
                    accent = accent,
                    surfaceColor = Color.Black,
                    shape = sharpShape,
                    border = sharpBorder,
                    useHalo = false
                )
            }
            HorizontalDivider(color = hairline, thickness = 1.dp)
        }

        // Left-Edge Vertical Swiss Studio Utility Rail
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            VerticalUtilityRail(
                state = state,
                callbacks = callbacks,
                containerColor = studioBg,
                shape = sharpShape,
                border = sharpBorder,
                showDividers = true,
                dividerColor = Color.White.copy(alpha = 0.30f)
            )
        }

        // Sharp Rectangular Studio Deck Anchored at Bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(studioBg)
                .testTag(if (state.isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(
                state = state,
                callbacks = callbacks,
                accentColor = accent,
                modifier = Modifier.padding(top = 6.dp)
            )

            HorizontalDivider(color = hairline, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(BottomNavInsetPadding())
                    .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NetworkSpeedBadge(
                        isDriveStream = state.isDriveItem,
                        networkSpeedBps = state.networkSpeedBps,
                        icon = icons.speed,
                        themeConfig = cfg
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SecondaryToolChipsRow(state = state, callbacks = callbacks, icons = icons, showLabels = showLabels)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatVideoDuration(state.currentPositionMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    ThemedSeekbar(
                        seekFraction = state.seekFraction,
                        style = PlayerSeekbarStyle.DASHED,
                        accentColor = Color.White,
                        onSeekChange = callbacks.onSeekChange,
                        onSeekFinished = callbacks.onSeekFinished,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatVideoDuration(state.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFB0BEC5)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                ClassicTransportDeckRow(
                    state = state,
                    callbacks = callbacks,
                    icons = icons,
                    accent = Color.White,
                    iconTint = Color.White,
                    playSizeDp = if (state.isLandscape) 42.dp else 48.dp,
                    playIconDp = if (state.isLandscape) 24.dp else 28.dp,
                    secondaryIconDp = if (state.isLandscape) 18.dp else 20.dp,
                    playShape = sharpShape,
                    playBg = Color.White,
                    playIconTint = Color.Black,
                    playBorder = sharpBorder
                )
            }
        }
    }
}

/**
 * Theme 6: Emerald OLED
 * True-black #000000 stealth HUD with floating Emerald-framed command strip under the header,
 * unobstructed center video, and asymmetric squircle pro deck with Glow Bar.
 */
@Composable
internal fun EmeraldOledPlayerOverlay(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks
) {
    val cfg = state.themeConfig
    val icons = remember(cfg.iconStyle) { resolvePlayerIcons(cfg.iconStyle) }
    val accent = Color(cfg.resolvedAccentArgb)
    val iconTint = Color(cfg.topBarIconColor.colorArgb)
    val showLabels = cfg.showButtonLabels
    val oledBlack = Color.Black.copy(alpha = 0.94f)
    val squircle = RoundedCornerShape(12.dp)
    val emeraldBorder = BorderStroke(1.6.dp, accent)

    Column(modifier = Modifier.fillMaxSize()) {
        // Stealth OLED Header + Left-Aligned Floating Emerald Command Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(TopStatusInsetPadding(state.isLandscape))
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_player_top_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopBarActionIconButton(
                    onClick = callbacks.onBackClick,
                    surfaceColor = oledBlack,
                    shape = squircle,
                    border = emeraldBorder,
                    useContrastHalo = false,
                    modifier = Modifier.testTag("video_back_button")
                ) {
                    Icon(icons.back, contentDescription = "Back", tint = iconTint)
                }

                Surface(
                    color = oledBlack,
                    shape = RoundedCornerShape(14.dp),
                    border = emeraldBorder,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                DriveHeaderActionsRow(
                    state = state,
                    callbacks = callbacks,
                    icons = icons,
                    iconTint = iconTint,
                    accent = accent,
                    surfaceColor = oledBlack,
                    shape = squircle,
                    border = emeraldBorder,
                    useHalo = false
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Left-Aligned Floating Emerald Command Strip
            Surface(
                color = oledBlack,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineUtilityControlsRow(
                        state = state,
                        callbacks = callbacks,
                        icons = icons,
                        iconTint = iconTint,
                        accent = accent,
                        showLabels = showLabels
                    )
                }
            }
        }

        // Unobstructed Center Video
        Spacer(modifier = Modifier.weight(1f))

        // True-Black OLED Pro HUD Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(BottomNavInsetPadding())
                .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                .testTag(if (state.isLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerPopoversCluster(state = state, callbacks = callbacks, accentColor = accent)

            Surface(
                color = oledBlack,
                shape = RoundedCornerShape(18.dp),
                border = emeraldBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (state.isLandscape) 6.dp else 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        NetworkSpeedBadge(
                            isDriveStream = state.isDriveItem,
                            networkSpeedBps = state.networkSpeedBps,
                            icon = icons.speed,
                            themeConfig = cfg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryToolChipsRow(state = state, callbacks = callbacks, icons = icons, showLabels = showLabels)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatVideoDuration(state.currentPositionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        ThemedSeekbar(
                            seekFraction = state.seekFraction,
                            style = PlayerSeekbarStyle.GLOW,
                            accentColor = accent,
                            onSeekChange = callbacks.onSeekChange,
                            onSeekFinished = callbacks.onSeekFinished,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatVideoDuration(state.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Asymmetric Pro Squircle Deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TransportSecondaryButton(
                                icon = icons.prev,
                                contentDescription = "Previous video",
                                enabled = state.hasPrevious,
                                iconSizeDp = if (state.isLandscape) 19.dp else 22.dp,
                                buttonStyle = PlayerButtonStyle.SQUIRCLE,
                                accentColor = accent,
                                iconTint = iconTint,
                                frostedAlpha = 0.94f,
                                onClick = callbacks.onPreviousClick,
                                testTag = "video_prev_button"
                            )
                            TransportSecondaryButton(
                                icon = icons.rewind,
                                contentDescription = "Rewind 10 seconds",
                                enabled = true,
                                iconSizeDp = if (state.isLandscape) 19.dp else 22.dp,
                                buttonStyle = PlayerButtonStyle.SQUIRCLE,
                                accentColor = accent,
                                iconTint = iconTint,
                                frostedAlpha = 0.94f,
                                onClick = callbacks.onRewindClick,
                                testTag = "video_rewind_button"
                            )
                        }

                        val playSize = if (state.isLandscape) 46.dp else 54.dp
                        IconButton(
                            onClick = callbacks.onTogglePlayPause,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(playSize + 6.dp)
                                .testTag("video_play_pause_button")
                        ) {
                            Surface(
                                color = accent,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier.size(playSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isPlaying) icons.pause else icons.play,
                                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                                        tint = contrastOn(accent),
                                        modifier = Modifier.size(if (state.isLandscape) 26.dp else 32.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TransportSecondaryButton(
                                icon = icons.forward,
                                contentDescription = "Forward 10 seconds",
                                enabled = true,
                                iconSizeDp = if (state.isLandscape) 19.dp else 22.dp,
                                buttonStyle = PlayerButtonStyle.SQUIRCLE,
                                accentColor = accent,
                                iconTint = iconTint,
                                frostedAlpha = 0.94f,
                                onClick = callbacks.onForwardClick,
                                testTag = "video_forward_button"
                            )
                            TransportSecondaryButton(
                                icon = icons.next,
                                contentDescription = "Next video",
                                enabled = state.hasNext,
                                iconSizeDp = if (state.isLandscape) 19.dp else 22.dp,
                                buttonStyle = PlayerButtonStyle.SQUIRCLE,
                                accentColor = accent,
                                iconTint = iconTint,
                                frostedAlpha = 0.94f,
                                onClick = callbacks.onNextClick,
                                testTag = "video_next_button"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveHeaderActionsRow(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    icons: ResolvedPlayerIcons,
    iconTint: Color,
    accent: Color,
    surfaceColor: Color,
    shape: Shape,
    border: BorderStroke?,
    useHalo: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (state.showExternalOpen) {
            TopBarActionIconButton(
                onClick = callbacks.onOpenExternal,
                surfaceColor = surfaceColor,
                shape = shape,
                border = border,
                useContrastHalo = useHalo,
                modifier = Modifier.testTag("video_open_external_button")
            ) {
                Icon(icons.openExternal, contentDescription = "Open with external player", tint = iconTint)
            }
        }
        if (state.isDriveItem && state.canDownload) {
            TopBarActionIconButton(
                onClick = callbacks.onDownloadClick,
                surfaceColor = surfaceColor,
                shape = shape,
                border = border,
                useContrastHalo = useHalo,
                modifier = Modifier.testTag("video_download_button")
            ) {
                if (state.isDownloadingToDevice) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                } else {
                    Icon(icons.download, contentDescription = "Download video", tint = iconTint)
                }
            }
        }
        if (state.isDriveItem) {
            TopBarActionIconButton(
                onClick = callbacks.onCloneClick,
                surfaceColor = surfaceColor,
                shape = shape,
                border = border,
                useContrastHalo = useHalo,
                modifier = Modifier.testTag("video_clone_button")
            ) {
                Icon(icons.cloudSync, contentDescription = "Clone to Another Drive", tint = accent)
            }
        }
    }
}

@Composable
private fun InlineUtilityControlsRow(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    icons: ResolvedPlayerIcons,
    iconTint: Color,
    accent: Color,
    showLabels: Boolean
) {
    val orientationIcon = when (state.orientationMode) {
        VideoOrientationMode.PORTRAIT -> icons.portrait
        VideoOrientationMode.LANDSCAPE -> icons.landscape
        VideoOrientationMode.AUTO -> icons.autoRotate
    }
    AudioTrackDropdownIconButton(
        audioTracks = state.audioTracks,
        icons = icons,
        iconTint = iconTint,
        accent = accent,
        onSelectAudioTrack = callbacks.onSelectAudioTrack
    )
    SubtitleTrackDropdownIconButton(
        subtitleTracks = state.subtitleTracks,
        icons = icons,
        iconTint = iconTint,
        accent = accent,
        onSelectSubtitleTrack = callbacks.onSelectSubtitleTrack,
        onToggleSubtitleAdjust = callbacks.onToggleSubtitleAdjust
    )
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
    ControlBarPillButton(
        icon = icons.backgroundPlay,
        contentDescription = "Background Play",
        label = if (showLabels) "BG" else null,
        themeConfig = state.themeConfig,
        highlighted = state.isBackgroundPlayEnabled,
        onClick = callbacks.onToggleBackgroundPlay,
        testTag = "video_bg_play_button"
    )
    Spacer(modifier = Modifier.width(2.dp))
    ControlBarPillButton(
        icon = orientationIcon,
        contentDescription = "Rotate: ${state.orientationMode.label}",
        label = if (showLabels) state.orientationMode.label else null,
        themeConfig = state.themeConfig,
        highlighted = state.orientationMode == VideoOrientationMode.AUTO,
        onClick = callbacks.onCycleOrientation,
        testTag = "video_rotate_button"
    )
}

@Composable
private fun SecondaryToolChipsRow(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    icons: ResolvedPlayerIcons,
    showLabels: Boolean
) {
    ControlBarPillButton(
        icon = icons.subtitleSize,
        contentDescription = "Subtitle size and height",
        label = if (showLabels) "Sub Pos" else null,
        themeConfig = state.themeConfig,
        highlighted = state.showSubtitleAdjust,
        onClick = callbacks.onToggleSubtitleAdjust,
        testTag = "video_subtitle_adjust_button"
    )
    ControlBarPillButton(
        icon = icons.speed,
        contentDescription = "Speed ${formatSpeedText(state.playbackSpeed)}x",
        label = if (showLabels) "${formatSpeedText(state.playbackSpeed)}x" else null,
        themeConfig = state.themeConfig,
        highlighted = state.showSpeedSlider,
        onClick = callbacks.onToggleSpeedSlider,
        testTag = "video_speed_button"
    )
    if (state.isPipSupported) {
        ControlBarPillButton(
            icon = icons.pip,
            contentDescription = "Picture in Picture",
            label = if (showLabels) "PiP" else null,
            themeConfig = state.themeConfig,
            highlighted = false,
            onClick = callbacks.onEnterPip,
            testTag = "video_pip_button"
        )
    }
    ControlBarPillButton(
        icon = icons.decoderChip,
        contentDescription = "Decoder ${state.decoderMode.label}",
        label = if (showLabels) state.decoderMode.label else null,
        themeConfig = state.themeConfig,
        highlighted = state.decoderMode != VideoDecoderMode.HARDWARE,
        onClick = callbacks.onToggleDecoder,
        testTag = "video_decoder_toggle"
    )
    ControlBarPillButton(
        icon = icons.aspect,
        contentDescription = "Aspect ${state.aspectMode.label}",
        label = if (showLabels) state.aspectMode.label else null,
        themeConfig = state.themeConfig,
        highlighted = state.aspectMode != VideoAspectMode.FIT,
        onClick = callbacks.onCycleAspectMode,
        testTag = "video_aspect_toggle"
    )
    ControlBarPillButton(
        icon = icons.palette,
        contentDescription = "Player Theme",
        label = if (showLabels) "Theme" else null,
        themeConfig = state.themeConfig,
        highlighted = false,
        onClick = callbacks.onOpenThemeSheet,
        testTag = "video_theme_button"
    )
}

@Composable
private fun ClassicTransportDeckRow(
    state: PlayerControlsOverlayState,
    callbacks: PlayerControlsOverlayCallbacks,
    icons: ResolvedPlayerIcons,
    accent: Color,
    iconTint: Color,
    playSizeDp: androidx.compose.ui.unit.Dp,
    playIconDp: androidx.compose.ui.unit.Dp,
    secondaryIconDp: androidx.compose.ui.unit.Dp,
    playShape: Shape,
    playBg: Color,
    playIconTint: Color,
    playBorder: BorderStroke?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = if (state.isLandscape) 12.dp else 10.dp,
            alignment = Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransportSecondaryButton(
            icon = icons.prev,
            contentDescription = "Previous video",
            enabled = state.hasPrevious,
            iconSizeDp = secondaryIconDp,
            buttonStyle = state.themeConfig.buttonStyle,
            accentColor = accent,
            iconTint = iconTint,
            frostedAlpha = state.themeConfig.sanitizedOpacity,
            onClick = callbacks.onPreviousClick,
            testTag = "video_prev_button"
        )
        TransportSecondaryButton(
            icon = icons.rewind,
            contentDescription = "Rewind 10 seconds",
            enabled = true,
            iconSizeDp = secondaryIconDp,
            buttonStyle = state.themeConfig.buttonStyle,
            accentColor = accent,
            iconTint = iconTint,
            frostedAlpha = state.themeConfig.sanitizedOpacity,
            onClick = callbacks.onRewindClick,
            testTag = "video_rewind_button"
        )
        IconButton(
            onClick = callbacks.onTogglePlayPause,
            modifier = Modifier
                .minimumInteractiveComponentSize()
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
                        imageVector = if (state.isPlaying) icons.pause else icons.play,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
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
            buttonStyle = state.themeConfig.buttonStyle,
            accentColor = accent,
            iconTint = iconTint,
            frostedAlpha = state.themeConfig.sanitizedOpacity,
            onClick = callbacks.onForwardClick,
            testTag = "video_forward_button"
        )
        TransportSecondaryButton(
            icon = icons.next,
            contentDescription = "Next video",
            enabled = state.hasNext,
            iconSizeDp = secondaryIconDp,
            buttonStyle = state.themeConfig.buttonStyle,
            accentColor = accent,
            iconTint = iconTint,
            frostedAlpha = state.themeConfig.sanitizedOpacity,
            onClick = callbacks.onNextClick,
            testTag = "video_next_button"
        )
    }
}

@Composable
private fun EpisodeNavChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    accent: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.72f else 0.25f)),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$label episode",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

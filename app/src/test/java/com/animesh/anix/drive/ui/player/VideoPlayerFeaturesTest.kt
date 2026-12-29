package com.animesh.anix.drive.ui.player

import com.animesh.anix.drive.domain.model.DriveItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlayerFeaturesTest {

    private class FakeKeyValueStore : PlayerKeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val floats = mutableMapOf<String, Float>()
        private val booleans = mutableMapOf<String, Boolean>()

        override fun getString(key: String, defaultValue: String?): String? = strings[key] ?: defaultValue
        override fun getFloat(key: String, defaultValue: Float): Float = floats[key] ?: defaultValue
        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
        override fun putString(key: String, value: String) {
            strings[key] = value
        }

        override fun putFloat(key: String, value: Float) {
            floats[key] = value
        }

        override fun putBoolean(key: String, value: Boolean) {
            booleans[key] = value
        }
    }

    @Test
    fun decoderCodecPolicyOrdersSoftwareAndHardwareWhilePreservingFallback() {
        val candidates = listOf(
            CodecSelectionCandidate("sw_avc", "c2.android.avc.decoder", true),
            CodecSelectionCandidate("hw_qti", "c2.qti.avc.decoder", false),
            CodecSelectionCandidate("sw_omx", "OMX.google.h264.decoder", null)
        )

        val hwOrder = VideoCodecSelectionPolicy.orderCodecs(candidates, VideoDecoderMode.HARDWARE, "video/avc")
        assertEquals(listOf("hw_qti", "sw_avc", "sw_omx"), hwOrder)

        val swOrder = VideoCodecSelectionPolicy.orderCodecs(candidates, VideoDecoderMode.SOFTWARE, "video/hevc")
        assertEquals(listOf("sw_avc", "sw_omx", "hw_qti"), swOrder)
    }

    @Test
    fun decoderCodecPolicyLeavesAudioCodecsUntouched() {
        val candidates = listOf(
            CodecSelectionCandidate("sw_aac", "c2.android.aac.decoder", true),
            CodecSelectionCandidate("hw_aac", "c2.qti.aac.decoder", false)
        )
        val audioOrder = VideoCodecSelectionPolicy.orderCodecs(candidates, VideoDecoderMode.HARDWARE, "audio/mp4a-latm")
        assertEquals(listOf("sw_aac", "hw_aac"), audioOrder)
    }

    @Test
    fun decoderCodecPolicyFallsBackGracefullyWhenNoSoftwareCodecReported() {
        val candidates = listOf(
            CodecSelectionCandidate("hw_only", "c2.qti.hevc.decoder", false)
        )
        val swOrder = VideoCodecSelectionPolicy.orderCodecs(candidates, VideoDecoderMode.SOFTWARE, "video/hevc")
        assertEquals(listOf("hw_only"), swOrder)
    }

    @Test
    fun networkSpeedFormattingDisplaysKbpsAndMbpsCleanly() {
        assertEquals("0 KB/s", NetworkSpeedTracker.formatSpeed(0L))
        assertEquals("1 KB/s", NetworkSpeedTracker.formatSpeed(512L))
        assertEquals("420 KB/s", NetworkSpeedTracker.formatSpeed(420L * 1024L))
        assertEquals("2.5 MB/s", NetworkSpeedTracker.formatSpeed((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun aspectModeCyclesThroughAllFiveModes() {
        assertEquals(VideoAspectMode.CROP, VideoAspectMode.FIT.next())
        assertEquals(VideoAspectMode.STRETCH, VideoAspectMode.CROP.next())
        assertEquals(VideoAspectMode.RATIO_16_9, VideoAspectMode.STRETCH.next())
        assertEquals(VideoAspectMode.RATIO_1_1, VideoAspectMode.RATIO_16_9.next())
        assertEquals(VideoAspectMode.FIT, VideoAspectMode.RATIO_1_1.next())
    }

    @Test
    fun orientationModeCyclesPortraitLandscapeAndAuto() {
        assertEquals(VideoOrientationMode.LANDSCAPE, VideoOrientationMode.PORTRAIT.next())
        assertEquals(VideoOrientationMode.AUTO, VideoOrientationMode.LANDSCAPE.next())
        assertEquals(VideoOrientationMode.PORTRAIT, VideoOrientationMode.AUTO.next())
    }

    @Test
    fun folderVideoPlaylistSupportsPreviousAndNextNavigation() {
        val folderItems = listOf(
            DriveItem(id = "f1", name = "Subfolder", mimeType = "application/vnd.google-apps.folder"),
            DriveItem(id = "v1", name = "Ep01.mkv", mimeType = "video/x-matroska", size = 1000L),
            DriveItem(id = "doc1", name = "Notes.txt", mimeType = "text/plain", size = 100L),
            DriveItem(id = "v2", name = "Ep02.mkv", mimeType = "video/x-matroska", size = 2000L),
            DriveItem(id = "v3", name = "Ep03.mp4", mimeType = "video/mp4", size = 3000L)
        )

        val state = VideoPlaylistBuilder.fromDriveSelection(folderItems[3], folderItems)
        assertEquals(3, state.entries.size)
        assertEquals(1, state.currentIndex)
        assertEquals("v2", state.currentEntry?.id)
        assertTrue(state.hasPrevious)
        assertTrue(state.hasNext)

        val prev = state.previous()
        assertEquals("v1", prev.currentEntry?.id)
        assertFalse(prev.hasPrevious)

        val next = state.next()
        assertEquals("v3", next.currentEntry?.id)
        assertFalse(next.hasNext)
    }

    @Test
    fun launchOriginControlsExternalPlayerButtonVisibility() {
        val driveEntry = VideoPlaylistEntry(
            id = "d1",
            targetOrSelfId = "d1",
            name = "Drive.mp4",
            mimeType = "video/mp4",
            launchOrigin = VideoLaunchOrigin.DRIVE
        )
        val downloadsEntry = VideoPlaylistEntry(
            id = "dl1",
            targetOrSelfId = "dl1",
            name = "Downloaded.mkv",
            mimeType = "video/x-matroska",
            isDriveItem = false,
            launchOrigin = VideoLaunchOrigin.DOWNLOADS
        )
        val phoneFileEntry = VideoPlaylistEntry(
            id = "ext1",
            targetOrSelfId = "ext1",
            name = "PhoneClip.mp4",
            mimeType = "video/mp4",
            isDriveItem = false,
            launchOrigin = VideoLaunchOrigin.EXTERNAL_FILE
        )

        assertTrue(driveEntry.showExternalOpenButton)
        assertTrue(downloadsEntry.showExternalOpenButton)
        assertFalse(phoneFileEntry.showExternalOpenButton)
    }

    @Test
    fun playerPreferencesPersistExpandedThemeHudAndBatteryOverlaySettings() {
        val store = FakeKeyValueStore()
        val prefs = VideoPlayerPreferences(store)

        val initial = prefs.load()
        assertEquals(PlayerThemePreset.CUSTOM, initial.themePreset)
        assertEquals(VideoDecoderMode.HARDWARE, initial.decoderMode)
        assertEquals(PlayerAccentColor.SKY_BLUE, initial.accentColor)
        assertEquals(PlayerIconStyle.CLASSIC, initial.iconStyle)
        assertFalse(initial.showButtonLabels)
        assertEquals(PlayerSeekbarStyle.STANDARD, initial.seekbarStyle)
        assertEquals(PlayerButtonStyle.FILLED_CIRCLE, initial.buttonStyle)
        assertEquals(PlayerButtonSize.STANDARD, initial.buttonSize)
        assertEquals(0.72f, initial.controlsOpacity, 0.001f)
        assertEquals(1.0f, initial.subtitleScale, 0.001f)
        assertEquals(0.08f, initial.subtitleBottomFraction, 0.001f)
        assertTrue(initial.showBatteryTimeOverlay)
        assertEquals(OverlayPlacement.TOP, initial.batteryOverlayPlacement)
        assertEquals(0.0f, initial.batteryOverlayHorizontalPadding, 0.001f)
        assertEquals(12f, initial.batteryOverlayTextSizeSp, 0.001f)
        assertEquals(PlayerGestureHudStyle.CENTER_PILL, initial.gestureHudStyle)

        val custom = VideoPlayerThemeConfig(
            themePreset = PlayerThemePreset.CUSTOM,
            decoderMode = VideoDecoderMode.SOFTWARE,
            accentColor = PlayerAccentColor.SAGE_GREEN,
            iconStyle = PlayerIconStyle.TECH_STUDIO,
            showButtonLabels = true,
            seekbarStyle = PlayerSeekbarStyle.NEON_GRADIENT,
            buttonStyle = PlayerButtonStyle.SQUIRCLE,
            buttonSize = PlayerButtonSize.LARGE,
            controlsOpacity = 0.0f,
            subtitleScale = 1.65f,
            subtitleBottomFraction = 0.42f,
            topBarButtonStyle = PlayerTopBarButtonStyle.SHARP_BOX,
            topBarBorderStyle = PlayerTopBarBorderStyle.NEON_GLOW,
            topBarIconColor = PlayerAccentColor.WARM_SAND,
            gestureHudStyle = PlayerGestureHudStyle.SIDE_VERTICAL,
            brightnessHudColor = PlayerAccentColor.GOLD,
            volumeHudColor = PlayerAccentColor.ELECTRIC_TEAL,
            showBatteryTimeOverlay = false,
            batteryOverlayPlacement = OverlayPlacement.BOTTOM,
            batteryOverlayOpacity = 0.55f,
            batteryOverlayPosition = -0.08f,
            batteryOverlayHorizontalPadding = 0.22f,
            batteryOverlayTextSizeSp = 17f,
            batteryOverlayTextColor = PlayerAccentColor.MINT
        )
        prefs.saveThemeConfig(custom)

        val reloaded = prefs.load()
        assertEquals(PlayerThemePreset.CUSTOM, reloaded.themePreset)
        assertEquals(VideoDecoderMode.SOFTWARE, reloaded.decoderMode)
        assertEquals(PlayerAccentColor.SAGE_GREEN, reloaded.accentColor)
        assertEquals(PlayerIconStyle.TECH_STUDIO, reloaded.iconStyle)
        assertTrue(reloaded.showButtonLabels)
        assertEquals(PlayerSeekbarStyle.NEON_GRADIENT, reloaded.seekbarStyle)
        assertEquals(PlayerButtonStyle.SQUIRCLE, reloaded.buttonStyle)
        assertEquals(PlayerButtonSize.LARGE, reloaded.buttonSize)
        assertEquals(0.0f, reloaded.controlsOpacity, 0.001f)
        assertEquals(1.65f, reloaded.subtitleScale, 0.001f)
        assertEquals(0.42f, reloaded.subtitleBottomFraction, 0.001f)
        assertEquals(PlayerTopBarButtonStyle.SHARP_BOX, reloaded.topBarButtonStyle)
        assertEquals(PlayerTopBarBorderStyle.NEON_GLOW, reloaded.topBarBorderStyle)
        assertEquals(PlayerAccentColor.WARM_SAND, reloaded.topBarIconColor)
        assertEquals(PlayerGestureHudStyle.SIDE_VERTICAL, reloaded.gestureHudStyle)
        assertEquals(PlayerAccentColor.GOLD, reloaded.brightnessHudColor)
        assertEquals(PlayerAccentColor.ELECTRIC_TEAL, reloaded.volumeHudColor)
        assertFalse(reloaded.showBatteryTimeOverlay)
        assertEquals(OverlayPlacement.BOTTOM, reloaded.batteryOverlayPlacement)
        assertEquals(0.55f, reloaded.batteryOverlayOpacity, 0.001f)
        assertEquals(-0.08f, reloaded.batteryOverlayPosition, 0.001f)
        assertEquals(0.22f, reloaded.batteryOverlayHorizontalPadding, 0.001f)
        assertEquals(17f, reloaded.batteryOverlayTextSizeSp, 0.001f)
        assertEquals(PlayerAccentColor.MINT, reloaded.batteryOverlayTextColor)

        val clampedConfig = VideoPlayerThemeConfig(
            batteryOverlayPosition = -0.50f,
            batteryOverlayHorizontalPadding = 0.90f,
            batteryOverlayTextSizeSp = 40f
        )
        assertEquals(-0.10f, clampedConfig.sanitizedBatteryOverlayPosition, 0.001f)
        assertEquals(0.35f, clampedConfig.sanitizedBatteryOverlayHorizontalPadding, 0.001f)
        assertEquals(22f, clampedConfig.sanitizedBatteryOverlayTextSizeSp, 0.001f)
        assertEquals(10f, clampedConfig.copy(batteryOverlayTextSizeSp = 4f).sanitizedBatteryOverlayTextSizeSp, 0.001f)
        assertEquals(0.50f, clampedConfig.copy(batteryOverlayPosition = 0.90f).sanitizedBatteryOverlayPosition, 0.001f)

        assertEquals(8, PlayerThemePreset.entries.size)
        assertEquals(18, PlayerAccentColor.entries.size)
        assertEquals(5, PlayerIconStyle.entries.size)
        assertEquals(5, PlayerTopBarButtonStyle.entries.size)
        assertEquals(5, PlayerTopBarBorderStyle.entries.size)
        assertEquals(9, PlayerSeekbarStyle.entries.size)
        assertEquals(6, PlayerButtonStyle.entries.size)
    }

    @Test
    fun lockedThemePresetsOverrideVisualsWhilePreservingLabelsOverlayDecoderAndSubtitles() {
        val base = VideoPlayerThemeConfig(
            themePreset = PlayerThemePreset.DARK_CINEMA,
            decoderMode = VideoDecoderMode.SOFTWARE,
            accentColor = PlayerAccentColor.ROSE_PINK,
            showButtonLabels = true,
            subtitleScale = 1.45f,
            subtitleBottomFraction = 0.25f,
            showBatteryTimeOverlay = true,
            batteryOverlayPlacement = OverlayPlacement.BOTTOM,
            batteryOverlayTextSizeSp = 18f,
            batteryOverlayTextColor = PlayerAccentColor.MINT
        )
        val theme1 = base.resolvedEffectiveConfig()
        assertEquals(PlayerAccentColor.GOLD, theme1.accentColor)
        assertEquals(PlayerIconStyle.MINIMAL_LINE, theme1.iconStyle)
        assertEquals(PlayerTopBarButtonStyle.FLAT, theme1.topBarButtonStyle)
        assertEquals(PlayerTopBarBorderStyle.NONE, theme1.topBarBorderStyle)
        assertTrue(theme1.showButtonLabels)
        assertEquals(OverlayPlacement.BOTTOM, theme1.batteryOverlayPlacement)
        assertEquals(18f, theme1.batteryOverlayTextSizeSp, 0.001f)
        assertEquals(PlayerAccentColor.MINT, theme1.batteryOverlayTextColor)
        assertEquals(VideoDecoderMode.SOFTWARE, theme1.decoderMode)
        assertEquals(1.45f, theme1.subtitleScale, 0.001f)
        assertEquals(0.25f, theme1.subtitleBottomFraction, 0.001f)

        val theme3M3 = base.copy(themePreset = PlayerThemePreset.MATERIAL_3)
            .resolvedEffectiveConfig(dynamicPrimaryArgb = 0xFF1A73E8L)
        assertEquals(0xFF1A73E8L, theme3M3.resolvedAccentArgb)
        assertEquals(PlayerTopBarButtonStyle.ACCENT_TINT, theme3M3.topBarButtonStyle)
        assertEquals(PlayerButtonStyle.SOFT_PILL, theme3M3.buttonStyle)

        val theme6 = base.copy(themePreset = PlayerThemePreset.EMERALD_OLED).resolvedEffectiveConfig()
        assertEquals(PlayerAccentColor.EMERALD, theme6.accentColor)
        assertEquals(PlayerTopBarBorderStyle.BOLD_DOUBLE, theme6.topBarBorderStyle)

        val theme7 = base.copy(themePreset = PlayerThemePreset.VELVET_ARCADE).resolvedEffectiveConfig()
        assertEquals(PlayerAccentColor.ROSE_PINK, theme7.accentColor)
        assertEquals(PlayerIconStyle.RETRO_BOLD, theme7.iconStyle)
        assertEquals(PlayerSeekbarStyle.SEGMENTED, theme7.seekbarStyle)

        val backToCustom = base.copy(themePreset = PlayerThemePreset.CUSTOM).resolvedEffectiveConfig()
        assertEquals(PlayerAccentColor.ROSE_PINK.colorArgb, backToCustom.resolvedAccentArgb)
    }

    @Test
    fun speedTextFormatsCleanlyAcrossSliderRange() {
        assertEquals("0.25", formatSpeedText(0.25f))
        assertEquals("1.0", formatSpeedText(1.0f))
        assertEquals("1.5", formatSpeedText(1.5f))
        assertEquals("2.75", formatSpeedText(2.75f))
        assertEquals("3.0", formatSpeedText(3.0f))
    }

    @Test
    fun layoutModeMappingKeepsMaterial3AndTheme7ClassicWhileDifferentiatingProThemes() {
        assertEquals(PlayerLayoutMode.CLASSIC, PlayerThemePreset.CUSTOM.layoutMode)
        assertEquals(PlayerLayoutMode.CLASSIC, PlayerThemePreset.MATERIAL_3.layoutMode)
        assertEquals(PlayerLayoutMode.CLASSIC, PlayerThemePreset.VELVET_ARCADE.layoutMode)

        assertEquals(PlayerLayoutMode.DARK_CINEMA_THEATER, PlayerThemePreset.DARK_CINEMA.layoutMode)
        assertEquals(PlayerLayoutMode.FROSTED_NEON_GLASS_DOCK, PlayerThemePreset.FROSTED_NEON.layoutMode)
        assertEquals(PlayerLayoutMode.SUNSET_ANIME_SPLIT, PlayerThemePreset.SUNSET_ANIME.layoutMode)
        assertEquals(PlayerLayoutMode.MONOCHROME_STUDIO_GRID, PlayerThemePreset.PURE_MONO.layoutMode)
        assertEquals(PlayerLayoutMode.EMERALD_OLED_HUD, PlayerThemePreset.EMERALD_OLED.layoutMode)

        val proModes = listOf(
            PlayerThemePreset.DARK_CINEMA.layoutMode,
            PlayerThemePreset.FROSTED_NEON.layoutMode,
            PlayerThemePreset.SUNSET_ANIME.layoutMode,
            PlayerThemePreset.PURE_MONO.layoutMode,
            PlayerThemePreset.EMERALD_OLED.layoutMode
        )
        assertEquals(5, proModes.distinct().size)
    }
}

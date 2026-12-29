package com.animesh.anix.drive.ui.player

import android.content.Context
import android.content.SharedPreferences

enum class VideoDecoderMode(val label: String) {
    HARDWARE("HW"),
    SOFTWARE("SW"),
    FFMPEG("FF");

    fun toggled(): VideoDecoderMode = when (this) {
        HARDWARE -> SOFTWARE
        SOFTWARE -> FFMPEG
        FFMPEG -> HARDWARE
    }
}

enum class VideoOrientationMode(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    AUTO("Auto");

    fun next(): VideoOrientationMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    CROP("Crop"),
    STRETCH("Stretch"),
    RATIO_16_9("16:9"),
    RATIO_1_1("1:1");

    fun next(): VideoAspectMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class PlayerLayoutMode {
    CLASSIC,
    DARK_CINEMA_THEATER,
    FROSTED_NEON_GLASS_DOCK,
    SUNSET_ANIME_SPLIT,
    MONOCHROME_STUDIO_GRID,
    EMERALD_OLED_HUD
}

enum class PlayerThemePreset(
    val label: String,
    val title: String,
    val description: String
) {
    CUSTOM(
        label = "Custom",
        title = "Custom Studio",
        description = "Full manual control over colors, icon packs, bars, seekbars, and overlays."
    ),
    DARK_CINEMA(
        label = "Theme 1",
        title = "Dark Cinema",
        description = "Theater scrim layout with center-screen Play/Seek halos, integrated top-right tools, and an edge-to-edge slim seekbar."
    ),
    FROSTED_NEON(
        label = "Theme 2",
        title = "Frosted Neon",
        description = "Floating frosted glass dock with Neon Gradient seekbar and a right-edge vertical thumb rail for audio, subs & rotation."
    ),
    MATERIAL_3(
        label = "Theme 3",
        title = "Material 3",
        description = "Follows your live app Material 3 color scheme automatically with tonal Accent Tint pills, M3 seekbar, and Soft Tone deck."
    ),
    SUNSET_ANIME(
        label = "Theme 4",
        title = "Sunset Anime",
        description = "Center Play/10s skip overlay paired with a dual-tier bottom episode bar, Wave seekbar, and scrollable anime tool dock."
    ),
    PURE_MONO(
        label = "Theme 5",
        title = "Monochrome",
        description = "Swiss editorial black-and-white grid with a left-edge vertical studio rail, hairline dividers, and Dashed precision seekbar."
    ),
    EMERALD_OLED(
        label = "Theme 6",
        title = "Emerald OLED",
        description = "True-black OLED stealth HUD with floating command strip, asymmetric squircle pro deck, and luminous Glow Bar."
    ),
    VELVET_ARCADE(
        label = "Theme 7",
        title = "Velvet Arcade",
        description = "Vibrant Rose Pink retro style with Segmented block seekbar, Arcade Bold icons, Neon Glow pill frames, and Soft Tone buttons."
    );

    val layoutMode: PlayerLayoutMode
        get() = when (this) {
            CUSTOM, MATERIAL_3, VELVET_ARCADE -> PlayerLayoutMode.CLASSIC
            DARK_CINEMA -> PlayerLayoutMode.DARK_CINEMA_THEATER
            FROSTED_NEON -> PlayerLayoutMode.FROSTED_NEON_GLASS_DOCK
            SUNSET_ANIME -> PlayerLayoutMode.SUNSET_ANIME_SPLIT
            PURE_MONO -> PlayerLayoutMode.MONOCHROME_STUDIO_GRID
            EMERALD_OLED -> PlayerLayoutMode.EMERALD_OLED_HUD
        }
}

enum class PlayerAccentColor(val label: String, val colorArgb: Long) {
    SKY_BLUE("Sky Blue", 0xFF8AB4F8),
    EMERALD("Emerald", 0xFF00E676),
    CYAN_TEAL("Teal Cyan", 0xFF26C6DA),
    MINT("Soft Mint", 0xFF69F0AE),
    SAGE_GREEN("M3 Sage", 0xFF81C784),
    SLATE_BLUE("M3 Slate", 0xFF90A4AE),
    TERRACOTTA("Terracotta", 0xFFE57373),
    WARM_SAND("M3 Sand", 0xFFE6C8A0),
    ICE_SILVER("Ice Silver", 0xFFCFD8DC),
    ELECTRIC_TEAL("Neon Teal", 0xFF1DE9B6),
    ROSE_PINK("Rose Pink", 0xFFFF6E9C),
    CORAL("Coral Red", 0xFFFF6B6B),
    SUNSET_ORANGE("Sunset", 0xFFFF9E40),
    AMBER("Amber", 0xFFFFD54F),
    GOLD("Champagne", 0xFFFFE082),
    VIOLET("Lavender", 0xFFB388FF),
    INDIGO_GLOW("Periwinkle", 0xFF7C8CFF),
    PURE_WHITE("Pure White", 0xFFFFFFFF)
}

enum class PlayerIconStyle(val label: String) {
    CLASSIC("Classic"),
    CINEMA_10S("Cinema 10s"),
    MINIMAL_LINE("Minimal Line"),
    TECH_STUDIO("Studio Tech"),
    RETRO_BOLD("Arcade Bold")
}

enum class PlayerSeekbarStyle(val label: String) {
    STANDARD("Standard"),
    THICK_PILL("Thick Pill"),
    SLIM("Slim Line"),
    WAVE("Wave"),
    DOTTED("Dotted"),
    GLOW("Glow Bar"),
    DASHED("Dashed"),
    NEON_GRADIENT("Neon Bar"),
    SEGMENTED("Segmented")
}

enum class PlayerButtonStyle(val label: String) {
    FILLED_CIRCLE("Filled"),
    GLASS("Glass"),
    OUTLINE("Outlined"),
    SQUIRCLE("Squircle"),
    MINIMAL_GHOST("Ghost"),
    SOFT_PILL("Soft Tone")
}

enum class PlayerButtonSize(
    val label: String,
    val playButtonDp: Float,
    val playIconDp: Float,
    val secondaryIconDp: Float
) {
    COMPACT("Compact", 44f, 26f, 20f),
    STANDARD("Standard", 52f, 32f, 24f),
    LARGE("Large", 60f, 36f, 28f)
}

enum class PlayerTopBarButtonStyle(val label: String) {
    PILL("Frosted Pill"),
    FLAT("Flat Minimal"),
    OUTLINED("Glass Outlined"),
    SHARP_BOX("Sharp Box"),
    ACCENT_TINT("Accent Tint")
}

enum class PlayerTopBarBorderStyle(val label: String) {
    NONE("No Border"),
    SUBTLE("White Hairline"),
    ACCENT("Accent Ring"),
    BOLD_DOUBLE("Bold Accent"),
    NEON_GLOW("Neon Glow")
}

enum class PlayerGestureHudStyle(val label: String) {
    CENTER_PILL("Center Pill"),
    SIDE_VERTICAL("Side Bars"),
    MINIMAL_RING("Minimal Ring")
}

enum class OverlayPlacement(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom")
}

data class VideoPlayerThemeConfig(
    val themePreset: PlayerThemePreset = PlayerThemePreset.CUSTOM,
    val decoderMode: VideoDecoderMode = VideoDecoderMode.HARDWARE,
    val accentColor: PlayerAccentColor = PlayerAccentColor.SKY_BLUE,
    val dynamicAccentArgb: Long? = null,
    val iconStyle: PlayerIconStyle = PlayerIconStyle.CLASSIC,
    val showButtonLabels: Boolean = false,
    val seekbarStyle: PlayerSeekbarStyle = PlayerSeekbarStyle.STANDARD,
    val buttonStyle: PlayerButtonStyle = PlayerButtonStyle.FILLED_CIRCLE,
    val buttonSize: PlayerButtonSize = PlayerButtonSize.STANDARD,
    val controlsOpacity: Float = 0.72f,
    val subtitleScale: Float = 1.0f,
    val subtitleBottomFraction: Float = 0.08f,
    val topBarButtonStyle: PlayerTopBarButtonStyle = PlayerTopBarButtonStyle.PILL,
    val topBarBorderStyle: PlayerTopBarBorderStyle = PlayerTopBarBorderStyle.SUBTLE,
    val topBarIconColor: PlayerAccentColor = PlayerAccentColor.PURE_WHITE,
    val gestureHudStyle: PlayerGestureHudStyle = PlayerGestureHudStyle.CENTER_PILL,
    val brightnessHudColor: PlayerAccentColor = PlayerAccentColor.AMBER,
    val volumeHudColor: PlayerAccentColor = PlayerAccentColor.SKY_BLUE,
    val showBatteryTimeOverlay: Boolean = true,
    val batteryOverlayPlacement: OverlayPlacement = OverlayPlacement.TOP,
    val batteryOverlayOpacity: Float = 0.86f,
    val batteryOverlayPosition: Float = 0.02f,
    val batteryOverlayHorizontalPadding: Float = 0.0f,
    val batteryOverlayTextSizeSp: Float = 12f,
    val batteryOverlayTextColor: PlayerAccentColor = PlayerAccentColor.PURE_WHITE
) {
    val resolvedAccentArgb: Long
        get() = dynamicAccentArgb ?: accentColor.colorArgb

    val sanitizedOpacity: Float
        get() = controlsOpacity.coerceIn(0.0f, 1.0f)

    val sanitizedSubtitleScale: Float
        get() = subtitleScale.coerceIn(0.5f, 2.2f)

    val sanitizedSubtitleBottomFraction: Float
        get() = subtitleBottomFraction.coerceIn(0.02f, 0.55f)

    val sanitizedBatteryOverlayOpacity: Float
        get() = batteryOverlayOpacity.coerceIn(0.0f, 1.0f)

    val sanitizedBatteryOverlayPosition: Float
        get() = batteryOverlayPosition.coerceIn(-0.10f, 0.50f)

    val sanitizedBatteryOverlayHorizontalPadding: Float
        get() = batteryOverlayHorizontalPadding.coerceIn(0.0f, 0.35f)

    val sanitizedBatteryOverlayTextSizeSp: Float
        get() = batteryOverlayTextSizeSp.coerceIn(10f, 22f)

    fun resolvedEffectiveConfig(dynamicPrimaryArgb: Long? = null): VideoPlayerThemeConfig = when (themePreset) {
        PlayerThemePreset.CUSTOM -> copy(dynamicAccentArgb = null)
        PlayerThemePreset.DARK_CINEMA -> copy(
            accentColor = PlayerAccentColor.GOLD,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.MINIMAL_LINE,
            seekbarStyle = PlayerSeekbarStyle.SLIM,
            buttonStyle = PlayerButtonStyle.MINIMAL_GHOST,
            buttonSize = PlayerButtonSize.STANDARD,
            controlsOpacity = 0.58f,
            topBarButtonStyle = PlayerTopBarButtonStyle.FLAT,
            topBarBorderStyle = PlayerTopBarBorderStyle.NONE,
            topBarIconColor = PlayerAccentColor.PURE_WHITE,
            gestureHudStyle = PlayerGestureHudStyle.SIDE_VERTICAL,
            brightnessHudColor = PlayerAccentColor.GOLD,
            volumeHudColor = PlayerAccentColor.ICE_SILVER
        )
        PlayerThemePreset.FROSTED_NEON -> copy(
            accentColor = PlayerAccentColor.ELECTRIC_TEAL,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.TECH_STUDIO,
            seekbarStyle = PlayerSeekbarStyle.NEON_GRADIENT,
            buttonStyle = PlayerButtonStyle.GLASS,
            buttonSize = PlayerButtonSize.STANDARD,
            controlsOpacity = 0.78f,
            topBarButtonStyle = PlayerTopBarButtonStyle.OUTLINED,
            topBarBorderStyle = PlayerTopBarBorderStyle.NEON_GLOW,
            topBarIconColor = PlayerAccentColor.ICE_SILVER,
            gestureHudStyle = PlayerGestureHudStyle.MINIMAL_RING,
            brightnessHudColor = PlayerAccentColor.AMBER,
            volumeHudColor = PlayerAccentColor.ELECTRIC_TEAL
        )
        PlayerThemePreset.MATERIAL_3 -> copy(
            accentColor = PlayerAccentColor.SKY_BLUE,
            dynamicAccentArgb = dynamicPrimaryArgb,
            iconStyle = PlayerIconStyle.CLASSIC,
            seekbarStyle = PlayerSeekbarStyle.STANDARD,
            buttonStyle = PlayerButtonStyle.SOFT_PILL,
            buttonSize = PlayerButtonSize.STANDARD,
            controlsOpacity = 0.80f,
            topBarButtonStyle = PlayerTopBarButtonStyle.ACCENT_TINT,
            topBarBorderStyle = PlayerTopBarBorderStyle.SUBTLE,
            topBarIconColor = PlayerAccentColor.PURE_WHITE,
            gestureHudStyle = PlayerGestureHudStyle.CENTER_PILL,
            brightnessHudColor = PlayerAccentColor.AMBER,
            volumeHudColor = PlayerAccentColor.SKY_BLUE
        )
        PlayerThemePreset.SUNSET_ANIME -> copy(
            accentColor = PlayerAccentColor.SUNSET_ORANGE,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.CINEMA_10S,
            seekbarStyle = PlayerSeekbarStyle.WAVE,
            buttonStyle = PlayerButtonStyle.FILLED_CIRCLE,
            buttonSize = PlayerButtonSize.STANDARD,
            controlsOpacity = 0.72f,
            topBarButtonStyle = PlayerTopBarButtonStyle.PILL,
            topBarBorderStyle = PlayerTopBarBorderStyle.ACCENT,
            topBarIconColor = PlayerAccentColor.PURE_WHITE,
            gestureHudStyle = PlayerGestureHudStyle.CENTER_PILL,
            brightnessHudColor = PlayerAccentColor.GOLD,
            volumeHudColor = PlayerAccentColor.SUNSET_ORANGE
        )
        PlayerThemePreset.PURE_MONO -> copy(
            accentColor = PlayerAccentColor.PURE_WHITE,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.MINIMAL_LINE,
            seekbarStyle = PlayerSeekbarStyle.DASHED,
            buttonStyle = PlayerButtonStyle.OUTLINE,
            buttonSize = PlayerButtonSize.COMPACT,
            controlsOpacity = 0.66f,
            topBarButtonStyle = PlayerTopBarButtonStyle.SHARP_BOX,
            topBarBorderStyle = PlayerTopBarBorderStyle.SUBTLE,
            topBarIconColor = PlayerAccentColor.PURE_WHITE,
            gestureHudStyle = PlayerGestureHudStyle.SIDE_VERTICAL,
            brightnessHudColor = PlayerAccentColor.PURE_WHITE,
            volumeHudColor = PlayerAccentColor.ICE_SILVER
        )
        PlayerThemePreset.EMERALD_OLED -> copy(
            accentColor = PlayerAccentColor.EMERALD,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.TECH_STUDIO,
            seekbarStyle = PlayerSeekbarStyle.GLOW,
            buttonStyle = PlayerButtonStyle.SQUIRCLE,
            buttonSize = PlayerButtonSize.STANDARD,
            controlsOpacity = 0.84f,
            topBarButtonStyle = PlayerTopBarButtonStyle.SHARP_BOX,
            topBarBorderStyle = PlayerTopBarBorderStyle.BOLD_DOUBLE,
            topBarIconColor = PlayerAccentColor.MINT,
            gestureHudStyle = PlayerGestureHudStyle.MINIMAL_RING,
            brightnessHudColor = PlayerAccentColor.AMBER,
            volumeHudColor = PlayerAccentColor.EMERALD
        )
        PlayerThemePreset.VELVET_ARCADE -> copy(
            accentColor = PlayerAccentColor.ROSE_PINK,
            dynamicAccentArgb = null,
            iconStyle = PlayerIconStyle.RETRO_BOLD,
            seekbarStyle = PlayerSeekbarStyle.SEGMENTED,
            buttonStyle = PlayerButtonStyle.SOFT_PILL,
            buttonSize = PlayerButtonSize.LARGE,
            controlsOpacity = 0.74f,
            topBarButtonStyle = PlayerTopBarButtonStyle.PILL,
            topBarBorderStyle = PlayerTopBarBorderStyle.NEON_GLOW,
            topBarIconColor = PlayerAccentColor.PURE_WHITE,
            gestureHudStyle = PlayerGestureHudStyle.CENTER_PILL,
            brightnessHudColor = PlayerAccentColor.VIOLET,
            volumeHudColor = PlayerAccentColor.ROSE_PINK
        )
    }
}

interface PlayerKeyValueStore {
    fun getString(key: String, defaultValue: String?): String?
    fun getFloat(key: String, defaultValue: Float): Float
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putString(key: String, value: String)
    fun putFloat(key: String, value: Float)
    fun putBoolean(key: String, value: Boolean)
}

class SharedPrefsPlayerStore(
    private val prefs: SharedPreferences
) : PlayerKeyValueStore {
    override fun getString(key: String, defaultValue: String?): String? =
        prefs.getString(key, defaultValue)

    override fun getFloat(key: String, defaultValue: Float): Float =
        prefs.getFloat(key, defaultValue)

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        prefs.getBoolean(key, defaultValue)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }
}

class VideoPlayerPreferences(
    private val store: PlayerKeyValueStore
) {
    constructor(context: Context) : this(
        SharedPrefsPlayerStore(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        )
    )

    fun load(): VideoPlayerThemeConfig {
        val preset = parseEnum(store.getString(KEY_THEME_PRESET, null), PlayerThemePreset.CUSTOM)
        val decoder = parseEnum(store.getString(KEY_DECODER_MODE, null), VideoDecoderMode.HARDWARE)
        val accent = parseEnum(store.getString(KEY_ACCENT_COLOR, null), PlayerAccentColor.SKY_BLUE)
        val iconStyle = parseIconStyle(store.getString(KEY_ICON_STYLE, null))
        val showLabels = store.getBoolean(KEY_SHOW_BUTTON_LABELS, false)
        val seekbar = parseEnum(store.getString(KEY_SEEKBAR_STYLE, null), PlayerSeekbarStyle.STANDARD)
        val buttonStyle = parseEnum(store.getString(KEY_BUTTON_STYLE, null), PlayerButtonStyle.FILLED_CIRCLE)
        val buttonSize = parseEnum(store.getString(KEY_BUTTON_SIZE, null), PlayerButtonSize.STANDARD)
        val opacity = store.getFloat(KEY_CONTROLS_OPACITY, 0.72f).coerceIn(0.0f, 1.0f)
        val subScale = store.getFloat(KEY_SUBTITLE_SCALE, 1.0f).coerceIn(0.5f, 2.2f)
        val subBottom = store.getFloat(KEY_SUBTITLE_BOTTOM_FRAC, 0.08f).coerceIn(0.02f, 0.55f)

        val topBarBtnStyle = parseEnum(store.getString(KEY_TOP_BAR_BTN_STYLE, null), PlayerTopBarButtonStyle.PILL)
        val topBarBorder = parseEnum(store.getString(KEY_TOP_BAR_BORDER_STYLE, null), PlayerTopBarBorderStyle.SUBTLE)
        val topBarIconColor = parseEnum(store.getString(KEY_TOP_BAR_ICON_COLOR, null), PlayerAccentColor.PURE_WHITE)
        val gestureHudStyle = parseEnum(store.getString(KEY_GESTURE_HUD_STYLE, null), PlayerGestureHudStyle.CENTER_PILL)
        val brightnessColor = parseEnum(store.getString(KEY_BRIGHTNESS_HUD_COLOR, null), PlayerAccentColor.AMBER)
        val volumeColor = parseEnum(store.getString(KEY_VOLUME_HUD_COLOR, null), PlayerAccentColor.SKY_BLUE)

        val showBatteryOverlay = store.getBoolean(KEY_SHOW_BATTERY_OVERLAY, true)
        val batteryPlacement = parseEnum(store.getString(KEY_BATTERY_PLACEMENT, null), OverlayPlacement.TOP)
        val batteryOpacity = store.getFloat(KEY_BATTERY_OPACITY, 0.86f).coerceIn(0.0f, 1.0f)
        val batteryPosition = store.getFloat(KEY_BATTERY_POSITION, 0.02f).coerceIn(-0.10f, 0.50f)
        val batteryHoriz = store.getFloat(KEY_BATTERY_HORIZ_PADDING, 0.0f).coerceIn(0.0f, 0.35f)
        val batteryTextSize = store.getFloat(KEY_BATTERY_TEXT_SIZE_SP, 12f).coerceIn(10f, 22f)
        val batteryTextColor = parseEnum(store.getString(KEY_BATTERY_TEXT_COLOR, null), PlayerAccentColor.PURE_WHITE)

        return VideoPlayerThemeConfig(
            themePreset = preset,
            decoderMode = decoder,
            accentColor = accent,
            iconStyle = iconStyle,
            showButtonLabels = showLabels,
            seekbarStyle = seekbar,
            buttonStyle = buttonStyle,
            buttonSize = buttonSize,
            controlsOpacity = opacity,
            subtitleScale = subScale,
            subtitleBottomFraction = subBottom,
            topBarButtonStyle = topBarBtnStyle,
            topBarBorderStyle = topBarBorder,
            topBarIconColor = topBarIconColor,
            gestureHudStyle = gestureHudStyle,
            brightnessHudColor = brightnessColor,
            volumeHudColor = volumeColor,
            showBatteryTimeOverlay = showBatteryOverlay,
            batteryOverlayPlacement = batteryPlacement,
            batteryOverlayOpacity = batteryOpacity,
            batteryOverlayPosition = batteryPosition,
            batteryOverlayHorizontalPadding = batteryHoriz,
            batteryOverlayTextSizeSp = batteryTextSize,
            batteryOverlayTextColor = batteryTextColor
        )
    }

    fun saveDecoderMode(mode: VideoDecoderMode) {
        store.putString(KEY_DECODER_MODE, mode.name)
    }

    fun saveThemeConfig(config: VideoPlayerThemeConfig) {
        store.putString(KEY_THEME_PRESET, config.themePreset.name)
        store.putString(KEY_DECODER_MODE, config.decoderMode.name)
        store.putString(KEY_ACCENT_COLOR, config.accentColor.name)
        store.putString(KEY_ICON_STYLE, config.iconStyle.name)
        store.putBoolean(KEY_SHOW_BUTTON_LABELS, config.showButtonLabels)
        store.putString(KEY_SEEKBAR_STYLE, config.seekbarStyle.name)
        store.putString(KEY_BUTTON_STYLE, config.buttonStyle.name)
        store.putString(KEY_BUTTON_SIZE, config.buttonSize.name)
        store.putFloat(KEY_CONTROLS_OPACITY, config.sanitizedOpacity)
        store.putFloat(KEY_SUBTITLE_SCALE, config.sanitizedSubtitleScale)
        store.putFloat(KEY_SUBTITLE_BOTTOM_FRAC, config.sanitizedSubtitleBottomFraction)

        store.putString(KEY_TOP_BAR_BTN_STYLE, config.topBarButtonStyle.name)
        store.putString(KEY_TOP_BAR_BORDER_STYLE, config.topBarBorderStyle.name)
        store.putString(KEY_TOP_BAR_ICON_COLOR, config.topBarIconColor.name)
        store.putString(KEY_GESTURE_HUD_STYLE, config.gestureHudStyle.name)
        store.putString(KEY_BRIGHTNESS_HUD_COLOR, config.brightnessHudColor.name)
        store.putString(KEY_VOLUME_HUD_COLOR, config.volumeHudColor.name)

        store.putBoolean(KEY_SHOW_BATTERY_OVERLAY, config.showBatteryTimeOverlay)
        store.putString(KEY_BATTERY_PLACEMENT, config.batteryOverlayPlacement.name)
        store.putFloat(KEY_BATTERY_OPACITY, config.sanitizedBatteryOverlayOpacity)
        store.putFloat(KEY_BATTERY_POSITION, config.sanitizedBatteryOverlayPosition)
        store.putFloat(KEY_BATTERY_HORIZ_PADDING, config.sanitizedBatteryOverlayHorizontalPadding)
        store.putFloat(KEY_BATTERY_TEXT_SIZE_SP, config.sanitizedBatteryOverlayTextSizeSp)
        store.putString(KEY_BATTERY_TEXT_COLOR, config.batteryOverlayTextColor.name)
    }

    private fun parseIconStyle(raw: String?): PlayerIconStyle {
        if (raw.isNullOrBlank()) return PlayerIconStyle.CLASSIC
        return when (raw) {
            "FILLED" -> PlayerIconStyle.CLASSIC
            "OUTLINED" -> PlayerIconStyle.MINIMAL_LINE
            "ROUNDED" -> PlayerIconStyle.CINEMA_10S
            "TWO_TONE" -> PlayerIconStyle.TECH_STUDIO
            "SHARP" -> PlayerIconStyle.RETRO_BOLD
            else -> runCatching { enumValueOf<PlayerIconStyle>(raw) }.getOrDefault(PlayerIconStyle.CLASSIC)
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "drivecloner_video_player_prefs"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_DECODER_MODE = "decoder_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_ICON_STYLE = "icon_style"
        private const val KEY_SHOW_BUTTON_LABELS = "show_button_labels"
        private const val KEY_SEEKBAR_STYLE = "seekbar_style"
        private const val KEY_BUTTON_STYLE = "button_style"
        private const val KEY_BUTTON_SIZE = "button_size"
        private const val KEY_CONTROLS_OPACITY = "controls_opacity"
        private const val KEY_SUBTITLE_SCALE = "subtitle_scale"
        private const val KEY_SUBTITLE_BOTTOM_FRAC = "subtitle_bottom_fraction"
        private const val KEY_TOP_BAR_BTN_STYLE = "top_bar_btn_style"
        private const val KEY_TOP_BAR_BORDER_STYLE = "top_bar_border_style"
        private const val KEY_TOP_BAR_ICON_COLOR = "top_bar_icon_color"
        private const val KEY_GESTURE_HUD_STYLE = "gesture_hud_style"
        private const val KEY_BRIGHTNESS_HUD_COLOR = "brightness_hud_color"
        private const val KEY_VOLUME_HUD_COLOR = "volume_hud_color"
        private const val KEY_SHOW_BATTERY_OVERLAY = "show_battery_overlay"
        private const val KEY_BATTERY_PLACEMENT = "battery_placement"
        private const val KEY_BATTERY_OPACITY = "battery_opacity"
        private const val KEY_BATTERY_POSITION = "battery_position"
        private const val KEY_BATTERY_HORIZ_PADDING = "battery_horiz_padding"
        private const val KEY_BATTERY_TEXT_SIZE_SP = "battery_text_size_sp"
        private const val KEY_BATTERY_TEXT_COLOR = "battery_text_color"
    }
}

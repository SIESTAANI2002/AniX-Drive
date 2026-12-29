package com.animesh.anix.drive.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeAppearanceMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System Dynamic"),
    COBALT_MERIDIAN("Cobalt Meridian"),
    TERRACOTTA_CLAY("Terracotta Clay"),
    SAFFRON_OCHRE("Saffron Ochre"),
    VIRIDIAN_MOSS("Viridian Moss"),
    AMETHYST_DUSK("Amethyst Dusk"),
    TITANIUM_SLATE("Titanium Slate"),
    CRIMSON_VERMILION("Crimson Vermilion"),
    CERULEAN_LAGOON("Cerulean Lagoon"),
    MINT_CELADON("Mint Celadon"),
    COPPER_SIENNA("Copper Sienna"),
    NEON_BERRY("Neon Berry"),
    DESERT_CORAL("Desert Coral");

    fun isDarkMode(
        isSystemDark: Boolean,
        appearanceMode: ThemeAppearanceMode = ThemeManager.appearanceMode.value
    ): Boolean = when (appearanceMode) {
        ThemeAppearanceMode.SYSTEM -> isSystemDark
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.DARK -> true
    }
}

object ThemeManager {
    private const val PREFS_NAME = "app_theme_prefs"
    private const val KEY_THEME_MODE = "key_theme_mode"
    private const val KEY_APPEARANCE_MODE = "key_appearance_mode"
    private const val KEY_AMOLED_BLACK = "key_amoled_black"

    private lateinit var prefs: SharedPreferences

    private val _themeMode = MutableStateFlow(AppThemeMode.COBALT_MERIDIAN)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _appearanceMode = MutableStateFlow(ThemeAppearanceMode.SYSTEM)
    val appearanceMode: StateFlow<ThemeAppearanceMode> = _appearanceMode.asStateFlow()

    private val _isAmoledBlack = MutableStateFlow(false)
    val isAmoledBlack: StateFlow<Boolean> = _isAmoledBlack.asStateFlow()

    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedRawMode = prefs.getString(KEY_THEME_MODE, AppThemeMode.COBALT_MERIDIAN.name)
                ?: AppThemeMode.COBALT_MERIDIAN.name

            val hasAppearanceKey = prefs.contains(KEY_APPEARANCE_MODE)
            val hasAmoledKey = prefs.contains(KEY_AMOLED_BLACK)

            val (migratedPalette, migratedAppearance, migratedAmoled) = migrateLegacyThemeState(savedRawMode)

            _themeMode.value = migratedPalette
            _appearanceMode.value = if (hasAppearanceKey) {
                runCatching {
                    ThemeAppearanceMode.valueOf(
                        prefs.getString(KEY_APPEARANCE_MODE, ThemeAppearanceMode.SYSTEM.name)!!
                    )
                }.getOrDefault(migratedAppearance)
            } else {
                migratedAppearance
            }
            _isAmoledBlack.value = if (hasAmoledKey) {
                prefs.getBoolean(KEY_AMOLED_BLACK, false)
            } else {
                migratedAmoled
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        }
    }

    fun setAppearanceMode(mode: ThemeAppearanceMode) {
        _appearanceMode.value = mode
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
        }
    }

    fun setAmoledBlack(enabled: Boolean) {
        _isAmoledBlack.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean(KEY_AMOLED_BLACK, enabled).apply()
        }
    }

    fun isDarkActive(isSystemDark: Boolean): Boolean =
        _themeMode.value.isDarkMode(isSystemDark, _appearanceMode.value)

    fun summaryLabel(isSystemDark: Boolean): String {
        val isDark = isDarkActive(isSystemDark)
        val tone = when (_appearanceMode.value) {
            ThemeAppearanceMode.SYSTEM -> if (isDark && _isAmoledBlack.value) "Auto • AMOLED" else "Auto"
            ThemeAppearanceMode.LIGHT -> "Light"
            ThemeAppearanceMode.DARK -> if (_isAmoledBlack.value) "AMOLED" else "Dark"
        }
        return "${_themeMode.value.displayName} ($tone)"
    }

    private fun migrateLegacyThemeState(rawMode: String): Triple<AppThemeMode, ThemeAppearanceMode, Boolean> {
        runCatching { AppThemeMode.valueOf(rawMode) }.getOrNull()?.let { exact ->
            return Triple(exact, ThemeAppearanceMode.SYSTEM, false)
        }
        return when (rawMode) {
            "AMOLED_BLACK" -> Triple(AppThemeMode.COBALT_MERIDIAN, ThemeAppearanceMode.DARK, true)
            "DARK" -> Triple(AppThemeMode.SYSTEM, ThemeAppearanceMode.DARK, false)
            "LIGHT" -> Triple(AppThemeMode.SYSTEM, ThemeAppearanceMode.LIGHT, false)
            "MIDNIGHT_INDIGO" -> Triple(AppThemeMode.COBALT_MERIDIAN, ThemeAppearanceMode.DARK, false)
            "NORDIC_FROST" -> Triple(AppThemeMode.COBALT_MERIDIAN, ThemeAppearanceMode.LIGHT, false)
            "EMERALD_SLATE" -> Triple(AppThemeMode.VIRIDIAN_MOSS, ThemeAppearanceMode.LIGHT, false)
            "WARM_ESPRESSO" -> Triple(AppThemeMode.SAFFRON_OCHRE, ThemeAppearanceMode.DARK, false)
            "ROYAL_PLUM" -> Triple(AppThemeMode.AMETHYST_DUSK, ThemeAppearanceMode.DARK, false)
            "ADAPTIVE_OCEAN_TEAL" -> Triple(AppThemeMode.COBALT_MERIDIAN, ThemeAppearanceMode.SYSTEM, false)
            "ADAPTIVE_CRIMSON_VELVET" -> Triple(AppThemeMode.TERRACOTTA_CLAY, ThemeAppearanceMode.SYSTEM, false)
            "ADAPTIVE_SUNSET_AMBER" -> Triple(AppThemeMode.SAFFRON_OCHRE, ThemeAppearanceMode.SYSTEM, false)
            "ADAPTIVE_BOTANICAL_SAGE", "ADAPTIVE_CYBER_MINT" -> Triple(AppThemeMode.VIRIDIAN_MOSS, ThemeAppearanceMode.SYSTEM, false)
            "ADAPTIVE_GRAPHITE_MONO" -> Triple(AppThemeMode.TITANIUM_SLATE, ThemeAppearanceMode.SYSTEM, false)
            else -> Triple(AppThemeMode.COBALT_MERIDIAN, ThemeAppearanceMode.SYSTEM, false)
        }
    }
}

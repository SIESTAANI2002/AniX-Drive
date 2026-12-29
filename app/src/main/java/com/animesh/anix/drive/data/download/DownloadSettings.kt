package com.animesh.anix.drive.data.download

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DownloadLocationMode(
    val title: String,
    val subtitle: String
) {
    APP_DOWNLOADS(
        title = "App Downloads",
        subtitle = "App-managed AniXDrive folder"
    ),
    PUBLIC_DOWNLOADS(
        title = "Public Downloads",
        subtitle = "Device Downloads/AniXDrive folder"
    ),
    CUSTOM_TREE(
        title = "Custom Folder",
        subtitle = "Folder selected via system picker"
    )
}

enum class DownloadTitleDisplayMode(
    val title: String,
    val subtitle: String
) {
    THREE_LINES(
        title = "3 lines (Full wrap)",
        subtitle = "Wraps up to 3 lines so episode numbers stay visible"
    ),
    TWO_LINES_MIDDLE(
        title = "2 lines + smart middle trim",
        subtitle = "Preserves start of name and trailing episode number"
    ),
    UNLIMITED(
        title = "Unlimited wrap",
        subtitle = "Shows the complete filename without line limits"
    )
}

data class DownloadSettings(
    val locationMode: DownloadLocationMode = DownloadLocationMode.APP_DOWNLOADS,
    val customTreeUri: String? = null,
    val customFolderName: String? = null,
    val maxParallelDownloads: Int = DEFAULT_PARALLEL_DOWNLOADS,
    val titleDisplayMode: DownloadTitleDisplayMode = DownloadTitleDisplayMode.THREE_LINES
) {
    val sanitizedMaxParallel: Int
        get() = maxParallelDownloads.coerceIn(MIN_PARALLEL_DOWNLOADS, MAX_PARALLEL_DOWNLOADS)

    val resolvedLocationLabel: String
        get() = when (locationMode) {
            DownloadLocationMode.APP_DOWNLOADS -> "App / AniXDrive"
            DownloadLocationMode.PUBLIC_DOWNLOADS -> "Downloads / AniXDrive"
            DownloadLocationMode.CUSTOM_TREE ->
                customFolderName?.takeIf { it.isNotBlank() } ?: "Custom folder"
        }

    companion object {
        const val MIN_PARALLEL_DOWNLOADS = 1
        const val MAX_PARALLEL_DOWNLOADS = 8
        const val DEFAULT_PARALLEL_DOWNLOADS = 3

        fun clampParallel(value: Int): Int =
            value.coerceIn(MIN_PARALLEL_DOWNLOADS, MAX_PARALLEL_DOWNLOADS)
    }
}

class DownloadSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<DownloadSettings> = _settings.asStateFlow()

    fun current(): DownloadSettings = _settings.value

    fun setLocationMode(mode: DownloadLocationMode) {
        val effectiveMode = if (mode == DownloadLocationMode.CUSTOM_TREE &&
            _settings.value.customTreeUri.isNullOrBlank()
        ) {
            DownloadLocationMode.APP_DOWNLOADS
        } else {
            mode
        }
        prefs.edit().putString(KEY_LOCATION_MODE, effectiveMode.name).apply()
        _settings.value = _settings.value.copy(locationMode = effectiveMode)
    }

    fun setCustomTree(uri: Uri, displayName: String?) {
        val cleanName = displayName?.takeIf { it.isNotBlank() } ?: "Custom folder"
        val uriStr = uri.toString()
        prefs.edit()
            .putString(KEY_LOCATION_MODE, DownloadLocationMode.CUSTOM_TREE.name)
            .putString(KEY_CUSTOM_TREE_URI, uriStr)
            .putString(KEY_CUSTOM_FOLDER_NAME, cleanName)
            .apply()
        _settings.value = _settings.value.copy(
            locationMode = DownloadLocationMode.CUSTOM_TREE,
            customTreeUri = uriStr,
            customFolderName = cleanName
        )
    }

    fun setMaxParallelDownloads(count: Int) {
        val clamped = DownloadSettings.clampParallel(count)
        prefs.edit().putInt(KEY_MAX_PARALLEL, clamped).apply()
        _settings.value = _settings.value.copy(maxParallelDownloads = clamped)
    }

    fun setTitleDisplayMode(mode: DownloadTitleDisplayMode) {
        prefs.edit().putString(KEY_TITLE_DISPLAY_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(titleDisplayMode = mode)
    }

    private fun load(): DownloadSettings {
        val mode = prefs.getString(KEY_LOCATION_MODE, null)
            ?.let { raw -> runCatching { DownloadLocationMode.valueOf(raw) }.getOrNull() }
            ?: DownloadLocationMode.APP_DOWNLOADS
        val customUri = prefs.getString(KEY_CUSTOM_TREE_URI, null)
        val customName = prefs.getString(KEY_CUSTOM_FOLDER_NAME, null)
        val maxParallel = DownloadSettings.clampParallel(
            prefs.getInt(KEY_MAX_PARALLEL, DownloadSettings.DEFAULT_PARALLEL_DOWNLOADS)
        )
        val titleMode = prefs.getString(KEY_TITLE_DISPLAY_MODE, null)
            ?.let { raw -> runCatching { DownloadTitleDisplayMode.valueOf(raw) }.getOrNull() }
            ?: DownloadTitleDisplayMode.THREE_LINES
        val safeMode = if (mode == DownloadLocationMode.CUSTOM_TREE && customUri.isNullOrBlank()) {
            DownloadLocationMode.APP_DOWNLOADS
        } else {
            mode
        }
        return DownloadSettings(
            locationMode = safeMode,
            customTreeUri = customUri,
            customFolderName = customName,
            maxParallelDownloads = maxParallel,
            titleDisplayMode = titleMode
        )
    }

    companion object {
        private const val PREFS_NAME = "drivecloner_download_settings"
        private const val KEY_LOCATION_MODE = "location_mode"
        private const val KEY_CUSTOM_TREE_URI = "custom_tree_uri"
        private const val KEY_CUSTOM_FOLDER_NAME = "custom_folder_name"
        private const val KEY_MAX_PARALLEL = "max_parallel_downloads"
        private const val KEY_TITLE_DISPLAY_MODE = "title_display_mode"
    }
}

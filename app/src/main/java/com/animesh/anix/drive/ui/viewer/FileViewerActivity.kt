package com.animesh.anix.drive.ui.viewer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.R
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.ui.player.VideoLaunchOrigin
import com.animesh.anix.drive.ui.player.VideoPlayerActivity
import com.animesh.anix.drive.ui.player.VideoPlaylistEntry
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.MyApplicationTheme
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FileViewerActivity : ComponentActivity() {

    private var activeSource by mutableStateOf<ViewerDocumentSource.LocalSource?>(null)
    private var launchedAliasBrandTitle by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureSlideTransitions()
        launchedAliasBrandTitle = readAliasBrandTitle()
        activeSource = resolveSourceWithFallbacks(intent)

        if (activeSource?.fileType == DriveFileType.VIDEO) {
            forwardToVideoPlayer(activeSource!!)
            return
        }
        activeSource?.let { recordLocalRecentAsync(it) }

        val driveRepository = (application as? AniXDriveApp)?.container?.driveRepository

        setContent {
            val view = LocalView.current
            val themeMode by ThemeManager.themeMode.collectAsState()
            val appearanceMode by ThemeManager.appearanceMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDarkApp = themeMode.isDarkMode(systemDark, appearanceMode)
            val currentSource = activeSource
            val useLightSystemBars = currentSource?.fileType == DriveFileType.PDF && !isDarkApp

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = useLightSystemBars
                controller.isAppearanceLightNavigationBars = useLightSystemBars
            }

            MyApplicationTheme {
                if (currentSource == null) {
                    UnsupportedIntentScreen(
                        onClose = { finishWithSlideDown() }
                    )
                } else {
                    BackHandler {
                        finishWithSlideDown()
                    }
                    ViewerHostRouter(
                        source = currentSource,
                        driveRepository = driveRepository,
                        launchedAliasTitle = launchedAliasBrandTitle,
                        onDismiss = { finishWithSlideDown() },
                        onCloneClick = null
                    )
                }
            }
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
        com.animesh.anix.drive.data.cache.CacheCleanupManager.cleanExpiredCachesAsync(this)
        finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overridePendingTransition(R.anim.player_host_stay, R.anim.player_slide_out_bottom)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchedAliasBrandTitle = readAliasBrandTitle()
        val resolved = resolveSourceWithFallbacks(intent)
        if (resolved?.fileType == DriveFileType.VIDEO) {
            forwardToVideoPlayer(resolved)
            return
        }
        resolved?.let { recordLocalRecentAsync(it) }
        activeSource = resolved
    }

    private fun recordLocalRecentAsync(source: ViewerDocumentSource.LocalSource) {
        val repo = (application as? AniXDriveApp)?.container?.recentHistoryRepository ?: return
        val historyKey = intent?.getStringExtra(EXTRA_HISTORY_ENTRY_KEY)?.takeIf { it.isNotBlank() }
        lifecycleScope.launch(Dispatchers.IO) {
            if (historyKey != null) {
                repo.touchEntryViewed(historyKey)
            } else {
                repo.recordLocalFile(
                    uriString = source.uri.toString(),
                    displayName = source.displayName,
                    mimeType = source.effectiveMimeType,
                    sizeBytes = source.sizeBytes,
                    isFromDownloads = source.isFromDownloads
                )
            }
        }
    }

    private fun readAliasBrandTitle(): String? {
        return runCatching {
            val component = intent?.component ?: componentName ?: return@runCatching null
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getActivityInfo(
                    component,
                    PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getActivityInfo(component, PackageManager.GET_META_DATA)
            }
            info.metaData?.getString("com.animesh.anix.drive.viewer.BRAND_TITLE")
        }.getOrNull()
    }

    private fun resolveSourceWithFallbacks(intent: Intent?): ViewerDocumentSource.LocalSource? {
        val base = ViewerDocumentSource.resolveFromIntent(this, intent) ?: return null
        val extraName = intent?.getStringExtra(EXTRA_DISPLAY_NAME)?.takeIf { it.isNotBlank() }
        val extraSize = intent?.getLongExtra(EXTRA_SIZE_BYTES, -1L) ?: -1L
        val resolvedName = if (base.displayName == "Document" && extraName != null) extraName else base.displayName
        val resolvedSize = if (base.sizeBytes <= 0L && extraSize > 0L) extraSize else base.sizeBytes
        return if (resolvedName != base.displayName || resolvedSize != base.sizeBytes) {
            base.copy(displayName = resolvedName, sizeBytes = resolvedSize)
        } else {
            base
        }
    }

    private fun forwardToVideoPlayer(source: ViewerDocumentSource.LocalSource) {
        runCatching {
            val entry = VideoPlaylistEntry(
                id = source.uri.toString(),
                targetOrSelfId = source.uri.toString(),
                name = source.displayName,
                mimeType = source.effectiveMimeType.ifBlank { "video/*" },
                size = source.sizeBytes,
                canDownload = false,
                localUriString = source.uri.toString(),
                isDriveItem = false,
                launchOrigin = if (source.isFromDownloads) VideoLaunchOrigin.DOWNLOADS else VideoLaunchOrigin.EXTERNAL_FILE
            )
            VideoPlayerActivity.launch(this, listOf(entry), 0)
        }.onFailure {
            Toast.makeText(this, "Could not open video player", Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    companion object {
        const val EXTRA_DISPLAY_NAME = "extra_display_name"
        const val EXTRA_SIZE_BYTES = "extra_size_bytes"
        const val EXTRA_HISTORY_ENTRY_KEY = "extra_history_entry_key"

        fun launchLocalUri(
            context: Context,
            uri: Uri,
            mimeType: String,
            displayName: String,
            sizeBytes: Long,
            fromDownloads: Boolean = true,
            historyEntryKey: String? = null
        ) {
            val intent = Intent(context, FileViewerActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                putExtra(ViewerDocumentSource.EXTRA_FROM_DOWNLOADS, fromDownloads)
                putExtra(EXTRA_DISPLAY_NAME, displayName)
                putExtra(EXTRA_SIZE_BYTES, sizeBytes)
                if (!historyEntryKey.isNullOrBlank()) {
                    putExtra(EXTRA_HISTORY_ENTRY_KEY, historyEntryKey)
                }
            }
            val options = ActivityOptionsCompat.makeCustomAnimation(
                context,
                R.anim.player_slide_in_bottom,
                R.anim.player_host_stay
            )
            context.startActivity(intent, options.toBundle())
        }
    }
}

@Composable
private fun UnsupportedIntentScreen(
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1013))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = Color(0xFF2C1B1E),
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFF28B82),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Unable to open file",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "The selected file link is missing or unreadable.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB0BEC5),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onClose) {
                Text("Close")
            }
        }
    }
}

package com.animesh.anix.drive.ui.viewer

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Parcelable
import android.provider.Settings
import android.view.Window
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.animesh.anix.drive.AniXDriveApp
import com.animesh.anix.drive.data.cache.CacheCleanupManager
import com.animesh.anix.drive.data.download.ApkInstaller
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.download.DownloadTargetStorage
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.download.shouldRouteExternalOpenThroughDownloads
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.repository.DriveVideoStreamSource
import com.animesh.anix.drive.data.repository.ZipEntryItem
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.components.LocalActiveDownloadsMap
import com.animesh.anix.drive.ui.components.LocalCompletedDownloadsMap
import com.animesh.anix.drive.ui.components.getItemIconAndColor
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.ThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FileViewerDialog(
    item: DriveItem,
    driveRepository: DriveRepository,
    onDismiss: () -> Unit,
    onCloneClick: (DriveItem) -> Unit
) {
    FileViewerOverlay(
        item = item,
        driveRepository = driveRepository,
        onDismiss = onDismiss,
        onCloneClick = onCloneClick
    )
}

@Composable
fun FileViewerOverlay(
    item: DriveItem,
    driveRepository: DriveRepository,
    onDismiss: () -> Unit,
    onCloneClick: (DriveItem) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val hostView = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    var isDownloadingToDevice by remember { mutableStateOf(false) }
    val initialHostOrientation = remember(activity) {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    var videoPresentation by remember(item.id) {
        mutableStateOf(VideoPresentationState(initialHostOrientation = initialHostOrientation))
    }
    var resolvedItem by remember(item.id, item.shortcutTargetMimeType) { mutableStateOf(item) }
    LaunchedEffect(item.id, item.shortcutTargetMimeType) {
        if (item.isShortcut && item.shortcutTargetMimeType.isNullOrBlank()) {
            resolvedItem = ViewerSourceLoader.resolveDriveShortcutIfNeeded(item, driveRepository)
        } else {
            resolvedItem = item
        }
    }

    val isVideo = resolvedItem.fileType == DriveFileType.VIDEO
    val isVideoImmersive = isVideo && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val activityWindow = activity?.window
    val themeMode by ThemeManager.themeMode.collectAsState()
    val appearanceMode by ThemeManager.appearanceMode.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDarkApp = themeMode.isDarkMode(systemDark, appearanceMode)
    val useLightBarsForOverlay = resolvedItem.fileType == DriveFileType.PDF && !isDarkApp

    val initialSystemBarAppearance = remember(activityWindow) {
        activityWindow?.let { window ->
            val targetView = window.peekDecorView() ?: hostView
            val controller = WindowCompat.getInsetsController(window, targetView)
            controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
        }
    }

    BackHandler {
        if (isVideo && videoPresentation.isLandscapeLockActive) {
            videoPresentation = videoPresentation.exitLandscape()
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(resolvedItem.fileType, videoPresentation, isVideoImmersive, activityWindow, useLightBarsForOverlay) {
        if (isVideo) {
            activity?.requestedOrientation = videoPresentation.resolveRequestedOrientation()
        }
        applySystemBarsImmersive(
            windows = listOfNotNull(activityWindow),
            hostView = hostView,
            immersive = isVideoImmersive,
            lightStatusBars = useLightBarsForOverlay,
            lightNavigationBars = useLightBarsForOverlay
        )
    }

    DisposableEffect(activity, activityWindow, initialHostOrientation, initialSystemBarAppearance) {
        onDispose {
            CacheCleanupManager.cleanExpiredCachesAsync(context)
            applySystemBarsImmersive(
                windows = listOfNotNull(activityWindow),
                hostView = hostView,
                immersive = false,
                lightStatusBars = initialSystemBarAppearance?.first,
                lightNavigationBars = initialSystemBarAppearance?.second
            )
            if (activity != null && activity.requestedOrientation != initialHostOrientation) {
                activity.requestedOrientation = initialHostOrientation
            }
        }
    }

    val onDownloadClick: () -> Unit = {
        if (shouldRouteExternalOpenThroughDownloads(resolvedItem.size)) {
            (context.applicationContext as? AniXDriveApp)?.container?.downloadManager
                ?.enqueueInBackground(resolvedItem)
            Toast.makeText(context, "Downloading ${resolvedItem.name} in Downloads", Toast.LENGTH_SHORT).show()
        } else if (!isDownloadingToDevice) {
            isDownloadingToDevice = true
            scope.launch {
                val res = driveRepository.downloadFileToDevice(
                    fileId = resolvedItem.targetOrSelfId,
                    fileName = resolvedItem.name,
                    mimeType = resolvedItem.mimeType,
                    shortcutTargetMimeType = resolvedItem.shortcutTargetMimeType,
                    workerId = resolvedItem.workerId,
                    workerBaseUrl = resolvedItem.workerBaseUrl,
                    workerNodeIndex = resolvedItem.workerNodeIndex
                )
                isDownloadingToDevice = false
                if (res.isSuccess) {
                    Toast.makeText(context, "Saved to Downloads: ${res.getOrNull()?.name}", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Download failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val completedDownloads = LocalCompletedDownloadsMap.current
    val offlineTask = completedDownloads[resolvedItem.targetOrSelfId]
        ?: completedDownloads[resolvedItem.id]
    val offlineUri = remember(offlineTask?.filePath) {
        offlineTask?.let { task ->
            runCatching { DownloadTargetStorage.toOpenableUri(context, task.filePath) }.getOrNull()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("file_viewer_overlay")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        color = Color(0xFF0E1013)
    ) {
        if (isVideo) {
            var topHeaderHeightPx by remember { mutableIntStateOf(0) }
            val topHeaderHeight = with(density) { topHeaderHeightPx.toDp() }
            val videoSource = remember(resolvedItem, offlineTask, offlineUri) {
                if (offlineTask != null && offlineUri != null) {
                    ViewerDocumentSource.LocalSource(
                        uri = offlineUri,
                        displayName = resolvedItem.name,
                        mimeType = offlineTask.mimeType.ifBlank {
                            ViewerDocumentSource.DriveSource(resolvedItem).effectiveMimeType
                        },
                        sizeBytes = offlineTask.totalBytes.takeIf { it > 0L } ?: resolvedItem.size,
                        canOverwriteInPlace = false,
                        isFromDownloads = true
                    )
                } else {
                    ViewerDocumentSource.DriveSource(resolvedItem)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1013)),
                contentAlignment = Alignment.Center
            ) {
                VideoPlayerView(
                    item = resolvedItem,
                    driveRepository = driveRepository,
                    isImmersiveLandscape = isVideoImmersive,
                    topOverlayPadding = if (isVideoImmersive) 0.dp else topHeaderHeight,
                    offlineUri = offlineUri,
                    onToggleRotate = { isCurrentlyLandscape ->
                        videoPresentation = videoPresentation.toggleRotate(isCurrentlyLandscape)
                    }
                )

                AnimatedVisibility(
                    visible = !isVideoImmersive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { topHeaderHeightPx = it.height }
                ) {
                    ViewerTopHeaderBar(
                        source = videoSource,
                        isDarkTranslucent = true,
                        isDownloadingToDevice = isDownloadingToDevice,
                        onDismiss = onDismiss,
                        onOpenExternal = {
                            openSourceWithExternalApp(context, videoSource, driveRepository, scope)
                        },
                        onDownload = onDownloadClick,
                        onClone = {
                            onDismiss()
                            onCloneClick(resolvedItem)
                        }
                    )
                }
            }
        } else {
            val source = remember(resolvedItem, offlineTask, offlineUri) {
                if (offlineTask != null && offlineUri != null) {
                    ViewerDocumentSource.LocalSource(
                        uri = offlineUri,
                        displayName = resolvedItem.name,
                        mimeType = offlineTask.mimeType.ifBlank {
                            ViewerDocumentSource.DriveSource(resolvedItem).effectiveMimeType
                        },
                        sizeBytes = offlineTask.totalBytes.takeIf { it > 0L } ?: resolvedItem.size,
                        canOverwriteInPlace = false,
                        isFromDownloads = true
                    )
                } else {
                    ViewerDocumentSource.DriveSource(resolvedItem)
                }
            }
            ViewerHostRouter(
                source = source,
                driveRepository = driveRepository,
                onDismiss = onDismiss,
                onCloneClick = {
                    onDismiss()
                    onCloneClick(resolvedItem)
                }
            )
        }
    }
}

@Composable
fun ViewerHostRouter(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    launchedAliasTitle: String? = null,
    onDismiss: () -> Unit,
    onCloneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloadingToDevice by remember(source) { mutableStateOf(false) }
    val brandSpec = remember(source, launchedAliasTitle) {
        ViewerBrandResolver.resolve(source, launchedAliasTitle)
    }

    val onDownloadAction: (() -> Unit)? = if (source is ViewerDocumentSource.DriveSource && source.canDownload && driveRepository != null) {
        {
            if (shouldRouteExternalOpenThroughDownloads(source.item.size)) {
                (context.applicationContext as? AniXDriveApp)?.container?.downloadManager
                    ?.enqueueInBackground(source.item)
                Toast.makeText(context, "Downloading ${source.displayName} in Downloads", Toast.LENGTH_SHORT).show()
            } else if (!isDownloadingToDevice) {
                isDownloadingToDevice = true
                scope.launch {
                    val res = driveRepository.downloadFileToDevice(
                        fileId = source.targetDriveFileId,
                        fileName = source.displayName,
                        mimeType = source.item.mimeType,
                        shortcutTargetMimeType = source.item.shortcutTargetMimeType,
                        workerId = source.item.workerId,
                        workerBaseUrl = source.item.workerBaseUrl,
                        workerNodeIndex = source.item.workerNodeIndex
                    )
                    isDownloadingToDevice = false
                    if (res.isSuccess) {
                        Toast.makeText(
                            context,
                            "Saved to Downloads: ${res.getOrNull()?.name}",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            "Download failed: ${res.exceptionOrNull()?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    } else {
        null
    }

    when (source.fileType) {
        DriveFileType.IMAGE -> {
            DriveStyleImageViewerAndEditor(
                source = source,
                driveRepository = driveRepository,
                onDismiss = onDismiss,
                onOpenExternal = { editedOrCachedFile ->
                    openSourceWithExternalApp(
                        context = context,
                        source = source,
                        driveRepository = driveRepository,
                        coroutineScope = scope,
                        preCachedFile = editedOrCachedFile
                    )
                },
                onDownload = onDownloadAction,
                onCloneClick = onCloneClick
            )
        }
        DriveFileType.PDF -> {
            ProPdfViewerAndEditor(
                source = source,
                driveRepository = driveRepository,
                onDismiss = onDismiss,
                onOpenExternal = { editedOrCachedFile ->
                    openSourceWithExternalApp(
                        context = context,
                        source = source,
                        driveRepository = driveRepository,
                        coroutineScope = scope,
                        preCachedFile = editedOrCachedFile
                    )
                },
                onDownload = onDownloadAction,
                onCloneClick = onCloneClick
            )
        }
        DriveFileType.CODE -> {
            var openAsRichDoc by remember(source) { mutableStateOf(false) }
            val artefactReady = remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }
            if (openAsRichDoc && artefactReady) {
                WordDocumentViewerEditor(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = ViewerBrandCategory.DOC,
                    onDismiss = { openAsRichDoc = false },
                    onOpenExternal = { editedOrCachedFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = editedOrCachedFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            } else {
                EditableTextCodeViewer(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { editedOrCachedFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = editedOrCachedFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick,
                    onOpenInRichDoc = if (artefactReady) {
                        { openAsRichDoc = true }
                    } else null
                )
            }
        }
        DriveFileType.SPREADSHEET -> {
            if (isDocxionSupportedOfficeFile(source) && !remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
                DocxionOfficeViewer(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { cachedOfficeFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = cachedOfficeFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            } else {
                SpreadsheetViewerEditor(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { editedOrCachedFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = editedOrCachedFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            }
        }
        DriveFileType.DOCUMENT -> {
            if (isDocxionSupportedOfficeFile(source) && !remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
                DocxionOfficeViewer(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { cachedOfficeFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = cachedOfficeFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            } else {
                WordDocumentViewerEditor(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { editedOrCachedFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = editedOrCachedFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            }
        }
        DriveFileType.PRESENTATION -> {
            if (remember { com.animesh.anix.drive.engine.ArtefactEngineManager.isAvailable() }) {
                PresentationViewerEditor(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { cachedOfficeFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = cachedOfficeFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            } else if (isDocxionSupportedOfficeFile(source)) {
                DocxionOfficeViewer(
                    source = source,
                    driveRepository = driveRepository,
                    brandSpec = brandSpec,
                    onDismiss = onDismiss,
                    onOpenExternal = { cachedOfficeFile ->
                        openSourceWithExternalApp(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preCachedFile = cachedOfficeFile
                        )
                    },
                    onDownload = onDownloadAction,
                    onCloneClick = onCloneClick
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1013))
                ) {
                    ViewerTopHeaderBar(
                        source = source,
                        brandSpec = brandSpec,
                        isDarkTranslucent = true,
                        isDownloadingToDevice = isDownloadingToDevice,
                        onDismiss = onDismiss,
                        onOpenExternal = {
                            openSourceWithExternalApp(context, source, driveRepository, scope)
                        },
                        onDownload = onDownloadAction ?: {},
                        onClone = onCloneClick
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color(0xFF0E1013))
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.union(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        OfficeDocumentLauncherView(
                            source = source,
                            driveRepository = driveRepository,
                            autoLaunchOnStart = true
                        )
                    }
                }
            }
        }
        DriveFileType.CAD -> {
            CadViewer(
                source = source,
                driveRepository = driveRepository,
                brandSpec = brandSpec,
                onDismiss = onDismiss,
                onOpenExternal = { cachedCadFile ->
                    openSourceWithExternalApp(
                        context = context,
                        source = source,
                        driveRepository = driveRepository,
                        coroutineScope = scope,
                        preCachedFile = cachedCadFile
                    )
                },
                onDownload = onDownloadAction,
                onCloneClick = onCloneClick
            )
        }
        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1013))
            ) {
                ViewerTopHeaderBar(
                    source = source,
                    brandSpec = brandSpec,
                    isDarkTranslucent = true,
                    isDownloadingToDevice = isDownloadingToDevice,
                    onDismiss = onDismiss,
                    onOpenExternal = {
                        openSourceWithExternalApp(context, source, driveRepository, scope)
                    },
                    onDownload = onDownloadAction ?: {},
                    onClone = onCloneClick
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color(0xFF0E1013))
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.union(
                                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (source.fileType) {
                        DriveFileType.AUDIO -> AudioPlayerView(source, driveRepository)
                        DriveFileType.ARCHIVE -> ArchiveInspectorView(source, driveRepository)
                        else -> UniversalFallbackViewer(source, driveRepository)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerTopHeaderBar(
    source: ViewerDocumentSource,
    brandSpec: ViewerBrandCategory = ViewerBrandResolver.resolve(source),
    isDarkTranslucent: Boolean,
    isDownloadingToDevice: Boolean,
    onDismiss: () -> Unit,
    onOpenExternal: () -> Unit,
    onDownload: () -> Unit,
    onClone: (() -> Unit)?
) {
    val containerColor = if (isDarkTranslucent) {
        Color(0xFF14161A).copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val titleColor = if (isDarkTranslucent) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isDarkTranslucent) Color(0xFFB0BEC5) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryActionTint = if (isDarkTranslucent) Color(0xFF8AB4F8) else MaterialTheme.colorScheme.primary
    val secondaryActionTint = if (isDarkTranslucent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    val previewItem = remember(source) {
        when (source) {
            is ViewerDocumentSource.DriveSource -> source.item
            is ViewerDocumentSource.LocalSource -> DriveItem(
                id = "local",
                name = source.displayName,
                mimeType = source.effectiveMimeType,
                size = source.sizeBytes
            )
        }
    }

    Surface(
        color = containerColor,
        tonalElevation = if (isDarkTranslucent) 0.dp else 3.dp,
        shadowElevation = if (isDarkTranslucent) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isDarkTranslucent) "viewer_top_bar_dark" else "viewer_top_bar_standard")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("viewer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Viewer",
                        tint = titleColor
                    )
                }

                val (icon, tint) = getItemIconAndColor(previewItem)
                Surface(
                    color = tint.copy(alpha = if (isDarkTranslucent) 0.24f else 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = brandSpec.brandTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = brandSpec.accentColor
                        )
                        Text("•", color = subtitleColor, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = buildString {
                            append(source.formattedSize)
                            append(" • ")
                            if (source is ViewerDocumentSource.LocalSource) {
                                append("Offline • ")
                            }
                            append(brandSpec.shortBadge)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenExternal,
                    modifier = Modifier.testTag("viewer_open_external_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = "Open with external app",
                        tint = primaryActionTint
                    )
                }

                if (source.canDownload) {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("viewer_download_button")
                    ) {
                        if (isDownloadingToDevice) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = primaryActionTint
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download to Device",
                                tint = secondaryActionTint
                            )
                        }
                    }
                }

                if (onClone != null && (source.canShareOrClone || (source as? ViewerDocumentSource.LocalSource)?.isFromDownloads == true)) {
                    IconButton(
                        onClick = onClone,
                        modifier = Modifier.testTag("viewer_clone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Clone to Another Drive",
                            tint = primaryActionTint
                        )
                    }
                }
            }
            if (isDarkTranslucent) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            }
        }
    }
}

@OptIn(UnstableApi::class)
private data class PlayerTrackOption(
    val group: Tracks.Group?,
    val index: Int,
    val name: String,
    val selected: Boolean
)

private enum class VideoTouchGestureMode {
    NONE,
    SEEK,
    BRIGHTNESS,
    VOLUME
}

private sealed class VideoGestureHud {
    data class Seek(val targetMs: Long, val deltaMs: Long, val durationMs: Long) : VideoGestureHud()
    data class Brightness(val percent: Int) : VideoGestureHud()
    data class Volume(val percent: Int) : VideoGestureHud()
}

// ----------------------------------------------------
// 1. VIDEO PLAYER VIEW
// ----------------------------------------------------
@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerView(
    item: DriveItem,
    driveRepository: DriveRepository,
    isImmersiveLandscape: Boolean,
    topOverlayPadding: Dp,
    offlineUri: Uri? = null,
    onToggleRotate: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val activityWindow = activity?.window
    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val configuration = LocalConfiguration.current
    val isCurrentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()
    var streamSource by remember(item.id) { mutableStateOf<DriveVideoStreamSource?>(null) }
    var isLoading by remember { mutableStateOf(offlineUri == null) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableIntStateOf(0) }
    var duration by remember { mutableIntStateOf(1) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var showAudioTracks by remember { mutableStateOf(false) }
    var showSubtitleTracks by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var activeGestureHud by remember { mutableStateOf<VideoGestureHud?>(null) }

    val initialWindowBrightness = remember(activityWindow) {
        activityWindow?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    DisposableEffect(activityWindow, initialWindowBrightness) {
        onDispose {
            activityWindow?.let { window ->
                val attrs = window.attributes
                if (attrs.screenBrightness != initialWindowBrightness) {
                    attrs.screenBrightness = initialWindowBrightness
                    window.attributes = attrs
                }
            }
        }
    }

    LaunchedEffect(item.id, offlineUri) {
        if (offlineUri != null) {
            isLoading = false
            isBuffering = false
            errorMessage = null
            streamSource = null
            return@LaunchedEffect
        }
        isLoading = true
        isBuffering = true
        errorMessage = null
        val result = driveRepository.getVideoStreamSource(
            fileId = item.targetOrSelfId,
            fileName = item.name,
            workerId = item.workerId,
            workerBaseUrl = item.workerBaseUrl,
            workerNodeIndex = item.workerNodeIndex
        )
        isLoading = false
        if (result.isSuccess) {
            streamSource = result.getOrNull()
        } else {
            isBuffering = false
            val info = com.animesh.anix.drive.ui.player.VideoPlaybackErrorClassifier.classify(
                error = null,
                fallbackMessage = result.exceptionOrNull()?.message ?: "Failed to connect to Google Drive"
            )
            errorMessage = "${info.title}: ${info.message}"
        }
    }

    DisposableEffect(streamSource, offlineUri) {
        val source = streamSource
        if (offlineUri == null && source == null) {
            onDispose { }
        } else if (offlineUri != null) {
            val renderersFactory = com.animesh.anix.drive.ui.player.buildConfiguredRenderersFactory(
                context = context.applicationContext,
                decoderMode = com.animesh.anix.drive.ui.player.VideoDecoderMode.HARDWARE
            )
            val exoPlayer = ExoPlayer.Builder(context.applicationContext, renderersFactory).build()
            exoPlayer.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                }

                override fun onPlayerError(error: PlaybackException) {
                    isBuffering = false
                    val info = com.animesh.anix.drive.ui.player.VideoPlaybackErrorClassifier.classify(error)
                    errorMessage = "${info.title}: ${info.message}"
                    isPlaying = false
                }
            })
            exoPlayer.setMediaItem(MediaItem.fromUri(offlineUri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            player = exoPlayer
            onDispose {
                player = null
                runCatching { exoPlayer.stop() }
                runCatching { exoPlayer.release() }
            }
        } else {
            val nonNullSource = source!!
            val authenticatedClient = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addNetworkInterceptor { chain ->
                    val request = chain.request()
                    val requestBuilder = request.newBuilder()
                    if (nonNullSource.isWorkerSource) {
                        requestBuilder.removeHeader("Authorization")
                        nonNullSource.customHeaders.forEach { (headerName, headerValue) ->
                            requestBuilder.header(headerName, headerValue)
                        }
                    } else if (request.url.host == "www.googleapis.com" && nonNullSource.authorizationHeader.isNotBlank()) {
                        requestBuilder.header("Authorization", nonNullSource.authorizationHeader)
                    } else {
                        requestBuilder.removeHeader("Authorization")
                    }
                    chain.proceed(requestBuilder.build())
                }
                .build()
            val dataSourceFactory = OkHttpDataSource.Factory(authenticatedClient)
            val renderersFactory = com.animesh.anix.drive.ui.player.buildConfiguredRenderersFactory(
                context = context.applicationContext,
                decoderMode = com.animesh.anix.drive.ui.player.VideoDecoderMode.HARDWARE
            )
            val exoPlayer = ExoPlayer.Builder(context.applicationContext, renderersFactory)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .build()
            isBuffering = true
            exoPlayer.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = when (playbackState) {
                        Player.STATE_BUFFERING -> true
                        Player.STATE_IDLE -> errorMessage == null
                        Player.STATE_READY, Player.STATE_ENDED -> false
                        else -> false
                    }
                }

                override fun onIsLoadingChanged(isLoadingState: Boolean) {
                    if (exoPlayer.playbackState == Player.STATE_BUFFERING) {
                        isBuffering = true
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    isBuffering = false
                    val info = com.animesh.anix.drive.ui.player.VideoPlaybackErrorClassifier.classify(error)
                    errorMessage = "${info.title}: ${info.message}"
                    isPlaying = false
                }
            })
            exoPlayer.setMediaItem(MediaItem.fromUri(nonNullSource.url))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            player = exoPlayer

            onDispose {
                player = null
                runCatching { exoPlayer.stop() }
                runCatching { exoPlayer.release() }
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { authenticatedClient.connectionPool.evictAll() }
                    runCatching { authenticatedClient.dispatcher.executorService.shutdown() }
                }
            }
        }
    }

    LaunchedEffect(player, isSeeking) {
        val activePlayer = player ?: return@LaunchedEffect
        while (true) {
            val length = activePlayer.duration.coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val position = activePlayer.currentPosition.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            duration = length
            if (!isSeeking) {
                currentPosition = position
                seekFraction = (position.toFloat() / length).coerceIn(0f, 1f)
            }
            isPlaying = activePlayer.isPlaying
            val tracks = activePlayer.currentTracks.groups
            val newAudioTracks = tracks
                .filter { it.type == C.TRACK_TYPE_AUDIO }
                .flatMap { group ->
                    (0 until group.length)
                        .filter { group.isTrackSupported(it) }
                        .map { index ->
                            val format = group.getTrackFormat(index)
                            PlayerTrackOption(
                                group = group,
                                index = index,
                                name = format.label?.takeIf { it.isNotBlank() }
                                    ?: format.language?.takeIf { it.isNotBlank() }
                                    ?: "Audio ${index + 1}",
                                selected = group.isTrackSelected(index)
                            )
                        }
                }
            if (newAudioTracks != audioTracks) audioTracks = newAudioTracks

            val textTracks = tracks
                .filter { it.type == C.TRACK_TYPE_TEXT }
                .flatMap { group ->
                    (0 until group.length)
                        .filter { group.isTrackSupported(it) }
                        .map { index ->
                            val format = group.getTrackFormat(index)
                            PlayerTrackOption(
                                group = group,
                                index = index,
                                name = format.label?.takeIf { it.isNotBlank() }
                                    ?: format.language?.takeIf { it.isNotBlank() }
                                    ?: "Subtitle ${index + 1}",
                                selected = group.isTrackSelected(index)
                            )
                        }
                }
            val newSubtitleTracks = listOf(
                PlayerTrackOption(
                    group = null,
                    index = -1,
                    name = "Off",
                    selected = textTracks.none(PlayerTrackOption::selected)
                )
            ) + textTracks
            if (newSubtitleTracks != subtitleTracks) subtitleTracks = newSubtitleTracks
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, activeGestureHud) {
        if (controlsVisible && isPlaying && activeGestureHud == null) {
            delay(4000)
            controlsVisible = false
        }
    }

    if (isLoading) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.testTag("video_loading_indicator")
        ) {
            CircularProgressIndicator(color = Color.White)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Connecting to Drive video stream...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.formattedSize,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray
            )
        }
    } else if (player != null) {
        val currentPlayer = player
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        player = currentPlayer
                    }
                },
                update = {
                    if (it.player !== currentPlayer) {
                        it.player = currentPlayer
                    }
                },
                onRelease = { playerView ->
                    playerView.player = null
                },
                modifier = Modifier.fillMaxSize()
            )

            // Gesture surface: horizontal scrub seek, left vertical brightness, right vertical volume, tap to toggle HUD
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentPlayer, duration, containerSize, activityWindow) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startPos = down.position
                            var totalDx = 0f
                            var totalDy = 0f
                            var mode = VideoTouchGestureMode.NONE
                            var moved = false
                            var seekStartMs = currentPosition.toLong()
                            var targetSeekMs = seekStartMs
                            var brightnessStart = readCurrentWindowBrightness(context, activityWindow)
                            val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                            var volumeStart = audioManager?.let {
                                it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                            } ?: 0.5f
                            var lastAppliedVolStep = -1

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    break
                                }
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (mode == VideoTouchGestureMode.NONE) {
                                    if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                        moved = true
                                        mode = if (abs(totalDx) > abs(totalDy)) {
                                            isSeeking = true
                                            seekStartMs = currentPlayer?.currentPosition?.coerceAtLeast(0L)
                                                ?: currentPosition.toLong()
                                            targetSeekMs = seekStartMs
                                            VideoTouchGestureMode.SEEK
                                        } else if (startPos.x < containerSize.width / 2f) {
                                            brightnessStart = readCurrentWindowBrightness(context, activityWindow)
                                            VideoTouchGestureMode.BRIGHTNESS
                                        } else {
                                            volumeStart = audioManager?.let {
                                                it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                            } ?: 0.5f
                                            VideoTouchGestureMode.VOLUME
                                        }
                                    }
                                }

                                if (mode != VideoTouchGestureMode.NONE) {
                                    change.consume()
                                    when (mode) {
                                        VideoTouchGestureMode.SEEK -> {
                                            val widthPx = containerSize.width.coerceAtLeast(1).toFloat()
                                            val totalDurationMs = duration.toLong().coerceAtLeast(1L)
                                            val scrubSpanMs = minOf(totalDurationMs, 90_000L)
                                            val deltaMs = ((totalDx / widthPx) * scrubSpanMs).toLong()
                                            targetSeekMs = (seekStartMs + deltaMs).coerceIn(0L, totalDurationMs)
                                            currentPosition = targetSeekMs.toInt()
                                            seekFraction = (targetSeekMs.toFloat() / totalDurationMs).coerceIn(0f, 1f)
                                            activeGestureHud = VideoGestureHud.Seek(
                                                targetMs = targetSeekMs,
                                                deltaMs = targetSeekMs - seekStartMs,
                                                durationMs = totalDurationMs
                                            )
                                        }
                                        VideoTouchGestureMode.BRIGHTNESS -> {
                                            val heightPx = (containerSize.height * 0.7f).coerceAtLeast(1f)
                                            val newBrightness = (brightnessStart - totalDy / heightPx).coerceIn(0.01f, 1f)
                                            activityWindow?.let { window ->
                                                val attrs = window.attributes
                                                attrs.screenBrightness = newBrightness
                                                window.attributes = attrs
                                            }
                                            activeGestureHud = VideoGestureHud.Brightness(
                                                percent = (newBrightness * 100f).roundToInt().coerceIn(1, 100)
                                            )
                                        }
                                        VideoTouchGestureMode.VOLUME -> {
                                            val heightPx = (containerSize.height * 0.7f).coerceAtLeast(1f)
                                            val newVolFrac = (volumeStart - totalDy / heightPx).coerceIn(0f, 1f)
                                            val step = (newVolFrac * maxVol).roundToInt().coerceIn(0, maxVol)
                                            if (step != lastAppliedVolStep) {
                                                lastAppliedVolStep = step
                                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
                                            }
                                            activeGestureHud = VideoGestureHud.Volume(
                                                percent = (newVolFrac * 100f).roundToInt().coerceIn(0, 100)
                                            )
                                        }
                                        VideoTouchGestureMode.NONE -> Unit
                                    }
                                }
                            }

                            when (mode) {
                                VideoTouchGestureMode.SEEK -> {
                                    currentPlayer?.seekTo(targetSeekMs)
                                    isSeeking = false
                                    activeGestureHud = null
                                }
                                VideoTouchGestureMode.BRIGHTNESS,
                                VideoTouchGestureMode.VOLUME -> {
                                    activeGestureHud = null
                                }
                                VideoTouchGestureMode.NONE -> {
                                    if (!moved) {
                                        controlsVisible = !controlsVisible
                                    }
                                }
                            }
                        }
                    }
            )

            if (isBuffering && errorMessage == null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(64.dp)
                        .align(Alignment.Center)
                        .testTag("video_buffering_indicator")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            activeGestureHud?.let { hud ->
                VideoGestureHudOverlay(
                    hud = hud,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = {
                        openWithExternalApp(context, item, driveRepository, scope)
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open in external player")
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topOverlayPadding)
                    .windowInsetsPadding(
                        if (isImmersiveLandscape) {
                            WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        } else {
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.50f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Box {
                        IconButton(onClick = { showAudioTracks = true }) {
                            Icon(Icons.Default.Headphones, "Audio track", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showAudioTracks,
                            onDismissRequest = { showAudioTracks = false }
                        ) {
                            if (audioTracks.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No audio tracks") },
                                    onClick = { showAudioTracks = false },
                                    enabled = false
                                )
                            } else {
                                audioTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = track.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            track.group?.let { group ->
                                                player?.let { activePlayer ->
                                                    activePlayer.trackSelectionParameters =
                                                        activePlayer.trackSelectionParameters
                                                            .buildUpon()
                                                            .setOverrideForType(
                                                                TrackSelectionOverride(group.mediaTrackGroup, track.index)
                                                            )
                                                            .build()
                                                }
                                            }
                                            showAudioTracks = false
                                        },
                                        trailingIcon = {
                                            if (track.selected) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box {
                        IconButton(onClick = { showSubtitleTracks = true }) {
                            Icon(Icons.Default.Subtitles, "Subtitle track", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showSubtitleTracks,
                            onDismissRequest = { showSubtitleTracks = false }
                        ) {
                            subtitleTracks.forEach { track ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = track.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        val activePlayer = player
                                        val parameters = activePlayer?.trackSelectionParameters?.buildUpon()
                                        if (track.group == null) {
                                            parameters?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        } else {
                                            parameters
                                                ?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                ?.setOverrideForType(
                                                    TrackSelectionOverride(track.group.mediaTrackGroup, track.index)
                                                )
                                        }
                                        if (activePlayer != null && parameters != null) {
                                            activePlayer.trackSelectionParameters = parameters.build()
                                        }
                                        showSubtitleTracks = false
                                    },
                                    trailingIcon = {
                                        if (track.selected) {
                                            Text("✓", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            playbackSpeed = when (playbackSpeed) {
                                0.75f -> 1f
                                1f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2f
                                else -> 0.75f
                            }
                            player?.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                        }
                    ) {
                        Text("${playbackSpeed}x", color = Color.White)
                    }

                    IconButton(onClick = {
                        isMuted = !isMuted
                        player?.volume = if (isMuted) 0f else 1f
                    }) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = { onToggleRotate(isCurrentlyLandscape) },
                        modifier = Modifier.testTag("video_rotate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = if (isCurrentlyLandscape) "Rotate to portrait" else "Rotate to landscape",
                            tint = Color.White
                        )
                    }
                    }
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                VideoBottomControls(
                    currentPosition = currentPosition,
                    duration = duration,
                    seekFraction = seekFraction,
                    isPlaying = isPlaying,
                    isCompactLandscape = isCurrentlyLandscape,
                    onSeekChange = { fraction ->
                        isSeeking = true
                        seekFraction = fraction
                        currentPosition = (fraction * duration).toInt()
                    },
                    onSeekFinished = {
                        player?.seekTo(currentPosition.toLong())
                        isSeeking = false
                    },
                    onRewind = {
                        val newPosition = (currentPosition - 10_000).coerceAtLeast(0)
                        currentPosition = newPosition
                        player?.seekTo(newPosition.toLong())
                    },
                    onTogglePlayPause = {
                        player?.let {
                            if (it.isPlaying) {
                                it.pause()
                                isPlaying = false
                            } else {
                                if (currentPosition >= duration) {
                                    it.seekTo(0)
                                    currentPosition = 0
                                }
                                it.play()
                                isPlaying = true
                            }
                        }
                    },
                    onForward = {
                        val newPosition = (currentPosition + 10_000).coerceAtMost(duration)
                        currentPosition = newPosition
                        player?.seekTo(newPosition.toLong())
                    }
                )
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = errorMessage ?: "Video playback unavailable",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Red,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    openWithExternalApp(context, item, driveRepository, scope)
                }
            ) {
                Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open in VLC / External Player")
            }
        }

    }
}

// ----------------------------------------------------
// 2. AUDIO PLAYER VIEW (DRIVE + OFFLINE)
// ----------------------------------------------------
@Composable
private fun AudioPlayerView(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?
) {
    var cachedAudioFile by remember(source) { mutableStateOf<File?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }
    var isPlaying by remember(source) { mutableStateOf(false) }
    var currentPosition by remember(source) { mutableIntStateOf(0) }
    var duration by remember(source) { mutableIntStateOf(1) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val context = LocalContext.current

    LaunchedEffect(source) {
        isLoading = true
        val result = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
        isLoading = false
        if (result.isSuccess) {
            val file = result.getOrNull()
            cachedAudioFile = file
            if (file != null) {
                runCatching {
                    val mp = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        prepare()
                        duration = this.duration.coerceAtLeast(1)
                    }
                    mediaPlayer = mp
                }
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    currentPosition = it.currentPosition
                }
            }
            delay(500)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    if (isLoading) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFF00E676))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Buffering audio track...", color = Color.White)
        }
    } else {
        val isAudioLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (isAudioLandscape) 12.dp else 24.dp)
        ) {
            Surface(
                color = Color(0xFF1A2229),
                shape = CircleShape,
                modifier = Modifier
                    .size(if (isAudioLandscape) 88.dp else 140.dp)
                    .border(2.dp, Color(0xFF00E676).copy(alpha = 0.6f), CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = "Audio track",
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(if (isAudioLandscape) 44.dp else 72.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = source.displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = source.formattedSize,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB0BEC5)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Slider(
                value = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val newPos = (frac * duration).toInt()
                    currentPosition = newPos
                    mediaPlayer?.seekTo(newPos)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(currentPosition),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0BEC5)
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0BEC5)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                IconButton(
                    onClick = {
                        val newPos = (currentPosition - 10000).coerceAtLeast(0)
                        currentPosition = newPos
                        mediaPlayer?.seekTo(newPos)
                    }
                ) {
                    Icon(imageVector = Icons.Default.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                }

                Surface(
                    color = Color(0xFF00E676),
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    IconButton(
                        onClick = {
                            mediaPlayer?.let { mp ->
                                if (mp.isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    mp.start()
                                    isPlaying = true
                                    mp.setOnCompletionListener {
                                        isPlaying = false
                                        currentPosition = 0
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val newPos = (currentPosition + 10000).coerceAtMost(duration)
                        currentPosition = newPos
                        mediaPlayer?.seekTo(newPos)
                    }
                ) {
                    Icon(imageVector = Icons.Default.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. ZIP ARCHIVE INSPECTOR (DRIVE + OFFLINE)
// ----------------------------------------------------
@Composable
private fun ArchiveInspectorView(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?
) {
    val context = LocalContext.current
    var entries by remember(source) { mutableStateOf<List<ZipEntryItem>?>(null) }
    var isLoading by remember(source) { mutableStateOf(true) }

    LaunchedEffect(source) {
        val ext = source.extension
        val isZipFormat = ext == "zip" || ext == "cbz" || ext.isEmpty()
        if (isZipFormat) {
            isLoading = true
            val result = ViewerSourceLoader.loadZipEntries(context, source, driveRepository)
            isLoading = false
            if (result.isSuccess) {
                entries = result.getOrNull()
            }
        } else {
            isLoading = false
        }
    }

    if (isLoading) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFF8AB4F8))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Inspecting archive entries...", color = Color.White)
        }
    } else if (entries != null) {
        val list = entries!!
        val totalFiles = list.count { !it.isDirectory }
        val totalFolders = list.count { it.isDirectory }
        val uncompressedTotal = list.filter { !it.isDirectory }.sumOf { it.size }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Surface(
                color = Color(0xFF1A1D23),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ZIP Archive Contents",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$totalFiles files, $totalFolders folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB0BEC5)
                        )
                    }

                    Text(
                        text = "Unpacked: ${formatBytes(uncompressedTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF81C995),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(list) { entry ->
                    Surface(
                        color = Color(0xFF16191F),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                contentDescription = null,
                                tint = if (entry.isDirectory) Color(0xFFFDD663) else Color(0xFF8AB4F8),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!entry.isDirectory && entry.size > 0) {
                                Text(
                                    text = formatBytes(entry.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB0BEC5)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            ExternalFileActions(source, driveRepository, "Open ZIP in another app")
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .padding(24.dp)
        ) {
            Surface(
                color = Color(0xFF1A1D23),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FolderZip,
                        contentDescription = "Archive",
                        tint = Color(0xFFFDD663),
                        modifier = Modifier.size(42.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "${source.extension.uppercase()} Archive",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Size: ${source.formattedSize}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB0BEC5)
            )

            Spacer(modifier = Modifier.height(20.dp))
            ExternalFileActions(source, driveRepository, "Open archive")
        }
    }
}

// ----------------------------------------------------
// 4. UNIVERSAL FALLBACK VIEWER (FROSTED DARK STUDIO CARD)
// ----------------------------------------------------
@Composable
private fun UniversalFallbackViewer(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF1A1D23),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Surface(
                    color = Color(0xFF252A34),
                    shape = CircleShape,
                    modifier = Modifier.size(82.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val isApk = source.extension == "apk"
                        Icon(
                            imageVector = if (isApk) Icons.Default.Android else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = if (isApk) Color(0xFF81C995) else Color(0xFF8AB4F8),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = source.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${fallbackFileTypeLabel(source)} • ${source.formattedSize}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB0BEC5),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (source.extension == "apk") {
                        "Android application package. Download to your device or share this APK file."
                    } else {
                        "This format cannot be edited inline here. Open it with a compatible installed app or save a copy locally."
                    },
                    color = Color(0xFFB0BEC5),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(20.dp))
                ExternalFileActions(
                    source = source,
                    driveRepository = driveRepository,
                    openLabel = if (source.extension == "apk") "Share APK" else "Open with another app"
                )
            }
        }
    }
}

private fun fallbackFileTypeLabel(source: ViewerDocumentSource): String = when (source.extension) {
    "apk" -> "Android App Package (.apk)"
    "dwg", "dxf", "dgn", "dwf", "dwt", "dws" -> "CAD drawing (.${source.extension})"
    "step", "stp", "iges", "igs", "stl", "obj", "3ds", "3mf", "skp", "blend",
    "sat", "sldprt", "sldasm", "prt", "asm", "rvt", "rfa" ->
        "3D / CAD model (.${source.extension})"
    else -> source.effectiveMimeType
}

@Composable
private fun ExternalFileActions(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    openLabel: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isWorking by remember(source) { mutableStateOf(false) }
    val activeDownloads = LocalActiveDownloadsMap.current
    val activeDownload = (source as? ViewerDocumentSource.DriveSource)?.let { driveSource ->
        activeDownloads[driveSource.targetDriveFileId] ?: activeDownloads[driveSource.item.id]
    }?.takeIf {
        it.status == DownloadStatus.DOWNLOADING ||
            it.status == DownloadStatus.QUEUED ||
            it.status == DownloadStatus.PAUSED
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (activeDownload != null) {
            Surface(
                color = Color(0xFF232833),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("viewer_active_download_banner")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val percent = activeDownload.progressPercent
                    val statusLabel = when (activeDownload.status) {
                        DownloadStatus.PAUSED -> "Paused in Downloads ($percent%)"
                        DownloadStatus.QUEUED -> "Queued in Downloads..."
                        else -> "Downloading in Downloads • $percent%"
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    val fraction = activeDownload.progressFraction
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = "Use the Downloads tab anytime to pause, resume, or cancel.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }
        }

        val isRoutedLargeFile = source is ViewerDocumentSource.DriveSource &&
            shouldRouteExternalOpenThroughDownloads(source.item.size)

        Button(
            onClick = {
                if (!isWorking && activeDownload == null) {
                    isWorking = !isRoutedLargeFile
                    openSourceWithExternalApp(context, source, driveRepository, scope) {
                        isWorking = false
                    }
                }
            },
            enabled = !isWorking && activeDownload == null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (isWorking) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preparing file...")
            } else if (activeDownload != null) {
                Text("Managed in Downloads (${activeDownload.progressPercent}%)")
            } else {
                Icon(
                    imageVector = if (source.extension == "apk") Icons.Default.Android else Icons.Default.OpenInNew,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(openLabel)
            }
        }

        if (source is ViewerDocumentSource.DriveSource && source.canDownload && driveRepository != null) {
            OutlinedButton(
                onClick = {
                    if (shouldRouteExternalOpenThroughDownloads(source.item.size)) {
                        (context.applicationContext as? AniXDriveApp)?.container?.downloadManager
                            ?.enqueueInBackground(source.item)
                        Toast.makeText(
                            context,
                            "Added to Downloads: ${source.displayName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (!isWorking) {
                        isWorking = true
                        scope.launch {
                            val result = driveRepository.downloadFileToDevice(
                                fileId = source.targetDriveFileId,
                                fileName = source.displayName,
                                mimeType = source.item.mimeType,
                                shortcutTargetMimeType = source.item.shortcutTargetMimeType
                            )
                            isWorking = false
                            if (result.isSuccess) {
                                Toast.makeText(
                                    context,
                                    "Saved to Downloads: ${result.getOrThrow().name}",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Download failed: ${result.exceptionOrNull()?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                },
                enabled = !isWorking && activeDownload == null,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download", color = Color.White)
            }
        }
    }
}

private fun openWithExternalApp(
    context: Context,
    item: DriveItem,
    driveRepository: DriveRepository,
    coroutineScope: CoroutineScope,
    onFinished: () -> Unit = {}
) {
    openSourceWithExternalApp(
        context = context,
        source = ViewerDocumentSource.DriveSource(item),
        driveRepository = driveRepository,
        coroutineScope = coroutineScope,
        onFinished = onFinished
    )
}

private fun buildSelfViewerExcludeComponents(context: Context): Array<Parcelable> {
    val pkg = context.packageName
    val selfClasses = listOf(
        "com.animesh.anix.drive.MainActivity",
        "com.animesh.anix.drive.ui.viewer.FileViewerActivity",
        "com.animesh.anix.drive.ui.viewer.AnixExcelViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixDocViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixCodeViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixTextViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixCadViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixPdfViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixImageViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixSlidesViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixArchiveViewerAlias",
        "com.animesh.anix.drive.ui.viewer.AnixAudioViewerAlias"
    )
    return selfClasses.map { cls -> ComponentName(pkg, cls) as Parcelable }.toTypedArray()
}

private fun candidateExternalMimeTypes(
    ext: String,
    primaryMime: String?
): List<String> {
    val lower = ext.lowercase()
    val candidates = linkedSetOf<String>()
    if (!primaryMime.isNullOrBlank() && primaryMime != "application/octet-stream") {
        candidates.add(primaryMime)
    }
    when (lower) {
        "dwg" -> {
            candidates.add("application/dwg")
            candidates.add("application/x-dwg")
            candidates.add("image/vnd.dwg")
            candidates.add("application/acad")
            candidates.add("application/autocad")
            candidates.add("application/octet-stream")
            candidates.add("*/*")
        }
        "dxf" -> {
            candidates.add("image/vnd.dxf")
            candidates.add("application/dxf")
            candidates.add("application/x-dxf")
            candidates.add("*/*")
        }
        else -> {
            ViewerDocumentSource.fallbackMimeTypeForExtension(lower)?.let { candidates.add(it) }
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(lower)?.let { candidates.add(it) }
            candidates.add("*/*")
        }
    }
    return candidates.toList()
}

private fun launchExternalChooser(
    context: Context,
    contentUri: Uri,
    fileExt: String,
    primaryMime: String?,
    allowWrite: Boolean = false
) {
    val pm = context.packageManager
    val candidates = candidateExternalMimeTypes(fileExt, primaryMime)
    var chosenMime = candidates.firstOrNull() ?: "*/*"

    for (mime in candidates) {
        val probe = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val matches = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(probe, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrDefault(emptyList())
        val hasExternalHandler = matches.any { it.activityInfo?.packageName != context.packageName }
        if (hasExternalHandler) {
            chosenMime = mime
            break
        }
    }

    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, chosenMime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (allowWrite) {
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val chooser = Intent.createChooser(viewIntent, "Open with external app").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, buildSelfViewerExcludeComponents(context))
        }
    }
    context.startActivity(chooser)
}

internal fun openSourceWithExternalApp(
    context: Context,
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    coroutineScope: CoroutineScope,
    preCachedFile: File? = null,
    onFinished: () -> Unit = {}
) {
    fun launchFile(file: File, resolvedMimeOverride: String? = null) {
        try {
            val fileExt = file.extension.ifBlank { source.extension }.lowercase()
            if (fileExt == "apk" || resolvedMimeOverride == ApkInstaller.APK_MIME_TYPE) {
                ApkInstaller.shareLocalFile(context, file, source.displayName)
                return
            }
            val contentUri = ViewerSourceLoader.toShareableUri(context, file)
            val extensionMimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(fileExt)
                ?.takeIf { it != "application/octet-stream" }
            val primaryMime = resolvedMimeOverride
                ?: ViewerDocumentSource.fallbackMimeTypeForExtension(fileExt)
                ?: extensionMimeType
                ?: source.effectiveMimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            launchExternalChooser(
                context = context,
                contentUri = contentUri,
                fileExt = fileExt,
                primaryMime = primaryMime,
                allowWrite = false
            )
        } catch (_: Exception) {
            Toast.makeText(context, "No external app available to open this file", Toast.LENGTH_SHORT).show()
        } finally {
            onFinished()
        }
    }

    if (preCachedFile != null && preCachedFile.isFile) {
        launchFile(preCachedFile)
        return
    }

    if (source is ViewerDocumentSource.LocalSource) {
        try {
            if (source.extension == "apk" || source.effectiveMimeType == ApkInstaller.APK_MIME_TYPE) {
                ApkInstaller.shareFile(context, source.uri, source.displayName)
                onFinished()
                return
            }
            val mime = source.effectiveMimeType.ifBlank {
                ViewerDocumentSource.fallbackMimeTypeForExtension(source.extension)
            }
            launchExternalChooser(
                context = context,
                contentUri = source.uri,
                fileExt = source.extension,
                primaryMime = mime,
                allowWrite = source.canOverwriteInPlace
            )
            onFinished()
        } catch (_: Exception) {
            coroutineScope.launch {
                val res = ViewerSourceLoader.loadToCacheFile(context, source, null)
                if (res.isSuccess) {
                    launchFile(res.getOrThrow())
                } else {
                    Toast.makeText(context, "No external app available to open this file", Toast.LENGTH_SHORT).show()
                    onFinished()
                }
            }
        }
        return
    }

    val driveSource = source as ViewerDocumentSource.DriveSource
    val resolvedDownload = runCatching { DriveWorkspaceExport.resolve(driveSource.item) }.getOrNull()
    val resolvedFileName = resolvedDownload?.outputFileName
        ?: DriveWorkspaceExport.sanitizeFileName(driveSource.displayName)
    val resolvedTargetId = resolvedDownload?.driveFileId ?: driveSource.targetDriveFileId
    val cacheFile = File(context.cacheDir, "viewer_cache/$resolvedTargetId/$resolvedFileName")
    val isApk = driveSource.extension == "apk" ||
        driveSource.item.mimeType.equals(ApkInstaller.APK_MIME_TYPE, ignoreCase = true)

    if (cacheFile.exists() && cacheFile.isFile) {
        launchFile(cacheFile, resolvedDownload?.takeIf { it.isExport }?.outputMimeType)
        return
    }

    val downloadTasks = (context.applicationContext as? AniXDriveApp)
        ?.container?.downloadManager?.tasks?.value.orEmpty()
    val downloadedTask = downloadTasks
        .asSequence()
        .filter {
            it.status == DownloadStatus.COMPLETED &&
                (it.driveFileId == resolvedTargetId || it.driveFileId == driveSource.item.id) &&
                DownloadTargetStorage.targetExists(context, it.filePath)
        }
        .maxByOrNull { it.updatedAt }
    val downloadedUri = downloadedTask?.let { task ->
        runCatching { DownloadTargetStorage.toOpenableUri(context, task.filePath) }.getOrNull()
    }
    if (downloadedUri != null && downloadedTask != null) {
        val fileExt = downloadedTask.fileName.substringAfterLast('.', "").ifBlank { driveSource.extension }.lowercase()
        val mimeOverride = resolvedDownload?.takeIf { it.isExport }?.outputMimeType
        val primaryMime = mimeOverride
            ?: ViewerDocumentSource.fallbackMimeTypeForExtension(fileExt)
            ?: driveSource.effectiveMimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
        runCatching {
            launchExternalChooser(
                context = context,
                contentUri = downloadedUri,
                fileExt = fileExt,
                primaryMime = primaryMime,
                allowWrite = false
            )
            onFinished()
            return
        }
    }

    if (shouldRouteExternalOpenThroughDownloads(driveSource.item.size) && driveSource.canDownload && driveSource.item.size > 35L * 1024L * 1024L) {
        val downloadManager = (context.applicationContext as? AniXDriveApp)?.container?.downloadManager
        if (downloadManager != null) {
            if (isApk) {
                downloadManager.enqueueInBackground(driveSource.item)
            } else {
                downloadManager.enqueueForExternalOpenInBackground(driveSource.item, isApkInstall = false)
            }
            Toast.makeText(
                context,
                "Added large file to Downloads — opens automatically when complete.",
                Toast.LENGTH_LONG
            ).show()
            onFinished()
            return
        }
    }

    Toast.makeText(context, "Preparing file for external app...", Toast.LENGTH_SHORT).show()
    coroutineScope.launch {
        val res = ViewerSourceLoader.loadToCacheFile(context, driveSource, driveRepository)
        if (res.isSuccess) {
            launchFile(res.getOrThrow(), resolvedDownload?.takeIf { it.isExport }?.outputMimeType)
        } else {
            Toast.makeText(context, "Download failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
            onFinished()
        }
    }
}

private fun formatDuration(millis: Int): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes % 60, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return java.text.DecimalFormat("#,##0.#").format(bytes / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun applySystemBarsImmersive(
    windows: List<Window>,
    hostView: android.view.View,
    immersive: Boolean,
    lightStatusBars: Boolean?,
    lightNavigationBars: Boolean?
) {
    windows.distinct().forEach { window ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutoutMode = if (immersive) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
            if (window.attributes.layoutInDisplayCutoutMode != cutoutMode) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = cutoutMode
                }
            }
        }
        val targetView = window.peekDecorView() ?: hostView
        val controller = WindowCompat.getInsetsController(window, targetView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (lightStatusBars != null) {
            controller.isAppearanceLightStatusBars = lightStatusBars
        }
        if (lightNavigationBars != null) {
            controller.isAppearanceLightNavigationBars = lightNavigationBars
        }
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
internal fun VideoBottomControls(
    currentPosition: Int,
    duration: Int,
    seekFraction: Float,
    isPlaying: Boolean,
    isCompactLandscape: Boolean,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onRewind: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward: () -> Unit
) {
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = Color(0xFF8AB4F8),
        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.72f))
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
            .padding(
                horizontal = if (isCompactLandscape) 16.dp else 12.dp,
                vertical = if (isCompactLandscape) 4.dp else 8.dp
            )
            .testTag(if (isCompactLandscape) "video_bottom_controls_compact" else "video_bottom_controls_standard")
    ) {
        if (isCompactLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formatDuration(currentPosition),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
                Slider(
                    value = seekFraction,
                    onValueChange = onSeekChange,
                    onValueChangeFinished = onSeekFinished,
                    colors = sliderColors,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB0BEC5)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRewind,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.FastRewind,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("video_play_pause_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onForward,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            Slider(
                value = seekFraction,
                onValueChange = onSeekChange,
                onValueChangeFinished = onSeekFinished,
                colors = sliderColors
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(currentPosition),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0BEC5)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRewind,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.FastRewind, "Rewind 10 seconds", tint = Color.White)
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("video_play_pause_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onForward,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.FastForward, "Forward 10 seconds", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun VideoGestureHudOverlay(
    hud: VideoGestureHud,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .testTag("video_gesture_hud")
    ) {
        when (hud) {
            is VideoGestureHud.Seek -> {
                val deltaSeconds = hud.deltaMs / 1000L
                val sign = if (deltaSeconds >= 0) "+" else "-"
                val absSeconds = abs(deltaSeconds)
                val deltaFormatted = String.format("%s%02d:%02d", sign, absSeconds / 60, absSeconds % 60)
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
                        text = "${formatDuration(hud.targetMs.toInt())} / ${formatDuration(hud.durationMs.toInt())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }
            is VideoGestureHud.Brightness -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Brightness6,
                        contentDescription = "Brightness",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.width(120.dp)) {
                        Text(
                            text = "Brightness ${hud.percent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { hud.percent / 100f },
                            color = Color(0xFFFFD54F),
                            trackColor = Color.White.copy(alpha = 0.24f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
            is VideoGestureHud.Volume -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = if (hud.percent == 0) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = "Volume",
                        tint = Color(0xFF8AB4F8),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.width(120.dp)) {
                        Text(
                            text = "Volume ${hud.percent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { hud.percent / 100f },
                            color = Color(0xFF8AB4F8),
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
    }
}

private fun readCurrentWindowBrightness(context: Context, window: Window?): Float {
    val windowValue = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    if (windowValue in 0f..1f) return windowValue.coerceIn(0.01f, 1f)
    return runCatching {
        val systemValue = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        (systemValue / 255f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.5f)
}




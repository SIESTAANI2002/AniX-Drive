package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.domain.model.DriveFileType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

object SmartOfficeRouter {
    const val PACKAGE_GOOGLE_DOCS = "com.google.android.apps.docs.editors.docs"
    const val PACKAGE_GOOGLE_SHEETS = "com.google.android.apps.docs.editors.sheets"
    const val PACKAGE_GOOGLE_SLIDES = "com.google.android.apps.docs.editors.slides"

    data class OfficeTargetSpec(
        val appDisplayName: String,
        val packageName: String,
        val accentColor: Color,
        val fallbackExportMime: String
    )

    fun specFor(fileType: DriveFileType): OfficeTargetSpec = when (fileType) {
        DriveFileType.SPREADSHEET -> OfficeTargetSpec(
            appDisplayName = "Google Sheets",
            packageName = PACKAGE_GOOGLE_SHEETS,
            accentColor = Color(0xFF34A853),
            fallbackExportMime = DriveWorkspaceExport.EXPORT_MIME_XLSX
        )
        DriveFileType.PRESENTATION -> OfficeTargetSpec(
            appDisplayName = "Google Slides",
            packageName = PACKAGE_GOOGLE_SLIDES,
            accentColor = Color(0xFFFBBC04),
            fallbackExportMime = DriveWorkspaceExport.EXPORT_MIME_PPTX
        )
        else -> OfficeTargetSpec(
            appDisplayName = "Google Docs",
            packageName = PACKAGE_GOOGLE_DOCS,
            accentColor = Color(0xFF4285F4),
            fallbackExportMime = DriveWorkspaceExport.EXPORT_MIME_DOCX
        )
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun openSmartOffice(
        context: Context,
        source: ViewerDocumentSource,
        driveRepository: DriveRepository?,
        coroutineScope: CoroutineScope,
        preferChooser: Boolean = false,
        onProgress: (Boolean) -> Unit = {},
        onStatusMessage: (String) -> Unit = {}
    ) {
        val spec = specFor(source.fileType)
        val googleAppInstalled = !preferChooser && isPackageInstalled(context, spec.packageName)

        // 1. If Drive file has a webViewLink and Google Docs/Sheets/Slides is installed, open directly for live editing
        if (googleAppInstalled && source is ViewerDocumentSource.DriveSource && !source.item.webViewLink.isNullOrBlank()) {
            val webLaunch = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(source.item.webViewLink)).apply {
                    setPackage(spec.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (webLaunch) {
                onStatusMessage("Opened in ${spec.appDisplayName}")
                return
            }
        }

        // 2. Local file URI: launch target Google app directly if installed, else chooser
        if (source is ViewerDocumentSource.LocalSource) {
            val mime = resolveOfficeMime(source)
            val launchedPreferred = if (googleAppInstalled) {
                launchUriWithPackage(context, source.uri, mime, spec.packageName, grantWrite = source.canOverwriteInPlace)
            } else {
                false
            }
            if (!launchedPreferred) {
                launchUriWithChooser(
                    context = context,
                    uri = source.uri,
                    mimeType = mime,
                    chooserTitle = "Open with...",
                    grantWrite = source.canOverwriteInPlace
                )
            }
            return
        }

        // 3. Drive file without webViewLink or Google app missing (or user explicitly requested external chooser):
        // download/export to cache and open via FileProvider
        onProgress(true)
        coroutineScope.launch {
            val fileRes = ViewerSourceLoader.loadToCacheFile(context, source, driveRepository)
            onProgress(false)
            if (fileRes.isFailure) {
                val msg = fileRes.exceptionOrNull()?.localizedMessage ?: "Failed to prepare document."
                onStatusMessage(msg)
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                return@launch
            }

            val cachedFile = fileRes.getOrThrow()
            val contentUri = ViewerSourceLoader.toShareableUri(context, cachedFile)
            val resolvedMime = resolveOfficeMimeFromExtension(cachedFile.extension) ?: spec.fallbackExportMime

            val launchedPreferred = if (googleAppInstalled) {
                launchUriWithPackage(context, contentUri, resolvedMime, spec.packageName, grantWrite = true)
            } else {
                false
            }
            if (!launchedPreferred) {
                val chooserOpened = launchUriWithChooser(
                    context = context,
                    uri = contentUri,
                    mimeType = resolvedMime,
                    chooserTitle = if (googleAppInstalled) "Open with..." else "${spec.appDisplayName} not installed — open with...",
                    grantWrite = true
                )
                if (!chooserOpened && source is ViewerDocumentSource.DriveSource && !source.item.webViewLink.isNullOrBlank()) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(source.item.webViewLink)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun launchUriWithPackage(
        context: Context,
        uri: Uri,
        mimeType: String,
        packageName: String,
        grantWrite: Boolean
    ): Boolean {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            (if (grantWrite) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0) or
            Intent.FLAG_ACTIVITY_NEW_TASK

        val editAttempt = runCatching {
            val intent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(uri, mimeType)
                setPackage(packageName)
                addFlags(flags)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (editAttempt) return true

        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                setPackage(packageName)
                addFlags(flags)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun launchUriWithChooser(
        context: Context,
        uri: Uri,
        mimeType: String,
        chooserTitle: String,
        grantWrite: Boolean
    ): Boolean {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            (if (grantWrite) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
        return runCatching {
            val baseIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(flags)
            }
            val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrElse {
            Toast.makeText(context, "No compatible Office app installed", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun resolveOfficeMime(source: ViewerDocumentSource): String {
        return resolveOfficeMimeFromExtension(source.extension)
            ?: source.effectiveMimeType.takeIf {
                it.isNotBlank() && !DriveWorkspaceExport.isGoogleWorkspaceMimeType(it) && it != "*/*"
            }
            ?: specFor(source.fileType).fallbackExportMime
    }

    private fun resolveOfficeMimeFromExtension(extension: String): String? = when (extension.lowercase()) {
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> DriveWorkspaceExport.EXPORT_MIME_XLSX
        "xlsm" -> "application/vnd.ms-excel.sheet.macroEnabled.12"
        "ods" -> "application/vnd.oasis.opendocument.spreadsheet"
        "doc" -> "application/msword"
        "docx" -> DriveWorkspaceExport.EXPORT_MIME_DOCX
        "odt" -> "application/vnd.oasis.opendocument.text"
        "rtf" -> "application/rtf"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> DriveWorkspaceExport.EXPORT_MIME_PPTX
        "odp" -> "application/vnd.oasis.opendocument.presentation"
        else -> null
    }
}

@Composable
fun OfficeDocumentLauncherView(
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    autoLaunchOnStart: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = remember(source.fileType) { SmartOfficeRouter.specFor(source.fileType) }
    val isGoogleAppInstalled = remember(spec.packageName) {
        SmartOfficeRouter.isPackageInstalled(context, spec.packageName)
    }
    var isPreparing by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var hasAutoLaunched by remember(source.displayName) { mutableStateOf(false) }

    LaunchedEffect(source.displayName, autoLaunchOnStart) {
        if (autoLaunchOnStart && !hasAutoLaunched) {
            hasAutoLaunched = true
            SmartOfficeRouter.openSmartOffice(
                context = context,
                source = source,
                driveRepository = driveRepository,
                coroutineScope = scope,
                preferChooser = false,
                onProgress = { isPreparing = it },
                onStatusMessage = { statusNote = it }
            )
        }
    }

    val icon = when (source.fileType) {
        DriveFileType.SPREADSHEET -> Icons.Default.TableChart
        DriveFileType.PRESENTATION -> Icons.Default.Slideshow
        else -> Icons.Default.Description
    }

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
                .testTag("office_launcher_card")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Surface(
                    color = spec.accentColor.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = source.fileType.name,
                            tint = spec.accentColor,
                            modifier = Modifier.size(42.dp)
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
                    text = "${source.fileType.name} • ${source.formattedSize}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9AA0A6)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = if (isGoogleAppInstalled) {
                        spec.accentColor.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.07f)
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (isGoogleAppInstalled) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = spec.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isGoogleAppInstalled) {
                                "${spec.appDisplayName} installed — ready to edit"
                            } else {
                                "${spec.appDisplayName} not installed — opens in compatible app"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isGoogleAppInstalled) spec.accentColor else Color(0xFFD0D5DD)
                        )
                    }
                }

                if (!statusNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusNote.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF8AB4F8),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = {
                        SmartOfficeRouter.openSmartOffice(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preferChooser = false,
                            onProgress = { isPreparing = it },
                            onStatusMessage = { statusNote = it }
                        )
                    },
                    enabled = !isPreparing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = spec.accentColor,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("office_primary_open_button")
                ) {
                    if (isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preparing document...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isGoogleAppInstalled) {
                                "Open & Edit in ${spec.appDisplayName}"
                            } else {
                                "Open in External App"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        SmartOfficeRouter.openSmartOffice(
                            context = context,
                            source = source,
                            driveRepository = driveRepository,
                            coroutineScope = scope,
                            preferChooser = true,
                            onProgress = { isPreparing = it },
                            onStatusMessage = { statusNote = it }
                        )
                    },
                    enabled = !isPreparing,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("office_chooser_button")
                ) {
                    Text("Choose Another App", color = Color.White)
                }

                if (source is ViewerDocumentSource.DriveSource && !source.item.webViewLink.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(source.item.webViewLink)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }.onFailure {
                                Toast.makeText(context, "Could not open browser link", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, tint = Color(0xFF8AB4F8))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open on Web", color = Color(0xFF8AB4F8))
                    }
                }

                if (source is ViewerDocumentSource.DriveSource && source.canDownload && driveRepository != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (!isDownloading) {
                                isDownloading = true
                                scope.launch {
                                    val res = driveRepository.downloadFileToDevice(
                                        fileId = source.targetDriveFileId,
                                        fileName = source.displayName,
                                        mimeType = source.item.mimeType,
                                        shortcutTargetMimeType = source.item.shortcutTargetMimeType
                                    )
                                    isDownloading = false
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Saved: ${res.getOrNull()?.name}", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Download failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDownloading) "Downloading..." else "Download Copy", color = Color.White)
                    }
                }
            }
        }
    }
}

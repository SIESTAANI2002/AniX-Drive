package com.animesh.anix.drive.ui.viewer

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animesh.anix.drive.data.download.DownloadSettingsStore
import com.animesh.anix.drive.data.download.DownloadTargetStorage
import com.animesh.anix.drive.data.download.DriveWorkspaceExport
import com.animesh.anix.drive.data.repository.DriveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PendingSavePayload(
    val editedFile: File,
    val suggestedFileName: String,
    val mimeType: String,
    val isFormatConversion: Boolean = false
)

enum class SaveOutcomeAction {
    UPDATED_DRIVE,
    SAVED_LOCAL,
    UPDATED_DRIVE_AND_LOCAL,
    OVERWROTE_LOCAL,
    SAVED_AS_COPY
}

object LocalFileWriteHelper {
    suspend fun overwriteUri(
        context: Context,
        targetUri: Uri,
        editedFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (targetUri.scheme.equals("file", ignoreCase = true)) {
                val path = targetUri.path ?: throw IllegalStateException("Invalid local file path.")
                val dest = File(path)
                editedFile.inputStream().use { input ->
                    FileOutputStream(dest, false).use { output ->
                        input.copyTo(output)
                    }
                }
            } else {
                val stream = runCatching {
                    context.contentResolver.openOutputStream(targetUri, "wt")
                }.getOrNull()
                    ?: context.contentResolver.openOutputStream(targetUri, "w")
                    ?: throw IllegalStateException("This file provider does not allow overwriting directly. Use Save As copy instead.")
                stream.use { output ->
                    editedFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
            }
            Unit
        }
    }

    suspend fun copyToUri(
        context: Context,
        destUri: Uri,
        editedFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(destUri, "wt")
                ?: context.contentResolver.openOutputStream(destUri, "w")
                ?: throw IllegalStateException("Could not open destination file for writing.")
            stream.use { output ->
                editedFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            }
            Unit
        }
    }
}

@Composable
fun UnifiedSaveCoordinatorDialog(
    payload: PendingSavePayload,
    source: ViewerDocumentSource,
    driveRepository: DriveRepository?,
    onDismiss: () -> Unit,
    onSaved: (SaveOutcomeAction, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var activeLabel by remember { mutableStateOf("Saving...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(payload.mimeType)
    ) { destUri ->
        if (destUri != null) {
            isSaving = true
            activeLabel = "Saving copy..."
            errorMessage = null
            scope.launch {
                val result = LocalFileWriteHelper.copyToUri(context, destUri, payload.editedFile)
                isSaving = false
                if (result.isSuccess) {
                    val msg = "Saved copy: ${payload.suggestedFileName}"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onSaved(SaveOutcomeAction.SAVED_AS_COPY, msg)
                } else {
                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to save file copy."
                }
            }
        }
    }

    AnimatedStudioDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        dismissOnBackPress = !isSaving,
        dismissOnClickOutside = !isSaving,
        containerColor = Color(0xFF1D2026),
        title = {
            Text(
                text = if (source is ViewerDocumentSource.DriveSource) {
                    "Save changes"
                } else {
                    "Save local file"
                },
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = payload.suggestedFileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9AA0A6)
                )

                if (isSaving) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = Color(0xFF8AB4F8)
                        )
                        Text(activeLabel, color = Color.White)
                    }
                } else {
                    when (source) {
                        is ViewerDocumentSource.DriveSource -> {
                            val canUpdateDrive = !payload.isFormatConversion && driveRepository != null && source.canUpdateExistingInDrive
                            val desiredName = if (payload.isFormatConversion) {
                                DriveWorkspaceExport.sanitizeFileName(payload.suggestedFileName)
                            } else {
                                buildEditedCopyName(payload.suggestedFileName)
                            }
                            if (!payload.isFormatConversion && source.canUpdateExistingInDrive) {
                                SaveOptionCard(
                                    icon = Icons.Default.CloudUpload,
                                    iconTint = Color(0xFF8AB4F8),
                                    title = "Update existing Drive file",
                                    subtitle = if (canUpdateDrive) {
                                        "Replace the original file on Google Drive"
                                    } else {
                                        "Requires signed-in Drive connection"
                                    },
                                    enabled = canUpdateDrive,
                                    testTag = "save_option_update_drive",
                                    onClick = {
                                        val repo = driveRepository ?: return@SaveOptionCard
                                        isSaving = true
                                        activeLabel = "Updating file on Google Drive..."
                                        errorMessage = null
                                        scope.launch {
                                            val res = repo.updateDriveFileMedia(
                                                fileId = source.targetDriveFileId,
                                                localFile = payload.editedFile,
                                                mimeType = payload.mimeType
                                            )
                                            isSaving = false
                                            if (res.isSuccess) {
                                                val msg = "Updated on Google Drive"
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                onSaved(SaveOutcomeAction.UPDATED_DRIVE, msg)
                                            } else {
                                                errorMessage = res.exceptionOrNull()?.localizedMessage
                                                    ?: "Failed to update Drive file."
                                            }
                                        }
                                    }
                                )
                            } else if (driveRepository != null) {
                                SaveOptionCard(
                                    icon = Icons.Default.CloudUpload,
                                    iconTint = Color(0xFF8AB4F8),
                                    title = if (payload.isFormatConversion) "Upload exported file to Drive" else "Save as new Google Drive file",
                                    subtitle = "Upload ${payload.suggestedFileName} to your active Drive",
                                    enabled = true,
                                    testTag = "save_option_upload_new_drive",
                                    onClick = {
                                        val repo = driveRepository
                                        isSaving = true
                                        activeLabel = "Uploading copy to Google Drive..."
                                        errorMessage = null
                                        scope.launch {
                                            val parent = source.item.parentId?.takeIf { it.isNotBlank() } ?: "root"
                                            val res = repo.uploadLocalFileToDrive(
                                                localFile = payload.editedFile,
                                                desiredName = desiredName,
                                                mimeType = payload.mimeType,
                                                targetFolderId = parent
                                            )
                                            isSaving = false
                                            if (res.isSuccess) {
                                                val msg = "Saved to Drive: ${res.getOrNull()?.name}"
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                onSaved(SaveOutcomeAction.UPDATED_DRIVE, msg)
                                            } else {
                                                errorMessage = res.exceptionOrNull()?.localizedMessage
                                                    ?: "Failed to upload to Drive."
                                            }
                                        }
                                    }
                                )
                            }

                            val settings = remember(context) { DownloadSettingsStore(context).current() }
                            SaveOptionCard(
                                icon = Icons.Default.Download,
                                iconTint = Color(0xFF81C995),
                                title = "Save local copy",
                                subtitle = "Save to ${settings.resolvedLocationLabel}",
                                enabled = true,
                                testTag = "save_option_local_copy",
                                onClick = {
                                    isSaving = true
                                    activeLabel = "Saving local copy..."
                                    errorMessage = null
                                    scope.launch {
                                        val res = DownloadTargetStorage.saveLocalFileCopy(
                                            context = context,
                                            sourceFile = payload.editedFile,
                                            desiredFileName = desiredName,
                                            mimeType = payload.mimeType
                                        )
                                        isSaving = false
                                        if (res.isSuccess) {
                                            val savedName = res.getOrThrow().fileName
                                            val msg = "Saved locally: $savedName"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onSaved(SaveOutcomeAction.SAVED_LOCAL, msg)
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.localizedMessage
                                                ?: "Could not save local copy."
                                        }
                                    }
                                }
                            )

                            if (!payload.isFormatConversion) {
                                SaveOptionCard(
                                    icon = Icons.Default.CloudDone,
                                iconTint = Color(0xFFFDD663),
                                title = "Both (Update Drive & Save local)",
                                subtitle = if (canUpdateDrive) {
                                    "Sync to Google Drive and keep a copy on device"
                                } else {
                                    "Requires direct editable Drive file"
                                },
                                enabled = canUpdateDrive,
                                testTag = "save_option_both",
                                onClick = {
                                    val repo = driveRepository ?: return@SaveOptionCard
                                    isSaving = true
                                    activeLabel = "Updating Drive and saving local copy..."
                                    errorMessage = null
                                    scope.launch {
                                        val driveRes = repo.updateDriveFileMedia(
                                            fileId = source.targetDriveFileId,
                                            localFile = payload.editedFile,
                                            mimeType = payload.mimeType
                                        )
                                        if (driveRes.isFailure) {
                                            isSaving = false
                                            errorMessage = driveRes.exceptionOrNull()?.localizedMessage
                                                ?: "Failed to update Drive file."
                                            return@launch
                                        }
                                        val localRes = DownloadTargetStorage.saveLocalFileCopy(
                                            context = context,
                                            sourceFile = payload.editedFile,
                                            desiredFileName = buildEditedCopyName(payload.suggestedFileName),
                                            mimeType = payload.mimeType
                                        )
                                        isSaving = false
                                        if (localRes.isSuccess) {
                                            val msg = "Updated Drive & saved ${localRes.getOrThrow().fileName}"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onSaved(SaveOutcomeAction.UPDATED_DRIVE_AND_LOCAL, msg)
                                        } else {
                                            errorMessage = "Drive updated, but local save failed: ${localRes.exceptionOrNull()?.message}"
                                        }
                                    }
                                }
                            )
                            }
                        }

                        is ViewerDocumentSource.LocalSource -> {
                            val localDesiredName = if (payload.isFormatConversion) {
                                DriveWorkspaceExport.sanitizeFileName(payload.suggestedFileName)
                            } else {
                                buildEditedCopyName(payload.suggestedFileName)
                            }
                            if (!payload.isFormatConversion) {
                                SaveOptionCard(
                                    icon = Icons.Default.Save,
                                iconTint = Color(0xFF8AB4F8),
                                title = "Overwrite opened file",
                                subtitle = if (source.canOverwriteInPlace) {
                                    "Save changes directly to ${source.displayName}"
                                } else {
                                    "Opened read-only by file manager — use Save As copy"
                                },
                                enabled = source.canOverwriteInPlace,
                                testTag = "save_option_overwrite_local",
                                onClick = {
                                    isSaving = true
                                    activeLabel = "Overwriting file..."
                                    errorMessage = null
                                    scope.launch {
                                        val res = LocalFileWriteHelper.overwriteUri(
                                            context = context,
                                            targetUri = source.uri,
                                            editedFile = payload.editedFile
                                        )
                                        isSaving = false
                                        if (res.isSuccess) {
                                            val msg = "Saved changes to ${source.displayName}"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onSaved(SaveOutcomeAction.OVERWROTE_LOCAL, msg)
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.localizedMessage
                                                ?: "Could not overwrite file. Try Save As copy."
                                        }
                                    }
                                }
                            )
                            }

                            SaveOptionCard(
                                icon = Icons.Default.SaveAs,
                                iconTint = Color(0xFF81C995),
                                title = "Save As copy",
                                subtitle = "Pick a folder and filename to save a new copy",
                                enabled = true,
                                testTag = "save_option_save_as",
                                onClick = {
                                    saveAsLauncher.launch(localDesiredName)
                                }
                            )

                            SaveOptionCard(
                                icon = Icons.Default.FolderOpen,
                                iconTint = Color(0xFFFDD663),
                                title = "Save copy to Downloads",
                                subtitle = "Quickly save into your AniXDrive Downloads folder",
                                enabled = true,
                                testTag = "save_option_save_downloads",
                                onClick = {
                                    isSaving = true
                                    activeLabel = "Saving to Downloads..."
                                    errorMessage = null
                                    scope.launch {
                                        val res = DownloadTargetStorage.saveLocalFileCopy(
                                            context = context,
                                            sourceFile = payload.editedFile,
                                            desiredFileName = localDesiredName,
                                            mimeType = payload.mimeType
                                        )
                                        isSaving = false
                                        if (res.isSuccess) {
                                            val msg = "Saved to Downloads: ${res.getOrThrow().fileName}"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            onSaved(SaveOutcomeAction.SAVED_AS_COPY, msg)
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.localizedMessage
                                                ?: "Failed to save to Downloads."
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF28B82)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel", color = Color(0xFF8AB4F8))
            }
        }
    )
}

@Composable
private fun SaveOptionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (enabled) Color(0xFF282C34) else Color(0xFF1F2228),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconTint.copy(alpha = if (enabled) 0.18f else 0.08f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) iconTint else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) Color.White else Color.Gray
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) Color(0xFFB0B7C3) else Color(0xFF6E7480)
                )
            }
        }
    }
}

private fun buildEditedCopyName(originalName: String): String {
    val sanitized = DriveWorkspaceExport.sanitizeFileName(originalName)
    val dotIdx = sanitized.lastIndexOf('.')
    return if (dotIdx > 0) {
        val base = sanitized.substring(0, dotIdx)
        val ext = sanitized.substring(dotIdx)
        if (base.endsWith("_edited")) sanitized else "${base}_edited$ext"
    } else {
        if (sanitized.endsWith("_edited")) sanitized else "${sanitized}_edited"
    }
}

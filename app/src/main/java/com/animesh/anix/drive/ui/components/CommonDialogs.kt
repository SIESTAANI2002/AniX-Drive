package com.animesh.anix.drive.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun NewFolderDialog(
    onConfirm: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var folderNameValue by remember {
        mutableStateOf(TextFieldValue(text = "", selection = TextRange(0)))
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto-focus and open keyboard automatically everywhere
    LaunchedEffect(Unit) {
        delay(150)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.CreateNewFolder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        },
        title = { Text("New Folder") },
        text = {
            Column {
                OutlinedTextField(
                    value = folderNameValue,
                    onValueChange = { folderNameValue = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (folderNameValue.text.isNotBlank()) {
                                onConfirm(folderNameValue.text.trim())
                            }
                        }
                    ),
                    trailingIcon = {
                        if (folderNameValue.text.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    folderNameValue = TextFieldValue(text = "", selection = TextRange(0))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("input_new_folder_name")
                )

                // Cursor Slider to slide and scroll text if folder name is typed
                if (folderNameValue.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Slide Cursor to Scroll Text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pos: ${folderNameValue.selection.start} / ${folderNameValue.text.length}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = {
                                        val current = folderNameValue.selection.start
                                        val target = (current - 1).coerceAtLeast(0)
                                        folderNameValue = folderNameValue.copy(selection = TextRange(target, target))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = "Move cursor left",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Slider(
                                    value = folderNameValue.selection.start.coerceIn(0, folderNameValue.text.length).toFloat(),
                                    onValueChange = { posFloat ->
                                        val target = posFloat.toInt().coerceIn(0, folderNameValue.text.length)
                                        folderNameValue = folderNameValue.copy(selection = TextRange(target, target))
                                    },
                                    valueRange = 0f..folderNameValue.text.length.toFloat(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                )

                                IconButton(
                                    onClick = {
                                        val current = folderNameValue.selection.start
                                        val target = (current + 1).coerceAtMost(folderNameValue.text.length)
                                        folderNameValue = folderNameValue.copy(selection = TextRange(target, target))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Move cursor right",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SuggestionChip(
                                    onClick = {
                                        folderNameValue = folderNameValue.copy(selection = TextRange(0, 0))
                                    },
                                    label = { Text("⏮ Start", fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                                SuggestionChip(
                                    onClick = {
                                        val end = folderNameValue.text.length
                                        folderNameValue = folderNameValue.copy(selection = TextRange(end, end))
                                    },
                                    label = { Text("End ⏭", fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (folderNameValue.text.isNotBlank()) {
                        onConfirm(folderNameValue.text.trim())
                    }
                },
                enabled = folderNameValue.text.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_new_folder")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RenameDialog(
    currentName: String,
    onConfirm: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    // Determine initial cursor position: before file extension if present, or at the end
    val dotIndex = currentName.lastIndexOf('.')
    val initialCursorPos = if (dotIndex > 0) dotIndex else currentName.length
    var newNameValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = currentName,
                selection = TextRange(initialCursorPos, initialCursorPos)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto-focus and open keyboard automatically everywhere
    LaunchedEffect(Unit) {
        delay(150)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.DriveFileRenameOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        },
        title = { Text("Rename") },
        text = {
            Column {
                // 1. Full Name Preview Card (shows complete filename wrapped, so nothing is hidden!)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Full Name Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${newNameValue.text.length} chars",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = newNameValue.text.ifEmpty { "Empty" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 2. Editable Text Field with smooth cursor
                OutlinedTextField(
                    value = newNameValue,
                    onValueChange = { newNameValue = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val trimmed = newNameValue.text.trim()
                            if (trimmed.isNotBlank() && trimmed != currentName) {
                                onConfirm(trimmed)
                            }
                        }
                    ),
                    trailingIcon = {
                        if (newNameValue.text.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    newNameValue = TextFieldValue(text = "", selection = TextRange(0))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("input_rename_name")
                )

                // 3. Interactive Cursor Slider & Navigation (Slide cursor to scroll & view text smoothly!)
                if (newNameValue.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Slide Cursor to Scroll Text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pos: ${newNameValue.selection.start} / ${newNameValue.text.length}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Slider that slides the cursor across all text, continuously scrolling the text field into view!
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = {
                                        val current = newNameValue.selection.start
                                        val target = (current - 1).coerceAtLeast(0)
                                        newNameValue = newNameValue.copy(selection = TextRange(target, target))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = "Move cursor left",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Slider(
                                    value = newNameValue.selection.start.coerceIn(0, newNameValue.text.length).toFloat(),
                                    onValueChange = { posFloat ->
                                        val target = posFloat.toInt().coerceIn(0, newNameValue.text.length)
                                        newNameValue = newNameValue.copy(selection = TextRange(target, target))
                                    },
                                    valueRange = 0f..newNameValue.text.length.toFloat(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                )

                                IconButton(
                                    onClick = {
                                        val current = newNameValue.selection.start
                                        val target = (current + 1).coerceAtMost(newNameValue.text.length)
                                        newNameValue = newNameValue.copy(selection = TextRange(target, target))
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Move cursor right",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Quick Jump Chips: [⏮ Start], [📄 Extension], [End ⏭]
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SuggestionChip(
                                    onClick = {
                                        newNameValue = newNameValue.copy(selection = TextRange(0, 0))
                                    },
                                    label = { Text("⏮ Start", fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )

                                if (dotIndex > 0 && dotIndex < newNameValue.text.length) {
                                    SuggestionChip(
                                        onClick = {
                                            val currentDot = newNameValue.text.lastIndexOf('.')
                                            val target = if (currentDot > 0) currentDot else newNameValue.text.length
                                            newNameValue = newNameValue.copy(selection = TextRange(target, target))
                                        },
                                        label = { Text("📄 Extension", fontSize = 11.sp) },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }

                                SuggestionChip(
                                    onClick = {
                                        val end = newNameValue.text.length
                                        newNameValue = newNameValue.copy(selection = TextRange(end, end))
                                    },
                                    label = { Text("End ⏭", fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = newNameValue.text.trim()
                    if (trimmed.isNotBlank() && trimmed != currentName) {
                        onConfirm(trimmed)
                    }
                },
                enabled = newNameValue.text.isNotBlank() && newNameValue.text.trim() != currentName,
                modifier = Modifier.testTag("btn_confirm_rename")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ProfileImageCropDialog(
    imageUri: Uri,
    accountId: String,
    onCropConfirmed: (Uri) -> Unit,
    onUpdateOnGoogleAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var zoomScale by remember { mutableStateOf(1f) }
    var isProcessing by remember { mutableStateOf(false) }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        },
        title = {
            Text(
                text = "Crop Profile Photo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Adjust scale for profile picture preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Profile Crop Preview",
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(zoomScale)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                ) {
                    Text("Zoom", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = zoomScale,
                        onValueChange = { zoomScale = it },
                        valueRange = 0.8f..2.5f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = onUpdateOnGoogleAccount
                ) {
                    Text("🌐 Also update on Google Account webpage", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessing,
                onClick = {
                    isProcessing = true
                    val cropped = cropAndSaveProfileImage(context, imageUri, accountId, zoomScale)
                    onCropConfirmed(cropped ?: imageUri)
                    onDismiss()
                }
            ) {
                Text("Crop & Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun cropAndSaveProfileImage(
    context: android.content.Context,
    imageUri: Uri,
    accountId: String,
    scale: Float
): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(imageUri) ?: return null
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream.close()
        if (originalBitmap == null) return null

        val width = originalBitmap.width
        val height = originalBitmap.height
        val minDim = minOf(width, height)

        val cropSize = (minDim / scale).toInt().coerceIn(100, minDim)
        val startX = (width - cropSize) / 2
        val startY = (height - cropSize) / 2

        val croppedBitmap = Bitmap.createBitmap(originalBitmap, startX, startY, cropSize, cropSize)
        val scaledBitmap = Bitmap.createScaledBitmap(croppedBitmap, 512, 512, true)

        val photoDir = File(context.filesDir, "profile_photos")
        if (!photoDir.exists()) photoDir.mkdirs()
        val destFile = File(photoDir, "profile_${accountId}.jpg")

        FileOutputStream(destFile).use { out ->
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        Uri.fromFile(destFile)
    } catch (e: Exception) {
        Log.e("ProfileCrop", "Error cropping image", e)
        null
    }
}

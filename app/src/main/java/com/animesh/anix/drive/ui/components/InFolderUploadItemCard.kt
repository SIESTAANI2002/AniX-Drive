package com.animesh.anix.drive.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.upload.UploadStatus
import com.animesh.anix.drive.data.upload.UploadTask

@Composable
fun InFolderUploadItemCard(
    task: UploadTask,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = task.progress,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "upload_progress_${task.id}"
    )

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (task.status) {
                UploadStatus.WAITING_FOR_NETWORK -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                UploadStatus.FAILED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                UploadStatus.PAUSED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            }
        ),
        border = BorderStroke(
            1.dp,
            when (task.status) {
                UploadStatus.WAITING_FOR_NETWORK -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                UploadStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                UploadStatus.UPLOADING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // File / Status Icon
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (task.status) {
                        UploadStatus.WAITING_FOR_NETWORK -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                        UploadStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        UploadStatus.UPLOADING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when (task.status) {
                            UploadStatus.WAITING_FOR_NETWORK -> Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Waiting for network",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            UploadStatus.FAILED -> Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Failed",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            UploadStatus.UPLOADING -> Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Uploading",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            UploadStatus.QUEUED -> Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = "Queued",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Default.InsertDriveFile,
                                contentDescription = "File",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // File Name & Status details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    val statusText = when (task.status) {
                        UploadStatus.UPLOADING -> {
                            val uploadedStr = formatBytes(task.bytesUploaded)
                            val totalStr = if (task.fileSize > 0) formatBytes(task.fileSize) else "?"
                            val speedStr = if (task.speedBps > 0) "${formatBytes(task.speedBps)}/s" else "Calculating..."
                            val etaStr = if (task.etaSeconds > 0) " • ${task.etaSeconds}s left" else ""
                            "$uploadedStr / $totalStr • $speedStr$etaStr"
                        }
                        UploadStatus.QUEUED -> "In upload queue..."
                        UploadStatus.PAUSED -> "Paused • ${formatBytes(task.bytesUploaded)} of ${if (task.fileSize > 0) formatBytes(task.fileSize) else "?"}"
                        UploadStatus.WAITING_FOR_NETWORK -> "Network lost • Waiting for connection..."
                        UploadStatus.FAILED -> "Failed: ${task.errorMessage ?: "Upload error"}"
                        UploadStatus.COMPLETED -> "Upload complete"
                        UploadStatus.CANCELLED -> "Cancelled"
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = when (task.status) {
                            UploadStatus.WAITING_FOR_NETWORK -> MaterialTheme.colorScheme.tertiary
                            UploadStatus.FAILED -> MaterialTheme.colorScheme.error
                            UploadStatus.UPLOADING -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Actions: Pause / Resume / Retry / Cancel
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (task.status) {
                        UploadStatus.UPLOADING -> {
                            IconButton(
                                onClick = { onPause(task.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = "Pause",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        UploadStatus.PAUSED, UploadStatus.WAITING_FOR_NETWORK -> {
                            IconButton(
                                onClick = { onResume(task.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Resume",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        UploadStatus.FAILED -> {
                            IconButton(
                                onClick = { onRetry(task.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        else -> {}
                    }

                    IconButton(
                        onClick = { onCancel(task.id) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Progress bar
            if (task.status == UploadStatus.UPLOADING || task.status == UploadStatus.PAUSED || task.status == UploadStatus.WAITING_FOR_NETWORK) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = when (task.status) {
                        UploadStatus.WAITING_FOR_NETWORK -> MaterialTheme.colorScheme.tertiary
                        UploadStatus.PAUSED -> MaterialTheme.colorScheme.outline
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return if (digitGroups == 0) "$bytes B" else String.format("%.1f %s", value, units[digitGroups])
}

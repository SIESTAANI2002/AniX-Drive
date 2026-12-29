package com.animesh.anix.drive.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoErrorCard(
    errorInfo: VideoPlaybackErrorInfo,
    showExternalOpenButton: Boolean,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, accent) = when (errorInfo.category) {
        VideoPlaybackErrorCategory.CODEC_UNSUPPORTED -> Icons.Default.WarningAmber to Color(0xFFFBBF24)
        VideoPlaybackErrorCategory.DRIVE_QUOTA_EXCEEDED -> Icons.Default.CloudOff to Color(0xFFF87171)
        VideoPlaybackErrorCategory.RATE_LIMITED -> Icons.Default.Schedule to Color(0xFFFBBF24)
        VideoPlaybackErrorCategory.ACCESS_DENIED -> Icons.Default.Lock to Color(0xFFFB923C)
        VideoPlaybackErrorCategory.AUTH_EXPIRED -> Icons.Default.ManageAccounts to Color(0xFF60A5FA)
        VideoPlaybackErrorCategory.FILE_NOT_FOUND -> Icons.Default.InsertDriveFile to Color(0xFF94A3B8)
        VideoPlaybackErrorCategory.NETWORK_ERROR -> Icons.Default.WifiOff to Color(0xFF38BDF8)
        VideoPlaybackErrorCategory.UNSUPPORTED_FORMAT -> Icons.Default.BrokenImage to Color(0xFFF87171)
        VideoPlaybackErrorCategory.UNKNOWN -> Icons.Default.ErrorOutline to Color(0xFFF87171)
    }

    Surface(
        color = Color(0xE614161A),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .testTag("video_error_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = CircleShape,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = errorInfo.title,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = errorInfo.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("video_error_title")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = errorInfo.message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.testTag("video_error_message")
            )

            if (errorInfo.formatTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    errorInfo.formatTags.forEach { tag ->
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (showExternalOpenButton) {
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedButton(
                    onClick = onOpenExternal,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("btn_open_external_player")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open with external player",
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

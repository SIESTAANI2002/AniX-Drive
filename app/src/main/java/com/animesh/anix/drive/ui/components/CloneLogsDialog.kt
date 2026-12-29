package com.animesh.anix.drive.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animesh.anix.drive.data.util.CloneLogEntry
import com.animesh.anix.drive.data.util.CloneLogManager
import com.animesh.anix.drive.data.util.LogLevel
import com.animesh.anix.drive.domain.model.CloneTask
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloneLogsDialog(
    task: CloneTask,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val logsFlow = remember(task.id) { CloneLogManager.instance.getLogsFlow(task.id) }
    val logs by logsFlow.collectAsState()

    var selectedFilter by remember { mutableStateOf<LogLevel?>(null) }
    var autoScroll by remember { mutableStateOf(true) }

    val filteredLogs = remember(logs, selectedFilter) {
        if (selectedFilter == null) logs else logs.filter { it.level == selectedFilter }
    }

    val successCount = remember(logs) { logs.count { it.level == LogLevel.SUCCESS } }
    val warnCount = remember(logs) { logs.count { it.level == LogLevel.WARN } }
    val errorCount = remember(logs) { logs.count { it.level == LogLevel.ERROR } }

    val listState = rememberLazyListState()

    // Auto-scroll to bottom on new log when enabled
    LaunchedEffect(filteredLogs.size, autoScroll) {
        if (autoScroll && filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(filteredLogs.size - 1)
        }
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioAnimatedDialogContent(initialScale = 0.92f) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .fillMaxHeight(0.88f),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0F141C),
                border = BorderStroke(1.dp, Color(0xFF30363D))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color(0xFF1F242C),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = Color(0xFF58A6FF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Transfer Logs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF0F6FC)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = if (errorCount > 0) Color(0xFF490202) else Color(0xFF1F242C),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${logs.size} events",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (errorCount > 0) Color(0xFFFFA198) else Color(0xFF8B949E),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = task.sourceFileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8B949E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Copy Logs Button
                        IconButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("=== AniX Drive Logcat Export ===")
                                    appendLine("Task: ${task.sourceFileName}")
                                    appendLine("Target: ${task.targetAccountEmail}")
                                    appendLine("Time: ${Date()}")
                                    appendLine("----------------------------------------")
                                    for (l in logs) {
                                        val timeStr = timeFormatter.format(Date(l.timestamp))
                                        val line = "[$timeStr] [${l.level}] [${l.tag}] ${l.message}"
                                        appendLine(line)
                                        if (!l.details.isNullOrBlank()) {
                                            appendLine("   Reason: ${l.details}")
                                        }
                                    }
                                }
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("AniX Drive Logs", text))
                                Toast.makeText(context, "Logs copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Logs",
                                tint = Color(0xFF8B949E),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Close Button
                        IconButton(
                            onClick = onDismissRequest
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFF0F6FC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Log Filter Chips (Logcat Style) - Horizontally scrollable so buttons never squish vertically
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${logs.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF161B22),
                            labelColor = Color(0xFFC9D1D9),
                            selectedContainerColor = Color(0xFF1F6FEB),
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color(0xFF30363D))
                    )

                    FilterChip(
                        selected = selectedFilter == LogLevel.SUCCESS,
                        onClick = { selectedFilter = if (selectedFilter == LogLevel.SUCCESS) null else LogLevel.SUCCESS },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(Color(0xFF3FB950), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Copied ($successCount)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF161B22),
                            labelColor = Color(0xFF3FB950),
                            selectedContainerColor = Color(0xFF238636),
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color(0xFF30363D))
                    )

                    FilterChip(
                        selected = selectedFilter == LogLevel.WARN,
                        onClick = { selectedFilter = if (selectedFilter == LogLevel.WARN) null else LogLevel.WARN },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(Color(0xFFD29922), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Skip ($warnCount)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF161B22),
                            labelColor = Color(0xFFD29922),
                            selectedContainerColor = Color(0xFF9E6A03),
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color(0xFF30363D))
                    )

                    FilterChip(
                        selected = selectedFilter == LogLevel.ERROR,
                        onClick = { selectedFilter = if (selectedFilter == LogLevel.ERROR) null else LogLevel.ERROR },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(Color(0xFFF85149), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Errors ($errorCount)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF161B22),
                            labelColor = Color(0xFFF85149),
                            selectedContainerColor = Color(0xFFDA3633),
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color(0xFF30363D))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Terminal / Logcat Screen
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    color = Color(0xFF0D1117),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF21262D))
                ) {
                    if (filteredLogs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (logs.isEmpty()) "Waiting for transfer logs..." else "No logs match the selected filter",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF8B949E)
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredLogs, key = { it.id }) { log ->
                                LogEntryRow(log = log, timeFormatter = timeFormatter)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Bar: Stats & Auto-scroll toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "✓ $successCount copied  •  ⤼ $warnCount skipped  •  ✗ $errorCount failed",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF8B949E),
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Surface(
                        color = if (autoScroll) Color(0xFF1F6FEB).copy(alpha = 0.2f) else Color(0xFF161B22),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (autoScroll) Color(0xFF1F6FEB) else Color(0xFF30363D)),
                        modifier = Modifier.clickable { autoScroll = !autoScroll }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (autoScroll) Color(0xFF58A6FF) else Color(0xFF8B949E),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (autoScroll) "Auto-scroll ON" else "Auto-scroll OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (autoScroll) Color(0xFF58A6FF) else Color(0xFF8B949E)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LogEntryRow(
    log: CloneLogEntry,
    timeFormatter: SimpleDateFormat
) {
    val timeStr = remember(log.timestamp) { timeFormatter.format(Date(log.timestamp)) }

    val (badgeBg, badgeFg, msgColor) = when (log.level) {
        LogLevel.SUCCESS -> Triple(Color(0xFF1B4728), Color(0xFF3FB950), Color(0xFF7EE787))
        LogLevel.WARN -> Triple(Color(0xFF4D3800), Color(0xFFD29922), Color(0xFFF2CC60))
        LogLevel.ERROR -> Triple(Color(0xFF490202), Color(0xFFF85149), Color(0xFFFFA198))
        LogLevel.INFO -> Triple(Color(0xFF0C2D6B), Color(0xFF58A6FF), Color(0xFFC9D1D9))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Timestamp (Logcat style)
            Text(
                text = timeStr,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF6E7681),
                maxLines = 1,
                modifier = Modifier.padding(top = 1.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Tag badge with fixed minimum width for neat columnar alignment
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.widthIn(min = 60.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = log.tag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        fontFamily = FontFamily.Monospace,
                        color = badgeFg,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Message text
            Text(
                text = log.message,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                fontFamily = FontFamily.Monospace,
                color = msgColor,
                modifier = Modifier.weight(1f)
            )
        }

        // Details callout box if available (shows exact reason / exception / HTTP status code)
        if (!log.details.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Surface(
                color = if (log.level == LogLevel.ERROR) Color(0xFF261214) else Color(0xFF241C10),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, if (log.level == LogLevel.ERROR) Color(0xFF671C1E) else Color(0xFF5A4310)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 74.dp)
            ) {
                Text(
                    text = "Cause: ${log.details}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontFamily = FontFamily.Monospace,
                    color = if (log.level == LogLevel.ERROR) Color(0xFFFF7B72) else Color(0xFFE3B341),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

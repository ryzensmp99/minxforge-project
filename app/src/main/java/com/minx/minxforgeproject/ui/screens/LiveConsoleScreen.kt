package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.ui.components.GlassCard
import com.minx.minxforgeproject.ui.components.LiquidSelectableChip
import com.minx.minxforgeproject.ui.components.StatusPill
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveConsoleScreen(
    logs: List<ConsoleLogEntry>,
    activeModelId: String,
    smartFallbackEnabled: Boolean,
    isBuilding: Boolean,
    buildProgress: Float,
    buildStatusText: String,
    onClearLogs: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val palette = LocalLiquidPalette.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var filterLevel by remember { mutableStateOf<LogLevel?>(null) }

    val visibleLogs = remember(logs, filterLevel) {
        if (filterLevel == null) logs else logs.filter { it.level == filterLevel }
    }

    LaunchedEffect(visibleLogs.size) {
        if (visibleLogs.isNotEmpty()) {
            try {
                listState.animateScrollToItem(visibleLogs.lastIndex)
            } catch (_: Throwable) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Console",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = activeModelId,
                        color = palette.accent
                    )
                    if (smartFallbackEnabled) {
                        StatusPill(
                            text = "Auto-Fallback",
                            color = Color(0xFF00E676)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = {
                    val fullLog = logs.joinToString("\n") { entry ->
                        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timestamp))
                        "[$ts] [${entry.level.name}] ${entry.message}"
                    }
                    clipboard.setText(AnnotatedString(fullLog))
                    onCopyFeedback("Console logs copied to clipboard")
                }) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy Logs",
                        tint = palette.textSecondary
                    )
                }

                IconButton(onClick = onClearLogs) {
                    Icon(
                        imageVector = Icons.Filled.ClearAll,
                        contentDescription = "Clear Logs",
                        tint = palette.textSecondary
                    )
                }
            }
        }

        if (isBuilding) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = buildStatusText.ifBlank { "Synthesizing Workspace..." },
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(buildProgress * 100).toInt()}%民",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { buildProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = palette.glassElevated
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidSelectableChip(
                label = "ALL (${logs.size})",
                selected = filterLevel == null,
                onClick = { filterLevel = null }
            )
            LogLevel.entries.forEach { level ->
                val count = logs.count { it.level == level }
                if (count > 0) {
                    LiquidSelectableChip(
                        label = "${level.name} ($count)",
                        selected = filterLevel == level,
                        onClick = { filterLevel = level }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF040711))
                .border(1.dp, palette.accent.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                .padding(8.dp)
        ) {
            if (visibleLogs.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Console buffer is empty",
                        color = palette.textSecondary.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(visibleLogs, key = { it.id }) { entry ->
                        LogEntryRow(entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
fun LogEntryRow(entry: ConsoleLogEntry) {
    val palette = LocalLiquidPalette.current
    val timeString = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timestamp))
    }

    val (badgeText, badgeColor) = when (entry.level) {
        LogLevel.INFO -> "INFO" to Color(0xFF64B5F6)
        LogLevel.SUCCESS -> "SUCCESS" to Color(0xFF81C784)
        LogLevel.WARN -> "WARN" to Color(0xFFFFB74D)
        LogLevel.ERROR -> "ERROR" to Color(0xFFE57373)
        LogLevel.API -> "API" to Color(0xFFBA68C8)
        LogLevel.BUILD -> "BUILD" to Color(0xFFFF8A65)
        LogLevel.GIT -> "GIT" to Color(0xFF4DB6AC)
        LogLevel.LLM -> "LLM" to Color(0xFF4FC3F7)
        LogLevel.MODEL -> "MODEL" to Color(0xFFAED581)
        LogLevel.FALLBACK -> "FALLBACK" to Color(0xFFFFD54F)
        else -> "LOG" to palette.accent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = timeString,
            color = Color.Gray,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )

        Text(
            text = badgeText,
            color = badgeColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            modifier = Modifier.width(66.dp)
        )

        Text(
            text = entry.message,
            color = if (entry.level == LogLevel.ERROR) Color(0xFFFF8A80) else palette.textPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

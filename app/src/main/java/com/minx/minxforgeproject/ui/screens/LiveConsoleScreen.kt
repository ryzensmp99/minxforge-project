package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.LogLevel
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
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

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
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Real-time synthesis & build telemetry",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val textToCopy = visibleLogs.joinToString("\n") { entry ->
                            "[${timeFormatter.format(Date(entry.timestamp))}] [${entry.level.name}] ${entry.message}"
                        }
                        clipboard.setText(AnnotatedString(textToCopy))
                        onCopyFeedback("Copied ${visibleLogs.size} console entries")
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy logs",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onClearLogs) {
                    Icon(
                        imageVector = Icons.Filled.ClearAll,
                        contentDescription = "Clear logs",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.glassSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeModelId,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (smartFallbackEnabled) palette.accent.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (smartFallbackEnabled) palette.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (smartFallbackEnabled) "Fallback ON" else "Fallback OFF",
                        color = if (smartFallbackEnabled) palette.accent else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isBuilding || buildProgress > 0f) {
                Text(
                    text = buildStatusText,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { buildProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = palette.accent,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConsoleFilterChip(
                label = "ALL (${logs.size})",
                selected = filterLevel == null,
                accentColor = palette.accent,
                surfaceColor = palette.glassSurface,
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                onClick = { filterLevel = null }
            )
            LogLevel.entries.forEach { level ->
                val count = logs.count { it.level == level }
                ConsoleFilterChip(
                    label = "${level.name} ($count)",
                    selected = filterLevel == level,
                    accentColor = logLevelColor(level, palette.accent),
                    surfaceColor = palette.glassSurface,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary,
                    onClick = {
                        filterLevel = if (filterLevel == level) null else level
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            if (visibleLogs.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No console output yet",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(visibleLogs, key = { it.id }) { entry ->
                        val levelColor = logLevelColor(entry.level, palette.accent)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = timeFormatter.format(Date(entry.timestamp)),
                                color = palette.textSecondary.copy(alpha = 0.75f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "[${entry.level.name}]",
                                color = levelColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = entry.message,
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun ConsoleFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    surfaceColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) accentColor.copy(alpha = 0.20f) else surfaceColor)
            .border(
                width = 1.dp,
                color = if (selected) accentColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) textPrimary else textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private fun logLevelColor(level: LogLevel, accent: Color): Color {
    return when (level) {
        LogLevel.SUCCESS -> Color(0xFF00E676)
        LogLevel.WARN -> Color(0xFFFFD54F)
        LogLevel.ERROR -> Color(0xFFFF5252)
        LogLevel.API -> accent
        LogLevel.BUILD -> Color(0xFF40C4FF)
        LogLevel.GIT -> Color(0xFFB388FF)
        LogLevel.LLM -> Color(0xFF69F0AE)
        LogLevel.MODEL -> Color(0xFF82B1FF)
        LogLevel.FALLBACK -> Color(0xFFFFAB40)
        LogLevel.INFO -> Color(0xFFB0BEC5)
    }
}

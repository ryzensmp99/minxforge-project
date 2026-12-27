package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import com.minx.minxforgeproject.ui.components.GlassSectionHeader
import com.minx.minxforgeproject.ui.components.LiquidSelectableChip
import com.minx.minxforgeproject.ui.components.StatusPill
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette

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
                Text(
                    text = "Real-time build stream & model fallback trace",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            Row {
                IconButton(onClick = {
                    val allText = visibleLogs.joinToString("\n") { "[${it.timestamp}] [${it.level.label}] ${it.message}" }
                    clipboard.setText(AnnotatedString(allText))
                    onCopyFeedback("Copied ${visibleLogs.size} log line(s)")
                }) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy logs",
                        tint = palette.accent
                    )
                }
                IconButton(onClick = onClearLogs) {
                    Icon(
                        imageVector = Icons.Default.ClearAll,
                        contentDescription = "Clear console",
                        tint = palette.textSecondary
                    )
                }
            }
        }

        GlassCard {
            GlassSectionHeader(
                title = buildStatusText,
                subtitle = "Active model: $activeModelId",
                icon = Icons.Default.Bolt,
                trailing = {
                    StatusPill(
                        text = if (isBuilding) "RUNNING" else if (smartFallbackEnabled) "FALLBACK ON" else "READY",
                        color = if (isBuilding) palette.accent else if (smartFallbackEnabled) palette.success else palette.warning
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { buildProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = palette.accent,
                trackColor = Color.White.copy(alpha = 0.12f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidSelectableChip(
                label = "All",
                selected = filterLevel == null,
                onClick = { filterLevel = null }
            )
            LogLevel.entries.forEach { level ->
                LiquidSelectableChip(
                    label = level.label,
                    selected = filterLevel == level,
                    onClick = { filterLevel = level }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xD903060E))
                .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "minx-studio://stream • ${visibleLogs.size} events",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(visibleLogs, key = { it.id }) { entry ->
                    val tagColor = when (entry.level) {
                        LogLevel.INFO -> Color(0xFF8AB4F8)
                        LogLevel.MODEL -> palette.accent
                        LogLevel.FALLBACK -> Color(0xFFFFB74D)
                        LogLevel.API -> Color(0xFFCE93D8)
                        LogLevel.SUCCESS -> palette.success
                        LogLevel.WARN -> palette.warning
                        LogLevel.ERROR -> palette.error
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = entry.timestamp,
                            color = Color(0xFF637491),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "[${entry.level.label}]",
                            color = tagColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = entry.message,
                            color = palette.textPrimary.copy(alpha = 0.92f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

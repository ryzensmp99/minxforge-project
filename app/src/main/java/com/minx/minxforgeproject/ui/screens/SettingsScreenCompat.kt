package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.LiquidThemePreset
import com.minx.minxforgeproject.model.StudioProject
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.viewmodel.StudioViewModel
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.StateFlow

data class StudioUiStateCompat(
    val settings: StudioSettings = StudioSettings(),
    val isBuilding: Boolean = false,
    val buildProgress: Float = 0f,
    val buildStatusText: String = "Idle",
    val buildStatus: String = "Idle",
    val activeModelId: String = MinxForgeConfigStore.DEFAULT_MODEL_ID,
    val activeModel: String = MinxForgeConfigStore.DEFAULT_MODEL_ID,
    val projects: List<StudioProject> = emptyList(),
    val logs: List<ConsoleLogEntry> = emptyList(),
    val currentProject: StudioProject? = null,
    val isTestingConnection: Boolean = false,
    val isTestingGemini: Boolean = false,
    val connectionStatus: String = "",
    val connectionTestMessage: String? = null,
    val geminiPingMessage: String? = null,
    val isConnected: Boolean? = null
)

private class SettingsUiStateFlow(
    private val viewModel: StudioViewModel
) : StateFlow<StudioUiStateCompat> {
    override val replayCache: List<StudioUiStateCompat>
        get() = listOf(value)

    override val value: StudioUiStateCompat
        get() = StudioUiStateCompat(
            settings = viewModel.settings.value,
            isBuilding = viewModel.isBuilding.value,
            buildProgress = viewModel.buildProgress.value,
            buildStatusText = viewModel.buildStatusText.value,
            buildStatus = viewModel.buildStatusText.value,
            activeModelId = viewModel.activeModelId.value,
            activeModel = viewModel.activeModelId.value,
            projects = viewModel.projects.value,
            logs = viewModel.logs.value,
            currentProject = viewModel.currentProject.value
        )

    override suspend fun collect(collector: FlowCollector<StudioUiStateCompat>): Nothing {
        viewModel.settings.collect {
            collector.emit(value)
        }
    }
}

val StudioViewModel.uiState: StateFlow<StudioUiStateCompat>
    get() = SettingsUiStateFlow(this)

@Composable
fun ThemePresetCard(
    preset: LiquidThemePreset,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) palette.glassElevated else palette.glassSurface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color(preset.accentColor) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(preset.accentColor))
            )
            Column {
                Text(
                    text = preset.name,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (preset.description.isNotBlank()) {
                    Text(
                        text = preset.description,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color(preset.accentColor),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

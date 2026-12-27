package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.LiquidThemePreset
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.ThemeCatalog
import com.minx.minxforgeproject.ui.components.GlassCard
import com.minx.minxforgeproject.ui.components.GlassDropdownSelector
import com.minx.minxforgeproject.ui.components.GlassSectionHeader
import com.minx.minxforgeproject.ui.components.GlassToggleRow
import com.minx.minxforgeproject.ui.components.LiquidActionButton
import com.minx.minxforgeproject.ui.components.LiquidSelectableChip
import com.minx.minxforgeproject.ui.components.StatusPill
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    isTestingKey: Boolean,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onApplyPreset: (LiquidThemePreset) -> Unit,
    onSaveClick: () -> Unit,
    onTestGeminiClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val scrollState = rememberScrollState()
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "Studio Settings",
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "API keys, Smart Fallback chain & live liquid theming",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }

        GlassCard {
            GlassSectionHeader(
                title = "API Credentials",
                subtitle = "Saved locally in SharedPreferences",
                icon = Icons.Default.Key
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = settings.geminiApiKey,
                onValueChange = { value -> onUpdateSettings { it.copy(geminiApiKey = value) } },
                label = { Text("Gemini API Key") },
                singleLine = true,
                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                        Icon(
                            imageVector = if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showGeminiKey) "Hide API key" else "Show API key",
                            tint = palette.accent
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = liquidTextFieldColors(palette)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = settings.githubPat,
                onValueChange = { value -> onUpdateSettings { it.copy(githubPat = value) } },
                label = { Text("GitHub Personal Access Token (PAT)") },
                singleLine = true,
                visualTransformation = if (showGithubPat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showGithubPat = !showGithubPat }) {
                        Icon(
                            imageVector = if (showGithubPat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showGithubPat) "Hide token" else "Show token",
                            tint = palette.accent
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = liquidTextFieldColors(palette)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = settings.githubUsername,
                onValueChange = { value -> onUpdateSettings { it.copy(githubUsername = value) } },
                label = { Text("GitHub Username (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = liquidTextFieldColors(palette)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidSelectableChip(
                    label = if (isTestingKey) "Testing..." else "Test Gemini",
                    selected = !isTestingKey,
                    onClick = { if (!isTestingKey) onTestGeminiClick() },
                    modifier = Modifier.weight(1f)
                )
                LiquidSelectableChip(
                    label = "Save Keys",
                    selected = true,
                    onClick = onSaveClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        GlassCard {
            GlassSectionHeader(
                title = "Gemini Model & Smart Fallback",
                subtitle = "Exact priority auto-switch on 429 / 503 / timeout",
                icon = Icons.Default.Memory
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassToggleRow(
                title = "Smart Fallback (Enabled by default)",
                subtitle = "Automatically hops to the next model on rate-limits or timeouts",
                checked = settings.smartFallbackEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(smartFallbackEnabled = enabled) } }
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassDropdownSelector(
                label = "Default Starting Model",
                selectedValue = settings.defaultModelId,
                options = GeminiModelCatalog.priorityList.map { it.id },
                badgeProvider = { id ->
                    val spec = GeminiModelCatalog.findSpec(id)
                    "Priority #${spec.priority} • ${spec.tag}"
                },
                onOptionSelected = { id -> onUpdateSettings { it.copy(defaultModelId = id) } }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GeminiModelCatalog.priorityList.forEach { spec ->
                    val isSelected = spec.id == settings.defaultModelId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) palette.accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) palette.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(defaultModelId = spec.id) } }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${spec.priority}  ${spec.id}",
                                color = if (isSelected) palette.accent else palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = spec.description,
                                color = palette.textSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(
                            text = spec.tag,
                            color = if (spec.isDefault) palette.success else if (spec.id == "gemini-4-neon") palette.warning else palette.accent
                        )
                    }
                }
            }
        }

        GlassCard {
            GlassSectionHeader(
                title = "Live Theme & Color Customizer",
                subtitle = "Dark / Neon presets, accent & liquid button hues",
                icon = Icons.Default.Palette
            )
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Neon / Dark Presets",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeCatalog.presets.forEach { preset ->
                    LiquidSelectableChip(
                        label = preset.name,
                        selected = settings.themePresetId == preset.id,
                        onClick = { onApplyPreset(preset) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Accent Glow Color",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeCatalog.accentSwatches.forEach { hex ->
                    ColorSwatchDot(
                        colorHex = hex,
                        selected = settings.accentColorHex == hex,
                        onClick = { onUpdateSettings { it.copy(accentColorHex = hex) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Liquid Button Color",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeCatalog.buttonSwatches.forEach { hex ->
                    ColorSwatchDot(
                        colorHex = hex,
                        selected = settings.liquidButtonColorHex == hex,
                        onClick = { onUpdateSettings { it.copy(liquidButtonColorHex = hex) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Glow Intensity: ${(settings.glowIntensity * 100).toInt()}%",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Slider(
                value = settings.glowIntensity,
                onValueChange = { v -> onUpdateSettings { it.copy(glowIntensity = v) } },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                )
            )
        }

        LiquidActionButton(
            text = "Save All Settings",
            icon = Icons.Default.Save,
            onClick = onSaveClick
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, palette.error.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .clickable { onResetClick() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Restore,
                contentDescription = null,
                tint = palette.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Reset Settings to Defaults",
                color = palette.error,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ColorSwatchDot(
    colorHex: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = Color(colorHex)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF04101A),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.model.BuildConfigState
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.BuildOptions
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.ui.components.GlassCard
import com.minx.minxforgeproject.ui.components.GlassDropdownSelector
import com.minx.minxforgeproject.ui.components.GlassSectionHeader
import com.minx.minxforgeproject.ui.components.LiquidActionButton
import com.minx.minxforgeproject.ui.components.LiquidSelectableChip
import com.minx.minxforgeproject.ui.components.StatusPill
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildScreen(
    buildConfig: BuildConfigState,
    settings: StudioSettings,
    activeModelId: String,
    isBuilding: Boolean,
    onUpdateConfig: ((BuildConfigState) -> BuildConfigState) -> Unit,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onExitUpdateMode: () -> Unit,
    onBuildClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val scrollState = rememberScrollState()
    val isUpdateMode = !buildConfig.updateTargetProjectId.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sticky Top Update Mode Banner (if updating an existing project)
        AnimatedVisibility(visible = isUpdateMode) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = palette.accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Updating",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Project Update Mode Active",
                                color = palette.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Applying modifications to '${buildConfig.updateTargetProjectName ?: buildConfig.projectName}'",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onExitUpdateMode,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Exit Update Mode",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Studio Header Status Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "MinxForge Build Studio",
                            color = palette.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Engineered Multi-File Synthesis",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }

                StatusPill(
                    text = activeModelId,
                    color = palette.accent,
                    pulse = isBuilding
                )
            }
        }

        // Mode Selector: Plugin, Mod, App, Script, My Edition
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassSectionHeader(
                    title = "Build Target Mode",
                    subtitle = "Select synthesis template and target architecture",
                    icon = Icons.Filled.Layers
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BuildMode.values().forEach { mode ->
                        val isSelected = buildConfig.mode == mode
                        LiquidSelectableChip(
                            selected = isSelected,
                            onClick = {
                                onUpdateConfig { current ->
                                    val defaultTarget = when (mode) {
                                        BuildMode.PLUGIN -> BuildOptions.pluginPlatforms.first()
                                        BuildMode.MOD -> BuildOptions.modLoaders.first()
                                        BuildMode.APP -> BuildOptions.appTargets.first()
                                        BuildMode.SCRIPT -> BuildOptions.scriptTypes.first()
                                        BuildMode.LAUNCHER -> BuildOptions.launcherEngines.first()
                                    }
                                    val defaultMc = "All Versions (Universal: 1.21+ & 26.x)"
                                    val mappedJava = BuildOptions.mapMinecraftVersionToJava(defaultMc)
                                    current.copy(
                                        mode = mode,
                                        targetPlatform = defaultTarget,
                                        minecraftVersion = defaultMc,
                                        javaVersion = mappedJava
                                    )
                                }
                            },
                            icon = modeIcon(mode),
                            label = mode.label,
                            badge = mode.badge
                        )
                    }
                }
            }
        }

        // Dynamic Configuration Options per Mode
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassSectionHeader(
                    title = "Configuration & Runtimes",
                    subtitle = "Exact version targets and execution environment",
                    icon = Icons.Filled.Tune
                )

                when (buildConfig.mode) {
                    BuildMode.PLUGIN -> {
                        GlassDropdownSelector(
                            label = "Server Platform",
                            options = BuildOptions.pluginPlatforms,
                            selected = buildConfig.targetPlatform,
                            onSelect = { onUpdateConfig { c -> c.copy(targetPlatform = it) } }
                        )

                        GlassDropdownSelector(
                            label = "Minecraft Version",
                            options = BuildOptions.minecraftVersions,
                            selected = buildConfig.minecraftVersion,
                            onSelect = { selectedMc ->
                                val mappedJava = BuildOptions.mapMinecraftVersionToJava(selectedMc)
                                onUpdateConfig { c ->
                                    c.copy(
                                        minecraftVersion = selectedMc,
                                        javaVersion = mappedJava
                                    )
                                }
                            }
                        )

                        GlassDropdownSelector(
                            label = "Java Runtime (Auto-synced to Minecraft version)",
                            options = BuildOptions.javaVersions,
                            selected = buildConfig.javaVersion,
                            onSelect = { onUpdateConfig { c -> c.copy(javaVersion = it) } }
                        )
                    }

                    BuildMode.MOD -> {
                        GlassDropdownSelector(
                            label = "Mod Loader",
                            options = BuildOptions.modLoaders,
                            selected = buildConfig.targetPlatform,
                            onSelect = { onUpdateConfig { c -> c.copy(targetPlatform = it) } }
                        )

                        GlassDropdownSelector(
                            label = "Minecraft Version",
                            options = BuildOptions.minecraftVersions,
                            selected = buildConfig.minecraftVersion,
                            onSelect = { selectedMc ->
                                val mappedJava = BuildOptions.mapMinecraftVersionToJava(selectedMc)
                                onUpdateConfig { c ->
                                    c.copy(
                                        minecraftVersion = selectedMc,
                                        javaVersion = mappedJava
                                    )
                                }
                            }
                        )

                        GlassDropdownSelector(
                            label = "Java Runtime (Auto-synced to Minecraft version)",
                            options = BuildOptions.javaVersions,
                            selected = buildConfig.javaVersion,
                            onSelect = { onUpdateConfig { c -> c.copy(javaVersion = it) } }
                        )
                    }

                    BuildMode.APP -> {
                        GlassDropdownSelector(
                            label = "Application Target",
                            options = BuildOptions.appTargets,
                            selected = buildConfig.targetPlatform,
                            onSelect = { onUpdateConfig { c -> c.copy(targetPlatform = it) } }
                        )
                    }

                    BuildMode.SCRIPT -> {
                        GlassDropdownSelector(
                            label = "Script / Panel Type",
                            options = BuildOptions.scriptTypes,
                            selected = buildConfig.scriptType,
                            onSelect = { onUpdateConfig { c -> c.copy(scriptType = it) } }
                        )
                    }

                    BuildMode.LAUNCHER -> {
                        GlassDropdownSelector(
                            label = "Standalone Launcher Core",
                            options = BuildOptions.launcherEngines,
                            selected = buildConfig.launcherEngine,
                            onSelect = { onUpdateConfig { c -> c.copy(launcherEngine = it) } }
                        )

                        GlassDropdownSelector(
                            label = "Target Minecraft Version",
                            options = BuildOptions.minecraftVersions,
                            selected = buildConfig.minecraftVersion,
                            onSelect = { selectedMc ->
                                val mappedJava = BuildOptions.mapMinecraftVersionToJava(selectedMc)
                                onUpdateConfig { c ->
                                    c.copy(
                                        minecraftVersion = selectedMc,
                                        javaVersion = mappedJava
                                    )
                                }
                            }
                        )

                        GlassDropdownSelector(
                            label = "Bundled Java Runtime (Auto-synced to Minecraft version)",
                            options = BuildOptions.javaVersions,
                            selected = buildConfig.javaVersion,
                            onSelect = { onUpdateConfig { c -> c.copy(javaVersion = it) } }
                        )
                    }
                }
            }
        }

        // Project Identity & Instructions (ONLY Repository Name and AI Build Prompt)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassSectionHeader(
                    title = "Project Identity & Instructions",
                    subtitle = "Repository naming and custom logic prompt",
                    icon = Icons.Filled.Code
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Repository Name",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = buildConfig.projectName,
                        onValueChange = { name ->
                            onUpdateConfig { it.copy(projectName = name) }
                        },
                        placeholder = { Text("e.g. MinxSuperPlugin", color = palette.textSecondary.copy(alpha = 0.5f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "AI Build Prompt (Features, commands, logic)",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = buildConfig.prompt,
                        onValueChange = { p ->
                            onUpdateConfig { it.copy(prompt = p) }
                        },
                        placeholder = {
                            Text(
                                "Describe the complete architecture, commands, listeners, configs, UI flows, and custom logic to synthesize...",
                                color = palette.textSecondary.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        },
                        minLines = 4,
                        maxLines = 10,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Master Build Action Button
        LiquidActionButton(
            text = when {
                isBuilding -> "Synthesizing Code Structure..."
                isUpdateMode -> "Apply Update to Project"
                else -> "Generate & Build Project"
            },
            onClick = onBuildClick,
            enabled = !isBuilding && buildConfig.projectName.isNotBlank(),
            icon = if (isBuilding) null else Icons.Filled.RocketLaunch,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))
    }
}

private fun modeIcon(mode: BuildMode): ImageVector = when (mode) {
    BuildMode.PLUGIN -> Icons.Filled.Extension
    BuildMode.MOD -> Icons.Filled.SportsEsports
    BuildMode.APP -> Icons.Filled.Smartphone
    BuildMode.SCRIPT -> Icons.Filled.Terminal
    BuildMode.LAUNCHER -> Icons.Filled.PlayArrow
}

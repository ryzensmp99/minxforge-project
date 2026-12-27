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
import com.minx.minxforgeproject.ui.components.GlassToggleRow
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
        // Sticky Top Update Mode Banner
        AnimatedVisibility(visible = isUpdateMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF2E1065).copy(alpha = 0.85f),
                                Color(0xFF1E1B4B).copy(alpha = 0.85f)
                            )
                        )
                    )
                    .border(1.dp, palette.accent, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Updating: ${buildConfig.updateTargetProjectName ?: buildConfig.projectName}",
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${buildConfig.existingFilesForUpdate.size} base files loaded in memory",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.error.copy(alpha = 0.15f))
                            .border(1.dp, palette.error.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { onExitUpdateMode() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Cancel Update",
                            color = palette.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Screen Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isUpdateMode) "MinxForge Update Studio" else "MinxForge Build Studio",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isUpdateMode) "Incremental workspace update mode" else "Dynamic synthesis & multi-file generation",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            StatusPill(
                text = activeModelId,
                color = palette.accent
            )
        }

        // Build Mode Tabs
        GlassCard {
            GlassSectionHeader(
                title = "Workspace Mode",
                subtitle = "Choose target framework or standalone environment",
                icon = Icons.Default.Layers
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuildMode.entries.forEach { mode ->
                    LiquidSelectableChip(
                        selected = buildConfig.mode == mode,
                        label = mode.label,
                        onClick = {
                            onUpdateConfig { it.copy(mode = mode) }
                        }
                    )
                }
            }
        }

        // Target Configuration
        GlassCard {
            GlassSectionHeader(
                title = "Target Engine & Version",
                subtitle = buildConfig.mode.subtitle,
                icon = Icons.Default.Tune
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (buildConfig.mode) {
                BuildMode.PLUGIN -> {
                    GlassDropdownSelector(
                        label = "Server Platform",
                        options = BuildOptions.pluginPlatforms,
                        selected = buildConfig.targetPlatform,
                        onSelect = { p -> onUpdateConfig { it.copy(targetPlatform = p) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassDropdownSelector(
                        label = "Target Minecraft Version",
                        options = BuildOptions.minecraftVersions,
                        selected = buildConfig.targetVersion,
                        onSelect = { v -> onUpdateConfig { it.copy(targetVersion = v) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassDropdownSelector(
                        label = "Java Runtime Toolchain",
                        options = BuildOptions.javaVersions,
                        selected = buildConfig.javaVersion,
                        onSelect = { j -> onUpdateConfig { it.copy(javaVersion = j) } }
                    )
                }
                BuildMode.MOD -> {
                    GlassDropdownSelector(
                        label = "Mod Loader",
                        options = BuildOptions.modLoaders,
                        selected = buildConfig.targetPlatform,
                        onSelect = { p -> onUpdateConfig { it.copy(targetPlatform = p) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassDropdownSelector(
                        label = "Target Minecraft Version",
                        options = BuildOptions.minecraftVersions,
                        selected = buildConfig.targetVersion,
                        onSelect = { v -> onUpdateConfig { it.copy(targetVersion = v) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassDropdownSelector(
                        label = "Java Runtime Toolchain",
                        options = BuildOptions.javaVersions,
                        selected = buildConfig.javaVersion,
                        onSelect = { j -> onUpdateConfig { it.copy(javaVersion = j) } }
                    )
                }
                BuildMode.APP -> {
                    GlassDropdownSelector(
                        label = "Application Target",
                        options = BuildOptions.appTargets,
                        selected = buildConfig.targetPlatform,
                        onSelect = { p -> onUpdateConfig { it.copy(targetPlatform = p) } }
                    )
                }
                BuildMode.SCRIPT -> {
                    GlassDropdownSelector(
                        label = "Script Type",
                        options = BuildOptions.scriptTypes,
                        selected = buildConfig.targetPlatform,
                        onSelect = { p -> onUpdateConfig { it.copy(targetPlatform = p) } }
                    )
                }
                BuildMode.LAUNCHER -> {
                    GlassDropdownSelector(
                        label = "Launcher Base Engine",
                        options = BuildOptions.launcherEngines,
                        selected = buildConfig.targetPlatform,
                        onSelect = { p -> onUpdateConfig { it.copy(targetPlatform = p) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassDropdownSelector(
                        label = "JVM Garbage Collector Preset",
                        options = BuildOptions.launcherJvmPresets,
                        selected = buildConfig.javaVersion,
                        onSelect = { j -> onUpdateConfig { it.copy(javaVersion = j) } }
                    )
                }
            }
        }

        // Project Details & Prompt
        GlassCard {
            GlassSectionHeader(
                title = "Project Identity & Instructions",
                subtitle = "Name, repository, and custom AI prompt specifications",
                icon = Icons.Default.Code
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = buildConfig.projectName,
                onValueChange = { n -> onUpdateConfig { it.copy(projectName = n) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Project Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.glassElevated,
                    unfocusedContainerColor = palette.glassSurface,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.accent.copy(alpha = 0.25f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = buildConfig.githubRepoName,
                onValueChange = { r -> onUpdateConfig { it.copy(githubRepoName = r) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("GitHub Repo (optional)") },
                placeholder = { Text(buildConfig.projectName.lowercase().replace(" ", "-")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.glassElevated,
                    unfocusedContainerColor = palette.glassSurface,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.accent.copy(alpha = 0.25f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = buildConfig.prompt,
                onValueChange = { p -> onUpdateConfig { it.copy(prompt = p) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                label = { Text(if (isUpdateMode) "Update Instructions (What to modify/add)" else "AI Build Prompt (Features, commands, logic)") },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.glassElevated,
                    unfocusedContainerColor = palette.glassSurface,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.accent.copy(alpha = 0.25f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            GlassToggleRow(
                title = "Auto GitHub Commit",
                subtitle = "Commit real workspace files immediately after build",
                checked = buildConfig.pushToGithubOnSuccess,
                onCheckedChange = { ch -> onUpdateConfig { it.copy(pushToGithubOnSuccess = ch) } }
            )
        }

        // Primary Action Button
        LiquidActionButton(
            text = if (isBuilding) "Synthesizing Workspace..." else if (isUpdateMode) "✓ Update Project" else "⚡ Build Full Project",
            icon = if (isBuilding) Icons.Default.AutoAwesome else Icons.Default.RocketLaunch,
            enabled = !isBuilding,
            onClick = onBuildClick
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.BuildConfigBridge
import com.minx.minxforgeproject.model.BuildConfigState
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.WorkspaceAppSubMode
import com.minx.minxforgeproject.model.WorkspaceConfigState
import com.minx.minxforgeproject.model.WorkspaceConfigStore
import com.minx.minxforgeproject.model.WorkspaceSpecs
import com.minx.minxforgeproject.ui.components.GlassDropdownSelector
import com.minx.minxforgeproject.ui.components.NebulaActiveModelBadge
import com.minx.minxforgeproject.ui.components.NebulaGradientButton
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
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val scrollState = rememberScrollState()

    val masterConfig by MinxForgeConfigStore.config.collectAsState()
    val storeActiveModel by MinxForgeConfigStore.activeModelId.collectAsState()
    val workspace by WorkspaceConfigStore.state.collectAsState()

    LaunchedEffect(Unit) {
        MinxForgeConfigStore.ensureLoaded(context)
        WorkspaceConfigStore.ensureLoaded(context)
        val initial = WorkspaceConfigStore.state.value
        onUpdateConfig { BuildConfigBridge.syncWorkspaceToBuildConfig(it, initial) }
    }

    val leftColor = Color(masterConfig.nebulaLeftColorHex)
    val rightColor = Color(masterConfig.nebulaRightColorHex)
    val nebulaBrush = Brush.horizontalGradient(listOf(leftColor, rightColor))

    val isUpdateMode = !buildConfig.updateTargetProjectId.isNullOrBlank()

    val repoNameAliases = remember { listOf("repoName", "repositoryName", "projectName", "name") }
    val promptAliases = remember { listOf("prompt", "aiPrompt", "buildPrompt", "instructions", "description") }

    var repoName by remember { mutableStateOf(BuildConfigBridge.readString(buildConfig, repoNameAliases)) }
    var aiPrompt by remember { mutableStateOf(BuildConfigBridge.readString(buildConfig, promptAliases)) }

    LaunchedEffect(buildConfig.updateTargetProjectId) {
        val currentRepo = BuildConfigBridge.readString(buildConfig, repoNameAliases)
        val currentPrompt = BuildConfigBridge.readString(buildConfig, promptAliases)
        if (currentRepo.isNotBlank() || isUpdateMode) repoName = currentRepo
        if (currentPrompt.isNotBlank() || isUpdateMode) aiPrompt = currentPrompt
    }

    val effectiveActiveModel = MinxForgeConfigStore.sanitizeModelId(
        if (isBuilding && activeModelId.isNotBlank()) activeModelId else storeActiveModel.ifBlank { masterConfig.primaryModelId }
    )

    fun updateWorkspace(transform: (WorkspaceConfigState) -> WorkspaceConfigState) {
        WorkspaceConfigStore.update(context, transform)
        val latest = WorkspaceConfigStore.state.value
        onUpdateConfig { BuildConfigBridge.syncWorkspaceToBuildConfig(it, latest) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header with Live Active Model Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MinxForge Build Studio",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${workspace.activeMode.label} • ${workspace.activeMode.subtitle}",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            NebulaActiveModelBadge(modelId = effectiveActiveModel)
        }

        // Update Mode Banner
        AnimatedVisibility(visible = isUpdateMode) {
            NebulaSectionCard(
                leftColor = leftColor,
                rightColor = rightColor,
                borderAlpha = 0.85f
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Update Mode",
                            tint = leftColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Updating Existing Project",
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = repoName.ifBlank { "Loaded workspace" },
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = {
                        StudioSoundEngine.playClick(context)
                        onExitUpdateMode()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Exit Update Mode",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Dynamic Mode Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildMode.entries.forEach { mode ->
                val selected = workspace.activeMode == mode
                val icon = when (mode) {
                    BuildMode.PLUGIN -> Icons.Filled.Extension
                    BuildMode.MOD -> Icons.Filled.Layers
                    BuildMode.APP -> Icons.Filled.Smartphone
                    BuildMode.SCRIPT -> Icons.Filled.Terminal
                    BuildMode.LAUNCHER -> Icons.Filled.RocketLaunch
                }
                NebulaSelectableChip(
                    label = mode.label,
                    selected = selected,
                    leftColor = leftColor,
                    rightColor = rightColor,
                    icon = icon,
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        updateWorkspace { it.copy(activeMode = mode) }
                    }
                )
            }
        }

        // Clean Project Identity & Instructions (ONLY Repository Name & AI Build Prompt)
        NebulaSectionCard(
            leftColor = leftColor,
            rightColor = rightColor
        ) {
            NebulaHeaderRow(
                title = "Project Identity & Instructions",
                icon = Icons.Filled.Code,
                brush = nebulaBrush
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = repoName,
                onValueChange = { next ->
                    repoName = next
                    onUpdateConfig { BuildConfigBridge.writeString(it, repoNameAliases, next) }
                },
                label = { Text("Repository Name") },
                placeholder = { Text("e.g. skywars-universal-plugin") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = nebulaTextFieldColors(leftColor, rightColor, palette.textPrimary, palette.textSecondary)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = aiPrompt,
                onValueChange = { next ->
                    aiPrompt = next
                    onUpdateConfig { BuildConfigBridge.writeString(it, promptAliases, next) }
                },
                label = { Text("AI Build Prompt (Features, commands, logic)") },
                placeholder = { Text("Describe features, commands, UI screens, mechanics, or automation steps...") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = nebulaTextFieldColors(leftColor, rightColor, palette.textPrimary, palette.textSecondary)
            )
        }

        // Dynamic Workspace Options (ONLY relevant options for selected mode)
        AnimatedContent(
            targetState = workspace.activeMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "workspace_mode_options"
        ) { mode ->
            NebulaSectionCard(
                leftColor = leftColor,
                rightColor = rightColor
            ) {
                when (mode) {
                    BuildMode.PLUGIN -> PluginWorkspaceOptions(
                        workspace = workspace,
                        leftColor = leftColor,
                        rightColor = rightColor,
                        nebulaBrush = nebulaBrush,
                        onUpdate = ::updateWorkspace
                    )
                    BuildMode.MOD -> ModWorkspaceOptions(
                        workspace = workspace,
                        leftColor = leftColor,
                        rightColor = rightColor,
                        nebulaBrush = nebulaBrush,
                        onUpdate = ::updateWorkspace
                    )
                    BuildMode.APP -> AppWorkspaceOptions(
                        workspace = workspace,
                        leftColor = leftColor,
                        rightColor = rightColor,
                        nebulaBrush = nebulaBrush,
                        onUpdate = ::updateWorkspace
                    )
                    BuildMode.SCRIPT -> ScriptWorkspaceOptions(
                        workspace = workspace,
                        leftColor = leftColor,
                        rightColor = rightColor,
                        nebulaBrush = nebulaBrush,
                        onUpdate = ::updateWorkspace
                    )
                    BuildMode.LAUNCHER -> LauncherWorkspaceOptions(
                        workspace = workspace,
                        leftColor = leftColor,
                        rightColor = rightColor,
                        nebulaBrush = nebulaBrush,
                        onUpdate = ::updateWorkspace
                    )
                }
            }
        }

        // AI Model & Auto-Fallback Card (Directly above Build Full Project button)
        NebulaSectionCard(
            leftColor = leftColor,
            rightColor = rightColor,
            borderAlpha = 0.78f
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NebulaHeaderRow(
                    title = "AI Model & Auto-Fallback",
                    icon = Icons.Filled.AutoAwesome,
                    brush = nebulaBrush,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "180s / 300s",
                    color = leftColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(leftColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val modelSpecs = MinxForgeConfigStore.FALLBACK_MODELS
            val selectedSpec = modelSpecs.find { it.id == MinxForgeConfigStore.sanitizeModelId(masterConfig.primaryModelId) }
                ?: modelSpecs.first()

            GlassDropdownSelector(
                label = "Primary AI Model",
                options = modelSpecs,
                selected = selectedSpec,
                onSelect = { spec ->
                    StudioSoundEngine.playClick(context)
                    BuildConfigBridge.syncMasterModelConfig(context, primaryModelId = spec.id)
                    onUpdateSettings { it.copy(defaultModelId = spec.id) }
                    WorkspaceConfigStore.update(context) { it.copy(primaryModelId = spec.id) }
                },
                itemLabel = { "#${it.priority}  ${it.displayName} (${it.id})" }
            )

            Spacer(modifier = Modifier.height(10.dp))

            NebulaToggleRow(
                title = "Auto-Fallback Models",
                subtitle = "Auto-switch on timeout, HTTP 429, 503, or 409",
                checked = masterConfig.autoFallbackEnabled,
                leftColor = leftColor,
                rightColor = rightColor,
                icon = Icons.Filled.SwapHoriz,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.playToggle(context, enabled)
                    BuildConfigBridge.syncMasterModelConfig(context, autoFallbackEnabled = enabled)
                    onUpdateSettings { it.copy(smartFallbackEnabled = enabled) }
                    WorkspaceConfigStore.update(context) { it.copy(autoFallbackModels = enabled) }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            NebulaToggleRow(
                title = "Auto-Fix on Build Error",
                subtitle = "Enforce strict self-checking & valid build scripts",
                checked = masterConfig.autoFixOnBuildError,
                leftColor = leftColor,
                rightColor = rightColor,
                icon = Icons.Filled.AutoFixHigh,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.playToggle(context, enabled)
                    BuildConfigBridge.syncMasterModelConfig(context, autoFixOnBuildError = enabled)
                    WorkspaceConfigStore.update(context) { it.copy(autoFixOnBuildError = enabled) }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Order: ${WorkspaceSpecs.exactFallbackModels.joinToString(" → ")}",
                color = palette.textSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }

        // Primary Build Button with Dynamic Nebula Dual-Color Gradient
        if (isBuilding) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(nebulaBrush.let { Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.6f), rightColor.copy(alpha = 0.6f))) }),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Building with $effectiveActiveModel...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            NebulaGradientButton(
                text = if (isUpdateMode) "Update Project" else "Build Full Project",
                onClick = {
                    StudioSoundEngine.playClick(context)
                    val latest = WorkspaceConfigStore.state.value
                    onUpdateConfig { cfg ->
                        var synced = BuildConfigBridge.syncWorkspaceToBuildConfig(cfg, latest)
                        synced = BuildConfigBridge.writeString(synced, repoNameAliases, repoName)
                        synced = BuildConfigBridge.writeString(synced, promptAliases, aiPrompt)
                        synced
                    }
                    onBuildClick()
                },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.RocketLaunch,
                config = masterConfig
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginWorkspaceOptions(
    workspace: WorkspaceConfigState,
    leftColor: Color,
    rightColor: Color,
    nebulaBrush: Brush,
    onUpdate: ((WorkspaceConfigState) -> WorkspaceConfigState) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    NebulaHeaderRow(title = "Plugin Configuration", icon = Icons.Filled.Extension, brush = nebulaBrush)
    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Server Platform",
        options = WorkspaceSpecs.pluginPlatforms,
        selected = workspace.pluginPlatform,
        onSelect = { p ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(pluginPlatform = p) }
        }
    )

    Spacer(modifier = Modifier.height(10.dp))

    Text("Build Tool", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkspaceSpecs.buildTools.forEach { tool ->
            NebulaSegmentedOption(
                label = tool,
                selected = workspace.pluginBuildTool == tool,
                leftColor = leftColor,
                rightColor = rightColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(pluginBuildTool = tool) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Minecraft Version",
        options = WorkspaceSpecs.minecraftVersions,
        selected = workspace.pluginMcVersion,
        onSelect = { version ->
            StudioSoundEngine.playClick(context)
            val autoJava = WorkspaceSpecs.mapMcVersionToJava(version)
            onUpdate { it.copy(pluginMcVersion = version, pluginJavaVersion = autoJava) }
        }
    )

    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Java Runtime (Auto-Mapped)",
        options = WorkspaceSpecs.javaRuntimes,
        selected = workspace.pluginJavaVersion,
        onSelect = { java ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(pluginJavaVersion = java) }
        }
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = WorkspaceSpecs.javaRuntimeHint(workspace.pluginMcVersion),
        color = leftColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text("API Integrations", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WorkspaceSpecs.pluginApis.forEach { api ->
            val active = api in workspace.pluginApis
            NebulaSelectableChip(
                label = api,
                selected = active,
                leftColor = leftColor,
                rightColor = rightColor,
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate {
                        val next = if (active) it.pluginApis - api else it.pluginApis + api
                        it.copy(pluginApis = next)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModWorkspaceOptions(
    workspace: WorkspaceConfigState,
    leftColor: Color,
    rightColor: Color,
    nebulaBrush: Brush,
    onUpdate: ((WorkspaceConfigState) -> WorkspaceConfigState) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    NebulaHeaderRow(title = "Mod Configuration", icon = Icons.Filled.Layers, brush = nebulaBrush)
    Spacer(modifier = Modifier.height(10.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WorkspaceSpecs.modLoaders.forEach { loader ->
            NebulaSelectableChip(
                label = loader,
                selected = workspace.modLoader == loader,
                leftColor = leftColor,
                rightColor = rightColor,
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(modLoader = loader) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Minecraft Version",
        options = WorkspaceSpecs.minecraftVersions,
        selected = workspace.modMcVersion,
        onSelect = { version ->
            StudioSoundEngine.playClick(context)
            val autoJava = WorkspaceSpecs.mapMcVersionToJava(version)
            onUpdate { it.copy(modMcVersion = version, modJavaVersion = autoJava) }
        }
    )

    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Java Runtime (Auto-Mapped)",
        options = WorkspaceSpecs.javaRuntimes,
        selected = workspace.modJavaVersion,
        onSelect = { java ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(modJavaVersion = java) }
        }
    )

    Spacer(modifier = Modifier.height(6.dp))
    val loaderVer = WorkspaceSpecs.fabricLoaderForMc(workspace.modMcVersion)
    val apiVer = WorkspaceSpecs.fabricApiForMc(workspace.modMcVersion)
    Text(
        text = if (workspace.modLoader == "Fabric" || workspace.modLoader == "Quilt") {
            "${WorkspaceSpecs.javaRuntimeHint(workspace.modMcVersion)}\nLoader: $loaderVer • Fabric API: $apiVer"
        } else {
            WorkspaceSpecs.javaRuntimeHint(workspace.modMcVersion)
        },
        color = leftColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 15.sp
    )

    Spacer(modifier = Modifier.height(10.dp))
    Text("Environment", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkspaceSpecs.modEnvironments.forEach { env ->
            NebulaSegmentedOption(
                label = env,
                selected = workspace.modEnvironment == env,
                leftColor = leftColor,
                rightColor = rightColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(modEnvironment = env) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    NebulaToggleRow(
        title = "Mixin Auto-Config",
        subtitle = "Generate mixin JSON & refmap configuration",
        checked = workspace.modMixinEnabled,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Tune,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(modMixinEnabled = enabled) }
        }
    )
    NebulaToggleRow(
        title = "ModMenu Integration",
        subtitle = "Add in-game config screen entrypoint",
        checked = workspace.modMenuEnabled,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Shield,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(modMenuEnabled = enabled) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppWorkspaceOptions(
    workspace: WorkspaceConfigState,
    leftColor: Color,
    rightColor: Color,
    nebulaBrush: Brush,
    onUpdate: ((WorkspaceConfigState) -> WorkspaceConfigState) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    NebulaHeaderRow(
        title = "App & Game Studio",
        icon = if (workspace.appSubMode == WorkspaceAppSubMode.GAME) Icons.Filled.SportsEsports else Icons.Filled.Smartphone,
        brush = nebulaBrush
    )
    Spacer(modifier = Modifier.height(10.dp))

    // Sub-Toggle: [ Android App ] | [ 3D/2D Game ]
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkspaceAppSubMode.entries.forEach { sub ->
            NebulaSegmentedOption(
                label = sub.label,
                selected = workspace.appSubMode == sub,
                leftColor = leftColor,
                rightColor = rightColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(appSubMode = sub) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (workspace.appSubMode == WorkspaceAppSubMode.ANDROID_APP) {
        GlassDropdownSelector(
            label = "Android Tech Stack",
            options = WorkspaceSpecs.androidAppStacks,
            selected = workspace.androidStack,
            onSelect = { stack ->
                StudioSoundEngine.playClick(context)
                onUpdate { it.copy(androidStack = stack) }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text("Capabilities", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkspaceSpecs.androidAppFeatures.forEach { feat ->
                val active = feat in workspace.androidFeatures
                NebulaSelectableChip(
                    label = feat,
                    selected = active,
                    leftColor = leftColor,
                    rightColor = rightColor,
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        onUpdate {
                            val next = if (active) it.androidFeatures - feat else it.androidFeatures + feat
                            it.copy(androidFeatures = next)
                        }
                    }
                )
            }
        }
    } else {
        GlassDropdownSelector(
            label = "Game Engine",
            options = WorkspaceSpecs.gameEngines,
            selected = workspace.gameEngine,
            onSelect = { eng ->
                StudioSoundEngine.playClick(context)
                onUpdate { it.copy(gameEngine = eng) }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Genre",
            options = WorkspaceSpecs.gameGenres,
            selected = workspace.gameGenre,
            onSelect = { genre ->
                StudioSoundEngine.playClick(context)
                onUpdate { it.copy(gameGenre = genre) }
            }
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "7 Realism Presets (${workspace.gameRealismPresets.size}/7 active)",
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkspaceSpecs.realismPresets.forEach { preset ->
                val active = preset in workspace.gameRealismPresets
                NebulaSelectableChip(
                    label = preset,
                    selected = active,
                    leftColor = leftColor,
                    rightColor = rightColor,
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        onUpdate {
                            val next = if (active) it.gameRealismPresets - preset else it.gameRealismPresets + preset
                            it.copy(gameRealismPresets = next)
                        }
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("Gameplay & Networking", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkspaceSpecs.gameFeatures.forEach { feat ->
                val active = feat in workspace.gameFeatures
                NebulaSelectableChip(
                    label = feat,
                    selected = active,
                    leftColor = leftColor,
                    rightColor = rightColor,
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        onUpdate {
                            val next = if (active) it.gameFeatures - feat else it.gameFeatures + feat
                            it.copy(gameFeatures = next)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptWorkspaceOptions(
    workspace: WorkspaceConfigState,
    leftColor: Color,
    rightColor: Color,
    nebulaBrush: Brush,
    onUpdate: ((WorkspaceConfigState) -> WorkspaceConfigState) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    NebulaHeaderRow(title = "Automation & Script Setup", icon = Icons.Filled.Terminal, brush = nebulaBrush)
    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Script Template",
        options = WorkspaceSpecs.scriptTemplates,
        selected = workspace.scriptTemplate,
        onSelect = { tpl ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(scriptTemplate = tpl) }
        }
    )
    Spacer(modifier = Modifier.height(10.dp))

    Text("Target Operating System", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WorkspaceSpecs.scriptOsTargets.forEach { os ->
            NebulaSelectableChip(
                label = os,
                selected = workspace.scriptOsTarget == os,
                leftColor = leftColor,
                rightColor = rightColor,
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(scriptOsTarget = os) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    GlassDropdownSelector(
        label = "Tunnel Provider",
        options = WorkspaceSpecs.scriptTunnels,
        selected = workspace.scriptTunnel,
        onSelect = { tunnel ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(scriptTunnel = tunnel) }
        }
    )

    Spacer(modifier = Modifier.height(8.dp))
    NebulaToggleRow(
        title = "tmux Keepalive / Auto-Restart",
        subtitle = "Auto-restart server or bot session on exit",
        checked = workspace.scriptTmuxKeepalive,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Memory,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(scriptTmuxKeepalive = enabled) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LauncherWorkspaceOptions(
    workspace: WorkspaceConfigState,
    leftColor: Color,
    rightColor: Color,
    nebulaBrush: Brush,
    onUpdate: ((WorkspaceConfigState) -> WorkspaceConfigState) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    NebulaHeaderRow(title = "My Edition Launcher", icon = Icons.Filled.RocketLaunch, brush = nebulaBrush)
    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Base Engine",
        options = WorkspaceSpecs.launcherEngines,
        selected = workspace.launcherBaseEngine,
        onSelect = { eng ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(launcherBaseEngine = eng) }
        }
    )
    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Minecraft Version",
        options = WorkspaceSpecs.launcherMinecraftVersions,
        selected = workspace.launcherMcVersion,
        onSelect = { version ->
            StudioSoundEngine.playClick(context)
            val autoJava = WorkspaceSpecs.mapMcVersionToJava(version)
            onUpdate { it.copy(launcherMcVersion = version, launcherJavaVersion = autoJava) }
        }
    )
    Spacer(modifier = Modifier.height(10.dp))

    GlassDropdownSelector(
        label = "Java Runtime (Auto-Mapped)",
        options = WorkspaceSpecs.javaRuntimes,
        selected = workspace.launcherJavaVersion,
        onSelect = { java ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(launcherJavaVersion = java) }
        }
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = WorkspaceSpecs.javaRuntimeHint(workspace.launcherMcVersion),
        color = leftColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )

    Spacer(modifier = Modifier.height(10.dp))
    GlassDropdownSelector(
        label = "JVM GC Preset",
        options = WorkspaceSpecs.jvmGcPresets,
        selected = workspace.launcherGcPreset,
        onSelect = { gc ->
            StudioSoundEngine.playClick(context)
            onUpdate { it.copy(launcherGcPreset = gc) }
        }
    )

    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("RAM Allocation", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(
            text = "${workspace.launcherRamMb} MB (${String.format("%.1f", workspace.launcherRamMb / 1024f)} GB)",
            color = leftColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
    Slider(
        value = workspace.launcherRamMb.toFloat(),
        onValueChange = { raw ->
            val snapped = ((raw / 512f).toInt() * 512).coerceIn(1024, 12288)
            onUpdate { it.copy(launcherRamMb = snapped) }
        },
        valueRange = 1024f..12288f,
        colors = SliderDefaults.colors(
            thumbColor = leftColor,
            activeTrackColor = leftColor,
            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
        )
    )

    Spacer(modifier = Modifier.height(6.dp))
    Text("FPS Boost Preset", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WorkspaceSpecs.fpsBoostPresets.forEach { preset ->
            NebulaSelectableChip(
                label = preset,
                selected = workspace.launcherFpsPreset == preset,
                leftColor = leftColor,
                rightColor = rightColor,
                onClick = {
                    StudioSoundEngine.playClick(context)
                    onUpdate { it.copy(launcherFpsPreset = preset) }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    NebulaToggleRow(
        title = "Custom Control Editor",
        subtitle = "Touch button layout & opacity customization",
        checked = workspace.launcherControlEditor,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Tune,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(launcherControlEditor = enabled) }
        }
    )
    NebulaToggleRow(
        title = "Ely.by Skin Support",
        subtitle = "Alternative skin & cape authentication",
        checked = workspace.launcherElyBySkins,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Shield,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(launcherElyBySkins = enabled) }
        }
    )
    NebulaToggleRow(
        title = "Modpack / Shader Loader",
        subtitle = "One-tap shaderpack & modpack import",
        checked = workspace.launcherModpackShaders,
        leftColor = leftColor,
        rightColor = rightColor,
        icon = Icons.Filled.Layers,
        onCheckedChange = { enabled ->
            StudioSoundEngine.playToggle(context, enabled)
            onUpdate { it.copy(launcherModpackShaders = enabled) }
        }
    )
}

@Composable
private fun NebulaSectionCard(
    leftColor: Color,
    rightColor: Color,
    modifier: Modifier = Modifier,
    borderAlpha: Float = 0.48f,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.glassSurface)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(leftColor.copy(alpha = borderAlpha), rightColor.copy(alpha = borderAlpha))
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp),
        content = content
    )
}

@Composable
private fun NebulaHeaderRow(
    title: String,
    icon: ImageVector,
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(brush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NebulaSelectableChip(
    label: String,
    selected: Boolean,
    leftColor: Color,
    rightColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(50)
    val bgModifier = if (selected) {
        Modifier.background(
            Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.28f), rightColor.copy(alpha = 0.28f))),
            shape
        )
    } else {
        Modifier.background(Color.White.copy(alpha = 0.06f), shape)
    }
    val borderBrush = if (selected) {
        Brush.horizontalGradient(listOf(leftColor, rightColor))
    } else {
        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.16f)))
    }

    Row(
        modifier = Modifier
            .clip(shape)
            .then(bgModifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else palette.textSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            color = if (selected) Color.White else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun NebulaSegmentedOption(
    label: String,
    selected: Boolean,
    leftColor: Color,
    rightColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(Brush.horizontalGradient(listOf(leftColor, rightColor)), shape)
                } else {
                    Modifier.background(Color.White.copy(alpha = 0.06f), shape)
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NebulaToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    leftColor: Color,
    rightColor: Color,
    icon: ImageVector,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) leftColor else palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (checked) rightColor else Color.White.copy(alpha = 0.2f),
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.22f)
            )
        )
    }
}

@Composable
private fun nebulaTextFieldColors(
    leftColor: Color,
    rightColor: Color,
    textPrimary: Color,
    textSecondary: Color
) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = leftColor,
    unfocusedBorderColor = rightColor.copy(alpha = 0.42f),
    focusedTextColor = textPrimary,
    unfocusedTextColor = textPrimary,
    focusedLabelColor = leftColor,
    unfocusedLabelColor = textSecondary,
    cursorColor = leftColor,
    focusedContainerColor = Color.Black.copy(alpha = 0.22f),
    unfocusedContainerColor = Color.Black.copy(alpha = 0.16f)
)

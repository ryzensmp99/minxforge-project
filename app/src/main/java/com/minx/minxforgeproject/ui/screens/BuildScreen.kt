package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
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
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onBuildClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Dynamic synthesis with Smart Auto-Fallback",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            StatusPill(
                text = if (settings.smartFallbackEnabled) "FALLBACK ON" else "LOCKED",
                color = if (settings.smartFallbackEnabled) palette.success else palette.warning
            )
        }

        GlassCard {
            GlassSectionHeader(
                title = "Gemini Engine & Smart Fallback",
                subtitle = "Auto-switches on 429 / 503 / timeout errors",
                icon = Icons.Default.Memory
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassDropdownSelector(
                label = "Active Default Model (Priority Order)",
                selectedValue = settings.defaultModelId,
                options = GeminiModelCatalog.priorityList.map { it.id },
                badgeProvider = { id ->
                    val spec = GeminiModelCatalog.findSpec(id)
                    "#${spec.priority} • ${spec.tag}"
                },
                onOptionSelected = { newId ->
                    onUpdateSettings { it.copy(defaultModelId = newId) }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassToggleRow(
                title = "Smart Auto-Fallback",
                subtitle = "Exact chain: helium -> 3.8-flash -> hydrogen -> 3.5-flash-lite -> neon -> 3.1-pro-preview",
                checked = settings.smartFallbackEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(smartFallbackEnabled = enabled) }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GeminiModelCatalog.orderedFrom(settings.defaultModelId).take(6).forEachIndexed { idx, spec ->
                    val isActive = spec.id == activeModelId
                    StatusPill(
                        text = "${idx + 1}. ${spec.id}",
                        color = if (isActive) palette.accent else palette.textSecondary
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Build Mode",
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuildMode.entries.forEach { mode ->
                    ModeSelectorCard(
                        mode = mode,
                        selected = buildConfig.mode == mode,
                        onClick = { onUpdateConfig { it.copy(mode = mode) } }
                    )
                }
            }
        }

        AnimatedContent(
            targetState = buildConfig.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mode_sub_options"
        ) { mode ->
            when (mode) {
                BuildMode.PLUGIN -> PluginModeCard(buildConfig, onUpdateConfig)
                BuildMode.MOD -> ModModeCard(buildConfig, onUpdateConfig)
                BuildMode.APP -> AppModeCard(buildConfig, onUpdateConfig)
                BuildMode.SCRIPT -> ScriptModeCard(buildConfig, onUpdateConfig)
                BuildMode.LAUNCHER -> LauncherModeCard(buildConfig, onUpdateConfig)
            }
        }

        GlassCard {
            GlassSectionHeader(
                title = "Project Blueprint",
                subtitle = "Name and feature requirements sent to Gemini",
                icon = Icons.Default.AutoAwesome
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = buildConfig.projectName,
                onValueChange = { value -> onUpdateConfig { it.copy(projectName = value) } },
                label = { Text("Project Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = liquidTextFieldColors(palette)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = buildConfig.prompt,
                onValueChange = { value -> onUpdateConfig { it.copy(prompt = value) } },
                label = { Text("Describe features, commands, UI, or logic...") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier.fillMaxWidth(),
                colors = liquidTextFieldColors(palette)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Quick Ideas",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPromptsFor(buildConfig.mode).forEach { idea ->
                    LiquidSelectableChip(
                        label = idea.first,
                        selected = false,
                        onClick = { onUpdateConfig { it.copy(prompt = idea.second) } }
                    )
                }
            }
        }

        LiquidActionButton(
            text = if (isBuilding) "Building with Gemini..." else "Generate & Build ${buildConfig.mode.label}",
            icon = Icons.Default.PlayArrow,
            enabled = !isBuilding,
            onClick = onBuildClick
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ModeSelectorCard(
    mode: BuildMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(16.dp)
    val icon: ImageVector = when (mode) {
        BuildMode.PLUGIN -> Icons.Default.Extension
        BuildMode.MOD -> Icons.Default.Layers
        BuildMode.APP -> Icons.Default.Smartphone
        BuildMode.SCRIPT -> Icons.Default.Terminal
        BuildMode.LAUNCHER -> Icons.Default.RocketLaunch
    }

    Column(
        modifier = Modifier
            .width(132.dp)
            .clip(shape)
            .background(
                if (selected) palette.accent.copy(alpha = 0.20f) else palette.glassSurface.copy(alpha = 0.72f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.accent else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.accent else palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = mode.badge,
                color = if (selected) palette.accent else palette.textSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = mode.label,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = mode.subtitle,
            color = palette.textSecondary,
            fontSize = 10.sp,
            maxLines = 2
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginModeCard(
    cfg: BuildConfigState,
    onUpdate: ((BuildConfigState) -> BuildConfigState) -> Unit
) {
    GlassCard {
        GlassSectionHeader(
            title = "Plugin Mode Options",
            subtitle = "Platform, MC version up to 26.3, Java & legacy compat",
            icon = Icons.Default.Extension
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Platform",
            selectedValue = cfg.pluginPlatform,
            options = BuildOptions.pluginPlatforms,
            onOptionSelected = { v -> onUpdate { it.copy(pluginPlatform = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Minecraft Version",
            selectedValue = cfg.pluginVersion,
            options = BuildOptions.minecraftVersions,
            onOptionSelected = { v -> onUpdate { it.copy(pluginVersion = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Java Version",
            color = LocalLiquidPalette.current.textSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildOptions.javaVersions.forEach { jv ->
                LiquidSelectableChip(
                    label = jv,
                    selected = cfg.pluginJavaVersion == jv,
                    onClick = { onUpdate { it.copy(pluginJavaVersion = jv) } }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassToggleRow(
            title = "Old Version Support (Legacy / ViaVersion-friendly)",
            subtitle = "Avoids breaking 1.21+ API assumptions and adds softdepend hooks",
            checked = cfg.legacyViaVersionSupport,
            onCheckedChange = { checked -> onUpdate { it.copy(legacyViaVersionSupport = checked) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModModeCard(
    cfg: BuildConfigState,
    onUpdate: ((BuildConfigState) -> BuildConfigState) -> Unit
) {
    GlassCard {
        GlassSectionHeader(
            title = "Mod Mode Options",
            subtitle = "Loader, MC version up to 26.3, and Java target",
            icon = Icons.Default.Layers
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Mod Loader",
            color = LocalLiquidPalette.current.textSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildOptions.modLoaders.forEach { loader ->
                LiquidSelectableChip(
                    label = loader,
                    selected = cfg.modLoader == loader,
                    onClick = { onUpdate { it.copy(modLoader = loader) } }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Minecraft Version",
            selectedValue = cfg.modVersion,
            options = BuildOptions.minecraftVersions,
            onOptionSelected = { v -> onUpdate { it.copy(modVersion = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Java Version",
            color = LocalLiquidPalette.current.textSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildOptions.javaVersions.forEach { jv ->
                LiquidSelectableChip(
                    label = jv,
                    selected = cfg.modJavaVersion == jv,
                    onClick = { onUpdate { it.copy(modJavaVersion = jv) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppModeCard(
    cfg: BuildConfigState,
    onUpdate: ((BuildConfigState) -> BuildConfigState) -> Unit
) {
    GlassCard {
        GlassSectionHeader(
            title = "App Mode Options",
            subtitle = "Choose Android App or Mobile Game target",
            icon = if (cfg.appTarget == "Mobile Game") Icons.Default.SportsEsports else Icons.Default.Smartphone
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildOptions.appTargets.forEach { target ->
                LiquidSelectableChip(
                    label = target,
                    selected = cfg.appTarget == target,
                    onClick = { onUpdate { it.copy(appTarget = target) } }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassToggleRow(
            title = "Liquid Glassmorphic UI",
            subtitle = "Material 3 dark neon gradient surfaces and glowing borders",
            checked = cfg.appIncludeGlassUi,
            onCheckedChange = { checked -> onUpdate { it.copy(appIncludeGlassUi = checked) } }
        )
        GlassToggleRow(
            title = "Offline Crash-Safe Persistence",
            subtitle = "Adds SharedPreferences / file caching with try-catch guards",
            checked = cfg.appIncludeOfflineCache,
            onCheckedChange = { checked -> onUpdate { it.copy(appIncludeOfflineCache = checked) } }
        )
    }
}

@Composable
private fun ScriptModeCard(
    cfg: BuildConfigState,
    onUpdate: ((BuildConfigState) -> BuildConfigState) -> Unit
) {
    GlassCard {
        GlassSectionHeader(
            title = "Script Mode (install.sh)",
            subtitle = "Automated panels, server setup & keepalive tooling",
            icon = Icons.Default.Code
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Script Category",
            selectedValue = cfg.scriptType,
            options = BuildOptions.scriptTypes,
            onOptionSelected = { v -> onUpdate { it.copy(scriptType = v) } }
        )
        Spacer(modifier = Modifier.height(8.dp))
        GlassToggleRow(
            title = "Generate Systemd Service Unit",
            subtitle = "Boot-persistent background process with journald logging",
            checked = cfg.scriptIncludeSystemd,
            onCheckedChange = { checked -> onUpdate { it.copy(scriptIncludeSystemd = checked) } }
        )
        GlassToggleRow(
            title = "Auto-Restart & Keepalive Watchdog",
            subtitle = "Monitors health endpoint and restarts cleanly on crash",
            checked = cfg.scriptIncludeAutoRestart,
            onCheckedChange = { checked -> onUpdate { it.copy(scriptIncludeAutoRestart = checked) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LauncherModeCard(
    cfg: BuildConfigState,
    onUpdate: ((BuildConfigState) -> BuildConfigState) -> Unit
) {
    val palette = LocalLiquidPalette.current
    GlassCard {
        GlassSectionHeader(
            title = "Custom Launcher (My Edition)",
            subtitle = "Build a standalone custom Minecraft edition & runtime",
            icon = Icons.Default.RocketLaunch
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = cfg.launcherEditionName,
            onValueChange = { value -> onUpdate { it.copy(launcherEditionName = value) } },
            label = { Text("Edition / Launcher Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = liquidTextFieldColors(palette)
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Base Engine",
            selectedValue = cfg.launcherEngine,
            options = BuildOptions.launcherEngines,
            onOptionSelected = { v -> onUpdate { it.copy(launcherEngine = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Target Minecraft Version",
            selectedValue = cfg.launcherVersion,
            options = BuildOptions.minecraftVersions,
            onOptionSelected = { v -> onUpdate { it.copy(launcherVersion = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "Auth Mode",
            selectedValue = cfg.launcherAuthMode,
            options = BuildOptions.launcherAuthModes,
            onOptionSelected = { v -> onUpdate { it.copy(launcherAuthMode = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GlassDropdownSelector(
            label = "JVM Flags Preset",
            selectedValue = cfg.launcherJvmPreset,
            options = BuildOptions.launcherJvmPresets,
            onOptionSelected = { v -> onUpdate { it.copy(launcherJvmPreset = v) } }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Java Runtime",
            color = palette.textSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuildOptions.javaVersions.forEach { jv ->
                LiquidSelectableChip(
                    label = jv,
                    selected = cfg.launcherJavaVersion == jv,
                    onClick = { onUpdate { it.copy(launcherJavaVersion = jv) } }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassToggleRow(
            title = "Auto-Updater Channel",
            subtitle = "Delta-sync manifests & mod overrides automatically",
            checked = cfg.launcherAutoUpdater,
            onCheckedChange = { checked -> onUpdate { it.copy(launcherAutoUpdater = checked) } }
        )
        GlassToggleRow(
            title = "Bundle Performance Mod Pack",
            subtitle = "Includes Lithium / Sodium / FerriteCore equivalent profile",
            checked = cfg.launcherBundledMods,
            onCheckedChange = { checked -> onUpdate { it.copy(launcherBundledMods = checked) } }
        )
        GlassToggleRow(
            title = "Custom Branding & Liquid Theme",
            subtitle = "Applies custom splash screen, window icon, and dark glass UI",
            checked = cfg.launcherCustomTheme,
            onCheckedChange = { checked -> onUpdate { it.copy(launcherCustomTheme = checked) } }
        )
    }
}

@Composable
fun liquidTextFieldColors(palette: com.minx.minxforgeproject.ui.theme.LiquidPalette) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = palette.accent,
    unfocusedBorderColor = palette.accent.copy(alpha = 0.28f),
    focusedLabelColor = palette.accent,
    unfocusedLabelColor = palette.textSecondary,
    focusedTextColor = palette.textPrimary,
    unfocusedTextColor = palette.textPrimary,
    cursorColor = palette.accent,
    focusedContainerColor = Color.White.copy(alpha = 0.06f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
)

private fun quickPromptsFor(mode: BuildMode): List<Pair<String, String>> = when (mode) {
    BuildMode.PLUGIN -> listOf(
        "Economy + GUI" to "Create a full economy plugin with Vault hook, /balance, /pay, chest GUI shop, and async SQLite storage.",
        "Anti-Lag Core" to "Build an entity optimizer and chunk limiter plugin with live TPS dashboard and reload command."
    )
    BuildMode.MOD -> listOf(
        "RPG HUD" to "Create a sleek RPG stamina and mana HUD mod with custom keybinds and config screen.",
        "Magic Tools" to "Add elemental crafting tools, particle trails, and custom sound effects with full datagen."
    )
    BuildMode.APP -> listOf(
        "Dashboard App" to "Build a modern Jetpack Compose Material 3 companion dashboard with offline cache and live charts.",
        "Arcade Game" to "Create a smooth 60fps neon arcade dodge game with touch steering, combo scoring, and high scores."
    )
    BuildMode.SCRIPT -> listOf(
        "Web Panel" to "Generate an idempotent install.sh that deploys a lightweight HTTPS server management dashboard with auth.",
        "Auto Keepalive" to "Create a safe keepalive script that checks process health, rotates logs, and auto-restarts on failure."
    )
    BuildMode.LAUNCHER -> listOf(
        "FPS Edition" to "Design a standalone Minecraft launcher featuring custom skin cache, one-click modpack profiles, and memory slider.",
        "Clan Pack" to "Build a branded private-server edition launcher with automatic server ping, whitelist check, and updater."
    )
}

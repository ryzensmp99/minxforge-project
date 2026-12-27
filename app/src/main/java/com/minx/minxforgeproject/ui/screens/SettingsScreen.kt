package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.network.GeminiClient
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.LogoAnimationStyle
import com.minx.minxforgeproject.ui.theme.StudioThemeCatalog
import com.minx.minxforgeproject.ui.theme.StudioThemePreset
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import com.minx.minxforgeproject.ui.theme.UiTransitionSpeed
import com.minx.minxforgeproject.viewmodel.StudioViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: StudioViewModel,
    onReplayLogo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalLiquidPalette.current
    val uiState by viewModel.uiState.collectAsState()
    val settings = uiState.settings

    LaunchedEffect(context) {
        StudioThemeState.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val soundEnabled = StudioSoundEngine.soundEffectsEnabled

    var geminiKeyDraft by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var githubPatDraft by remember(settings.githubPat) { mutableStateOf(settings.githubPat) }
    var githubUserDraft by remember(settings.githubUsername) { mutableStateOf(settings.githubUsername) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }

    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionOk by remember { mutableStateOf<Boolean?>(null) }
    var connectionStatus by remember { mutableStateOf<String?>(null) }

    // Smooth local slider state — NEVER writes SharedPreferences or global state in onValueChange
    var sliderGlow by remember { mutableFloatStateOf(settings.glowIntensity.coerceIn(0.2f, 1.0f)) }
    var isDraggingGlow by remember { mutableStateOf(false) }
    LaunchedEffect(settings.glowIntensity) {
        if (!isDraggingGlow) {
            sliderGlow = settings.glowIntensity.coerceIn(0.2f, 1.0f)
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Studio Settings",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Theme presets, motion, glass SFX & Gemini keys",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = StudioThemeCatalog.findPreset(settings.themePresetId).name,
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // 1. Theme Presets & Color Sync
        SettingsGlassCard(
            title = "Theme Presets",
            subtitle = "Syncs Primary Accent & Liquid Button colors together",
            icon = Icons.Default.Palette
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                StudioThemeCatalog.presets.forEach { preset ->
                    val isSelected = settings.themePresetId.equals(preset.id, ignoreCase = true)
                    ThemePresetTile(
                        preset = preset,
                        selected = isSelected,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            // Immediately sync BOTH Primary Accent Color and Liquid Button Color to match preset
                            viewModel.updateSettings(persist = true) { current ->
                                current.copy(
                                    themePresetId = preset.id,
                                    accentColorHex = preset.accentColor,
                                    liquidButtonColorHex = preset.liquidButtonColor
                                )
                            }
                            viewModel.showBanner("Applied ${preset.name} theme")
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Primary Accent Color",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioThemeCatalog.accentDotOptions.forEach { opt ->
                    val selected = settings.accentColorHex == opt.hex
                    ColorSwatchDot(
                        color = Color(opt.hex),
                        selected = selected,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            viewModel.updateSettings(persist = true) { current ->
                                current.copy(accentColorHex = opt.hex)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Liquid Button Color",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioThemeCatalog.buttonDotOptions.forEach { opt ->
                    val selected = settings.liquidButtonColorHex == opt.hex
                    ColorSwatchDot(
                        color = Color(opt.hex),
                        selected = selected,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            viewModel.updateSettings(persist = true) { current ->
                                current.copy(liquidButtonColorHex = opt.hex)
                            }
                        }
                    )
                }
            }
        }

        // 2. Glow Intensity & Liquid Motion
        SettingsGlassCard(
            title = "Glow & Motion",
            subtitle = "60 FPS GPU-accelerated visuals",
            icon = Icons.Default.BlurOn
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Glow Intensity",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(sliderGlow * 100f).roundToInt()}%",
                    color = palette.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Extra horizontal padding prevents the slider thumb from clipping at 100% or 20%
            Slider(
                value = sliderGlow,
                onValueChange = { raw ->
                    isDraggingGlow = true
                    sliderGlow = raw.coerceIn(0.2f, 1.0f)
                },
                onValueChangeFinished = {
                    isDraggingGlow = false
                    val finalValue = sliderGlow.coerceIn(0.2f, 1.0f)
                    StudioThemeState.saveGlowIntensity(context, finalValue)
                    viewModel.updateSettings(persist = true) { current ->
                        current.copy(glowIntensity = finalValue)
                    }
                    StudioSoundEngine.playClick(context)
                },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.liquidButton,
                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            )

            SettingsToggleRow(
                title = "Animated Liquid Orbs",
                subtitle = "Smooth ambient background orbs",
                checked = animationSettings.animatedLiquidOrbs,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                onCheckedChange = { enabled ->
                    StudioThemeState.setAnimatedLiquidOrbs(context, enabled)
                    StudioSoundEngine.playToggle(context, enabled)
                }
            )

            Text(
                text = "Startup Logo Animation",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogoAnimationStyle.entries.forEach { style ->
                    val selected = animationSettings.logoAnimationStyle == style
                    StudioOptionChip(
                        label = style.label,
                        selected = selected,
                        accentColor = palette.accent,
                        buttonColor = palette.liquidButton,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            StudioThemeState.setLogoAnimationStyle(context, style)
                        }
                    )
                }
            }

            Text(
                text = "UI Transition Speed",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UiTransitionSpeed.entries.forEach { speed ->
                    val selected = animationSettings.uiTransitionSpeed == speed
                    StudioOptionChip(
                        label = speed.label,
                        selected = selected,
                        accentColor = palette.accent,
                        buttonColor = palette.liquidButton,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            StudioThemeState.setUiTransitionSpeed(context, speed)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            SyncedLiquidButton(
                label = "Replay Logo",
                icon = Icons.Default.Replay,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    if (onReplayLogo != null) {
                        onReplayLogo()
                    } else {
                        StudioThemeState.requestSplashReplay()
                    }
                }
            )
        }

        // 3. Glass Sound Effects
        SettingsGlassCard(
            title = "Sound Effects",
            subtitle = "Synthesized glass chime & tap SFX",
            icon = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff
        ) {
            SettingsToggleRow(
                title = "Sound Effects",
                subtitle = "Startup glass chime & button tap feedback",
                checked = soundEnabled,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.setSoundEnabled(context, enabled)
                    if (!enabled) {
                        // Silently disabled
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryGlassButton(
                    label = "Test Chime",
                    icon = Icons.Default.AutoAwesome,
                    accentColor = palette.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { StudioSoundEngine.playStartupChime(context) }
                )
                SecondaryGlassButton(
                    label = "Test Glass Tap",
                    icon = Icons.Default.Animation,
                    accentColor = palette.accent,
                    modifier = Modifier.weight(1f),
                    onClick = { StudioSoundEngine.playClick(context) }
                )
            }
        }

        // 4. Gemini API & Fallback Chain
        SettingsGlassCard(
            title = "Gemini 4 Engine & Fallback",
            subtitle = "Encrypted local key storage",
            icon = Icons.Default.Key
        ) {
            OutlinedTextField(
                value = geminiKeyDraft,
                onValueChange = { geminiKeyDraft = it },
                label = { Text("Gemini API Key") },
                singleLine = true,
                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        if (geminiKeyDraft.isNotEmpty()) {
                            IconButton(onClick = {
                                StudioSoundEngine.playClick(context)
                                geminiKeyDraft = ""
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                        IconButton(onClick = {
                            StudioSoundEngine.playClick(context)
                            showGeminiKey = !showGeminiKey
                        }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                colors = settingsTextFieldColors(palette.accent, palette.textPrimary, palette.textSecondary),
                modifier = Modifier.fillMaxWidth()
            )

            SettingsToggleRow(
                title = "Smart Auto-Fallback",
                subtitle = "Automatically hops down Gemini priority chain",
                checked = settings.smartFallbackEnabled,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.playToggle(context, enabled)
                    viewModel.updateSettings(persist = true) { current ->
                        current.copy(smartFallbackEnabled = enabled)
                    }
                }
            )

            Text(
                text = "Default Model & Fallback Order",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GeminiModelCatalog.priorityList.forEach { spec ->
                    val selected = settings.defaultModelId == spec.id
                    StudioOptionChip(
                        label = "#${spec.priority} ${spec.displayName}",
                        selected = selected,
                        accentColor = palette.accent,
                        buttonColor = palette.liquidButton,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            viewModel.updateSettings(persist = true) { current ->
                                current.copy(defaultModelId = spec.id)
                            }
                        }
                    )
                }
            }

            if (connectionStatus != null) {
                val ok = connectionOk == true
                val statusColor = if (ok) palette.success else palette.error
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = connectionStatus.orEmpty(),
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            SecondaryGlassButton(
                label = if (isTestingConnection) "Testing Connection..." else "Test Gemini Connection",
                icon = Icons.Default.WifiTethering,
                accentColor = palette.accent,
                isLoading = isTestingConnection,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (isTestingConnection) return@SecondaryGlassButton
                    StudioSoundEngine.playClick(context)
                    isTestingConnection = true
                    connectionStatus = null
                    connectionOk = null
                    scope.launch {
                        val result = GeminiClient.testConnection(
                            apiKey = geminiKeyDraft.trim(),
                            preferredModelId = settings.defaultModelId,
                            smartFallback = settings.smartFallbackEnabled,
                            onLog = { _, _ -> }
                        )
                        isTestingConnection = false
                        connectionOk = result.success
                        connectionStatus = result.message
                        viewModel.showBanner(result.message)
                    }
                }
            )
        }

        // 5. GitHub Integration
        SettingsGlassCard(
            title = "GitHub Integration",
            subtitle = "Push generated projects directly to repositories",
            icon = Icons.Default.Lock
        ) {
            OutlinedTextField(
                value = githubPatDraft,
                onValueChange = { githubPatDraft = it },
                label = { Text("GitHub Personal Access Token") },
                singleLine = true,
                visualTransformation = if (showGithubPat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = {
                        StudioSoundEngine.playClick(context)
                        showGithubPat = !showGithubPat
                    }) {
                        Icon(
                            imageVector = if (showGithubPat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle visibility",
                            tint = palette.textSecondary
                        )
                    }
                },
                colors = settingsTextFieldColors(palette.accent, palette.textPrimary, palette.textSecondary),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = githubUserDraft,
                onValueChange = { githubUserDraft = it },
                label = { Text("GitHub Username (Optional)") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Default.Person, contentDescription = null, tint = palette.textSecondary)
                },
                colors = settingsTextFieldColors(palette.accent, palette.textPrimary, palette.textSecondary),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 6. Save & Reset Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SyncedLiquidButton(
                label = "Save Settings",
                icon = Icons.Default.Save,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                modifier = Modifier.weight(1f),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    val glowClamped = sliderGlow.coerceIn(0.2f, 1.0f)
                    StudioThemeState.saveGlowIntensity(context, glowClamped)
                    viewModel.updateSettings(persist = true) { current ->
                        current.copy(
                            geminiApiKey = geminiKeyDraft.trim(),
                            githubPat = githubPatDraft.trim(),
                            githubUsername = githubUserDraft.trim(),
                            glowIntensity = glowClamped
                        )
                    }
                    viewModel.showBanner("Settings saved securely")
                }
            )
            SecondaryGlassButton(
                label = "Reset",
                icon = Icons.Default.Restore,
                accentColor = palette.error,
                modifier = Modifier.weight(0.58f),
                onClick = {
                    StudioSoundEngine.playClick(context)
                    val defPreset = StudioThemeCatalog.defaultPreset()
                    StudioThemeState.resetDefaults(context)
                    StudioSoundEngine.setSoundEnabled(context, true)
                    sliderGlow = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                    geminiKeyDraft = ""
                    githubPatDraft = ""
                    githubUserDraft = ""
                    connectionOk = null
                    connectionStatus = null
                    viewModel.updateSettings(persist = true) {
                        it.copy(
                            geminiApiKey = "",
                            githubPat = "",
                            githubUsername = "",
                            smartFallbackEnabled = true,
                            defaultModelId = GeminiModelCatalog.DEFAULT_MODEL_ID,
                            themePresetId = defPreset.id,
                            accentColorHex = defPreset.accentColor,
                            liquidButtonColorHex = defPreset.liquidButtonColor,
                            glowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                        )
                    }
                    viewModel.showBanner("Reset to Obsidian Cyan defaults")
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SettingsGlassCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.glassSurface)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.11f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent.copy(alpha = 0.15f))
                    .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp
                )
            }
        }
        content()
    }
}

@Composable
private fun ThemePresetTile(
    preset: StudioThemePreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val accent = Color(preset.accentColor)
    val button = Color(preset.liquidButtonColor)
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(220),
        label = "preset_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
        animationSpec = tween(220),
        label = "preset_bg"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent, button)))
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.name,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                color = palette.textSecondary,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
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
                tint = if ((0.299f * color.red + 0.587f * color.green + 0.114f * color.blue) > 0.6f) {
                    Color(0xFF050B14)
                } else {
                    Color.White
                },
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    buttonColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = buttonColor,
                checkedBorderColor = accentColor.copy(alpha = 0.55f),
                uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.20f)
            )
        )
    }
}

@Composable
private fun StudioOptionChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    buttonColor: Color,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) buttonColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(200),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(200),
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.75f),
        animationSpec = tween(200),
        label = "chip_text"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun SyncedLiquidButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    buttonColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val contentColor = if ((0.299f * accentColor.red + 0.587f * accentColor.green + 0.114f * accentColor.blue) > 0.78f &&
        (0.299f * buttonColor.red + 0.587f * buttonColor.green + 0.114f * buttonColor.blue) > 0.78f
    ) {
        Color(0xFF050B14)
    } else {
        Color.White
    }

    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(listOf(buttonColor, accentColor.copy(alpha = 0.90f)))
            )
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SecondaryGlassButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.12f))
            .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = accentColor,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            color = accentColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun settingsTextFieldColors(
    accent: Color,
    textPrimary: Color,
    textSecondary: Color
) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
    focusedTextColor = textPrimary,
    unfocusedTextColor = textPrimary,
    focusedLabelColor = accent,
    unfocusedLabelColor = textSecondary,
    cursorColor = accent,
    focusedContainerColor = Color.White.copy(alpha = 0.05f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.03f)
)

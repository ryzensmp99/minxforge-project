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
import androidx.compose.material.icons.filled.Clear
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: StudioViewModel,
    onReplaySplash: (() -> Unit)? = null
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

    var apiKeyInput by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var githubPatInput by remember(settings.githubPat) { mutableStateOf(settings.githubPat) }
    var githubUserInput by remember(settings.githubUsername) { mutableStateOf(settings.githubUsername) }
    var showApiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }

    // Zero-lag 60 FPS slider state: mutate ONLY local state while dragging, commit onValueChangeFinished
    var localGlowIntensity by remember(StudioThemeState.glowIntensity) {
        mutableFloatStateOf(StudioThemeState.glowIntensity)
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Studio Settings",
                color = palette.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Neural engine configuration, liquid glass appearance & audio",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }

        // --- SECTION 1: THEME PRESETS ---
        SettingsSectionCard(
            title = "Liquid Theme Presets",
            subtitle = "Select a preset to auto-sync background, accent, and buttons",
            icon = Icons.Default.Palette
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioThemeCatalog.presets.forEach { preset ->
                    val isSelected = StudioThemeState.selectedPresetId == preset.id
                    val presetAccent = Color(preset.accentColor)
                    val presetButton = Color(preset.liquidButtonColor)

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                StudioSoundEngine.playClick(context)
                                // Immediately sync Preset, Primary Accent, and Liquid Button Color
                                StudioThemeState.applyPreset(preset, context)
                                viewModel.updateSettings(persist = true) { cur ->
                                    cur.copy(
                                        themePresetId = preset.id,
                                        accentColorHex = preset.accentColor,
                                        liquidButtonColorHex = preset.liquidButtonColor
                                    )
                                }
                            },
                        color = if (isSelected) palette.glassElevated else palette.glassSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) presetAccent else palette.glassElevated
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Dual-color indicator (accent + button)
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(presetAccent)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(presetButton)
                                )
                            }
                            Text(
                                text = preset.name,
                                color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = presetAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 2: GLOW INTENSITY & ANIMATION ---
        SettingsSectionCard(
            title = "Liquid Glow & Performance",
            subtitle = "Fluid background orbs, logo transitions and glass diffusion",
            icon = Icons.Default.BlurOn
        ) {
            // Glow Intensity Slider (Zero lag: local state during drag, commit on finished)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Glow Intensity",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${(localGlowIntensity * 100).toInt()}%",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Horizontal padding prevents thumb clipping at 100%
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                    Slider(
                        value = localGlowIntensity,
                        onValueChange = { newVal ->
                            localGlowIntensity = newVal
                        },
                        onValueChangeFinished = {
                            StudioThemeState.setGlowIntensity(context, localGlowIntensity)
                            viewModel.updateSettings(persist = true) { cur ->
                                cur.copy(glowIntensity = localGlowIntensity)
                            }
                        },
                        valueRange = 0.20f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.glassElevated
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Liquid Orbs Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Animated Liquid Orbs",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Smooth ambient particle drift in background",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = StudioThemeState.animationSettings.animatedLiquidOrbs,
                    onCheckedChange = { checked ->
                        StudioSoundEngine.playToggle(context, checked)
                        StudioThemeState.setAnimatedLiquidOrbs(context, checked)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.glassElevated
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Logo Animation Style
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Logo Animation Style",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LogoAnimationStyle.entries.forEach { style ->
                        val isSelected = StudioThemeState.animationSettings.logoAnimationStyle == style
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    StudioSoundEngine.playClick(context)
                                    StudioThemeState.setLogoAnimationStyle(context, style)
                                },
                            color = if (isSelected) palette.glassElevated else palette.glassSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) palette.accent else palette.glassElevated
                            )
                        ) {
                            Text(
                                text = style.label,
                                color = if (isSelected) palette.accent else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Replay Logo Splash Screen Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        StudioSoundEngine.playClick(context)
                        onReplaySplash?.invoke()
                    },
                color = palette.liquidButton.copy(alpha = 0.22f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.liquidButton.copy(alpha = 0.60f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Replay Logo",
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Replay Startup Logo & Chime",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // --- SECTION 3: AUDIO & GLASS SFX ---
        SettingsSectionCard(
            title = "Studio Glass Audio",
            subtitle = "Synthesized PCM harmonic chime and tactile glass click SFX",
            icon = if (StudioSoundEngine.soundEffectsEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Glass Sound Effects",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Harmonic startup chime & glass ping taps",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = StudioSoundEngine.soundEffectsEnabled,
                    onCheckedChange = { checked ->
                        StudioSoundEngine.setSoundEnabled(context, checked)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.glassElevated
                    )
                )
            }
        }

        // --- SECTION 4: GEMINI NEURAL ENGINE ---
        SettingsSectionCard(
            title = "Gemini Neural Engine",
            subtitle = "Primary model, fallback hierarchy & API credentials",
            icon = Icons.Default.AutoAwesome
        ) {
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Gemini API Key", color = palette.textSecondary, fontSize = 12.sp) },
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = {
                        StudioSoundEngine.playClick(context)
                        showApiKey = !showApiKey
                    }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle API Key Visibility",
                            tint = palette.textSecondary
                        )
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassElevated,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Smart Fallback Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Model Fallback",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Auto-route: helium -> 3.8-flash -> hydrogen -> 3.5-flash-lite -> neon -> 3.1-pro-preview",
                        color = palette.textSecondary,
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = settings.smartFallbackEnabled,
                    onCheckedChange = { checked ->
                        StudioSoundEngine.playToggle(context, checked)
                        viewModel.updateSettings(persist = true) { it.copy(smartFallbackEnabled = checked) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.glassElevated
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Test Connection Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isTestingConnection) {
                        StudioSoundEngine.playClick(context)
                        isTestingConnection = true
                        scope.launch {
                            val res = GeminiClient.testConnection(
                                apiKey = apiKeyInput,
                                preferredModelId = settings.defaultModelId,
                                smartFallback = settings.smartFallbackEnabled,
                                onLog = { _, _ -> }
                            )
                            isTestingConnection = false
                            viewModel.showBanner(res.message)
                        }
                    },
                color = palette.glassElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isTestingConnection) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = "Test Connection",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTestingConnection) "Pinging Gemini..." else "Test Gemini Connection",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // --- SECTION 5: GITHUB INTEGRATION ---
        SettingsSectionCard(
            title = "GitHub Cloud Vault",
            subtitle = "Push built projects directly to remote GitHub repositories",
            icon = Icons.Default.Lock
        ) {
            OutlinedTextField(
                value = githubPatInput,
                onValueChange = { githubPatInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("GitHub Personal Access Token (repo scope)", color = palette.textSecondary, fontSize = 12.sp) },
                visualTransformation = if (showGithubPat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = {
                        StudioSoundEngine.playClick(context)
                        showGithubPat = !showGithubPat
                    }) {
                        Icon(
                            imageVector = if (showGithubPat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle GitHub PAT Visibility",
                            tint = palette.textSecondary
                        )
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassElevated,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = githubUserInput,
                onValueChange = { githubUserInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("GitHub Username (optional)", color = palette.textSecondary, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassElevated,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
        }

        // Save & Reset Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Save Settings
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        StudioSoundEngine.playClick(context)
                        viewModel.updateSettings(persist = true) { cur ->
                            cur.copy(
                                geminiApiKey = apiKeyInput.trim(),
                                githubPat = githubPatInput.trim(),
                                githubUsername = githubUserInput.trim()
                            )
                        }
                        viewModel.showBanner("Settings saved successfully!")
                    },
                color = palette.liquidButton,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Settings",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Reset to Defaults
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        StudioSoundEngine.playClick(context)
                        val def = StudioThemeCatalog.defaultPreset()
                        StudioThemeState.applyPreset(def, context)
                        StudioThemeState.setGlowIntensity(context, StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
                        localGlowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                        viewModel.resetSettings()
                        apiKeyInput = ""
                        githubPatInput = ""
                        githubUserInput = ""
                        viewModel.showBanner("Reset to studio defaults.")
                    },
                color = palette.glassElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.glassElevated)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = "Reset",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = palette.glassSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.glassElevated)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

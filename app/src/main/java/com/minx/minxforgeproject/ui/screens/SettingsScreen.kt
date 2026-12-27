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

private fun contrastOn(color: Color): Color {
    val luminance = (0.299f * color.red) + (0.587f * color.green) + (0.114f * color.blue)
    return if (luminance > 0.58f) Color(0xFF050B14) else Color.White
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: StudioViewModel,
    onGlowPreviewChange: ((Float) -> Unit)? = null,
    onReplaySplash: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val uiState by viewModel.uiState.collectAsState()
    val settings = uiState.settings
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(context) {
        StudioThemeState.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val soundEnabled = StudioSoundEngine.soundEffectsEnabled

    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }
    var isPinging by remember { mutableStateOf(false) }
    var pingResultText by remember { mutableStateOf<String?>(null) }
    var pingSuccess by remember { mutableStateOf<Boolean?>(null) }

    // Local state for zero-lag Glow Intensity slider dragging:
    // DO NOT write to SharedPreferences or global theme state inside onValueChange.
    var localGlow by remember { mutableFloatStateOf(settings.glowIntensity.coerceIn(0.2f, 1.0f)) }
    var isDraggingGlow by remember { mutableStateOf(false) }

    LaunchedEffect(settings.glowIntensity) {
        if (!isDraggingGlow) {
            localGlow = settings.glowIntensity.coerceIn(0.2f, 1.0f)
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.textSecondary.copy(alpha = 0.28f),
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedContainerColor = Color(0x52050A18),
        unfocusedContainerColor = Color(0x3D050A18),
        cursorColor = palette.accent,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.textSecondary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Studio Settings",
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Models, credentials, glass themes, sound & performance",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }

        // 1. Theme Presets Card
        SettingsGlassCard(
            title = "Theme Presets",
            subtitle = "Syncs backdrop, primary accent & liquid buttons together",
            icon = Icons.Filled.Palette
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioThemeCatalog.presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            ThemePresetTile(
                                preset = preset,
                                selected = settings.themePresetId.equals(preset.id, ignoreCase = true),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    StudioSoundEngine.playClick(context)
                                    viewModel.updateSettings(persist = true) { current ->
                                        current.copy(
                                            themePresetId = preset.id,
                                            accentColorHex = preset.accentColor,
                                            liquidButtonColorHex = preset.liquidButtonColor
                                        )
                                    }
                                }
                            )
                        }
                        if (rowPresets.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Primary Accent Color",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioThemeCatalog.accentOptions.forEach { option ->
                        ColorDotSwatch(
                            color = Color(option.hex),
                            selected = settings.accentColorHex == option.hex,
                            onClick = {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { it.copy(accentColorHex = option.hex) }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Liquid Button Color",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioThemeCatalog.liquidButtonOptions.forEach { option ->
                        ColorDotSwatch(
                            color = Color(option.hex),
                            selected = settings.liquidButtonColorHex == option.hex,
                            onClick = {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { it.copy(liquidButtonColorHex = option.hex) }
                            }
                        )
                    }
                }
            }
        }

        // 2. Glow Intensity, Motion & Glass Sound Card
        SettingsGlassCard(
            title = "Liquid Effects & Sound",
            subtitle = "60 FPS GPU-layer glow, logo animation & synthesized audio",
            icon = Icons.Filled.BlurOn
        ) {
            // Glow Intensity Slider with local state & horizontal padding to prevent thumb clipping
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
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = "${(localGlow * 100f).toInt()}%",
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Slider(
                    value = localGlow,
                    onValueChange = { raw ->
                        isDraggingGlow = true
                        val clamped = raw.coerceIn(0.2f, 1.0f)
                        localGlow = clamped
                        // Only drive the GPU-layer alpha lambda preview (no SharedPreferences or global recomposition)
                        onGlowPreviewChange?.invoke(clamped)
                    },
                    onValueChangeFinished = {
                        isDraggingGlow = false
                        val finalGlow = localGlow.coerceIn(0.2f, 1.0f)
                        StudioThemeState.setGlowIntensity(context, finalGlow)
                        viewModel.updateSettings(persist = true) { it.copy(glowIntensity = finalGlow) }
                        onGlowPreviewChange?.invoke(finalGlow)
                    },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.textSecondary.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Animated Liquid Orbs Toggle
            SettingsSwitchRow(
                icon = Icons.Filled.Animation,
                title = "Animated Liquid Orbs",
                subtitle = "Smooth drifting background gradients",
                checked = animationSettings.animatedLiquidOrbs,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.playToggle(context, enabled)
                    StudioThemeState.setAnimatedLiquidOrbs(context, enabled)
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Sound Effects Toggle
            SettingsSwitchRow(
                icon = if (soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                title = "Sound Effects",
                subtitle = "Glass tap SFX & startup harmonic chime",
                checked = soundEnabled,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.setSoundEnabled(context, enabled)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Logo Animation Style
            Text(
                text = "Startup Logo Style",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogoAnimationStyle.entries.forEach { style ->
                    val selected = animationSettings.logoAnimationStyle == style
                    SelectablePill(
                        label = style.label,
                        selected = selected,
                        accent = palette.accent,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            StudioThemeState.setLogoAnimationStyle(context, style)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // UI Transition Speed
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "UI Transition Speed",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UiTransitionSpeed.entries.forEach { speed ->
                    val selected = animationSettings.uiTransitionSpeed == speed
                    SelectablePill(
                        label = speed.label,
                        selected = selected,
                        accent = palette.accent,
                        onClick = {
                            StudioSoundEngine.playClick(context)
                            StudioThemeState.setUiTransitionSpeed(context, speed)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Replay Logo button synced with active preset Liquid Button Color & Accent
            LiquidSettingsButton(
                label = "Replay Logo",
                icon = Icons.Filled.Replay,
                buttonColor = palette.liquidButton,
                accentColor = palette.accent,
                onClick = {
                    StudioSoundEngine.playClick(context)
                    if (onReplaySplash != null) {
                        onReplaySplash()
                    } else {
                        StudioThemeState.requestSplashReplay()
                    }
                }
            )
        }

        // 3. Gemini Model & Smart Fallback Card
        SettingsGlassCard(
            title = "Gemini 4 Engine & Fallback",
            subtitle = "Automatic failover order across priority tiers",
            icon = Icons.Filled.AutoAwesome
        ) {
            SettingsSwitchRow(
                icon = Icons.Filled.AutoAwesome,
                title = "Smart Fallback Chain",
                subtitle = "Auto-retry next model on rate limits or timeouts",
                checked = settings.smartFallbackEnabled,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.playToggle(context, enabled)
                    viewModel.updateSettings(persist = true) { it.copy(smartFallbackEnabled = enabled) }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Default Model (Priority Order)",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GeminiModelCatalog.priorityList.forEach { spec ->
                    val selected = settings.defaultModelId == spec.id
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.16f),
                        animationSpec = tween(220),
                        label = "model_border_${spec.id}"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.13f) else Color(0x36050A18))
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { it.copy(defaultModelId = spec.id) }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${spec.priority}",
                                color = if (selected) contrastOn(palette.accent) else palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = spec.displayName,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = spec.tag,
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = spec.description,
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. API Keys & GitHub Credentials Card
        SettingsGlassCard(
            title = "API Keys & GitHub Sync",
            subtitle = "Encrypted locally using Android Keystore",
            icon = Icons.Filled.Key
        ) {
            OutlinedTextField(
                value = settings.geminiApiKey,
                onValueChange = { key ->
                    viewModel.updateSettings(persist = false) { it.copy(geminiApiKey = key) }
                },
                label = { Text("Gemini API Key") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = palette.accent) },
                trailingIcon = {
                    Row {
                        if (settings.geminiApiKey.isNotEmpty()) {
                            IconButton(onClick = {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { it.copy(geminiApiKey = "") }
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                        IconButton(onClick = {
                            StudioSoundEngine.playClick(context)
                            showGeminiKey = !showGeminiKey
                        }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = settings.githubPat,
                onValueChange = { pat ->
                    viewModel.updateSettings(persist = false) { it.copy(githubPat = pat) }
                },
                label = { Text("GitHub Personal Access Token") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.accent) },
                trailingIcon = {
                    Row {
                        if (settings.githubPat.isNotEmpty()) {
                            IconButton(onClick = {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { it.copy(githubPat = "") }
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                        IconButton(onClick = {
                            StudioSoundEngine.playClick(context)
                            showGithubPat = !showGithubPat
                        }) {
                            Icon(
                                imageVector = if (showGithubPat) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                visualTransformation = if (showGithubPat) VisualTransformation.None else PasswordVisualTransformation(),
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = settings.githubUsername,
                onValueChange = { user ->
                    viewModel.updateSettings(persist = false) { it.copy(githubUsername = user) }
                },
                label = { Text("GitHub Username (optional)") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = palette.accent) },
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Test Connection Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidSettingsButton(
                    label = if (isPinging) "Testing\u2026" else "Test Gemini",
                    icon = Icons.Filled.WifiTethering,
                    buttonColor = palette.liquidButton,
                    accentColor = palette.accent,
                    enabled = !isPinging,
                    isLoading = isPinging,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        if (settings.geminiApiKey.isBlank()) {
                            pingSuccess = false
                            pingResultText = "Enter a Gemini API key first."
                            return@LiquidSettingsButton
                        }
                        isPinging = true
                        pingResultText = null
                        pingSuccess = null
                        scope.launch {
                            val result = GeminiClient.testConnection(
                                apiKey = settings.geminiApiKey,
                                preferredModelId = settings.defaultModelId,
                                smartFallback = settings.smartFallbackEnabled,
                                onLog = { _, _ -> }
                            )
                            isPinging = false
                            pingSuccess = result.success
                            pingResultText = result.message
                        }
                    }
                )

                LiquidSettingsButton(
                    label = "Save Keys",
                    icon = Icons.Filled.Save,
                    buttonColor = palette.accent.copy(alpha = 0.22f),
                    accentColor = palette.accent,
                    outlinedStyle = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        StudioSoundEngine.playClick(context)
                        viewModel.updateSettings(persist = true) { it }
                        viewModel.showBanner("Settings saved securely.")
                    }
                )
            }

            if (pingResultText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val ok = pingSuccess == true
                val statusColor = if (ok) palette.success else palette.error
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(1.dp, statusColor.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = pingResultText.orEmpty(),
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 5. Reset Theme Defaults Button
        LiquidSettingsButton(
            label = "Reset Theme & Effect Defaults",
            icon = Icons.Filled.Restore,
            buttonColor = palette.textSecondary.copy(alpha = 0.14f),
            accentColor = palette.accent,
            outlinedStyle = true,
            onClick = {
                StudioSoundEngine.playClick(context)
                val def = StudioThemeCatalog.defaultPreset()
                StudioThemeState.resetToDefaults(context)
                localGlow = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                onGlowPreviewChange?.invoke(StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
                viewModel.updateSettings(persist = true) { current ->
                    current.copy(
                        themePresetId = def.id,
                        accentColorHex = def.accentColor,
                        liquidButtonColorHex = def.liquidButtonColor,
                        glowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                    )
                }
                viewModel.showBanner("Theme reset to Obsidian Cyan defaults.")
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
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
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f),
                        palette.liquidButton.copy(alpha = 0.20f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent.copy(alpha = 0.14f))
                    .border(1.dp, palette.accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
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
        Spacer(modifier = Modifier.height(2.dp))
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
    val accentColor = Color(preset.accentColor)
    val buttonColor = Color(preset.liquidButtonColor)
    val bgTop = Color(preset.bgTop)
    val bgMid = Color(preset.bgMid)
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(220),
        label = "preset_border_${preset.id}"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(bgTop, bgMid)))
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(buttonColor)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Active",
                        tint = contrastOn(accentColor),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Text(
            text = preset.name,
            color = Color(0xFFF2F6FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = preset.subtitle,
            color = Color(0xFF9FB0CE),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ColorDotSwatch(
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
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = contrastOn(color),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x36050A18))
            .border(1.dp, palette.textSecondary.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) palette.accent else palette.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = contrastOn(palette.accent),
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = Color(0x550B142A),
                uncheckedBorderColor = palette.textSecondary.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else Color(0x36050A18),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else palette.textSecondary.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) accent else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun LiquidSettingsButton(
    label: String,
    icon: ImageVector,
    buttonColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    outlinedStyle: Boolean = false
) {
    val palette = LocalLiquidPalette.current
    val contentColor = if (outlinedStyle) {
        palette.textPrimary
    } else {
        contrastOn(buttonColor)
    }
    val bgBrush = if (outlinedStyle) {
        Brush.horizontalGradient(listOf(buttonColor, buttonColor))
    } else {
        Brush.horizontalGradient(listOf(buttonColor, accentColor.copy(alpha = 0.92f)))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) bgBrush else Brush.horizontalGradient(listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f))))
            .border(
                width = 1.dp,
                color = if (outlinedStyle) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

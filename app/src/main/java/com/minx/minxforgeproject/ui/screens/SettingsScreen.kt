package com.minx.minxforgeproject.ui.screens

import android.content.Context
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.network.GeminiClient
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.LogoAnimationStyle
import com.minx.minxforgeproject.ui.theme.StudioAnimationSettings
import com.minx.minxforgeproject.ui.theme.StudioThemeCatalog
import com.minx.minxforgeproject.ui.theme.StudioThemePreset
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import com.minx.minxforgeproject.ui.theme.UiTransitionSpeed
import com.minx.minxforgeproject.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

private val LiveColorChoices: List<Pair<String, Long>> = listOf(
    "Cyan" to 0xFF00E5FFL,
    "Indigo" to 0xFF6366F1L,
    "Violet" to 0xFFA855F7L,
    "Emerald" to 0xFF10B981L,
    "Rose" to 0xFFF43F5EL,
    "Amber" to 0xFFF59E0BL,
    "Sky" to 0xFF38BDF8L,
    "Pink" to 0xFFEC4899L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: StudioViewModel,
    onReplayLogo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val uiState by viewModel.uiState.collectAsState()
    val settings = uiState.settings
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    remember(context) {
        try {
            StudioThemeState.ensureLoaded(context)
            StudioSoundEngine.ensureLoaded(context)
        } catch (_: Throwable) {
        }
        true
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val soundEnabled = StudioSoundEngine.soundEffectsEnabled
    val transitionMs = animationSettings.uiTransitionSpeed.durationMillis

    var geminiKeyInput by remember { mutableStateOf(settings.geminiApiKey) }
    var githubPatInput by remember { mutableStateOf(settings.githubPat) }
    var githubUserInput by remember { mutableStateOf(settings.githubUsername) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }
    var isTestingKey by remember { mutableStateOf(false) }
    var testStatusText by remember { mutableStateOf<String?>(null) }
    var testSucceeded by remember { mutableStateOf<Boolean?>(null) }
    var showSplashReplay by remember { mutableStateOf(false) }
    var replayKey by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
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
                        text = "Studio Settings",
                        color = palette.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Audio, motion, liquid themes & encrypted keys",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "AES-GCM",
                            color = palette.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SettingsCard(
                icon = if (soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                title = "Audio & Feedback",
                subtitle = "Synthesized chimes and liquid click cues"
            ) {
                SettingsToggleRow(
                    title = "Sound Effects",
                    subtitle = if (soundEnabled) "Enabled (default ON)" else "Muted",
                    checked = soundEnabled,
                    onCheckedChange = { enabled ->
                        try {
                            StudioSoundEngine.setSoundEnabled(context, enabled)
                        } catch (_: Throwable) {
                        }
                    }
                )
            }

            SettingsCard(
                icon = Icons.Filled.Animation,
                title = "Startup & Motion",
                subtitle = "Logo intro style, replay preview & UI speed"
            ) {
                Text(
                    text = "Startup / Logo Animation",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LogoAnimationStyle.entries.forEach { style ->
                        SettingsChip(
                            label = style.label,
                            selected = animationSettings.logoAnimationStyle == style,
                            durationMs = transitionMs,
                            onClick = {
                                try {
                                    StudioSoundEngine.playClick(context)
                                    ThemeBridge.setLogoAnimationStyle(context, style)
                                } catch (_: Throwable) {
                                }
                            }
                        )
                    }
                }
                Text(
                    text = animationSettings.logoAnimationStyle.description,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )

                SettingsActionButton(
                    label = "Replay Logo",
                    icon = Icons.Filled.Replay,
                    containerColor = palette.liquidButton,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        try {
                            StudioSoundEngine.playStartupChime(context)
                            replayKey += 1
                            showSplashReplay = true
                            onReplayLogo?.invoke()
                        } catch (_: Throwable) {
                        }
                    }
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "UI Transition Speed",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UiTransitionSpeed.entries.forEach { speed ->
                        SettingsChip(
                            label = speed.label,
                            selected = animationSettings.uiTransitionSpeed == speed,
                            durationMs = transitionMs,
                            onClick = {
                                try {
                                    StudioSoundEngine.playClick(context)
                                    ThemeBridge.setUiTransitionSpeed(context, speed)
                                } catch (_: Throwable) {
                                }
                            }
                        )
                    }
                }
                Text(
                    text = animationSettings.uiTransitionSpeed.description,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )

                SettingsToggleRow(
                    title = "Animated Liquid Orbs",
                    subtitle = if (animationSettings.animatedLiquidOrbs) "Floating ambient glow" else "Static low-power backdrop",
                    checked = animationSettings.animatedLiquidOrbs,
                    icon = Icons.Filled.BlurOn,
                    onCheckedChange = { enabled ->
                        try {
                            StudioSoundEngine.playToggle(context, enabled)
                            ThemeBridge.setAnimatedLiquidOrbs(context, enabled)
                        } catch (_: Throwable) {
                        }
                    }
                )
            }

            SettingsCard(
                icon = Icons.Filled.Palette,
                title = "Theme Presets & Live Colors",
                subtitle = "6 liquid glass themes with instant tuning"
            ) {
                StudioThemeCatalog.presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            PresetCard(
                                preset = preset,
                                selected = settings.themePresetId == preset.id,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    try {
                                        StudioSoundEngine.playClick(context)
                                        viewModel.updateSettings(persist = true) { cur ->
                                            cur.copy(
                                                themePresetId = preset.id,
                                                accentColorHex = preset.accentColor,
                                                liquidButtonColorHex = preset.liquidButtonColor
                                            )
                                        }
                                    } catch (_: Throwable) {
                                    }
                                }
                            )
                        }
                        if (rowPresets.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                ColorDotRow(
                    title = "Accent Color",
                    selectedHex = settings.accentColorHex,
                    onSelect = { hex ->
                        try {
                            StudioSoundEngine.playClick(context)
                            viewModel.updateSettings(persist = true) { cur ->
                                cur.copy(accentColorHex = hex)
                            }
                        } catch (_: Throwable) {
                        }
                    }
                )
                ColorDotRow(
                    title = "Liquid Button Color",
                    selectedHex = settings.liquidButtonColorHex,
                    onSelect = { hex ->
                        try {
                            StudioSoundEngine.playClick(context)
                            viewModel.updateSettings(persist = true) { cur ->
                                cur.copy(liquidButtonColorHex = hex)
                            }
                        } catch (_: Throwable) {
                        }
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Glow Intensity",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(settings.glowIntensity * 100).toInt()}%",
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = settings.glowIntensity.coerceIn(0.2f, 1.0f),
                        onValueChange = { value ->
                            try {
                                viewModel.updateSettings(persist = false) { cur ->
                                    cur.copy(glowIntensity = value.coerceIn(0.2f, 1.0f))
                                }
                            } catch (_: Throwable) {
                            }
                        },
                        onValueChangeFinished = {
                            try {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { cur -> cur }
                            } catch (_: Throwable) {
                            }
                        },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f)
                        )
                    )
                }
            }

            SettingsCard(
                icon = Icons.Filled.Key,
                title = "Encrypted API Keys & Models",
                subtitle = "Stored with Android Keystore AES-GCM"
            ) {
                SecretField(
                    value = geminiKeyInput,
                    label = "Gemini API Key",
                    placeholder = "AIza...",
                    leadingIcon = Icons.Filled.Key,
                    visible = showGeminiKey,
                    onValueChange = { geminiKeyInput = it },
                    onToggleVisibility = {
                        try { StudioSoundEngine.playClick(context) } catch (_: Throwable) {}
                        showGeminiKey = !showGeminiKey
                    },
                    onClear = {
                        try { StudioSoundEngine.playClick(context) } catch (_: Throwable) {}
                        geminiKeyInput = ""
                    }
                )

                SecretField(
                    value = githubPatInput,
                    label = "GitHub PAT (repo scope)",
                    placeholder = "ghp_...",
                    leadingIcon = Icons.Filled.Lock,
                    visible = showGithubPat,
                    onValueChange = { githubPatInput = it },
                    onToggleVisibility = {
                        try { StudioSoundEngine.playClick(context) } catch (_: Throwable) {}
                        showGithubPat = !showGithubPat
                    },
                    onClear = {
                        try { StudioSoundEngine.playClick(context) } catch (_: Throwable) {}
                        githubPatInput = ""
                    }
                )

                OutlinedTextField(
                    value = githubUserInput,
                    onValueChange = { githubUserInput = it },
                    label = { Text("GitHub Username (optional)", fontSize = 12.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.textSecondary.copy(alpha = 0.35f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.accent,
                        unfocusedLabelColor = palette.textSecondary,
                        cursorColor = palette.accent
                    )
                )

                SettingsToggleRow(
                    title = "Smart Fallback Chain",
                    subtitle = "Auto-switch across ${GeminiModelCatalog.priorityList.size} Gemini models",
                    checked = settings.smartFallbackEnabled,
                    icon = Icons.Filled.AutoAwesome,
                    onCheckedChange = { enabled ->
                        try {
                            StudioSoundEngine.playToggle(context, enabled)
                            viewModel.updateSettings(persist = true) { cur ->
                                cur.copy(smartFallbackEnabled = enabled)
                            }
                        } catch (_: Throwable) {
                        }
                    }
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GeminiModelCatalog.priorityList.take(4).forEach { spec ->
                        SettingsChip(
                            label = spec.displayName.removePrefix("Gemini "),
                            selected = settings.defaultModelId == spec.id,
                            durationMs = transitionMs,
                            onClick = {
                                try {
                                    StudioSoundEngine.playClick(context)
                                    viewModel.updateSettings(persist = true) { cur ->
                                        cur.copy(defaultModelId = spec.id)
                                    }
                                } catch (_: Throwable) {
                                }
                            }
                        )
                    }
                }

                if (!testStatusText.isNullOrBlank()) {
                    val isOk = testSucceeded == true
                    val statusColor = if (isOk) palette.success else palette.error
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = testStatusText.orEmpty(),
                            color = statusColor,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsActionButton(
                        label = if (isTestingKey) "Testing..." else "Test Key",
                        icon = Icons.Filled.WifiTethering,
                        containerColor = palette.glassElevated,
                        contentColor = palette.accent,
                        borderColor = palette.accent.copy(alpha = 0.45f),
                        loading = isTestingKey,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (isTestingKey) return@SettingsActionButton
                            try {
                                StudioSoundEngine.playClick(context)
                                isTestingKey = true
                                testStatusText = null
                                testSucceeded = null
                                scope.launch {
                                    try {
                                        val res = GeminiClient.testConnection(
                                            apiKey = geminiKeyInput,
                                            preferredModelId = settings.defaultModelId,
                                            smartFallback = settings.smartFallbackEnabled,
                                            onLog = { _, _ -> }
                                        )
                                        testSucceeded = res.success
                                        testStatusText = res.message
                                        viewModel.showBanner(res.message)
                                    } catch (e: Throwable) {
                                        testSucceeded = false
                                        testStatusText = e.message ?: "Connection test failed."
                                    } finally {
                                        isTestingKey = false
                                    }
                                }
                            } catch (e: Throwable) {
                                isTestingKey = false
                                testSucceeded = false
                                testStatusText = e.message ?: "Unable to test key."
                            }
                        }
                    )
                    SettingsActionButton(
                        label = "Save Keys",
                        icon = Icons.Filled.Save,
                        containerColor = palette.liquidButton,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            try {
                                StudioSoundEngine.playClick(context)
                                viewModel.updateSettings(persist = true) { cur ->
                                    cur.copy(
                                        geminiApiKey = geminiKeyInput.trim(),
                                        githubPat = githubPatInput.trim(),
                                        githubUsername = githubUserInput.trim()
                                    )
                                }
                                viewModel.showBanner("Encrypted credentials saved.")
                            } catch (e: Throwable) {
                                viewModel.showBanner("Save error: ${e.message ?: "Unknown"}")
                            }
                        }
                    )
                }
            }

            SettingsActionButton(
                label = "Reset Settings to Defaults",
                icon = Icons.Filled.Restore,
                containerColor = palette.glassSurface,
                contentColor = palette.textSecondary,
                borderColor = palette.textSecondary.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    try {
                        StudioSoundEngine.playClick(context)
                        val defaults = StudioPreferences(context).resetSettings()
                        geminiKeyInput = defaults.geminiApiKey
                        githubPatInput = defaults.githubPat
                        githubUserInput = defaults.githubUsername
                        testStatusText = null
                        testSucceeded = null
                        StudioSoundEngine.setSoundEnabled(context, true)
                        ThemeBridge.setAnimatedLiquidOrbs(context, true)
                        ThemeBridge.setLogoAnimationStyle(context, LogoAnimationStyle.PULSE)
                        ThemeBridge.setUiTransitionSpeed(context, UiTransitionSpeed.SMOOTH)
                        viewModel.updateSettings(persist = true) { defaults }
                        viewModel.showBanner("Defaults restored.")
                    } catch (e: Throwable) {
                        viewModel.showBanner("Reset error: ${e.message ?: "Unknown"}")
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (showSplashReplay) {
            SplashScreen(
                replayKey = replayKey,
                onFinished = { showSplashReplay = false }
            )
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.glassSurface,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.glassElevated.copy(alpha = 0.55f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent.copy(alpha = 0.85f),
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.glassElevated
            )
        )
    }
}

@Composable
private fun SettingsChip(
    label: String,
    selected: Boolean,
    durationMs: Int,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val bg by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.22f) else palette.glassElevated.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = durationMs),
        label = "chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.28f),
        animationSpec = tween(durationMillis = durationMs),
        label = "chip_border"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun PresetCard(
    preset: StudioThemePreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val accent = Color(preset.accentColor)
    val button = Color(preset.liquidButtonColor)
    val bg = Color(preset.bgMid)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(listOf(bg.copy(alpha = 0.92f), button.copy(alpha = 0.28f)))
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else palette.textSecondary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent, button))),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.name,
                color = palette.textPrimary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                color = palette.textSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorDotRow(
    title: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveColorChoices.forEach { (name, hex) ->
                val selected = selectedHex == hex
                val color = Color(hex)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = name,
                            tint = Color(0xFF050B14),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretField(
    value: String,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    visible: Boolean,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, fontSize = 12.sp, color = palette.textSecondary.copy(alpha = 0.5f)) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(onClick = onToggleVisibility, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle visibility",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.textSecondary.copy(alpha = 0.35f),
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textSecondary,
            cursorColor = palette.accent
        )
    )
}

@Composable
private fun SettingsActionButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private object ThemeBridge {
    fun setAnimatedLiquidOrbs(context: Context, enabled: Boolean) {
        val updated = StudioThemeState.animationSettings.copy(animatedLiquidOrbs = enabled)
        if (!invokeSetter(context, arrayOf("setAnimatedLiquidOrbs", "updateAnimatedLiquidOrbs", "setLiquidOrbsEnabled"), enabled)) {
            if (!invokeSetter(context, arrayOf("updateAnimationSettings", "setAnimationSettings"), updated)) {
                writeFallback(updated)
            }
        }
    }

    fun setLogoAnimationStyle(context: Context, style: LogoAnimationStyle) {
        val updated = StudioThemeState.animationSettings.copy(logoAnimationStyle = style)
        if (!invokeSetter(context, arrayOf("setLogoAnimationStyle", "updateLogoAnimationStyle"), style)) {
            if (!invokeSetter(context, arrayOf("updateAnimationSettings", "setAnimationSettings"), updated)) {
                writeFallback(updated)
            }
        }
    }

    fun setUiTransitionSpeed(context: Context, speed: UiTransitionSpeed) {
        val updated = StudioThemeState.animationSettings.copy(uiTransitionSpeed = speed)
        if (!invokeSetter(context, arrayOf("setUiTransitionSpeed", "updateUiTransitionSpeed"), speed)) {
            if (!invokeSetter(context, arrayOf("updateAnimationSettings", "setAnimationSettings"), updated)) {
                writeFallback(updated)
            }
        }
    }

    private fun invokeSetter(context: Context, names: Array<String>, value: Any): Boolean {
        return try {
            val methods = StudioThemeState::class.java.methods
            val appCtx = context.applicationContext
            for (name in names) {
                val twoArg = methods.firstOrNull { m ->
                    m.name == name && m.parameterTypes.size == 2 &&
                        Context::class.java.isAssignableFrom(m.parameterTypes[0]) &&
                        isAssignable(m.parameterTypes[1], value)
                }
                if (twoArg != null) {
                    twoArg.invoke(StudioThemeState, appCtx, value)
                    return true
                }
                val oneArg = methods.firstOrNull { m ->
                    m.name == name && m.parameterTypes.size == 1 &&
                        isAssignable(m.parameterTypes[0], value)
                }
                if (oneArg != null) {
                    oneArg.invoke(StudioThemeState, value)
                    return true
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun isAssignable(paramType: Class<*>, value: Any): Boolean {
        return if (paramType == Boolean::class.javaPrimitiveType || paramType == Boolean::class.javaObjectType) {
            value is Boolean
        } else {
            paramType.isAssignableFrom(value.javaClass)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun writeFallback(updated: StudioAnimationSettings) {
        try {
            val field = StudioThemeState::class.java.declaredFields.firstOrNull {
                it.name.contains("animationSettings") && MutableState::class.java.isAssignableFrom(it.type)
            } ?: return
            field.isAccessible = true
            val state = field.get(StudioThemeState) as? MutableState<StudioAnimationSettings>
            state?.value = updated
        } catch (_: Throwable) {
        }
    }
}

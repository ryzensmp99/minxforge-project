package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.model.LiquidThemePreset
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.ui.theme.ColorDotOption
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.LogoAnimationStyle
import com.minx.minxforgeproject.ui.theme.StudioAnimationSettings
import com.minx.minxforgeproject.ui.theme.StudioThemeCatalog
import com.minx.minxforgeproject.ui.theme.StudioThemePreset
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import com.minx.minxforgeproject.ui.theme.UiTransitionSpeed
import com.minx.minxforgeproject.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PatVerifyResult(
    val ok: Boolean,
    val message: String
)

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
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(context) {
        StudioThemeState.ensureLoaded(context)
    }

    val animSettings = StudioThemeState.animationSettings
    val transitionDuration = animSettings.uiTransitionSpeed.durationMillis

    val vmOwner = LocalViewModelStoreOwner.current
    val studioViewModel: StudioViewModel? = remember(vmOwner) {
        try {
            vmOwner?.let { ViewModelProvider(it)[StudioViewModel::class.java] }
        } catch (_: Throwable) {
            null
        }
    }
    val liveUiState = studioViewModel?.uiState?.collectAsState()?.value
    val projectCount = liveUiState?.projects?.size ?: 0
    val logCount = liveUiState?.logs?.size ?: 0

    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }
    var showLogoReplayDialog by remember { mutableStateOf(false) }

    var isVerifyingPat by remember { mutableStateOf(false) }
    var patVerifyResult by remember { mutableStateOf<PatVerifyResult?>(null) }
    var inlineUtilityMessage by remember { mutableStateOf<String?>(null) }
    var isEncryptionActive by remember {
        mutableStateOf(StudioPreferences.isKeystoreEncryptionAvailable())
    }

    val activePreset = StudioThemeCatalog.findPreset(settings.themePresetId)
    val activeAccentName = StudioThemeCatalog.accentNameFor(settings.accentColorHex)
    val activeButtonName = StudioThemeCatalog.buttonColorNameFor(settings.liquidButtonColorHex)

    val notify: (String) -> Unit = { message ->
        inlineUtilityMessage = message
        try {
            studioViewModel?.showBanner(message)
        } catch (_: Throwable) {
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsAnimatedLiquidOrbs(
            enabled = animSettings.animatedLiquidOrbs,
            accentColor = palette.accent,
            buttonColor = palette.liquidButton,
            secondaryGlow = palette.glowSecondary,
            glowIntensity = palette.glowIntensity,
            fadeDurationMs = transitionDuration
        )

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
                        text = "Studio Settings",
                        color = palette.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Themes, live animations, encrypted keys & utilities",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                SettingsStatusBadge(
                    label = activePreset.name,
                    color = palette.accent
                )
            }

            AnimatedVisibility(
                visible = !inlineUtilityMessage.isNullOrBlank(),
                enter = fadeIn(tween(transitionDuration)),
                exit = fadeOut(tween(transitionDuration))
            ) {
                inlineUtilityMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.14f))
                            .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { inlineUtilityMessage = null }
                        )
                    }
                }
            }

            SettingsGlassCard(
                accentGlow = palette.accent,
                surfaceColor = palette.glassSurface,
                glowIntensity = palette.glowIntensity
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Default.Palette,
                        title = "Theme & Color Customizer",
                        subtitle = "6 dark/neon presets & live color dots",
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsCompactButton(
                        label = "Reset",
                        icon = Icons.Default.Restore,
                        tint = palette.textSecondary,
                        borderColor = Color.White.copy(alpha = 0.22f),
                        onClick = {
                            val def = StudioThemeCatalog.defaultPreset()
                            onUpdateSettings { current ->
                                current.copy(
                                    themePresetId = def.id,
                                    accentColorHex = StudioThemeCatalog.DEFAULT_ACCENT_HEX,
                                    liquidButtonColorHex = StudioThemeCatalog.DEFAULT_BUTTON_HEX,
                                    glowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
                                )
                            }
                            notify("Default theme restored (${def.name}).")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                ThemeLivePreviewStrip(
                    preset = activePreset,
                    accentColor = Color(settings.accentColorHex),
                    buttonColor = Color(settings.liquidButtonColorHex),
                    transitionMs = transitionDuration
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Dark / Neon Theme Presets",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                val presetRows = remember { StudioThemeCatalog.presets.chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                ThemePresetTile(
                                    preset = preset,
                                    selected = activePreset.id == preset.id,
                                    transitionMs = transitionDuration,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onUpdateSettings { current ->
                                            current.copy(
                                                themePresetId = preset.id,
                                                accentColorHex = preset.accentColor,
                                                liquidButtonColorHex = preset.liquidButtonColor
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Primary Accent Color",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = activeAccentName,
                        color = Color(settings.accentColorHex),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioThemeCatalog.accentColorDots.forEach { dot ->
                        LiveColorDot(
                            option = dot,
                            selected = settings.accentColorHex == dot.hex,
                            transitionMs = transitionDuration,
                            onClick = {
                                onUpdateSettings { current ->
                                    current.copy(accentColorHex = dot.hex)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Liquid Button Color",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = activeButtonName,
                        color = Color(settings.liquidButtonColorHex),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioThemeCatalog.liquidButtonColorDots.forEach { dot ->
                        LiveColorDot(
                            option = dot,
                            selected = settings.liquidButtonColorHex == dot.hex,
                            transitionMs = transitionDuration,
                            onClick = {
                                onUpdateSettings { current ->
                                    current.copy(liquidButtonColorHex = dot.hex)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Glass Glow Intensity",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${(settings.glowIntensity * 100).toInt()}%",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = settings.glowIntensity,
                    onValueChange = { value ->
                        onUpdateSettings { current ->
                            current.copy(glowIntensity = value.coerceIn(0.2f, 1.0f))
                        }
                    },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    )
                )
            }

            SettingsGlassCard(
                accentGlow = palette.liquidButton,
                surfaceColor = palette.glassSurface,
                glowIntensity = palette.glowIntensity
            ) {
                SettingsSectionHeader(
                    icon = Icons.Default.Animation,
                    title = "Animation Customizer",
                    subtitle = "Glass backdrop orbs, logo motion & transition speed",
                    accent = palette.liquidButton
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .clickable {
                            StudioThemeState.updateAnimationSettings(context) { cur ->
                                cur.copy(animatedLiquidOrbs = !cur.animatedLiquidOrbs)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animated Liquid Orbs",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Smooth glowing glass backdrop motion",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = animSettings.animatedLiquidOrbs,
                        onCheckedChange = { enabled ->
                            StudioThemeState.updateAnimationSettings(context) { cur ->
                                cur.copy(animatedLiquidOrbs = enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Startup / Logo Animation",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = animSettings.logoAnimationStyle.label,
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LogoAnimationStyle.entries.forEach { style ->
                        SettingsSelectableChip(
                            label = style.label,
                            selected = animSettings.logoAnimationStyle == style,
                            accentColor = palette.accent,
                            transitionMs = transitionDuration,
                            onClick = {
                                StudioThemeState.updateAnimationSettings(context) { cur ->
                                    cur.copy(logoAnimationStyle = style)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "UI Transition Speed",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = animSettings.uiTransitionSpeed.description,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UiTransitionSpeed.entries.forEach { speed ->
                        SettingsSelectableChip(
                            label = speed.label,
                            selected = animSettings.uiTransitionSpeed == speed,
                            accentColor = palette.liquidButton,
                            transitionMs = transitionDuration,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                StudioThemeState.updateAnimationSettings(context) { cur ->
                                    cur.copy(uiTransitionSpeed = speed)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = 0.22f),
                                    palette.liquidButton.copy(alpha = 0.26f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            palette.accent.copy(alpha = 0.45f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { showLogoReplayDialog = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Replay Logo",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Replay Logo (${animSettings.logoAnimationStyle.label})",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            SettingsGlassCard(
                accentGlow = palette.accent,
                surfaceColor = palette.glassSurface,
                glowIntensity = palette.glowIntensity
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Default.Key,
                        title = "Encrypted API Keys & Utilities",
                        subtitle = if (isEncryptionActive) {
                            "AES-256 Keystore protected local storage"
                        } else {
                            "App-private masked local storage"
                        },
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsStatusBadge(
                        label = if (isEncryptionActive) "AES-GCM" else "PRIVATE",
                        color = palette.success,
                        icon = Icons.Default.Lock
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Gemini API Key",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = settings.geminiApiKey,
                    onValueChange = { value ->
                        onUpdateSettings { current -> current.copy(geminiApiKey = value) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "AIza...",
                            color = palette.textSecondary.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Gemini key visibility",
                                tint = palette.textSecondary
                            )
                        }
                    },
                    visualTransformation = if (showGeminiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                        focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsActionOutlineButton(
                        label = if (isTestingKey) "Testing..." else "Test Key",
                        icon = Icons.Default.WifiTethering,
                        accentColor = palette.accent,
                        isLoading = isTestingKey,
                        enabled = !isTestingKey && settings.geminiApiKey.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onTestGeminiClick()
                        }
                    )
                    SettingsActionOutlineButton(
                        label = "Clear",
                        icon = Icons.Default.Clear,
                        accentColor = palette.error,
                        enabled = settings.geminiApiKey.isNotEmpty(),
                        modifier = Modifier.weight(0.7f),
                        onClick = {
                            onUpdateSettings { current -> current.copy(geminiApiKey = "") }
                            notify("Gemini API key cleared.")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "GitHub Token (PAT)",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = settings.githubPat,
                    onValueChange = { value ->
                        patVerifyResult = null
                        onUpdateSettings { current -> current.copy(githubPat = value) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "ghp_... or github_pat_...",
                            color = palette.textSecondary.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = palette.liquidButton,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showGithubPat = !showGithubPat }) {
                            Icon(
                                imageVector = if (showGithubPat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle GitHub PAT visibility",
                                tint = palette.textSecondary
                            )
                        }
                    },
                    visualTransformation = if (showGithubPat) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.liquidButton,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.liquidButton,
                        focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f)
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Optional Username / Owner",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = settings.githubUsername,
                    onValueChange = { value ->
                        patVerifyResult = null
                        onUpdateSettings { current -> current.copy(githubUsername = value) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "e.g. minxforge (auto-detected if blank)",
                            color = palette.textSecondary.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.liquidButton,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.liquidButton,
                        focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsActionOutlineButton(
                        label = if (isVerifyingPat) "Verifying..." else "Verify PAT",
                        icon = Icons.Default.VerifiedUser,
                        accentColor = palette.liquidButton,
                        isLoading = isVerifyingPat,
                        enabled = !isVerifyingPat && settings.githubPat.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            coroutineScope.launch {
                                isVerifyingPat = true
                                patVerifyResult = null
                                val res = verifyGitHubPat(
                                    token = settings.githubPat,
                                    expectedOwner = settings.githubUsername
                                )
                                patVerifyResult = res
                                isVerifyingPat = false
                                notify(res.message)
                            }
                        }
                    )
                    SettingsActionOutlineButton(
                        label = "Clear",
                        icon = Icons.Default.Clear,
                        accentColor = palette.error,
                        enabled = settings.githubPat.isNotEmpty() || settings.githubUsername.isNotEmpty(),
                        modifier = Modifier.weight(0.7f),
                        onClick = {
                            patVerifyResult = null
                            onUpdateSettings { current ->
                                current.copy(githubPat = "", githubUsername = "")
                            }
                            notify("GitHub credentials cleared.")
                        }
                    )
                }

                AnimatedVisibility(
                    visible = patVerifyResult != null,
                    enter = fadeIn(tween(transitionDuration)),
                    exit = fadeOut(tween(transitionDuration))
                ) {
                    patVerifyResult?.let { result ->
                        val statusColor = if (result.ok) palette.success else palette.error
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusColor.copy(alpha = 0.14f))
                                .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (result.ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = result.message,
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.accent,
                                    palette.liquidButton,
                                    palette.glowSecondary
                                )
                            )
                        )
                        .clickable {
                            StudioThemeState.persistCurrent(context)
                            isEncryptionActive = StudioPreferences.isKeystoreEncryptionAvailable()
                            onSaveClick()
                            inlineUtilityMessage = "Credentials & theme preferences saved."
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Credentials",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SettingsGlassCard(
                accentGlow = palette.glowSecondary,
                surfaceColor = palette.glassSurface,
                glowIntensity = palette.glowIntensity * 0.75f
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        InfoMetricPill(
                            icon = Icons.Default.Folder,
                            label = "$projectCount Projects",
                            color = palette.accent
                        )
                        InfoMetricPill(
                            icon = Icons.Default.Terminal,
                            label = "$logCount Logs",
                            color = palette.liquidButton
                        )
                    }

                    SettingsCompactButton(
                        label = "Clear Logs",
                        icon = Icons.Default.DeleteSweep,
                        tint = palette.warning,
                        borderColor = palette.warning.copy(alpha = 0.45f),
                        onClick = {
                            val cleared = invokeClearLogs(studioViewModel)
                            if (cleared) {
                                notify("Console logs cleared.")
                            } else {
                                notify("Unable to clear logs right now.")
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showLogoReplayDialog) {
        LogoReplayPreviewDialog(
            style = animSettings.logoAnimationStyle,
            animatedOrbs = animSettings.animatedLiquidOrbs,
            preset = activePreset,
            onDismiss = { showLogoReplayDialog = false }
        )
    }
}

@Composable
private fun SettingsAnimatedLiquidOrbs(
    enabled: Boolean,
    accentColor: Color,
    buttonColor: Color,
    secondaryGlow: Color,
    glowIntensity: Float,
    fadeDurationMs: Int
) {
    val orbAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = tween(durationMillis = fadeDurationMs.coerceAtLeast(0)),
        label = "orbs_alpha"
    )
    if (orbAlpha <= 0.01f) return

    val transition = rememberInfiniteTransition(label = "settings_orbs")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_phase"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(orbAlpha)
    ) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.22f * glowIntensity),
                    Color.Transparent
                ),
                center = Offset(w * (0.18f + 0.14f * phase), h * (0.16f + 0.08f * phase)),
                radius = w * 0.58f
            ),
            center = Offset(w * (0.18f + 0.14f * phase), h * (0.16f + 0.08f * phase)),
            radius = w * 0.58f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    buttonColor.copy(alpha = 0.22f * glowIntensity),
                    Color.Transparent
                ),
                center = Offset(w * (0.86f - 0.16f * phase), h * (0.48f - 0.12f * phase)),
                radius = w * 0.62f
            ),
            center = Offset(w * (0.86f - 0.16f * phase), h * (0.48f - 0.12f * phase)),
            radius = w * 0.62f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = 0.18f * glowIntensity),
                    Color.Transparent
                ),
                center = Offset(w * (0.35f + 0.22f * phase), h * (0.84f - 0.08f * phase)),
                radius = w * 0.54f
            ),
            center = Offset(w * (0.35f + 0.22f * phase), h * (0.84f - 0.08f * phase)),
            radius = w * 0.54f
        )
    }
}

@Composable
private fun SettingsGlassCard(
    accentGlow: Color,
    surfaceColor: Color,
    glowIntensity: Float,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = surfaceColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentGlow.copy(alpha = (0.36f * glowIntensity).coerceIn(0.14f, 0.5f)),
                    Color.White.copy(alpha = 0.08f),
                    accentGlow.copy(alpha = (0.16f * glowIntensity).coerceIn(0.08f, 0.3f))
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun SettingsStatusBadge(
    label: String,
    color: Color,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeLivePreviewStrip(
    preset: StudioThemePreset,
    accentColor: Color,
    buttonColor: Color,
    transitionMs: Int
) {
    val animBgTop by animateColorAsState(Color(preset.bgTop), tween(transitionMs), label = "p_top")
    val animBgMid by animateColorAsState(Color(preset.bgMid), tween(transitionMs), label = "p_mid")
    val animAccent by animateColorAsState(accentColor, tween(transitionMs), label = "p_acc")
    val animBtn by animateColorAsState(buttonColor, tween(transitionMs), label = "p_btn")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(animBgTop, animBgMid, animBgTop)))
            .border(1.dp, animAccent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(animAccent)
            )
            Text(
                text = "Live Preview · ${preset.name}",
                color = Color(0xFFF2F6FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.horizontalGradient(listOf(animAccent, animBtn)))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Action",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ThemePresetTile(
    preset: StudioThemePreset,
    selected: Boolean,
    transitionMs: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val presetAccent = Color(preset.accentColor)
    val presetBtn = Color(preset.liquidButtonColor)
    val borderColor by animateColorAsState(
        targetValue = if (selected) presetAccent else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(transitionMs),
        label = "preset_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(preset.bgMid).copy(alpha = 0.96f) else Color.Black.copy(alpha = 0.28f),
        animationSpec = tween(transitionMs),
        label = "preset_bg"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(if (selected) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        .background(presetBtn)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(presetAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF060A14),
                        modifier = Modifier.size(11.dp)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(preset.bgTop),
                            presetAccent,
                            presetBtn
                        )
                    )
                )
        )
    }
}

@Composable
private fun LiveColorDot(
    option: ColorDotOption,
    selected: Boolean,
    transitionMs: Int,
    onClick: () -> Unit
) {
    val dotColor = Color(option.hex)
    val palette = LocalLiquidPalette.current
    val ringColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        animationSpec = tween(transitionMs),
        label = "dot_ring"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1.0f,
        animationSpec = tween(transitionMs),
        label = "dot_scale"
    )
    val lum = (0.299f * dotColor.red) + (0.587f * dotColor.green) + (0.114f * dotColor.blue)
    val checkTint = if (lum > 0.56f) Color(0xFF050A14) else Color.White

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(scale)
                .clip(CircleShape)
                .border(2.dp, ringColor, CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(dotColor),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = option.name,
                    tint = checkTint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Text(
            text = option.name,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SettingsSelectableChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    transitionMs: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(transitionMs),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(transitionMs),
        label = "chip_border"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsCompactButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingsActionOutlineButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val effectiveAlpha = if (enabled) 1f else 0.45f
    Row(
        modifier = modifier
            .alpha(effectiveAlpha)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.12f))
            .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = accentColor
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun InfoMetricPill(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            color = Color(0xFFF2F6FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun LogoReplayPreviewDialog(
    style: LogoAnimationStyle,
    animatedOrbs: Boolean,
    preset: StudioThemePreset,
    onDismiss: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    var replaySeed by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(preset.bgTop),
                            Color(preset.bgMid),
                            Color(preset.bgBottom)
                        )
                    )
                )
        ) {
            SettingsAnimatedLiquidOrbs(
                enabled = animatedOrbs,
                accentColor = palette.accent,
                buttonColor = palette.liquidButton,
                secondaryGlow = palette.glowSecondary,
                glowIntensity = palette.glowIntensity,
                fadeDurationMs = 200
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.runtime.key(replaySeed, style) {
                    AnimatedLogoEmblem(
                        style = style,
                        accent = palette.accent,
                        button = palette.liquidButton,
                        secondary = palette.glowSecondary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Minx AI Studio",
                    color = palette.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Startup Animation · ${style.label}",
                    color = palette.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = style.description,
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsActionOutlineButton(
                        label = "Replay",
                        icon = Icons.Default.PlayArrow,
                        accentColor = palette.accent,
                        onClick = { replaySeed++ }
                    )
                    SettingsActionOutlineButton(
                        label = "Close",
                        icon = Icons.Default.Close,
                        accentColor = palette.liquidButton,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedLogoEmblem(
    style: LogoAnimationStyle,
    accent: Color,
    button: Color,
    secondary: Color
) {
    val infinite = rememberInfiniteTransition(label = "logo_preview")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )
    val waveProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_progress"
    )

    var entered by remember { mutableStateOf(style == LogoAnimationStyle.NONE) }
    LaunchedEffect(Unit) {
        entered = true
    }
    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.7f,
        animationSpec = tween(durationMillis = if (style == LogoAnimationStyle.NONE) 0 else 480),
        label = "entry_scale"
    )

    Box(
        modifier = Modifier
            .size(180.dp)
            .scale(entryScale),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            LogoAnimationStyle.PULSE -> {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.34f),
                                    button.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            LogoAnimationStyle.SPIN_GLOW -> {
                Canvas(
                    modifier = Modifier
                        .size(152.dp)
                        .rotate(spinAngle)
                ) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                accent,
                                button,
                                secondary,
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val rad = (size.minDimension / 2f)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawCircle(
                        color = accent,
                        radius = 5.dp.toPx(),
                        center = Offset(cx + rad * cos(0.0).toFloat(), cy + rad * sin(0.0).toFloat())
                    )
                    drawCircle(
                        color = secondary,
                        radius = 4.dp.toPx(),
                        center = Offset(cx + rad * cos(PI).toFloat(), cy + rad * sin(PI).toFloat())
                    )
                }
            }

            LogoAnimationStyle.LIQUID_WAVE -> {
                Canvas(modifier = Modifier.size(176.dp)) {
                    val maxR = size.minDimension / 2f
                    for (i in 0..2) {
                        val p = (waveProgress + i * 0.33f) % 1f
                        val r = maxR * (0.34f + p * 0.66f)
                        val alpha = (1f - p).coerceIn(0f, 1f) * 0.65f
                        val color = when (i) {
                            0 -> accent
                            1 -> button
                            else -> secondary
                        }
                        drawCircle(
                            color = color.copy(alpha = alpha),
                            radius = r,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }

            LogoAnimationStyle.NONE -> {
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape)
                )
            }
        }

        val coreScale = if (style == LogoAnimationStyle.PULSE) {
            0.96f + (pulseScale - 0.88f) * 0.25f
        } else {
            1f
        }

        Box(
            modifier = Modifier
                .size(86.dp)
                .scale(coreScale)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent, button)
                    )
                )
                .border(
                    1.5.dp,
                    Color.White.copy(alpha = 0.4f),
                    RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Minx AI Studio Logo",
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }
    }
}

private suspend fun verifyGitHubPat(
    token: String,
    expectedOwner: String
): PatVerifyResult = withContext(Dispatchers.IO) {
    val cleanToken = token.trim()
    if (cleanToken.isBlank()) {
        return@withContext PatVerifyResult(false, "GitHub PAT is empty.")
    }
    var connection: HttpURLConnection? = null
    try {
        val url = URL("https://api.github.com/user")
        connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $cleanToken")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "MinxAIStudio")
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } } ?: ""

        if (code in 200..299) {
            val json = JSONObject(body)
            val login = json.optString("login", "")
            if (login.isBlank()) {
                return@withContext PatVerifyResult(false, "Token responded without a user login.")
            }
            val owner = expectedOwner.trim()
            return@withContext if (owner.isNotBlank() && !owner.equals(login, ignoreCase = true)) {
                PatVerifyResult(true, "PAT valid for @$login (custom owner: $owner).")
            } else {
                PatVerifyResult(true, "GitHub PAT verified as @$login.")
            }
        }
        val msg = when (code) {
            401 -> "Invalid or expired GitHub PAT (HTTP 401)."
            403 -> "Access denied or rate limited (HTTP 403)."
            else -> "GitHub verification failed (HTTP $code)."
        }
        PatVerifyResult(false, msg)
    } catch (_: SocketTimeoutException) {
        PatVerifyResult(false, "GitHub verification timed out. Check network.")
    } catch (e: Throwable) {
        PatVerifyResult(false, "Network error: ${e.message ?: e.javaClass.simpleName}")
    } finally {
        try {
            connection?.disconnect()
        } catch (_: Throwable) {
        }
    }
}

private fun invokeClearLogs(vm: StudioViewModel?): Boolean {
    if (vm == null) return false
    val candidates = listOf("clearLogs", "clearConsoleLogs", "resetLogs")
    for (name in candidates) {
        try {
            val method = vm.javaClass.getMethod(name)
            method.invoke(vm)
            return true
        } catch (_: Throwable) {
        }
    }
    return try {
        val fallback = vm.javaClass.methods.firstOrNull {
            it.parameterCount == 0 &&
                it.name.contains("clear", ignoreCase = true) &&
                it.name.contains("log", ignoreCase = true)
        }
        if (fallback != null) {
            fallback.invoke(vm)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }
}

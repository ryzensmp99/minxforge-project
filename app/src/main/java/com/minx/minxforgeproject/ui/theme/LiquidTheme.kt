package com.minx.minxforgeproject.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.model.StudioSettings

data class LiquidPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val accent: Color,
    val liquidButton: Color,
    val glowSecondary: Color,
    val glowIntensity: Float,
    val textPrimary: Color = Color(0xFFF2F6FF),
    val textSecondary: Color = Color(0xFF9FB0CE),
    val success: Color = Color(0xFF00E676),
    val warning: Color = Color(0xFFFFC107),
    val error: Color = Color(0xFFFF5252)
)

val LocalLiquidPalette = staticCompositionLocalOf {
    LiquidPalette(
        bgTop = Color(0xFF050914),
        bgMid = Color(0xFF0B142A),
        bgBottom = Color(0xFF070C1B),
        glassSurface = Color(0xA30B142A),
        glassElevated = Color(0xCC121E3A),
        accent = Color(0xFF00E5FF),
        liquidButton = Color(0xFF6366F1),
        glowSecondary = Color(0xFF00B8D4),
        glowIntensity = 0.85f
    )
}

private fun contrastOnColor(color: Color): Color {
    val luminance = (0.299f * color.red) + (0.587f * color.green) + (0.114f * color.blue)
    return if (luminance > 0.56f) Color(0xFF050B14) else Color.White
}

@Composable
fun MinxLiquidTheme(
    settings: StudioSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        StudioThemeState.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val transitionDuration = animationSettings.uiTransitionSpeed.durationMillis
    val preset = remember(settings.themePresetId) {
        StudioThemeCatalog.findPreset(settings.themePresetId)
    }

    val targetBgTop = remember(preset) { Color(preset.bgTop) }
    val targetBgMid = remember(preset) { Color(preset.bgMid) }
    val targetBgBottom = remember(preset) { Color(preset.bgBottom) }
    val targetAccent = remember(settings.accentColorHex) { Color(settings.accentColorHex) }
    val targetButtonColor = remember(settings.liquidButtonColorHex) { Color(settings.liquidButtonColorHex) }
    val targetSecondaryGlow = remember(preset) { Color(preset.glowSecondary) }

    val bgTop by animateColorAsState(
        targetValue = targetBgTop,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_bg_top"
    )
    val bgMid by animateColorAsState(
        targetValue = targetBgMid,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_bg_mid"
    )
    val bgBottom by animateColorAsState(
        targetValue = targetBgBottom,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_bg_bottom"
    )
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_accent"
    )
    val buttonColor by animateColorAsState(
        targetValue = targetButtonColor,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_button"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = targetSecondaryGlow,
        animationSpec = tween(durationMillis = transitionDuration),
        label = "theme_glow_secondary"
    )

    val effectiveGlow = settings.glowIntensity.coerceIn(0.2f, 1.0f)

    val palette = remember(
        bgTop,
        bgMid,
        bgBottom,
        accent,
        buttonColor,
        secondaryGlow,
        preset.surfaceAlpha,
        effectiveGlow
    ) {
        LiquidPalette(
            bgTop = bgTop,
            bgMid = bgMid,
            bgBottom = bgBottom,
            glassSurface = bgMid.copy(alpha = preset.surfaceAlpha),
            glassElevated = bgMid.copy(alpha = (preset.surfaceAlpha + 0.18f).coerceAtMost(0.92f)),
            accent = accent,
            liquidButton = buttonColor,
            glowSecondary = secondaryGlow,
            glowIntensity = effectiveGlow
        )
    }

    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = contrastOnColor(palette.accent),
            secondary = palette.liquidButton,
            onSecondary = contrastOnColor(palette.liquidButton),
            tertiary = palette.glowSecondary,
            background = palette.bgTop,
            onBackground = palette.textPrimary,
            surface = palette.bgMid,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.glassElevated,
            onSurfaceVariant = palette.textSecondary,
            error = palette.error
        )
    }

    CompositionLocalProvider(
        LocalLiquidPalette provides palette,
        LocalStudioAnimationSettings provides animationSettings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

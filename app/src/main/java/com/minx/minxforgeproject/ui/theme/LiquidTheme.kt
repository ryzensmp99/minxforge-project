package com.minx.minxforgeproject.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.ThemeCatalog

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
        bgTop = Color(0xFF060A16),
        bgMid = Color(0xFF0C1530),
        bgBottom = Color(0xFF090D1F),
        glassSurface = Color(0x9E0E172E),
        glassElevated = Color(0xB814203E),
        accent = Color(0xFF00E5FF),
        liquidButton = Color(0xFF6C5CE7),
        glowSecondary = Color(0xFF9D4EDD),
        glowIntensity = 0.85f
    )
}

@Composable
fun MinxLiquidTheme(
    settings: StudioSettings,
    content: @Composable () -> Unit
) {
    val preset = ThemeCatalog.presets.find { it.id == settings.themePresetId } ?: ThemeCatalog.presets.first()
    val accent = Color(settings.accentColorHex)
    val buttonColor = Color(settings.liquidButtonColorHex)
    val secondaryGlow = Color(preset.glowSecondary)

    val palette = LiquidPalette(
        bgTop = Color(preset.bgTop),
        bgMid = Color(preset.bgMid),
        bgBottom = Color(preset.bgBottom),
        glassSurface = Color(preset.bgMid).copy(alpha = preset.surfaceAlpha),
        glassElevated = Color(preset.bgMid).copy(alpha = (preset.surfaceAlpha + 0.16f).coerceAtMost(0.92f)),
        accent = accent,
        liquidButton = buttonColor,
        glowSecondary = secondaryGlow,
        glowIntensity = settings.glowIntensity.coerceIn(0.2f, 1.0f)
    )

    val colorScheme = darkColorScheme(
        primary = accent,
        secondary = buttonColor,
        tertiary = secondaryGlow,
        background = palette.bgTop,
        surface = palette.bgMid,
        onPrimary = Color(0xFF04101A),
        onSecondary = Color.White,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.glassElevated,
        onSurfaceVariant = palette.textSecondary,
        error = palette.error
    )

    CompositionLocalProvider(LocalLiquidPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

package com.minx.minxforgeproject.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.StudioThemeState

private fun safeGlowAlpha(rawGlow: Float, weight: Float): Float {
    val clamped = rawGlow.coerceIn(0.2f, 1.0f)
    return ((0.16f + clamped * 0.68f) * weight).coerceIn(0.08f, 0.82f)
}

@Composable
fun UltraLiquidBackground(
    modifier: Modifier = Modifier,
    glowIntensityProvider: () -> Float = { StudioThemeState.glowIntensity },
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLiquidPalette.current
    val orbsEnabled by remember { derivedStateOf { StudioThemeState.animationSettings.animatedLiquidOrbs } }

    val baseGradient = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseGradient)
    ) {
        if (orbsEnabled) {
            AnimatedLiquidOrbsLayer(
                accent = palette.accent,
                buttonColor = palette.liquidButton,
                secondaryGlow = palette.glowSecondary,
                glowIntensityProvider = glowIntensityProvider
            )
        } else {
            StaticLiquidOrbsLayer(
                accent = palette.accent,
                buttonColor = palette.liquidButton,
                secondaryGlow = palette.glowSecondary,
                glowIntensityProvider = glowIntensityProvider
            )
        }
        content()
    }
}

@Composable
private fun AnimatedLiquidOrbsLayer(
    accent: Color,
    buttonColor: Color,
    secondaryGlow: Color,
    glowIntensityProvider: () -> Float
) {
    val infinite = rememberInfiniteTransition(label = "liquid_orbs")
    val driftA = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_a"
    )
    val driftB = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_b"
    )
    val driftC = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_c"
    )

    val orbAccentColor = remember(accent) { accent.copy(alpha = 0.28f) }
    val orbButtonColor = remember(buttonColor) { buttonColor.copy(alpha = 0.24f) }
    val orbSecondaryColor = remember(secondaryGlow) { secondaryGlow.copy(alpha = 0.16f) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Orb 1: top-left accent glow (glow alpha read strictly inside graphicsLayer for 60 FPS)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftA.value
                    translationX = (d - 0.5f) * 140f
                    translationY = (d - 0.5f) * 90f
                    alpha = safeGlowAlpha(glowIntensityProvider(), weight = 1.0f)
                }
        ) {
            val r1 = size.minDimension * 0.72f
            val c1 = Offset(size.width * 0.20f, size.height * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbAccentColor, Color.Transparent),
                    center = c1,
                    radius = r1
                ),
                radius = r1,
                center = c1
            )
        }

        // Orb 2: bottom-right liquid button glow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftB.value
                    translationX = (0.5f - d) * 130f
                    translationY = (0.5f - d) * 110f
                    alpha = safeGlowAlpha(glowIntensityProvider(), weight = 0.96f)
                }
        ) {
            val r2 = size.minDimension * 0.78f
            val c2 = Offset(size.width * 0.84f, size.height * 0.82f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbButtonColor, Color.Transparent),
                    center = c2,
                    radius = r2
                ),
                radius = r2,
                center = c2
            )
        }

        // Orb 3: mid-right secondary shimmer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftC.value
                    translationX = (d - 0.5f) * 100f
                    translationY = (0.5f - d) * 140f
                    alpha = safeGlowAlpha(glowIntensityProvider(), weight = 0.84f)
                }
        ) {
            val r3 = size.minDimension * 0.62f
            val c3 = Offset(size.width * 0.72f, size.height * 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbSecondaryColor, Color.Transparent),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )
        }
    }
}

@Composable
private fun StaticLiquidOrbsLayer(
    accent: Color,
    buttonColor: Color,
    secondaryGlow: Color,
    glowIntensityProvider: () -> Float
) {
    val orbAccentColor = remember(accent) { accent.copy(alpha = 0.28f) }
    val orbButtonColor = remember(buttonColor) { buttonColor.copy(alpha = 0.24f) }
    val orbSecondaryColor = remember(secondaryGlow) { secondaryGlow.copy(alpha = 0.16f) }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = safeGlowAlpha(glowIntensityProvider(), weight = 1.0f)
            }
    ) {
        val r1 = size.minDimension * 0.72f
        val c1 = Offset(size.width * 0.20f, size.height * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbAccentColor, Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        val r2 = size.minDimension * 0.78f
        val c2 = Offset(size.width * 0.84f, size.height * 0.82f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbButtonColor, Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )

        val r3 = size.minDimension * 0.62f
        val c3 = Offset(size.width * 0.72f, size.height * 0.36f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbSecondaryColor, Color.Transparent),
                center = c3,
                radius = r3
            ),
            radius = r3,
            center = c3
        )
    }
}

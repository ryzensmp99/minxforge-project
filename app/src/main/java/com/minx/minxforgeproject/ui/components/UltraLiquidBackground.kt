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

@Composable
fun UltraLiquidBackground(
    modifier: Modifier = Modifier,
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
                glowIntensity = palette.glowIntensity
            )
        } else {
            StaticLiquidOrbsLayer(
                accent = palette.accent,
                buttonColor = palette.liquidButton,
                glowIntensity = palette.glowIntensity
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
    glowIntensity: Float
) {
    val infinite = rememberInfiniteTransition(label = "liquid_orbs")
    val driftA = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_a"
    )
    val driftB = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_b"
    )

    val accentAlpha = (0.19f * glowIntensity).coerceIn(0.05f, 0.28f)
    val buttonAlpha = (0.20f * glowIntensity).coerceIn(0.05f, 0.28f)
    val secondaryAlpha = (0.12f * glowIntensity).coerceIn(0.03f, 0.18f)

    val orbAccentColor = remember(accent, accentAlpha) { accent.copy(alpha = accentAlpha) }
    val orbButtonColor = remember(buttonColor, buttonAlpha) { buttonColor.copy(alpha = buttonAlpha) }
    val orbSecondaryColor = remember(secondaryGlow, secondaryAlpha) { secondaryGlow.copy(alpha = secondaryAlpha) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 0.99f }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftA.value
                    translationX = (d - 0.5f) * 140f
                    translationY = (d - 0.5f) * 90f
                }
        ) {
            val r1 = size.minDimension * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbAccentColor, Color.Transparent),
                    center = Offset(size.width * 0.20f, size.height * 0.16f),
                    radius = r1
                ),
                radius = r1,
                center = Offset(size.width * 0.20f, size.height * 0.16f)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftB.value
                    translationX = (0.5f - d) * 150f
                    translationY = (0.5f - d) * 110f
                }
        ) {
            val r2 = size.minDimension * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbButtonColor, Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.78f),
                    radius = r2
                ),
                radius = r2,
                center = Offset(size.width * 0.84f, size.height * 0.78f)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = driftA.value
                    val scale = 0.94f + (d * 0.12f)
                    scaleX = scale
                    scaleY = scale
                    translationY = (0.5f - d) * 70f
                }
        ) {
            val r3 = size.minDimension * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbSecondaryColor, Color.Transparent),
                    center = Offset(size.width * 0.52f, size.height * 0.48f),
                    radius = r3
                ),
                radius = r3,
                center = Offset(size.width * 0.52f, size.height * 0.48f)
            )
        }
    }
}

@Composable
private fun StaticLiquidOrbsLayer(
    accent: Color,
    buttonColor: Color,
    glowIntensity: Float
) {
    val orbAccentColor = remember(accent, glowIntensity) {
        accent.copy(alpha = (0.14f * glowIntensity).coerceIn(0.04f, 0.22f))
    }
    val orbButtonColor = remember(buttonColor, glowIntensity) {
        buttonColor.copy(alpha = (0.15f * glowIntensity).coerceIn(0.04f, 0.22f))
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { }
    ) {
        val r1 = size.minDimension * 0.68f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbAccentColor, Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.16f),
                radius = r1
            ),
            radius = r1,
            center = Offset(size.width * 0.2f, size.height * 0.16f)
        )
        val r2 = size.minDimension * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbButtonColor, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.80f),
                radius = r2
            ),
            radius = r2,
            center = Offset(size.width * 0.85f, size.height * 0.80f)
        )
    }
}

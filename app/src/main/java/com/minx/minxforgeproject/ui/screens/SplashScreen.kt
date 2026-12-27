package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.LogoAnimationStyle
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    remember(context) {
        StudioThemeState.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
        true
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val logoStyle = animationSettings.logoAnimationStyle
    val orbsEnabled = animationSettings.animatedLiquidOrbs

    var visible by remember { mutableStateOf(false) }
    var exitFade by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else if (logoStyle == LogoAnimationStyle.NONE) 1f else 0.72f,
        animationSpec = tween(
            durationMillis = if (logoStyle == LogoAnimationStyle.NONE) 120 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "splash_scale"
    )

    val rootAlpha by animateFloatAsState(
        targetValue = if (exitFade) 0f else 1f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "splash_exit_alpha"
    )

    val infinite = rememberInfiniteTransition(label = "splash_infinite")

    val pulseScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    val waveProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_progress"
    )

    val orbDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    val bgGradient = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    }

    val spinBrush = remember(palette.accent, palette.liquidButton, palette.glowSecondary) {
        Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                palette.accent,
                palette.glowSecondary,
                palette.liquidButton,
                Color.Transparent
            )
        )
    }

    LaunchedEffect(Unit) {
        visible = true
        StudioSoundEngine.playStartupChime(context)
        val holdDuration = if (logoStyle == LogoAnimationStyle.NONE) 900L else 1200L
        delay(holdDuration)
        exitFade = true
        delay(320L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = rootAlpha }
            .background(bgGradient)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val driftFactor = if (orbsEnabled) orbDrift else 0.5f
            val topCenter = Offset(w * (0.22f + driftFactor * 0.14f), h * (0.20f + driftFactor * 0.06f))
            val bottomCenter = Offset(w * (0.78f - driftFactor * 0.12f), h * (0.78f - driftFactor * 0.08f))

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.20f * palette.glowIntensity),
                        Color.Transparent
                    ),
                    center = topCenter,
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = topCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.liquidButton.copy(alpha = 0.20f * palette.glowIntensity),
                        Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = bottomCenter
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                when (logoStyle) {
                    LogoAnimationStyle.PULSE -> {
                        Canvas(
                            modifier = Modifier
                                .size(152.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.34f * palette.glowIntensity),
                                        palette.glowSecondary.copy(alpha = 0.14f * palette.glowIntensity),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                    }

                    LogoAnimationStyle.SPIN_GLOW -> {
                        Canvas(
                            modifier = Modifier
                                .size(144.dp)
                                .graphicsLayer { rotationZ = spinAngle }
                        ) {
                            val strokePx = 6.dp.toPx()
                            drawCircle(
                                brush = spinBrush,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    LogoAnimationStyle.LIQUID_WAVE -> {
                        Canvas(modifier = Modifier.size(164.dp)) {
                            val maxR = size.minDimension * 0.48f
                            val baseR = size.minDimension * 0.28f
                            for (waveIdx in 0..2) {
                                val p = (waveProgress + waveIdx * 0.33f) % 1f
                                val r = baseR + (maxR - baseR) * p
                                val alpha = (1f - p) * 0.55f * palette.glowIntensity
                                val strokeColor = if (waveIdx % 2 == 0) palette.accent else palette.liquidButton
                                drawCircle(
                                    color = strokeColor.copy(alpha = alpha),
                                    radius = r,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }
                    }

                    LogoAnimationStyle.NONE -> {
                        Box(
                            modifier = Modifier
                                .size(126.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.12f * palette.glowIntensity))
                        )
                    }
                }

                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(420)) + scaleIn(
                        initialScale = if (logoStyle == LogoAnimationStyle.NONE) 0.96f else 0.72f,
                        animationSpec = tween(550, easing = FastOutSlowInEasing)
                    ),
                    exit = fadeOut(tween(240))
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = logoScale
                                scaleY = logoScale
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        palette.glassElevated,
                                        palette.accent.copy(alpha = 0.26f)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                color = palette.accent.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(26.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Minx AI Studio",
                            tint = palette.accent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(500, delayMillis = 120)),
                exit = fadeOut(tween(220))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Minx AI Studio",
                        color = palette.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Liquid Glass Forge • Gemini Synthesis",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

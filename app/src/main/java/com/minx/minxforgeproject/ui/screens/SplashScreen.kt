package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
fun SplashScreen(
    replayKey: Int = 0,
    onFinished: () -> Unit
) {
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

    var entered by remember(replayKey) { mutableStateOf(false) }
    var exiting by remember(replayKey) { mutableStateOf(false) }

    val rootAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "splash_root_alpha"
    )

    val logoScale by animateFloatAsState(
        targetValue = when {
            exiting -> if (logoStyle == LogoAnimationStyle.NONE) 1f else 1.08f
            entered -> 1f
            logoStyle == LogoAnimationStyle.NONE -> 1f
            else -> 0.70f
        },
        animationSpec = tween(
            durationMillis = if (logoStyle == LogoAnimationStyle.NONE) 120 else 560,
            easing = FastOutSlowInEasing
        ),
        label = "splash_logo_scale"
    )

    val titleAlpha by animateFloatAsState(
        targetValue = if (entered && !exiting) 1f else 0f,
        animationSpec = tween(durationMillis = if (exiting) 240 else 440, easing = FastOutSlowInEasing),
        label = "splash_title_alpha"
    )

    val infinite = rememberInfiniteTransition(label = "splash_fx")
    val pulseState = infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_pulse"
    )
    val spinState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_spin"
    )
    val waveState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_wave"
    )

    LaunchedEffect(replayKey) {
        entered = true
        StudioSoundEngine.playStartupChime(context)
        val holdMs = if (logoStyle == LogoAnimationStyle.NONE) 460L else 1180L
        delay(holdMs)
        exiting = true
        delay(340L)
        onFinished()
    }

    val bgGradient = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    }
    val emblemGradient = remember(palette.accent, palette.liquidButton) {
        Brush.linearGradient(listOf(palette.accent, palette.liquidButton))
    }
    val haloColor = remember(palette.accent) { palette.accent.copy(alpha = 0.30f) }
    val secondaryHaloColor = remember(palette.liquidButton) { palette.liquidButton.copy(alpha = 0.25f) }
    val consumeInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = rootAlpha }
            .background(bgGradient)
            .clickable(
                interactionSource = consumeInteraction,
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        if (orbsEnabled) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = pulseState.value
                        scaleX = 0.96f + ((p - 0.88f) * 0.25f)
                        scaleY = 0.96f + ((p - 0.88f) * 0.25f)
                    }
            ) {
                val r1 = size.minDimension * 0.58f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(haloColor, Color.Transparent),
                        center = Offset(size.width * 0.28f, size.height * 0.32f),
                        radius = r1
                    ),
                    radius = r1,
                    center = Offset(size.width * 0.28f, size.height * 0.32f)
                )
                val r2 = size.minDimension * 0.62f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryHaloColor, Color.Transparent),
                        center = Offset(size.width * 0.74f, size.height * 0.68f),
                        radius = r2
                    ),
                    radius = r2,
                    center = Offset(size.width * 0.74f, size.height * 0.68f)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
            }
        ) {
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                when (logoStyle) {
                    LogoAnimationStyle.PULSE -> {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = pulseState.value
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1.28f - (s * 0.62f)
                                }
                        ) {
                            val maxR = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.55f),
                                        palette.liquidButton.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                ),
                                radius = maxR
                            )
                            drawCircle(
                                color = palette.accent.copy(alpha = 0.65f),
                                radius = maxR * 0.72f,
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    LogoAnimationStyle.SPIN_GLOW -> {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = spinState.value
                                }
                        ) {
                            val strokePx = 5.dp.toPx()
                            val sweepBrush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.liquidButton.copy(alpha = 0.45f),
                                    palette.accent,
                                    Color.White.copy(alpha = 0.90f),
                                    Color.Transparent
                                )
                            )
                            drawCircle(
                                brush = sweepBrush,
                                radius = (size.minDimension / 2f) - strokePx,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                ),
                                radius = size.minDimension * 0.48f
                            )
                        }
                    }

                    LogoAnimationStyle.LIQUID_WAVE -> {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { }
                        ) {
                            val w1 = waveState.value
                            val w2 = (w1 + 0.5f) % 1f
                            val maxR = size.minDimension / 2f
                            val minR = maxR * 0.44f

                            val r1 = minR + (maxR - minR) * w1
                            drawCircle(
                                color = palette.accent.copy(alpha = (1f - w1) * 0.75f),
                                radius = r1,
                                style = Stroke(width = (4.dp.toPx()) * (1f - w1 * 0.45f))
                            )

                            val r2 = minR + (maxR - minR) * w2
                            drawCircle(
                                color = palette.liquidButton.copy(alpha = (1f - w2) * 0.65f),
                                radius = r2,
                                style = Stroke(width = (3.5.dp.toPx()) * (1f - w2 * 0.45f))
                            )

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.30f),
                                        Color.Transparent
                                    )
                                ),
                                radius = maxR * 0.72f
                            )
                        }
                    }

                    LogoAnimationStyle.NONE -> {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.14f))
                                .border(1.5.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(emblemGradient)
                        .border(1.5.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Minx AI Studio Logo",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha }
            ) {
                Text(
                    text = "MINX AI STUDIO",
                    color = palette.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.6.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Liquid Forge Engine",
                    color = palette.accent.copy(alpha = 0.90f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

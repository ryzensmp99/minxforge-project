package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.LogoAnimationStyle
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    replayKey: Int = 0,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val scope = rememberCoroutineScope()

    remember(context) {
        StudioThemeState.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
        true
    }

    val animationSettings by remember { derivedStateOf { StudioThemeState.animationSettings } }
    val logoStyle = animationSettings.logoAnimationStyle

    var entered by remember(replayKey) { mutableStateOf(false) }
    var exiting by remember(replayKey) { mutableStateOf(false) }
    var didFinish by remember(replayKey) { mutableStateOf(false) }
    val progress = remember(replayKey) { Animatable(0f) }

    fun finishNow() {
        if (didFinish) return
        didFinish = true
        onFinished()
    }

    fun triggerSkip() {
        if (exiting || didFinish) return
        StudioSoundEngine.playClick(context)
        exiting = true
        scope.launch {
            delay(160L)
            finishNow()
        }
    }

    val rootAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "splash_root_alpha"
    )

    val logoScale by animateFloatAsState(
        targetValue = when {
            exiting -> if (logoStyle == LogoAnimationStyle.NONE) 1f else 1.07f
            entered -> 1f
            logoStyle == LogoAnimationStyle.NONE -> 1f
            else -> 0.72f
        },
        animationSpec = tween(
            durationMillis = if (logoStyle == LogoAnimationStyle.NONE) 100 else 500,
            easing = FastOutSlowInEasing
        ),
        label = "splash_logo_scale"
    )

    val textAlpha by animateFloatAsState(
        targetValue = if (entered && !exiting) 1f else 0f,
        animationSpec = tween(durationMillis = if (exiting) 180 else 420, easing = FastOutSlowInEasing),
        label = "splash_text_alpha"
    )

    val infinite = rememberInfiniteTransition(label = "splash_fx")
    val pulseState = infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_pulse"
    )
    val spinState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_spin"
    )
    val waveState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_wave"
    )

    LaunchedEffect(replayKey) {
        entered = true
        StudioSoundEngine.playStartupChime(context)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1300, easing = FastOutSlowInEasing)
        )
        if (!exiting && !didFinish) {
            exiting = true
            delay(270L)
            finishNow()
        }
    }

    val bgBrush = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.verticalGradient(
            colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
        )
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = rootAlpha }
            .background(bgBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { triggerSkip() }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle full-screen radial aura matching active theme preset
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pulse = if (logoStyle == LogoAnimationStyle.NONE) 1f else pulseState.value
                    alpha = (0.85f * palette.glowIntensity.coerceIn(0.3f, 1.0f)).coerceIn(0.28f, 0.85f)
                    scaleX = 0.96f + (pulse - 1f) * 0.25f
                    scaleY = 0.96f + (pulse - 1f) * 0.25f
                }
        ) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val auraRadius = size.minDimension * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.26f),
                        palette.liquidButton.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Stage 1: Glowing Hexagon "M" Logo
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val center = Offset(cx, cy)
                    val hexRadius = size.minDimension * 0.34f

                    // Optional style-specific halo fx
                    when (logoStyle) {
                        LogoAnimationStyle.PULSE -> {
                            val haloR = size.minDimension * 0.44f * pulseState.value
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.34f),
                                        palette.liquidButton.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = haloR
                                ),
                                radius = haloR,
                                center = center
                            )
                        }
                        LogoAnimationStyle.SPIN_GLOW -> {
                            val orbitR = size.minDimension * 0.43f
                            rotate(degrees = spinState.value, pivot = center) {
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            palette.accent.copy(alpha = 0.90f),
                                            palette.liquidButton.copy(alpha = 0.72f),
                                            Color.Transparent
                                        ),
                                        center = center
                                    ),
                                    radius = orbitR,
                                    center = center,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                        LogoAnimationStyle.LIQUID_WAVE -> {
                            val w1 = waveState.value
                            val w2 = (w1 + 0.5f) % 1f
                            drawCircle(
                                color = palette.accent.copy(alpha = (1f - w1) * 0.45f),
                                radius = hexRadius + (w1 * size.minDimension * 0.22f),
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawCircle(
                                color = palette.liquidButton.copy(alpha = (1f - w2) * 0.40f),
                                radius = hexRadius + (w2 * size.minDimension * 0.22f),
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                        LogoAnimationStyle.NONE -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.26f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.44f
                                ),
                                radius = size.minDimension * 0.44f,
                                center = center
                            )
                        }
                    }

                    // Outer hexagon glow path
                    val outerHex = buildHexagonPath(cx, cy, hexRadius)
                    val innerHex = buildHexagonPath(cx, cy, hexRadius * 0.87f)

                    drawPath(
                        path = outerHex,
                        color = palette.accent.copy(alpha = 0.24f),
                        style = Stroke(width = 10.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = outerHex,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.accent,
                                palette.liquidButton,
                                palette.glowSecondary
                            ),
                            start = Offset(cx - hexRadius, cy - hexRadius),
                            end = Offset(cx + hexRadius, cy + hexRadius)
                        ),
                        style = Stroke(width = 3.2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                    )

                    // Frosted dark glass fill inside hexagon
                    drawPath(
                        path = outerHex,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.glassElevated.copy(alpha = 0.88f),
                                palette.bgTop.copy(alpha = 0.92f)
                            ),
                            startY = cy - hexRadius,
                            endY = cy + hexRadius
                        )
                    )
                    drawPath(
                        path = innerHex,
                        color = Color.White.copy(alpha = 0.08f),
                        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // Geometric glowing "M" monogram centered inside the hexagon
                    val mHalfW = hexRadius * 0.42f
                    val mTop = cy - hexRadius * 0.34f
                    val mBottom = cy + hexRadius * 0.34f
                    val mMidY = cy + hexRadius * 0.06f

                    val mPath = Path().apply {
                        moveTo(cx - mHalfW, mBottom)
                        lineTo(cx - mHalfW, mTop)
                        lineTo(cx, mMidY)
                        lineTo(cx + mHalfW, mTop)
                        lineTo(cx + mHalfW, mBottom)
                    }

                    drawPath(
                        path = mPath,
                        color = palette.accent.copy(alpha = 0.30f),
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = mPath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                palette.accent,
                                palette.liquidButton
                            ),
                            start = Offset(cx - mHalfW, mTop),
                            end = Offset(cx + mHalfW, mBottom)
                        ),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Stage 2: Title, Subtitle & Animated Gradient Progress Bar
            Column(
                modifier = Modifier.graphicsLayer { alpha = textAlpha },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MINX AI STUDIO",
                    color = palette.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Liquid Neural Forge · Gemini 4",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Smooth animated gradient progress bar
                Box(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .fillMaxWidth(0.76f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = progress.value.coerceIn(0f, 1f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        palette.accent,
                                        palette.liquidButton,
                                        palette.glowSecondary
                                    )
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Tap anywhere to skip",
                color = palette.textSecondary.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                modifier = Modifier
                    .padding(bottom = 26.dp)
                    .graphicsLayer { alpha = textAlpha }
            )
        }
    }
}

private fun buildHexagonPath(cx: Float, cy: Float, radius: Float): Path {
    return Path().apply {
        for (i in 0 until 6) {
            val angleRad = (i * 60.0 - 90.0) * PI / 180.0
            val x = cx + (radius * cos(angleRad)).toFloat()
            val y = cy + (radius * sin(angleRad)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

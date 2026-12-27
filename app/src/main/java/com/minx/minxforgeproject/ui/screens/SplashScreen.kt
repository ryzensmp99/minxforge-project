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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

    // Two-stage startup state:
    // Stage 1: Logo & glowing radial halo materialize with chime
    // Stage 2: Title, subtitle, animated gradient progress bar, and tap-to-skip fade in
    var stageOneVisible by remember(replayKey) { mutableStateOf(false) }
    var stageTwoVisible by remember(replayKey) { mutableStateOf(false) }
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
            delay(170L)
            finishNow()
        }
    }

    val rootAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "splash_root_alpha"
    )

    val logoScale by animateFloatAsState(
        targetValue = when {
            exiting -> if (logoStyle == LogoAnimationStyle.NONE) 1f else 1.07f
            stageOneVisible -> 1f
            logoStyle == LogoAnimationStyle.NONE -> 1f
            else -> 0.74f
        },
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "splash_logo_scale"
    )

    val stageOneAlpha by animateFloatAsState(
        targetValue = if (stageOneVisible || logoStyle == LogoAnimationStyle.NONE) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "splash_stage_one_alpha"
    )

    val stageTwoAlpha by animateFloatAsState(
        targetValue = if (stageTwoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "splash_stage_two_alpha"
    )

    val stageTwoOffsetY by animateFloatAsState(
        targetValue = if (stageTwoVisible) 0f else 18f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splash_stage_two_offset"
    )

    LaunchedEffect(replayKey) {
        stageOneVisible = true
        StudioSoundEngine.playStartupChime(context)

        // Brief Stage 1 showcase before revealing typography & progress bar
        launch {
            delay(190L)
            if (!exiting) stageTwoVisible = true
        }

        // Smoothly fill progress to 100% over ~1.3s
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1280, easing = FastOutSlowInEasing)
        )

        if (!exiting) {
            delay(90L)
            exiting = true
            delay(260L)
            finishNow()
        }
    }

    val baseBgBrush = remember(palette.bgTop, palette.bgMid, palette.bgBottom) {
        Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    }

    val glowCap = palette.glowIntensity.coerceIn(0.2f, 1.0f).times(0.85f).coerceIn(0.18f, 0.85f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = rootAlpha }
            .background(baseBgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { triggerSkip() },
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient radial halo matching the active theme preset
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = stageOneAlpha * glowCap }
        ) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val outerR = size.minDimension * 0.64f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.28f),
                        palette.glowSecondary.copy(alpha = 0.14f),
                        palette.liquidButton.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stage 1: Glowing Hexagon "M" Logo
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                        alpha = stageOneAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                SplashLogoMark(
                    accent = palette.accent,
                    buttonColor = palette.liquidButton,
                    secondaryGlow = palette.glowSecondary,
                    logoStyle = logoStyle,
                    glowFactor = glowCap,
                    active = !exiting
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Stage 2: Title, Subtitle, Progress Bar & Skip Hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = stageTwoAlpha
                        translationY = stageTwoOffsetY
                    },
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

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Liquid Neural Forge \u00b7 Gemini 4",
                    color = palette.accent.copy(alpha = 0.90f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.9.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Smooth animated gradient progress bar
                SplashGradientProgressBar(
                    progressProvider = { progress.value },
                    accent = palette.accent,
                    secondaryGlow = palette.glowSecondary,
                    buttonColor = palette.liquidButton,
                    trackColor = palette.textSecondary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 264.dp)
                        .height(6.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                val percent = (progress.value * 100f).toInt().coerceIn(0, 100)
                Text(
                    text = if (percent < 100) "Initializing neural forge\u2026 $percent%" else "Ready",
                    color = palette.textSecondary.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )

                Spacer(modifier = Modifier.height(34.dp))

                Text(
                    text = "Tap anywhere to skip",
                    color = palette.textSecondary.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun SplashLogoMark(
    accent: Color,
    buttonColor: Color,
    secondaryGlow: Color,
    logoStyle: LogoAnimationStyle,
    glowFactor: Float,
    active: Boolean
) {
    val animValue: Float
    val secondaryAnimValue: Float
    if (active && logoStyle != LogoAnimationStyle.NONE) {
        val infinite = rememberInfiniteTransition(label = "splash_logo_motion")
        val a1 by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (logoStyle) {
                        LogoAnimationStyle.SPIN_GLOW -> 2400
                        LogoAnimationStyle.LIQUID_WAVE -> 1800
                        else -> 1400
                    },
                    easing = if (logoStyle == LogoAnimationStyle.SPIN_GLOW) LinearEasing else FastOutSlowInEasing
                ),
                repeatMode = if (logoStyle == LogoAnimationStyle.PULSE) RepeatMode.Reverse else RepeatMode.Restart
            ),
            label = "splash_anim_primary"
        )
        val a2 by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "splash_anim_secondary"
        )
        animValue = a1
        secondaryAnimValue = a2
    } else {
        animValue = 0.5f
        secondaryAnimValue = 0f
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val center = Offset(cx, cy)
        val hexRadius = size.minDimension * 0.34f

        // Subtle inner radial glow behind hexagon
        val glowScale = if (logoStyle == LogoAnimationStyle.PULSE) 0.92f + (animValue * 0.16f) else 1.0f
        val innerGlowR = size.minDimension * 0.50f * glowScale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.38f * glowFactor),
                    secondaryGlow.copy(alpha = 0.16f * glowFactor),
                    Color.Transparent
                ),
                center = center,
                radius = innerGlowR
            ),
            radius = innerGlowR,
            center = center
        )

        // Optional style-specific orbital halo
        when (logoStyle) {
            LogoAnimationStyle.SPIN_GLOW -> {
                rotate(degrees = animValue * 360f, pivot = center) {
                    val ringR = hexRadius * 1.28f
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.85f),
                                secondaryGlow.copy(alpha = 0.65f),
                                buttonColor.copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = Offset(cx - ringR, cy - ringR),
                        size = Size(ringR * 2f, ringR * 2f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            LogoAnimationStyle.LIQUID_WAVE -> {
                val wave1R = hexRadius * (1.0f + animValue * 0.44f)
                val wave1A = (1f - animValue).coerceIn(0f, 1f) * 0.50f * glowFactor
                drawPath(
                    path = hexagonPath(center, wave1R),
                    color = accent.copy(alpha = wave1A),
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )
                val w2 = (secondaryAnimValue + 0.5f) % 1f
                val wave2R = hexRadius * (1.0f + w2 * 0.44f)
                val wave2A = (1f - w2).coerceIn(0f, 1f) * 0.42f * glowFactor
                drawPath(
                    path = hexagonPath(center, wave2R),
                    color = secondaryGlow.copy(alpha = wave2A),
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            LogoAnimationStyle.PULSE -> {
                val pulseRingR = hexRadius * (1.16f + animValue * 0.12f)
                drawPath(
                    path = hexagonPath(center, pulseRingR),
                    color = accent.copy(alpha = (0.18f + animValue * 0.24f) * glowFactor),
                    style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            LogoAnimationStyle.NONE -> Unit
        }

        // Main hexagon dark glass backing
        val hexPath = hexagonPath(center, hexRadius)
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    buttonColor.copy(alpha = 0.28f),
                    Color(0xD6080D1B),
                    accent.copy(alpha = 0.18f)
                ),
                start = Offset(cx - hexRadius, cy - hexRadius),
                end = Offset(cx + hexRadius, cy + hexRadius)
            )
        )

        // Glowing hexagon border stroke
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = listOf(accent, secondaryGlow, buttonColor),
                start = Offset(cx - hexRadius, cy - hexRadius),
                end = Offset(cx + hexRadius, cy + hexRadius)
            ),
            style = Stroke(width = 3.2.dp.toPx(), join = StrokeJoin.Round)
        )

        // Inner hairline hexagon rim
        drawPath(
            path = hexagonPath(center, hexRadius * 0.84f),
            color = accent.copy(alpha = 0.24f),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )

        // Geometric "M" monogram inside the hexagon
        val w = hexRadius * 0.84f
        val h = hexRadius * 0.70f
        val left = cx - w * 0.5f
        val right = cx + w * 0.5f
        val top = cy - h * 0.46f
        val bottom = cy + h * 0.48f
        val midBottom = cy + h * 0.08f

        val mPath = Path().apply {
            moveTo(left, bottom)
            lineTo(left, top)
            lineTo(cx, midBottom)
            lineTo(right, top)
            lineTo(right, bottom)
        }

        // Soft M bloom stroke
        drawPath(
            path = mPath,
            color = accent.copy(alpha = 0.34f * glowFactor),
            style = Stroke(
                width = 9.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crisp M foreground stroke
        drawPath(
            path = mPath,
            brush = Brush.linearGradient(
                colors = listOf(Color.White, accent, secondaryGlow),
                start = Offset(left, top),
                end = Offset(right, bottom)
            ),
            style = Stroke(
                width = 4.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun SplashGradientProgressBar(
    progressProvider: () -> Float,
    accent: Color,
    secondaryGlow: Color,
    buttonColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.clip(RoundedCornerShape(999.dp))
    ) {
        val barHeight = size.height
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
        val p = progressProvider().coerceIn(0f, 1f)

        // Track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )

        // Animated gradient fill
        val fillWidth = (size.width * p).coerceAtLeast(0f)
        if (fillWidth > 1f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(buttonColor, accent, secondaryGlow, Color.White.copy(alpha = 0.92f)),
                    startX = 0f,
                    endX = fillWidth.coerceAtLeast(1f)
                ),
                topLeft = Offset.Zero,
                size = Size(fillWidth, barHeight),
                cornerRadius = radius
            )
        }
    }
}

private fun hexagonPath(center: Offset, radius: Float): Path {
    return Path().apply {
        for (i in 0 until 6) {
            val angleRad = (60.0 * i - 90.0) * PI / 180.0
            val x = center.x + (radius * cos(angleRad)).toFloat()
            val y = center.y + (radius * sin(angleRad)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

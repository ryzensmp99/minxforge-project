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

    // Stage 1: Hexagon 'M' logo & radial glow materialize with chime
    // Stage 2: Title, subtitle, smooth progress bar, and tap-to-skip appear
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
            delay(160L)
            finishNow()
        }
    }

    val rootAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 200, easing = LinearEasing),
        label = "splash_root_alpha"
    )

    val stageOneAlpha by animateFloatAsState(
        targetValue = if (stageOneVisible && !exiting) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "stage_one_alpha"
    )

    val stageOneScale by animateFloatAsState(
        targetValue = if (stageOneVisible && !exiting) 1f else 0.88f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "stage_one_scale"
    )

    val stageTwoAlpha by animateFloatAsState(
        targetValue = if (stageTwoVisible && !exiting) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "stage_two_alpha"
    )

    // Infinite pulse / rotation transition for the glowing logo
    val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_spin"
    )

    // Main animation orchestration (~1.3s total)
    LaunchedEffect(replayKey) {
        StudioSoundEngine.playStartupChime(context)
        stageOneVisible = true
        delay(180L)
        stageTwoVisible = true

        // Animate smooth progress bar to 100% over ~1150ms
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1150, easing = FastOutSlowInEasing)
        )

        // Grace period before fade-out
        delay(120L)
        exiting = true
        delay(220L)
        finishNow()
    }

    // Match the dark theme background immediately to eliminate white flash
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgTop)
            .graphicsLayer { alpha = rootAlpha }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                triggerSkip()
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial backdrop glow matching active theme preset
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.22f * palette.glowIntensity),
                        palette.liquidButton.copy(alpha = 0.12f * palette.glowIntensity),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.70f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stage 1: Centered Glowing Hexagon "M" Logo
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        alpha = stageOneAlpha
                        val dynamicScale = when (logoStyle) {
                            LogoAnimationStyle.PULSE -> stageOneScale * pulseScale
                            else -> stageOneScale
                        }
                        scaleX = dynamicScale
                        scaleY = dynamicScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val radius = (minOf(w, h) / 2f) - 10f

                    // Orbital spin ring if SPIN_GLOW
                    if (logoStyle == LogoAnimationStyle.SPIN_GLOW) {
                        rotate(spinAngle, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        palette.accent,
                                        palette.liquidButton,
                                        Color.Transparent,
                                        palette.accent
                                    )
                                ),
                                radius = radius + 6f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    // Outer Hexagon Path
                    val hexPath = Path().apply {
                        for (i in 0 until 6) {
                            val angle = (PI / 3.0 * i) - (PI / 6.0)
                            val px = cx + radius * cos(angle).toFloat()
                            val py = cy + radius * sin(angle).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }

                    // Soft glass inner fill
                    drawPath(
                        path = hexPath,
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.glassElevated.copy(alpha = 0.55f),
                                palette.bgMid.copy(alpha = 0.75f)
                            )
                        )
                    )

                    // Glowing Hexagon Stroke
                    drawPath(
                        path = hexPath,
                        brush = Brush.linearGradient(
                            colors = listOf(palette.accent, palette.liquidButton, palette.glowSecondary),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        ),
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Stylized "M" Monogram inside hexagon
                    val mPath = Path().apply {
                        val leftX = cx - radius * 0.44f
                        val rightX = cx + radius * 0.44f
                        val topY = cy - radius * 0.42f
                        val bottomY = cy + radius * 0.44f
                        val midY = cy + radius * 0.10f

                        moveTo(leftX, bottomY)
                        lineTo(leftX, topY)
                        lineTo(cx, midY)
                        lineTo(rightX, topY)
                        lineTo(rightX, bottomY)
                    }

                    // Soft halo for M
                    drawPath(
                        path = mPath,
                        color = palette.accent.copy(alpha = 0.40f),
                        style = Stroke(
                            width = 8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Core crisp neon M
                    drawPath(
                        path = mPath,
                        brush = Brush.verticalGradient(
                            listOf(Color.White, palette.accent)
                        ),
                        style = Stroke(
                            width = 4.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Stage 2: Typography, Animated Gradient Progress Bar, Skip Hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = stageTwoAlpha },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MINX AI STUDIO",
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Liquid Neural Forge · Gemini 4",
                    color = palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Smooth Animated Gradient Progress Bar
                Box(
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .fillMaxWidth(0.68f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.glassElevated)
                ) {
                    val p = progress.value.coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barWidth = size.width * p
                        if (barWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(palette.accent, palette.liquidButton)
                                ),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Tap anywhere to skip",
                    color = palette.textSecondary.copy(alpha = 0.70f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

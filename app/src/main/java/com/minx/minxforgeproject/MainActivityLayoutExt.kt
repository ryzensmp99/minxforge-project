package com.minx.minxforgeproject

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth as layoutFillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minx.minxforgeproject.engine.MinxForgeConfig
import com.minx.minxforgeproject.engine.MinxForgeConfigStore

internal fun Modifier.fillMaxWidth(fraction: Float = 1f): Modifier =
    this.layoutFillMaxWidth(fraction)

internal fun Modifier.nebulaGradientBackground(
    config: MinxForgeConfig = MinxForgeConfigStore.config.value,
    shape: Shape = RoundedCornerShape(16.dp),
    alpha: Float = 1f
): Modifier = this.background(
    brush = Brush.horizontalGradient(
        colors = listOf(
            Color(config.nebulaLeftColorHex).copy(alpha = alpha),
            Color(config.nebulaRightColorHex).copy(alpha = alpha)
        )
    ),
    shape = shape
)

internal fun Modifier.nebulaGradientBorder(
    config: MinxForgeConfig = MinxForgeConfigStore.config.value,
    width: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    alpha: Float = 0.72f
): Modifier = this.border(
    width = width,
    brush = Brush.horizontalGradient(
        colors = listOf(
            Color(config.nebulaLeftColorHex).copy(alpha = alpha),
            Color(config.nebulaRightColorHex).copy(alpha = alpha)
        )
    ),
    shape = shape
)

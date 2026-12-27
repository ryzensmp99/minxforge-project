package com.minx.minxforgeproject

import androidx.compose.foundation.layout.fillMaxWidth as layoutFillMaxWidth
import androidx.compose.ui.Modifier

internal fun Modifier.fillMaxWidth(fraction: Float = 1f): Modifier =
    this.layoutFillMaxWidth(fraction)

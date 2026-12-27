package com.minx.minxforgeproject.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.engine.MinxForgeConfig
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.engine.NebulaColorSwatch
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette

@Composable
fun NebulaActiveModelBadge(
    modelId: String,
    modifier: Modifier = Modifier
) {
    val config by MinxForgeConfigStore.config.collectAsState()
    val leftColor = Color(config.nebulaLeftColorHex)
    val rightColor = Color(config.nebulaRightColorHex)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.8f), rightColor.copy(alpha = 0.8f))),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(leftColor, rightColor)))
        )
        Text(
            text = modelId,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NebulaGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = Icons.Filled.RocketLaunch,
    config: MinxForgeConfig = MinxForgeConfigStore.config.collectAsState().value
) {
    val leftColor = Color(config.nebulaLeftColorHex)
    val rightColor = Color(config.nebulaRightColorHex)
    val alpha = if (enabled) 1f else 0.45f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(leftColor.copy(alpha = alpha), rightColor.copy(alpha = alpha))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f * alpha),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NebulaToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    config: MinxForgeConfig = MinxForgeConfigStore.config.collectAsState().value
) {
    val leftColor = Color(config.nebulaLeftColorHex)
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = leftColor.copy(alpha = 0.85f),
            uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
            uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiModelFallbackCard(
    modifier: Modifier = Modifier,
    onModelSelected: (String) -> Unit = {},
    onAutoFallbackChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val config by MinxForgeConfigStore.config.collectAsState()
    val activeModel by MinxForgeConfigStore.activeModelId.collectAsState()
    var dropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MinxForgeConfigStore.ensureLoaded(context)
    }

    val leftColor = Color(config.nebulaLeftColorHex)
    val rightColor = Color(config.nebulaRightColorHex)
    val gradientBrush = Brush.horizontalGradient(listOf(leftColor, rightColor))
    val currentSpec = MinxForgeConfigStore.findModelSpec(config.primaryModelId)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.glassSurface)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.55f), rightColor.copy(alpha = 0.55f))),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = null,
                    tint = leftColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "AI Model & Auto-Fallback",
                        color = palette.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Instant switch on timeout, 429, 503 & 409",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            NebulaActiveModelBadge(modelId = activeModel)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = leftColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Auto-Fallback Models",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Cycle through all 6 models without stopping build",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            NebulaToggleSwitch(
                checked = config.autoFallbackEnabled,
                onCheckedChange = { enabled ->
                    MinxForgeConfigStore.setAutoFallbackEnabled(context, enabled)
                    onAutoFallbackChanged(enabled)
                },
                config = config
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Primary Model (Fallback Order 1-6)",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .border(
                            width = 1.dp,
                            color = if (dropdownExpanded) leftColor else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { dropdownExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${currentSpec.priority}. ${currentSpec.id}",
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentSpec.description,
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Choose model",
                        tint = leftColor
                    )
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.background(palette.glassElevated)
                ) {
                    MinxForgeConfigStore.FALLBACK_MODELS.forEach { spec ->
                        val selected = spec.id == config.primaryModelId
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${spec.priority}. ${spec.id}",
                                    color = if (selected) leftColor else palette.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = leftColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                dropdownExpanded = false
                                MinxForgeConfigStore.setPrimaryModel(context, spec.id)
                                onModelSelected(spec.id)
                            }
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MinxForgeConfigStore.FALLBACK_MODELS.forEach { spec ->
                val selected = spec.id == config.primaryModelId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) {
                                gradientBrush
                            } else {
                                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f)))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable {
                            MinxForgeConfigStore.setPrimaryModel(context, spec.id)
                            onModelSelected(spec.id)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${spec.priority}. ${spec.id}",
                        color = if (selected) Color.White else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Max Retry Attempts",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MinxForgeConfigStore.RETRY_ATTEMPT_OPTIONS.forEach { count ->
                    val selected = config.maxRetryAttempts == count
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) gradientBrush else Brush.horizontalGradient(
                                    listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f))
                                )
                            )
                            .clickable {
                                MinxForgeConfigStore.setMaxRetryAttempts(context, count)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$count tries",
                            color = if (selected) Color.White else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoFixHigh,
                    contentDescription = null,
                    tint = rightColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Auto-Fix on Build Error",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Automatically patch and retry when errors occur",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            NebulaToggleSwitch(
                checked = config.autoFixOnBuildError,
                onCheckedChange = { enabled ->
                    MinxForgeConfigStore.setAutoFixOnBuildError(context, enabled)
                },
                config = config
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NebulaDualColorCustomizerCard(
    modifier: Modifier = Modifier,
    onColorsChanged: (leftHex: Long, rightHex: Long) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val config by MinxForgeConfigStore.config.collectAsState()

    LaunchedEffect(Unit) {
        MinxForgeConfigStore.ensureLoaded(context)
    }

    var leftHexInput by remember(config.nebulaLeftColorHex) {
        mutableStateOf(MinxForgeConfigStore.formatHexColor(config.nebulaLeftColorHex))
    }
    var rightHexInput by remember(config.nebulaRightColorHex) {
        mutableStateOf(MinxForgeConfigStore.formatHexColor(config.nebulaRightColorHex))
    }
    var hexFeedback by remember { mutableStateOf<String?>(null) }

    val leftColor = Color(config.nebulaLeftColorHex)
    val rightColor = Color(config.nebulaRightColorHex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.glassSurface)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.65f), rightColor.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = leftColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Nebula Theme & Custom Colors",
                        color = palette.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Dual-color Left-to-Right gradient customizer",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = rightColor,
                modifier = Modifier.size(18.dp)
            )
        }

        // Live Preview Button & Accent Bar
        NebulaGradientButton(
            text = "Preview: Build Full Project",
            onClick = {},
            config = config,
            icon = Icons.Filled.RocketLaunch
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(leftColor, rightColor)))
        )

        // Quick Presets
        Text(
            text = "Quick Presets",
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MinxForgeConfigStore.NEBULA_PRESETS.forEach { preset ->
                val selected = config.nebulaPresetId == preset.id
                val pLeft = Color(preset.leftColorHex)
                val pRight = Color(preset.rightColorHex)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) {
                                Brush.horizontalGradient(listOf(pLeft.copy(alpha = 0.35f), pRight.copy(alpha = 0.35f)))
                            } else {
                                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.06f)))
                            }
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            brush = Brush.horizontalGradient(listOf(pLeft, pRight)),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable {
                            hexFeedback = null
                            MinxForgeConfigStore.applyNebulaPreset(context, preset)
                            onColorsChanged(preset.leftColorHex, preset.rightColorHex)
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(pLeft, pRight)))
                    )
                    Text(
                        text = preset.name,
                        color = if (selected) Color.White else palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Primary / Left Color Picker
        ColorSwatchPickerRow(
            title = "Primary / Left Color (${MinxForgeConfigStore.formatHexColor(config.nebulaLeftColorHex)})",
            swatches = MinxForgeConfigStore.LEFT_COLOR_SWATCHES,
            selectedColorHex = config.nebulaLeftColorHex,
            onSelect = { hex ->
                hexFeedback = null
                MinxForgeConfigStore.setNebulaLeftColor(context, hex)
                onColorsChanged(hex, config.nebulaRightColorHex)
            }
        )

        // Secondary / Right Color Picker
        ColorSwatchPickerRow(
            title = "Secondary / Right Color (${MinxForgeConfigStore.formatHexColor(config.nebulaRightColorHex)})",
            swatches = MinxForgeConfigStore.RIGHT_COLOR_SWATCHES,
            selectedColorHex = config.nebulaRightColorHex,
            onSelect = { hex ->
                hexFeedback = null
                MinxForgeConfigStore.setNebulaRightColor(context, hex)
                onColorsChanged(config.nebulaLeftColorHex, hex)
            }
        )

        // Custom Hex Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = leftHexInput,
                onValueChange = { leftHexInput = it },
                label = { Text("Left Hex", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = leftColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = leftColor
                )
            )
            OutlinedTextField(
                value = rightHexInput,
                onValueChange = { rightHexInput = it },
                label = { Text("Right Hex", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = rightColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = rightColor
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.28f), rightColor.copy(alpha = 0.28f))))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(leftColor, rightColor)),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable {
                    val parsedLeft = MinxForgeConfigStore.parseHexColor(leftHexInput)
                    val parsedRight = MinxForgeConfigStore.parseHexColor(rightHexInput)
                    if (parsedLeft == null || parsedRight == null) {
                        hexFeedback = "Enter valid hex codes (e.g. #00E676 and #FF1744)."
                    } else {
                        MinxForgeConfigStore.setNebulaLeftColor(context, parsedLeft)
                        MinxForgeConfigStore.setNebulaRightColor(context, parsedRight)
                        onColorsChanged(parsedLeft, parsedRight)
                        hexFeedback = "Applied custom Nebula gradient!"
                    }
                }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Apply Custom Hex Gradient",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (hexFeedback != null) {
            Text(
                text = hexFeedback.orEmpty(),
                color = if (hexFeedback!!.startsWith("Applied")) Color(0xFF00E676) else Color(0xFFFF5252),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchPickerRow(
    title: String,
    swatches: List<NebulaColorSwatch>,
    selectedColorHex: Long,
    onSelect: (Long) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { swatch ->
                val selected = (swatch.colorHex and 0x00FFFFFFL) == (selectedColorHex and 0x00FFFFFFL)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White else Color(swatch.colorHex).copy(alpha = 0.6f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onSelect(swatch.colorHex) }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(swatch.colorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                    }
                    Text(
                        text = swatch.name,
                        color = if (selected) Color.White else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

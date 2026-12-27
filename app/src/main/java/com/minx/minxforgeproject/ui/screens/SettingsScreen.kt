package com.minx.minxforgeproject.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.network.GeminiClient
import com.minx.minxforgeproject.ui.components.AiModelFallbackCard
import com.minx.minxforgeproject.ui.components.NebulaActiveModelBadge
import com.minx.minxforgeproject.ui.components.NebulaDualColorCustomizerCard
import com.minx.minxforgeproject.ui.components.NebulaGradientButton
import com.minx.minxforgeproject.ui.components.NebulaToggleSwitch
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val uiState by viewModel.uiState.collectAsState()
    val currentSettings = uiState.settings
    val masterConfig by MinxForgeConfigStore.config.collectAsState()
    val activeModelId by MinxForgeConfigStore.activeModelId.collectAsState()

    LaunchedEffect(Unit) {
        MinxForgeConfigStore.ensureLoaded(context)
        StudioSoundEngine.ensureLoaded(context)
    }

    var geminiApiKey by remember { mutableStateOf(currentSettings.geminiApiKey) }
    var githubPat by remember { mutableStateOf(currentSettings.githubPat) }
    var githubUsername by remember { mutableStateOf(currentSettings.githubUsername) }
    var glowIntensity by remember { mutableFloatStateOf(currentSettings.glowIntensity) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGithubPat by remember { mutableStateOf(false) }

    var isTestingKey by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusSuccess by remember { mutableStateOf(true) }

    var fieldsInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(currentSettings.geminiApiKey, currentSettings.githubPat, currentSettings.githubUsername) {
        if (!fieldsInitialized) {
            if (geminiApiKey.isBlank() && currentSettings.geminiApiKey.isNotBlank()) {
                geminiApiKey = currentSettings.geminiApiKey
            }
            if (githubPat.isBlank() && currentSettings.githubPat.isNotBlank()) {
                githubPat = currentSettings.githubPat
            }
            if (githubUsername.isBlank() && currentSettings.githubUsername.isNotBlank()) {
                githubUsername = currentSettings.githubUsername
            }
            fieldsInitialized = true
        }
    }

    fun pushSettingsToViewModel(updated: StudioSettings) {
        StudioPreferences(context).saveSettings(updated)
        try {
            val updateMethod = viewModel.javaClass.methods.firstOrNull {
                it.name in listOf("updateSettings", "editSettings", "setSettings", "modifySettings") &&
                    it.parameterTypes.size == 1 &&
                    Function1::class.java.isAssignableFrom(it.parameterTypes[0])
            }
            if (updateMethod != null) {
                val transform: (StudioSettings) -> StudioSettings = { updated }
                updateMethod.invoke(viewModel, transform)
            }
        } catch (_: Throwable) {
        }
    }

    fun saveAllSettings(feedback: String = "All settings saved permanently.") {
        val cfg = MinxForgeConfigStore.config.value
        val updated = currentSettings.copy(
            geminiApiKey = geminiApiKey.trim(),
            githubPat = githubPat.trim(),
            githubUsername = githubUsername.trim(),
            smartFallbackEnabled = cfg.autoFallbackEnabled,
            defaultModelId = cfg.primaryModelId,
            accentColorHex = cfg.nebulaLeftColorHex,
            liquidButtonColorHex = cfg.nebulaRightColorHex,
            glowIntensity = glowIntensity.coerceIn(0.2f, 1.0f)
        )
        pushSettingsToViewModel(updated)
        StudioSoundEngine.playClick(context)
        statusSuccess = true
        statusMessage = feedback
    }

    val leftColor = Color(masterConfig.nebulaLeftColorHex)
    val rightColor = Color(masterConfig.nebulaRightColorHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Studio Settings",
                    color = palette.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Keys, AI fallback & Nebula dual-color theme",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            NebulaActiveModelBadge(modelId = activeModelId)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(leftColor, rightColor)))
        )

        if (statusMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (statusSuccess) Color(0xFF00E676).copy(alpha = 0.16f)
                        else Color(0xFFFF5252).copy(alpha = 0.16f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (statusSuccess) Color(0xFF00E676).copy(alpha = 0.55f)
                        else Color(0xFFFF5252).copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (statusSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = if (statusSuccess) Color(0xFF00E676) else Color(0xFFFF5252),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusMessage.orEmpty(),
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Nebula Dual-Color Theme & Button Customizer
        NebulaDualColorCustomizerCard(
            onColorsChanged = { leftHex, rightHex ->
                val updated = currentSettings.copy(
                    accentColorHex = leftHex,
                    liquidButtonColorHex = rightHex
                )
                pushSettingsToViewModel(updated)
                StudioSoundEngine.playClick(context)
                statusSuccess = true
                statusMessage = "Nebula gradient updated & saved."
            }
        )

        // Glow Intensity Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.glassSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BlurOn,
                        contentDescription = null,
                        tint = leftColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Liquid Glow Intensity",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "${(glowIntensity * 100).toInt()}%",
                    color = rightColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = glowIntensity,
                onValueChange = { glowIntensity = it },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = leftColor,
                    activeTrackColor = rightColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                )
            )
        }

        // AI Model & Auto-Fallback Card
        AiModelFallbackCard(
            onModelSelected = { modelId ->
                val updated = currentSettings.copy(defaultModelId = modelId)
                pushSettingsToViewModel(updated)
                StudioSoundEngine.playClick(context)
            },
            onAutoFallbackChanged = { enabled ->
                val updated = currentSettings.copy(smartFallbackEnabled = enabled)
                pushSettingsToViewModel(updated)
                StudioSoundEngine.playToggle(context, enabled)
            }
        )

        // Gemini API Key & Diagnostics
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.glassSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = leftColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Gemini AI API Key",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = { geminiApiKey = it },
                label = { Text("API Key (encrypted at rest)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        if (geminiApiKey.isNotEmpty()) {
                            IconButton(onClick = { geminiApiKey = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = leftColor
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = leftColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = leftColor
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(leftColor.copy(alpha = 0.25f), rightColor.copy(alpha = 0.25f))))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(leftColor, rightColor)),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = !isTestingKey) {
                        if (geminiApiKey.isBlank()) {
                            statusSuccess = false
                            statusMessage = "Enter your Gemini API key before testing."
                        } else {
                            isTestingKey = true
                            statusMessage = null
                            scope.launch {
                                val ping = GeminiClient.testConnection(
                                    apiKey = geminiApiKey,
                                    preferredModelId = masterConfig.primaryModelId,
                                    smartFallback = masterConfig.autoFallbackEnabled,
                                    onLog = { _, _ -> }
                                )
                                isTestingKey = false
                                statusSuccess = ping.success
                                statusMessage = ping.message
                            }
                        }
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isTestingKey) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiTethering,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Test Gemini Auto-Fallback Connection",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // GitHub Token & Username
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.glassSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = rightColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "GitHub Sync Credentials",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedTextField(
                value = githubPat,
                onValueChange = { githubPat = it },
                label = { Text("GitHub Personal Access Token (PAT)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showGithubPat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showGithubPat = !showGithubPat }) {
                        Icon(
                            imageVector = if (showGithubPat) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle visibility",
                            tint = rightColor
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = rightColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = rightColor
                )
            )
            OutlinedTextField(
                value = githubUsername,
                onValueChange = { githubUsername = it },
                label = { Text("GitHub Username") },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = rightColor)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = rightColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = rightColor
                )
            )
        }

        // Audio & Feedback
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.glassSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (StudioSoundEngine.soundEffectsEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    contentDescription = null,
                    tint = leftColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Studio Sound Effects",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Glass clicks, chimes & toggle audio",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            NebulaToggleSwitch(
                checked = StudioSoundEngine.soundEffectsEnabled,
                onCheckedChange = { enabled ->
                    StudioSoundEngine.setSoundEnabled(context, enabled)
                },
                config = masterConfig
            )
        }

        // Save & Reset Actions
        NebulaGradientButton(
            text = "Save All Settings",
            onClick = { saveAllSettings() },
            icon = Icons.Filled.Save,
            config = masterConfig
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .clickable {
                    val defaults = viewModel.resetSettings()
                    MinxForgeConfigStore.resetToDefaults(context)
                    geminiApiKey = defaults.geminiApiKey
                    githubPat = defaults.githubPat
                    githubUsername = defaults.githubUsername
                    glowIntensity = defaults.glowIntensity
                    statusSuccess = true
                    statusMessage = "Settings reset to defaults."
                }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Restore,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = "Reset Studio Defaults",
                color = palette.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

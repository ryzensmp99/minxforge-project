package com.minx.minxforgeproject.ui.screens

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.minx.minxforgeproject.model.LiquidThemePreset
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.viewmodel.StudioViewModel

@Suppress("UNUSED_PARAMETER")
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    isTestingKey: Boolean,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onApplyPreset: (LiquidThemePreset) -> Unit,
    onSaveClick: () -> Unit,
    onTestGeminiClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val studioViewModel: StudioViewModel = viewModel()
    SettingsScreen(viewModel = studioViewModel)
}

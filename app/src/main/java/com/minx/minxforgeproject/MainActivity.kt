package com.minx.minxforgeproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.StudioTab
import com.minx.minxforgeproject.ui.components.LiquidBackground
import com.minx.minxforgeproject.ui.screens.BuildScreen
import com.minx.minxforgeproject.ui.screens.LiveConsoleScreen
import com.minx.minxforgeproject.ui.screens.ProjectsScreen
import com.minx.minxforgeproject.ui.screens.SettingsScreen
import com.minx.minxforgeproject.ui.screens.SplashScreen
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.MinxLiquidTheme
import com.minx.minxforgeproject.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            enableEdgeToEdge()
        } catch (_: Throwable) {
        }
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            var showSplash by remember { mutableStateOf(true) }

            MinxLiquidTheme(settings = uiState.settings) {
                if (showSplash) {
                    SplashScreen(onFinished = { showSplash = false })
                } else {
                    MinxStudioScaffold(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun MinxStudioScaffold(viewModel: StudioViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val palette = LocalLiquidPalette.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (!msg.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(msg)
            } catch (_: Throwable) {
            }
            viewModel.clearBanner()
        }
    }

    LiquidBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        containerColor = palette.glassElevated,
                        contentColor = palette.textPrimary,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.glassElevated)
                        .border(
                            width = 1.dp,
                            color = palette.accent.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(24.dp)
                        )
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            val icon = when (tab.ordinal) {
                                0 -> Icons.Filled.Build
                                1 -> Icons.Filled.Folder
                                2 -> Icons.Filled.Terminal
                                else -> Icons.Filled.Settings
                            }
                            val label = when (tab.ordinal) {
                                0 -> "Build"
                                1 -> "Projects"
                                2 -> "Console"
                                else -> "Settings"
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                    indicatorColor = palette.accent.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "studio_tab_content"
                ) { tab ->
                    when (tab.ordinal) {
                        0 -> BuildScreen(
                            buildConfig = uiState.buildConfig,
                            settings = uiState.settings,
                            activeModelId = uiState.activeModelId,
                            isBuilding = uiState.isBuilding,
                            onUpdateConfig = { transform -> viewModel.updateBuildConfig(transform) },
                            onUpdateSettings = { transform -> viewModel.updateSettings(transform = transform) },
                            onBuildClick = { viewModel.startBuild() }
                        )
                        1 -> ProjectsScreen(
                            projects = uiState.projects,
                            isPushingGitHub = uiState.isPushingGitHub,
                            hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                            onPushGitHub = { project -> viewModel.pushProjectToGitHub(project) },
                            onDeleteProject = { projectId -> viewModel.deleteProject(projectId) },
                            onCopyFeedback = { message ->
                                viewModel.appendLog(LogLevel.INFO, message)
                                viewModel.showBanner(message)
                            }
                        )
                        2 -> LiveConsoleScreen(
                            logs = uiState.logs,
                            activeModelId = uiState.activeModelId,
                            smartFallbackEnabled = uiState.settings.smartFallbackEnabled,
                            isBuilding = uiState.isBuilding,
                            buildProgress = uiState.buildProgress,
                            buildStatusText = uiState.buildStatusText,
                            onClearLogs = { viewModel.clearLogs() },
                            onCopyFeedback = { message ->
                                viewModel.appendLog(LogLevel.INFO, message)
                                viewModel.showBanner(message)
                            }
                        )
                        else -> SettingsScreen(
                            settings = uiState.settings,
                            isTestingKey = uiState.isTestingKey,
                            onUpdateSettings = { transform -> viewModel.updateSettings(transform = transform) },
                            onApplyPreset = { preset -> viewModel.applyThemePreset(preset) },
                            onSaveClick = { viewModel.saveSettingsExplicitly() },
                            onTestGeminiClick = { viewModel.testGeminiConnection() },
                            onResetClick = { viewModel.resetSettingsToDefault() }
                        )
                    }
                }
            }
        }
    }
}

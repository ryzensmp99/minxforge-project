package com.minx.minxforgeproject

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.model.StudioTab
import com.minx.minxforgeproject.ui.components.UltraLiquidBackground
import com.minx.minxforgeproject.ui.screens.BuildScreen
import com.minx.minxforgeproject.ui.screens.LiveConsoleScreen
import com.minx.minxforgeproject.ui.screens.ProjectsScreen
import com.minx.minxforgeproject.ui.screens.SettingsScreen
import com.minx.minxforgeproject.ui.screens.SplashScreen
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.MinxLiquidTheme
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import com.minx.minxforgeproject.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Paint dark window background immediately to completely eliminate white launch flash
        try {
            val initialBg = AndroidColor.parseColor("#050914")
            window.setBackgroundDrawable(ColorDrawable(initialBg))
            window.decorView.setBackgroundColor(initialBg)
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
            applyLightSystemBarIcons()
        } catch (_: Throwable) {
        }

        super.onCreate(savedInstanceState)

        StudioThemeState.ensureLoaded(applicationContext)
        StudioSoundEngine.ensureLoaded(applicationContext)

        setContent {
            val viewModel: StudioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current

            // Two-Stage Splash Screen state
            var showSplash by remember { mutableStateOf(true) }
            var splashReplayKey by remember { mutableIntStateOf(0) }

            // Force white status bar & navigation bar icons so clock, Wi-Fi, battery stay crisp on dark backgrounds
            SideEffect {
                applyLightSystemBarIcons()
            }

            MinxLiquidTheme(settings = uiState.settings) {
                val palette = LocalLiquidPalette.current
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.bannerMessage) {
                    uiState.bannerMessage?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearBanner()
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(palette.bgTop)) {
                    UltraLiquidBackground(
                        glowIntensityProvider = { StudioThemeState.glowIntensity }
                    ) {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = Color.Transparent,
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) {
                                    Snackbar(
                                        snackbarData = it,
                                        containerColor = palette.glassElevated,
                                        contentColor = palette.textPrimary,
                                        actionColor = palette.accent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            },
                            bottomBar = {
                                StudioNavigationBar(
                                    selectedTab = uiState.selectedTab,
                                    onSelectTab = {
                                        StudioSoundEngine.playClick(context)
                                        viewModel.selectTab(it)
                                    }
                                )
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                AnimatedContent(
                                    targetState = uiState.selectedTab,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(220))
                                            .togetherWith(fadeOut(animationSpec = tween(180)))
                                    },
                                    label = "main_tab_switch"
                                ) { tab ->
                                    when (tab) {
                                        StudioTab.BUILD -> {
                                            BuildScreen(
                                                buildConfig = uiState.buildConfig,
                                                settings = uiState.settings,
                                                activeModelId = uiState.activeModelId,
                                                isBuilding = uiState.isBuilding,
                                                onUpdateConfig = viewModel::updateBuildConfig,
                                                onUpdateSettings = { transform ->
                                                    viewModel.updateSettings(persist = true, transform)
                                                },
                                                onBuildClick = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.startBuild()
                                                }
                                            )
                                        }
                                        StudioTab.CONSOLE -> {
                                            LiveConsoleScreen(
                                                logs = uiState.logs,
                                                activeModelId = uiState.activeModelId,
                                                smartFallbackEnabled = uiState.settings.smartFallbackEnabled,
                                                isBuilding = uiState.isBuilding,
                                                buildProgress = uiState.buildProgress,
                                                buildStatusText = uiState.buildStatusText,
                                                onClearLogs = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.clearLogs()
                                                },
                                                onCopyFeedback = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.showBanner(it)
                                                }
                                            )
                                        }
                                        StudioTab.PROJECTS -> {
                                            ProjectsScreen(
                                                projects = uiState.projects,
                                                isPushingGitHub = uiState.isPushingGitHub,
                                                hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                                                onPushGitHub = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.pushProjectToGitHub(it)
                                                },
                                                onDeleteProject = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.deleteProject(it)
                                                },
                                                onCopyFeedback = {
                                                    StudioSoundEngine.playClick(context)
                                                    viewModel.showBanner(it)
                                                }
                                            )
                                        }
                                        StudioTab.SETTINGS -> {
                                            SettingsScreen(
                                                viewModel = viewModel,
                                                onReplaySplash = {
                                                    splashReplayKey++
                                                    showSplash = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Completely removed from the composition tree once done -> 0% CPU consumption
                    if (showSplash) {
                        SplashScreen(
                            replayKey = splashReplayKey,
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    /**
     * Ensures status bar and navigation bar icons remain light (white) on dark backgrounds.
     * In Android's WindowInsetsControllerCompat, isAppearanceLightStatusBars = false renders white icons.
     */
    private fun applyLightSystemBarIcons() {
        try {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        } catch (_: Throwable) {
        }
    }
}

@Composable
private fun StudioNavigationBar(
    selectedTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    val palette = LocalLiquidPalette.current

    NavigationBar(
        modifier = Modifier
            .background(palette.bgBottom.copy(alpha = 0.94f))
            .border(width = 0.8.dp, color = palette.glassElevated),
        containerColor = Color.Transparent
    ) {
        StudioTab.entries.forEach { tab ->
            val isSelected = selectedTab == tab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab),
                        contentDescription = tab.title
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.accent,
                    selectedTextColor = palette.accent,
                    indicatorColor = palette.accent.copy(alpha = 0.16f),
                    unselectedIconColor = palette.textSecondary,
                    unselectedTextColor = palette.textSecondary
                )
            )
        }
    }
}

private fun tabIcon(tab: StudioTab): ImageVector = when (tab) {
    StudioTab.BUILD -> Icons.Default.Build
    StudioTab.CONSOLE -> Icons.Default.Terminal
    StudioTab.PROJECTS -> Icons.Default.Folder
    StudioTab.SETTINGS -> Icons.Default.Settings
}

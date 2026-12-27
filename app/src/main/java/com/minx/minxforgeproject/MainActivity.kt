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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.minx.minxforgeproject.model.StudioProject
import com.minx.minxforgeproject.model.StudioTab
import com.minx.minxforgeproject.ui.components.UltraLiquidBackground
import com.minx.minxforgeproject.ui.screens.BuildScreen
import com.minx.minxforgeproject.ui.screens.LiveConsoleScreen
import com.minx.minxforgeproject.ui.screens.ProjectsScreen
import com.minx.minxforgeproject.ui.screens.SettingsScreen
import com.minx.minxforgeproject.ui.screens.SplashScreen
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import com.minx.minxforgeproject.ui.theme.MinxLiquidTheme
import com.minx.minxforgeproject.ui.theme.StudioThemeCatalog
import com.minx.minxforgeproject.ui.theme.StudioThemeState
import com.minx.minxforgeproject.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Paint dark window background immediately to eliminate any white launch flash
        try {
            val initialBg = AndroidColor.parseColor("#050914")
            window.setBackgroundDrawable(ColorDrawable(initialBg))
            window.decorView.setBackgroundColor(initialBg)
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
            applyDarkSystemBars()
        } catch (_: Throwable) {
        }

        super.onCreate(savedInstanceState)

        StudioThemeState.ensureLoaded(applicationContext)
        StudioSoundEngine.ensureLoaded(applicationContext)

        setContent {
            val viewModel: StudioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current

            var showSplash by remember { mutableStateOf(true) }
            var splashReplayKey by remember { mutableIntStateOf(0) }

            // Local float state read ONLY inside UltraLiquidBackground graphicsLayer for 60 FPS glow slider drag
            val liveGlowPreview = remember {
                mutableFloatStateOf(uiState.settings.glowIntensity.coerceIn(0.2f, 1.0f))
            }

            LaunchedEffect(uiState.settings.glowIntensity) {
                val clamped = uiState.settings.glowIntensity.coerceIn(0.2f, 1.0f)
                liveGlowPreview.floatValue = clamped
                StudioThemeState.syncGlowIntensityMemoryOnly(clamped)
            }

            // Trigger replay splash if Settings or any screen requests it via StudioThemeState
            val replayTrigger = StudioThemeState.splashReplayTrigger
            LaunchedEffect(replayTrigger) {
                if (replayTrigger > 0) {
                    splashReplayKey += 1
                    showSplash = true
                }
            }

            val activePreset = remember(uiState.settings.themePresetId) {
                StudioThemeCatalog.findPreset(uiState.settings.themePresetId)
            }

            // Keep window backdrop & light (white) system bar icons locked to active dark theme
            SideEffect {
                try {
                    val bgArgb = Color(activePreset.bgTop).toArgb()
                    window.setBackgroundDrawable(ColorDrawable(bgArgb))
                    window.decorView.setBackgroundColor(bgArgb)
                    applyDarkSystemBars()
                } catch (_: Throwable) {
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(uiState.bannerMessage) {
                val msg = uiState.bannerMessage
                if (!msg.isNullOrBlank()) {
                    try {
                        snackbarHostState.showSnackbar(msg)
                    } catch (_: Throwable) {
                    } finally {
                        viewModel.clearBanner()
                    }
                }
            }

            MinxLiquidTheme(settings = uiState.settings) {
                val palette = LocalLiquidPalette.current
                val transitionDuration = StudioThemeState.animationSettings.uiTransitionSpeed.durationMillis

                Box(modifier = Modifier.fillMaxSize()) {
                    UltraLiquidBackground(
                        glowIntensityProvider = { liveGlowPreview.floatValue }
                    ) {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                            containerColor = Color.Transparent,
                            snackbarHost = {
                                SnackbarHost(hostState = snackbarHostState) { data ->
                                    Snackbar(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .border(
                                                width = 1.dp,
                                                color = palette.accent.copy(alpha = 0.40f),
                                                shape = RoundedCornerShape(14.dp)
                                            ),
                                        containerColor = palette.glassElevated,
                                        contentColor = palette.textPrimary,
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            text = data.visuals.message,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                StudioBottomNavigationBar(
                                    selectedTab = uiState.selectedTab,
                                    onTabSelected = { tab ->
                                        if (tab != uiState.selectedTab) {
                                            StudioSoundEngine.playClick(context)
                                            viewModel.selectTab(tab)
                                        }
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
                                        fadeIn(animationSpec = tween(transitionDuration)) togetherWith
                                            fadeOut(animationSpec = tween(transitionDuration))
                                    },
                                    label = "tab_content"
                                ) { tab ->
                                    when (tab) {
                                        StudioTab.BUILD -> BuildScreen(
                                            buildConfig = uiState.buildConfig,
                                            settings = uiState.settings,
                                            activeModelId = uiState.activeModelId,
                                            isBuilding = uiState.isBuilding,
                                            onUpdateConfig = { transform ->
                                                viewModel.updateBuildConfig(transform)
                                            },
                                            onUpdateSettings = { transform ->
                                                viewModel.updateSettings(persist = true, transform = transform)
                                            },
                                            onBuildClick = {
                                                StudioSoundEngine.playClick(context)
                                                viewModel.startBuild()
                                            }
                                        )

                                        StudioTab.PROJECTS -> ProjectsScreen(
                                            projects = uiState.projects,
                                            isPushingGitHub = uiState.isPushingGitHub,
                                            hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                                            onPushGitHub = { project: StudioProject ->
                                                StudioSoundEngine.playClick(context)
                                                viewModel.pushProjectToGitHub(project)
                                            },
                                            onDeleteProject = { projectId ->
                                                StudioSoundEngine.playClick(context)
                                                viewModel.deleteProject(projectId)
                                            },
                                            onCopyFeedback = { msg ->
                                                StudioSoundEngine.playClick(context)
                                                viewModel.showBanner(msg)
                                            }
                                        )

                                        StudioTab.CONSOLE -> LiveConsoleScreen(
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
                                            onCopyFeedback = { msg ->
                                                StudioSoundEngine.playClick(context)
                                                viewModel.showBanner(msg)
                                            }
                                        )

                                        StudioTab.SETTINGS -> SettingsScreen(
                                            viewModel = viewModel,
                                            onGlowPreviewChange = { previewValue ->
                                                liveGlowPreview.floatValue = previewValue.coerceIn(0.2f, 1.0f)
                                            },
                                            onReplaySplash = {
                                                splashReplayKey += 1
                                                showSplash = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // SplashScreen is completely removed from composition once finished (zero background CPU)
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

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            StudioSoundEngine.release()
        }
    }

    private fun applyDarkSystemBars() {
        try {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        } catch (_: Throwable) {
        }
    }
}

private data class NavTabItem(
    val tab: StudioTab,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun StudioBottomNavigationBar(
    selectedTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit
) {
    val palette = LocalLiquidPalette.current
    val items = remember {
        listOf(
            NavTabItem(StudioTab.BUILD, "Build", Icons.Filled.Build),
            NavTabItem(StudioTab.PROJECTS, "Projects", Icons.Filled.Folder),
            NavTabItem(StudioTab.CONSOLE, "Console", Icons.Filled.Terminal),
            NavTabItem(StudioTab.SETTINGS, "Settings", Icons.Filled.Settings)
        )
    }

    NavigationBar(
        containerColor = palette.glassSurface.copy(alpha = 0.88f),
        tonalElevation = 0.dp,
        modifier = Modifier
            .background(palette.glassSurface.copy(alpha = 0.88f))
            .border(
                width = 1.dp,
                color = palette.accent.copy(alpha = 0.16f)
            )
    ) {
        items.forEach { item ->
            val selected = item.tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = {
                    onTabSelected(item.tab)
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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

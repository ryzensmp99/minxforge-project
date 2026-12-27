package com.minx.minxforgeproject

import android.graphics.Color as AndroidColor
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
        // Pre-warm dark background immediately to eliminate any white launch flash
        try {
            val initialBg = AndroidColor.parseColor("#050914")
            window.decorView.setBackgroundColor(initialBg)
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
            applyDarkSystemBars(initialBg)
        } catch (_: Throwable) {
        }

        super.onCreate(savedInstanceState)

        StudioThemeState.ensureLoaded(applicationContext)
        StudioSoundEngine.ensureLoaded(applicationContext)

        setContent {
            val viewModel: StudioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()

            var showSplash by remember { mutableStateOf(true) }
            var splashReplayKey by remember { mutableIntStateOf(0) }

            // Sync live glow value into GPU-layer-friendly theme state on load / save
            LaunchedEffect(uiState.settings.glowIntensity) {
                StudioThemeState.syncGlowIntensityMemoryOnly(uiState.settings.glowIntensity)
            }

            // Keep dark window background & white status/nav bar icons synced to active preset
            val activePreset = remember(uiState.settings.themePresetId) {
                StudioThemeCatalog.findPreset(uiState.settings.themePresetId)
            }
            SideEffect {
                applyDarkSystemBars(Color(activePreset.bgTop).toArgb())
            }

            // Listen for Settings "Replay Logo" requests
            val replayRequest = StudioThemeState.replaySplashRequest
            LaunchedEffect(replayRequest) {
                if (replayRequest > 0) {
                    splashReplayKey = replayRequest
                    showSplash = true
                }
            }

            MinxLiquidTheme(settings = uiState.settings) {
                if (showSplash) {
                    SplashScreen(
                        replayKey = splashReplayKey,
                        onFinished = { showSplash = false }
                    )
                } else {
                    MinxStudioScaffold(
                        viewModel = viewModel,
                        onReplayLogo = {
                            splashReplayKey += 1
                            showSplash = true
                        }
                    )
                }
            }
        }
    }

    private fun applyDarkSystemBars(backgroundArgb: Int) {
        try {
            window.decorView.setBackgroundColor(backgroundArgb)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        } catch (_: Throwable) {
        }
    }
}

@Composable
private fun MinxStudioScaffold(
    viewModel: StudioViewModel,
    onReplayLogo: () -> Unit
) {
    val context = LocalContext.current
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

    UltraLiquidBackground(
        glowIntensityProvider = { StudioThemeState.glowIntensity }
    ) {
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
                        actionColor = palette.accent,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    modifier = Modifier
                        .background(palette.bgTop.copy(alpha = 0.88f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                        .navigationBarsPadding(),
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    StudioTab.entries.forEach { tab ->
                        val selected = uiState.selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    StudioSoundEngine.playClick(context)
                                    viewModel.selectTab(tab)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = iconForTab(tab),
                                    contentDescription = labelForTab(tab)
                                )
                            },
                            label = {
                                Text(
                                    text = labelForTab(tab),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                indicatorColor = palette.liquidButton.copy(alpha = 0.28f),
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val transitionMs = StudioThemeState.animationSettings.uiTransitionSpeed.durationMillis
                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(transitionMs)) togetherWith
                            fadeOut(animationSpec = tween(transitionMs))
                    },
                    label = "studio_tab_transition"
                ) { tab ->
                    when (tab.name) {
                        "BUILD" -> BuildScreen(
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
                                invokeNoArg(viewModel, "startBuild", "buildProject", "runBuild", "triggerBuild", "generateProject")
                            }
                        )

                        "CONSOLE" -> LiveConsoleScreen(
                            logs = uiState.logs,
                            activeModelId = uiState.activeModelId,
                            smartFallbackEnabled = uiState.settings.smartFallbackEnabled,
                            isBuilding = uiState.isBuilding,
                            buildProgress = uiState.buildProgress,
                            buildStatusText = uiState.buildStatusText,
                            onClearLogs = {
                                StudioSoundEngine.playClick(context)
                                invokeNoArg(viewModel, "clearLogs", "clearConsole", "clearConsoleLogs")
                            },
                            onCopyFeedback = { msg ->
                                StudioSoundEngine.playClick(context)
                                viewModel.showBanner(msg)
                            }
                        )

                        "PROJECTS" -> ProjectsScreen(
                            projects = uiState.projects,
                            isPushingGitHub = uiState.isPushingGitHub,
                            hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                            onPushGitHub = { project: StudioProject ->
                                StudioSoundEngine.playClick(context)
                                invokeOneArg(viewModel, project, "pushProjectToGitHub", "pushToGitHub", "pushGitHub", "uploadToGitHub")
                            },
                            onDeleteProject = { projectId: String ->
                                StudioSoundEngine.playClick(context)
                                invokeOneArg(viewModel, projectId, "deleteProject", "removeProject")
                            },
                            onCopyFeedback = { msg ->
                                StudioSoundEngine.playClick(context)
                                viewModel.showBanner(msg)
                            }
                        )

                        "SETTINGS" -> SettingsScreen(
                            viewModel = viewModel,
                            onReplayLogo = onReplayLogo
                        )

                        else -> BuildScreen(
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
                                invokeNoArg(viewModel, "startBuild", "buildProject", "runBuild", "triggerBuild", "generateProject")
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun iconForTab(tab: StudioTab): ImageVector {
    return when (tab.name) {
        "BUILD" -> Icons.Default.Build
        "CONSOLE" -> Icons.Default.Terminal
        "PROJECTS" -> Icons.Default.Folder
        "SETTINGS" -> Icons.Default.Settings
        else -> Icons.Default.Build
    }
}

private fun labelForTab(tab: StudioTab): String {
    return when (tab.name) {
        "BUILD" -> "Build"
        "CONSOLE" -> "Console"
        "PROJECTS" -> "Projects"
        "SETTINGS" -> "Settings"
        else -> tab.name.lowercase().replaceFirstChar { it.uppercase() }
    }
}

private fun invokeNoArg(target: Any, vararg names: String) {
    for (name in names) {
        try {
            val method = target.javaClass.methods.firstOrNull { it.name == name && it.parameterCount == 0 }
            if (method != null) {
                method.invoke(target)
                return
            }
        } catch (_: Throwable) {
        }
    }
}

private fun invokeOneArg(target: Any, arg: Any, vararg names: String) {
    for (name in names) {
        try {
            val method = target.javaClass.methods.firstOrNull {
                it.name == name && it.parameterCount == 1 && it.parameterTypes[0].isAssignableFrom(arg.javaClass)
            }
            if (method != null) {
                method.invoke(target, arg)
                return
            }
        } catch (_: Throwable) {
        }
    }
}

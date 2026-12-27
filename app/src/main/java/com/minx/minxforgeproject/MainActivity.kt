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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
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
            val studioViewModel: StudioViewModel = viewModel()
            val uiState by studioViewModel.uiState.collectAsState()

            MinxLiquidTheme(settings = uiState.settings) {
                MinxStudioRoot(
                    viewModel = studioViewModel,
                    onUpdateWindowBackground = { colorArgb ->
                        try {
                            window.setBackgroundDrawable(ColorDrawable(colorArgb))
                            window.decorView.setBackgroundColor(colorArgb)
                            applyLightSystemBarIcons()
                        } catch (_: Throwable) {
                        }
                    }
                )
            }
        }
    }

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
private fun MinxStudioRoot(
    viewModel: StudioViewModel,
    onUpdateWindowBackground: (Int) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var splashReplayKey by remember { mutableIntStateOf(0) }

    val bgTopArgb = palette.bgTop.toArgb()
    SideEffect {
        onUpdateWindowBackground(bgTopArgb)
    }

    LaunchedEffect(uiState.bannerMessage) {
        val message = uiState.bannerMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            invokeViewModelNoArg(
                viewModel,
                listOf("clearBanner", "clearBannerMessage", "dismissBanner", "clearMessage", "consumeBanner")
            )
        }
    }

    val showFeedback: (String) -> Unit = { message ->
        val handled = invokeViewModelOneArg(
            viewModel,
            listOf("showBanner", "setBanner", "showMessage", "postBanner", "notifyUser", "showSnackbar", "setMessage", "emitBanner"),
            message
        )
        if (!handled) {
            scope.launch {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 320)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 280))
        },
        label = "splash_transition"
    ) { isSplashVisible ->
        if (isSplashVisible) {
            SplashScreen(
                replayKey = splashReplayKey,
                onFinished = { showSplash = false }
            )
        } else {
            UltraLiquidBackground {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = palette.glassElevated,
                                contentColor = palette.textPrimary,
                                actionColor = palette.accent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.border(
                                    width = 1.dp,
                                    color = palette.accent.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            )
                        }
                    },
                    bottomBar = {
                        StudioBottomNavigationBar(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = { tab ->
                                StudioSoundEngine.playClick(context)
                                viewModel.selectTab(tab)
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
                                fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                                    fadeOut(animationSpec = tween(durationMillis = 160))
                            },
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                StudioTab.BUILD -> {
                                    BuildScreen(
                                        buildConfig = uiState.buildConfig,
                                        settings = uiState.settings,
                                        activeModelId = uiState.activeModelId,
                                        isBuilding = uiState.isBuilding,
                                        onUpdateConfig = { transform ->
                                            invokeViewModelOneArg(
                                                viewModel,
                                                listOf("updateBuildConfig", "updateConfig", "editBuildConfig", "setBuildConfig", "modifyBuildConfig"),
                                                transform
                                            )
                                        },
                                        onUpdateSettings = { transform ->
                                            invokeViewModelOneArg(
                                                viewModel,
                                                listOf("updateSettings", "editSettings", "setSettings", "modifySettings"),
                                                transform
                                            )
                                        },
                                        onBuildClick = {
                                            StudioSoundEngine.playClick(context)
                                            invokeViewModelNoArg(
                                                viewModel,
                                                listOf("startBuild", "triggerBuild", "runBuild", "buildProject", "generateProject", "startGeneration", "build")
                                            )
                                            viewModel.selectTab(StudioTab.LIVE)
                                        }
                                    )
                                }

                                StudioTab.LIVE -> {
                                    LiveConsoleScreen(
                                        logs = uiState.logs,
                                        activeModelId = uiState.activeModelId,
                                        smartFallbackEnabled = uiState.settings.smartFallbackEnabled,
                                        isBuilding = uiState.isBuilding,
                                        buildProgress = uiState.buildProgress,
                                        buildStatusText = uiState.buildStatusText,
                                        onClearLogs = {
                                            StudioSoundEngine.playClick(context)
                                            invokeViewModelNoArg(
                                                viewModel,
                                                listOf("clearLogs", "clearConsole", "clearConsoleLogs", "resetLogs")
                                            )
                                        },
                                        onCopyFeedback = showFeedback
                                    )
                                }

                                StudioTab.PROJECTS -> {
                                    ProjectsScreen(
                                        projects = uiState.projects,
                                        isPushingGitHub = uiState.isPushingGitHub,
                                        hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                                        onPushGitHub = { project ->
                                            StudioSoundEngine.playClick(context)
                                            invokeViewModelOneArg(
                                                viewModel,
                                                listOf("pushProjectToGitHub", "pushToGitHub", "pushProject", "uploadToGitHub", "exportToGitHub"),
                                                project
                                            )
                                        },
                                        onDeleteProject = { projectId ->
                                            StudioSoundEngine.playClick(context)
                                            invokeViewModelOneArg(
                                                viewModel,
                                                listOf("deleteProject", "removeProject"),
                                                projectId
                                            )
                                        },
                                        onCopyFeedback = showFeedback
                                    )
                                }

                                StudioTab.SETTINGS -> {
                                    SettingsScreen(viewModel = viewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBottomNavigationBar(
    selectedTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    val palette = LocalLiquidPalette.current
    val navShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

    Box(
        modifier = Modifier
            .clip(navShape)
            .background(palette.glassElevated.copy(alpha = 0.90f))
            .border(
                width = 1.dp,
                color = palette.accent.copy(alpha = 0.16f),
                shape = navShape
            )
            .navigationBarsPadding()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            contentColor = palette.textPrimary,
            tonalElevation = 0.dp
        ) {
            StudioTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val title = tabTitle(tab)
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = tabIcon(tab),
                            contentDescription = title
                        )
                    },
                    label = {
                        Text(
                            text = title,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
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
}

private fun tabTitle(tab: StudioTab): String = when (tab.name) {
    "BUILD" -> "Build"
    "LIVE" -> "Live"
    "PROJECTS" -> "Projects"
    "SETTINGS" -> "Settings"
    else -> tab.name.lowercase().replaceFirstChar { it.uppercase() }
}

private fun tabIcon(tab: StudioTab): ImageVector = when (tab) {
    StudioTab.BUILD -> Icons.Filled.Build
    StudioTab.LIVE -> Icons.Filled.Terminal
    StudioTab.PROJECTS -> Icons.Filled.Folder
    StudioTab.SETTINGS -> Icons.Filled.Settings
}

private fun invokeViewModelNoArg(
    viewModel: StudioViewModel,
    candidateNames: List<String>
): Boolean {
    return try {
        val method = viewModel.javaClass.methods.firstOrNull {
            it.name in candidateNames && it.parameterTypes.isEmpty()
        }
        if (method != null) {
            method.invoke(viewModel)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }
}

private fun invokeViewModelOneArg(
    viewModel: StudioViewModel,
    candidateNames: List<String>,
    arg: Any
): Boolean {
    return try {
        val method = viewModel.javaClass.methods.firstOrNull { m ->
            m.name in candidateNames &&
                m.parameterTypes.size == 1 &&
                m.parameterTypes[0].isAssignableFrom(arg.javaClass)
        }
        if (method != null) {
            method.invoke(viewModel, arg)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }
}

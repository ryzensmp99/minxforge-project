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
fun MinxStudioRoot(
    viewModel: StudioViewModel,
    onUpdateWindowBackground: (Int) -> Unit
) {
    val palette = LocalLiquidPalette.current
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(palette.bgTop) {
        onUpdateWindowBackground(palette.bgTop.toArgb())
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (!msg.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearBanner()
            }
        }
    }

    UltraLiquidBackground {
        if (showSplash) {
            SplashScreen(onFinished = { showSplash = false })
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) {
                        Snackbar(
                            snackbarData = it,
                            containerColor = palette.glassElevated,
                            contentColor = palette.textPrimary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                bottomBar = {
                    StudioBottomNavBar(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = { tab ->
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
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                        },
                        label = "tab_transition"
                    ) { tab ->
                        when (tab) {
                            StudioTab.BUILD -> {
                                BuildScreen(
                                    buildConfig = uiState.buildConfig,
                                    settings = uiState.settings,
                                    activeModelId = uiState.activeModelId,
                                    isBuilding = uiState.isBuilding,
                                    onUpdateConfig = { transform -> viewModel.updateBuildConfig(transform) },
                                    onUpdateSettings = { transform -> viewModel.updateSettings(persist = true, transform) },
                                    onExitUpdateMode = { viewModel.exitUpdateMode() },
                                    onBuildClick = { viewModel.startBuild() }
                                )
                            }
                            StudioTab.PROJECTS -> {
                                ProjectsScreen(
                                    projects = uiState.projects,
                                    isPushingGitHub = uiState.isPushingGitHub,
                                    hasGitHubPat = uiState.settings.githubPat.isNotBlank(),
                                    onPushGitHub = { project -> viewModel.pushProjectToGitHub(project) },
                                    onDeleteProject = { id -> viewModel.deleteProject(id) },
                                    onEnterUpdateMode = { project -> viewModel.enterUpdateMode(project) },
                                    onCopyFeedback = { msg -> viewModel.showBanner(msg) }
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
                                    onClearLogs = { viewModel.clearLogs() },
                                    onCopyFeedback = { msg -> viewModel.showBanner(msg) }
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

@Composable
fun StudioBottomNavBar(
    selectedTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit
) {
    val palette = LocalLiquidPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.glassElevated.copy(alpha = 0.90f))
            .border(1.dp, palette.accent.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            listOf(
                StudioTab.BUILD to Icons.Default.Build,
                StudioTab.PROJECTS to Icons.Default.Folder,
                StudioTab.LIVE to Icons.Default.Terminal,
                StudioTab.SETTINGS to Icons.Default.Settings
            ).forEach { (tab, icon) ->
                val selected = tab == selectedTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onTabSelected(tab) },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.accent,
                        unselectedIconColor = palette.textSecondary.copy(alpha = 0.6f),
                        selectedTextColor = palette.accent,
                        unselectedTextColor = palette.textSecondary.copy(alpha = 0.6f),
                        indicatorColor = palette.accent.copy(alpha = 0.15f)
                    )
                )
            }
        }
    }
}

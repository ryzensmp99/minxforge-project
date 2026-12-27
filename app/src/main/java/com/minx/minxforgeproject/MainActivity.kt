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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
        StudioSoundEngine.playStartupChime(applicationContext)

        setContent {
            MinxLiquidTheme {
                MainAppScreen()
            }
        }
    }

    private fun applyLightSystemBarIcons() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
}

@Composable
fun MainAppScreen() {
    val context = LocalContext.current
    val viewModel: StudioViewModel = viewModel()
    val palette = LocalLiquidPalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(StudioTab.BUILD) }

    val settings by viewModel.settings.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val isBuilding by viewModel.isBuilding.collectAsState()
    val buildProgress by viewModel.buildProgress.collectAsState()
    val buildStatusText by viewModel.buildStatusText.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()

    if (showSplash) {
        SplashScreen(onDismiss = { showSplash = false })
        return
    }

    val showFeedback: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    UltraLiquidBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                val navItems: List<Pair<StudioTab, ImageVector>> = listOf(
                    StudioTab.BUILD to Icons.Filled.Build,
                    StudioTab.PROJECTS to Icons.Filled.Folder,
                    StudioTab.LIVE to Icons.Filled.Terminal,
                    StudioTab.SETTINGS to Icons.Filled.Settings
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.glassSurface)
                        .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        for ((tab, icon) in navItems) {
                            val isSelected = currentTab == tab || (tab == StudioTab.LIVE && currentTab == StudioTab.CONSOLE)
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    StudioSoundEngine.playClick(context)
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = if (isSelected) palette.accent else palette.textSecondary
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) palette.accent else palette.textSecondary
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = palette.accent.copy(alpha = 0.18f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                    },
                    label = "tab_switch"
                ) { targetTab ->
                    when (targetTab) {
                        StudioTab.BUILD -> {
                            BuildScreen()
                        }
                        StudioTab.PROJECTS -> {
                            ProjectsScreen()
                        }
                        StudioTab.CONSOLE, StudioTab.LIVE -> {
                            LiveConsoleScreen(
                                logs = logs,
                                activeModelId = activeModelId,
                                smartFallbackEnabled = settings.smartFallbackEnabled,
                                isBuilding = isBuilding,
                                buildProgress = buildProgress,
                                buildStatusText = buildStatusText,
                                onClearLogs = { viewModel.clearLogs() },
                                onCopyFeedback = showFeedback
                            )
                        }
                        StudioTab.SETTINGS -> {
                            SettingsScreen()
                        }
                    }
                }
            }
        }
    }
}

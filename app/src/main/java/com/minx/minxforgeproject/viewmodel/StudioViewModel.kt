package com.minx.minxforgeproject.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minx.minxforgeproject.MinxStudioApp
import com.minx.minxforgeproject.data.ProjectRepository
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.model.BuildConfigState
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LiquidThemePreset
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.StudioProject
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.StudioTab
import com.minx.minxforgeproject.network.GeminiClient
import com.minx.minxforgeproject.network.GitHubClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudioUiState(
    val selectedTab: StudioTab = StudioTab.BUILD,
    val settings: StudioSettings = StudioSettings(),
    val buildConfig: BuildConfigState = BuildConfigState(),
    val projects: List<StudioProject> = emptyList(),
    val logs: List<ConsoleLogEntry> = emptyList(),
    val activeModelId: String = GeminiModelCatalog.DEFAULT_MODEL_ID,
    val isBuilding: Boolean = false,
    val buildProgress: Float = 0f,
    val buildStatusText: String = "Idle",
    val isTestingKey: Boolean = false,
    val isPushingGitHub: Boolean = false,
    val bannerMessage: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = StudioPreferences(application)
    private val repository = ProjectRepository(application)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        safeInitialize()
    }

    private fun safeInitialize() {
        try {
            val savedSettings = preferences.loadSettings()
            val savedProjects = repository.loadProjects()
            _uiState.update {
                it.copy(
                    settings = savedSettings,
                    projects = savedProjects,
                    activeModelId = savedSettings.defaultModelId
                )
            }
            appendLog(LogLevel.INFO, "Minx AI Studio initialized safely.")
            appendLog(
                LogLevel.MODEL,
                "Default model: ${savedSettings.defaultModelId} | Smart Fallback: ${if (savedSettings.smartFallbackEnabled) "ON" else "OFF"}"
            )
            appendLog(
                LogLevel.INFO,
                "Loaded ${savedProjects.size} workspace project(s). Fallback chain has ${GeminiModelCatalog.priorityList.size} models."
            )

            val crashPrefs = getApplication<Application>()
                .getSharedPreferences(MinxStudioApp.CRASH_PREFS, android.content.Context.MODE_PRIVATE)
            val lastCrash = crashPrefs.getString(MinxStudioApp.KEY_LAST_CRASH, null)
            if (!lastCrash.isNullOrBlank()) {
                appendLog(LogLevel.WARN, "Recovered from prior session error: $lastCrash")
                crashPrefs.edit().remove(MinxStudioApp.KEY_LAST_CRASH).apply()
            }
        } catch (e: Throwable) {
            appendLog(LogLevel.ERROR, "Startup guard caught: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun updateBuildConfig(transform: (BuildConfigState) -> BuildConfigState) {
        _uiState.update { state ->
            state.copy(buildConfig = transform(state.buildConfig))
        }
    }

    fun updateSettings(transform: (StudioSettings) -> StudioSettings, persistNow: Boolean = true) {
        val updated = transform(_uiState.value.settings)
        _uiState.update {
            it.copy(
                settings = updated,
                activeModelId = updated.defaultModelId
            )
        }
        if (persistNow) {
            preferences.saveSettings(updated)
        }
    }

    fun applyThemePreset(preset: LiquidThemePreset) {
        updateSettings {
            it.copy(
                themePresetId = preset.id,
                accentColorHex = preset.accentColor,
                liquidButtonColorHex = preset.liquidButtonColor
            )
        }
        appendLog(LogLevel.INFO, "Applied theme preset: ${preset.name}")
    }

    fun saveSettingsExplicitly() {
        val ok = preferences.saveSettings(_uiState.value.settings)
        val msg = if (ok) "Settings saved safely to device storage." else "Could not persist settings."
        appendLog(if (ok) LogLevel.SUCCESS else LogLevel.ERROR, msg)
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    fun resetSettingsToDefault() {
        val defaults = preferences.resetSettings()
        _uiState.update {
            it.copy(
                settings = defaults,
                activeModelId = defaults.defaultModelId,
                bannerMessage = "Settings restored to factory defaults."
            )
        }
        appendLog(LogLevel.WARN, "Settings reset to defaults (Smart Fallback ON, gemini-4-helium).")
    }

    fun testGeminiConnection() {
        val current = _uiState.value
        if (current.isTestingKey) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingKey = true) }
            try {
                val result = GeminiClient.testConnection(
                    apiKey = current.settings.geminiApiKey,
                    preferredModelId = current.settings.defaultModelId,
                    smartFallback = current.settings.smartFallbackEnabled,
                    onLog = { level, msg -> appendLog(level, msg) }
                )
                _uiState.update {
                    it.copy(
                        isTestingKey = false,
                        activeModelId = result.modelUsed,
                        bannerMessage = if (result.success) "Gemini OK: ${result.modelUsed}" else "Test failed: ${result.message}"
                    )
                }
            } catch (e: Throwable) {
                appendLog(LogLevel.ERROR, "Connection test error: ${e.message}")
                _uiState.update {
                    it.copy(
                        isTestingKey = false,
                        bannerMessage = "Test error: ${e.message ?: "Unknown"}"
                    )
                }
            }
        }
    }

    fun startBuild() {
        val snapshot = _uiState.value
        if (snapshot.isBuilding) return
        val cfg = snapshot.buildConfig
        val settings = snapshot.settings
        val safeName = cfg.projectName.trim().ifBlank { "minxforge-project" }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBuilding = true,
                    buildProgress = 0.08f,
                    buildStatusText = "Preparing ${cfg.mode.label} blueprint...",
                    selectedTab = StudioTab.LIVE
                )
            }

            try {
                val targetSummary = formatTargetLabel(cfg)
                val engineeredPrompt = buildEngineeredPrompt(cfg, safeName)
                appendLog(LogLevel.INFO, "=== BUILD START: $safeName (${cfg.mode.label}) ===")
                appendLog(LogLevel.INFO, "Target: $targetSummary")
                appendLog(
                    LogLevel.MODEL,
                    "Preferred: ${settings.defaultModelId} | Fallback: ${if (settings.smartFallbackEnabled) "AUTO" else "LOCKED"}"
                )

                delay(220)
                _uiState.update { it.copy(buildProgress = 0.25f, buildStatusText = "Dispatching to Gemini engine...") }

                val project: StudioProject = if (settings.geminiApiKey.isBlank()) {
                    appendLog(
                        LogLevel.WARN,
                        "No Gemini API key detected. Generating rich offline scaffold blueprint instead."
                    )
                    delay(450)
                    _uiState.update { it.copy(buildProgress = 0.72f, buildStatusText = "Synthesizing offline scaffold files...") }
                    delay(350)
                    val scaffoldFiles = buildOfflineScaffold(cfg, safeName)
                    StudioProject(
                        name = safeName,
                        mode = cfg.mode,
                        summary = "Offline scaffold for ${cfg.mode.label} ($targetSummary). Add your Gemini API key in Settings for full AI code synthesis.",
                        targetLabel = targetSummary,
                        modelUsed = settings.defaultModelId,
                        files = scaffoldFiles,
                        usedDemoMode = true
                    )
                } else {
                    val genResult = GeminiClient.generateProject(
                        apiKey = settings.geminiApiKey,
                        preferredModelId = settings.defaultModelId,
                        smartFallback = settings.smartFallbackEnabled,
                        prompt = engineeredPrompt,
                        onModelActive = { modelId ->
                            _uiState.update {
                                it.copy(
                                    activeModelId = modelId,
                                    buildProgress = (it.buildProgress + 0.14f).coerceAtMost(0.86f),
                                    buildStatusText = "Generating with $modelId..."
                                )
                            }
                        },
                        onLog = { level, msg -> appendLog(level, msg) }
                    )

                    if (genResult.success) {
                        StudioProject(
                            name = safeName,
                            mode = cfg.mode,
                            summary = cfg.prompt.trim().ifBlank { "AI-generated ${cfg.mode.label} project for $targetSummary" },
                            targetLabel = targetSummary,
                            modelUsed = genResult.modelUsed,
                            files = genResult.files,
                            usedDemoMode = false
                        )
                    } else {
                        appendLog(
                            LogLevel.WARN,
                            "API generation did not complete (${genResult.errorMessage}). Saving resilient fallback scaffold."
                        )
                        StudioProject(
                            name = safeName,
                            mode = cfg.mode,
                            summary = "Fallback blueprint (${genResult.errorMessage ?: "API unavailable"}).",
                            targetLabel = targetSummary,
                            modelUsed = genResult.modelUsed,
                            files = buildOfflineScaffold(cfg, safeName),
                            usedDemoMode = true
                        )
                    }
                }

                val updatedProjects = listOf(project) + _uiState.value.projects
                repository.saveProjects(updatedProjects)
                appendLog(
                    LogLevel.SUCCESS,
                    "Saved '${project.name}' (${project.files.size} files) via ${project.modelUsed}"
                )
                appendLog(LogLevel.INFO, "=== BUILD COMPLETE ===")

                _uiState.update {
                    it.copy(
                        projects = updatedProjects,
                        isBuilding = false,
                        buildProgress = 1f,
                        buildStatusText = "Completed: ${project.name}",
                        bannerMessage = if (project.usedDemoMode) {
                            "Saved scaffold '${project.name}' (open Projects tab)."
                        } else {
                            "Generated '${project.name}' via ${project.modelUsed}!"
                        }
                    )
                }
            } catch (e: Throwable) {
                appendLog(LogLevel.ERROR, "Build failed safely: ${e.message ?: e.javaClass.simpleName}")
                _uiState.update {
                    it.copy(
                        isBuilding = false,
                        buildProgress = 0f,
                        buildStatusText = "Build error caught safely",
                        bannerMessage = "Build error: ${e.message ?: "Unknown"}"
                    )
                }
            }
        }
    }

    fun deleteProject(projectId: String) {
        try {
            val updated = _uiState.value.projects.filterNot { it.id == projectId }
            repository.saveProjects(updated)
            _uiState.update {
                it.copy(
                    projects = updated,
                    bannerMessage = "Project removed from workspace."
                )
            }
            appendLog(LogLevel.INFO, "Deleted project $projectId")
        } catch (e: Throwable) {
            appendLog(LogLevel.ERROR, "Failed to delete project: ${e.message}")
        }
    }

    fun pushProjectToGitHub(project: StudioProject) {
        val state = _uiState.value
        if (state.isPushingGitHub) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPushingGitHub = true) }
            try {
                val result = GitHubClient.pushProject(
                    token = state.settings.githubPat,
                    preferredUsername = state.settings.githubUsername,
                    project = project,
                    onLog = { level, msg -> appendLog(level, msg) }
                )
                appendLog(
                    if (result.success) LogLevel.SUCCESS else LogLevel.ERROR,
                    result.message
                )
                _uiState.update {
                    it.copy(
                        isPushingGitHub = false,
                        bannerMessage = result.message
                    )
                }
            } catch (e: Throwable) {
                appendLog(LogLevel.ERROR, "GitHub push failed: ${e.message}")
                _uiState.update {
                    it.copy(
                        isPushingGitHub = false,
                        bannerMessage = "GitHub error: ${e.message}"
                    )
                }
            }
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
        appendLog(LogLevel.INFO, "Console cleared.")
    }

    fun appendLog(level: LogLevel, message: String) {
        try {
            val entry = ConsoleLogEntry(
                timestamp = timeFormat.format(Date()),
                level = level,
                message = message
            )
            _uiState.update { state ->
                state.copy(logs = (state.logs + entry).takeLast(250))
            }
        } catch (_: Throwable) {
        }
    }

    private fun formatTargetLabel(cfg: BuildConfigState): String {
        return when (cfg.mode) {
            BuildMode.PLUGIN -> {
                val legacy = if (cfg.legacyViaVersionSupport) " • ViaVersion Safe" else ""
                "${cfg.pluginPlatform} • ${cfg.pluginVersion} • ${cfg.pluginJavaVersion}$legacy"
            }
            BuildMode.MOD -> "${cfg.modLoader} • ${cfg.modVersion} • ${cfg.modJavaVersion}"
            BuildMode.APP -> cfg.appTarget
            BuildMode.SCRIPT -> "install.sh • ${cfg.scriptType}"
            BuildMode.LAUNCHER -> "${cfg.launcherEditionName} • ${cfg.launcherEngine} • ${cfg.launcherVersion} • ${cfg.launcherJavaVersion}"
        }
    }

    private fun buildEngineeredPrompt(cfg: BuildConfigState, name: String): String {
        val userSpec = cfg.prompt.trim().ifBlank {
            "Create a complete, production-ready, error-free project with clean architecture and zero TODOs."
        }
        val modeDetails = when (cfg.mode) {
            BuildMode.PLUGIN -> """
                Mode: Minecraft Server Plugin
                Platform: ${cfg.pluginPlatform}
                Target Version: ${cfg.pluginVersion}
                Java Version: ${cfg.pluginJavaVersion}
                Old Version Support (Legacy / ViaVersion-friendly): ${cfg.legacyViaVersionSupport}
                Include plugin.yml/velocity-plugin.json, pom.xml or build.gradle.kts, and .github/workflows/build.yml.
            """.trimIndent()
            BuildMode.MOD -> """
                Mode: Minecraft Mod
                Loader: ${cfg.modLoader}
                Target Version: ${cfg.modVersion}
                Java Version: ${cfg.modJavaVersion}
                Include loader metadata (fabric.mod.json / mods.toml / neoforge.mods.toml / quilt.mod.json) and Gradle build files.
            """.trimIndent()
            BuildMode.APP -> """
                Mode: Mobile Application
                Target Type: ${cfg.appTarget}
                Glassmorphic Liquid UI: ${cfg.appIncludeGlassUi}
                Offline Safe Caching: ${cfg.appIncludeOfflineCache}
                Include Android Jetpack Compose Material 3 source files and GitHub Actions APK workflow.
            """.trimIndent()
            BuildMode.SCRIPT -> """
                Mode: Automation Shell Script (install.sh)
                Script Category: ${cfg.scriptType}
                Systemd Service Support: ${cfg.scriptIncludeSystemd}
                Auto-Restart / Keepalive: ${cfg.scriptIncludeAutoRestart}
                Output a safe, idempotent install.sh with strict error handling.
            """.trimIndent()
            BuildMode.LAUNCHER -> """
                Mode: Custom Standalone Minecraft Launcher (My Edition)
                Edition Name: ${cfg.launcherEditionName}
                Base Engine: ${cfg.launcherEngine}
                Version Target: ${cfg.launcherVersion}
                Java Runtime: ${cfg.launcherJavaVersion}
                Authentication Mode: ${cfg.launcherAuthMode}
                JVM Flags Preset: ${cfg.launcherJvmPreset}
                Auto-Updater: ${cfg.launcherAutoUpdater}
                Bundled Performance Mods: ${cfg.launcherBundledMods}
                Custom Branding/Theme: ${cfg.launcherCustomTheme}
            """.trimIndent()
        }

        return """
            You are MinxForge AI inside Minx-AI-Studio.
            Generate a complete, compilable project named "$name".
            $modeDetails
            User Requirements:
            $userSpec

            Return ONLY valid JSON with this exact shape:
            {"files":[{"path":"relative/path","content":"full file content"}]}
        """.trimIndent()
    }

    private fun buildOfflineScaffold(cfg: BuildConfigState, name: String): List<GeneratedFile> {
        val safePkg = name.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "minxproject" }
        return when (cfg.mode) {
            BuildMode.PLUGIN -> listOf(
                GeneratedFile(
                    path = "src/main/resources/plugin.yml",
                    content = "name: ${name.replace("-", "")}\nversion: 1.0.0\nmain: com.minx.$safePkg.MainPlugin\napi-version: '1.21'\n" +
                        (if (cfg.legacyViaVersionSupport) "softdepend: [ViaVersion, ViaBackwards]\n" else "") +
                        "description: Built with Minx AI Studio for ${cfg.pluginPlatform} (${cfg.pluginVersion})\n"
                ),
                GeneratedFile(
                    path = "src/main/java/com/minx/$safePkg/MainPlugin.java",
                    content = "package com.minx.$safePkg;\n\nimport org.bukkit.plugin.java.JavaPlugin;\n\npublic final class MainPlugin extends JavaPlugin {\n    @Override\n    public void onEnable() {\n        getLogger().info(\"[$name] Enabled on ${cfg.pluginPlatform} | ${cfg.pluginVersion} | ${cfg.pluginJavaVersion}\");\n    }\n}\n"
                ),
                GeneratedFile(
                    path = "build.gradle.kts",
                    content = "plugins { java }\njava { toolchain.languageVersion.set(JavaLanguageVersion.of(${cfg.pluginJavaVersion.filter { it.isDigit() }})) }\n"
                )
            )
            BuildMode.MOD -> listOf(
                GeneratedFile(
                    path = "src/main/resources/fabric.mod.json",
                    content = "{\n  \"schemaVersion\": 1,\n  \"id\": \"$safePkg\",\n  \"version\": \"1.0.0\",\n  \"name\": \"$name\",\n  \"description\": \"${cfg.modLoader} mod for ${cfg.modVersion}\",\n  \"depends\": { \"minecraft\": \">=1.21.1\" }\n}\n"
                ),
                GeneratedFile(
                    path = "README.md",
                    content = "# $name\nLoader: ${cfg.modLoader}\nVersion: ${cfg.modVersion}\nJava: ${cfg.modJavaVersion}\n"
                )
            )
            BuildMode.APP -> listOf(
                GeneratedFile(
                    path = "app/build.gradle.kts",
                    content = "// Target: ${cfg.appTarget}\n// Glass UI: ${cfg.appIncludeGlassUi}\n// Offline Cache: ${cfg.appIncludeOfflineCache}\n"
                ),
                GeneratedFile(
                    path = "README.md",
                    content = "# $name (${cfg.appTarget})\nGenerated with Minx AI Studio.\n"
                )
            )
            BuildMode.SCRIPT -> listOf(
                GeneratedFile(
                    path = "install.sh",
                    content = "#!/usr/bin/env bash\nset -euo pipefail\necho \"[Minx AI Studio] Running ${cfg.scriptType} setup for $name\"\n# Systemd: ${cfg.scriptIncludeSystemd}\n# Keepalive: ${cfg.scriptIncludeAutoRestart}\n"
                )
            )
            BuildMode.LAUNCHER -> listOf(
                GeneratedFile(
                    path = "edition-config.json",
                    content = "{\n  \"editionName\": \"${cfg.launcherEditionName}\",\n  \"engine\": \"${cfg.launcherEngine}\",\n  \"version\": \"${cfg.launcherVersion}\",\n  \"java\": \"${cfg.launcherJavaVersion}\",\n  \"auth\": \"${cfg.launcherAuthMode}\",\n  \"jvmPreset\": \"${cfg.launcherJvmPreset}\",\n  \"autoUpdater\": ${cfg.launcherAutoUpdater},\n  \"bundledMods\": ${cfg.launcherBundledMods},\n  \"customTheme\": ${cfg.launcherCustomTheme}\n}\n"
                ),
                GeneratedFile(
                    path = "README.md",
                    content = "# ${cfg.launcherEditionName}\nStandalone custom Minecraft edition scaffold generated by Minx AI Studio.\n"
                )
            )
        }
    }
}

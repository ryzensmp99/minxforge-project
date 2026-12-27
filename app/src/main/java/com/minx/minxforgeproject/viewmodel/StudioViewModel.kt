package com.minx.minxforgeproject.viewmodel

import android.app.Application
import android.content.Context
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
import java.util.UUID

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
                .getSharedPreferences(MinxStudioApp.CRASH_PREFS, Context.MODE_PRIVATE)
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

    fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun updateBuildConfig(transform: (BuildConfigState) -> BuildConfigState) {
        _uiState.update { current ->
            current.copy(buildConfig = transform(current.buildConfig))
        }
    }

    fun updateSettings(
        persist: Boolean = true,
        transform: (StudioSettings) -> StudioSettings
    ) {
        var updatedSettings: StudioSettings? = null
        _uiState.update { current ->
            val next = transform(current.settings)
            updatedSettings = next
            val nextActive = if (next.defaultModelId != current.settings.defaultModelId) {
                next.defaultModelId
            } else {
                current.activeModelId
            }
            current.copy(settings = next, activeModelId = nextActive)
        }
        if (persist) {
            updatedSettings?.let { preferences.saveSettings(it) }
        }
    }

    fun applyThemePreset(preset: LiquidThemePreset) {
        updateSettings(persist = true) { current ->
            current.copy(
                themePresetId = preset.id,
                accentColorHex = preset.accentColor,
                liquidButtonColorHex = preset.liquidButtonColor
            )
        }
        appendLog(LogLevel.INFO, "Applied theme preset: ${preset.id}")
        showBanner("Theme applied")
    }

    fun saveSettingsExplicitly() {
        val current = _uiState.value.settings
        val saved = preferences.saveSettings(current)
        if (saved) {
            appendLog(LogLevel.SUCCESS, "Settings saved securely to device preferences.")
            showBanner("Settings saved")
        } else {
            appendLog(LogLevel.ERROR, "Failed to save settings.")
            showBanner("Could not save settings")
        }
    }

    fun resetSettingsToDefault() {
        val defaults = preferences.resetSettings()
        _uiState.update {
            it.copy(
                settings = defaults,
                activeModelId = defaults.defaultModelId,
                bannerMessage = "Settings reset to defaults"
            )
        }
        appendLog(LogLevel.WARN, "Settings reset to default configuration.")
    }

    fun testGeminiConnection() {
        val snapshot = _uiState.value
        if (snapshot.isTestingKey) return
        val apiKey = snapshot.settings.geminiApiKey.trim()
        if (apiKey.isBlank()) {
            appendLog(LogLevel.WARN, "Enter a Gemini API key before testing connection.")
            showBanner("Gemini API key is empty")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTestingKey = true) }
            try {
                val result = GeminiClient.testConnection(
                    apiKey = apiKey,
                    preferredModelId = snapshot.settings.defaultModelId,
                    smartFallback = snapshot.settings.smartFallbackEnabled,
                    onLog = { level, msg -> appendLog(level, msg) }
                )
                if (result.success) {
                    _uiState.update {
                        it.copy(
                            activeModelId = result.modelUsed,
                            bannerMessage = result.message
                        )
                    }
                } else {
                    showBanner("Gemini test failed: ${result.message}")
                }
            } catch (e: Throwable) {
                val err = e.message ?: e.javaClass.simpleName
                appendLog(LogLevel.ERROR, "Connection test error: $err")
                showBanner("Test failed: $err")
            } finally {
                _uiState.update { it.copy(isTestingKey = false) }
            }
        }
    }

    fun startBuild() {
        val snapshot = _uiState.value
        if (snapshot.isBuilding) return

        val config = snapshot.buildConfig
        val settings = snapshot.settings
        val mode = extractBuildMode(config)
        val projectName = extractProjectName(config, mode)
        val targetLabel = extractTargetLabel(config, mode)
        val consoleTab = StudioTab.entries.getOrNull(2)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedTab = consoleTab ?: it.selectedTab,
                    isBuilding = true,
                    buildProgress = 0.08f,
                    buildStatusText = "Preparing ${mode.label} build..."
                )
            }
            appendLog(LogLevel.INFO, "Starting ${mode.label} generation for '$projectName'...")

            try {
                val apiKey = settings.geminiApiKey.trim()
                if (apiKey.isBlank()) {
                    appendLog(LogLevel.WARN, "No Gemini API key set. Running offline preview generator.")
                    _uiState.update {
                        it.copy(buildProgress = 0.45f, buildStatusText = "Synthesizing preview files...")
                    }
                    delay(450)
                    val demoProject = buildDemoProject(projectName, mode, targetLabel, settings.defaultModelId)
                    persistNewProject(demoProject)
                    _uiState.update {
                        it.copy(
                            buildProgress = 1f,
                            buildStatusText = "Preview build complete",
                            bannerMessage = "Generated preview: ${demoProject.name}"
                        )
                    }
                    appendLog(LogLevel.SUCCESS, "Saved preview project '${demoProject.name}' (${demoProject.files.size} files).")
                } else {
                    _uiState.update {
                        it.copy(buildProgress = 0.25f, buildStatusText = "Contacting ${settings.defaultModelId}...")
                    }
                    val prompt = buildGenerationPrompt(config, mode, projectName, targetLabel)
                    val result = GeminiClient.generateProject(
                        apiKey = apiKey,
                        preferredModelId = settings.defaultModelId,
                        smartFallback = settings.smartFallbackEnabled,
                        prompt = prompt,
                        onModelActive = { activeId ->
                            _uiState.update {
                                it.copy(
                                    activeModelId = activeId,
                                    buildProgress = 0.6f,
                                    buildStatusText = "Generating with $activeId..."
                                )
                            }
                        },
                        onLog = { level, msg -> appendLog(level, msg) }
                    )
                    if (result.success) {
                        val generatedFiles = result.files.ifEmpty {
                            listOf(
                                GeneratedFile(
                                    path = "README.md",
                                    content = result.rawText.ifBlank { "# $projectName\n\nGenerated by Minx AI Studio." }
                                )
                            )
                        }
                        val newProject = StudioProject(
                            id = UUID.randomUUID().toString(),
                            name = projectName,
                            mode = mode,
                            summary = "Generated via ${result.modelUsed} for $targetLabel",
                            targetLabel = targetLabel,
                            modelUsed = result.modelUsed,
                            createdAt = System.currentTimeMillis(),
                            files = generatedFiles,
                            usedDemoMode = false
                        )
                        persistNewProject(newProject)
                        _uiState.update {
                            it.copy(
                                activeModelId = result.modelUsed,
                                buildProgress = 1f,
                                buildStatusText = "Build complete (${result.modelUsed})",
                                bannerMessage = "Built ${newProject.name} (${generatedFiles.size} files)"
                            )
                        }
                        appendLog(LogLevel.SUCCESS, "Saved '${newProject.name}' with ${generatedFiles.size} file(s).")
                    } else {
                        val err = result.errorMessage ?: "Generation failed"
                        appendLog(LogLevel.ERROR, "Build failed: $err")
                        _uiState.update {
                            it.copy(
                                buildProgress = 0f,
                                buildStatusText = "Build failed",
                                bannerMessage = err
                            )
                        }
                    }
                }
            } catch (e: Throwable) {
                val err = e.message ?: e.javaClass.simpleName
                appendLog(LogLevel.ERROR, "Build exception: $err")
                _uiState.update {
                    it.copy(
                        buildProgress = 0f,
                        buildStatusText = "Error",
                        bannerMessage = "Build error: $err"
                    )
                }
            } finally {
                _uiState.update { it.copy(isBuilding = false) }
            }
        }
    }

    fun pushProjectToGitHub(project: StudioProject) {
        val snapshot = _uiState.value
        if (snapshot.isPushingGitHub) return
        val token = snapshot.settings.githubPat.trim()
        if (token.isBlank()) {
            appendLog(LogLevel.WARN, "GitHub PAT is missing. Configure it in Settings.")
            showBanner("Add GitHub PAT in Settings first")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPushingGitHub = true) }
            try {
                val result = GitHubClient.pushProject(
                    token = token,
                    preferredUsername = snapshot.settings.githubUsername,
                    project = project,
                    onLog = { level, msg -> appendLog(level, msg) }
                )
                if (result.success) {
                    appendLog(LogLevel.SUCCESS, result.message)
                    showBanner(result.message)
                } else {
                    appendLog(LogLevel.ERROR, result.message)
                    showBanner(result.message)
                }
            } catch (e: Throwable) {
                val err = e.message ?: e.javaClass.simpleName
                appendLog(LogLevel.ERROR, "GitHub push failed: $err")
                showBanner("GitHub error: $err")
            } finally {
                _uiState.update { it.copy(isPushingGitHub = false) }
            }
        }
    }

    fun deleteProject(projectId: String) {
        var updatedList: List<StudioProject>? = null
        var removedName: String? = null
        _uiState.update { current ->
            val target = current.projects.find { it.id == projectId }
            removedName = target?.name
            val next = current.projects.filterNot { it.id == projectId }
            updatedList = next
            current.copy(projects = next)
        }
        updatedList?.let { repository.saveProjects(it) }
        if (removedName != null) {
            appendLog(LogLevel.INFO, "Deleted project '$removedName'.")
            showBanner("Deleted $removedName")
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
        appendLog(LogLevel.INFO, "Console cleared.")
    }

    fun appendLog(level: LogLevel, message: String) {
        val stamp = synchronized(timeFormat) { timeFormat.format(Date()) }
        val entry = createConsoleLogEntry(stamp, level, message) ?: return
        _uiState.update { current ->
            val updated = (current.logs + entry).takeLast(MAX_LOGS)
            current.copy(logs = updated)
        }
    }

    private fun persistNewProject(project: StudioProject) {
        var allProjects: List<StudioProject>? = null
        _uiState.update { current ->
            val next = listOf(project) + current.projects
            allProjects = next
            current.copy(projects = next)
        }
        allProjects?.let { repository.saveProjects(it) }
    }

    private fun buildDemoProject(
        name: String,
        mode: BuildMode,
        targetLabel: String,
        modelId: String
    ): StudioProject {
        val readme = GeneratedFile(
            path = "README.md",
            content = "# $name\n\nMode: ${mode.label}\nTarget: $targetLabel\n\nGenerated in offline preview mode by Minx AI Studio. Add a Gemini API key in Settings for full AI multi-file synthesis."
        )
        val sampleFile = when (mode) {
            BuildMode.SCRIPT -> GeneratedFile(
                path = "install.sh",
                content = "#!/usr/bin/env bash\nset -euo pipefail\necho \"Installing $name ($targetLabel)...\"\n"
            )
            BuildMode.APP -> GeneratedFile(
                path = "app/README_BUILD.md",
                content = "# $name\n\nAndroid / Mobile project scaffold ($targetLabel).\n"
            )
            else -> GeneratedFile(
                path = "build.config.txt",
                content = "project=$name\nmode=${mode.name}\ntarget=$targetLabel\n"
            )
        }
        return StudioProject(
            id = UUID.randomUUID().toString(),
            name = name,
            mode = mode,
            summary = "Offline preview scaffold for $targetLabel",
            targetLabel = targetLabel,
            modelUsed = modelId,
            createdAt = System.currentTimeMillis(),
            files = listOf(readme, sampleFile),
            usedDemoMode = true
        )
    }

    private fun buildGenerationPrompt(
        config: BuildConfigState,
        mode: BuildMode,
        projectName: String,
        targetLabel: String
    ): String {
        return buildString {
            appendLine("You are Minx AI Studio. Generate a complete, build-ready project.")
            appendLine("Project Name: $projectName")
            appendLine("Mode: ${mode.label} (${mode.subtitle})")
            appendLine("Target: $targetLabel")
            appendLine("Configuration: $config")
            appendLine("Return files in JSON format with a 'files' array of objects containing 'path' and 'content'.")
        }
    }

    private fun extractBuildMode(config: BuildConfigState): BuildMode {
        return try {
            val field = config.javaClass.declaredFields.firstOrNull {
                BuildMode::class.java.isAssignableFrom(it.type)
            }
            if (field != null) {
                field.isAccessible = true
                (field.get(config) as? BuildMode) ?: BuildMode.PLUGIN
            } else {
                BuildMode.PLUGIN
            }
        } catch (_: Throwable) {
            BuildMode.PLUGIN
        }
    }

    private fun extractProjectName(config: BuildConfigState, mode: BuildMode): String {
        val candidates = listOf("projectName", "name", "appName", "pluginName", "modName", "scriptName", "editionName", "title")
        for (candidate in candidates) {
            val value = readStringField(config, candidate)
            if (!value.isNullOrBlank()) return value.trim()
        }
        return "Minx ${mode.label} Project"
    }

    private fun extractTargetLabel(config: BuildConfigState, mode: BuildMode): String {
        val keys = listOf("platform", "pluginPlatform", "modLoader", "loader", "minecraftVersion", "mcVersion", "javaVersion", "targetPlatform", "appType", "scriptType")
        val parts = keys.mapNotNull { readStringField(config, it)?.trim()?.takeIf { v -> v.isNotBlank() } }.distinct()
        return if (parts.isNotEmpty()) parts.joinToString(" • ") else mode.subtitle
    }

    private fun readStringField(target: Any, fieldName: String): String? {
        return try {
            val field = target.javaClass.getDeclaredField(fieldName)
            field.isAccessible = true
            field.get(target) as? String
        } catch (_: Throwable) {
            null
        }
    }

    private fun createConsoleLogEntry(
        timestamp: String,
        level: LogLevel,
        message: String
    ): ConsoleLogEntry? {
        return try {
            val ctor = ConsoleLogEntry::class.java.declaredConstructors.firstOrNull { c ->
                !c.isSynthetic && c.parameterTypes.none { it.name == "kotlin.jvm.internal.DefaultConstructorMarker" }
            } ?: return null

            val params = ctor.parameterTypes
            val logIndex = params.indexOfFirst { LogLevel::class.java.isAssignableFrom(it) }
            val stringIndices = params.indices.filter { params[it] == String::class.java }
            val beforeLog = if (logIndex >= 0) stringIndices.filter { it < logIndex } else emptyList()
            val afterLog = if (logIndex >= 0) stringIndices.filter { it > logIndex } else stringIndices

            val args = arrayOfNulls<Any?>(params.size)
            params.forEachIndexed { idx, type ->
                when {
                    LogLevel::class.java.isAssignableFrom(type) -> args[idx] = level
                    type == Long::class.javaPrimitiveType || type == Long::class.javaObjectType -> args[idx] = System.currentTimeMillis()
                    type == Int::class.javaPrimitiveType || type == Int::class.javaObjectType -> args[idx] = 0
                    type == Boolean::class.javaPrimitiveType || type == Boolean::class.javaObjectType -> args[idx] = false
                    type == String::class.java -> args[idx] = ""
                }
            }

            when {
                beforeLog.size >= 2 -> {
                    args[beforeLog[0]] = UUID.randomUUID().toString()
                    args[beforeLog[1]] = timestamp
                    if (afterLog.isNotEmpty()) args[afterLog[0]] = message
                }
                beforeLog.size == 1 && afterLog.size >= 2 -> {
                    args[beforeLog[0]] = timestamp
                    args[afterLog[0]] = message
                    args[afterLog[1]] = UUID.randomUUID().toString()
                }
                beforeLog.size == 1 && afterLog.size == 1 -> {
                    args[beforeLog[0]] = timestamp
                    args[afterLog[0]] = message
                }
                beforeLog.isEmpty() && afterLog.size >= 3 -> {
                    args[afterLog[0]] = timestamp
                    args[afterLog[1]] = message
                    args[afterLog[2]] = UUID.randomUUID().toString()
                }
                beforeLog.isEmpty() && afterLog.size == 2 -> {
                    args[afterLog[0]] = timestamp
                    args[afterLog[1]] = message
                }
                afterLog.size == 1 -> {
                    args[afterLog[0]] = message
                }
                beforeLog.size == 1 -> {
                    args[beforeLog[0]] = message
                }
            }

            ctor.isAccessible = true
            ctor.newInstance(*args) as? ConsoleLogEntry
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val MAX_LOGS = 500
    }
}

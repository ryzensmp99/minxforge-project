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

    fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun updateBuildConfig(transform: (BuildConfigState) -> BuildConfigState) {
        _uiState.update { it.copy(buildConfig = transform(it.buildConfig)) }
    }

    fun updateSettings(persist: Boolean = false, transform: (StudioSettings) -> StudioSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update {
            it.copy(
                settings = updated,
                activeModelId = if (!it.isBuilding) updated.defaultModelId else it.activeModelId
            )
        }
        if (persist) {
            preferences.saveSettings(updated)
        }
    }

    fun applyThemePreset(preset: LiquidThemePreset) {
        updateSettings(persist = true) {
            it.copy(
                themePresetId = preset.id,
                accentColorHex = preset.accentColor,
                liquidButtonColorHex = preset.liquidButtonColor
            )
        }
        appendLog(LogLevel.INFO, "Applied theme preset: ${preset.id}")
        showBanner("Theme applied: ${preset.id}")
    }

    fun saveSettings() {
        val current = _uiState.value.settings
        val ok = preferences.saveSettings(current)
        if (ok) {
            appendLog(LogLevel.SUCCESS, "Settings saved securely.")
            showBanner("Settings saved")
        } else {
            appendLog(LogLevel.ERROR, "Failed to persist settings.")
            showBanner("Unable to save settings")
        }
    }

    fun resetSettings() {
        val defaults = preferences.resetSettings()
        _uiState.update {
            it.copy(
                settings = defaults,
                activeModelId = defaults.defaultModelId,
                bannerMessage = "Settings reset to defaults"
            )
        }
        appendLog(LogLevel.WARN, "Settings reset to defaults.")
    }

    fun testGeminiConnection() {
        val current = _uiState.value.settings
        if (_uiState.value.isTestingKey) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingKey = true) }
            appendLog(LogLevel.API, "Testing Gemini API connection...")
            val result = GeminiClient.testConnection(
                apiKey = current.geminiApiKey,
                preferredModelId = current.defaultModelId,
                smartFallback = current.smartFallbackEnabled,
                onLog = { level, msg -> appendLog(level, msg) }
            )
            _uiState.update {
                it.copy(
                    isTestingKey = false,
                    activeModelId = if (result.success) result.modelUsed else it.activeModelId,
                    bannerMessage = result.message
                )
            }
        }
    }

    fun startBuild() {
        if (_uiState.value.isBuilding) return
        val snapshot = _uiState.value
        val config = snapshot.buildConfig
        val settings = snapshot.settings
        val mode = extractBuildMode(config)
        val projectName = extractConfigField(config, "projectName")
            ?.ifBlank { null }
            ?: "Minx${mode.name.lowercase().replaceFirstChar { it.uppercase() }}Project"
        val targetLabel = "${mode.label} • ${mode.badge}"

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBuilding = true,
                    buildProgress = 0.08f,
                    buildStatusText = "Preparing ${mode.label} blueprint...",
                    activeModelId = settings.defaultModelId
                )
            }
            appendLog(LogLevel.INFO, "Starting build for '$projectName' (${mode.label}).")
            delay(250)

            val prompt = "Generate a complete ${mode.label} project named '$projectName'. Config: $config"
            if (settings.geminiApiKey.isBlank()) {
                appendLog(LogLevel.WARN, "No Gemini API key configured. Generating local starter blueprint.")
                _uiState.update {
                    it.copy(
                        buildProgress = 0.65f,
                        buildStatusText = "Synthesizing starter files..."
                    )
                }
                delay(350)
                val starterFiles = listOf(
                    GeneratedFile(
                        path = "README.md",
                        content = "# $projectName\n\nGenerated in local preview mode by Minx AI Studio ($targetLabel).\nAdd a Gemini API key in Settings for full AI synthesis.\n"
                    ),
                    GeneratedFile(
                        path = "config/minxforge.json",
                        content = "{\n  \"name\": \"$projectName\",\n  \"mode\": \"${mode.name}\",\n  \"model\": \"demo\"\n}\n"
                    )
                )
                val project = StudioProject(
                    id = "proj-${System.currentTimeMillis()}",
                    name = projectName,
                    mode = mode,
                    summary = "Starter ${mode.label} scaffold generated locally.",
                    targetLabel = targetLabel,
                    modelUsed = "demo-local",
                    createdAt = System.currentTimeMillis(),
                    files = starterFiles,
                    usedDemoMode = true
                )
                val updatedProjects = listOf(project) + _uiState.value.projects
                repository.saveProjects(updatedProjects)
                _uiState.update {
                    it.copy(
                        projects = updatedProjects,
                        isBuilding = false,
                        buildProgress = 1f,
                        buildStatusText = "Completed (Demo)",
                        bannerMessage = "Created starter project: $projectName"
                    )
                }
                appendLog(LogLevel.SUCCESS, "Saved demo project '$projectName' (${starterFiles.size} files).")
                return@launch
            }

            _uiState.update {
                it.copy(
                    buildProgress = 0.3f,
                    buildStatusText = "Calling Gemini (${settings.defaultModelId})..."
                )
            }

            val result = GeminiClient.generateProject(
                apiKey = settings.geminiApiKey,
                preferredModelId = settings.defaultModelId,
                smartFallback = settings.smartFallbackEnabled,
                prompt = prompt,
                onModelActive = { modelId ->
                    _uiState.update {
                        it.copy(
                            activeModelId = modelId,
                            buildStatusText = "Synthesizing with $modelId..."
                        )
                    }
                },
                onLog = { level, msg -> appendLog(level, msg) }
            )

            if (result.success) {
                val files = if (result.files.isNotEmpty()) {
                    result.files
                } else {
                    listOf(
                        GeneratedFile(
                            path = "RESPONSE.md",
                            content = result.rawText.ifBlank { "Generated successfully with ${result.modelUsed}." }
                        )
                    )
                }
                val project = StudioProject(
                    id = "proj-${System.currentTimeMillis()}",
                    name = projectName,
                    mode = mode,
                    summary = "Generated via ${result.modelUsed} (${files.size} files).",
                    targetLabel = targetLabel,
                    modelUsed = result.modelUsed,
                    createdAt = System.currentTimeMillis(),
                    files = files,
                    usedDemoMode = false
                )
                val updatedProjects = listOf(project) + _uiState.value.projects
                repository.saveProjects(updatedProjects)
                _uiState.update {
                    it.copy(
                        projects = updatedProjects,
                        isBuilding = false,
                        buildProgress = 1f,
                        buildStatusText = "Completed",
                        activeModelId = result.modelUsed,
                        bannerMessage = "Generated '$projectName' (${files.size} files)"
                    )
                }
                appendLog(LogLevel.SUCCESS, "Build succeeded on ${result.modelUsed} with ${files.size} file(s).")
            } else {
                val error = result.errorMessage ?: "Generation failed."
                _uiState.update {
                    it.copy(
                        isBuilding = false,
                        buildProgress = 0f,
                        buildStatusText = "Failed",
                        bannerMessage = error
                    )
                }
                appendLog(LogLevel.ERROR, "Build failed: $error")
            }
        }
    }

    fun pushProjectToGitHub(project: StudioProject) {
        if (_uiState.value.isPushingGitHub) return
        val settings = _uiState.value.settings
        viewModelScope.launch {
            _uiState.update { it.copy(isPushingGitHub = true) }
            appendLog(LogLevel.API, "Pushing '${project.name}' to GitHub...")
            val result = GitHubClient.pushProject(
                token = settings.githubPat,
                preferredUsername = settings.githubUsername,
                project = project,
                onLog = { level, msg -> appendLog(level, msg) }
            )
            if (result.success) {
                appendLog(LogLevel.SUCCESS, result.message)
            } else {
                appendLog(LogLevel.ERROR, result.message)
            }
            _uiState.update {
                it.copy(
                    isPushingGitHub = false,
                    bannerMessage = result.message
                )
            }
        }
    }

    fun deleteProject(projectId: String) {
        val current = _uiState.value.projects
        val target = current.find { it.id == projectId }
        val updated = current.filterNot { it.id == projectId }
        repository.saveProjects(updated)
        _uiState.update {
            it.copy(
                projects = updated,
                bannerMessage = target?.let { p -> "Deleted '${p.name}'" } ?: "Project deleted"
            )
        }
        appendLog(LogLevel.INFO, "Deleted project ${target?.name ?: projectId}.")
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
        appendLog(LogLevel.INFO, "Console cleared.")
    }

    fun appendLog(level: LogLevel, message: String) {
        val entry = ConsoleLogEntry(
            timestamp = timeFormat.format(Date()),
            level = level,
            message = message
        )
        _uiState.update {
            val nextLogs = (it.logs + entry).takeLast(MAX_LOGS)
            it.copy(logs = nextLogs)
        }
    }

    private fun extractBuildMode(config: BuildConfigState): BuildMode {
        val raw = config.toString()
        return BuildMode.entries.firstOrNull { raw.contains("mode=${it.name}") } ?: BuildMode.PLUGIN
    }

    private fun extractConfigField(config: BuildConfigState, fieldName: String): String? {
        val raw = config.toString()
        val match = Regex("""\b${Regex.escape(fieldName)}=([^,)]*)""").find(raw)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    companion object {
        private const val MAX_LOGS = 300
    }
}

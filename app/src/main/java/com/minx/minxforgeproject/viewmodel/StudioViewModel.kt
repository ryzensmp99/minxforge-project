package com.minx.minxforgeproject.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minx.minxforgeproject.MinxStudioApp
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.data.ProjectRepository
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.model.BuildConfigState
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.GeneratedFile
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
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        if (persist) {
            preferences.saveSettings(updated)
        }
    }

    fun appendLog(level: LogLevel, message: String) {
        val entry = ConsoleLogEntry(
            timestamp = timeFormat.format(Date()),
            level = level,
            message = message
        )
        _uiState.update {
            val list = (it.logs + entry).takeLast(400)
            it.copy(logs = list)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun enterUpdateMode(project: StudioProject) {
        _uiState.update { current ->
            current.copy(
                selectedTab = StudioTab.BUILD,
                buildConfig = current.buildConfig.copy(
                    mode = project.mode,
                    projectName = project.name,
                    githubRepoName = project.githubRepo.ifBlank { project.name },
                    targetPlatform = project.targetLabel.split(" ").firstOrNull() ?: current.buildConfig.targetPlatform,
                    targetVersion = project.targetLabel.split(" ").lastOrNull() ?: current.buildConfig.targetVersion,
                    prompt = project.lastPrompt,
                    updateTargetProjectId = project.id,
                    updateTargetProjectName = project.name,
                    existingFilesForUpdate = project.files
                )
            )
        }
        appendLog(LogLevel.INFO, "Update Mode activated for '${project.name}' (${project.files.size} workspace files loaded).")
    }

    fun exitUpdateMode() {
        _uiState.update { current ->
            current.copy(
                buildConfig = current.buildConfig.copy(
                    updateTargetProjectId = null,
                    updateTargetProjectName = null,
                    existingFilesForUpdate = emptyList()
                )
            )
        }
        appendLog(LogLevel.INFO, "Exited Update Mode. Ready for fresh build.")
    }

    fun startBuild() {
        val state = _uiState.value
        if (state.isBuilding) return

        val config = state.buildConfig
        val settings = state.settings
        val isUpdateMode = !config.updateTargetProjectId.isNullOrBlank()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBuilding = true,
                    buildProgress = 0.05f,
                    buildStatusText = if (isUpdateMode) "Updating project..." else "Initializing build..."
                )
            }

            appendLog(
                LogLevel.INFO,
                if (isUpdateMode)
                    "Starting UPDATE build for '${config.projectName}' with ${config.existingFilesForUpdate.size} base files..."
                else
                    "Starting build for '${config.projectName}' [${config.mode.label}]..."
            )

            val systemPrompt = buildSystemPrompt(config, isUpdateMode)

            val result = GeminiClient.generateProject(
                apiKey = settings.geminiApiKey,
                preferredModelId = settings.defaultModelId,
                smartFallback = settings.smartFallbackEnabled,
                prompt = systemPrompt,
                onModelActive = { modelId ->
                    _uiState.update { it.copy(activeModelId = modelId, buildProgress = 0.40f) }
                },
                onLog = { lvl, msg -> appendLog(lvl, msg) }
            )

            if (result.success && result.files.isNotEmpty()) {
                _uiState.update { it.copy(buildProgress = 0.85f, buildStatusText = "Saving workspace...") }

                val finalFiles = if (isUpdateMode) {
                    // Merge newly returned files with untouched existing files (latest complete version wins)
                    val existingMap = config.existingFilesForUpdate.associateBy { it.path.trimStart('/') }.toMutableMap()
                    for (nf in result.files) {
                        existingMap[nf.path.trimStart('/')] = nf
                    }
                    existingMap.values.toList()
                } else {
                    result.files
                }

                // Save project with zero blueprint dumps
                val targetId = config.updateTargetProjectId ?: UUID.randomUUID().toString()
                val updatedProject = StudioProject(
                    id = targetId,
                    name = config.projectName,
                    mode = config.mode,
                    summary = if (isUpdateMode) "Updated workspace with ${finalFiles.size} files" else "Synthesized ${finalFiles.size} real workspace files",
                    targetLabel = "${config.targetPlatform} ${config.targetVersion}",
                    modelUsed = result.modelUsed,
                    createdAt = System.currentTimeMillis(),
                    files = finalFiles,
                    usedDemoMode = false,
                    lastPrompt = config.prompt,
                    githubRepo = config.githubRepoName.ifBlank { config.projectName },
                    lastBuildSuccess = true
                )

                val projectList = _uiState.value.projects.toMutableList()
                val existingIdx = projectList.indexOfFirst { it.id == targetId }
                if (existingIdx != -1) {
                    projectList[existingIdx] = updatedProject
                } else {
                    projectList.add(0, updatedProject)
                }

                repository.saveProjects(projectList)

                for (f in finalFiles) {
                    appendLog(LogLevel.INFO, "Saved file: ${f.path} (${f.content.length} chars)")
                }

                appendLog(
                    LogLevel.SUCCESS,
                    "Project '${config.projectName}' completed with ${finalFiles.size} real workspace files via ${result.modelUsed}."
                )

                _uiState.update {
                    it.copy(
                        projects = projectList,
                        buildProgress = 1.0f,
                        buildStatusText = "Build Complete!",
                        isBuilding = false
                    )
                }

                // Auto-push to GitHub if requested
                if (config.pushToGithubOnSuccess && settings.githubPat.isNotBlank()) {
                    pushProjectToGitHub(updatedProject)
                }
            } else {
                val err = result.errorMessage ?: "Build failed: No valid code files produced."
                appendLog(LogLevel.ERROR, err)
                _uiState.update {
                    it.copy(
                        isBuilding = false,
                        buildProgress = 0f,
                        buildStatusText = "Failed: $err"
                    )
                }
            }
        }
    }

    fun pushProjectToGitHub(project: StudioProject) {
        val settings = _uiState.value.settings
        if (settings.githubPat.isBlank()) {
            appendLog(LogLevel.WARN, "GitHub PAT is not configured. Go to Settings.")
            showBanner("GitHub PAT missing. Configure it in Settings.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPushingGitHub = true) }
            appendLog(LogLevel.API, "Starting GitHub multi-file upload for '${project.name}' (${project.files.size} files)...")

            val result = GitHubClient.pushProject(
                token = settings.githubPat,
                preferredUsername = settings.githubUsername,
                project = project,
                onLog = { lvl, msg -> appendLog(lvl, msg) }
            )

            _uiState.update { it.copy(isPushingGitHub = false) }
            if (result.success) {
                appendLog(LogLevel.SUCCESS, "GitHub push finished: ${result.repoUrl}")
                showBanner("Committed ${project.files.size} files to ${project.name} on GitHub!")
            } else {
                appendLog(LogLevel.ERROR, "GitHub push error: ${result.message}")
                showBanner("GitHub push failed: ${result.message}")
            }
        }
    }

    fun deleteProject(projectId: String) {
        val currentList = _uiState.value.projects.filterNot { it.id == projectId }
        _uiState.update { it.copy(projects = currentList) }
        repository.saveProjects(currentList)
        appendLog(LogLevel.INFO, "Project $projectId removed from vault.")
    }

    fun testGeminiConnection() {
        val settings = _uiState.value.settings
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingKey = true) }
            appendLog(LogLevel.API, "Testing Gemini API key...")
            val ping = GeminiClient.testConnection(
                apiKey = settings.geminiApiKey,
                preferredModelId = settings.defaultModelId,
                smartFallback = settings.smartFallbackEnabled,
                onLog = { lvl, msg -> appendLog(lvl, msg) }
            )
            _uiState.update { it.copy(isTestingKey = false) }
            if (ping.success) {
                appendLog(LogLevel.SUCCESS, ping.message)
                showBanner("Gemini Connected: ${ping.modelUsed}")
            } else {
                appendLog(LogLevel.ERROR, ping.message)
                showBanner("Gemini Test Failed: ${ping.message}")
            }
        }
    }

    private fun buildSystemPrompt(config: BuildConfigState, isUpdateMode: Boolean): String {
        val sb = StringBuilder()
        sb.append("You are MinxForge AI, an elite production software architect.\n")
        sb.append("OUTPUT SPECIFICATION:\n")
        sb.append("Return ONLY a valid JSON object matching this exact schema with NO markdown fences, NO extra explanations, NO GENERATED_BLUEPRINT.md file:\n")
        sb.append("{\n  \"files\": [\n    {\n      \"path\": \"relative/path/to/file.ext\",\n      \"content\": \"complete file content here\"\n    }\n  ]\n}\n\n")
        sb.append("STRICT RULES:\n")
        sb.append("1. Every single file must have its exact real workspace relative path (e.g., settings.gradle.kts, build.gradle.kts, src/main/java/...).\n")
        sb.append("2. NEVER output GENERATED_BLUEPRINT.md or any placeholder dummy text.\n")
        sb.append("3. All strings in JSON must be properly escaped (\\n for newlines, \\\" for quotes).\n\n")

        if (isUpdateMode) {
            sb.append("UPDATE MODE ACTIVE:\n")
            sb.append("Project: ${config.projectName}\n")
            sb.append("Existing Files in Project:\n")
            for (f in config.existingFilesForUpdate) {
                sb.append("- ${f.path}\n")
            }
            sb.append("\nUSER UPDATE REQUEST:\n${config.prompt}\n")
            sb.append("Modify ONLY the requested files or add new files. Return the full content of any file being modified or created.\n")
        } else {
            sb.append("NEW BUILD SPECIFICATION:\n")
            sb.append("Mode: ${config.mode.label} (${config.mode.badge})\n")
            sb.append("Project Name: ${config.projectName}\n")
            sb.append("Target Platform/Loader: ${config.targetPlatform}\n")
            sb.append("Target Version: ${config.targetVersion}\n")
            sb.append("Java Version: ${config.javaVersion}\n")
            sb.append("User Prompt/Requirements:\n${config.prompt.ifBlank { "Create a clean, functional starter project with build scripts and main entry point." }}\n")
        }
        return sb.toString()
    }
}

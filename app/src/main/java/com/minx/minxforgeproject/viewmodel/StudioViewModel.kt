package com.minx.minxforgeproject.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minx.minxforgeproject.data.ProjectRepository
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.engine.PromptBuilder
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.ConsoleLogEntry
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.StudioProject
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.WorkspaceConfigState
import com.minx.minxforgeproject.network.GeminiClient
import com.minx.minxforgeproject.network.GitHubClient
import com.minx.minxforgeproject.parser.ProjectParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(application)
    private val preferences = StudioPreferences(application)

    private val _settings = MutableStateFlow(preferences.loadSettings())
    val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

    private val _logs = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val logs: StateFlow<List<ConsoleLogEntry>> = _logs.asStateFlow()

    private val _projects = MutableStateFlow<List<StudioProject>>(repository.loadProjects())
    val projects: StateFlow<List<StudioProject>> = _projects.asStateFlow()

    private val _isBuilding = MutableStateFlow(false)
    val isBuilding: StateFlow<Boolean> = _isBuilding.asStateFlow()

    private val _buildProgress = MutableStateFlow(0f)
    val buildProgress: StateFlow<Float> = _buildProgress.asStateFlow()

    private val _buildStatusText = MutableStateFlow("Idle")
    val buildStatusText: StateFlow<String> = _buildStatusText.asStateFlow()
    val buildStatus: StateFlow<String> = _buildStatusText.asStateFlow()

    private val _activeModelId = MutableStateFlow(MinxForgeConfigStore.config.value.primaryModelId)
    val activeModelId: StateFlow<String> = _activeModelId.asStateFlow()
    val activeModel: StateFlow<String> = _activeModelId.asStateFlow()

    private val _currentProject = MutableStateFlow<StudioProject?>(null)
    val currentProject: StateFlow<StudioProject?> = _currentProject.asStateFlow()

    init {
        addLog(LogLevel.INFO, "MinxStudio Engine ready. Loaded ${_projects.value.size} projects.")
    }

    fun addLog(level: LogLevel, message: String) {
        val entry = ConsoleLogEntry(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            level = level,
            message = message
        )
        _logs.value = _logs.value + entry
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun saveSettings(newSettings: StudioSettings) {
        _settings.value = newSettings
        preferences.saveSettings(newSettings)
        addLog(LogLevel.SUCCESS, "Settings saved successfully.")
    }

    fun resetSettings() {
        val defaults = preferences.resetSettings()
        _settings.value = defaults
        addLog(LogLevel.INFO, "Settings restored to default.")
    }

    fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        val updated = transform(_settings.value)
        saveSettings(updated)
    }

    fun deleteProject(project: StudioProject) {
        val updated = _projects.value.filterNot { it.id == project.id }
        _projects.value = updated
        repository.saveProjects(updated)
        if (_currentProject.value?.id == project.id) {
            _currentProject.value = null
        }
        addLog(LogLevel.INFO, "Project '${project.name}' deleted.")
    }

    fun selectProject(project: StudioProject) {
        _currentProject.value = project
    }

    fun saveProject(project: StudioProject) {
        val current = _projects.value.filterNot { it.id == project.id }
        val updated = listOf(project) + current
        _projects.value = updated
        repository.saveProjects(updated)
    }

    fun testGeminiConnection(apiKey: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            addLog(LogLevel.API, "Testing Gemini API connectivity...")
            val result = GeminiClient.testConnection(
                apiKey = apiKey,
                preferredModelId = _activeModelId.value,
                smartFallback = _settings.value.smartFallbackEnabled,
                onLog = { level, msg -> addLog(level, msg) }
            )
            if (result.success) {
                addLog(LogLevel.SUCCESS, "Connected to Gemini (${result.modelUsed})")
                onResult(true, result.message)
            } else {
                addLog(LogLevel.ERROR, "Gemini connection failed: ${result.message}")
                onResult(false, result.message)
            }
        }
    }

    fun pushToGitHub(project: StudioProject, onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val pat = _settings.value.githubPat.trim()
            val username = _settings.value.githubUsername.trim()
            if (pat.isBlank()) {
                addLog(LogLevel.ERROR, "GitHub PAT is missing. Configure PAT in Settings tab.")
                onComplete(false, "GitHub PAT is missing")
                return@launch
            }
            addLog(LogLevel.GIT, "Initiating GitHub push for '${project.name}'...")
            val outcome = GitHubClient.pushProject(
                token = pat,
                preferredUsername = username,
                project = project,
                onLog = { level, msg -> addLog(level, msg) }
            )
            if (outcome.success) {
                addLog(LogLevel.SUCCESS, "Repository updated: ${outcome.repoUrl}")
                onComplete(true, outcome.repoUrl ?: "Synced")
            } else {
                addLog(LogLevel.ERROR, "GitHub push error: ${outcome.message}")
                onComplete(false, outcome.message)
            }
        }
    }

    fun startBuild(
        userPrompt: String,
        mode: BuildMode = BuildMode.PLUGIN,
        projectName: String = "MinxProject",
        githubRepoName: String = "",
        targetVersion: String = "1.21.4",
        existingFilesForUpdate: List<GeneratedFile> = emptyList(),
        config: WorkspaceConfigState = WorkspaceConfigState()
    ) {
        if (_isBuilding.value) return

        viewModelScope.launch {
            _isBuilding.value = true
            _buildProgress.value = 0.05f
            _buildStatusText.value = "Compiling architecture prompt..."

            try {
                val cleanKey = _settings.value.geminiApiKey.trim()
                if (cleanKey.isBlank()) {
                    addLog(LogLevel.ERROR, "Gemini API Key is not set. Configure your key in Settings.")
                    _isBuilding.value = false
                    return@launch
                }

                addLog(LogLevel.MODEL, "Model selected: ${_activeModelId.value}")
                addLog(LogLevel.BUILD, "Generating workspace: $projectName ($mode)...")

                val compiledPrompt = PromptBuilder.buildPrompt(
                    mode = mode,
                    userPrompt = userPrompt,
                    projectName = projectName,
                    targetVersion = targetVersion,
                    githubRepoName = githubRepoName,
                    existingFilesForUpdate = existingFilesForUpdate,
                    config = config
                )

                _buildProgress.value = 0.25f
                _buildStatusText.value = "Requesting model synthesis..."

                val generationResult = GeminiClient.generateProject(
                    apiKey = cleanKey,
                    prompt = compiledPrompt,
                    preferredModelId = _activeModelId.value,
                    autoFallbackEnabled = _settings.value.smartFallbackEnabled,
                    existingFilesForUpdate = existingFilesForUpdate,
                    onLog = { level, msg -> addLog(level, msg) }
                )

                _buildProgress.value = 0.80f
                _buildStatusText.value = "Parsing project files..."

                if (!generationResult.success || generationResult.files.isEmpty()) {
                    addLog(LogLevel.ERROR, "Synthesis failed: ${generationResult.errorMessage ?: "No files generated"}")
                    _isBuilding.value = false
                    return@launch
                }

                val mergedFiles = if (existingFilesForUpdate.isNotEmpty()) {
                    val map = existingFilesForUpdate.associateBy { it.path }.toMutableMap()
                    generationResult.files.forEach { map[it.path] = it }
                    map.values.toList()
                } else {
                    generationResult.files
                }

                val newProject = StudioProject(
                    id = UUID.randomUUID().toString(),
                    name = projectName,
                    mode = mode,
                    summary = userPrompt.take(120),
                    targetLabel = targetVersion,
                    modelUsed = generationResult.modelUsed,
                    files = mergedFiles,
                    lastPrompt = userPrompt,
                    githubRepo = githubRepoName,
                    lastBuildSuccess = true
                )

                saveProject(newProject)
                _currentProject.value = newProject

                _buildProgress.value = 1.0f
                _buildStatusText.value = "Build completed successfully!"
                addLog(LogLevel.SUCCESS, "Project '${newProject.name}' generated with ${newProject.files.size} files.")

                if (_settings.value.githubPat.isNotBlank() && githubRepoName.isNotBlank()) {
                    pushToGitHub(newProject)
                }
            } catch (e: Throwable) {
                addLog(LogLevel.ERROR, "Build pipeline exception: ${e.message}")
            } finally {
                _isBuilding.value = false
            }
        }
    }

    fun rebuildProject(project: StudioProject, instructions: String = "") {
        val fullPrompt = if (instructions.isNotBlank()) {
            "Update existing project ${project.name}: $instructions"
        } else {
            project.lastPrompt.ifBlank { "Rebuild and optimize ${project.name}" }
        }
        startBuild(
            userPrompt = fullPrompt,
            mode = project.mode,
            projectName = project.name,
            githubRepoName = project.githubRepo,
            targetVersion = project.targetLabel,
            existingFilesForUpdate = project.files
        )
    }
}

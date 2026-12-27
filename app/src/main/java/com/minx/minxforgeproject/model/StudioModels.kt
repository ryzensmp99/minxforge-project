package com.minx.minxforgeproject.model

import java.util.UUID

data class GeminiModelSpec(
    val id: String,
    val displayName: String,
    val priority: Int,
    val tag: String,
    val description: String,
    val isDefault: Boolean = false
)

object GeminiModelCatalog {
    val priorityList: List<GeminiModelSpec> = listOf(
        GeminiModelSpec(
            id = "gemini-4-helium",
            displayName = "Gemini 4 Helium",
            priority = 1,
            tag = "DEFAULT",
            description = "Primary flagship reasoning and code-synthesis model.",
            isDefault = true
        ),
        GeminiModelSpec(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            priority = 2,
            tag = "FAST",
            description = "Ultra-low latency fallback for rapid full-project generation."
        ),
        GeminiModelSpec(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            priority = 3,
            tag = "BALANCED",
            description = "High-throughput synthesis optimized for multi-file builds."
        ),
        GeminiModelSpec(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash Lite",
            priority = 4,
            tag = "LITE",
            description = "Resilient lightweight fallback during heavy API load."
        ),
        GeminiModelSpec(
            id = "gemini-4-neon",
            displayName = "Gemini 4 Neon",
            priority = 5,
            tag = "LATE FALLBACK",
            description = "Specialized neon tier kept near the end of auto-fallback."
        ),
        GeminiModelSpec(
            id = "gemini-3.1-pro-preview",
            displayName = "Gemini 3.1 Pro Preview",
            priority = 6,
            tag = "PRO PREVIEW",
            description = "Deep architecture preview model for complex edge cases."
        ),
        GeminiModelSpec(
            id = "gemini-2.5-pro",
            displayName = "Gemini 2.5 Pro",
            priority = 7,
            tag = "STABLE PRO",
            description = "Battle-tested production fallback for guaranteed availability."
        ),
        GeminiModelSpec(
            id = "gemini-2.5-flash",
            displayName = "Gemini 2.5 Flash",
            priority = 8,
            tag = "SAFETY NET",
            description = "Final high-availability fallback model."
        )
    )

    const val DEFAULT_MODEL_ID = "gemini-4-helium"

    fun orderedFrom(selectedModelId: String): List<GeminiModelSpec> {
        val selected = priorityList.find { it.id == selectedModelId }
        return if (selected != null) {
            listOf(selected) + priorityList.filterNot { it.id == selected.id }
        } else {
            priorityList
        }
    }

    fun findSpec(modelId: String): GeminiModelSpec {
        return priorityList.find { it.id == modelId } ?: priorityList.first()
    }
}

enum class BuildMode(val label: String, val subtitle: String, val badge: String) {
    PLUGIN("Plugin", "Paper / Spigot / Purpur / Velocity", "MC SERVER"),
    MOD("Mod", "Fabric / Forge / NeoForge / Quilt", "MC MOD"),
    APP("App", "Android App or Mobile Game", "MOBILE"),
    SCRIPT("Script", "install.sh Automation & Panels", "SHELL"),
    LAUNCHER("My Edition", "Custom Standalone MC Launcher", "EDITION")
}

enum class StudioTab(val label: String) {
    BUILD("Build"),
    PROJECTS("Projects"),
    CONSOLE("Console"),
    LIVE("Console"),
    SETTINGS("Settings");

    val title: String get() = label
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARN,
    ERROR,
    API,
    BUILD,
    GIT,
    LLM,
    MODEL,
    FALLBACK
}

data class LiquidThemePreset(
    val id: String = "cyber_neon",
    val name: String = "Cyber Neon",
    val accentColor: Long = 0xFF00E5FF,
    val liquidButtonColor: Long = 0xFF7C4DFF,
    val glowIntensity: Float = 0.85f,
    val description: String = ""
)

data class GeneratedFile(
    val path: String,
    val content: String
)

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel = LogLevel.INFO,
    val message: String
)

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: BuildMode,
    val summary: String = "",
    val targetLabel: String = "",
    val modelUsed: String = GeminiModelCatalog.DEFAULT_MODEL_ID,
    val createdAt: Long = System.currentTimeMillis(),
    val files: List<GeneratedFile> = emptyList(),
    val usedDemoMode: Boolean = false,
    val lastPrompt: String = "",
    val githubRepo: String = "",
    val lastBuildSuccess: Boolean = true
)

data class StudioSettings(
    val geminiApiKey: String = "",
    val githubPat: String = "",
    val githubUsername: String = "",
    val smartFallbackEnabled: Boolean = true,
    val defaultModelId: String = GeminiModelCatalog.DEFAULT_MODEL_ID,
    val themePresetId: String = "cyber_neon",
    val accentColorHex: Long = 0xFF00E5FF,
    val liquidButtonColorHex: Long = 0xFF7C4DFF,
    val glowIntensity: Float = 0.85f
)

data class BuildConfigState(
    val mode: BuildMode = BuildMode.PLUGIN,
    val userPrompt: String = "",
    val projectName: String = "MinxProject",
    val targetVersion: String = "1.21.4",
    val subMode: String = ""
)

object BuildConfigBridge {
    fun buildPrompt(state: BuildConfigState): String {
        return "Build a ${state.mode.label} named ${state.projectName} targeting ${state.targetVersion}. Requirements: ${state.userPrompt}"
    }
}

object BuildOptions {
    val pluginPlatforms = listOf(
        "Paper",
        "Spigot",
        "Purpur",
        "Bukkit",
        "Velocity (All-in-One)"
    )

    val modLoaders = listOf(
        "Fabric",
        "Forge",
        "NeoForge",
        "Quilt"
    )

    val minecraftVersions = listOf(
        "All Versions (Universal: 1.21+ & 26.x)",
        "Latest / Future (above 26.3)",
        "26.3",
        "26.2",
        "26.1",
        "1.21.11",
        "1.21.10",
        "1.21.9",
        "1.21.8",
        "1.21.7",
        "1.21.6",
        "1.21.5",
        "1.21.4",
        "1.21.3",
        "1.21.1",
        "1.20.4",
        "1.19.4",
        "1.16.5",
        "1.12.2",
        "1.8.8"
    )
}

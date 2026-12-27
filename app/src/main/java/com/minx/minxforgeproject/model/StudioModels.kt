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
        "All Versions (1.21.1+)",
        "26.3",
        "26.2",
        "26.1",
        "1.21.5",
        "1.21.4",
        "1.21.3",
        "1.21.2",
        "1.21.1",
        "1.20.6",
        "1.20.4",
        "1.19.4",
        "1.18.2",
        "1.16.5",
        "1.12.2",
        "1.8.8"
    )

    val javaVersions = listOf(
        "Java 17",
        "Java 21",
        "Java 25"
    )

    val appTargets = listOf(
        "Android App",
        "Mobile Game"
    )

    val scriptTypes = listOf(
        "Custom Panel / Dashboard",
        "Server Setup",
        "Keepalive / Automation"
    )

    val launcherEngines = listOf(
        "Vanilla+ Optimized",
        "Fabric Modded Core",
        "NeoForge Edition Pack",
        "Multi-Version Standalone"
    )

    val launcherJvmPresets = listOf(
        "ZGC Low-Latency",
        "Shenandoah Ultra-Responsive",
        "Aikar Standard Flags",
        "High-Throughput G1GC"
    )
}

data class GeneratedFile(
    val path: String,
    val content: String
)

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: BuildMode = BuildMode.PLUGIN,
    val summary: String = "",
    val targetLabel: String = "",
    val modelUsed: String = "gemini-4-helium",
    val createdAt: Long = System.currentTimeMillis(),
    val files: List<GeneratedFile> = emptyList(),
    val usedDemoMode: Boolean = false,
    val lastPrompt: String = "",
    val githubRepo: String = "",
    val lastBuildSuccess: Boolean = true
)

data class BuildConfigState(
    val mode: BuildMode = BuildMode.PLUGIN,
    val projectName: String = "minx-universal-core",
    val targetPlatform: String = "Paper",
    val targetVersion: String = "1.21.1",
    val javaVersion: String = "Java 21",
    val prompt: String = "",
    val githubRepoName: String = "",
    val pushToGithubOnSuccess: Boolean = false,
    val updateTargetProjectId: String? = null,
    val updateTargetProjectName: String? = null,
    val existingFilesForUpdate: List<GeneratedFile> = emptyList()
)

data class StudioSettings(
    val geminiApiKey: String = "",
    val githubPat: String = "",
    val githubUsername: String = "",
    val smartFallbackEnabled: Boolean = true,
    val defaultModelId: String = GeminiModelCatalog.DEFAULT_MODEL_ID,
    val themePresetId: String = "obsidian_cyan",
    val accentColorHex: Long = 0xFF00E5FFL,
    val liquidButtonColorHex: Long = 0xFF0891B2L,
    val glowIntensity: Float = 0.85f
)

enum class StudioTab(val label: String) {
    BUILD("Build"),
    PROJECTS("Projects"),
    LIVE("Live"),
    SETTINGS("Settings")
}

enum class LogLevel(val label: String) {
    INFO("INFO"),
    MODEL("MODEL"),
    FALLBACK("FALLBACK"),
    SUCCESS("SUCCESS"),
    API("API"),
    WARN("WARN"),
    ERROR("ERROR")
}

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val level: LogLevel,
    val message: String
)

data class LiquidThemePreset(
    val id: String,
    val name: String,
    val accentHex: Long,
    val buttonHex: Long
)

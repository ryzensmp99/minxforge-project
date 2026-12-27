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
        "1.21.2",
        "1.21.1",
        "1.21",
        "1.20.6",
        "1.20.4",
        "1.19.4",
        "1.18.2",
        "1.16.5",
        "1.12.2",
        "1.8.8"
    )

    val javaVersions = listOf(
        "Java 21",
        "Java 25",
        "Java 27",
        "Java 17"
    )

    fun mapMinecraftVersionToJava(mcVersion: String): String {
        return when {
            mcVersion.contains("26.1") || mcVersion.contains("26.2") || mcVersion.contains("26.3") -> "Java 25"
            mcVersion.contains("above 26.3") || mcVersion.contains("Future") || mcVersion.contains("27") -> "Java 27"
            mcVersion.startsWith("1.21") || mcVersion.contains("Universal") -> "Java 21"
            mcVersion.startsWith("1.20") || mcVersion.startsWith("1.19") ||
            mcVersion.startsWith("1.18") || mcVersion.startsWith("1.16") ||
            mcVersion.startsWith("1.12") || mcVersion.startsWith("1.8") ||
            mcVersion.contains("Legacy") -> "Java 17"
            else -> "Java 21"
        }
    }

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
        "Standard Dynamic JVM",
        "GraalVM EE Optimized",
        "Aikar Performance Flags",
        "ZGC Ultra Low-Latency"
    )
}

data class BuildConfigState(
    val projectName: String = "MinxProject",
    val prompt: String = "",
    val mode: BuildMode = BuildMode.PLUGIN,
    val targetPlatform: String = "Paper",
    val minecraftVersion: String = "All Versions (Universal: 1.21+ & 26.x)",
    val javaVersion: String = "Java 21",
    val scriptType: String = "Custom Panel / Dashboard",
    val launcherEngine: String = "Vanilla+ Optimized",
    val autoCommitGitHub: Boolean = true,
    val updateTargetProjectId: String? = null,
    val updateTargetProjectName: String? = null
)

data class GeneratedFile(
    val path: String,
    val content: String
)

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: BuildMode,
    val summary: String,
    val targetLabel: String,
    val modelUsed: String,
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
    val themePresetId: String = "cyberpunk_liquid",
    val accentColorHex: Long = 0xFF00E5FFL,
    val liquidButtonColorHex: Long = 0xFF7C4DFFL,
    val glowIntensity: Float = 0.85f
)

enum class LogLevel(val label: String, val color: Long) {
    INFO("INFO", 0xFF81D4FA),
    SUCCESS("OK", 0xFF00E676),
    WARN("WARN", 0xFFFFB74D),
    ERROR("ERR", 0xFFFF5252),
    API("API", 0xFFB388FF),
    LLM("AI", 0xFF00E5FF),
    GIT("GIT", 0xFFE040FB),
    BUILD("BUILD", 0xFF76FF03)
}

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val level: LogLevel,
    val message: String
)

enum class StudioTab(val label: String) {
    BUILD("Build"),
    CONSOLE("Live Console"),
    PROJECTS("Projects"),
    SETTINGS("Settings")
}

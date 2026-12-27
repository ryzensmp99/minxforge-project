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
        "G1GC Balanced (4GB)",
        "ZGC Low-Latency (6GB+)",
        "Aikar's Optimized Flags",
        "Ultra-Light (2GB)"
    )

    val launcherAuthModes = listOf(
        "Microsoft + Offline Hybrid",
        "Microsoft OAuth Only",
        "Offline LAN Edition"
    )
}

data class BuildConfigState(
    val mode: BuildMode = BuildMode.PLUGIN,
    val projectName: String = "minx-skycore",
    val prompt: String = "",
    val pluginPlatform: String = "Paper",
    val pluginVersion: String = "All Versions (1.21.1+)",
    val pluginJavaVersion: String = "Java 21",
    val legacyViaVersionSupport: Boolean = true,
    val modLoader: String = "Fabric",
    val modVersion: String = "All Versions (1.21.1+)",
    val modJavaVersion: String = "Java 21",
    val appTarget: String = "Android App",
    val appIncludeGlassUi: Boolean = true,
    val appIncludeOfflineCache: Boolean = true,
    val scriptType: String = "Custom Panel / Dashboard",
    val scriptIncludeSystemd: Boolean = true,
    val scriptIncludeAutoRestart: Boolean = true,
    val launcherEditionName: String = "MinxCraft My Edition",
    val launcherEngine: String = "Vanilla+ Optimized",
    val launcherVersion: String = "All Versions (1.21.1+)",
    val launcherJavaVersion: String = "Java 21",
    val launcherAuthMode: String = "Microsoft + Offline Hybrid",
    val launcherJvmPreset: String = "ZGC Low-Latency (6GB+)",
    val launcherAutoUpdater: Boolean = true,
    val launcherBundledMods: Boolean = true,
    val launcherCustomTheme: Boolean = true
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
    val files: List<GeneratedFile>,
    val usedDemoMode: Boolean = false
)

enum class LogLevel(val label: String) {
    INFO("INFO"),
    MODEL("MODEL"),
    FALLBACK("FALLBACK"),
    API("API"),
    SUCCESS("OK"),
    WARN("WARN"),
    ERROR("ERR")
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
    val bgTop: Long,
    val bgMid: Long,
    val bgBottom: Long,
    val surfaceAlpha: Float,
    val accentColor: Long,
    val liquidButtonColor: Long,
    val glowSecondary: Long
)

object ThemeCatalog {
    val presets: List<LiquidThemePreset> = listOf(
        LiquidThemePreset(
            id = "cyber_liquid",
            name = "Cyber Liquid",
            bgTop = 0xFF060A16,
            bgMid = 0xFF0C1530,
            bgBottom = 0xFF090D1F,
            surfaceAlpha = 0.62f,
            accentColor = 0xFF00E5FF,
            liquidButtonColor = 0xFF6C5CE7,
            glowSecondary = 0xFF9D4EDD
        ),
        LiquidThemePreset(
            id = "helium_void",
            name = "Helium Void",
            bgTop = 0xFF070614,
            bgMid = 0xFF150E2E,
            bgBottom = 0xFF0B0A1D,
            surfaceAlpha = 0.60f,
            accentColor = 0xFFB388FF,
            liquidButtonColor = 0xFF00B8D4,
            glowSecondary = 0xFFEA80FC
        ),
        LiquidThemePreset(
            id = "neon_aurora",
            name = "Neon Aurora",
            bgTop = 0xFF041016,
            bgMid = 0xFF06252C,
            bgBottom = 0xFF07131D,
            surfaceAlpha = 0.58f,
            accentColor = 0xFF1DE9B6,
            liquidButtonColor = 0xFF00B0FF,
            glowSecondary = 0xFF69F0AE
        ),
        LiquidThemePreset(
            id = "solar_forge",
            name = "Solar Forge",
            bgTop = 0xFF14080A,
            bgMid = 0xFF281018,
            bgBottom = 0xFF120A14,
            surfaceAlpha = 0.60f,
            accentColor = 0xFFFF9100,
            liquidButtonColor = 0xFFFF1744,
            glowSecondary = 0xFFFFD740
        ),
        LiquidThemePreset(
            id = "emerald_pulse",
            name = "Emerald Pulse",
            bgTop = 0xFF050F0B,
            bgMid = 0xFF092418,
            bgBottom = 0xFF06130E,
            surfaceAlpha = 0.60f,
            accentColor = 0xFF00E676,
            liquidButtonColor = 0xFF00BFA5,
            glowSecondary = 0xFF64FFDA
        )
    )

    val accentSwatches: List<Long> = listOf(
        0xFF00E5FF,
        0xFF1DE9B6,
        0xFFB388FF,
        0xFFFF4081,
        0xFFFF9100,
        0xFF00E676,
        0xFF40C4FF,
        0xFFFFD740
    )

    val buttonSwatches: List<Long> = listOf(
        0xFF6C5CE7,
        0xFF00B8D4,
        0xFF00B0FF,
        0xFFD500F9,
        0xFFFF1744,
        0xFF00BFA5,
        0xFF2979FF,
        0xFFFF6D00
    )
}

data class StudioSettings(
    val geminiApiKey: String = "",
    val githubPat: String = "",
    val githubUsername: String = "",
    val smartFallbackEnabled: Boolean = true,
    val defaultModelId: String = GeminiModelCatalog.DEFAULT_MODEL_ID,
    val themePresetId: String = "cyber_liquid",
    val accentColorHex: Long = 0xFF00E5FF,
    val liquidButtonColorHex: Long = 0xFF6C5CE7,
    val glowIntensity: Float = 0.85f
)

enum class StudioTab(val label: String) {
    BUILD("Build"),
    PROJECTS("Projects"),
    LIVE("Live"),
    SETTINGS("Settings")
}

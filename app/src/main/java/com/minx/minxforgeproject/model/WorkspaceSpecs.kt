package com.minx.minxforgeproject.model

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.reflect.Modifier

enum class WorkspaceAppSubMode(val label: String) {
    ANDROID_APP("Android App"),
    GAME("3D/2D Game")
}

object WorkspaceSpecs {

    const val UNIVERSAL_MC_VERSION = "All Versions (Universal: 1.21+ & 26.x)"
    const val LATEST_MC_VERSION = "Latest / Future (above 26.3)"

    val java21McVersions = listOf(
        "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5",
        "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11"
    )

    val java25McVersions = listOf("26.1", "26.2", "26.3")

    val legacyJava17McVersions = listOf(
        "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.18.2", "1.16.5", "1.12.2", "1.8.8"
    )

    val minecraftVersions: List<String> = buildList {
        add(UNIVERSAL_MC_VERSION)
        add(LATEST_MC_VERSION)
        addAll(java25McVersions.reversed())
        addAll(java21McVersions.reversed())
        addAll(legacyJava17McVersions)
    }

    val launcherMinecraftVersions: List<String> = buildList {
        add(UNIVERSAL_MC_VERSION)
        add(LATEST_MC_VERSION)
        addAll(java25McVersions.reversed())
        addAll(java21McVersions.reversed())
    }

    val javaRuntimes = listOf("Java 17", "Java 21", "Java 25", "Java 27")

    val pluginPlatforms = listOf(
        "Paper", "Spigot", "Purpur", "Bukkit", "Velocity", "BungeeCord", "Folia"
    )

    val buildTools = listOf("Maven", "Gradle")

    val pluginApis = listOf(
        "Vault", "PlaceholderAPI", "LuckPerms", "WorldGuard", "EssentialsX", "ProtocolLib"
    )

    val modLoaders = listOf("Fabric", "Forge", "NeoForge", "Quilt")
    val modEnvironments = listOf("Client", "Server", "Both")

    val androidAppStacks = listOf("Kotlin + Jetpack Compose", "Java XML", "WebView")
    val androidAppFeatures = listOf("Material 3 UI", "Firebase Ready", "API Ready", "One-Click APK Build")

    val gameEngines = listOf("Godot", "Unity-ready", "LibGDX", "WebGL/Three.js")
    val gameGenres = listOf("Car Racing", "Open-World Survival", "Action", "2D Arcade")
    val realismPresets = listOf(
        "PBR Materials",
        "Soft Shadows",
        "HDRI Lighting",
        "Planar Reflections",
        "Volumetric Fog",
        "Particle System",
        "Color Grading"
    )
    val gameFeatures = listOf("Touch Controls", "Offline Bots", "Multiplayer Ready")

    val scriptTemplates = listOf(
        "install.sh Bash Installer",
        "Minecraft Panel (MinxPanel / Pterodactyl)",
        "Docker / Compose",
        "Python / Node Bot",
        "tmux Keepalive / Auto-Restart"
    )
    val scriptOsTargets = listOf("Ubuntu / Debian", "Termux", "GitHub Codespaces")
    val scriptTunnels = listOf("None", "Playit.gg", "Cloudflare", "ngrok")

    val launcherEngines = listOf("PojavLauncher", "ZalithLauncher", "Horizon-style Lightweight")
    val jvmGcPresets = listOf("G1GC (Balanced)", "ZGC (Low Latency)", "Shenandoah", "ParallelGC (Legacy)")
    val fpsBoostPresets = listOf("Ultra FPS (Sodium + Lithium)", "Balanced", "Shaders Quality", "Vanilla")

    val exactFallbackModels = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    fun mapMcVersionToJava(mcVersion: String): String {
        val v = mcVersion.trim()
        return when {
            v.startsWith("All Versions", ignoreCase = true) -> "Java 21"
            v.contains("Latest", ignoreCase = true) ||
                v.contains("Future", ignoreCase = true) ||
                v.contains("above 26.3", ignoreCase = true) -> "Java 27"
            isAbove26Point3(v) -> "Java 27"
            v.startsWith("26.") -> "Java 25"
            v.startsWith("1.21") -> "Java 21"
            else -> "Java 17"
        }
    }

    private fun isAbove26Point3(version: String): Boolean {
        val match = Regex("^(\\d+)\\.(\\d+)").find(version.trim()) ?: return false
        val major = match.groupValues[1].toIntOrNull() ?: return false
        val minor = match.groupValues[2].toIntOrNull() ?: return false
        return major > 26 || (major == 26 && minor > 3)
    }

    fun javaRuntimeHint(mcVersion: String): String {
        val java = mapMcVersionToJava(mcVersion)
        return when {
            mcVersion == UNIVERSAL_MC_VERSION -> "$java • Universal cross-version (api-version: '1.21' + safe reflection)"
            java == "Java 27" -> "$java • Experimental / Upcoming builds above 26.3"
            java == "Java 25" -> "$java • Minecraft 26.1 – 26.3"
            java == "Java 21" -> "$java • Minecraft 1.21 – 1.21.11"
            else -> "$java • Legacy versions below 1.21"
        }
    }

    fun fabricLoaderForMc(mcVersion: String): String {
        return when {
            mcVersion == UNIVERSAL_MC_VERSION -> "0.16.14"
            mapMcVersionToJava(mcVersion) == "Java 27" -> "0.18.0-exp"
            mapMcVersionToJava(mcVersion) == "Java 25" -> "0.17.2"
            mcVersion.startsWith("1.21.11") || mcVersion.startsWith("1.21.10") -> "0.16.14"
            mcVersion.startsWith("1.21.9") || mcVersion.startsWith("1.21.8") || mcVersion.startsWith("1.21.7") -> "0.16.14"
            mcVersion.startsWith("1.21.6") || mcVersion.startsWith("1.21.5") -> "0.16.10"
            mcVersion.startsWith("1.21.4") -> "0.16.9"
            mcVersion.startsWith("1.21.3") || mcVersion.startsWith("1.21.2") -> "0.16.7"
            mcVersion.startsWith("1.21") -> "0.16.5"
            else -> "0.15.11"
        }
    }

    fun fabricApiForMc(mcVersion: String): String {
        return when {
            mcVersion == UNIVERSAL_MC_VERSION -> "0.115.0+1.21.4"
            mapMcVersionToJava(mcVersion) == "Java 27" -> "0.135.0+future"
            mcVersion == "26.3" -> "0.130.0+26.3"
            mcVersion == "26.2" -> "0.128.0+26.2"
            mcVersion == "26.1" -> "0.125.0+26.1"
            mcVersion == "1.21.11" -> "0.122.0+1.21.11"
            mcVersion == "1.21.10" -> "0.120.0+1.21.10"
            mcVersion == "1.21.9" -> "0.119.0+1.21.9"
            mcVersion == "1.21.8" -> "0.118.0+1.21.8"
            mcVersion == "1.21.7" -> "0.117.0+1.21.7"
            mcVersion == "1.21.6" -> "0.116.0+1.21.6"
            mcVersion == "1.21.5" -> "0.115.0+1.21.5"
            mcVersion == "1.21.4" -> "0.114.0+1.21.4"
            mcVersion == "1.21.3" -> "0.109.0+1.21.3"
            mcVersion == "1.21.2" -> "0.106.0+1.21.2"
            mcVersion == "1.21.1" -> "0.104.0+1.21.1"
            mcVersion == "1.21" -> "0.100.8+1.21"
            mcVersion == "1.20.6" -> "0.100.0+1.20.6"
            mcVersion == "1.20.4" -> "0.97.2+1.20.4"
            else -> "0.92.2+1.20.1"
        }
    }
}

data class WorkspaceConfigState(
    val activeMode: BuildMode = BuildMode.PLUGIN,
    // Plugin
    val pluginPlatform: String = "Paper",
    val pluginBuildTool: String = "Gradle",
    val pluginMcVersion: String = WorkspaceSpecs.UNIVERSAL_MC_VERSION,
    val pluginJavaVersion: String = "Java 21",
    val pluginApis: Set<String> = emptySet(),
    // Mod
    val modLoader: String = "Fabric",
    val modMcVersion: String = WorkspaceSpecs.UNIVERSAL_MC_VERSION,
    val modJavaVersion: String = "Java 21",
    val modEnvironment: String = "Both",
    val modMixinEnabled: Boolean = true,
    val modMenuEnabled: Boolean = true,
    // App
    val appSubMode: WorkspaceAppSubMode = WorkspaceAppSubMode.ANDROID_APP,
    val androidStack: String = "Kotlin + Jetpack Compose",
    val androidFeatures: Set<String> = setOf("Material 3 UI", "One-Click APK Build"),
    val gameEngine: String = "Godot",
    val gameGenre: String = "Car Racing",
    val gameRealismPresets: Set<String> = setOf("PBR Materials", "Soft Shadows", "HDRI Lighting"),
    val gameFeatures: Set<String> = setOf("Touch Controls", "Offline Bots"),
    // Script
    val scriptTemplate: String = "install.sh Bash Installer",
    val scriptOsTarget: String = "Ubuntu / Debian",
    val scriptTunnel: String = "Playit.gg",
    val scriptTmuxKeepalive: Boolean = true,
    // My Edition (Launcher)
    val launcherBaseEngine: String = "PojavLauncher",
    val launcherMcVersion: String = WorkspaceSpecs.UNIVERSAL_MC_VERSION,
    val launcherJavaVersion: String = "Java 21",
    val launcherGcPreset: String = "G1GC (Balanced)",
    val launcherRamMb: Int = 4096,
    val launcherFpsPreset: String = "Ultra FPS (Sodium + Lithium)",
    val launcherControlEditor: Boolean = true,
    val launcherElyBySkins: Boolean = true,
    val launcherModpackShaders: Boolean = true,
    // AI fallback mirrors
    val primaryModelId: String = "gemini-4-hydrogen",
    val autoFallbackModels: Boolean = true,
    val autoFixOnBuildError: Boolean = true
)

object WorkspaceConfigStore {

    private const val TAG = "WorkspaceConfigStore"
    private const val PREFS_NAME = "minxforge_workspace_specs"

    private val _state = MutableStateFlow(WorkspaceConfigState())
    val state: StateFlow<WorkspaceConfigState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    @Volatile
    private var prefs: SharedPreferences? = null

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                val master = MinxForgeConfigStore.config.value
                val modeName = sp.getString("active_mode", BuildMode.PLUGIN.name) ?: BuildMode.PLUGIN.name
                val mode = try { BuildMode.valueOf(modeName) } catch (_: Throwable) { BuildMode.PLUGIN }
                val subName = sp.getString("app_sub_mode", WorkspaceAppSubMode.ANDROID_APP.name) ?: WorkspaceAppSubMode.ANDROID_APP.name
                val subMode = try { WorkspaceAppSubMode.valueOf(subName) } catch (_: Throwable) { WorkspaceAppSubMode.ANDROID_APP }

                _state.value = WorkspaceConfigState(
                    activeMode = mode,
                    pluginPlatform = sp.getString("plugin_platform", "Paper") ?: "Paper",
                    pluginBuildTool = sp.getString("plugin_build_tool", "Gradle") ?: "Gradle",
                    pluginMcVersion = sp.getString("plugin_mc_version", WorkspaceSpecs.UNIVERSAL_MC_VERSION) ?: WorkspaceSpecs.UNIVERSAL_MC_VERSION,
                    pluginJavaVersion = sp.getString("plugin_java_version", "Java 21") ?: "Java 21",
                    pluginApis = sp.getStringSet("plugin_apis", emptySet())?.toSet() ?: emptySet(),
                    modLoader = sp.getString("mod_loader", "Fabric") ?: "Fabric",
                    modMcVersion = sp.getString("mod_mc_version", WorkspaceSpecs.UNIVERSAL_MC_VERSION) ?: WorkspaceSpecs.UNIVERSAL_MC_VERSION,
                    modJavaVersion = sp.getString("mod_java_version", "Java 21") ?: "Java 21",
                    modEnvironment = sp.getString("mod_environment", "Both") ?: "Both",
                    modMixinEnabled = sp.getBoolean("mod_mixin", true),
                    modMenuEnabled = sp.getBoolean("mod_menu", true),
                    appSubMode = subMode,
                    androidStack = sp.getString("android_stack", "Kotlin + Jetpack Compose") ?: "Kotlin + Jetpack Compose",
                    androidFeatures = sp.getStringSet("android_features", setOf("Material 3 UI", "One-Click APK Build"))?.toSet() ?: setOf("Material 3 UI", "One-Click APK Build"),
                    gameEngine = sp.getString("game_engine", "Godot") ?: "Godot",
                    gameGenre = sp.getString("game_genre", "Car Racing") ?: "Car Racing",
                    gameRealismPresets = sp.getStringSet("game_realism", setOf("PBR Materials", "Soft Shadows", "HDRI Lighting"))?.toSet() ?: setOf("PBR Materials", "Soft Shadows", "HDRI Lighting"),
                    gameFeatures = sp.getStringSet("game_features", setOf("Touch Controls", "Offline Bots"))?.toSet() ?: setOf("Touch Controls", "Offline Bots"),
                    scriptTemplate = sp.getString("script_template", "install.sh Bash Installer") ?: "install.sh Bash Installer",
                    scriptOsTarget = sp.getString("script_os", "Ubuntu / Debian") ?: "Ubuntu / Debian",
                    scriptTunnel = sp.getString("script_tunnel", "Playit.gg") ?: "Playit.gg",
                    scriptTmuxKeepalive = sp.getBoolean("script_tmux", true),
                    launcherBaseEngine = sp.getString("launcher_engine", "PojavLauncher") ?: "PojavLauncher",
                    launcherMcVersion = sp.getString("launcher_mc_version", WorkspaceSpecs.UNIVERSAL_MC_VERSION) ?: WorkspaceSpecs.UNIVERSAL_MC_VERSION,
                    launcherJavaVersion = sp.getString("launcher_java_version", "Java 21") ?: "Java 21",
                    launcherGcPreset = sp.getString("launcher_gc", "G1GC (Balanced)") ?: "G1GC (Balanced)",
                    launcherRamMb = sp.getInt("launcher_ram_mb", 4096).coerceIn(1024, 12288),
                    launcherFpsPreset = sp.getString("launcher_fps", "Ultra FPS (Sodium + Lithium)") ?: "Ultra FPS (Sodium + Lithium)",
                    launcherControlEditor = sp.getBoolean("launcher_controls", true),
                    launcherElyBySkins = sp.getBoolean("launcher_elyby", true),
                    launcherModpackShaders = sp.getBoolean("launcher_modpack", true),
                    primaryModelId = MinxForgeConfigStore.sanitizeModelId(master.primaryModelId),
                    autoFallbackModels = master.autoFallbackEnabled,
                    autoFixOnBuildError = master.autoFixOnBuildError
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to load workspace preferences", e)
            } finally {
                loaded = true
            }
        }
    }

    fun update(context: Context, transform: (WorkspaceConfigState) -> WorkspaceConfigState) {
        ensureLoaded(context)
        val next = transform(_state.value)
        _state.value = next
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit()
                .putString("active_mode", next.activeMode.name)
                .putString("plugin_platform", next.pluginPlatform)
                .putString("plugin_build_tool", next.pluginBuildTool)
                .putString("plugin_mc_version", next.pluginMcVersion)
                .putString("plugin_java_version", next.pluginJavaVersion)
                .putStringSet("plugin_apis", next.pluginApis.toHashSet())
                .putString("mod_loader", next.modLoader)
                .putString("mod_mc_version", next.modMcVersion)
                .putString("mod_java_version", next.modJavaVersion)
                .putString("mod_environment", next.modEnvironment)
                .putBoolean("mod_mixin", next.modMixinEnabled)
                .putBoolean("mod_menu", next.modMenuEnabled)
                .putString("app_sub_mode", next.appSubMode.name)
                .putString("android_stack", next.androidStack)
                .putStringSet("android_features", next.androidFeatures.toHashSet())
                .putString("game_engine", next.gameEngine)
                .putString("game_genre", next.gameGenre)
                .putStringSet("game_realism", next.gameRealismPresets.toHashSet())
                .putStringSet("game_features", next.gameFeatures.toHashSet())
                .putString("script_template", next.scriptTemplate)
                .putString("script_os", next.scriptOsTarget)
                .putString("script_tunnel", next.scriptTunnel)
                .putBoolean("script_tmux", next.scriptTmuxKeepalive)
                .putString("launcher_engine", next.launcherBaseEngine)
                .putString("launcher_mc_version", next.launcherMcVersion)
                .putString("launcher_java_version", next.launcherJavaVersion)
                .putString("launcher_gc", next.launcherGcPreset)
                .putInt("launcher_ram_mb", next.launcherRamMb)
                .putString("launcher_fps", next.launcherFpsPreset)
                .putBoolean("launcher_controls", next.launcherControlEditor)
                .putBoolean("launcher_elyby", next.launcherElyBySkins)
                .putBoolean("launcher_modpack", next.launcherModpackShaders)
                .apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to save workspace preferences", e)
        }
    }

    fun buildPromptAppendix(): String {
        val w = _state.value
        return buildString {
            appendLine("=== MINXFORGE WORKSPACE SPECIFICATION ===")
            appendLine("Mode: ${w.activeMode.label}")
            when (w.activeMode) {
                BuildMode.PLUGIN -> {
                    appendLine("Server Platform: ${w.pluginPlatform}")
                    appendLine("Build Tool: ${w.pluginBuildTool}")
                    appendLine("Target MC Version: ${w.pluginMcVersion}")
                    appendLine("Java Runtime: ${w.pluginJavaVersion}")
                    if (w.pluginMcVersion == WorkspaceSpecs.UNIVERSAL_MC_VERSION) {
                        appendLine("Universal Compatibility Rule: Use api-version: '1.21' in plugin.yml and safe API/reflection version checks so the plugin runs across Minecraft 1.21+ and 26.x without NoSuchMethodError/NoClassDefFoundError.")
                    }
                    appendLine("Optional APIs: ${if (w.pluginApis.isEmpty()) "None" else w.pluginApis.joinToString(", ")}")
                }
                BuildMode.MOD -> {
                    appendLine("Mod Loader: ${w.modLoader}")
                    appendLine("Target MC Version: ${w.modMcVersion}")
                    appendLine("Java Runtime: ${w.modJavaVersion}")
                    if (w.modLoader.equals("Fabric", ignoreCase = true) || w.modLoader.equals("Quilt", ignoreCase = true)) {
                        appendLine("Fabric Loader Version: ${WorkspaceSpecs.fabricLoaderForMc(w.modMcVersion)}")
                        appendLine("Fabric API Version: ${WorkspaceSpecs.fabricApiForMc(w.modMcVersion)}")
                    }
                    appendLine("Environment: ${w.modEnvironment}")
                    appendLine("Mixin Config: ${if (w.modMixinEnabled) "Enabled" else "Disabled"}")
                    appendLine("ModMenu Integration: ${if (w.modMenuEnabled) "Enabled" else "Disabled"}")
                    if (w.modMcVersion == WorkspaceSpecs.UNIVERSAL_MC_VERSION) {
                        appendLine("Universal Compatibility Rule: Provide safe multi-version reflection/abstraction guards for 1.21+ and 26.x.")
                    }
                }
                BuildMode.APP -> {
                    appendLine("App Sub-Mode: ${w.appSubMode.label}")
                    if (w.appSubMode == WorkspaceAppSubMode.ANDROID_APP) {
                        appendLine("Tech Stack: ${w.androidStack}")
                        appendLine("Included Features: ${w.androidFeatures.joinToString(", ")}")
                    } else {
                        appendLine("Game Engine: ${w.gameEngine}")
                        appendLine("Genre: ${w.gameGenre}")
                        appendLine("Realism Presets: ${if (w.gameRealismPresets.isEmpty()) "Standard" else w.gameRealismPresets.joinToString(", ")}")
                        appendLine("Game Features: ${w.gameFeatures.joinToString(", ")}")
                    }
                }
                BuildMode.SCRIPT -> {
                    appendLine("Script Template: ${w.scriptTemplate}")
                    appendLine("Target OS: ${w.scriptOsTarget}")
                    appendLine("Tunnel Provider: ${w.scriptTunnel}")
                    appendLine("tmux Keepalive/Auto-Restart: ${if (w.scriptTmuxKeepalive) "Enabled" else "Disabled"}")
                }
                BuildMode.LAUNCHER -> {
                    appendLine("Base Engine: ${w.launcherBaseEngine}")
                    appendLine("Target MC Version: ${w.launcherMcVersion}")
                    appendLine("Java Runtime: ${w.launcherJavaVersion}")
                    appendLine("JVM GC Preset: ${w.launcherGcPreset}")
                    appendLine("RAM Allocation: ${w.launcherRamMb} MB")
                    appendLine("FPS Boost Preset: ${w.launcherFpsPreset}")
                    appendLine("Custom Control Editor: ${if (w.launcherControlEditor) "Enabled" else "Disabled"}")
                    appendLine("Ely.by Skin Support: ${if (w.launcherElyBySkins) "Enabled" else "Disabled"}")
                    appendLine("Modpack/Shader Loader: ${if (w.launcherModpackShaders) "Enabled" else "Disabled"}")
                }
            }
            if (MinxForgeConfigStore.config.value.autoFixOnBuildError) {
                appendLine("Self-Check: Ensure zero syntax errors, clean imports, and valid build configuration.")
            }
        }.trim()
    }
}

object BuildConfigBridge {

    private const val TAG = "BuildConfigBridge"
    private const val MASTER_PREFS_NAME = "minxforge_master_config"
    private const val KEY_PRIMARY_MODEL = "primary_model_id"
    private const val KEY_AUTO_FALLBACK = "auto_fallback_enabled"
    private const val KEY_AUTO_FIX = "auto_fix_on_build_error"

    private fun backingFields(clazz: Class<*>): List<java.lang.reflect.Field> {
        return clazz.declaredFields.filter {
            !Modifier.isStatic(it.modifiers) && !it.isSynthetic
        }
    }

    fun readMode(config: BuildConfigState): BuildMode {
        return try {
            val f = backingFields(config.javaClass).firstOrNull { it.type == BuildMode::class.java } ?: return BuildMode.PLUGIN
            f.isAccessible = true
            (f.get(config) as? BuildMode) ?: BuildMode.PLUGIN
        } catch (_: Throwable) {
            BuildMode.PLUGIN
        }
    }

    fun writeMode(config: BuildConfigState, mode: BuildMode): BuildConfigState {
        return mutateSingleField(config, predicate = { it.type == BuildMode::class.java }, newValue = mode)
    }

    fun readString(config: BuildConfigState, candidates: List<String>): String {
        return try {
            val lower = candidates.map { it.lowercase() }
            val f = backingFields(config.javaClass).firstOrNull {
                it.type == String::class.java && lower.contains(it.name.lowercase())
            } ?: return ""
            f.isAccessible = true
            (f.get(config) as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }

    fun writeString(config: BuildConfigState, candidates: List<String>, value: String): BuildConfigState {
        val lower = candidates.map { it.lowercase() }
        return mutateSingleField(
            config = config,
            predicate = { it.type == String::class.java && lower.contains(it.name.lowercase()) },
            newValue = value
        )
    }

    fun writeBoolean(config: BuildConfigState, candidates: List<String>, value: Boolean): BuildConfigState {
        val lower = candidates.map { it.lowercase() }
        return mutateSingleField(
            config = config,
            predicate = {
                (it.type == Boolean::class.javaPrimitiveType || it.type == java.lang.Boolean::class.java) &&
                    lower.contains(it.name.lowercase())
            },
            newValue = value
        )
    }

    fun syncWorkspaceToBuildConfig(config: BuildConfigState, workspace: WorkspaceConfigState): BuildConfigState {
        var updated = writeMode(config, workspace.activeMode)
        // Keep background commit behavior automatic/built-in
        updated = writeBoolean(
            updated,
            listOf("autoCommit", "autoGitHubCommit", "autoPushGitHub", "autoCommitToGitHub", "autoPush", "commitToGitHub"),
            true
        )
        when (workspace.activeMode) {
            BuildMode.PLUGIN -> {
                updated = writeString(updated, listOf("platform", "serverPlatform", "pluginPlatform"), workspace.pluginPlatform)
                updated = writeString(updated, listOf("buildTool", "pluginBuildTool"), workspace.pluginBuildTool)
                updated = writeString(updated, listOf("mcVersion", "minecraftVersion", "targetMcVersion"), workspace.pluginMcVersion)
                updated = writeString(updated, listOf("javaVersion", "targetJavaVersion", "javaRuntime"), workspace.pluginJavaVersion)
            }
            BuildMode.MOD -> {
                updated = writeString(updated, listOf("modLoader", "loader", "platform"), workspace.modLoader)
                updated = writeString(updated, listOf("mcVersion", "minecraftVersion", "targetMcVersion"), workspace.modMcVersion)
                updated = writeString(updated, listOf("javaVersion", "targetJavaVersion", "javaRuntime"), workspace.modJavaVersion)
                updated = writeString(updated, listOf("environment", "modEnvironment"), workspace.modEnvironment)
            }
            BuildMode.APP -> {
                updated = writeString(
                    updated,
                    listOf("appType", "appSubMode", "appCategory"),
                    workspace.appSubMode.label
                )
                if (workspace.appSubMode == WorkspaceAppSubMode.GAME) {
                    updated = writeString(updated, listOf("gameEngine", "engine"), workspace.gameEngine)
                    updated = writeString(updated, listOf("gameGenre", "genre"), workspace.gameGenre)
                }
            }
            BuildMode.SCRIPT -> {
                updated = writeString(updated, listOf("scriptType", "scriptTemplate"), workspace.scriptTemplate)
                updated = writeString(updated, listOf("osTarget", "scriptOs"), workspace.scriptOsTarget)
                updated = writeString(updated, listOf("tunnel", "tunnelProvider"), workspace.scriptTunnel)
            }
            BuildMode.LAUNCHER -> {
                updated = writeString(updated, listOf("launcherEngine", "baseEngine"), workspace.launcherBaseEngine)
                updated = writeString(updated, listOf("mcVersion", "minecraftVersion", "targetMcVersion"), workspace.launcherMcVersion)
                updated = writeString(updated, listOf("javaVersion", "targetJavaVersion", "javaRuntime"), workspace.launcherJavaVersion)
            }
        }
        return updated
    }

    fun syncMasterModelConfig(
        context: Context,
        primaryModelId: String? = null,
        autoFallbackEnabled: Boolean? = null,
        autoFixOnBuildError: Boolean? = null
    ) {
        try {
            val sp = context.applicationContext.getSharedPreferences(MASTER_PREFS_NAME, Context.MODE_PRIVATE)
            val editor = sp.edit()
            val current = MinxForgeConfigStore.config.value
            val nextPrimary = primaryModelId?.let { MinxForgeConfigStore.sanitizeModelId(it) } ?: current.primaryModelId
            val nextFallback = autoFallbackEnabled ?: current.autoFallbackEnabled
            val nextAutoFix = autoFixOnBuildError ?: current.autoFixOnBuildError

            editor.putString(KEY_PRIMARY_MODEL, nextPrimary)
            editor.putBoolean(KEY_AUTO_FALLBACK, nextFallback)
            editor.putBoolean(KEY_AUTO_FIX, nextAutoFix)
            editor.apply()

            if (primaryModelId != null) {
                MinxForgeConfigStore.setActiveModel(nextPrimary)
            }

            // Update MinxForgeConfigStore._config MutableStateFlow cleanly so Settings & Build stay live-synced
            val storeClass = MinxForgeConfigStore::class.java
            val flowField = storeClass.declaredFields.firstOrNull { it.name == "_config" }
            if (flowField != null) {
                flowField.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val flow = flowField.get(MinxForgeConfigStore) as? MutableStateFlow<com.minx.minxforgeproject.engine.MinxForgeConfig>
                if (flow != null) {
                    flow.value = flow.value.copy(
                        primaryModelId = nextPrimary,
                        autoFallbackEnabled = nextFallback,
                        autoFixOnBuildError = nextAutoFix
                    )
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed syncing master config", e)
        }
    }

    private fun mutateSingleField(
        config: BuildConfigState,
        predicate: (java.lang.reflect.Field) -> Boolean,
        newValue: Any
    ): BuildConfigState {
        return try {
            val clazz = config.javaClass
            val fields = backingFields(clazz)
            val targetIndex = fields.indexOfFirst(predicate)
            if (targetIndex == -1) return config

            val ctor = clazz.declaredConstructors.firstOrNull { c ->
                c.parameterCount == fields.size &&
                    c.parameterTypes.indices.all { idx -> c.parameterTypes[idx] == fields[idx].type }
            } ?: return config

            ctor.isAccessible = true
            val args = Array<Any?>(fields.size) { idx ->
                val f = fields[idx]
                f.isAccessible = true
                if (idx == targetIndex) newValue else f.get(config)
            }
            ctor.newInstance(*args) as BuildConfigState
        } catch (_: Throwable) {
            config
        }
    }
}

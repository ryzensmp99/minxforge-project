package com.minx.minxforgeproject.engine

import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.WorkspaceConfigState

object PromptBuilder {

    fun buildPrompt(
        mode: BuildMode,
        userPrompt: String,
        projectName: String = "MinxProject",
        packageName: String = "com.minx.project",
        targetVersion: String = "",
        githubRepoName: String = "",
        existingFilesForUpdate: List<GeneratedFile> = emptyList(),
        config: WorkspaceConfigState = WorkspaceConfigState()
    ): String {
        val sb = StringBuilder()
        sb.append("You are MinxForge AI, an expert automated software architect and senior full-stack engineer.\n")
        sb.append("Produce a COMPLETE, production-ready, compilable workspace for the following project specification.\n\n")
        sb.append("PROJECT TYPE: ").append(mode.name).append(" (").append(mode.label).append(")\n")
        sb.append("PROJECT NAME: ").append(projectName).append("\n")
        sb.append("PACKAGE: ").append(packageName).append("\n")
        if (targetVersion.isNotBlank()) {
            sb.append("TARGET VERSION: ").append(targetVersion).append("\n")
        }
        if (githubRepoName.isNotBlank()) {
            sb.append("REPOSITORY NAME: ").append(githubRepoName).append("\n")
        }

        val formattedConfig = formatWorkspaceConfig(config)
        if (formattedConfig.isNotBlank()) {
            sb.append("\nWORKSPACE CONFIGURATION:\n")
            sb.append(formattedConfig).append("\n")
        }

        sb.append("\nMODE-SPECIFIC ARCHITECTURE REQUIREMENTS:\n")
        sb.append(modeInstructions(mode, targetVersion)).append("\n\n")

        sb.append("USER INSTRUCTIONS:\n").append(userPrompt.trim()).append("\n\n")

        if (existingFilesForUpdate.isNotEmpty()) {
            sb.append("EXISTING WORKSPACE FILES TO UPDATE OR AUGMENT:\n")
            existingFilesForUpdate.take(20).forEach { file ->
                sb.append("--- FILE: ").append(file.path).append(" ---\n")
                sb.append(file.content.take(1500)).append("\n\n")
            }
        }

        sb.append("OUTPUT FORMAT INSTRUCTIONS:\n")
        sb.append("Return ALL workspace files using markdown code blocks tagged with their relative path, formatted exactly as:\n")
        sb.append("--- FILE: path/to/file.ext ---\n")
        sb.append("```language\n")
        sb.append("// complete file content here\n")
        sb.append("```\n\n")
        sb.append("CRITICAL RULES:\n")
        sb.append("1. Never generate a GENERATED_BLUEPRINT.md or summary-only stub.\n")
        sb.append("2. Never omit code with placeholders like '// TODO', '...', or '// rest of implementation'.\n")
        sb.append("3. Include full build scripts (pom.xml, build.gradle.kts, fabric.mod.json, plugin.yml, install.sh, AndroidManifest.xml, etc.) matching the selected runtime and versions.\n")
        sb.append("4. Include a GitHub Actions workflow (.github/workflows/build.yml) configured for the exact selected Java/Android/Build toolchain.\n")

        return sb.toString()
    }

    private fun formatWorkspaceConfig(config: WorkspaceConfigState): String {
        val raw = config.toString().trim()
        val start = raw.indexOf('(')
        val end = raw.lastIndexOf(')')
        val inner = if (start != -1 && end > start) {
            raw.substring(start + 1, end)
        } else {
            raw
        }
        if (inner.isBlank()) return ""
        return inner
            .replace(", ", "\n- ")
            .let { "- $it" }
    }

    private fun modeInstructions(mode: BuildMode, targetVersion: String): String {
        val isUniversalMc = targetVersion.contains("All Versions", ignoreCase = true) ||
            targetVersion.contains("Universal", ignoreCase = true)

        return when (mode) {
            BuildMode.PLUGIN -> buildString {
                append("- Build a complete Minecraft server plugin matching the selected Platform (Paper/Spigot/Purpur/Bukkit/Velocity/BungeeCord/Folia), Build Tool (Maven/Gradle), and hooked APIs (Vault/PlaceholderAPI/LuckPerms/WorldGuard/EssentialsX/ProtocolLib).\n")
                append("- Enforce exact Java runtime compatibility: Java 21 for 1.21-1.21.11, Java 25 for 26.1-26.3, Java 27 for >26.3/Latest, and Java 17 for legacy <1.21.\n")
                if (isUniversalMc) {
                    append("- UNIVERSAL CROSS-VERSION MODE: Set api-version: '1.21' in plugin.yml/paper-plugin.yml and guard newer 1.21.x / 26.x API calls with safe reflection/class-presence checks so a single JAR runs cleanly across 1.21+ and 26.x.\n")
                }
                append("- For Folia, use RegionScheduler / AsyncScheduler instead of global BukkitRunnable where appropriate.\n")
                append("- Include full plugin.yml (or velocity-plugin.json / bungee.yml), config.yml, commands with tab-completion, permissions, listeners, and pom.xml or build.gradle.kts.")
            }

            BuildMode.MOD -> buildString {
                append("- Build a complete Minecraft mod matching the selected Mod Loader (Fabric, Forge, NeoForge, Quilt) and Environment (Client, Server, Both).\n")
                append("- Match Fabric Loader & Fabric API / Forge / NeoForge dependency versions dynamically to the selected Minecraft version (1.21-1.21.11 on Java 21, 26.1-26.3 on Java 25, >26.3/Latest on Java 27, <1.21 on Java 17).\n")
                if (isUniversalMc) {
                    append("- UNIVERSAL CROSS-VERSION MODE: Declare wide compatible version ranges in fabric.mod.json/neoforge.mods.toml and guard version-specific registries/rendering hooks safely.\n")
                }
                append("- Include full Mixin configuration JSON and Mixin classes, ModMenu integration when enabled, gradle.properties, build.gradle, and complete mod entrypoint & features.")
            }

            BuildMode.APP -> buildString {
                append("- Follow the selected App Sub-Mode strictly:\n")
                append("  * Android App: Use the chosen stack (Kotlin + Jetpack Compose / Java XML / WebView) with Material 3 UI, complete AndroidManifest.xml, Gradle scripts (build.gradle.kts, settings.gradle.kts, gradle.properties), Firebase/API scaffolding if selected, and ready-to-compile APK structure.\n")
                append("  * 3D/2D Game: Target the chosen Engine (Godot, Unity-ready, LibGDX, WebGL/Three.js) and Genre (Car Racing, Open-World Survival, Action, 2D Arcade). Implement all enabled Realism Presets (PBR Materials, Soft Shadows, HDRI Lighting, Planar Reflections, Volumetric Fog, Particle System, Color Grading), responsive Touch Controls, Offline AI Bots, and Multiplayer/Netcode hooks as configured.")
            }

            BuildMode.SCRIPT -> buildString {
                append("- Build a production-grade automation script suite targeting the selected Template (install.sh Bash Installer, MinxPanel/Pterodactyl Setup, Docker/Compose, Python/Node Bot, or tmux Keepalive/Auto-Restart).\n")
                append("- Target the chosen OS (Ubuntu/Debian, Termux, GitHub Codespaces) with idempotent dependency checks, error trapping (`set -euo pipefail`), logging, systemd/tmux keepalive service setup, and configured Tunnel integration (Playit.gg, Cloudflare Tunnel, or ngrok).\n")
                append("- Include README.md with exact one-line install and management commands.")
            }

            BuildMode.LAUNCHER -> buildString {
                append("- Build a complete standalone custom Android Minecraft Launcher ('My Edition') modeled on the selected Base Engine (PojavLauncher / ZalithLauncher / Horizon-style lightweight).\n")
                append("- Support the selected MC Version target (1.21-1.21.11 on Java 21, 26.1-26.3 on Java 25, Latest on Java 27, or Universal) and Java 17/21/25/27 runtime selector.\n")
                append("- Include JVM Garbage Collector preset configuration, dynamic RAM allocation slider & flags, Custom Touch Control Editor overlay, Ely.by skin/auth provider support, Modpack & Shader loader pipeline, and FPS Boost presets (Sodium/Lithium flags & config).\n")
                append("- Include full Android Gradle project files and .github/workflows/build.yml for one-click APK compilation.")
            }
        }
    }
}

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
                    append("- UNIVERSAL CROSS-VERSION MODE: Set api-version: '1.21' in plugin.yml/paper-plugin.yml and guard newer 1.21.x / 26.x API calls with safe reflection/class-presence checks so a single JAR runs cleanly across 1.21+ and 26.x.")
                } else {
                    append("- Match plugin.yml/paper-plugin.yml api-version and dependency coordinates precisely to the selected Minecraft and Java versions.")
                }
            }
            BuildMode.MOD -> buildString {
                append("- Build a complete Minecraft mod matching the selected Mod Loader (Fabric/Forge/NeoForge/Quilt) and Environment (Client/Server/Both).\n")
                append("- Match Fabric Loader, Fabric API, Loom/Gradle toolchain, Mixin configs, and ModMenu integration to the exact MC version (1.21-1.21.11 on Java 21, 26.1-26.3 on Java 25, >26.3 on Java 27).\n")
                if (isUniversalMc) {
                    append("- UNIVERSAL CROSS-VERSION MODE: Use version-safe ranges in fabric.mod.json/mods.toml and reflection/compatibility shims for cross-version stability.")
                }
            }
            BuildMode.APP -> buildString {
                append("- If Android App mode: generate full Kotlin + Jetpack Compose (or Java XML / WebView) project with Material 3 UI, Gradle build files, AndroidManifest.xml, and Firebase/API integration ready for one-click APK build.\n")
                append("- If 3D/2D Game mode: generate complete playable project for the selected engine (Godot / Unity-ready / LibGDX / WebGL Three.js) and genre, implementing all enabled realism presets (PBR Materials, Soft Shadows, HDRI Lighting, Planar Reflections, Volumetric Fog, Particle System, Color Grading), touch controls, offline AI bots, and multiplayer hooks.")
            }
            BuildMode.SCRIPT -> buildString {
                append("- Generate production-grade automation scripts (install.sh Bash installer, MinxPanel/Pterodactyl setup, Docker/Compose, Python/Node bots, tmux keepalive/auto-restart) tailored to the selected OS (Ubuntu/Debian, Termux, GitHub Codespaces) and tunnel (Playit.gg, Cloudflare, ngrok).\n")
                append("- Include strict error handling (set -euo pipefail), dependency checks, and clear execution instructions.")
            }
            BuildMode.LAUNCHER -> buildString {
                append("- Build a custom standalone Android Minecraft launcher edition based on the selected engine (PojavLauncher / ZalithLauncher / Horizon-style lightweight), supporting MC 1.21-1.21.11 (Java 21), 26.1-26.3 (Java 25), Latest (Java 27), and Java 17 legacy.\n")
                append("- Include JVM GC presets, dynamic RAM allocation, custom touch control layout editor, Ely.by skin/auth support, modpack/shader loader, and FPS boost presets.")
            }
        }
    }
}

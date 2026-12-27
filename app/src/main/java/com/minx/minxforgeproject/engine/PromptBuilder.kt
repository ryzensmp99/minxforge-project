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
        sb.append("You are MinxForge AI, the expert automated software architect and full-stack engineer.\n")
        sb.append("Produce a COMPLETE, ready-to-build workspace for the following project specification.\n\n")
        sb.append("PROJECT TYPE: ").append(mode.name).append(" (").append(mode.label).append(")\n")
        sb.append("PROJECT NAME: ").append(projectName).append("\n")
        sb.append("PACKAGE: ").append(packageName).append("\n")
        if (targetVersion.isNotBlank()) {
            sb.append("TARGET VERSION: ").append(targetVersion).append("\n")
        }
        if (githubRepoName.isNotBlank()) {
            sb.append("GITHUB REPO: ").append(githubRepoName).append("\n")
        }
        sb.append("USER INSTRUCTIONS:\n").append(userPrompt).append("\n\n")

        if (existingFilesForUpdate.isNotEmpty()) {
            sb.append("EXISTING WORKSPACE FILES TO UPDATE OR AUGMENT:\n")
            existingFilesForUpdate.take(15).forEach { file ->
                sb.append("--- FILE: ").append(file.path).append(" ---\n")
                sb.append(file.content.take(800)).append("\n\n")
            }
        }

        sb.append("OUTPUT FORMAT INSTRUCTIONS:\n")
        sb.append("Return ALL files using markdown code blocks tagged with their relative path, formatted exactly as:\n")
        sb.append("--- FILE: path/to/file.ext ---\n")
        sb.append("```language\n")
        sb.append("// full file content here\n")
        sb.append("```\n\n")
        sb.append("Never omit code with placeholders like '// TODO' or '...rest of code'. Provide 100% full compilable code.")

        return sb.toString()
    }
}

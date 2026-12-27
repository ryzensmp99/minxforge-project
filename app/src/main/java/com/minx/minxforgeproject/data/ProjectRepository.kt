package com.minx.minxforgeproject.data

import android.content.Context
import android.util.Log
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.StudioProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ProjectRepository(context: Context) {

    private val appContext = context.applicationContext
    private val storageFile: File? = try {
        File(appContext.filesDir, PROJECTS_FILE)
    } catch (e: Throwable) {
        Log.e(TAG, "Failed to resolve storage file", e)
        null
    }

    fun loadProjects(): List<StudioProject> {
        return try {
            val file = storageFile
            if (file == null || !file.exists()) {
                return defaultStarterProjects()
            }
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return defaultStarterProjects()
            val arr = JSONArray(raw)
            val result = mutableListOf<StudioProject>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val modeName = obj.optString("mode", BuildMode.PLUGIN.name)
                val mode = try {
                    BuildMode.valueOf(modeName)
                } catch (_: Throwable) {
                    BuildMode.PLUGIN
                }
                val filesArr = obj.optJSONArray("files") ?: JSONArray()
                val files = mutableListOf<GeneratedFile>()
                for (j in 0 until filesArr.length()) {
                    val fObj = filesArr.optJSONObject(j) ?: continue
                    val path = fObj.optString("path", "").trim()
                    val content = fObj.optString("content", "")
                    // Filter out any legacy blueprint dump files
                    if (path.isNotBlank() && !path.contains("GENERATED_BLUEPRINT", ignoreCase = true)) {
                        files.add(GeneratedFile(path = path, content = content))
                    }
                }
                result.add(
                    StudioProject(
                        id = obj.optString("id", "proj-$i"),
                        name = obj.optString("name", "Untitled Project"),
                        mode = mode,
                        summary = obj.optString("summary", ""),
                        targetLabel = obj.optString("targetLabel", ""),
                        modelUsed = obj.optString("modelUsed", "gemini-4-helium"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        files = files,
                        usedDemoMode = obj.optBoolean("usedDemoMode", false),
                        lastPrompt = obj.optString("lastPrompt", ""),
                        githubRepo = obj.optString("githubRepo", ""),
                        lastBuildSuccess = obj.optBoolean("lastBuildSuccess", true)
                    )
                )
            }
            if (result.isEmpty()) defaultStarterProjects() else result
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load projects", e)
            defaultStarterProjects()
        }
    }

    fun saveProjects(projects: List<StudioProject>): Boolean {
        return try {
            val file = storageFile ?: return false
            val arr = JSONArray()
            projects.take(MAX_PROJECTS).forEach { project ->
                val filesArr = JSONArray()
                // Strictly skip any GENERATED_BLUEPRINT
                project.files.filter { !it.path.contains("GENERATED_BLUEPRINT", ignoreCase = true) }.forEach { gf ->
                    filesArr.put(
                        JSONObject()
                            .put("path", gf.path)
                            .put("content", gf.content)
                    )
                }
                arr.put(
                    JSONObject()
                        .put("id", project.id)
                        .put("name", project.name)
                        .put("mode", project.mode.name)
                        .put("summary", project.summary)
                        .put("targetLabel", project.targetLabel)
                        .put("modelUsed", project.modelUsed)
                        .put("createdAt", project.createdAt)
                        .put("usedDemoMode", project.usedDemoMode)
                        .put("lastPrompt", project.lastPrompt)
                        .put("githubRepo", project.githubRepo)
                        .put("lastBuildSuccess", project.lastBuildSuccess)
                        .put("files", filesArr)
                )
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
            true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to save projects", e)
            false
        }
    }

    private fun defaultStarterProjects(): List<StudioProject> {
        return listOf(
            StudioProject(
                id = "starter-plugin-1",
                name = "minx-universal-core",
                mode = BuildMode.PLUGIN,
                summary = "Cross-platform Paper/Spigot core utility plugin",
                targetLabel = "Paper 1.21.1",
                modelUsed = "gemini-4-helium",
                createdAt = System.currentTimeMillis() - 7_200_000L,
                files = listOf(
                    GeneratedFile(
                        path = "src/main/resources/plugin.yml",
                        content = "name: MinxUniversalCore\nversion: 1.0.0\nmain: com.minx.core.CorePlugin\napi-version: '1.21'"
                    ),
                    GeneratedFile(
                        path = "src/main/java/com/minx/core/CorePlugin.java",
                        content = "package com.minx.core;\n\nimport org.bukkit.plugin.java.JavaPlugin;\n\npublic final class CorePlugin extends JavaPlugin {\n    @Override\n    public void onEnable() {\n        getLogger().info(\"MinxUniversalCore enabled successfully!\");\n    }\n}"
                    ),
                    GeneratedFile(
                        path = "build.gradle.kts",
                        content = "plugins {\n    java\n}\n\nrepositories {\n    mavenCentral()\n    maven(\"https://repo.papermc.io/repository/maven-public/\")\n}\n\ndependencies {\n    compileOnly(\"io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT\")\n}"
                    )
                ),
                usedDemoMode = false,
                lastPrompt = "Create a production Paper 1.21.1 core utility plugin with logging and gradle build scripts.",
                githubRepo = "minx-universal-core",
                lastBuildSuccess = true
            )
        )
    }

    companion object {
        private const val TAG = "ProjectRepository"
        private const val PROJECTS_FILE = "minx_projects_vault.json"
        private const val MAX_PROJECTS = 100
    }
}

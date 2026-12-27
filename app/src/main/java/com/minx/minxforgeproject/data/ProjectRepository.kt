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
                    val path = fObj.optString("path", "")
                    val content = fObj.optString("content", "")
                    if (path.isNotBlank()) {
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
                        usedDemoMode = obj.optBoolean("usedDemoMode", false)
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
                project.files.forEach { gf ->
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
                summary = "Cross-platform Paper/Spigot/Purpur/Velocity starter plugin with ViaVersion-safe hooks.",
                targetLabel = "Paper • All Versions (1.21.1+) • Java 21 • Legacy Safe",
                modelUsed = "gemini-4-helium",
                usedDemoMode = true,
                files = listOf(
                    GeneratedFile(
                        path = "src/main/resources/plugin.yml",
                        content = "name: MinxUniversalCore\nversion: 1.0.0\nmain: com.minx.core.MinxCorePlugin\napi-version: '1.21'\nsoftdepend: [ViaVersion, PlaceholderAPI]\ncommands:\n  minxcore:\n    description: Main MinxCore control command\n    usage: /minxcore [reload|status]\n"
                    ),
                    GeneratedFile(
                        path = "src/main/java/com/minx/core/MinxCorePlugin.java",
                        content = "package com.minx.core;\n\nimport org.bukkit.plugin.java.JavaPlugin;\n\npublic final class MinxCorePlugin extends JavaPlugin {\n    @Override\n    public void onEnable() {\n        getLogger().info(\"MinxUniversalCore enabled on \" + getServer().getVersion());\n    }\n}\n"
                    )
                )
            ),
            StudioProject(
                id = "starter-launcher-1",
                name = "minxcraft-my-edition",
                mode = BuildMode.LAUNCHER,
                summary = "Custom standalone Minecraft launcher blueprint with hybrid auth and auto-updater.",
                targetLabel = "Vanilla+ Optimized • All Versions (1.21.1+) • Java 21",
                modelUsed = "gemini-4-helium",
                usedDemoMode = true,
                files = listOf(
                    GeneratedFile(
                        path = "launcher-manifest.json",
                        content = "{\n  \"edition\": \"MinxCraft My Edition\",\n  \"engine\": \"Vanilla+ Optimized\",\n  \"java\": 21,\n  \"autoUpdater\": true,\n  \"hybridAuth\": true\n}\n"
                    )
                )
            )
        )
    }

    companion object {
        private const val TAG = "ProjectRepository"
        private const val PROJECTS_FILE = "minx_projects.json"
        private const val MAX_PROJECTS = 40
    }
}

package com.minx.minxforgeproject.network

import android.util.Base64
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.StudioProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class GitHubPushResult(
    val success: Boolean,
    val repoUrl: String? = null,
    val message: String
)

object GitHubClient {

    private const val API_BASE = "https://api.github.com"

    suspend fun pushProject(
        token: String,
        preferredUsername: String,
        project: StudioProject,
        onLog: (LogLevel, String) -> Unit
    ): GitHubPushResult = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext GitHubPushResult(false, message = "GitHub PAT is missing. Configure it in Settings.")
        }

        try {
            val resolvedUser = preferredUsername.trim().ifBlank { fetchAuthenticatedUser(cleanToken) }
            if (resolvedUser.isNullOrBlank()) {
                return@withContext GitHubPushResult(
                    false,
                    message = "Could not verify GitHub PAT. Ensure repo scope is enabled."
                )
            }

            val repoName = sanitizeRepoName(project.githubRepo.ifBlank { project.name })
            onLog(LogLevel.API, "Connecting to GitHub repository: $resolvedUser/$repoName")

            val repoExists = checkRepoExists(cleanToken, resolvedUser, repoName)
            if (!repoExists) {
                onLog(LogLevel.INFO, "Creating new GitHub repository $resolvedUser/$repoName...")
                val created = createRepo(cleanToken, repoName, project.summary)
                if (!created) {
                    return@withContext GitHubPushResult(
                        false,
                        message = "Failed to create repository $resolvedUser/$repoName"
                    )
                }
                onLog(LogLevel.SUCCESS, "Repository $resolvedUser/$repoName created successfully.")
            }

            // Filter out any GENERATED_BLUEPRINT.md and empty files
            val validFiles = project.files.filter {
                val p = it.path.trim().replace("\\", "/").trimStart('/')
                p.isNotBlank() && !p.contains("GENERATED_BLUEPRINT", ignoreCase = true) && it.content.isNotBlank()
            }

            if (validFiles.isEmpty()) {
                return@withContext GitHubPushResult(false, message = "No valid workspace files to commit.")
            }

            val total = validFiles.size
            var uploaded = 0

            for ((index, file) in validFiles.withIndex()) {
                val cleanPath = file.path.trim().replace("\\", "/").trimStart('/')
                val num = index + 1
                onLog(LogLevel.INFO, "Uploading $num/$total: $cleanPath...")

                val existingSha = getFileSha(cleanToken, resolvedUser, repoName, cleanPath)
                val ok = putFile(
                    token = cleanToken,
                    owner = resolvedUser,
                    repo = repoName,
                    path = cleanPath,
                    content = file.content,
                    existingSha = existingSha
                )
                if (ok) {
                    uploaded++
                    onLog(LogLevel.SUCCESS, "Committed $cleanPath")
                } else {
                    onLog(LogLevel.WARN, "Failed to commit $cleanPath")
                }
            }

            val url = "https://github.com/$resolvedUser/$repoName"
            if (uploaded > 0) {
                onLog(LogLevel.SUCCESS, "GitHub commit complete: $uploaded/$total files synced to $url")
                GitHubPushResult(true, url, "Successfully pushed $uploaded/$total files to $repoName")
            } else {
                GitHubPushResult(false, url, "Failed to push files to repository.")
            }
        } catch (e: Throwable) {
            onLog(LogLevel.ERROR, "GitHub Sync error: ${e.message}")
            GitHubPushResult(false, message = "GitHub error: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun sanitizeRepoName(name: String): String {
        val cleaned = name.lowercase().replace(Regex("[^a-z0-9-_]"), "-").trim('-')
        return cleaned.ifBlank { "minxforge-project" }.take(64)
    }

    private fun fetchAuthenticatedUser(token: String): String? {
        val res = request("GET", "$API_BASE/user", token, null)
        return if (res.first in 200..299) {
            try {
                JSONObject(res.second).optString("login", "").ifBlank { null }
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    private fun checkRepoExists(token: String, owner: String, repo: String): Boolean {
        val res = request("GET", "$API_BASE/repos/$owner/$repo", token, null)
        return res.first in 200..299
    }

    private fun createRepo(token: String, repo: String, description: String): Boolean {
        val body = JSONObject()
            .put("name", repo)
            .put("description", description.ifBlank { "Built with Minx AI Studio" }.take(180))
            .put("private", false)
            .put("auto_init", true)
        val res = request("POST", "$API_BASE/user/repos", token, body.toString())
        return res.first in 200..299
    }

    private fun getFileSha(token: String, owner: String, repo: String, path: String): String? {
        val res = request("GET", "$API_BASE/repos/$owner/$repo/contents/$path", token, null)
        return if (res.first in 200..299) {
            try {
                JSONObject(res.second).optString("sha", "").ifBlank { null }
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    private fun putFile(
        token: String,
        owner: String,
        repo: String,
        path: String,
        content: String,
        existingSha: String?
    ): Boolean {
        val base64Content = Base64.encodeToString(content.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        val body = JSONObject()
            .put("message", "Minx AI Studio: Update $path")
            .put("content", base64Content)
        if (!existingSha.isNullOrBlank()) {
            body.put("sha", existingSha)
        }
        val res = request("PUT", "$API_BASE/repos/$owner/$repo/contents/$path", token, body.toString())
        return res.first in 200..299
    }

    private fun request(method: String, urlString: String, token: String, payload: String?): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MinxAIStudio-Android")
                if (payload != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    outputStream.use { it.write(payload.toByteArray(StandardCharsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            Pair(code, body)
        } catch (e: Throwable) {
            Pair(-1, e.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }
}

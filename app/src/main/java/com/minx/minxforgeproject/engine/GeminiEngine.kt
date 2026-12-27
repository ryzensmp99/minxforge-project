package com.minx.minxforgeproject.engine

import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.parser.ProjectParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EngineAttemptResult(
    val ok: Boolean,
    val statusCode: Int,
    val text: String,
    val errorMessage: String? = null,
    val reasonTag: String = "unknown"
)

data class EnginePingOutcome(
    val success: Boolean,
    val modelUsed: String,
    val message: String
)

data class EngineGenerationOutcome(
    val success: Boolean,
    val modelUsed: String,
    val rawText: String,
    val files: List<GeneratedFile>,
    val errorMessage: String? = null,
    val attemptedModels: List<String> = emptyList()
)

object GeminiEngine {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val CONNECT_TIMEOUT_MS = 25_000
    private const val READ_TIMEOUT_MS = 75_000
    private const val MAX_CONTINUATION_STEPS = 2

    val FALLBACK_ORDER: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    private val FALLBACK_HTTP_CODES: Set<Int> = setOf(409, 429, 503, 500, 502, 504)

    private fun timestamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    fun resolveCandidates(preferredModelId: String, autoFallbackEnabled: Boolean): List<String> {
        val cleanPreferred = MinxForgeConfigStore.sanitizeModelId(preferredModelId)
        return if (autoFallbackEnabled) {
            listOf(cleanPreferred) + FALLBACK_ORDER.filterNot { it == cleanPreferred }
        } else {
            listOf(cleanPreferred)
        }
    }

    private fun shouldSwitchImmediately(attempt: EngineAttemptResult): Boolean {
        if (attempt.statusCode in FALLBACK_HTTP_CODES) return true
        val reason = attempt.reasonTag.lowercase(Locale.US)
        val err = attempt.errorMessage.orEmpty().lowercase(Locale.US)
        return reason.contains("timeout") ||
            reason.contains("429") ||
            reason.contains("503") ||
            reason.contains("409") ||
            reason.contains("quota") ||
            reason.contains("network") ||
            err.contains("quota") ||
            err.contains("rate limit") ||
            err.contains("overloaded") ||
            err.contains("timeout") ||
            err.contains("not found") ||
            err.contains("conflict") ||
            err.contains("unavailable")
    }

    private fun buildRetrySchedule(
        candidates: List<String>,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int
    ): List<String> {
        val budget = maxRetryAttempts.coerceIn(1, 12)
        if (!autoFallbackEnabled) {
            return List(budget.coerceAtMost(2)) { candidates.first() }
        }
        if (candidates.isEmpty()) return emptyList()
        val schedule = mutableListOf<String>()
        var idx = 0
        while (schedule.size < budget) {
            schedule.add(candidates[idx % candidates.size])
            idx++
        }
        return schedule
    }

    suspend fun ping(
        apiKey: String,
        preferredModelId: String,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int = MinxForgeConfigStore.config.value.maxRetryAttempts,
        onLog: (LogLevel, String) -> Unit
    ): EnginePingOutcome = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext EnginePingOutcome(false, preferredModelId, "API key is empty.")
        }

        val candidates = resolveCandidates(preferredModelId, autoFallbackEnabled)
        val schedule = buildRetrySchedule(candidates, autoFallbackEnabled, maxRetryAttempts)
        var lastError = "No model responded."

        for ((index, modelId) in schedule.withIndex()) {
            MinxForgeConfigStore.setActiveModel(modelId)
            onLog(LogLevel.API, "[${timestamp()}] Pinging $modelId (attempt ${index + 1}/${schedule.size})...")

            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                prompt = "Reply with exactly: MINX_OK",
                temperature = 0.0
            )

            if (attempt.ok) {
                onLog(LogLevel.SUCCESS, "[${timestamp()}] Verified connection on $modelId")
                return@withContext EnginePingOutcome(
                    success = true,
                    modelUsed = modelId,
                    message = "Connected via $modelId"
                )
            }

            lastError = attempt.errorMessage ?: attempt.reasonTag
            val hasNext = index < schedule.lastIndex
            if (autoFallbackEnabled && hasNext && shouldSwitchImmediately(attempt)) {
                val nextModel = schedule[index + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "[${timestamp()}] $modelId failed (${attempt.reasonTag}) -> Auto-switching to $nextModel..."
                )
            } else {
                onLog(LogLevel.ERROR, "[${timestamp()}] $modelId failed: $lastError")
                if (!autoFallbackEnabled || !shouldSwitchImmediately(attempt)) {
                    break
                }
            }
        }

        EnginePingOutcome(false, MinxForgeConfigStore.sanitizeModelId(preferredModelId), lastError)
    }

    suspend fun generateProject(
        apiKey: String,
        preferredModelId: String,
        autoFallbackEnabled: Boolean,
        prompt: String,
        maxRetryAttempts: Int = MinxForgeConfigStore.config.value.maxRetryAttempts,
        onModelActive: (String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): EngineGenerationOutcome = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext EngineGenerationOutcome(
                success = false,
                modelUsed = preferredModelId,
                rawText = "",
                files = emptyList(),
                errorMessage = "Gemini API key is missing. Add it in Settings."
            )
        }

        val candidates = resolveCandidates(preferredModelId, autoFallbackEnabled)
        val schedule = buildRetrySchedule(candidates, autoFallbackEnabled, maxRetryAttempts)
        val attemptedModels = mutableListOf<String>()
        var lastError = "All configured Gemini models failed to respond."

        for ((index, modelId) in schedule.withIndex()) {
            attemptedModels.add(modelId)
            MinxForgeConfigStore.setActiveModel(modelId)
            onModelActive(modelId)
            onLog(
                LogLevel.API,
                "[${timestamp()}] Dispatching build to $modelId (attempt ${index + 1}/${schedule.size})..."
            )

            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                prompt = prompt,
                temperature = 0.25
            )

            if (attempt.ok && attempt.text.isNotBlank()) {
                var combinedText = attempt.text

                if (ProjectParser.isResponseTruncated(combinedText)) {
                    for (step in 1..MAX_CONTINUATION_STEPS) {
                        onLog(
                            LogLevel.INFO,
                            "[${timestamp()}] Output truncated on $modelId; requesting continuation ($step/$MAX_CONTINUATION_STEPS)..."
                        )
                        val tailSnippet = combinedText.takeLast(600)
                        val contPrompt = buildString {
                            append("Continue the exact previous JSON/files output right after this snippet without repeating completed files:\n")
                            append(tailSnippet)
                        }
                        val cont = executeGenerateContent(
                            apiKey = cleanKey,
                            modelId = modelId,
                            prompt = contPrompt,
                            temperature = 0.2
                        )
                        if (cont.ok && cont.text.isNotBlank()) {
                            combinedText = combinedText + "\n" + cont.text
                            if (!ProjectParser.isResponseTruncated(combinedText)) {
                                break
                            }
                        } else {
                            break
                        }
                    }
                }

                val parsedFiles = ProjectParser.parseFiles(combinedText)
                if (parsedFiles.isNotEmpty()) {
                    onLog(
                        LogLevel.SUCCESS,
                        "[${timestamp()}] $modelId generated ${parsedFiles.size} file(s) successfully."
                    )
                    return@withContext EngineGenerationOutcome(
                        success = true,
                        modelUsed = modelId,
                        rawText = combinedText,
                        files = parsedFiles,
                        attemptedModels = attemptedModels
                    )
                }

                lastError = "$modelId returned content but no valid project files could be parsed."
                if (autoFallbackEnabled && index < schedule.lastIndex) {
                    val nextModel = schedule[index + 1]
                    onLog(
                        LogLevel.FALLBACK,
                        "[${timestamp()}] $modelId failed (unparseable output) -> Auto-switching to $nextModel..."
                    )
                    continue
                }
                onLog(LogLevel.ERROR, "[${timestamp()}] $lastError")
                break
            }

            lastError = attempt.errorMessage ?: attempt.reasonTag
            val hasNext = index < schedule.lastIndex
            if (autoFallbackEnabled && hasNext && shouldSwitchImmediately(attempt)) {
                val nextModel = schedule[index + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "[${timestamp()}] $modelId failed (${attempt.reasonTag}) -> Auto-switching to $nextModel..."
                )
            } else {
                onLog(LogLevel.ERROR, "[${timestamp()}] $modelId failed: $lastError")
                if (!autoFallbackEnabled || !shouldSwitchImmediately(attempt)) {
                    break
                }
            }
        }

        EngineGenerationOutcome(
            success = false,
            modelUsed = attemptedModels.lastOrNull() ?: MinxForgeConfigStore.sanitizeModelId(preferredModelId),
            rawText = "",
            files = emptyList(),
            errorMessage = lastError,
            attemptedModels = attemptedModels
        )
    }

    fun buildErrorFixPrompt(originalPrompt: String, errorLog: String): String {
        return buildString {
            append("AUTO-FIX REQUEST: A previous build encountered the error below. ")
            append("Regenerate all required files cleanly with the bug fixed.\n\n")
            append("ERROR LOG:\n")
            append(errorLog.take(3000))
            append("\n\nORIGINAL REQUIREMENTS:\n")
            append(originalPrompt)
        }
    }

    private fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        prompt: String,
        temperature: Double
    ): EngineAttemptResult {
        var connection: HttpURLConnection? = null
        return try {
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val endpoint = "$BASE_URL/$modelId:generateContent?key=$encodedKey"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val payload = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject().put("temperature", temperature)
                )

            OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (status in 200..299) {
                val text = extractCandidateText(body)
                if (text.isNotBlank()) {
                    EngineAttemptResult(ok = true, statusCode = status, text = text, reasonTag = "OK")
                } else {
                    EngineAttemptResult(
                        ok = false,
                        statusCode = status,
                        text = "",
                        errorMessage = "Empty response from $modelId",
                        reasonTag = "empty response"
                    )
                }
            } else {
                val apiMsg = extractApiErrorMessage(body).ifBlank { "HTTP $status" }
                val reason = when (status) {
                    429 -> "HTTP 429 quota exceeded"
                    503 -> "HTTP 503 unavailable"
                    409 -> "HTTP 409 conflict"
                    504 -> "timeout"
                    else -> "HTTP $status"
                }
                EngineAttemptResult(
                    ok = false,
                    statusCode = status,
                    text = "",
                    errorMessage = "$apiMsg ($reason)",
                    reasonTag = reason
                )
            }
        } catch (_: SocketTimeoutException) {
            EngineAttemptResult(
                ok = false,
                statusCode = 0,
                text = "",
                errorMessage = "Connection timed out while waiting for $modelId",
                reasonTag = "timeout"
            )
        } catch (e: Throwable) {
            val msg = e.message ?: e.javaClass.simpleName
            val reason = if (msg.lowercase(Locale.US).contains("timeout")) "timeout" else "network error"
            EngineAttemptResult(
                ok = false,
                statusCode = 0,
                text = "",
                errorMessage = msg,
                reasonTag = reason
            )
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractCandidateText(body: String): String {
        return try {
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val builder = StringBuilder()
            for (i in 0 until parts.length()) {
                val text = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                if (text.isNotEmpty()) {
                    builder.append(text)
                }
            }
            builder.toString()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun extractApiErrorMessage(body: String): String {
        return try {
            val root = JSONObject(body)
            root.optJSONObject("error")?.optString("message", "").orEmpty()
        } catch (_: Throwable) {
            body.take(180)
        }
    }
}

package com.minx.minxforgeproject.network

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

data class GeminiGenerationResult(
    val success: Boolean,
    val modelUsed: String,
    val rawText: String,
    val files: List<GeneratedFile>,
    val errorMessage: String? = null,
    val attemptedModels: List<String> = emptyList()
)

data class GeminiPingResult(
    val success: Boolean,
    val modelUsed: String,
    val message: String
)

private data class AttemptResult(
    val ok: Boolean,
    val statusCode: Int,
    val text: String,
    val errorMessage: String? = null,
    val reasonTag: String = "UNKNOWN"
)

object GeminiClient {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val CONNECT_TIMEOUT_MS = 25_000
    private const val READ_TIMEOUT_MS = 75_000
    private const val MAX_CONTINUATION_STEPS = 2

    private val FALLBACK_ORDER = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.1-pro-preview"
    )

    private fun buildCandidateChain(preferredModelId: String, smartFallback: Boolean): List<String> {
        val cleanPreferred = preferredModelId.trim()
            .takeIf { it.isNotBlank() && it != "gemini-4-carbon" && it != "gemini-4-argon" }
            ?: FALLBACK_ORDER.first()
        return if (smartFallback) {
            listOf(cleanPreferred) + FALLBACK_ORDER.filterNot { it == cleanPreferred }
        } else {
            listOf(cleanPreferred)
        }
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        onLog: (LogLevel, String) -> Unit
    ): GeminiPingResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext GeminiPingResult(false, preferredModelId, "API key is empty.")
        }

        val candidates = buildCandidateChain(preferredModelId, smartFallback)
        var lastError = "No model responded."

        for ((idx, modelId) in candidates.withIndex()) {
            onLog(LogLevel.API, "Pinging $modelId (#${idx + 1}/${candidates.size})...")
            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                prompt = "Reply with exactly: MINX_OK",
                temperature = 0.0
            )
            if (attempt.ok) {
                onLog(LogLevel.SUCCESS, "Verified connection on $modelId")
                return@withContext GeminiPingResult(
                    success = true,
                    modelUsed = modelId,
                    message = "Connected via $modelId"
                )
            }
            lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode}"
            if (smartFallback && idx < candidates.lastIndex && shouldFallback(attempt)) {
                val next = candidates[idx + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "$modelId failed (${attempt.reasonTag}) -> Auto-switching to $next..."
                )
            } else {
                onLog(LogLevel.ERROR, "$modelId failed: $lastError")
                if (!smartFallback || !shouldFallback(attempt)) break
            }
        }
        GeminiPingResult(false, preferredModelId, lastError)
    }

    suspend fun generateProject(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        prompt: String,
        onModelActive: (String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): GeminiGenerationResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext GeminiGenerationResult(
                success = false,
                modelUsed = preferredModelId,
                rawText = "",
                files = emptyList(),
                errorMessage = "Gemini API key is not configured."
            )
        }

        val candidates = buildCandidateChain(preferredModelId, smartFallback)
        val attempted = mutableListOf<String>()
        var lastError = "All candidate models failed."

        for ((idx, modelId) in candidates.withIndex()) {
            attempted.add(modelId)
            onModelActive(modelId)
            onLog(
                LogLevel.MODEL,
                "Running full-project synthesis with $modelId (#${idx + 1}/${candidates.size})..."
            )

            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                prompt = prompt,
                temperature = 0.2
            )

            if (!attempt.ok) {
                lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode}"
                if (smartFallback && idx < candidates.lastIndex && shouldFallback(attempt)) {
                    val next = candidates[idx + 1]
                    onLog(
                        LogLevel.FALLBACK,
                        "$modelId failed (${attempt.reasonTag}) -> Auto-switching to $next..."
                    )
                    continue
                }
                onLog(LogLevel.ERROR, "$modelId failed: $lastError")
                break
            }

            val combinedBuffer = StringBuilder(attempt.text)
            var step = 0
            while (step < MAX_CONTINUATION_STEPS && ProjectParser.isResponseTruncated(combinedBuffer.toString())) {
                step++
                onLog(LogLevel.INFO, "Response truncated on $modelId; requesting continuation ($step/$MAX_CONTINUATION_STEPS)...")
                val tail = combinedBuffer.toString().takeLast(1200)
                val continuationPrompt = "Continue generating the exact remaining project output from where it stopped without repeating earlier files. Last output tail:\n$tail"
                val contAttempt = executeGenerateContent(
                    apiKey = cleanKey,
                    modelId = modelId,
                    prompt = continuationPrompt,
                    temperature = 0.15
                )
                if (!contAttempt.ok || contAttempt.text.isBlank()) {
                    break
                }
                combinedBuffer.append("\n").append(contAttempt.text)
            }

            val rawCombined = combinedBuffer.toString()
            val parsedFiles = ProjectParser.sanitizeAndDeduplicate(ProjectParser.parseFiles(rawCombined))
            if (parsedFiles.isNotEmpty()) {
                onLog(LogLevel.SUCCESS, "Generated ${parsedFiles.size} file(s) using $modelId")
                return@withContext GeminiGenerationResult(
                    success = true,
                    modelUsed = modelId,
                    rawText = rawCombined,
                    files = parsedFiles,
                    attemptedModels = attempted
                )
            }

            lastError = "Model $modelId returned output without parseable project files."
            if (smartFallback && idx < candidates.lastIndex) {
                val next = candidates[idx + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "$modelId failed (empty parseable files) -> Auto-switching to $next..."
                )
            } else {
                onLog(LogLevel.ERROR, lastError)
                break
            }
        }

        GeminiGenerationResult(
            success = false,
            modelUsed = attempted.lastOrNull() ?: preferredModelId,
            rawText = "",
            files = emptyList(),
            errorMessage = lastError,
            attemptedModels = attempted
        )
    }

    private fun shouldFallback(attempt: AttemptResult): Boolean {
        if (attempt.reasonTag == "timeout" || attempt.reasonTag == "network error") return true
        return attempt.statusCode in setOf(404, 408, 409, 429, 500, 502, 503, 504)
    }

    private fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        prompt: String,
        temperature: Double
    ): AttemptResult {
        var conn: HttpURLConnection? = null
        return try {
            val encodedModel = URLEncoder.encode(modelId, "UTF-8")
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val url = URL("$BASE_URL/$encodedModel:generateContent?key=$encodedKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", prompt))
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", temperature)
                        put("maxOutputTokens", 8192)
                    }
                )
            }

            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } else {
                ""
            }

            if (code in 200..299) {
                val text = extractCandidateText(responseText)
                if (text.isBlank()) {
                    AttemptResult(
                        ok = false,
                        statusCode = code,
                        text = "",
                        errorMessage = "Empty candidate text from $modelId",
                        reasonTag = "empty response"
                    )
                } else {
                    AttemptResult(ok = true, statusCode = code, text = text, reasonTag = "OK")
                }
            } else {
                val apiMsg = extractErrorMessage(responseText)
                val tag = when (code) {
                    429 -> "HTTP 429 quota exceeded"
                    503 -> "HTTP 503 service unavailable"
                    409 -> "HTTP 409 conflict"
                    408, 504 -> "timeout"
                    500, 502 -> "HTTP $code server error"
                    404 -> "HTTP 404 model unavailable"
                    else -> "HTTP $code"
                }
                AttemptResult(
                    ok = false,
                    statusCode = code,
                    text = "",
                    errorMessage = apiMsg ?: "HTTP $code",
                    reasonTag = tag
                )
            }
        } catch (_: SocketTimeoutException) {
            AttemptResult(
                ok = false,
                statusCode = 408,
                text = "",
                errorMessage = "Request timed out",
                reasonTag = "timeout"
            )
        } catch (e: Throwable) {
            AttemptResult(
                ok = false,
                statusCode = -1,
                text = "",
                errorMessage = e.message ?: e.javaClass.simpleName,
                reasonTag = "network error"
            )
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractCandidateText(rawJson: String): String {
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text", "") ?: ""
                if (partText.isNotEmpty()) {
                    sb.append(partText)
                }
            }
            sb.toString()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun extractErrorMessage(rawJson: String): String? {
        return try {
            if (rawJson.isBlank()) return null
            val root = JSONObject(rawJson)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }
}

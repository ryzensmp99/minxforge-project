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
import java.nio.charset.StandardCharsets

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

    const val CONNECT_TIMEOUT_MS = 180_000
    const val READ_TIMEOUT_MS = 300_000
    const val WRITE_TIMEOUT_MS = 180_000

    val FALLBACK_ORDER: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    private val BLOCKED_MODELS: Set<String> = setOf(
        "gemini-4-carbon",
        "gemini-4-argon"
    )

    fun sanitizePreferredModel(modelId: String): String {
        val clean = modelId.trim()
        if (clean in BLOCKED_MODELS) return FALLBACK_ORDER.first()
        return if (clean in FALLBACK_ORDER) clean else FALLBACK_ORDER.first()
    }

    suspend fun ping(
        apiKey: String,
        preferredModelId: String,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int,
        onLog: (LogLevel, String) -> Unit
    ): EnginePingOutcome = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext EnginePingOutcome(false, sanitizePreferredModel(preferredModelId), "Gemini API key is missing.")
        }

        val primary = sanitizePreferredModel(preferredModelId)
        val candidates = if (autoFallbackEnabled) {
            listOf(primary) + FALLBACK_ORDER.filterNot { it == primary }
        } else {
            listOf(primary)
        }
        val attemptLimit = maxRetryAttempts.coerceIn(1, candidates.size)

        for ((index, model) in candidates.take(attemptLimit).withIndex()) {
            var conn: HttpURLConnection? = null
            try {
                onLog(LogLevel.API, "Testing connection with $model...")
                val url = URL("$BASE_URL/$model:generateContent?key=$cleanKey")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", "Respond with 'PONG' only.")
                        }))
                    }))
                }

                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use {
                    it.write(body.toString())
                    it.flush()
                }

                val code = conn.responseCode
                if (code in 200..299) {
                    onLog(LogLevel.SUCCESS, "$model responded HTTP $code")
                    return@withContext EnginePingOutcome(true, model, "Connected to $model")
                } else {
                    val errBody = readStream(conn.errorStream)
                    onLog(LogLevel.WARN, "$model returned HTTP $code: ${extractApiError(errBody, code)}")
                }
            } catch (e: Throwable) {
                onLog(LogLevel.WARN, "Failed to reach $model: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                conn?.disconnect()
            }

            if (autoFallbackEnabled && index + 1 < attemptLimit) {
                val nextModel = candidates[index + 1]
                onLog(LogLevel.FALLBACK, "Auto-Fallback switching ping from $model -> $nextModel")
            }
        }
        EnginePingOutcome(false, primary, "Could not connect to any Gemini model candidate.")
    }

    suspend fun generate(
        apiKey: String,
        prompt: String,
        preferredModelId: String,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int,
        existingFilesForUpdate: List<GeneratedFile> = emptyList(),
        onLog: (LogLevel, String) -> Unit
    ): EngineGenerationOutcome = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext EngineGenerationOutcome(
                success = false,
                modelUsed = sanitizePreferredModel(preferredModelId),
                rawText = "",
                files = emptyList(),
                errorMessage = "Gemini API key is missing. Add it in Settings."
            )
        }

        val primary = sanitizePreferredModel(preferredModelId)
        val candidates = if (autoFallbackEnabled) {
            listOf(primary) + FALLBACK_ORDER.filterNot { it == primary }
        } else {
            listOf(primary)
        }
        val attemptLimit = maxRetryAttempts.coerceIn(1, candidates.size)

        val attempted = mutableListOf<String>()
        var lastError: String? = null

        for ((index, model) in candidates.take(attemptLimit).withIndex()) {
            attempted.add(model)
            var conn: HttpURLConnection? = null
            try {
                onLog(LogLevel.MODEL, "Active model: $model (connect=${CONNECT_TIMEOUT_MS / 1000}s, read=${READ_TIMEOUT_MS / 1000}s)")
                val url = URL("$BASE_URL/$model:generateContent?key=$cleanKey")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }

                val finalPrompt = if (existingFilesForUpdate.isNotEmpty() && !prompt.contains("EXISTING WORKSPACE FILES", ignoreCase = true)) {
                    buildString {
                        append(prompt)
                        append("\n\nEXISTING FILES CONTEXT (preserve working logic):\n")
                        existingFilesForUpdate.take(15).forEach { gf ->
                            append("--- FILE: ").append(gf.path).append(" ---\n")
                            append(gf.content.take(1200)).append("\n\n")
                        }
                    }
                } else {
                    prompt
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", finalPrompt)
                        }))
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.25)
                        put("maxOutputTokens", 65536)
                    })
                }

                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use {
                    it.write(body.toString())
                    it.flush()
                }

                val code = conn.responseCode
                if (code in 200..299) {
                    val rawResponse = readStream(conn.inputStream)
                    val extractedText = extractCandidateText(rawResponse)
                    if (extractedText.isBlank()) {
                        lastError = "$model returned an empty response body."
                        onLog(LogLevel.WARN, lastError!!)
                    } else {
                        val files = ProjectParser.parseFiles(extractedText)
                        if (files.isNotEmpty()) {
                            if (ProjectParser.isResponseTruncated(extractedText)) {
                                onLog(LogLevel.WARN, "$model output hit token boundary; recovered ${files.size} complete files.")
                            }
                            onLog(LogLevel.SUCCESS, "$model generated ${files.size} workspace files.")
                            return@withContext EngineGenerationOutcome(
                                success = true,
                                modelUsed = model,
                                rawText = extractedText,
                                files = files,
                                attemptedModels = attempted.toList()
                            )
                        } else {
                            lastError = "$model returned text without parseable workspace files."
                            onLog(LogLevel.WARN, lastError!!)
                        }
                    }
                } else {
                    val errBody = readStream(conn.errorStream)
                    val reason = extractApiError(errBody, code)
                    lastError = "$model HTTP $code: $reason"
                    val retryable = code in setOf(404, 408, 409, 429, 500, 502, 503, 504)
                    onLog(if (retryable) LogLevel.WARN else LogLevel.ERROR, lastError!!)
                    if (!retryable && code in 400..403 && !autoFallbackEnabled) {
                        return@withContext EngineGenerationOutcome(
                            success = false,
                            modelUsed = model,
                            rawText = "",
                            files = emptyList(),
                            errorMessage = lastError,
                            attemptedModels = attempted.toList()
                        )
                    }
                }
            } catch (e: SocketTimeoutException) {
                lastError = "$model timed out after ${READ_TIMEOUT_MS / 1000}s: ${e.message ?: "SocketTimeoutException"}"
                onLog(LogLevel.WARN, lastError!!)
            } catch (e: Throwable) {
                lastError = "$model error: ${e.message ?: e.javaClass.simpleName}"
                onLog(LogLevel.WARN, lastError!!)
            } finally {
                conn?.disconnect()
            }

            if (autoFallbackEnabled && index + 1 < attemptLimit) {
                val nextModel = candidates[index + 1]
                onLog(LogLevel.FALLBACK, "Auto-Fallback switching from $model -> $nextModel")
            }
        }

        EngineGenerationOutcome(
            success = false,
            modelUsed = attempted.lastOrNull() ?: primary,
            rawText = "",
            files = emptyList(),
            errorMessage = lastError ?: "All Gemini model candidates failed.",
            attemptedModels = attempted.toList()
        )
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append('\n')
            }
            sb.toString()
        }
    }

    private fun extractCandidateText(rawJson: String): String {
        if (rawJson.isBlank()) return ""
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val first = candidates.optJSONObject(0) ?: return ""
            val content = first.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val text = part.optString("text", "")
                if (text.isNotEmpty()) {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append(text)
                }
            }
            sb.toString()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun extractApiError(errBody: String, code: Int): String {
        if (errBody.isBlank()) return "HTTP $code"
        return try {
            val root = JSONObject(errBody)
            val err = root.optJSONObject("error")
            err?.optString("message", "HTTP $code")?.take(220) ?: errBody.take(220)
        } catch (_: Throwable) {
            errBody.take(220)
        }
    }
}

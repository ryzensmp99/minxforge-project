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
    val reasonTag: String = "unknown",
    val finishReason: String = ""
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

    // Extended timeouts (3-5 minutes) to prevent 60s SocketTimeoutException on large multi-file apps & games
    const val CONNECT_TIMEOUT_MS = 180_000
    const val READ_TIMEOUT_MS = 300_000
    const val WRITE_TIMEOUT_MS = 180_000

    private const val PING_CONNECT_TIMEOUT_MS = 45_000
    private const val PING_READ_TIMEOUT_MS = 60_000
    private const val MAX_CONTINUATION_STEPS = 2
    private const val MAX_OUTPUT_TOKENS = 8192

    val FALLBACK_ORDER: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    private val FALLBACK_HTTP_CODES: Set<Int> = setOf(404, 408, 409, 429, 500, 502, 503, 504)

    private fun timestamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    fun sanitizePreferredModel(modelId: String): String {
        val cleaned = MinxForgeConfigStore.sanitizeModelId(modelId.trim())
        return if (cleaned in FALLBACK_ORDER) cleaned else FALLBACK_ORDER.first()
    }

    fun resolveCandidates(preferredModelId: String, autoFallbackEnabled: Boolean): List<String> {
        val cleanPreferred = sanitizePreferredModel(preferredModelId)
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
            reason.contains("empty") ||
            err.contains("quota") ||
            err.contains("rate limit") ||
            err.contains("resource exhausted") ||
            err.contains("overloaded") ||
            err.contains("timeout") ||
            err.contains("timed out") ||
            err.contains("not found") ||
            err.contains("conflict") ||
            err.contains("unavailable") ||
            err.contains("capacity") ||
            err.contains("busy")
    }

    private fun buildRetrySchedule(
        candidates: List<String>,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int
    ): List<String> {
        if (candidates.isEmpty()) return emptyList()
        if (!autoFallbackEnabled) {
            return listOf(candidates.first())
        }
        val budget = maxRetryAttempts.coerceIn(candidates.size, 12)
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
            return@withContext EnginePingOutcome(false, sanitizePreferredModel(preferredModelId), "API key is empty.")
        }

        val candidates = resolveCandidates(preferredModelId, autoFallbackEnabled)
        val schedule = buildRetrySchedule(candidates, autoFallbackEnabled, maxRetryAttempts.coerceAtMost(FALLBACK_ORDER.size))
        var lastError = "No model responded."

        onLog(LogLevel.API, "[${timestamp()}] Pinging Gemini API (${if (autoFallbackEnabled) "auto-fallback ON" else "single model"}): ${schedule.joinToString(" -> ")}")

        for ((index, modelId) in schedule.withIndex()) {
            MinxForgeConfigStore.setActiveModel(modelId)
            onLog(LogLevel.API, "[${timestamp()}] Ping attempt ${index + 1}/${schedule.size}: $modelId")

            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                userPrompt = "Reply with the single word OK.",
                systemInstruction = "You are a connectivity probe. Output only OK.",
                maxOutputTokens = 32,
                temperature = 0.0,
                connectTimeoutMs = PING_CONNECT_TIMEOUT_MS,
                readTimeoutMs = PING_READ_TIMEOUT_MS
            )

            if (attempt.ok) {
                onLog(LogLevel.SUCCESS, "[${timestamp()}] Ping succeeded via $modelId: ${attempt.text.trim().take(40)}")
                return@withContext EnginePingOutcome(
                    success = true,
                    modelUsed = modelId,
                    message = "Connected successfully using $modelId."
                )
            }

            lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode}"
            val nextModel = schedule.getOrNull(index + 1)
            val switchNow = autoFallbackEnabled && nextModel != null && shouldSwitchImmediately(attempt)
            if (switchNow && nextModel != null) {
                onLog(LogLevel.WARN, "[${timestamp()}] $modelId failed (${attempt.reasonTag}: $lastError) -> Switching immediately to $nextModel")
                continue
            }

            onLog(LogLevel.ERROR, "[${timestamp()}] Ping failed on $modelId (${attempt.reasonTag}): $lastError")
            if (!autoFallbackEnabled || !shouldSwitchImmediately(attempt)) {
                break
            }
        }

        EnginePingOutcome(
            success = false,
            modelUsed = candidates.firstOrNull() ?: FALLBACK_ORDER.first(),
            message = lastError
        )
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
                modelUsed = sanitizePreferredModel(preferredModelId),
                rawText = "",
                files = emptyList(),
                errorMessage = "Gemini API key is missing. Add it in Settings."
            )
        }

        val candidates = resolveCandidates(preferredModelId, autoFallbackEnabled)
        val schedule = buildRetrySchedule(candidates, autoFallbackEnabled, maxRetryAttempts)
        val attempted = mutableListOf<String>()
        var lastError = "Generation failed across all fallback models."
        var lastRawText = ""

        val systemInstruction = buildString {
            appendLine("You are MinxForge AI, a senior multi-platform software engineer.")
            appendLine("Return ONLY a valid JSON object matching this exact schema (no markdown fences, no extra commentary):")
            appendLine("{\"files\":[{\"path\":\"relative/path/to/file\",\"content\":\"complete file content\"}]}")
            appendLine("Generate complete, production-ready, compilable source files and build scripts.")
            appendLine("Never emit GENERATED_BLUEPRINT.md or placeholder TODO stubs.")
        }

        onLog(
            LogLevel.API,
            "[${timestamp()}] Timeouts configured: connect=${CONNECT_TIMEOUT_MS / 1000}s, read=${READ_TIMEOUT_MS / 1000}s, write=${WRITE_TIMEOUT_MS / 1000}s"
        )
        onLog(
            LogLevel.INFO,
            "[${timestamp()}] Fallback queue (${if (autoFallbackEnabled) "AUTO-FALLBACK ON" else "SINGLE MODEL"}): ${schedule.joinToString(" -> ")}"
        )

        for ((index, modelId) in schedule.withIndex()) {
            attempted.add(modelId)
            MinxForgeConfigStore.setActiveModel(modelId)
            onModelActive(modelId)

            onLog(LogLevel.API, "[${timestamp()}] Build attempt ${index + 1}/${schedule.size} using model: $modelId")

            val initialAttempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = modelId,
                userPrompt = prompt,
                systemInstruction = systemInstruction,
                maxOutputTokens = MAX_OUTPUT_TOKENS,
                temperature = 0.35,
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS
            )

            if (!initialAttempt.ok) {
                lastError = initialAttempt.errorMessage ?: "HTTP ${initialAttempt.statusCode}"
                val nextModel = schedule.getOrNull(index + 1)
                if (autoFallbackEnabled && nextModel != null && shouldSwitchImmediately(initialAttempt)) {
                    onLog(
                        LogLevel.WARN,
                        "[${timestamp()}] [$modelId] failed (${initialAttempt.reasonTag}: $lastError) -> Switching immediately to $nextModel"
                    )
                    continue
                }
                onLog(LogLevel.ERROR, "[${timestamp()}] [$modelId] error (${initialAttempt.reasonTag}): $lastError")
                if (!autoFallbackEnabled || !shouldSwitchImmediately(initialAttempt)) {
                    return@withContext EngineGenerationOutcome(
                        success = false,
                        modelUsed = modelId,
                        rawText = lastRawText,
                        files = emptyList(),
                        errorMessage = lastError,
                        attemptedModels = attempted
                    )
                }
                continue
            }

            val combined = StringBuilder(initialAttempt.text)
            var finishReason = initialAttempt.finishReason

            var step = 0
            while (step < MAX_CONTINUATION_STEPS &&
                (finishReason.equals("MAX_TOKENS", ignoreCase = true) || ProjectParser.isResponseTruncated(combined.toString()))
            ) {
                step++
                val tail = combined.toString().takeLast(320)
                onLog(LogLevel.INFO, "[${timestamp()}] [$modelId] Output truncated ($finishReason). Continuation step $step/$MAX_CONTINUATION_STEPS...")

                val contPrompt = "Your previous JSON response was cut off right after:\n$tail\n\nContinue EXACTLY from the next character without repeating prior text and finish the valid JSON object."
                val contAttempt = executeGenerateContent(
                    apiKey = cleanKey,
                    modelId = modelId,
                    userPrompt = contPrompt,
                    systemInstruction = systemInstruction,
                    maxOutputTokens = MAX_OUTPUT_TOKENS,
                    temperature = 0.2,
                    connectTimeoutMs = CONNECT_TIMEOUT_MS,
                    readTimeoutMs = READ_TIMEOUT_MS
                )
                if (!contAttempt.ok || contAttempt.text.isBlank()) {
                    onLog(LogLevel.WARN, "[${timestamp()}] [$modelId] Continuation step $step stopped (${contAttempt.reasonTag}). Parsing collected output...")
                    break
                }
                combined.append(contAttempt.text)
                finishReason = contAttempt.finishReason
            }

            val finalRaw = combined.toString()
            lastRawText = finalRaw
            val parsedFiles = ProjectParser.parseFiles(finalRaw)

            if (parsedFiles.isNotEmpty()) {
                onLog(LogLevel.SUCCESS, "[${timestamp()}] [$modelId] Generated ${parsedFiles.size} file(s) successfully!")
                return@withContext EngineGenerationOutcome(
                    success = true,
                    modelUsed = modelId,
                    rawText = finalRaw,
                    files = parsedFiles,
                    attemptedModels = attempted
                )
            }

            lastError = "Model $modelId returned a response, but no valid project files could be parsed."
            val nextModel = schedule.getOrNull(index + 1)
            if (autoFallbackEnabled && nextModel != null) {
                onLog(LogLevel.WARN, "[${timestamp()}] [$modelId] $lastError -> Switching immediately to $nextModel")
                continue
            }
            onLog(LogLevel.ERROR, "[${timestamp()}] [$modelId] $lastError")
        }

        EngineGenerationOutcome(
            success = false,
            modelUsed = attempted.lastOrNull() ?: candidates.firstOrNull() ?: FALLBACK_ORDER.first(),
            rawText = lastRawText,
            files = emptyList(),
            errorMessage = lastError,
            attemptedModels = attempted
        )
    }

    private fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        userPrompt: String,
        systemInstruction: String,
        maxOutputTokens: Int,
        temperature: Double,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): EngineAttemptResult {
        var conn: HttpURLConnection? = null
        return try {
            val encodedModel = URLEncoder.encode(modelId, "UTF-8")
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val url = URL("$BASE_URL/$encodedModel:generateContent?key=$encodedKey")

            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                useCaches = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", temperature)
                        put("maxOutputTokens", maxOutputTokens)
                    }
                )
            }

            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            if (code !in 200..299) {
                val parsedError = extractApiErrorMessage(body).ifBlank { "HTTP $code" }
                val tag = when (code) {
                    409 -> "http-409-conflict"
                    429 -> "http-429-rate-limit"
                    503 -> "http-503-unavailable"
                    404 -> "http-404-model-not-found"
                    408, 504 -> "http-$code-timeout"
                    500, 502 -> "http-$code-server"
                    else -> "http-$code"
                }
                return EngineAttemptResult(
                    ok = false,
                    statusCode = code,
                    text = "",
                    errorMessage = parsedError,
                    reasonTag = tag
                )
            }

            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                val blockMsg = json.optJSONObject("promptFeedback")?.optString("blockReason", "") ?: ""
                val err = if (blockMsg.isNotBlank()) "Blocked by safety filter ($blockMsg)" else "Empty candidates returned."
                return EngineAttemptResult(false, code, "", err, reasonTag = "empty-response")
            }

            val firstCandidate = candidates.optJSONObject(0) ?: JSONObject()
            val finishReason = firstCandidate.optString("finishReason", "")
            val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
            val textBuilder = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.has("text")) {
                    textBuilder.append(part.optString("text", ""))
                }
            }

            val finalText = textBuilder.toString()
            if (finalText.isBlank()) {
                return EngineAttemptResult(
                    ok = false,
                    statusCode = code,
                    text = "",
                    errorMessage = "Model returned empty text (finishReason=$finishReason).",
                    reasonTag = "empty-text",
                    finishReason = finishReason
                )
            }

            EngineAttemptResult(
                ok = true,
                statusCode = code,
                text = finalText,
                reasonTag = "ok",
                finishReason = finishReason
            )
        } catch (e: SocketTimeoutException) {
            EngineAttemptResult(
                ok = false,
                statusCode = 408,
                text = "",
                errorMessage = "Request timed out (${readTimeoutMs / 1000}s read / ${connectTimeoutMs / 1000}s connect).",
                reasonTag = "timeout"
            )
        } catch (e: Throwable) {
            EngineAttemptResult(
                ok = false,
                statusCode = 0,
                text = "",
                errorMessage = e.message ?: e.javaClass.simpleName,
                reasonTag = "network-error"
            )
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun extractApiErrorMessage(rawError: String): String {
        if (rawError.isBlank()) return ""
        return try {
            val root = JSONObject(rawError)
            root.optJSONObject("error")?.optString("message", "") ?: rawError.take(260)
        } catch (_: Throwable) {
            rawError.take(260)
        }
    }
}

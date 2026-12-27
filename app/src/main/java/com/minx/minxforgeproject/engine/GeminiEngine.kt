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
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    fun sanitizePreferredModel(modelId: String): String {
        val clean = modelId.trim()
        return if (clean in FALLBACK_ORDER) clean else FALLBACK_ORDER.first()
    }

    suspend fun ping(
        apiKey: String,
        preferredModelId: String,
        autoFallbackEnabled: Boolean,
        maxRetryAttempts: Int,
        onLog: (LogLevel, String) -> Unit
    ): EnginePingOutcome = withContext(Dispatchers.IO) {
        val candidates = if (autoFallbackEnabled) {
            listOf(sanitizePreferredModel(preferredModelId)) + FALLBACK_ORDER.filterNot { it == preferredModelId }
        } else {
            listOf(sanitizePreferredModel(preferredModelId))
        }

        for (model in candidates.take(maxRetryAttempts)) {
            try {
                onLog(LogLevel.API, "Testing connection with $model...")
                val url = URL("$BASE_URL/$model:generateContent?key=$apiKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 30_000
                    readTimeout = 30_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", "Respond with 'PONG' only.")
                        }))
                    }))
                }

                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body.toString()) }

                val code = conn.responseCode
                if (code in 200..299) {
                    onLog(LogLevel.SUCCESS, "$model responded HTTP $code")
                    return@withContext EnginePingOutcome(true, model, "Connected to $model")
                } else {
                    onLog(LogLevel.WARN, "$model returned HTTP $code")
                }
            } catch (e: Throwable) {
                onLog(LogLevel.WARN, "Failed to reach $model: ${e.message}")
            }
        }
        EnginePingOutcome(false, preferredModelId, "Could not connect to any Gemini model candidate.")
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
        val candidates = if (autoFallbackEnabled) {
            listOf(sanitizePreferredModel(preferredModelId)) + FALLBACK_ORDER.filterNot { it == preferredModelId }
        } else {
            listOf(sanitizePreferredModel(preferredModelId))
        }

        val attempted = mutableListOf<String>()
        var lastError: String? = null

        for (model in candidates.take(maxRetryAttempts)) {
            attempted.add(model)
            try {
                onLog(LogLevel.LLM, "Calling model $model...")
                val url = URL("$BASE_URL/$model:generateContent?key=$apiKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", prompt)
                        }))
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.2)
                        put("maxOutputTokens", 8192)
                    })
                }

                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body.toString()) }

                val code = conn.responseCode
                if (code in 200..299) {
                    val resp = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use(BufferedReader::readText)
                    val json = JSONObject(resp)
                    val candidatesArr = json.optJSONArray("candidates")
                    val firstCandidate = candidatesArr?.optJSONObject(0)
                    val content = firstCandidate?.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    val rawText = parts?.optJSONObject(0)?.optString("text", "") ?: ""

                    val files = ProjectParser.parseFiles(rawText)
                    if (files.isNotEmpty()) {
                        onLog(LogLevel.SUCCESS, "$model synthesized ${files.size} workspace files.")
                        return@withContext EngineGenerationOutcome(
                            success = true,
                            modelUsed = model,
                            rawText = rawText,
                            files = files,
                            attemptedModels = attempted
                        )
                    } else {
                        onLog(LogLevel.WARN, "$model generated text but 0 valid files were parsed.")
                    }
                } else {
                    val errResp = conn.errorStream?.bufferedReader(StandardCharsets.UTF_8)?.use(BufferedReader::readText)
                    lastError = "HTTP $code: $errResp"
                    onLog(LogLevel.FALLBACK, "Model $model failed with HTTP $code, triggering fallback...")
                }
            } catch (e: Throwable) {
                lastError = e.message
                onLog(LogLevel.FALLBACK, "Model $model threw exception: ${e.message}, falling back...")
            }
        }

        EngineGenerationOutcome(
            success = false,
            modelUsed = attempted.lastOrNull() ?: preferredModelId,
            rawText = "",
            files = emptyList(),
            errorMessage = lastError ?: "All candidate models failed.",
            attemptedModels = attempted
        )
    }
}

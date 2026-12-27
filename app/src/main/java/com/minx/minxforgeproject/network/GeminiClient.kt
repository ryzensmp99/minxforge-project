package com.minx.minxforgeproject.network

import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.parser.ProjectParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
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

        val candidates = if (smartFallback) {
            GeminiModelCatalog.orderedFrom(preferredModelId)
        } else {
            listOf(GeminiModelCatalog.findSpec(preferredModelId))
        }

        var lastError = "No model responded."
        for ((idx, spec) in candidates.withIndex()) {
            onLog(LogLevel.API, "Pinging ${spec.id} (#${idx + 1}/${candidates.size})...")
            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = spec.id,
                prompt = "Reply with exactly: MINX_OK",
                temperature = 0.0
            )
            if (attempt.ok) {
                onLog(LogLevel.SUCCESS, "Verified connection on ${spec.id}")
                return@withContext GeminiPingResult(
                    success = true,
                    modelUsed = spec.id,
                    message = "Connected via ${spec.id}"
                )
            }
            lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode}"
            if (smartFallback && idx < candidates.lastIndex && shouldFallback(attempt)) {
                val next = candidates[idx + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "${spec.id} failed (${attempt.reasonTag}). Smart Fallback -> ${next.id}"
                )
            } else {
                onLog(LogLevel.ERROR, "${spec.id} failed: $lastError")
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

        val candidates = if (smartFallback) {
            GeminiModelCatalog.orderedFrom(preferredModelId)
        } else {
            listOf(GeminiModelCatalog.findSpec(preferredModelId))
        }

        val attempted = mutableListOf<String>()
        var lastError = "All candidate models failed."

        for ((idx, spec) in candidates.withIndex()) {
            attempted.add(spec.id)
            onModelActive(spec.id)
            onLog(
                LogLevel.MODEL,
                "Invoking ${spec.id} (priority #${spec.priority}, attempt ${idx + 1}/${candidates.size})"
            )

            val attempt = executeGenerateContent(
                apiKey = cleanKey,
                modelId = spec.id,
                prompt = prompt,
                temperature = 0.2
            )

            if (attempt.ok) {
                var accumulatedFiles = ProjectParser.parseFiles(attempt.text)
                var combinedRaw = attempt.text

                // Safe Auto-Continuation Loop if response was cut off
                var continuationStep = 0
                while (ProjectParser.isResponseTruncated(combinedRaw) && continuationStep < MAX_CONTINUATION_STEPS) {
                    continuationStep++
                    onLog(LogLevel.FALLBACK, "[FALLBACK] Response truncated—continuing remaining files (pass $continuationStep)...")
                    
                    val existingPaths = accumulatedFiles.map { it.path }.joinToString(", ")
                    val continuePrompt = "CONTINUATION: The previous response ended abruptly. Already received files: [$existingPaths]. Output ONLY the remaining files in the identical JSON format {\"files\": [{\"path\": \"...\", \"content\": \"...\"}]}. Do NOT repeat already completed files. Continue:"
                    
                    val contAttempt = executeGenerateContent(
                        apiKey = cleanKey,
                        modelId = spec.id,
                        prompt = continuePrompt,
                        temperature = 0.2
                    )
                    if (contAttempt.ok) {
                        val newFiles = ProjectParser.parseFiles(contAttempt.text)
                        if (newFiles.isNotEmpty()) {
                            combinedRaw += "\n" + contAttempt.text
                            val merged = (accumulatedFiles + newFiles)
                            accumulatedFiles = ProjectParser.sanitizeAndDeduplicate(merged)
                            onLog(LogLevel.INFO, "Appended ${newFiles.size} continued file(s). Total so far: ${accumulatedFiles.size}.")
                        } else {
                            break
                        }
                    } else {
                        break
                    }
                }

                if (accumulatedFiles.isNotEmpty()) {
                    onLog(LogLevel.SUCCESS, "${spec.id} generated ${accumulatedFiles.size} workspace file(s).")
                    return@withContext GeminiGenerationResult(
                        success = true,
                        modelUsed = spec.id,
                        rawText = combinedRaw,
                        files = accumulatedFiles,
                        attemptedModels = attempted
                    )
                } else {
                    onLog(LogLevel.WARN, "${spec.id} returned response without valid file blocks.")
                }
            }

            lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode}"
            if (smartFallback && idx < candidates.lastIndex && shouldFallback(attempt)) {
                val next = candidates[idx + 1]
                onLog(LogLevel.FALLBACK, "${spec.id} failure (${attempt.reasonTag}). Smart Fallback -> ${next.id}")
            } else {
                onLog(LogLevel.ERROR, "${spec.id} failed: $lastError")
                if (!smartFallback || !shouldFallback(attempt)) break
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
        if (attempt.statusCode in listOf(404, 429, 500, 502, 503, 504)) return true
        val tag = attempt.reasonTag
        return tag in listOf("TIMEOUT", "RATE_LIMIT", "OVERLOAD", "MODEL_NOT_FOUND", "NETWORK_ERROR", "EMPTY_RESPONSE")
    }

    private fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        prompt: String,
        temperature: Double
    ): AttemptResult {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = "$BASE_URL/$modelId:generateContent?key=$apiKey"
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "MinxAIStudio/2.0")
            }

            val requestBody = JSONObject().apply {
                val partsArray = JSONArray().apply {
                    put(JSONObject().put("text", prompt))
                }
                val contentsArray = JSONArray().apply {
                    put(JSONObject().put("parts", partsArray))
                }
                put("contents", contentsArray)
                put("generationConfig", JSONObject().apply {
                    put("temperature", temperature)
                    put("maxOutputTokens", 8192)
                })
            }

            connection.outputStream.use {
                it.write(requestBody.toString().toByteArray(StandardCharsets.UTF_8))
                it.flush()
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val responseString = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""

            if (statusCode in 200..299) {
                val root = JSONObject(responseString)
                val candidates = root.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val first = candidates.getJSONObject(0)
                    val content = first.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    val textBuilder = StringBuilder()
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val p = parts.getJSONObject(i)
                            textBuilder.append(p.optString("text", ""))
                        }
                    }
                    val finalText = textBuilder.toString()
                    if (finalText.isNotBlank()) {
                        AttemptResult(true, statusCode, finalText)
                    } else {
                        AttemptResult(false, statusCode, "", "Empty text returned", "EMPTY_RESPONSE")
                    }
                } else {
                    AttemptResult(false, statusCode, "", "No candidates found in response", "EMPTY_RESPONSE")
                }
            } else {
                val tag = when (statusCode) {
                    404 -> "MODEL_NOT_FOUND"
                    429 -> "RATE_LIMIT"
                    in 500..599 -> "OVERLOAD"
                    else -> "HTTP_$statusCode"
                }
                AttemptResult(false, statusCode, "", responseString.take(240), tag)
            }
        } catch (e: SocketTimeoutException) {
            AttemptResult(false, -1, "", "Request timed out", "TIMEOUT")
        } catch (e: Throwable) {
            AttemptResult(false, -1, "", e.message ?: e.javaClass.simpleName, "NETWORK_ERROR")
        } finally {
            connection?.disconnect()
        }
    }
}

package com.minx.minxforgeproject.network

import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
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

object GeminiClient {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000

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
                temperature = 0.25
            )

            if (attempt.ok && attempt.text.isNotBlank()) {
                val parsedFiles = parseGeneratedFiles(attempt.text)
                onLog(
                    LogLevel.SUCCESS,
                    "Model ${spec.id} returned ${parsedFiles.size} file(s)."
                )
                return@withContext GeminiGenerationResult(
                    success = true,
                    modelUsed = spec.id,
                    rawText = attempt.text,
                    files = parsedFiles,
                    attemptedModels = attempted
                )
            }

            lastError = attempt.errorMessage ?: "HTTP ${attempt.statusCode} error"
            val canSwitch = smartFallback && idx < candidates.lastIndex && shouldFallback(attempt)
            if (canSwitch) {
                val next = candidates[idx + 1]
                onLog(
                    LogLevel.FALLBACK,
                    "${spec.id} hit ${attempt.reasonTag}. Auto-switching -> ${next.id}"
                )
            } else {
                onLog(LogLevel.ERROR, "${spec.id} stopped: $lastError")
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

    private data class HttpAttempt(
        val ok: Boolean,
        val statusCode: Int,
        val text: String = "",
        val errorMessage: String? = null,
        val timedOut: Boolean = false,
        val reasonTag: String = "ERROR"
    )

    private fun shouldFallback(attempt: HttpAttempt): Boolean {
        if (attempt.timedOut) return true
        if (attempt.statusCode in setOf(404, 408, 429, 500, 502, 503, 504)) return true
        val msg = (attempt.errorMessage ?: "").lowercase()
        return msg.contains("quota") ||
            msg.contains("rate") ||
            msg.contains("overload") ||
            msg.contains("timeout") ||
            msg.contains("temporarily") ||
            msg.contains("unavailable") ||
            msg.contains("resource_exhausted") ||
            msg.contains("not found")
    }

    private fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        prompt: String,
        temperature: Double
    ): HttpAttempt {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$BASE_URL/$modelId:generateContent?key=$apiKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val body = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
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

            conn.outputStream.use { os ->
                os.write(body.toString().toByteArray(StandardCharsets.UTF_8))
                os.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val rawResponse = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            if (status in 200..299) {
                val text = extractCandidateText(rawResponse)
                if (text.isBlank()) {
                    HttpAttempt(
                        ok = false,
                        statusCode = status,
                        errorMessage = "Empty response content from $modelId",
                        reasonTag = "EMPTY"
                    )
                } else {
                    HttpAttempt(ok = true, statusCode = status, text = text, reasonTag = "OK")
                }
            } else {
                val apiErr = extractErrorMessage(rawResponse).ifBlank { "HTTP $status" }
                val tag = when (status) {
                    429 -> "429 RATE LIMIT"
                    503 -> "503 OVERLOADED"
                    504, 408 -> "$status TIMEOUT"
                    404 -> "404 MODEL UNAVAILABLE"
                    else -> "HTTP $status"
                }
                HttpAttempt(
                    ok = false,
                    statusCode = status,
                    errorMessage = apiErr,
                    reasonTag = tag
                )
            }
        } catch (e: SocketTimeoutException) {
            HttpAttempt(
                ok = false,
                statusCode = 408,
                errorMessage = "Request timed out: ${e.message ?: "timeout"}",
                timedOut = true,
                reasonTag = "TIMEOUT"
            )
        } catch (e: Throwable) {
            HttpAttempt(
                ok = false,
                statusCode = -1,
                errorMessage = e.message ?: e.javaClass.simpleName,
                timedOut = e.message?.contains("timeout", ignoreCase = true) == true,
                reasonTag = "NETWORK ERROR"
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
            val first = candidates.optJSONObject(0) ?: return ""
            val content = first.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                sb.append(p.optString("text", ""))
            }
            sb.toString().trim()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun extractErrorMessage(rawJson: String): String {
        return try {
            val root = JSONObject(rawJson)
            val error = root.optJSONObject("error") ?: return rawJson.take(220)
            error.optString("message", rawJson.take(220))
        } catch (_: Throwable) {
            rawJson.take(220)
        }
    }

    fun parseGeneratedFiles(rawText: String): List<GeneratedFile> {
        val cleaned = rawText.trim()
        val jsonCandidate = tryExtractJsonObject(cleaned)
        if (jsonCandidate != null) {
            try {
                val obj = JSONObject(jsonCandidate)
                val filesArr = obj.optJSONArray("files")
                if (filesArr != null && filesArr.length() > 0) {
                    val parsed = mutableListOf<GeneratedFile>()
                    for (i in 0 until filesArr.length()) {
                        val fObj = filesArr.optJSONObject(i) ?: continue
                        val path = fObj.optString("path", "").trim()
                        val content = fObj.optString("content", "")
                        if (path.isNotBlank()) {
                            parsed.add(GeneratedFile(path, content))
                        }
                    }
                    if (parsed.isNotEmpty()) return parsed
                }
            } catch (_: Throwable) {
            }
        }
        return listOf(
            GeneratedFile(
                path = "GENERATED_BLUEPRINT.md",
                content = cleaned
            )
        )
    }

    private fun tryExtractJsonObject(text: String): String? {
        return try {
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            if (start >= 0 && end > start) {
                text.substring(start, end + 1)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }
}

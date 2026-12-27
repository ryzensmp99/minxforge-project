package com.minx.minxforgeproject.network

import com.minx.minxforgeproject.engine.GeminiEngine
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.WorkspaceConfigStore
import java.util.Locale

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

    const val CONNECT_TIMEOUT_SECONDS: Int = GeminiEngine.CONNECT_TIMEOUT_MS / 1000
    const val READ_TIMEOUT_SECONDS: Int = GeminiEngine.READ_TIMEOUT_MS / 1000
    const val WRITE_TIMEOUT_SECONDS: Int = GeminiEngine.WRITE_TIMEOUT_MS / 1000

    val EXACT_FALLBACK_ORDER: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    private val BLOCKED_MODEL_IDS: Set<String> = setOf(
        "gemini-4-carbon",
        "gemini-4-argon"
    )

    private fun resolveSafeModel(rawModelId: String, onLog: (LogLevel, String) -> Unit): String {
        val cleaned = rawModelId.trim()
        if (cleaned.lowercase(Locale.US) in BLOCKED_MODEL_IDS) {
            val replacement = EXACT_FALLBACK_ORDER.first()
            onLog(LogLevel.WARN, "Blocked model '$cleaned' skipped -> using '$replacement'")
            return replacement
        }
        val sanitized = GeminiEngine.sanitizePreferredModel(cleaned)
        return if (sanitized in EXACT_FALLBACK_ORDER) sanitized else EXACT_FALLBACK_ORDER.first()
    }

    private fun buildOrderedChain(primaryModelId: String): List<String> {
        val engineFiltered = GeminiEngine.FALLBACK_ORDER.filter {
            it in EXACT_FALLBACK_ORDER && it.lowercase(Locale.US) !in BLOCKED_MODEL_IDS
        }
        val base = if (engineFiltered.isNotEmpty()) engineFiltered else EXACT_FALLBACK_ORDER
        return listOf(primaryModelId) + base.filterNot { it == primaryModelId }
    }

    private fun isRetryableFallbackError(errorMessage: String?): Boolean {
        val msg = errorMessage.orEmpty().lowercase(Locale.US)
        return msg.contains("timeout") ||
            msg.contains("timed out") ||
            msg.contains("sockettimeout") ||
            msg.contains("429") ||
            msg.contains("503") ||
            msg.contains("409") ||
            msg.contains("quota") ||
            msg.contains("rate limit") ||
            msg.contains("resource exhausted") ||
            msg.contains("overloaded") ||
            msg.contains("unavailable") ||
            msg.contains("conflict")
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        onLog: (LogLevel, String) -> Unit
    ): GeminiPingResult {
        val masterConfig = MinxForgeConfigStore.config.value
        val effectiveFallback = masterConfig.autoFallbackEnabled
        val rawModel = masterConfig.primaryModelId.trim().ifBlank { preferredModelId.trim() }
        val safeModel = resolveSafeModel(rawModel, onLog)
        val orderedChain = buildOrderedChain(safeModel)
        val effectiveRetries = masterConfig.maxRetryAttempts.coerceAtLeast(orderedChain.size)

        if (smartFallback != effectiveFallback) {
            onLog(
                LogLevel.INFO,
                "Ping Auto-Fallback aligned to Build Studio toggle: ${if (effectiveFallback) "ON" else "OFF"}"
            )
        }

        var outcome = GeminiEngine.ping(
            apiKey = apiKey,
            preferredModelId = safeModel,
            autoFallbackEnabled = effectiveFallback,
            maxRetryAttempts = effectiveRetries,
            onLog = onLog
        )

        if (!outcome.success && effectiveFallback && isRetryableFallbackError(outcome.message)) {
            val tried = LinkedHashSet<String>().apply { add(outcome.modelUsed) }
            for (candidate in orderedChain) {
                if (candidate in tried) continue
                tried.add(candidate)
                onLog(LogLevel.WARN, "Ping switching immediately to fallback model: $candidate")
                outcome = GeminiEngine.ping(
                    apiKey = apiKey,
                    preferredModelId = candidate,
                    autoFallbackEnabled = false,
                    maxRetryAttempts = 1,
                    onLog = onLog
                )
                if (outcome.success || !isRetryableFallbackError(outcome.message)) {
                    break
                }
            }
        }

        return GeminiPingResult(
            success = outcome.success,
            modelUsed = outcome.modelUsed,
            message = outcome.message
        )
    }

    suspend fun generateProject(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        prompt: String,
        onModelActive: (String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): GeminiGenerationResult {
        val masterConfig = MinxForgeConfigStore.config.value
        val effectiveFallback = masterConfig.autoFallbackEnabled
        val rawModel = masterConfig.primaryModelId.trim().ifBlank { preferredModelId.trim() }
        val safeModel = resolveSafeModel(rawModel, onLog)
        val orderedChain = buildOrderedChain(safeModel)
        val effectiveRetries = masterConfig.maxRetryAttempts.coerceAtLeast(orderedChain.size)

        val workspaceAppendix = WorkspaceConfigStore.buildPromptAppendix()
        val basePrompt = if (workspaceAppendix.isNotBlank()) {
            "$prompt\n\n$workspaceAppendix"
        } else {
            prompt
        }
        val enrichedPrompt = if (
            basePrompt.contains("All Versions (Universal: 1.21+ & 26.x)", ignoreCase = true) &&
            !basePrompt.contains("api-version: '1.21'", ignoreCase = true)
        ) {
            "$basePrompt\n\nUNIVERSAL COMPATIBILITY REQUIREMENT: Use safe API/reflection checks for cross-version Minecraft 1.21+ & 26.x compatibility and set api-version: '1.21' in plugin.yml when generating plugins."
        } else {
            basePrompt
        }

        if (smartFallback != effectiveFallback) {
            onLog(
                LogLevel.INFO,
                "Auto-Fallback synced with AI Model card toggle: ${if (effectiveFallback) "ON" else "OFF"}"
            )
        }

        onLog(
            LogLevel.INFO,
            "GeminiClient ready | Primary: $safeModel | Auto-Fallback: ${if (effectiveFallback) "ON" else "OFF"} | Auto-Fix: ${if (masterConfig.autoFixOnBuildError) "ON" else "OFF"} | Timeouts: ${CONNECT_TIMEOUT_SECONDS}s/${READ_TIMEOUT_SECONDS}s/${WRITE_TIMEOUT_SECONDS}s"
        )
        onLog(
            LogLevel.INFO,
            "Fallback chain: ${orderedChain.joinToString(" -> ")}"
        )

        onModelActive(safeModel)

        var outcome = GeminiEngine.generateProject(
            apiKey = apiKey,
            preferredModelId = safeModel,
            autoFallbackEnabled = effectiveFallback,
            prompt = enrichedPrompt,
            maxRetryAttempts = effectiveRetries,
            onModelActive = onModelActive,
            onLog = onLog
        )

        val attemptedModels = LinkedHashSet<String>().apply {
            addAll(outcome.attemptedModels)
            if (outcome.modelUsed.isNotBlank()) add(outcome.modelUsed)
        }

        if (!outcome.success && effectiveFallback && isRetryableFallbackError(outcome.errorMessage)) {
            for (candidate in orderedChain) {
                if (candidate in attemptedModels) continue
                attemptedModels.add(candidate)
                onLog(
                    LogLevel.WARN,
                    "Auto-fallback triggered (${outcome.errorMessage ?: "retryable error"}) -> switching to $candidate"
                )
                onModelActive(candidate)
                outcome = GeminiEngine.generateProject(
                    apiKey = apiKey,
                    preferredModelId = candidate,
                    autoFallbackEnabled = false,
                    prompt = enrichedPrompt,
                    maxRetryAttempts = 1,
                    onModelActive = onModelActive,
                    onLog = onLog
                )
                if (outcome.success || !isRetryableFallbackError(outcome.errorMessage)) {
                    break
                }
            }
        }

        return GeminiGenerationResult(
            success = outcome.success,
            modelUsed = outcome.modelUsed,
            rawText = outcome.rawText,
            files = outcome.files,
            errorMessage = outcome.errorMessage,
            attemptedModels = attemptedModels.toList()
        )
    }
}

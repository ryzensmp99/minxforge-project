package com.minx.minxforgeproject.network

import com.minx.minxforgeproject.engine.GeminiEngine
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel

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

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        onLog: (LogLevel, String) -> Unit
    ): GeminiPingResult {
        val effectiveRetries = MinxForgeConfigStore.config.value.maxRetryAttempts
        val effectiveFallback = smartFallback && MinxForgeConfigStore.config.value.autoFallbackEnabled
        val outcome = GeminiEngine.ping(
            apiKey = apiKey,
            preferredModelId = MinxForgeConfigStore.sanitizeModelId(preferredModelId),
            autoFallbackEnabled = effectiveFallback,
            maxRetryAttempts = effectiveRetries,
            onLog = onLog
        )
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
        val effectiveRetries = MinxForgeConfigStore.config.value.maxRetryAttempts
        val effectiveFallback = smartFallback && MinxForgeConfigStore.config.value.autoFallbackEnabled
        val outcome = GeminiEngine.generateProject(
            apiKey = apiKey,
            preferredModelId = MinxForgeConfigStore.sanitizeModelId(preferredModelId),
            autoFallbackEnabled = effectiveFallback,
            prompt = prompt,
            maxRetryAttempts = effectiveRetries,
            onModelActive = onModelActive,
            onLog = onLog
        )
        return GeminiGenerationResult(
            success = outcome.success,
            modelUsed = outcome.modelUsed,
            rawText = outcome.rawText,
            files = outcome.files,
            errorMessage = outcome.errorMessage,
            attemptedModels = outcome.attemptedModels
        )
    }
}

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

    val EXACT_FALLBACK_ORDER: List<String> = listOf(
        "gemini-4-hydrogen",
        "gemini-4-neon",
        "gemini-4-helium",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview"
    )

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        onLog: (LogLevel, String) -> Unit
    ): GeminiPingResult {
        val safeModel = GeminiEngine.sanitizePreferredModel(preferredModelId)
        val outcome = GeminiEngine.ping(
            apiKey = apiKey,
            preferredModelId = safeModel,
            autoFallbackEnabled = smartFallback,
            maxRetryAttempts = if (smartFallback) EXACT_FALLBACK_ORDER.size else 1,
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
        prompt: String,
        preferredModelId: String = MinxForgeConfigStore.DEFAULT_MODEL_ID,
        autoFallbackEnabled: Boolean = true,
        maxRetryAttempts: Int = MinxForgeConfigStore.DEFAULT_MAX_RETRIES,
        existingFilesForUpdate: List<GeneratedFile> = emptyList(),
        onLog: (LogLevel, String) -> Unit = { _, _ -> }
    ): GeminiGenerationResult {
        val safeModel = GeminiEngine.sanitizePreferredModel(preferredModelId)
        val outcome = GeminiEngine.generate(
            apiKey = apiKey,
            prompt = prompt,
            preferredModelId = safeModel,
            autoFallbackEnabled = autoFallbackEnabled,
            maxRetryAttempts = maxRetryAttempts.coerceAtLeast(1),
            existingFilesForUpdate = existingFilesForUpdate,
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

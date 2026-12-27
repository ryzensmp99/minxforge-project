package com.minx.minxforgeproject.network

import com.minx.minxforgeproject.engine.GeminiEngine
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.GeneratedFile
import com.minx.minxforgeproject.model.LogLevel
import com.minx.minxforgeproject.model.WorkspaceConfigStore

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

    suspend fun testConnection(
        apiKey: String,
        preferredModelId: String,
        smartFallback: Boolean,
        onLog: (LogLevel, String) -> Unit
    ): GeminiPingResult {
        val effectiveRetries = MinxForgeConfigStore.config.value.maxRetryAttempts
        val effectiveFallback = smartFallback && MinxForgeConfigStore.config.value.autoFallbackEnabled
        val safeModel = GeminiEngine.sanitizePreferredModel(preferredModelId)
        val outcome = GeminiEngine.ping(
            apiKey = apiKey,
            preferredModelId = safeModel,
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
        val masterConfig = MinxForgeConfigStore.config.value
        val effectiveRetries = masterConfig.maxRetryAttempts.coerceAtLeast(GeminiEngine.FALLBACK_ORDER.size)
        val effectiveFallback = smartFallback && masterConfig.autoFallbackEnabled
        val safeModel = GeminiEngine.sanitizePreferredModel(preferredModelId.ifBlank { masterConfig.primaryModelId })

        val workspaceAppendix = WorkspaceConfigStore.buildPromptAppendix()
        val enrichedPrompt = if (workspaceAppendix.isNotBlank()) {
            "$prompt\n\n$workspaceAppendix"
        } else {
            prompt
        }

        onLog(
            LogLevel.INFO,
            "GeminiClient ready | Primary: $safeModel | Auto-Fallback: ${if (effectiveFallback) "ON" else "OFF"} | Auto-Fix: ${if (masterConfig.autoFixOnBuildError) "ON" else "OFF"} | Timeouts: ${CONNECT_TIMEOUT_SECONDS}s/${READ_TIMEOUT_SECONDS}s/${WRITE_TIMEOUT_SECONDS}s"
        )

        val outcome = GeminiEngine.generateProject(
            apiKey = apiKey,
            preferredModelId = safeModel,
            autoFallbackEnabled = effectiveFallback,
            prompt = enrichedPrompt,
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

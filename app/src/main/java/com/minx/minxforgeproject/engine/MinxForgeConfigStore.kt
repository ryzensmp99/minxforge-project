package com.minx.minxforgeproject.engine

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class FallbackModelSpec(
    val id: String,
    val displayName: String,
    val priority: Int,
    val tag: String,
    val description: String
)

data class NebulaColorPreset(
    val id: String,
    val name: String,
    val leftColorHex: Long,
    val rightColorHex: Long
)

data class NebulaColorSwatch(
    val name: String,
    val colorHex: Long
)

data class MinxForgeConfig(
    val primaryModelId: String = MinxForgeConfigStore.DEFAULT_MODEL_ID,
    val autoFallbackEnabled: Boolean = true,
    val maxRetryAttempts: Int = MinxForgeConfigStore.DEFAULT_MAX_RETRIES,
    val autoFixOnBuildError: Boolean = true,
    val nebulaGradientEnabled: Boolean = true,
    val nebulaPresetId: String = "nebula_cyber",
    val nebulaLeftColorHex: Long = 0xFF00E5FFL,
    val nebulaRightColorHex: Long = 0xFF7C4DFFL
)

object MinxForgeConfigStore {

    private const val TAG = "MinxForgeConfigStore"
    private const val PREFS_NAME = "minxforge_master_config"

    private const val KEY_PRIMARY_MODEL = "primary_model_id"
    private const val KEY_AUTO_FALLBACK = "auto_fallback_enabled"
    private const val KEY_MAX_RETRIES = "max_retry_attempts"
    private const val KEY_AUTO_FIX = "auto_fix_on_build_error"
    private const val KEY_NEBULA_ENABLED = "nebula_gradient_enabled"
    private const val KEY_NEBULA_PRESET = "nebula_preset_id"
    private const val KEY_NEBULA_LEFT = "nebula_left_color"
    private const val KEY_NEBULA_RIGHT = "nebula_right_color"

    const val DEFAULT_MODEL_ID = "gemini-4-hydrogen"
    const val DEFAULT_MAX_RETRIES = 6

    val RETRY_ATTEMPT_OPTIONS: List<Int> = listOf(4, 6, 8)

    private val BLOCKED_MODELS: Set<String> = setOf(
        "gemini-4-carbon",
        "gemini-4-argon"
    )

    val FALLBACK_MODELS: List<FallbackModelSpec> = listOf(
        FallbackModelSpec(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            priority = 1,
            tag = "PRIMARY",
            description = "High-throughput synthesis optimized for full multi-file builds."
        ),
        FallbackModelSpec(
            id = "gemini-4-neon",
            displayName = "Gemini 4 Neon",
            priority = 2,
            tag = "FALLBACK 2",
            description = "High-precision neon tier for reliable architecture generation."
        ),
        FallbackModelSpec(
            id = "gemini-4-helium",
            displayName = "Gemini 4 Helium",
            priority = 3,
            tag = "FALLBACK 3",
            description = "Flagship reasoning model for complex logic and edge cases."
        ),
        FallbackModelSpec(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            priority = 4,
            tag = "FAST",
            description = "Ultra-low latency fallback for rapid code generation."
        ),
        FallbackModelSpec(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash Lite",
            priority = 5,
            tag = "LITE",
            description = "Resilient lightweight fallback during heavy API load."
        ),
        FallbackModelSpec(
            id = "gemini-3.1-pro-preview",
            displayName = "Gemini 3.1 Pro Preview",
            priority = 6,
            tag = "PRO",
            description = "Deep architecture preview model as final safety net."
        )
    )

    val FALLBACK_ORDER_IDS: List<String> = FALLBACK_MODELS.map { it.id }

    val NEBULA_PRESETS: List<NebulaColorPreset> = listOf(
        NebulaColorPreset(
            id = "nebula_cyber",
            name = "Nebula Cyber",
            leftColorHex = 0xFF00E5FFL,
            rightColorHex = 0xFF7C4DFFL
        ),
        NebulaColorPreset(
            id = "green_red_split",
            name = "Green-Red Split",
            leftColorHex = 0xFF00E676L,
            rightColorHex = 0xFFFF1744L
        ),
        NebulaColorPreset(
            id = "emerald_dark",
            name = "Emerald Dark",
            leftColorHex = 0xFF10B981L,
            rightColorHex = 0xFF047857L
        ),
        NebulaColorPreset(
            id = "neon_cyan_purple",
            name = "Neon Cyan-Purple",
            leftColorHex = 0xFF22D3EEL,
            rightColorHex = 0xFFD946EFL
        ),
        NebulaColorPreset(
            id = "sunset_blaze",
            name = "Sunset Blaze",
            leftColorHex = 0xFFFF6D00L,
            rightColorHex = 0xFFFF1744L
        ),
        NebulaColorPreset(
            id = "solar_gold_blue",
            name = "Gold-Blue Pulse",
            leftColorHex = 0xFFFFD600L,
            rightColorHex = 0xFF2979FFL
        )
    )

    val LEFT_COLOR_SWATCHES: List<NebulaColorSwatch> = listOf(
        NebulaColorSwatch("Green", 0xFF00E676L),
        NebulaColorSwatch("Cyan", 0xFF00E5FFL),
        NebulaColorSwatch("Red", 0xFFFF1744L),
        NebulaColorSwatch("Purple", 0xFF7C4DFFL),
        NebulaColorSwatch("Gold", 0xFFFFD600L),
        NebulaColorSwatch("Blue", 0xFF2979FFL),
        NebulaColorSwatch("Orange", 0xFFFF6D00L),
        NebulaColorSwatch("Emerald", 0xFF10B981L)
    )

    val RIGHT_COLOR_SWATCHES: List<NebulaColorSwatch> = listOf(
        NebulaColorSwatch("Red", 0xFFFF1744L),
        NebulaColorSwatch("Pink", 0xFFFF4081L),
        NebulaColorSwatch("Green", 0xFF00E676L),
        NebulaColorSwatch("Blue", 0xFF2979FFL),
        NebulaColorSwatch("Purple", 0xFFD946EFL),
        NebulaColorSwatch("Cyan", 0xFF00E5FFL),
        NebulaColorSwatch("Orange", 0xFFFF6D00L),
        NebulaColorSwatch("Gold", 0xFFFFAB00L)
    )

    @Volatile
    private var loaded = false

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _config = MutableStateFlow(MinxForgeConfig())
    val config: StateFlow<MinxForgeConfig> = _config.asStateFlow()

    private val _activeModelId = MutableStateFlow(DEFAULT_MODEL_ID)
    val activeModelId: StateFlow<String> = _activeModelId.asStateFlow()

    fun sanitizeModelId(modelId: String?): String {
        val trimmed = modelId?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed in BLOCKED_MODELS) return DEFAULT_MODEL_ID
        return if (trimmed in FALLBACK_ORDER_IDS) trimmed else DEFAULT_MODEL_ID
    }

    fun findModelSpec(modelId: String): FallbackModelSpec {
        val clean = sanitizeModelId(modelId)
        return FALLBACK_MODELS.firstOrNull { it.id == clean } ?: FALLBACK_MODELS.first()
    }

    fun orderedModelIds(preferredModelId: String, autoFallbackEnabled: Boolean): List<String> {
        val preferred = sanitizeModelId(preferredModelId)
        return if (autoFallbackEnabled) {
            listOf(preferred) + FALLBACK_ORDER_IDS.filterNot { it == preferred }
        } else {
            listOf(preferred)
        }
    }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                val modelId = sanitizeModelId(sp.getString(KEY_PRIMARY_MODEL, DEFAULT_MODEL_ID))
                val retries = sp.getInt(KEY_MAX_RETRIES, DEFAULT_MAX_RETRIES)
                    .let { if (it in RETRY_ATTEMPT_OPTIONS) it else DEFAULT_MAX_RETRIES }
                val restored = MinxForgeConfig(
                    primaryModelId = modelId,
                    autoFallbackEnabled = sp.getBoolean(KEY_AUTO_FALLBACK, true),
                    maxRetryAttempts = retries,
                    autoFixOnBuildError = sp.getBoolean(KEY_AUTO_FIX, true),
                    nebulaGradientEnabled = sp.getBoolean(KEY_NEBULA_ENABLED, true),
                    nebulaPresetId = sp.getString(KEY_NEBULA_PRESET, "nebula_cyber") ?: "nebula_cyber",
                    nebulaLeftColorHex = sp.getLong(KEY_NEBULA_LEFT, 0xFF00E5FFL),
                    nebulaRightColorHex = sp.getLong(KEY_NEBULA_RIGHT, 0xFF7C4DFFL)
                )
                _config.value = restored
                _activeModelId.value = modelId
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to load master config; using defaults", e)
            } finally {
                loaded = true
            }
        }
    }

    private fun persist(context: Context?, updated: MinxForgeConfig) {
        _config.value = updated
        val sp = prefs ?: context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (sp != null) {
            prefs = sp
            try {
                sp.edit()
                    .putString(KEY_PRIMARY_MODEL, updated.primaryModelId)
                    .putBoolean(KEY_AUTO_FALLBACK, updated.autoFallbackEnabled)
                    .putInt(KEY_MAX_RETRIES, updated.maxRetryAttempts)
                    .putBoolean(KEY_AUTO_FIX, updated.autoFixOnBuildError)
                    .putBoolean(KEY_NEBULA_ENABLED, updated.nebulaGradientEnabled)
                    .putString(KEY_NEBULA_PRESET, updated.nebulaPresetId)
                    .putLong(KEY_NEBULA_LEFT, updated.nebulaLeftColorHex)
                    .putLong(KEY_NEBULA_RIGHT, updated.nebulaRightColorHex)
                    .apply()
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to persist master config", e)
            }
        }
    }

    fun setPrimaryModel(context: Context, modelId: String) {
        ensureLoaded(context)
        val clean = sanitizeModelId(modelId)
        _activeModelId.value = clean
        persist(context, _config.value.copy(primaryModelId = clean))
    }

    fun setActiveModel(modelId: String) {
        val clean = sanitizeModelId(modelId)
        _activeModelId.value = clean
    }

    fun setAutoFallbackEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        persist(context, _config.value.copy(autoFallbackEnabled = enabled))
    }

    fun setMaxRetryAttempts(context: Context, attempts: Int) {
        ensureLoaded(context)
        val safe = attempts.coerceIn(1, 12)
        persist(context, _config.value.copy(maxRetryAttempts = safe))
    }

    fun setAutoFixOnBuildError(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        persist(context, _config.value.copy(autoFixOnBuildError = enabled))
    }

    fun setNebulaGradientEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        persist(context, _config.value.copy(nebulaGradientEnabled = enabled))
    }

    fun applyNebulaPreset(context: Context, preset: NebulaColorPreset) {
        ensureLoaded(context)
        persist(
            context,
            _config.value.copy(
                nebulaGradientEnabled = true,
                nebulaPresetId = preset.id,
                nebulaLeftColorHex = preset.leftColorHex,
                nebulaRightColorHex = preset.rightColorHex
            )
        )
    }

    fun setNebulaLeftColor(context: Context, colorHex: Long) {
        ensureLoaded(context)
        val opaque = colorHex or 0xFF000000L
        persist(
            context,
            _config.value.copy(
                nebulaGradientEnabled = true,
                nebulaPresetId = "custom",
                nebulaLeftColorHex = opaque
            )
        )
    }

    fun setNebulaRightColor(context: Context, colorHex: Long) {
        ensureLoaded(context)
        val opaque = colorHex or 0xFF000000L
        persist(
            context,
            _config.value.copy(
                nebulaGradientEnabled = true,
                nebulaPresetId = "custom",
                nebulaRightColorHex = opaque
            )
        )
    }

    fun resetToDefaults(context: Context): MinxForgeConfig {
        val defaults = MinxForgeConfig()
        _activeModelId.value = defaults.primaryModelId
        persist(context, defaults)
        return defaults
    }

    fun nebulaLeftColor(cfg: MinxForgeConfig = _config.value): Color = Color(cfg.nebulaLeftColorHex)

    fun nebulaRightColor(cfg: MinxForgeConfig = _config.value): Color = Color(cfg.nebulaRightColorHex)

    fun nebulaGradientBrush(cfg: MinxForgeConfig = _config.value): Brush {
        return Brush.horizontalGradient(
            colors = listOf(Color(cfg.nebulaLeftColorHex), Color(cfg.nebulaRightColorHex))
        )
    }

    fun parseHexColor(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").uppercase(Locale.US)
        return try {
            when (cleaned.length) {
                6 -> 0xFF000000L or cleaned.toLong(16)
                8 -> cleaned.toLong(16)
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun formatHexColor(colorHex: Long): String {
        return "#" + String.format(Locale.US, "%06X", colorHex and 0x00FFFFFFL)
    }
}

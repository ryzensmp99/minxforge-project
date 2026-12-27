package com.minx.minxforgeproject.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.ThemeCatalog

class StudioPreferences(context: Context) {

    private val prefs: SharedPreferences? = try {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    } catch (e: Throwable) {
        Log.e(TAG, "Failed to open SharedPreferences", e)
        null
    }

    fun loadSettings(): StudioSettings {
        return try {
            val p = prefs ?: return StudioSettings()
            val presetId = p.getString(KEY_THEME_PRESET, "cyber_liquid") ?: "cyber_liquid"
            val preset = ThemeCatalog.presets.find { it.id == presetId } ?: ThemeCatalog.presets.first()
            val savedModel = p.getString(KEY_DEFAULT_MODEL, GeminiModelCatalog.DEFAULT_MODEL_ID)
                ?: GeminiModelCatalog.DEFAULT_MODEL_ID
            val validModel = if (GeminiModelCatalog.priorityList.any { it.id == savedModel }) {
                savedModel
            } else {
                GeminiModelCatalog.DEFAULT_MODEL_ID
            }

            StudioSettings(
                geminiApiKey = p.getString(KEY_GEMINI_API_KEY, "") ?: "",
                githubPat = p.getString(KEY_GITHUB_PAT, "") ?: "",
                githubUsername = p.getString(KEY_GITHUB_USERNAME, "") ?: "",
                smartFallbackEnabled = p.getBoolean(KEY_SMART_FALLBACK, true),
                defaultModelId = validModel,
                themePresetId = preset.id,
                accentColorHex = p.getLong(KEY_ACCENT_COLOR, preset.accentColor),
                liquidButtonColorHex = p.getLong(KEY_BUTTON_COLOR, preset.liquidButtonColor),
                glowIntensity = p.getFloat(KEY_GLOW_INTENSITY, 0.85f).coerceIn(0.2f, 1.0f)
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load settings, returning defaults", e)
            StudioSettings()
        }
    }

    fun saveSettings(settings: StudioSettings): Boolean {
        return try {
            val p = prefs ?: return false
            p.edit()
                .putString(KEY_GEMINI_API_KEY, settings.geminiApiKey.trim())
                .putString(KEY_GITHUB_PAT, settings.githubPat.trim())
                .putString(KEY_GITHUB_USERNAME, settings.githubUsername.trim())
                .putBoolean(KEY_SMART_FALLBACK, settings.smartFallbackEnabled)
                .putString(KEY_DEFAULT_MODEL, settings.defaultModelId)
                .putString(KEY_THEME_PRESET, settings.themePresetId)
                .putLong(KEY_ACCENT_COLOR, settings.accentColorHex)
                .putLong(KEY_BUTTON_COLOR, settings.liquidButtonColorHex)
                .putFloat(KEY_GLOW_INTENSITY, settings.glowIntensity.coerceIn(0.2f, 1.0f))
                .apply()
            true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to save settings", e)
            false
        }
    }

    fun resetSettings(): StudioSettings {
        val defaults = StudioSettings()
        try {
            prefs?.edit()?.clear()?.apply()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to reset settings", e)
        }
        saveSettings(defaults)
        return defaults
    }

    companion object {
        private const val TAG = "StudioPreferences"
        private const val PREFS_NAME = "minx_studio_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GITHUB_PAT = "github_pat"
        private const val KEY_GITHUB_USERNAME = "github_username"
        private const val KEY_SMART_FALLBACK = "smart_fallback_enabled"
        private const val KEY_DEFAULT_MODEL = "default_model_id"
        private const val KEY_THEME_PRESET = "theme_preset_id"
        private const val KEY_ACCENT_COLOR = "accent_color_hex"
        private const val KEY_BUTTON_COLOR = "liquid_button_color_hex"
        private const val KEY_GLOW_INTENSITY = "glow_intensity"
    }
}

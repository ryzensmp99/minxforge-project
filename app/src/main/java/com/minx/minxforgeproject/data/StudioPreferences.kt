package com.minx.minxforgeproject.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.minx.minxforgeproject.model.GeminiModelCatalog
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.ui.theme.StudioThemeCatalog
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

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
            val presetId = p.getString(KEY_THEME_PRESET, StudioThemeCatalog.DEFAULT_PRESET_ID)
                ?: StudioThemeCatalog.DEFAULT_PRESET_ID
            val preset = StudioThemeCatalog.findPreset(presetId)
            val savedModel = p.getString(KEY_DEFAULT_MODEL, GeminiModelCatalog.DEFAULT_MODEL_ID)
                ?: GeminiModelCatalog.DEFAULT_MODEL_ID
            val validModel = if (GeminiModelCatalog.priorityList.any { it.id == savedModel }) {
                savedModel
            } else {
                GeminiModelCatalog.DEFAULT_MODEL_ID
            }

            val storedGeminiKey = p.getString(KEY_GEMINI_API_KEY, "") ?: ""
            val storedGithubPat = p.getString(KEY_GITHUB_PAT, "") ?: ""

            StudioSettings(
                geminiApiKey = decryptSecret(storedGeminiKey),
                githubPat = decryptSecret(storedGithubPat),
                githubUsername = p.getString(KEY_GITHUB_USERNAME, "") ?: "",
                smartFallbackEnabled = p.getBoolean(KEY_SMART_FALLBACK, true),
                defaultModelId = validModel,
                themePresetId = preset.id,
                accentColorHex = p.getLong(KEY_ACCENT_COLOR, preset.accentColor),
                liquidButtonColorHex = p.getLong(KEY_BUTTON_COLOR, preset.liquidButtonColor),
                glowIntensity = p.getFloat(KEY_GLOW_INTENSITY, StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
                    .coerceIn(0.2f, 1.0f)
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load settings, returning defaults", e)
            StudioSettings()
        }
    }

    fun saveSettings(settings: StudioSettings): Boolean {
        return try {
            val p = prefs ?: return false
            val cleanGeminiKey = settings.geminiApiKey.trim()
            val cleanGithubPat = settings.githubPat.trim()
            p.edit()
                .putString(KEY_GEMINI_API_KEY, encryptSecret(cleanGeminiKey))
                .putString(KEY_GITHUB_PAT, encryptSecret(cleanGithubPat))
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
        val defaultPreset = StudioThemeCatalog.defaultPreset()
        val defaults = StudioSettings(
            themePresetId = defaultPreset.id,
            accentColorHex = defaultPreset.accentColor,
            liquidButtonColorHex = defaultPreset.liquidButtonColor,
            glowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
        )
        try {
            prefs?.edit()?.clear()?.apply()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to reset settings", e)
        }
        saveSettings(defaults)
        return defaults
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (e: Throwable) {
            Log.w(TAG, "AndroidKeyStore unavailable, falling back to private storage", e)
            null
        }
    }

    private fun encryptSecret(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val secretKey = getOrCreateSecretKey() ?: return plainText
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$dataB64"
        } catch (e: Throwable) {
            Log.w(TAG, "Encryption failed, storing in app-private prefs", e)
            plainText
        }
    }

    private fun decryptSecret(stored: String): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(ENC_PREFIX)) return stored
        return try {
            val payload = stored.removePrefix(ENC_PREFIX)
            val parts = payload.split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey() ?: return ""
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (e: Throwable) {
            Log.w(TAG, "Decryption failed for stored secret", e)
            ""
        }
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

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "minx_studio_creds_aes_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val ENC_PREFIX = "enc_v1:"

        fun isKeystoreEncryptionAvailable(): Boolean {
            return try {
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                ks != null
            } catch (_: Throwable) {
                false
            }
        }
    }
}

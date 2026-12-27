package com.minx.minxforgeproject.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

data class StudioThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val bgTop: Long,
    val bgMid: Long,
    val bgBottom: Long,
    val accentColor: Long,
    val liquidButtonColor: Long,
    val glowSecondary: Long,
    val surfaceAlpha: Float = 0.62f
)

data class ColorDotOption(
    val id: String,
    val name: String,
    val hex: Long
)

enum class LogoAnimationStyle(
    val id: String,
    val label: String,
    val description: String
) {
    PULSE("pulse", "Pulse", "Breathing neon scale halo"),
    SPIN_GLOW("spin_glow", "Spin Glow", "Rotating orbital gradient ring"),
    LIQUID_WAVE("liquid_wave", "Liquid Wave", "Expanding fluid ripple waves"),
    NONE("none", "None", "Instant static logo display");

    companion object {
        fun fromIdOrLabel(value: String?): LogoAnimationStyle {
            if (value.isNullOrBlank()) return PULSE
            return entries.firstOrNull {
                it.id.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: PULSE
        }
    }
}

enum class UiTransitionSpeed(
    val id: String,
    val label: String,
    val durationMillis: Int,
    val description: String
) {
    SMOOTH("smooth", "Smooth", 420, "Fluid glass motion"),
    SNAPPY("snappy", "Snappy", 180, "Fast crisp transitions"),
    OFF("off", "Off", 0, "Instant updates");

    companion object {
        fun fromIdOrLabel(value: String?): UiTransitionSpeed {
            if (value.isNullOrBlank()) return SMOOTH
            return entries.firstOrNull {
                it.id.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true) ||
                    it.name.equals(value, ignoreCase = true)
            } ?: SMOOTH
        }
    }
}

data class StudioAnimationSettings(
    val animatedLiquidOrbs: Boolean = true,
    val logoAnimationStyle: LogoAnimationStyle = LogoAnimationStyle.PULSE,
    val uiTransitionSpeed: UiTransitionSpeed = UiTransitionSpeed.SMOOTH
)

val LocalStudioAnimationSettings = staticCompositionLocalOf {
    StudioAnimationSettings()
}

object StudioThemeCatalog {
    const val DEFAULT_PRESET_ID = "obsidian_cyan"
    const val DEFAULT_ACCENT_HEX = 0xFF00E5FFL
    const val DEFAULT_BUTTON_HEX = 0xFF0891B2L
    const val DEFAULT_GLOW_INTENSITY = 0.85f

    val presets: List<StudioThemePreset> = listOf(
        StudioThemePreset(
            id = "obsidian_cyan",
            name = "Obsidian Cyan",
            subtitle = "Deep obsidian & electric cyan",
            bgTop = 0xFF050914L,
            bgMid = 0xFF0B142AL,
            bgBottom = 0xFF070C1BL,
            accentColor = 0xFF00E5FFL,
            liquidButtonColor = 0xFF0891B2L,
            glowSecondary = 0xFF00B8D4L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "nebula_violet",
            name = "Nebula Violet",
            subtitle = "Cosmic plum & neon violet",
            bgTop = 0xFF0B0618L,
            bgMid = 0xFF170D32L,
            bgBottom = 0xFF0E0820L,
            accentColor = 0xFFA855F7L,
            liquidButtonColor = 0xFF7C3AEDL,
            glowSecondary = 0xFFE879F9L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "matrix_emerald",
            name = "Matrix Emerald",
            subtitle = "Terminal dark & vivid emerald",
            bgTop = 0xFF04100BL,
            bgMid = 0xFF092218L,
            bgBottom = 0xFF061610L,
            accentColor = 0xFF10B981L,
            liquidButtonColor = 0xFF059669L,
            glowSecondary = 0xFF34D399L,
            surfaceAlpha = 0.62f
        ),
        StudioThemePreset(
            id = "synthwave_rose",
            name = "Synthwave Rose",
            subtitle = "Midnight berry & neon rose",
            bgTop = 0xFF140511L,
            bgMid = 0xFF280B22L,
            bgBottom = 0xFF190717L,
            accentColor = 0xFFF43F5EL,
            liquidButtonColor = 0xFFE11D48L,
            glowSecondary = 0xFFFB7185L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "solar_amber",
            name = "Solar Amber",
            subtitle = "Warm carbon & molten amber",
            bgTop = 0xFF120A04L,
            bgMid = 0xFF261608L,
            bgBottom = 0xFF160D05L,
            accentColor = 0xFFF59E0BL,
            liquidButtonColor = 0xFFD97706L,
            glowSecondary = 0xFFFBBF24L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "arctic_frost",
            name = "Arctic Frost",
            subtitle = "Deep polar slate & ice blue",
            bgTop = 0xFF040D16L,
            bgMid = 0xFF0A1D2EL,
            bgBottom = 0xFF061320L,
            accentColor = 0xFF38BDF8L,
            liquidButtonColor = 0xFF0284C7L,
            glowSecondary = 0xFF7DD3FCL,
            surfaceAlpha = 0.64f
        )
    )

    val accentOptions: List<ColorDotOption> = listOf(
        ColorDotOption("cyan", "Cyan", 0xFF00E5FFL),
        ColorDotOption("violet", "Violet", 0xFFA855F7L),
        ColorDotOption("emerald", "Emerald", 0xFF10B981L),
        ColorDotOption("rose", "Rose", 0xFFF43F5EL),
        ColorDotOption("amber", "Amber", 0xFFF59E0BL),
        ColorDotOption("frost", "Frost", 0xFF38BDF8L),
        ColorDotOption("indigo", "Indigo", 0xFF6366F1L),
        ColorDotOption("fuchsia", "Fuchsia", 0xFFE879F9L)
    )

    val liquidButtonOptions: List<ColorDotOption> = listOf(
        ColorDotOption("cyan_btn", "Cyan", 0xFF0891B2L),
        ColorDotOption("violet_btn", "Violet", 0xFF7C3AEDL),
        ColorDotOption("emerald_btn", "Emerald", 0xFF059669L),
        ColorDotOption("rose_btn", "Rose", 0xFFE11D48L),
        ColorDotOption("amber_btn", "Amber", 0xFFD97706L),
        ColorDotOption("frost_btn", "Frost", 0xFF0284C7L),
        ColorDotOption("indigo_btn", "Indigo", 0xFF4F46E5L),
        ColorDotOption("teal_btn", "Teal", 0xFF0D9488L)
    )

    fun defaultPreset(): StudioThemePreset = presets.first()

    fun findPreset(id: String?): StudioThemePreset {
        if (id.isNullOrBlank()) return defaultPreset()
        return presets.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: defaultPreset()
    }
}

object StudioThemeState {
    private const val TAG = "StudioThemeState"
    private const val PREFS_NAME = "minx_studio_theme_prefs"
    private const val KEY_ANIMATED_ORBS = "animated_liquid_orbs"
    private const val KEY_LOGO_STYLE = "logo_animation_style"
    private const val KEY_TRANSITION_SPEED = "ui_transition_speed"
    private const val KEY_GLOW_INTENSITY = "glow_intensity"

    @Volatile
    private var loaded = false

    @Volatile
    private var prefs: SharedPreferences? = null

    var animationSettings by mutableStateOf(StudioAnimationSettings())
        private set

    var glowIntensity by mutableFloatStateOf(StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
        private set

    var splashReplayTrigger by mutableIntStateOf(0)
        private set

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                val orbs = sp.getBoolean(KEY_ANIMATED_ORBS, true)
                val logoStyle = LogoAnimationStyle.fromIdOrLabel(sp.getString(KEY_LOGO_STYLE, LogoAnimationStyle.PULSE.id))
                val speed = UiTransitionSpeed.fromIdOrLabel(sp.getString(KEY_TRANSITION_SPEED, UiTransitionSpeed.SMOOTH.id))
                animationSettings = StudioAnimationSettings(
                    animatedLiquidOrbs = orbs,
                    logoAnimationStyle = logoStyle,
                    uiTransitionSpeed = speed
                )
                glowIntensity = sp.getFloat(KEY_GLOW_INTENSITY, StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
                    .coerceIn(0.2f, 1.0f)
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to load theme animation preferences", e)
            } finally {
                loaded = true
            }
        }
    }

    fun syncGlowIntensityMemoryOnly(value: Float) {
        val clamped = value.coerceIn(0.2f, 1.0f)
        glowIntensity = clamped
    }

    fun setGlowIntensity(context: Context, value: Float) {
        ensureLoaded(context)
        val clamped = value.coerceIn(0.2f, 1.0f)
        glowIntensity = clamped
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().putFloat(KEY_GLOW_INTENSITY, clamped).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist glow intensity", e)
        }
    }

    fun setAnimatedLiquidOrbs(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(animatedLiquidOrbs = enabled)
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().putBoolean(KEY_ANIMATED_ORBS, enabled).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist orb animation toggle", e)
        }
    }

    fun setLogoAnimationStyle(context: Context, style: LogoAnimationStyle) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(logoAnimationStyle = style)
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().putString(KEY_LOGO_STYLE, style.id).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist logo animation style", e)
        }
    }

    fun setUiTransitionSpeed(context: Context, speed: UiTransitionSpeed) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(uiTransitionSpeed = speed)
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().putString(KEY_TRANSITION_SPEED, speed.id).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist UI transition speed", e)
        }
    }

    fun requestSplashReplay() {
        splashReplayTrigger += 1
    }

    fun resetToDefaults(context: Context) {
        ensureLoaded(context)
        animationSettings = StudioAnimationSettings()
        glowIntensity = StudioThemeCatalog.DEFAULT_GLOW_INTENSITY
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit()
                .putBoolean(KEY_ANIMATED_ORBS, true)
                .putString(KEY_LOGO_STYLE, LogoAnimationStyle.PULSE.id)
                .putString(KEY_TRANSITION_SPEED, UiTransitionSpeed.SMOOTH.id)
                .putFloat(KEY_GLOW_INTENSITY, StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
                .apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to reset theme preferences", e)
        }
    }
}

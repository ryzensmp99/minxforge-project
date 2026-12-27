package com.minx.minxforgeproject.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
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
    const val DEFAULT_BUTTON_HEX = 0xFF6366F1L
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
            liquidButtonColor = 0xFF6366F1L,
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
            liquidButtonColor = 0xFF9333EAL,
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
            liquidButtonColor = 0xFF14B8A6L,
            glowSecondary = 0xFF84CC16L,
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
            liquidButtonColor = 0xFFEC4899L,
            glowSecondary = 0xFFA855F7L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "solar_amber",
            name = "Solar Amber",
            subtitle = "Carbon gold & blazing amber",
            bgTop = 0xFF120B03L,
            bgMid = 0xFF241607L,
            bgBottom = 0xFF170E04L,
            accentColor = 0xFFF59E0BL,
            liquidButtonColor = 0xFFEA580CL,
            glowSecondary = 0xFFFACC15L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "arctic_frost",
            name = "Arctic Frost",
            subtitle = "Glacier slate & ice blue",
            bgTop = 0xFF060E18L,
            bgMid = 0xFF0E1F33L,
            bgBottom = 0xFF091524L,
            accentColor = 0xFF38BDF8L,
            liquidButtonColor = 0xFF0284C7L,
            glowSecondary = 0xFF7DD3FCL,
            surfaceAlpha = 0.60f
        )
    )

    val accentDots: List<ColorDotOption> = listOf(
        ColorDotOption("cyan", "Cyan", 0xFF00E5FFL),
        ColorDotOption("violet", "Violet", 0xFFA855F7L),
        ColorDotOption("emerald", "Emerald", 0xFF10B981L),
        ColorDotOption("rose", "Rose", 0xFFF43F5EL),
        ColorDotOption("amber", "Amber", 0xFFF59E0BL),
        ColorDotOption("ice", "Ice", 0xFF38BDF8L)
    )

    val buttonColorDots: List<ColorDotOption> = listOf(
        ColorDotOption("indigo", "Indigo", 0xFF6366F1L),
        ColorDotOption("purple", "Purple", 0xFF9333EAL),
        ColorDotOption("teal", "Teal", 0xFF14B8A6L),
        ColorDotOption("pink", "Pink", 0xFFEC4899L),
        ColorDotOption("orange", "Orange", 0xFFEA580CL),
        ColorDotOption("sky", "Sky", 0xFF0284C7L)
    )

    fun defaultPreset(): StudioThemePreset = presets.first()

    fun findPreset(presetId: String?): StudioThemePreset {
        if (presetId.isNullOrBlank()) return defaultPreset()
        return presets.firstOrNull { it.id.equals(presetId, ignoreCase = true) } ?: defaultPreset()
    }
}

object StudioThemeState {
    private const val TAG = "StudioThemeState"
    private const val PREFS_NAME = "minx_studio_theme_motion_prefs"
    private const val KEY_ORBS_ENABLED = "animated_liquid_orbs"
    private const val KEY_LOGO_STYLE = "logo_animation_style"
    private const val KEY_TRANSITION_SPEED = "ui_transition_speed"

    @Volatile
    private var loaded = false

    @Volatile
    private var prefs: SharedPreferences? = null

    var animationSettings by mutableStateOf(StudioAnimationSettings())
        private set

    var splashReplaySignal by mutableIntStateOf(0)
        private set

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                animationSettings = StudioAnimationSettings(
                    animatedLiquidOrbs = sp.getBoolean(KEY_ORBS_ENABLED, true),
                    logoAnimationStyle = LogoAnimationStyle.fromIdOrLabel(sp.getString(KEY_LOGO_STYLE, LogoAnimationStyle.PULSE.id)),
                    uiTransitionSpeed = UiTransitionSpeed.fromIdOrLabel(sp.getString(KEY_TRANSITION_SPEED, UiTransitionSpeed.SMOOTH.id))
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to load animation settings", e)
                animationSettings = StudioAnimationSettings()
            } finally {
                loaded = true
            }
        }
    }

    fun setAnimatedLiquidOrbs(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(animatedLiquidOrbs = enabled)
        persistAsync(context) {
            putBoolean(KEY_ORBS_ENABLED, enabled)
        }
    }

    fun setLogoAnimationStyle(context: Context, style: LogoAnimationStyle) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(logoAnimationStyle = style)
        persistAsync(context) {
            putString(KEY_LOGO_STYLE, style.id)
        }
    }

    fun setUiTransitionSpeed(context: Context, speed: UiTransitionSpeed) {
        ensureLoaded(context)
        animationSettings = animationSettings.copy(uiTransitionSpeed = speed)
        persistAsync(context) {
            putString(KEY_TRANSITION_SPEED, speed.id)
        }
    }

    fun resetAnimations(context: Context) {
        ensureLoaded(context)
        val defaults = StudioAnimationSettings()
        animationSettings = defaults
        persistAsync(context) {
            putBoolean(KEY_ORBS_ENABLED, defaults.animatedLiquidOrbs)
            putString(KEY_LOGO_STYLE, defaults.logoAnimationStyle.id)
            putString(KEY_TRANSITION_SPEED, defaults.uiTransitionSpeed.id)
        }
    }

    fun requestSplashReplay() {
        splashReplaySignal += 1
    }

    private inline fun persistAsync(context: Context, editBlock: SharedPreferences.Editor.() -> Unit) {
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().apply(editBlock).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist animation preference", e)
        }
    }
}

package com.minx.minxforgeproject.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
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
            subtitle = "Carbon dark & molten amber",
            bgTop = 0xFF120B04L,
            bgMid = 0xFF261708L,
            bgBottom = 0xFF170E05L,
            accentColor = 0xFFF59E0BL,
            liquidButtonColor = 0xFFF97316L,
            glowSecondary = 0xFFEF4444L,
            surfaceAlpha = 0.64f
        ),
        StudioThemePreset(
            id = "arctic_cobalt",
            name = "Arctic Cobalt",
            subtitle = "Glacial slate & cobalt glow",
            bgTop = 0xFF040B16L,
            bgMid = 0xFF0A1B36L,
            bgBottom = 0xFF061124L,
            accentColor = 0xFF3B82F6L,
            liquidButtonColor = 0xFF0EA5E9L,
            glowSecondary = 0xFF06B6D4L,
            surfaceAlpha = 0.64f
        )
    )

    val accentColorDots: List<ColorDotOption> = listOf(
        ColorDotOption("cyan", "Cyan", 0xFF00E5FFL),
        ColorDotOption("violet", "Violet", 0xFFA855F7L),
        ColorDotOption("emerald", "Emerald", 0xFF10B981L),
        ColorDotOption("rose", "Rose", 0xFFF43F5EL),
        ColorDotOption("amber", "Amber", 0xFFF59E0BL),
        ColorDotOption("cobalt", "Cobalt", 0xFF3B82F6L),
        ColorDotOption("lime", "Lime", 0xFF84CC16L),
        ColorDotOption("magenta", "Magenta", 0xFFE879F9L)
    )

    val liquidButtonColorDots: List<ColorDotOption> = listOf(
        ColorDotOption("indigo", "Indigo", 0xFF6366F1L),
        ColorDotOption("aqua", "Aqua", 0xFF06B6D4L),
        ColorDotOption("purple", "Purple", 0xFF9333EAL),
        ColorDotOption("pink", "Pink", 0xFFEC4899L),
        ColorDotOption("teal", "Teal", 0xFF14B8A6L),
        ColorDotOption("orange", "Orange", 0xFFF97316L),
        ColorDotOption("sky", "Sky", 0xFF0EA5E9L),
        ColorDotOption("mint", "Mint", 0xFF34D399L)
    )

    fun defaultPreset(): StudioThemePreset = presets.first()

    fun findPreset(id: String?): StudioThemePreset {
        if (id.isNullOrBlank()) return defaultPreset()
        if (id == "cyber_liquid") return defaultPreset()
        return presets.firstOrNull { it.id == id } ?: defaultPreset()
    }

    fun accentNameFor(hex: Long): String {
        return accentColorDots.firstOrNull { it.hex == hex }?.name ?: "Custom"
    }

    fun buttonColorNameFor(hex: Long): String {
        return liquidButtonColorDots.firstOrNull { it.hex == hex }?.name ?: "Custom"
    }
}

object StudioThemePreferences {
    private const val TAG = "StudioThemePrefs"
    private const val PREFS_NAME = "minx_studio_prefs"
    private const val KEY_ANIMATED_ORBS = "animated_liquid_orbs"
    private const val KEY_LOGO_ANIM_STYLE = "logo_animation_style"
    private const val KEY_UI_TRANSITION_SPEED = "ui_transition_speed"

    private fun prefs(context: Context): SharedPreferences? {
        return try {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to open theme preferences", e)
            null
        }
    }

    fun loadAnimationSettings(context: Context): StudioAnimationSettings {
        return try {
            val p = prefs(context) ?: return StudioAnimationSettings()
            StudioAnimationSettings(
                animatedLiquidOrbs = p.getBoolean(KEY_ANIMATED_ORBS, true),
                logoAnimationStyle = LogoAnimationStyle.fromIdOrLabel(
                    p.getString(KEY_LOGO_ANIM_STYLE, LogoAnimationStyle.PULSE.id)
                ),
                uiTransitionSpeed = UiTransitionSpeed.fromIdOrLabel(
                    p.getString(KEY_UI_TRANSITION_SPEED, UiTransitionSpeed.SMOOTH.id)
                )
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to load animation settings", e)
            StudioAnimationSettings()
        }
    }

    fun saveAnimationSettings(context: Context, settings: StudioAnimationSettings): Boolean {
        return try {
            val p = prefs(context) ?: return false
            p.edit()
                .putBoolean(KEY_ANIMATED_ORBS, settings.animatedLiquidOrbs)
                .putString(KEY_LOGO_ANIM_STYLE, settings.logoAnimationStyle.id)
                .putString(KEY_UI_TRANSITION_SPEED, settings.uiTransitionSpeed.id)
                .apply()
            true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to save animation settings", e)
            false
        }
    }
}

object StudioThemeState {
    private var loadedFromPrefs = false

    var animationSettings by mutableStateOf(StudioAnimationSettings())
        private set

    fun ensureLoaded(context: Context) {
        if (!loadedFromPrefs) {
            loadedFromPrefs = true
            animationSettings = StudioThemePreferences.loadAnimationSettings(context)
        }
    }

    fun updateAnimationSettings(
        context: Context,
        transform: (StudioAnimationSettings) -> StudioAnimationSettings
    ) {
        val updated = transform(animationSettings)
        animationSettings = updated
        StudioThemePreferences.saveAnimationSettings(context, updated)
    }

    fun persistCurrent(context: Context) {
        StudioThemePreferences.saveAnimationSettings(context, animationSettings)
    }
}

val LocalStudioAnimationSettings = staticCompositionLocalOf {
    StudioAnimationSettings()
}

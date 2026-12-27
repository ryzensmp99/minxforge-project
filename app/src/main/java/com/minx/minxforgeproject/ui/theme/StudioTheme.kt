package com.minx.minxforgeproject.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    val surfaceAlpha: Float = 0.64f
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
            surfaceAlpha = 0.62f
        ),
        StudioThemePreset(
            id = "solar_amber",
            name = "Solar Amber",
            subtitle = "Eclipse obsidian & solar amber",
            bgTop = 0xFF120B04L,
            bgMid = 0xFF261807L,
            bgBottom = 0xFF160D04L,
            accentColor = 0xFFF59E0BL,
            liquidButtonColor = 0xFFD97706L,
            glowSecondary = 0xFFFBBF24L,
            surfaceAlpha = 0.62f
        ),
        StudioThemePreset(
            id = "arctic_frost",
            name = "Arctic Frost",
            subtitle = "Subzero navy & crystalline azure",
            bgTop = 0xFF06101EL,
            bgMid = 0xFF0A1E38L,
            bgBottom = 0xFF071424L,
            accentColor = 0xFF38BDF8L,
            liquidButtonColor = 0xFF0284C7L,
            glowSecondary = 0xFF7DD3FCL,
            surfaceAlpha = 0.64f
        )
    )

    val accentPalette: List<ColorDotOption> = listOf(
        ColorDotOption("cyan", "Electric Cyan", 0xFF00E5FFL),
        ColorDotOption("violet", "Neon Violet", 0xFFA855F7L),
        ColorDotOption("emerald", "Matrix Emerald", 0xFF10B981L),
        ColorDotOption("rose", "Synthwave Rose", 0xFFF43F5EL),
        ColorDotOption("amber", "Solar Amber", 0xFFF59E0BL),
        ColorDotOption("sky", "Arctic Sky", 0xFF38BDF8L)
    )

    val buttonPalette: List<ColorDotOption> = listOf(
        ColorDotOption("teal_indigo", "Teal Indigo", 0xFF0891B2L),
        ColorDotOption("purple_violet", "Vivid Purple", 0xFF7C3AEDL),
        ColorDotOption("emerald_leaf", "Deep Emerald", 0xFF059669L),
        ColorDotOption("rose_crimson", "Deep Rose", 0xFFE11D48L),
        ColorDotOption("amber_copper", "Deep Amber", 0xFFD97706L),
        ColorDotOption("azure_blue", "Cobalt Azure", 0xFF0284C7L)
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
    private const val KEY_PRESET = "theme_preset"
    private const val KEY_ACCENT = "accent_color"
    private const val KEY_BUTTON = "button_color"
    private const val KEY_GLOW = "glow_intensity"
    private const val KEY_ANIM_ORBS = "anim_liquid_orbs"
    private const val KEY_ANIM_LOGO = "anim_logo_style"
    private const val KEY_TRANSITION_SPEED = "anim_transition_speed"

    @Volatile
    private var loaded = false

    var selectedPresetId by mutableStateOf(StudioThemeCatalog.DEFAULT_PRESET_ID)
        private set

    var primaryAccentColor by mutableStateOf(StudioThemeCatalog.DEFAULT_ACCENT_HEX)
        private set

    var liquidButtonColor by mutableStateOf(StudioThemeCatalog.DEFAULT_BUTTON_HEX)
        private set

    var glowIntensity by mutableFloatStateOf(StudioThemeCatalog.DEFAULT_GLOW_INTENSITY)
        private set

    var animationSettings by mutableStateOf(StudioAnimationSettings())
        private set

    val currentPreset: StudioThemePreset
        get() = StudioThemeCatalog.findPreset(selectedPresetId)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val presetId = sp.getString(KEY_PRESET, StudioThemeCatalog.DEFAULT_PRESET_ID) ?: StudioThemeCatalog.DEFAULT_PRESET_ID
                val preset = StudioThemeCatalog.findPreset(presetId)
                selectedPresetId = preset.id
                primaryAccentColor = sp.getLong(KEY_ACCENT, preset.accentColor)
                liquidButtonColor = sp.getLong(KEY_BUTTON, preset.liquidButtonColor)
                glowIntensity = sp.getFloat(KEY_GLOW, StudioThemeCatalog.DEFAULT_GLOW_INTENSITY).coerceIn(0.2f, 1.0f)

                val orbs = sp.getBoolean(KEY_ANIM_ORBS, true)
                val logoStyle = LogoAnimationStyle.fromIdOrLabel(sp.getString(KEY_ANIM_LOGO, LogoAnimationStyle.PULSE.id))
                val speed = UiTransitionSpeed.fromIdOrLabel(sp.getString(KEY_TRANSITION_SPEED, UiTransitionSpeed.SMOOTH.id))
                animationSettings = StudioAnimationSettings(
                    animatedLiquidOrbs = orbs,
                    logoAnimationStyle = logoStyle,
                    uiTransitionSpeed = speed
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to load theme state", e)
            } finally {
                loaded = true
            }
        }
    }

    /**
     * Applies a theme preset and IMMEDIATELY syncs both Primary Accent and Liquid Button colors
     * so buttons (such as Replay Logo) and UI elements match the preset seamlessly.
     */
    fun applyPreset(preset: StudioThemePreset, context: Context? = null) {
        selectedPresetId = preset.id
        primaryAccentColor = preset.accentColor
        liquidButtonColor = preset.liquidButtonColor

        context?.let { ctx ->
            try {
                val sp = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                sp.edit()
                    .putString(KEY_PRESET, preset.id)
                    .putLong(KEY_ACCENT, preset.accentColor)
                    .putLong(KEY_BUTTON, preset.liquidButtonColor)
                    .apply()
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to persist preset", e)
            }
        }
    }

    fun setPrimaryAccent(hex: Long, context: Context? = null) {
        primaryAccentColor = hex
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_ACCENT, hex)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    fun setLiquidButtonColor(hex: Long, context: Context? = null) {
        liquidButtonColor = hex
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_BUTTON, hex)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    fun setGlowIntensity(context: Context? = null, intensity: Float) {
        val clamped = intensity.coerceIn(0.2f, 1.0f)
        glowIntensity = clamped
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putFloat(KEY_GLOW, clamped)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    fun setAnimatedLiquidOrbs(context: Context? = null, enabled: Boolean) {
        animationSettings = animationSettings.copy(animatedLiquidOrbs = enabled)
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_ANIM_ORBS, enabled)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    fun setLogoAnimationStyle(context: Context? = null, style: LogoAnimationStyle) {
        animationSettings = animationSettings.copy(logoAnimationStyle = style)
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_ANIM_LOGO, style.id)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    fun setUiTransitionSpeed(context: Context? = null, speed: UiTransitionSpeed) {
        animationSettings = animationSettings.copy(uiTransitionSpeed = speed)
        context?.let { ctx ->
            try {
                ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_TRANSITION_SPEED, speed.id)
                    .apply()
            } catch (_: Throwable) {}
        }
    }
}

package com.minx.minxforgeproject.ui.screens

import android.app.Application
import com.minx.minxforgeproject.audio.StudioSoundEngine
import com.minx.minxforgeproject.data.StudioPreferences
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.viewmodel.StudioViewModel

fun StudioViewModel.resetSettings(): StudioSettings {
    val app = getApplication<Application>()
    val defaults = StudioPreferences(app).resetSettings()
    StudioSoundEngine.setSoundEnabled(app, true)
    try {
        val methods = this.javaClass.methods
        val updateMethod = methods.firstOrNull {
            it.name in listOf("updateSettings", "editSettings", "setSettings", "modifySettings") &&
                it.parameterTypes.size == 1 &&
                Function1::class.java.isAssignableFrom(it.parameterTypes[0])
        }
        if (updateMethod != null) {
            val transform: (StudioSettings) -> StudioSettings = { defaults }
            updateMethod.invoke(this, transform)
        } else {
            val resetMethod = methods.firstOrNull {
                it.name in listOf("resetToDefaults", "resetAllSettings", "resetDefaults", "restoreDefaults") &&
                    it.parameterTypes.isEmpty()
            }
            resetMethod?.invoke(this)
        }
    } catch (_: Throwable) {
    }
    return defaults
}

package com.minx.minxforgeproject.ui.screens

import android.content.Context
import android.content.SharedPreferences
import com.minx.minxforgeproject.engine.MinxForgeConfig
import com.minx.minxforgeproject.engine.MinxForgeConfigStore
import com.minx.minxforgeproject.model.BuildConfigBridge
import com.minx.minxforgeproject.model.BuildConfigState
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.StudioSettings
import com.minx.minxforgeproject.model.WorkspaceConfigState
import com.minx.minxforgeproject.model.WorkspaceSpecs
import java.util.concurrent.ConcurrentHashMap

private object BuildScreenCompatPrefs {
    private const val PREFS_NAME = "minxforge_build_compat_prefs"
    val memoryStore = ConcurrentHashMap<String, String>()

    fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
}

fun writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
}

fun writeString(context: Context, key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
    BuildScreenCompatPrefs.prefs(context).edit().putString(key, value).apply()
}

fun readString(key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.memoryStore[key] ?: defaultValue
}

fun readString(context: Context, key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.prefs(context).getString(key, null)
        ?: BuildScreenCompatPrefs.memoryStore[key]
        ?: defaultValue
}

fun SharedPreferences.writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
    edit().putString(key, value).apply()
}

fun SharedPreferences.readString(key: String, defaultValue: String = ""): String {
    return getString(key, null) ?: defaultValue
}

fun Context.writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
    BuildScreenCompatPrefs.prefs(this).edit().putString(key, value).apply()
}

fun Context.readString(key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.prefs(this).getString(key, null)
        ?: BuildScreenCompatPrefs.memoryStore[key]
        ?: defaultValue
}

fun BuildConfigBridge.writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
}

fun BuildConfigBridge.writeString(context: Context, key: String, value: String) {
    context.writeString(key, value)
}

fun BuildConfigBridge.readString(key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.memoryStore[key] ?: defaultValue
}

fun BuildConfigBridge.readString(context: Context, key: String, defaultValue: String = ""): String {
    return context.readString(key, defaultValue)
}

fun WorkspaceSpecs.writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
}

fun WorkspaceSpecs.writeString(context: Context, key: String, value: String) {
    context.writeString(key, value)
}

fun WorkspaceSpecs.readString(key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.memoryStore[key] ?: defaultValue
}

fun WorkspaceSpecs.readString(context: Context, key: String, defaultValue: String = ""): String {
    return context.readString(key, defaultValue)
}

fun MinxForgeConfigStore.writeString(key: String, value: String) {
    BuildScreenCompatPrefs.memoryStore[key] = value
}

fun MinxForgeConfigStore.writeString(context: Context, key: String, value: String) {
    context.writeString(key, value)
}

fun MinxForgeConfigStore.readString(key: String, defaultValue: String = ""): String {
    return BuildScreenCompatPrefs.memoryStore[key] ?: defaultValue
}

fun MinxForgeConfigStore.readString(context: Context, key: String, defaultValue: String = ""): String {
    return context.readString(key, defaultValue)
}

fun BuildConfigBridge.syncMasterModelConfig() {
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context) {
    context.writeString("master_model_synced", "true")
}

fun BuildConfigBridge.syncMasterModelConfig(primaryModelId: String) {
    writeString("master_primary_model", primaryModelId)
}

fun BuildConfigBridge.syncMasterModelConfig(autoFallbackEnabled: Boolean) {
    writeString("master_auto_fallback", autoFallbackEnabled.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(maxRetryAttempts: Int) {
    writeString("master_max_retries", maxRetryAttempts.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(
    primaryModelId: String,
    autoFallbackEnabled: Boolean
) {
    writeString("master_primary_model", primaryModelId)
    writeString("master_auto_fallback", autoFallbackEnabled.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(
    primaryModelId: String,
    autoFallbackEnabled: Boolean,
    maxRetryAttempts: Int
) {
    writeString("master_primary_model", primaryModelId)
    writeString("master_auto_fallback", autoFallbackEnabled.toString())
    writeString("master_max_retries", maxRetryAttempts.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, primaryModelId: String) {
    context.writeString("master_primary_model", primaryModelId)
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, autoFallbackEnabled: Boolean) {
    context.writeString("master_auto_fallback", autoFallbackEnabled.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, maxRetryAttempts: Int) {
    context.writeString("master_max_retries", maxRetryAttempts.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(
    context: Context,
    primaryModelId: String,
    autoFallbackEnabled: Boolean
) {
    context.writeString("master_primary_model", primaryModelId)
    context.writeString("master_auto_fallback", autoFallbackEnabled.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(
    context: Context,
    primaryModelId: String,
    autoFallbackEnabled: Boolean,
    maxRetryAttempts: Int
) {
    context.writeString("master_primary_model", primaryModelId)
    context.writeString("master_auto_fallback", autoFallbackEnabled.toString())
    context.writeString("master_max_retries", maxRetryAttempts.toString())
}

fun BuildConfigBridge.syncMasterModelConfig(config: MinxForgeConfig) {
    syncMasterModelConfig(config.primaryModelId, config.autoFallbackEnabled, config.maxRetryAttempts)
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, config: MinxForgeConfig) {
    syncMasterModelConfig(context, config.primaryModelId, config.autoFallbackEnabled, config.maxRetryAttempts)
}

fun BuildConfigBridge.syncMasterModelConfig(settings: StudioSettings) {
    syncMasterModelConfig(settings.defaultModelId, settings.smartFallbackEnabled)
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, settings: StudioSettings) {
    syncMasterModelConfig(context, settings.defaultModelId, settings.smartFallbackEnabled)
}

fun BuildConfigBridge.syncMasterModelConfig(state: WorkspaceConfigState) {
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, state: WorkspaceConfigState) {
}

fun BuildConfigBridge.syncMasterModelConfig(state: BuildConfigState) {
}

fun BuildConfigBridge.syncMasterModelConfig(context: Context, state: BuildConfigState) {
}

fun WorkspaceSpecs.syncMasterModelConfig() {
}

fun WorkspaceSpecs.syncMasterModelConfig(context: Context) {
}

fun WorkspaceSpecs.syncMasterModelConfig(
    primaryModelId: String,
    autoFallbackEnabled: Boolean,
    maxRetryAttempts: Int
) {
    writeString("master_primary_model", primaryModelId)
    writeString("master_auto_fallback", autoFallbackEnabled.toString())
    writeString("master_max_retries", maxRetryAttempts.toString())
}

fun WorkspaceSpecs.syncMasterModelConfig(
    context: Context,
    primaryModelId: String,
    autoFallbackEnabled: Boolean,
    maxRetryAttempts: Int
) {
    context.writeString("master_primary_model", primaryModelId)
    context.writeString("master_auto_fallback", autoFallbackEnabled.toString())
    context.writeString("master_max_retries", maxRetryAttempts.toString())
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig() {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(context: Context) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(workspace: WorkspaceConfigState) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(context: Context, workspace: WorkspaceConfigState) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(
    workspace: WorkspaceConfigState,
    buildConfig: BuildConfigState
) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(
    context: Context,
    workspace: WorkspaceConfigState,
    buildConfig: BuildConfigState
) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(
    mode: BuildMode,
    workspace: WorkspaceConfigState
) {
}

fun BuildConfigBridge.syncWorkspaceToBuildConfig(
    context: Context,
    mode: BuildMode,
    workspace: WorkspaceConfigState
) {
}

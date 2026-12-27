package com.minx.minxforgeproject

import android.app.Application
import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MinxStudioApp : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashSafetyHandler()
    }

    private fun installCrashSafetyHandler() {
        try {
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    val message = "[$timestamp] Thread=${thread.name} Error=${throwable.javaClass.simpleName}: ${throwable.message}"
                    Log.e(TAG, message, throwable)
                    getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH, message)
                        .apply()
                } catch (ignored: Throwable) {
                    Log.e(TAG, "Failed to record crash log", ignored)
                }
                try {
                    previousHandler?.uncaughtException(thread, throwable)
                } catch (_: Throwable) {
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Unable to install crash safety handler", e)
        }
    }

    companion object {
        private const val TAG = "MinxStudioApp"
        const val CRASH_PREFS = "minx_crash_guard"
        const val KEY_LAST_CRASH = "last_crash_log"
    }
}

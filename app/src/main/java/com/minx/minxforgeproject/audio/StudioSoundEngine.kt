package com.minx.minxforgeproject.audio

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object StudioSoundEngine {
    private const val TAG = "StudioSoundEngine"
    private const val PREFS_NAME = "minx_studio_sound_prefs"
    private const val KEY_SOUND_ENABLED = "sound_effects_enabled"
    private const val SAMPLE_RATE = 22050
    private const val CLICK_DEBOUNCE_MS = 45L

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MinxAudioThread").apply { isDaemon = true }
    }

    @Volatile
    private var loaded = false

    @Volatile
    private var lastClickTimestamp = 0L

    @Volatile
    private var prefs: SharedPreferences? = null

    var soundEffectsEnabled by mutableStateOf(true)
        private set

    private val startupChimePcm: ShortArray by lazy { synthesizeStartupChime() }
    private val clickPcm: ShortArray by lazy { synthesizeClick() }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val appCtx = context.applicationContext
                val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                soundEffectsEnabled = sp.getBoolean(KEY_SOUND_ENABLED, true)
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to load sound preferences", e)
                soundEffectsEnabled = true
            } finally {
                loaded = true
            }
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        soundEffectsEnabled = enabled
        try {
            val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to persist sound preference", e)
        }
    }

    fun playStartupChime(context: Context) {
        ensureLoaded(context)
        if (!soundEffectsEnabled) return
        playPcmAsync(startupChimePcm, durationMs = 480L)
    }

    fun playClick(context: Context) {
        ensureLoaded(context)
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickTimestamp < CLICK_DEBOUNCE_MS) return
        lastClickTimestamp = now
        playPcmAsync(clickPcm, durationMs = 48L)
    }

    private fun playPcmAsync(samples: ShortArray, durationMs: Long) {
        try {
            audioExecutor.execute {
                var track: AudioTrack? = null
                try {
                    val minBytes = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(1024)
                    val minSamples = (minBytes + 1) / 2
                    val paddedSamples = if (samples.size < minSamples) {
                        ShortArray(minSamples).also { dst ->
                            System.arraycopy(samples, 0, dst, 0, samples.size)
                        }
                    } else {
                        samples
                    }
                    val bufferBytes = paddedSamples.size * 2

                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(bufferBytes)
                        .build()

                    val written = track.write(paddedSamples, 0, paddedSamples.size)
                    if (written > 0 && track.state == AudioTrack.STATE_INITIALIZED) {
                        track.play()
                        Thread.sleep(durationMs)
                    }
                } catch (_: Throwable) {
                } finally {
                    try {
                        if (track?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                    } catch (_: Throwable) {
                    }
                    try {
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun synthesizeStartupChime(): ShortArray {
        val durationSec = 0.46
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val noteStarts = doubleArrayOf(0.0, 0.075, 0.15, 0.225)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for (n in notes.indices) {
                val dt = t - noteStarts[n]
                if (dt >= 0.0) {
                    val attack = (dt / 0.012).coerceIn(0.0, 1.0)
                    val decay = exp(-dt * 9.5)
                    val freq = notes[n]
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val harmonic = 0.28 * sin(2.0 * PI * (freq * 2.0) * dt)
                    mix += (fundamental + harmonic) * attack * decay
                }
            }
            val clamped = (mix * 0.18).coerceIn(-0.95, 0.95)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeClick(): ShortArray {
        val durationSec = 0.036
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0025).coerceIn(0.0, 1.0)
            val decay = exp(-t * 145.0)
            val freq = 1150.0 - (t * 8500.0).coerceAtMost(450.0)
            val wave = sin(2.0 * PI * freq * t) + 0.2 * sin(2.0 * PI * freq * 2.0 * t)
            val clamped = (wave * attack * decay * 0.26).coerceIn(-0.95, 0.95)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

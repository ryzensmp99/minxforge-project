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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object StudioSoundEngine {
    private const val TAG = "StudioSoundEngine"
    private const val PREFS_NAME = "minx_studio_sound_prefs"
    private const val KEY_SOUND_ENABLED = "sound_effects_enabled"
    private const val SAMPLE_RATE = 44100
    private const val CLICK_DEBOUNCE_MS = 35L
    private const val CHIME_DEBOUNCE_MS = 300L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var loaded = false

    @Volatile
    private var lastClickTimestamp = 0L

    @Volatile
    private var lastChimeTimestamp = 0L

    @Volatile
    private var prefs: SharedPreferences? = null

    var soundEffectsEnabled by mutableStateOf(true)
        private set

    private val startupChimePcm: ShortArray by lazy { synthesizeStartupChime() }
    private val glassClickPcm: ShortArray by lazy { synthesizeGlassClick() }
    private val toggleOnPcm: ShortArray by lazy { synthesizeGlassToggle(enabled = true) }
    private val toggleOffPcm: ShortArray by lazy { synthesizeGlassToggle(enabled = false) }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                soundEffectsEnabled = sp.getBoolean(KEY_SOUND_ENABLED, true)
            } catch (e: Throwable) {
                Log.w(TAG, "Unable to load sound preferences", e)
                soundEffectsEnabled = true
            } finally {
                loaded = true
            }
        }

        // Pre-warm synthesizer arrays in background IO so the first click has zero stutter
        ioScope.launch {
            try {
                glassClickPcm.size
                startupChimePcm.size
                toggleOnPcm.size
                toggleOffPcm.size
            } catch (_: Throwable) {
            }
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        soundEffectsEnabled = enabled
        ioScope.launch {
            try {
                val sp = prefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                sp.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to persist sound preference", e)
            }
        }
        if (enabled) {
            playToggle(context, enabled = true)
        }
    }

    fun playStartupChime(context: Context? = null) {
        context?.let { ensureLoaded(it) }
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastChimeTimestamp < CHIME_DEBOUNCE_MS) return
        lastChimeTimestamp = now

        ioScope.launch {
            try {
                playPcmTrack(startupChimePcm, volume = 0.85f)
            } catch (e: Throwable) {
                Log.w(TAG, "Startup chime playback failed", e)
            }
        }
    }

    fun playClick(context: Context? = null) {
        context?.let { ensureLoaded(it) }
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickTimestamp < CLICK_DEBOUNCE_MS) return
        lastClickTimestamp = now

        ioScope.launch {
            try {
                playPcmTrack(glassClickPcm, volume = 0.65f)
            } catch (e: Throwable) {
                Log.w(TAG, "Click playback failed", e)
            }
        }
    }

    fun playToggle(context: Context? = null, enabled: Boolean) {
        context?.let { ensureLoaded(it) }
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickTimestamp < CLICK_DEBOUNCE_MS) return
        lastClickTimestamp = now

        ioScope.launch {
            try {
                val pcm = if (enabled) toggleOnPcm else toggleOffPcm
                playPcmTrack(pcm, volume = 0.60f)
            } catch (e: Throwable) {
                Log.w(TAG, "Toggle playback failed", e)
            }
        }
    }

    private fun playPcmTrack(pcmData: ShortArray, volume: Float) {
        var track: AudioTrack? = null
        try {
            val bufferSize = pcmData.size * 2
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.setVolume(volume.coerceIn(0.0f, 1.0f))
            track.write(pcmData, 0, pcmData.size)
            track.play()

            val durationMs = ((pcmData.size.toDouble() / SAMPLE_RATE) * 1000).toLong() + 40L
            ioScope.launch {
                delay(durationMs)
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        } catch (t: Throwable) {
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Synthesizes a clean, futuristic glass harmonic chime.
     * Rising triad chord (C5 -> E5 -> G5 -> C6) with soft exponential decay and crystal overtone.
     */
    private fun synthesizeStartupChime(): ShortArray {
        val durationSec = 1.1
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 2093.00)
        val startTimes = doubleArrayOf(0.0, 0.08, 0.16, 0.24, 0.28)
        val decays = doubleArrayOf(2.6, 2.9, 3.2, 3.8, 5.5)
        val amplitudes = doubleArrayOf(0.24, 0.22, 0.22, 0.20, 0.08)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            for (k in freqs.indices) {
                val startTime = startTimes[k]
                if (t >= startTime) {
                    val noteT = t - startTime
                    // Smooth 8ms attack envelope to prevent audio click
                    val attack = (noteT / 0.012).coerceAtMost(1.0)
                    val envelope = attack * exp(-decays[k] * noteT)
                    val wave = sin(2.0 * PI * freqs[k] * noteT) + 0.15 * sin(4.0 * PI * freqs[k] * noteT)
                    sample += wave * envelope * amplitudes[k]
                }
            }

            val clamped = sample.coerceIn(-0.95, 0.95)
            pcm[i] = (clamped * 32767.0).toInt().toShort()
        }
        return pcm
    }

    /**
     * Crisp, subtle, premium glass ping tap (high-frequency damped impulse).
     * Duration ~28ms.
     */
    private fun synthesizeGlassClick(): ShortArray {
        val durationSec = 0.028
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        val f0 = 2400.0
        val f1 = 4800.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.002).coerceAtMost(1.0)
            val decay = exp(-120.0 * t)
            val wave = 0.75 * sin(2.0 * PI * f0 * t) + 0.25 * sin(2.0 * PI * f1 * t)
            val sample = attack * decay * wave * 0.85
            pcm[i] = (sample.coerceIn(-0.95, 0.95) * 32767.0).toInt().toShort()
        }
        return pcm
    }

    /**
     * Crisp toggle ping: rising tone for ON, falling tone for OFF.
     */
    private fun synthesizeGlassToggle(enabled: Boolean): ShortArray {
        val durationSec = 0.045
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val pcm = ShortArray(totalSamples)

        val startFreq = if (enabled) 1400.0 else 2200.0
        val endFreq = if (enabled) 2300.0 else 1350.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = (t / durationSec).coerceIn(0.0, 1.0)
            val freq = startFreq + (endFreq - startFreq) * progress
            val attack = (t / 0.003).coerceAtMost(1.0)
            val decay = exp(-55.0 * t)
            val sample = attack * decay * sin(2.0 * PI * freq * t) * 0.70
            pcm[i] = (sample.coerceIn(-0.95, 0.95) * 32767.0).toInt().toShort()
        }
        return pcm
    }
}

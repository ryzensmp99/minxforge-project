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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

object StudioSoundEngine {
    private const val TAG = "StudioSoundEngine"
    private const val PREFS_NAME = "minx_studio_sound_prefs"
    private const val KEY_SOUND_ENABLED = "sound_effects_enabled"
    private const val SAMPLE_RATE = 44100
    private const val CLICK_DEBOUNCE_MS = 45L
    private const val CHIME_DEBOUNCE_MS = 320L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackLock = Any()

    @Volatile
    private var loaded = false

    @Volatile
    private var lastClickTimestamp = 0L

    @Volatile
    private var lastChimeTimestamp = 0L

    @Volatile
    private var prefs: SharedPreferences? = null

    private var startupChimeTrack: AudioTrack? = null
    private var clickTrack: AudioTrack? = null
    private var toggleOnTrack: AudioTrack? = null
    private var toggleOffTrack: AudioTrack? = null

    var soundEffectsEnabled by mutableStateOf(true)
        private set

    private val startupChimePcm: ShortArray by lazy { synthesizeStartupChime() }
    private val clickPcm: ShortArray by lazy { synthesizeGlassClick() }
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
        if (enabled) {
            playToggle(context, enabled = true)
        }
    }

    fun playStartupChime(context: Context) {
        ensureLoaded(context)
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastChimeTimestamp < CHIME_DEBOUNCE_MS) return
        lastChimeTimestamp = now
        playAsync(SoundKind.STARTUP_CHIME)
    }

    fun playClick(context: Context) {
        ensureLoaded(context)
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickTimestamp < CLICK_DEBOUNCE_MS) return
        lastClickTimestamp = now
        playAsync(SoundKind.CLICK)
    }

    fun playToggle(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        if (!soundEffectsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickTimestamp < CLICK_DEBOUNCE_MS) return
        lastClickTimestamp = now
        playAsync(if (enabled) SoundKind.TOGGLE_ON else SoundKind.TOGGLE_OFF)
    }

    fun release() {
        ioScope.launch {
            synchronized(trackLock) {
                safeReleaseTrack(startupChimeTrack)
                safeReleaseTrack(clickTrack)
                safeReleaseTrack(toggleOnTrack)
                safeReleaseTrack(toggleOffTrack)
                startupChimeTrack = null
                clickTrack = null
                toggleOnTrack = null
                toggleOffTrack = null
            }
        }
    }

    private enum class SoundKind {
        STARTUP_CHIME,
        CLICK,
        TOGGLE_ON,
        TOGGLE_OFF
    }

    private fun playAsync(kind: SoundKind) {
        ioScope.launch {
            synchronized(trackLock) {
                try {
                    if (!soundEffectsEnabled) return@launch
                    val track = getOrCreateTrack(kind) ?: return@launch
                    if (track.state != AudioTrack.STATE_INITIALIZED) {
                        resetTrack(kind)
                        return@launch
                    }
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.reloadStaticData()
                    track.setPlaybackHeadPosition(0)
                    track.play()
                } catch (e: Throwable) {
                    Log.w(TAG, "Playback failed for $kind", e)
                    resetTrack(kind)
                }
            }
        }
    }

    private fun getOrCreateTrack(kind: SoundKind): AudioTrack? {
        return when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimeTrack ?: buildStaticTrack(startupChimePcm).also { startupChimeTrack = it }
            SoundKind.CLICK -> clickTrack ?: buildStaticTrack(clickPcm).also { clickTrack = it }
            SoundKind.TOGGLE_ON -> toggleOnTrack ?: buildStaticTrack(toggleOnPcm).also { toggleOnTrack = it }
            SoundKind.TOGGLE_OFF -> toggleOffTrack ?: buildStaticTrack(toggleOffPcm).also { toggleOffTrack = it }
        }
    }

    private fun resetTrack(kind: SoundKind) {
        try {
            when (kind) {
                SoundKind.STARTUP_CHIME -> {
                    safeReleaseTrack(startupChimeTrack)
                    startupChimeTrack = null
                }
                SoundKind.CLICK -> {
                    safeReleaseTrack(clickTrack)
                    clickTrack = null
                }
                SoundKind.TOGGLE_ON -> {
                    safeReleaseTrack(toggleOnTrack)
                    toggleOnTrack = null
                }
                SoundKind.TOGGLE_OFF -> {
                    safeReleaseTrack(toggleOffTrack)
                    toggleOffTrack = null
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun safeReleaseTrack(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
        return try {
            val byteLength = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferBytes = if (minBuf > 0) maxOf(byteLength, minBuf) else byteLength
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()
            val written = track.write(pcm, 0, pcm.size)
            if (written <= 0 || track.state != AudioTrack.STATE_INITIALIZED) {
                safeReleaseTrack(track)
                null
            } else {
                track
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to build static AudioTrack", e)
            null
        }
    }

    private fun triangleWave(phase: Double): Double {
        return (2.0 / PI) * asin(sin(phase))
    }

    private fun synthesizeStartupChime(): ShortArray {
        val durationSec = 0.98
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)

        val notes = listOf(
            ChimeNote(freq = 523.25, startSec = 0.00, decay = 3.6, gain = 0.34), // C5
            ChimeNote(freq = 659.25, startSec = 0.065, decay = 3.8, gain = 0.30), // E5
            ChimeNote(freq = 783.99, startSec = 0.13, decay = 4.0, gain = 0.28), // G5
            ChimeNote(freq = 987.77, startSec = 0.20, decay = 4.3, gain = 0.24), // B5
            ChimeNote(freq = 1174.66, startSec = 0.27, decay = 4.6, gain = 0.20) // D6
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            for (note in notes) {
                val dt = t - note.startSec
                if (dt >= 0.0) {
                    val attack = (dt / 0.016).coerceIn(0.0, 1.0)
                    val envelope = attack * exp(-dt * note.decay)
                    val phase = 2.0 * PI * note.freq * dt
                    val sine = sin(phase)
                    val tri = triangleWave(phase)
                    val shimmer = sin(phase * 2.0) * exp(-dt * 7.5)
                    val blended = (0.72 * sine) + (0.18 * tri) + (0.10 * shimmer)
                    sample += blended * envelope * note.gain
                }
            }

            val tailFade = if (t > durationSec - 0.12) {
                ((durationSec - t) / 0.12).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val limited = tanh(sample * 0.92 * tailFade)
            out[i] = (limited * Short.MAX_VALUE * 0.72).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeGlassClick(): ShortArray {
        val durationSec = 0.055
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0018).coerceIn(0.0, 1.0)
            val envFast = attack * exp(-t * 92.0)
            val envOvertone = attack * exp(-t * 145.0)

            val fundamental = sin(2.0 * PI * 1980.0 * t) * envFast
            val crystal = sin(2.0 * PI * 3240.0 * t) * envOvertone * 0.30
            val body = triangleWave(2.0 * PI * 990.0 * t) * exp(-t * 115.0) * 0.16

            val tailFade = if (t > durationSec - 0.008) {
                ((durationSec - t) / 0.008).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val sample = tanh((fundamental + crystal + body) * 0.42 * tailFade)
            out[i] = (sample * Short.MAX_VALUE * 0.78).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeGlassToggle(enabled: Boolean): ShortArray {
        val durationSec = 0.09
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)

        val f1 = if (enabled) 1420.0 else 1640.0
        val f2 = if (enabled) 2160.0 else 1120.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val a1 = (t / 0.0022).coerceIn(0.0, 1.0)
            val p1 = sin(2.0 * PI * f1 * t) * a1 * exp(-t * 58.0) * 0.55

            val dt2 = t - 0.022
            val p2 = if (dt2 >= 0.0) {
                val a2 = (dt2 / 0.0022).coerceIn(0.0, 1.0)
                val core = sin(2.0 * PI * f2 * dt2)
                val sparkle = sin(2.0 * PI * (f2 * 1.5) * dt2) * 0.22
                (core + sparkle) * a2 * exp(-dt2 * 52.0) * 0.52
            } else {
                0.0
            }

            val tailFade = if (t > durationSec - 0.01) {
                ((durationSec - t) / 0.01).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val sample = tanh((p1 + p2) * 0.45 * tailFade)
            out[i] = (sample * Short.MAX_VALUE * 0.76).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private data class ChimeNote(
        val freq: Double,
        val startSec: Double,
        val decay: Double,
        val gain: Double
    )
}

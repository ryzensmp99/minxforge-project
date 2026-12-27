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
    private const val CLICK_DEBOUNCE_MS = 40L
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
        // Pre-synthesize PCM buffers silently on IO thread so the first tap has zero delay
        ioScope.launch {
            try {
                clickPcm.size
                startupChimePcm.size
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
            try {
                if (!soundEffectsEnabled) return@launch
                synchronized(trackLock) {
                    val track = getOrCreateTrack(kind) ?: return@synchronized
                    try {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                        track.reloadStaticData()
                        track.setPlaybackHeadPosition(0)
                        track.play()
                    } catch (e: Throwable) {
                        Log.w(TAG, "Recreating track after playback issue: ${kind.name}", e)
                        safeReleaseTrack(track)
                        setTrack(kind, null)
                        val rebuilt = getOrCreateTrack(kind) ?: return@synchronized
                        try {
                            rebuilt.reloadStaticData()
                            rebuilt.setPlaybackHeadPosition(0)
                            rebuilt.play()
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Non-fatal audio playback error for ${kind.name}", e)
            }
        }
    }

    private fun getOrCreateTrack(kind: SoundKind): AudioTrack? {
        val existing = when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimeTrack
            SoundKind.CLICK -> clickTrack
            SoundKind.TOGGLE_ON -> toggleOnTrack
            SoundKind.TOGGLE_OFF -> toggleOffTrack
        }
        if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
            return existing
        }

        val pcm = when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimePcm
            SoundKind.CLICK -> clickPcm
            SoundKind.TOGGLE_ON -> toggleOnPcm
            SoundKind.TOGGLE_OFF -> toggleOffPcm
        }
        val contentType = if (kind == SoundKind.STARTUP_CHIME) {
            AudioAttributes.CONTENT_TYPE_MUSIC
        } else {
            AudioAttributes.CONTENT_TYPE_SONIFICATION
        }
        val track = buildStaticTrack(pcm, contentType) ?: return null
        setTrack(kind, track)
        return track
    }

    private fun setTrack(kind: SoundKind, track: AudioTrack?) {
        when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimeTrack = track
            SoundKind.CLICK -> clickTrack = track
            SoundKind.TOGGLE_ON -> toggleOnTrack = track
            SoundKind.TOGGLE_OFF -> toggleOffTrack = track
        }
    }

    private fun buildStaticTrack(pcm: ShortArray, contentType: Int): AudioTrack? {
        return try {
            val bufferBytes = pcm.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(contentType)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                safeReleaseTrack(track)
                return null
            }
            val written = track.write(pcm, 0, pcm.size)
            if (written < 0) {
                safeReleaseTrack(track)
                return null
            }
            track
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to construct AudioTrack", e)
            null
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

    private fun triangleWave(phase: Double): Double {
        return (2.0 / PI) * asin(sin(phase))
    }

    /**
     * Soft, futuristic glass harmonic chime:
     * Rising sine + triangle arpeggiated chord (C5 -> E5 -> G5 -> B5 -> C6)
     * with ethereal shimmer overtones and smooth fade-out envelope.
     */
    private fun synthesizeStartupChime(): ShortArray {
        val durationSec = 1.05
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        data class HarmonicVoice(
            val startSec: Double,
            val freqHz: Double,
            val amp: Double,
            val decayRate: Double,
            val triangleMix: Double
        )

        val voices = listOf(
            HarmonicVoice(0.00, 523.25, 0.34, 3.0, 0.16),  // C5
            HarmonicVoice(0.08, 659.25, 0.28, 3.2, 0.14),  // E5
            HarmonicVoice(0.16, 783.99, 0.25, 3.3, 0.12),  // G5
            HarmonicVoice(0.25, 987.77, 0.18, 3.6, 0.10),  // B5
            HarmonicVoice(0.32, 1046.50, 0.24, 2.7, 0.10), // C6
            HarmonicVoice(0.32, 1567.98, 0.08, 4.6, 0.00), // G6 crystal overtone
            HarmonicVoice(0.40, 2093.00, 0.05, 5.8, 0.00)  // C7 delicate glass sparkle
        )

        val fadeOutStart = totalSamples - (SAMPLE_RATE * 0.14).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            for (voice in voices) {
                val localT = t - voice.startSec
                if (localT < 0.0) continue

                val attack = (localT / 0.012).coerceIn(0.0, 1.0)
                val smoothAttack = attack * attack * (3.0 - 2.0 * attack)
                val env = smoothAttack * exp(-voice.decayRate * localT)
                val phase = 2.0 * PI * voice.freqHz * localT
                val sine = sin(phase)
                val tri = if (voice.triangleMix > 0.0) triangleWave(phase) else 0.0
                val wave = sine * (1.0 - voice.triangleMix) + tri * voice.triangleMix
                sample += wave * voice.amp * env
            }

            // Subtle final tail fade to guarantee zero end-click
            if (i >= fadeOutStart) {
                val rem = (totalSamples - 1 - i).toDouble() / (totalSamples - fadeOutStart).coerceAtLeast(1)
                sample *= rem * rem
            }

            val softLimited = tanh(sample * 0.90) * 0.60
            buffer[i] = (softLimited * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    /**
     * Crisp, subtle, premium "glass tap" click SFX:
     * Short high-frequency damped ping with delicate crystalline harmonic.
     */
    private fun synthesizeGlassClick(): ShortArray {
        val durationSec = 0.048
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        var phasePrimary = 0.0
        var phaseOvertone = 0.0
        val fadeOutSamples = (SAMPLE_RATE * 0.005).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / durationSec

            // Gentle downward pitch glide mimics real crystal glass contact
            val freqPrimary = 2120.0 - (300.0 * progress * progress)
            val freqOvertone = 3920.0 - (480.0 * progress)

            phasePrimary += 2.0 * PI * freqPrimary / SAMPLE_RATE
            phaseOvertone += 2.0 * PI * freqOvertone / SAMPLE_RATE

            val attack = (t / 0.0014).coerceIn(0.0, 1.0)
            val envPrimary = attack * exp(-85.0 * t)
            val envOvertone = attack * exp(-145.0 * t)

            var sample = (sin(phasePrimary) * 0.72 * envPrimary) +
                (sin(phaseOvertone) * 0.28 * envOvertone)

            if (i >= totalSamples - fadeOutSamples) {
                val rem = (totalSamples - 1 - i).toDouble() / fadeOutSamples.coerceAtLeast(1)
                sample *= rem
            }

            val scaled = tanh(sample * 1.1) * 0.24
            buffer[i] = (scaled * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    /**
     * Subtle upward/downward glass ping pair for switches & toggles.
     */
    private fun synthesizeGlassToggle(enabled: Boolean): ShortArray {
        val durationSec = 0.068
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        val f1 = if (enabled) 1360.0 else 1880.0
        val f2 = if (enabled) 2040.0 else 1240.0
        val secondStart = 0.022
        val fadeOutSamples = (SAMPLE_RATE * 0.006).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack1 = (t / 0.0018).coerceIn(0.0, 1.0)
            var sample = sin(2.0 * PI * f1 * t) * 0.58 * attack1 * exp(-72.0 * t)

            val t2 = t - secondStart
            if (t2 >= 0.0) {
                val attack2 = (t2 / 0.0018).coerceIn(0.0, 1.0)
                sample += sin(2.0 * PI * f2 * t2) * 0.65 * attack2 * exp(-64.0 * t2)
            }

            if (i >= totalSamples - fadeOutSamples) {
                val rem = (totalSamples - 1 - i).toDouble() / fadeOutSamples.coerceAtLeast(1)
                sample *= rem
            }

            val scaled = tanh(sample) * 0.23
            buffer[i] = (scaled * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }
}

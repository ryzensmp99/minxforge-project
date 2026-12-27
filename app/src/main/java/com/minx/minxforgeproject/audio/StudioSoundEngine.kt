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
    private const val CHIME_DEBOUNCE_MS = 280L

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MinxAudioThread").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
        }
    }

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
    private val clickPcm: ShortArray by lazy { synthesizeClick() }
    private val toggleOnPcm: ShortArray by lazy { synthesizeToggle(enabled = true) }
    private val toggleOffPcm: ShortArray by lazy { synthesizeToggle(enabled = false) }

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

    private enum class SoundKind {
        STARTUP_CHIME,
        CLICK,
        TOGGLE_ON,
        TOGGLE_OFF
    }

    private fun playAsync(kind: SoundKind) {
        try {
            audioExecutor.execute {
                synchronized(trackLock) {
                    try {
                        if (!soundEffectsEnabled) return@execute
                        val track = getOrCreateTrack(kind) ?: return@execute
                        if (track.state != AudioTrack.STATE_INITIALIZED) {
                            disposeTrack(kind)
                            return@execute
                        }
                        try {
                            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                                track.stop()
                            }
                        } catch (_: Throwable) {
                        }
                        track.reloadStaticData()
                        track.play()
                    } catch (e: Throwable) {
                        Log.w(TAG, "Audio playback skipped safely for $kind", e)
                        disposeTrack(kind)
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to dispatch audio task", e)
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

        val samples = when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimePcm
            SoundKind.CLICK -> clickPcm
            SoundKind.TOGGLE_ON -> toggleOnPcm
            SoundKind.TOGGLE_OFF -> toggleOffPcm
        }
        val created = buildStaticTrack(samples) ?: return null
        when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimeTrack = created
            SoundKind.CLICK -> clickTrack = created
            SoundKind.TOGGLE_ON -> toggleOnTrack = created
            SoundKind.TOGGLE_OFF -> toggleOffTrack = created
        }
        return created
    }

    private fun disposeTrack(kind: SoundKind) {
        val track = when (kind) {
            SoundKind.STARTUP_CHIME -> startupChimeTrack.also { startupChimeTrack = null }
            SoundKind.CLICK -> clickTrack.also { clickTrack = null }
            SoundKind.TOGGLE_ON -> toggleOnTrack.also { toggleOnTrack = null }
            SoundKind.TOGGLE_OFF -> toggleOffTrack.also { toggleOffTrack = null }
        }
        safeRelease(track)
    }

    private fun buildStaticTrack(samples: ShortArray): AudioTrack? {
        var track: AudioTrack? = null
        return try {
            val minBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBytes <= 0) return null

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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                safeRelease(track)
                return null
            }
            val written = track.write(paddedSamples, 0, paddedSamples.size)
            if (written <= 0) {
                safeRelease(track)
                return null
            }
            try {
                track.setVolume(0.9f)
            } catch (_: Throwable) {
            }
            track
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to initialize AudioTrack safely", e)
            safeRelease(track)
            null
        }
    }

    private fun safeRelease(track: AudioTrack?) {
        if (track == null) return
        try {
            track.stop()
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun synthesizeStartupChime(): ShortArray {
        val durationSec = 0.58
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        data class Note(val startSec: Double, val freqHz: Double, val gain: Double, val decayRate: Double)
        val notes = listOf(
            Note(0.00, 523.25, 0.24, 6.2),
            Note(0.08, 659.25, 0.21, 5.8),
            Note(0.16, 783.99, 0.20, 5.5),
            Note(0.24, 1046.50, 0.22, 4.9)
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            for (n in notes) {
                val dt = t - n.startSec
                if (dt >= 0.0) {
                    val attack = (dt / 0.012).coerceIn(0.0, 1.0)
                    val env = attack * exp(-dt * n.decayRate)
                    val fundamental = sin(2.0 * PI * n.freqHz * dt)
                    val shimmer = 0.22 * sin(2.0 * PI * (n.freqHz * 2.0) * dt) * exp(-dt * 4.0)
                    sample += (fundamental + shimmer) * n.gain * env
                }
            }
            val tailFade = if (t > durationSec - 0.04) {
                ((durationSec - t) / 0.04).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val pcm = (sample * tailFade * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = pcm.toShort()
        }
        return buffer
    }

    private fun synthesizeClick(): ShortArray {
        val durationSec = 0.036
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / durationSec
            val freq = 1180.0 - (700.0 * progress)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (t / 0.002).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * 95.0)
            val body = sin(phase) + 0.18 * sin(phase * 2.1)
            val pcm = (body * 0.24 * env * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = pcm.toShort()
        }
        return buffer
    }

    private fun synthesizeToggle(enabled: Boolean): ShortArray {
        val durationSec = 0.052
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        val startFreq = if (enabled) 680.0 else 860.0
        val endFreq = if (enabled) 990.0 else 560.0
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / durationSec
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (t / 0.003).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * 58.0)
            val pcm = (sin(phase) * 0.21 * env * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = pcm.toShort()
        }
        return buffer
    }
}

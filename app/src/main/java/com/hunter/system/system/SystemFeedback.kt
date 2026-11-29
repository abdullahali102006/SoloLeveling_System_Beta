package com.hunter.system.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Synthesised System chimes (AudioTrack, no audio assets) and vibration patterns.
 * Both channels respect the user's Sound / Haptics toggles.
 */
class SystemFeedback(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var soundEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private enum class Timbre { CRYSTAL, SOFT, ALARM }

    /**
     * One synthesised event. [glideTo] bends the pitch across the note,
     * [chord] adds extra simultaneous frequencies.
     */
    private data class Note(
        val freq: Double,
        val ms: Int,
        val gapMs: Int = 0,
        val glideTo: Double = freq,
        val chord: List<Double> = emptyList()
    )

    // ------------------------------------------------------------ Public cues
    // All cues are original synthesised sounds: glassy "holographic interface" chimes.

    fun click() {
        play(listOf(Note(2093.0, 28, glideTo = 2349.0)), volume = 0.16f, timbre = Timbre.CRYSTAL, echo = false)
        vibrate(longArrayOf(0, 12), intArrayOf(0, 90))
    }

    fun questComplete() {
        play(
            listOf(
                Note(1318.5, 70, 15, chord = listOf(1975.5)),
                Note(1760.0, 260, chord = listOf(2637.0))
            ),
            volume = 0.36f,
            timbre = Timbre.CRYSTAL
        )
        vibrate(longArrayOf(0, 30, 50, 40), intArrayOf(0, 160, 0, 220))
    }

    fun statAllocated() {
        play(listOf(Note(1567.98, 50, 8), Note(2093.0, 140, glideTo = 2217.5)), volume = 0.26f, timbre = Timbre.CRYSTAL)
        vibrate(longArrayOf(0, 15), intArrayOf(0, 140))
    }

    fun levelUp() {
        play(
            listOf(
                Note(392.0, 260, 0, glideTo = 1568.0, chord = listOf(588.0)),   // rising energy sweep
                Note(1046.5, 110, 20, chord = listOf(1568.0)),
                Note(1318.5, 110, 20, chord = listOf(1975.5)),
                Note(1568.0, 520, chord = listOf(2093.0, 2637.0))
            ),
            volume = 0.42f,
            timbre = Timbre.CRYSTAL
        )
        vibrate(longArrayOf(0, 40, 60, 40, 60, 140), intArrayOf(0, 180, 0, 200, 0, 255))
    }

    fun dailyClear() {
        play(
            listOf(
                Note(261.6, 420, 0, glideTo = 523.3, chord = listOf(392.0)),     // low swell
                Note(1046.5, 120, 25, chord = listOf(1318.5)),
                Note(1174.7, 120, 25, chord = listOf(1568.0)),
                Note(1568.0, 140, 40, chord = listOf(2093.0)),
                Note(2093.0, 700, chord = listOf(1318.5, 1568.0, 3136.0))
            ),
            volume = 0.46f,
            timbre = Timbre.CRYSTAL
        )
        vibrate(longArrayOf(0, 60, 80, 60, 80, 260), intArrayOf(0, 200, 0, 220, 0, 255))
    }

    fun penaltyAlarm() {
        val notes = buildList {
            add(Note(110.0, 380, 60, glideTo = 82.4, chord = listOf(116.5)))    // heavy drop
            repeat(3) {
                add(Note(622.3, 150, 40, chord = listOf(659.3)))               // dissonant siren pair
                add(Note(466.2, 230, 90, glideTo = 415.3, chord = listOf(493.9)))
            }
        }
        play(notes, volume = 0.5f, timbre = Timbre.ALARM)
        vibrate(
            longArrayOf(0, 400, 150, 400, 150, 600),
            intArrayOf(0, 255, 0, 255, 0, 255)
        )
    }

    fun error() {
        play(listOf(Note(311.1, 110, 30, chord = listOf(329.6)), Note(233.1, 200, glideTo = 207.7)), volume = 0.32f, timbre = Timbre.ALARM, echo = false)
        vibrate(longArrayOf(0, 80, 60, 80), intArrayOf(0, 200, 0, 200))
    }

    // ------------------------------------------------------------ Synthesis

    private fun play(notes: List<Note>, volume: Float, timbre: Timbre = Timbre.SOFT, echo: Boolean = true) {
        if (!soundEnabled || notes.isEmpty()) return
        val harsh = timbre == Timbre.ALARM
        scope.launch {
            val sampleRate = 44_100
            val samples = synthesize(notes, sampleRate, volume, timbre, echo)
            if (samples.isEmpty()) return@launch
            val durationMs = samples.size * 1000L / sampleRate
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (e: Exception) {
                null
            }
            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                track?.release()
                fallbackTone(harsh, durationMs)
                return@launch
            }
            try {
                track.write(samples, 0, samples.size)
                track.play()
                delay(durationMs + 120)
                track.stop()
            } catch (e: Exception) {
                // Ignore playback errors; feedback is non-critical.
            } finally {
                track.release()
            }
        }
    }

    private fun voice(phase: Double, timbre: Timbre): Double = when (timbre) {
        // Glassy bell: fundamental + bright inharmonic partials
        Timbre.CRYSTAL -> sin(phase) + 0.45 * sin(2.0 * phase) + 0.22 * sin(3.01 * phase) + 0.10 * sin(5.4 * phase)
        Timbre.SOFT -> sin(phase) + 0.25 * sin(2.0 * phase)
        // Square-ish, aggressive
        Timbre.ALARM -> sin(phase) + 0.45 * sin(3.0 * phase) + 0.25 * sin(5.0 * phase) + 0.12 * sin(7.0 * phase)
    }

    private fun synthesize(notes: List<Note>, sampleRate: Int, volume: Float, timbre: Timbre, echo: Boolean): ShortArray {
        val body = notes.sumOf { (it.ms + it.gapMs) * sampleRate / 1000 }
        val echoDelay = (sampleRate * 0.14).toInt()
        val tail = if (echo) echoDelay * 5 else sampleRate / 50
        val mix = FloatArray(body + tail)
        val twoPi = 2.0 * PI
        var pos = 0
        for (note in notes) {
            val len = note.ms * sampleRate / 1000
            val attack = sampleRate * (if (timbre == Timbre.ALARM) 0.004 else 0.003)
            val decayRate = if (timbre == Timbre.ALARM) 1.4 else 3.6
            val freqs = listOf(note.freq) + note.chord
            val phases = DoubleArray(freqs.size)
            for (i in 0 until len) {
                if (pos + i >= mix.size) break
                val progress = i.toDouble() / len
                val bend = 1.0 + (note.glideTo / note.freq - 1.0) * progress
                var sample = 0.0
                for (k in freqs.indices) {
                    // slight detune per voice for a shimmering chorus
                    val f = freqs[k] * bend * (1.0 + 0.0015 * k)
                    phases[k] += twoPi * f / sampleRate
                    sample += voice(phases[k], timbre) * (if (k == 0) 1.0 else 0.6)
                }
                sample /= (1.0 + 0.6 * (freqs.size - 1)) * 1.6
                val env = min(1.0, i / attack) * exp(-decayRate * progress)
                val tremolo = if (timbre == Timbre.ALARM) 0.75 + 0.25 * sin(twoPi * 14.0 * i / sampleRate) else 1.0
                mix[pos + i] += (sample * env * tremolo * volume).toFloat()
            }
            pos += len + note.gapMs * sampleRate / 1000
        }
        if (echo) {
            // feedback delay = spacious "system hall" tail
            for (i in echoDelay until mix.size) {
                mix[i] += mix[i - echoDelay] * 0.38f
            }
        }
        val out = ShortArray(mix.size)
        for (i in mix.indices) {
            out[i] = (mix[i].coerceIn(-1f, 1f) * 32_000f).toInt().toShort()
        }
        return out
    }

    private suspend fun fallbackTone(harsh: Boolean, durationMs: Long) {
        try {
            val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            generator.startTone(
                if (harsh) ToneGenerator.TONE_CDMA_HIGH_L else ToneGenerator.TONE_PROP_ACK,
                durationMs.toInt().coerceIn(80, 1500)
            )
            delay(durationMs.coerceIn(80L, 1500L) + 50L)
            generator.release()
        } catch (e: Exception) {
            // ToneGenerator can fail on some devices; ignore.
        }
    }

    // ------------------------------------------------------------ Haptics

    private fun vibrate(timings: LongArray, amplitudes: IntArray) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            val effect = if (v.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            v.vibrate(effect)
        } catch (e: Exception) {
            // Some OEM builds throw on vibrate when the device is in certain power modes.
        }
    }
}

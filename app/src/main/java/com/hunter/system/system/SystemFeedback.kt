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

    private data class Note(val freq: Double, val ms: Int, val gapMs: Int = 0)

    // ------------------------------------------------------------ Public cues

    fun click() {
        play(listOf(Note(1760.0, 35)), volume = 0.18f)
        vibrate(longArrayOf(0, 12), intArrayOf(0, 90))
    }

    fun questComplete() {
        play(listOf(Note(987.77, 70, 10), Note(1318.51, 140)), volume = 0.35f)
        vibrate(longArrayOf(0, 30, 50, 40), intArrayOf(0, 160, 0, 220))
    }

    fun statAllocated() {
        play(listOf(Note(1318.51, 45, 5), Note(1567.98, 60)), volume = 0.25f)
        vibrate(longArrayOf(0, 15), intArrayOf(0, 140))
    }

    fun levelUp() {
        play(
            listOf(
                Note(523.25, 90, 15), Note(659.25, 90, 15),
                Note(783.99, 90, 15), Note(1046.50, 320)
            ),
            volume = 0.45f
        )
        vibrate(longArrayOf(0, 40, 60, 40, 60, 120), intArrayOf(0, 180, 0, 200, 0, 255))
    }

    fun dailyClear() {
        play(
            listOf(
                Note(783.99, 110, 20), Note(987.77, 110, 20), Note(1174.66, 110, 20),
                Note(1567.98, 220, 40), Note(1174.66, 90, 10), Note(1567.98, 420)
            ),
            volume = 0.5f
        )
        vibrate(longArrayOf(0, 60, 80, 60, 80, 220), intArrayOf(0, 200, 0, 220, 0, 255))
    }

    fun penaltyAlarm() {
        val notes = buildList {
            repeat(4) {
                add(Note(440.0, 160, 30))
                add(Note(311.13, 220, 60))
            }
        }
        play(notes, volume = 0.55f, harsh = true)
        vibrate(
            longArrayOf(0, 400, 150, 400, 150, 600),
            intArrayOf(0, 255, 0, 255, 0, 255)
        )
    }

    fun error() {
        play(listOf(Note(220.0, 120, 30), Note(196.0, 180)), volume = 0.35f, harsh = true)
        vibrate(longArrayOf(0, 80, 60, 80), intArrayOf(0, 200, 0, 200))
    }

    // ------------------------------------------------------------ Synthesis

    private fun play(notes: List<Note>, volume: Float, harsh: Boolean = false) {
        if (!soundEnabled || notes.isEmpty()) return
        scope.launch {
            val sampleRate = 44_100
            val samples = synthesize(notes, sampleRate, volume, harsh)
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

    private fun synthesize(notes: List<Note>, sampleRate: Int, volume: Float, harsh: Boolean): ShortArray {
        val total = notes.sumOf { (it.ms + it.gapMs) * sampleRate / 1000 }
        val buffer = ShortArray(total)
        var pos = 0
        for (note in notes) {
            val len = note.ms * sampleRate / 1000
            val attackSamples = sampleRate * 0.006
            for (i in 0 until len) {
                if (pos + i >= buffer.size) break
                val t = i.toDouble() / sampleRate
                val attack = min(1.0, i / attackSamples)
                val decay = exp(-3.2 * i / len)
                val w = 2.0 * PI * note.freq * t
                val wave = if (harsh) {
                    // Square-ish timbre for alarms
                    sin(w) + 0.33 * sin(3 * w) + 0.2 * sin(5 * w)
                } else {
                    // Bell / chime timbre
                    sin(w) + 0.35 * sin(2 * w) + 0.12 * sin(3 * w) + 0.05 * sin(4.2 * w)
                }
                val value = wave / 1.55 * attack * decay * volume
                buffer[pos + i] = (value * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
            pos += len + note.gapMs * sampleRate / 1000
        }
        return buffer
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

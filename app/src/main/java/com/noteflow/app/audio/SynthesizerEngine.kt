package com.noteflow.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Zero-dependency PCM synthesizer using Android AudioTrack.
 * Generates warm piano-like additive tones and crisp metronome clicks.
 */
@Singleton
class SynthesizerEngine @Inject constructor() {

    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playNotes(midiNotes: List<Int>, durationMs: Long) {
        if (midiNotes.isEmpty() || durationMs <= 0L) return
        scope.launch {
            val pcm = renderChordPcm(midiNotes, durationMs.coerceIn(60L, 4000L))
            playPcmBuffer(pcm)
        }
    }

    fun playMetronomeClick(isDownbeat: Boolean) {
        scope.launch {
            val freq = if (isDownbeat) 1200.0 else 880.0
            val pcm = renderClickPcm(freq, durationMs = 35L)
            playPcmBuffer(pcm)
        }
    }

    private fun renderChordPcm(midiNotes: List<Int>, durationMs: Long): ShortArray {
        val totalSamples = ((sampleRate * durationMs) / 1000L).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        val frequencies = midiNotes.map { midiToFrequency(it) }
        val gain = 0.55 / frequencies.size.coerceAtLeast(1)
        val attackSamples = (sampleRate * 0.012).toInt().coerceAtLeast(1)
        val releaseSamples = (sampleRate * 0.04).toInt().coerceAtLeast(1)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val envAttack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val envDecay = exp(-3.2 * t)
            val remaining = totalSamples - i
            val envRelease = if (remaining < releaseSamples) remaining.toDouble() / releaseSamples else 1.0
            val envelope = envAttack * envDecay * envRelease

            var sample = 0.0
            for (freq in frequencies) {
                val phase = 2.0 * PI * freq * t
                sample += 0.65 * sin(phase) +
                    0.25 * sin(2.0 * phase) +
                    0.10 * sin(3.0 * phase)
            }
            val scaled = (sample * gain * envelope * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = scaled.toShort()
        }
        return buffer
    }

    private fun renderClickPcm(frequency: Double, durationMs: Long): ShortArray {
        val totalSamples = ((sampleRate * durationMs) / 1000L).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-85.0 * t)
            val sample = sin(2.0 * PI * frequency * t) * env * 0.45
            buffer[i] = (sample * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        val byteCount = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(byteCount, minBuf))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L) / sampleRate + 25L
            Thread.sleep(sleepMs)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
    }

    private fun midiToFrequency(midi: Int): Double {
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }
}

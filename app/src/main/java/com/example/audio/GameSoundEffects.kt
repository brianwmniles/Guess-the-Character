package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes and plays gentle answer feedback sounds using Android's built-in [AudioTrack]:
 * - A soft, warm bell tone when the player selects the correct answer.
 * - A soft, muffled low thud when the player selects an incorrect answer.
 */
class GameSoundEffects {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeTrack: AudioTrack? = null

    private val softBellPcm: ShortArray by lazy {
        synthesizeSoftBell()
    }

    private val softThudPcm: ShortArray by lazy {
        synthesizeSoftThud()
    }

    fun playCorrectBell() {
        playPcm(softBellPcm, label = "soft bell")
    }

    fun playIncorrectThud() {
        playPcm(softThudPcm, label = "soft thud")
    }

    fun release() {
        stopCurrentTrack()
        scope.cancel()
    }

    private fun playPcm(pcm: ShortArray, label: String) {
        scope.launch {
            try {
                stopCurrentTrack()

                val bufferBytes = pcm.size * 2
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    track.release()
                    return@launch
                }

                activeTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()

                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 60L
                delay(durationMs)
                if (activeTrack === track) {
                    stopCurrentTrack()
                } else {
                    runCatching { track.release() }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to play $label sound: ${e.message}")
            }
        }
    }

    private fun stopCurrentTrack() {
        val current = activeTrack ?: return
        activeTrack = null
        runCatching {
            if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                current.stop()
            }
            current.release()
        }
    }

    /**
     * Synthesizes a soft, warm chime bell (A5 = 880 Hz with gentle bell overtones and smooth decay).
     */
    private fun synthesizeSoftBell(): ShortArray {
        val totalSeconds = 0.65
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val attackSamples = (0.006 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        val fundamentalHz = 880.0 // Warm A5 bell tone
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0

            // Bell partials: warm body + bright shimmer that settles quickly
            val body = 0.16 * exp(-6.0 * t) * sin(2.0 * PI * (fundamentalHz * 0.5) * t)
            val main = 1.00 * exp(-5.2 * t) * sin(2.0 * PI * fundamentalHz * t)
            val overtone2 = 0.30 * exp(-9.5 * t) * sin(2.0 * PI * (fundamentalHz * 2.0) * t)
            val overtone3 = 0.12 * exp(-16.0 * t) * sin(2.0 * PI * (fundamentalHz * 2.756) * t)

            mix[i] = attack * (body + main + overtone2 + overtone3)
        }

        return normalizeToPcm(mix, targetLevel = 0.42)
    }

    /**
     * Synthesizes a soft, cushioned low thud (gentle downward pitch drop from 140 Hz to 56 Hz).
     */
    private fun synthesizeSoftThud(): ShortArray {
        val totalSeconds = 0.20
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val attackSamples = (0.006 * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        var phase = 0.0
        var subPhase = 0.0
        val dt = 1.0 / SAMPLE_RATE

        for (i in 0 until totalSamples) {
            val t = i.toDouble() * dt
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0

            // Smooth pitch drop creates a natural cushioned thump rather than a harsh beep
            val freqHz = 56.0 + 84.0 * exp(-22.0 * t)
            phase += 2.0 * PI * freqHz * dt
            subPhase += 2.0 * PI * (freqHz * 1.5) * dt

            val body = sin(phase) * exp(-15.5 * t)
            val feltTap = 0.24 * sin(subPhase) * exp(-38.0 * t)

            mix[i] = attack * (body + feltTap)
        }

        return normalizeToPcm(mix, targetLevel = 0.46)
    }

    private fun normalizeToPcm(mix: DoubleArray, targetLevel: Double): ShortArray {
        val peak = mix.maxOfOrNull { abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        val scale = (Short.MAX_VALUE * targetLevel) / peak
        return ShortArray(mix.size) { i ->
            (mix[i] * scale).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    companion object {
        private const val TAG = "GameSoundEffects"
        private const val SAMPLE_RATE = 44_100
    }
}

package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    fun playSwap() {
        if (!enabled) return
        playToneSequence(listOf(Tone(440.0, 520.0, 45, 0.16)))
    }

    fun playInvalidSwap() {
        if (!enabled) return
        playToneSequence(listOf(Tone(240.0, 175.0, 95, 0.2)))
    }

    fun playMatch(combo: Int) {
        if (!enabled) return
        val semitones = (combo - 1).coerceIn(0, 10)
        val base = 523.25 * Math.pow(2.0, semitones / 12.0) // C5 ascending
        playToneSequence(
            listOf(
                Tone(base, base * 1.12, 65, 0.22),
                Tone(base * 1.25, base * 1.35, 95, 0.24),
            )
        )
    }

    fun playSpecialBlast() {
        if (!enabled) return
        playToneSequence(
            listOf(
                Tone(880.0, 220.0, 120, 0.26),
                Tone(1174.66, 659.25, 110, 0.18),
            )
        )
    }

    fun playBooster() {
        if (!enabled) return
        playToneSequence(
            listOf(
                Tone(587.33, 880.0, 70, 0.22),
                Tone(1046.5, 1318.5, 110, 0.22),
            )
        )
    }

    fun playVictory() {
        if (!enabled) return
        playToneSequence(
            listOf(
                Tone(523.25, 523.25, 95, 0.24),
                Tone(659.25, 659.25, 95, 0.24),
                Tone(783.99, 783.99, 100, 0.24),
                Tone(1046.5, 1046.5, 260, 0.28),
            )
        )
    }

    fun playOutOfMoves() {
        if (!enabled) return
        playToneSequence(
            listOf(
                Tone(392.0, 349.23, 140, 0.2),
                Tone(329.63, 261.63, 220, 0.22),
            )
        )
    }

    fun playButtonClick() {
        if (!enabled) return
        playToneSequence(listOf(Tone(680.0, 820.0, 35, 0.14)))
    }

    private data class Tone(
        val startFreq: Double,
        val endFreq: Double,
        val durationMs: Int,
        val volume: Double,
    )

    private fun playToneSequence(tones: List<Tone>) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
                val pcm = ShortArray(totalSamples)
                var offset = 0
                for (tone in tones) {
                    val count = (sampleRate * tone.durationMs) / 1000
                    var phase = 0.0
                    for (i in 0 until count) {
                        val t = i.toDouble() / count.coerceAtLeast(1)
                        val freq = tone.startFreq + (tone.endFreq - tone.startFreq) * t
                        phase += 2.0 * PI * freq / sampleRate
                        val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
                        val decay = exp(-3.2 * t)
                        val wave = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2)
                        val sample = (wave * attack * decay * tone.volume * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }

                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(maxOf(minBuffer, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (tones.sumOf { it.durationMs } + 60).toLong()
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            }
        }
    }
}

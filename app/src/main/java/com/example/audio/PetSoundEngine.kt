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

class PetSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isMuted: Boolean = false

    fun playHappyPurr() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(520.0, 680.0, 75, 0.25),
                ToneSpec(680.0, 880.0, 90, 0.25),
            )
        )
    }

    fun playEatChomp() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(360.0, 260.0, 55, 0.28),
                ToneSpec(420.0, 300.0, 55, 0.28),
                ToneSpec(520.0, 660.0, 75, 0.22),
            )
        )
    }

    fun playSleepLullaby() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(523.25, 523.25, 130, 0.18),
                ToneSpec(440.0, 392.0, 180, 0.16),
            )
        )
    }

    fun playWakeChime() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(440.0, 554.37, 90, 0.22),
                ToneSpec(659.25, 880.0, 120, 0.22),
            )
        )
    }

    fun playCoinDing() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(880.0, 1174.66, 95, 0.22),
            )
        )
    }

    fun playBubblePop() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(480.0, 960.0, 55, 0.22),
            )
        )
    }

    fun playSplashWater() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(620.0, 420.0, 65, 0.18),
                ToneSpec(760.0, 520.0, 75, 0.18),
                ToneSpec(900.0, 1180.0, 90, 0.20),
            )
        )
    }

    fun playOwSound() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(440.0, 220.0, 95, 0.28),
                ToneSpec(220.0, 160.0, 80, 0.22),
            )
        )
    }

    fun playWhooshFlight() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(300.0, 680.0, 120, 0.22),
                ToneSpec(680.0, 820.0, 100, 0.20),
            )
        )
    }

    fun playSlideWhoosh() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(640.0, 280.0, 150, 0.24),
            )
        )
    }

    fun playBounceBall() {
        if (isMuted) return
        playSequence(
            listOf(
                ToneSpec(360.0, 580.0, 70, 0.25),
            )
        )
    }

    private data class ToneSpec(
        val startFreq: Double,
        val endFreq: Double,
        val durationMs: Int,
        val volume: Double,
    )

    private fun playSequence(tones: List<ToneSpec>) {
        scope.launch {
            try {
                val sampleRate = 22050
                val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var offset = 0
                for (tone in tones) {
                    val count = (sampleRate * tone.durationMs) / 1000
                    var phase = 0.0
                    for (i in 0 until count) {
                        val t = i.toDouble() / count
                        val freq = tone.startFreq + (tone.endFreq - tone.startFreq) * t
                        phase += 2.0 * PI * freq / sampleRate
                        val envelope = sin(PI * t) * exp(-1.5 * t)
                        val sample = (sin(phase) * envelope * tone.volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val byteSize = maxOf(minBuf, pcm.size * 2)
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
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = tones.sumOf { it.durationMs }.toLong() + 60L
                kotlinx.coroutines.delay(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Audio playback is best-effort and must never crash gameplay.
            }
        }
    }
}

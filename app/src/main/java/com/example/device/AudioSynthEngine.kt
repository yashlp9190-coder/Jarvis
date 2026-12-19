package com.example.device

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SynthMode(val label: String) {
    NONE("Off"),
    SIREN("Safety Siren"),
    WHITE_NOISE("White Noise"),
    RAIN_NOISE("Soft Rain"),
    BROWN_NOISE("Deep Focus"),
    TONE_440("440Hz Tone"),
    DUST_EJECT("165Hz Speaker Clean")
}

class AudioSynthEngine {
    private var job: Job? = null
    @Volatile var activeMode: SynthMode = SynthMode.NONE
        private set
    @Volatile var volume: Float = 0.6f

    fun start(scope: CoroutineScope, mode: SynthMode, vol: Float = volume) {
        stop()
        if (mode == SynthMode.NONE) return
        activeMode = mode
        volume = vol.coerceIn(0.05f, 1f)
        val sampleRate = 22050
        val bufSamples = 2048

        job = scope.launch(Dispatchers.Default) {
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufSamples * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(if (mode == SynthMode.SIREN) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(minBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                activeMode = SynthMode.NONE
                return@launch
            }

            val pcm = ShortArray(bufSamples)
            var phase = 0.0
            var brown = 0.0
            var pink = 0.0
            var sirenPhase = 0.0

            try {
                track.play()
                while (isActive && activeMode == mode) {
                    val amp = (volume * 26000f)
                    for (i in pcm.indices) {
                        val sample = when (mode) {
                            SynthMode.WHITE_NOISE -> (Random.nextFloat() * 2f - 1f) * 0.45f
                            SynthMode.RAIN_NOISE -> {
                                val white = (Random.nextDouble() * 2.0 - 1.0)
                                pink = (pink * 0.92 + white * 0.08)
                                (pink * 0.85).toFloat()
                            }
                            SynthMode.BROWN_NOISE -> {
                                val white = (Random.nextDouble() * 2.0 - 1.0) * 0.04
                                brown = (brown + white).coerceIn(-1.0, 1.0)
                                (brown * 0.9).toFloat()
                            }
                            SynthMode.TONE_440 -> {
                                phase += 2.0 * PI * 440.0 / sampleRate
                                sin(phase).toFloat() * 0.55f
                            }
                            SynthMode.DUST_EJECT -> {
                                phase += 2.0 * PI * 165.0 / sampleRate
                                sin(phase).toFloat() * 0.85f
                            }
                            SynthMode.SIREN -> {
                                sirenPhase += 1.0 / sampleRate
                                val freq = 850.0 + 450.0 * sin(2.0 * PI * 1.4 * sirenPhase)
                                phase += 2.0 * PI * freq / sampleRate
                                sin(phase).toFloat() * 0.9f
                            }
                            SynthMode.NONE -> 0f
                        }
                        pcm[i] = (sample * amp).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
            } finally {
                try { track.stop() } catch (_: Exception) {}
                try { track.release() } catch (_: Exception) {}
            }
        }
    }

    fun stop() {
        activeMode = SynthMode.NONE
        job?.cancel()
        job = null
    }
}

package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.VehicleCategory
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure offline procedural AudioTrack synthesizer.
 * Generates dynamic engine rumble, upbeat background arcade loop, and crisp SFX with zero external assets.
 */
class AudioEngine {
    private val sampleRate = 22050
    @Volatile var musicVolume = 0.45f
    @Volatile var sfxVolume = 0.85f
    @Volatile private var engineActive = false
    @Volatile private var engineRpm = 0.15f
    @Volatile private var enginePitchBase = 68f
    @Volatile private var released = false

    private var loopThread: Thread? = null

    fun setEngineState(active: Boolean, rpm: Float, category: VehicleCategory) {
        engineActive = active
        engineRpm = rpm.coerceIn(0.1f, 1.3f)
        enginePitchBase = when (category) {
            VehicleCategory.MOTORBIKE -> 112f
            VehicleCategory.CAR -> 74f
            VehicleCategory.MONSTER_TRUCK -> 52f
        }
    }

    fun startLoop() {
        if (loopThread != null || released) return
        loopThread = thread(isDaemon = true, name = "ZeeLuxAudioLoop") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            val chunkSize = 1024
            val buffer = ShortArray(chunkSize)
            var enginePhase = 0.0
            var musicSampleIdx = 0L

            // Cheerful upbeat arcade bass + arpeggio melody (C major pentatonic energy!)
            val bassNotes = floatArrayOf(130.81f, 130.81f, 164.81f, 146.83f, 174.61f, 174.61f, 196.0f, 146.83f)
            val leadNotes = floatArrayOf(
                523.25f, 659.25f, 783.99f, 659.25f,
                587.33f, 659.25f, 783.99f, 1046.50f,
                698.46f, 880.00f, 783.99f, 659.25f,
                587.33f, 523.25f, 587.33f, 392.00f
            )
            val samplesPerBeat = (sampleRate * 0.24f).toLong()

            runCatching { track.play() }
            while (!released) {
                val mv = musicVolume
                val ev = if (engineActive) sfxVolume else 0f
                val rpmNow = engineRpm
                val pitchBase = enginePitchBase

                for (i in 0 until chunkSize) {
                    var mix = 0f

                    // Engine hum synthesized from fundamental + gritty 2nd/3rd harmonics
                    if (ev > 0.01f) {
                        val freq = pitchBase * (0.85f + rpmNow * 1.45f)
                        enginePhase += (2.0 * PI * freq) / sampleRate
                        val s1 = sin(enginePhase).toFloat()
                        val s2 = sin(enginePhase * 2.02).toFloat() * 0.45f
                        val s3 = sin(enginePhase * 3.05).toFloat() * 0.22f
                        mix += (s1 + s2 + s3) * 0.14f * ev
                    }

                    // Background music loop
                    if (mv > 0.01f) {
                        val beat = (musicSampleIdx / samplesPerBeat)
                        val beatFrac = (musicSampleIdx % samplesPerBeat).toFloat() / samplesPerBeat
                        val env = (1f - beatFrac).coerceIn(0f, 1f) * 0.85f
                        val leadFreq = leadNotes[(beat % leadNotes.size).toInt()]
                        val bassFreq = bassNotes[((beat / 2) % bassNotes.size).toInt()]
                        val t = musicSampleIdx.toDouble() / sampleRate
                        val lead = sin(2.0 * PI * leadFreq * t).toFloat() * env * 0.075f
                        val bass = (if (sin(2.0 * PI * bassFreq * t) > 0) 1f else -1f) * (1f - beatFrac * 0.5f) * 0.032f
                        mix += (lead + bass) * mv
                        musicSampleIdx++
                    }

                    buffer[i] = (mix.coerceIn(-0.95f, 0.95f) * 32767f).toInt().toShort()
                }
                val written = runCatching { track.write(buffer, 0, chunkSize) }.getOrDefault(-1)
                if (written < 0) break
            }

            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun playCoin() = playToneSequence(floatArrayOf(987.7f, 1318.5f), 55, 0.25f)

    fun playFuel() = playToneSequence(floatArrayOf(392f, 523.2f, 659.2f, 784f), 65, 0.28f)

    fun playJump() = playSweep(220f, 520f, 130, 0.18f)

    fun playLand() = playSweep(140f, 48f, 120, 0.30f)

    fun playFlip() = playToneSequence(floatArrayOf(587.3f, 783.9f, 987.7f, 1174.6f), 70, 0.30f)

    fun playButton() = playSweep(520f, 680f, 45, 0.16f)

    fun playUpgrade() = playToneSequence(floatArrayOf(523.2f, 659.2f, 784f, 1046.5f), 65, 0.28f)

    fun playVictory() = playToneSequence(floatArrayOf(523.2f, 659.2f, 783.9f, 1046.5f, 783.9f, 1046.5f), 110, 0.32f)

    fun playCrash() {
        val vol = sfxVolume
        if (vol <= 0.01f || released) return
        thread(isDaemon = true) {
            val count = (sampleRate * 0.28f).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val env = (1f - i.toFloat() / count)
                val noise = (Random.nextFloat() * 2f - 1f) * 0.65f
                val boom = sin(2.0 * PI * (120.0 - 80.0 * i / count) * i / sampleRate).toFloat() * 0.5f
                samples[i] = ((noise + boom) * env * 0.45f * vol * 32767f).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcmOneShot(samples)
        }
    }

    private fun playToneSequence(freqs: FloatArray, noteMs: Int, gain: Float) {
        val vol = sfxVolume
        if (vol <= 0.01f || released) return
        thread(isDaemon = true) {
            val noteSamples = (sampleRate * noteMs / 1000f).toInt()
            val samples = ShortArray(noteSamples * freqs.size)
            for (n in freqs.indices) {
                val f = freqs[n]
                for (i in 0 until noteSamples) {
                    val env = (1f - i.toFloat() / noteSamples * 0.65f)
                    val s = sin(2.0 * PI * f * i / sampleRate).toFloat()
                    samples[n * noteSamples + i] = (s * env * gain * vol * 32767f).toInt().toShort()
                }
            }
            playPcmOneShot(samples)
        }
    }

    private fun playSweep(startFreq: Float, endFreq: Float, durationMs: Int, gain: Float) {
        val vol = sfxVolume
        if (vol <= 0.01f || released) return
        thread(isDaemon = true) {
            val count = (sampleRate * durationMs / 1000f).toInt()
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = startFreq + (endFreq - startFreq) * t
                phase += (2.0 * PI * freq) / sampleRate
                val env = (1f - t)
                samples[i] = (sin(phase).toFloat() * env * gain * vol * 32767f).toInt().toShort()
            }
            playPcmOneShot(samples)
        }
    }

    private fun playPcmOneShot(samples: ShortArray) {
        val byteSize = samples.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        }
    }

    fun release() {
        released = true
        engineActive = false
        loopThread = null
    }
}

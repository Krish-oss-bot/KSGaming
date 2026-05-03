package com.krishna.ksgaming

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates short sound effects on the fly with AudioTrack so the app needs
 * no binary assets. All clips are mono, 16-bit PCM at 44.1 kHz.
 */
class SoundFx {

    private val sampleRate = 44100
    private val executor = Executors.newSingleThreadExecutor()

    private val whoosh: ShortArray by lazy { buildWhoosh(durationMs = 1500) }
    private val click: ShortArray by lazy { buildClick() }
    private val ding: ShortArray by lazy { buildDing() }

    fun playWhoosh() = play(whoosh)
    fun playClick() = play(click)
    fun playDing() = play(ding)

    fun release() {
        executor.shutdownNow()
    }

    private fun play(samples: ShortArray) {
        executor.execute {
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object :
                AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack) {
                    runCatching { t.stop() }
                    runCatching { t.release() }
                }
                override fun onPeriodicNotification(t: AudioTrack) {}
            })
            track.play()
        }
    }

    /** Spinning bottle: filtered noise pulses that slow down + fade out. */
    private fun buildWhoosh(durationMs: Int): ShortArray {
        val total = sampleRate * durationMs / 1000
        val out = ShortArray(total)
        val rng = Random(42)
        var prev = 0.0
        for (i in 0 until total) {
            val t = i.toDouble() / total
            // Volume envelope: fast attack, decelerating decay (mirrors the bottle).
            val envelope = (1.0 - t).let { it * it }
            // Rotation rate slows from ~14 Hz to ~2 Hz (gives a "scrape" pulse).
            val rotationHz = 14.0 - 12.0 * t
            val pulse = 0.5 + 0.5 * sin(2 * PI * rotationHz * t * (durationMs / 1000.0))
            // Low-passed white noise.
            val white = rng.nextDouble(-1.0, 1.0)
            val lowpassed = prev + 0.18 * (white - prev)
            prev = lowpassed
            val sample = lowpassed * pulse * envelope * 0.55
            out[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    /** Quick UI click: short high-pitched blip. */
    private fun buildClick(): ShortArray {
        val durationMs = 70
        val total = sampleRate * durationMs / 1000
        val out = ShortArray(total)
        val freq = 1200.0
        for (i in 0 until total) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 60)
            val sample = sin(2 * PI * freq * t) * envelope * 0.4
            out[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    /** Reveal "ding": two-note chime with exponential decay. */
    private fun buildDing(): ShortArray {
        val durationMs = 600
        val total = sampleRate * durationMs / 1000
        val out = ShortArray(total)
        val f1 = 880.0
        val f2 = 1320.0
        for (i in 0 until total) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 4.5)
            val sample = (sin(2 * PI * f1 * t) + 0.6 * sin(2 * PI * f2 * t)) * envelope * 0.35
            out[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }
}

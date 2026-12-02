package me.zakharenka.sudoku.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.AudioTrack.MODE_STATIC
import android.media.AudioTrack.WRITE_BLOCKING
import android.media.AudioTrack.Builder
import android.media.AudioManager
import android.content.Context
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Produces a short, dry mechanical key clack (transient noise + damped body),
 * not a tonal beep. Track gain is set to full; device media volume still applies.
 */
internal class KeyClickPlayer(context: Context) {
    private val sample = createClickSample()
    private val tracks = Array(3) { createTrack() }
    private var nextTrack = 0

    private fun createTrack(): AudioTrack {
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        return Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(sample.size * 2)
            .setTransferMode(MODE_STATIC)
            .build()
            .also { track ->
                track.setVolume(1.0f)
                track.write(sample, 0, sample.size, WRITE_BLOCKING)
            }
    }

    @Synchronized
    fun play() {
        val track = tracks[nextTrack]
        nextTrack = (nextTrack + 1) % tracks.size
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
            track.flush()
            track.setPlaybackHeadPosition(0)
            track.play()
        }
    }

    fun release() {
        tracks.forEach { runCatching { it.release() } }
    }

    private fun createClickSample(): ShortArray {
        val count = (SAMPLE_RATE * DURATION_SECONDS).toInt()
        val result = ShortArray(count)
        var seed = 0x13579BDF
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            // Deterministic noise makes a sharp plastic contact, with a brief
            // low-frequency body and a very short high-frequency tick.
            seed = seed * 1_664_525 + 1_013_904_223
            val noise = ((seed ushr 8) and 0xFFFF) / 32767.5 - 1.0
            val transient = noise * exp(-t / 0.0045)
            val body = 0.24 * sin(2.0 * PI * 185.0 * t) * exp(-t / 0.018)
            val tick = 0.12 * sin(2.0 * PI * 2300.0 * t) * exp(-t / 0.0022)
            val value = (transient * 0.72 + body + tick).coerceIn(-0.95, 0.95)
            result[i] = (value * Short.MAX_VALUE).toInt().toShort()
        }
        return result
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val DURATION_SECONDS = 0.045
    }
}

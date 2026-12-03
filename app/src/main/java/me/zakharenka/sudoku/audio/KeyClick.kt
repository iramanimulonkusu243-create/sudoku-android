package me.zakharenka.sudoku.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * A short keyboard-like click synthesised in memory, so no sound file is needed
 * and it plays even when the system "touch sounds" option is off.
 */
class KeyClick {
    private var track: AudioTrack? = null
    private var failed = false

    private fun build(): AudioTrack? = try {
        val rate = 22_050
        val frames = rate * 45 / 1000
        val pcm = ShortArray(frames) { i ->
            val t = i / rate.toDouble()
            val wave = sin(2 * PI * 1500 * t) + 0.4 * sin(2 * PI * 3000 * t)
            (wave * exp(-t * 90) * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(frames * 2)
            .build()
            .also { it.write(pcm, 0, frames) }
    } catch (_: Exception) {
        null
    }

    fun play() {
        if (failed) return
        val current = track ?: build().also { track = it }
        if (current == null) {
            failed = true
            return
        }
        try {
            current.stop()
            current.reloadStaticData()
            current.play()
        } catch (_: Exception) {
            // A missing click must never break the game.
        }
    }

    fun release() {
        try {
            track?.release()
        } catch (_: Exception) {
        }
        track = null
    }
}

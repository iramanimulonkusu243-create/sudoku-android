package me.zakharenka.sudoku.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.data.SettingsStore

/** Every sound effect of the game; each one is an optional short local file in res/raw. */
enum class Sfx(val raw: String, val gain: Float, val minGapMs: Long = 60) {
    CLICK("sfx_click", 0.55f),
    CORRECT("sfx_correct", 0.8f),
    ERROR("sfx_error", 0.7f),
    VICTORY("sfx_victory", 0.9f, 400),
    STARS("sfx_stars", 0.8f, 400),
    TIMER_WARNING("sfx_timer_warning", 0.6f, 1000),
    HINT("sfx_hint", 0.7f),
    ERASE("sfx_erase", 0.6f),
    UNDO("sfx_undo", 0.65f),
    REDO("sfx_redo", 0.65f),
    PAUSE("sfx_pause", 0.65f, 250),
    RESUME("sfx_resume", 0.75f, 250),
    OPEN("sfx_open", 0.5f, 150),
    CLOSE("sfx_close", 0.5f, 150),
    UNLOCK("sfx_unlock", 0.85f, 400),
    NEW_RECORD("sfx_record", 0.9f, 400),
    DAILY_COMPLETE("sfx_daily_complete", 0.95f, 400),
    WHEEL_START("sfx_wheel_start", 0.75f, 400),
    WHEEL_TICK("sfx_wheel_tick", 0.6f, 25),
    WHEEL_RESULT("sfx_wheel_result", 0.9f, 400),
}

/** One ambient track per area of the app. [raw] is looked up by name so the files are optional. */
enum class MusicScene(val raw: String, val baseVolume: Float) {
    MENU("music_menu", 0.38f),
    GAME("music_game", 0.22f),
    DAILY("music_daily", 0.32f),
}

val LocalGameAudio = staticCompositionLocalOf<GameAudio?> { null }

/**
 * Sound effects (SoundPool, preloaded) and ambient music (MediaPlayer with cross-fades).
 * Effects and music have independent switches and volumes, saved in [SettingsStore].
 * Nothing here ever influences game results: callers only report what already happened.
 */
class GameAudio(private val context: Context, private val settings: SettingsStore) {
    var sfxEnabled by mutableStateOf(settings.sfxEnabled)
        private set
    var sfxVolume by mutableIntStateOf(settings.sfxVolume)
        private set
    var musicEnabled by mutableStateOf(settings.musicEnabled)
        private set
    var musicVolume by mutableIntStateOf(settings.musicVolume)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val soundIds = HashMap<Sfx, Int>()
    private val loaded = HashSet<Int>()
    private val lastPlayed = HashMap<Sfx, Long>()

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) loaded += id
        }
        Sfx.entries.forEach { effect ->
            try {
                // Files are looked up by name so the effects are optional: a missing file is skipped.
                val resId = context.resources.getIdentifier(effect.raw, "raw", context.packageName)
                if (resId != 0) soundIds[effect] = pool.load(context, resId, 1)
            } catch (_: Exception) {
                // A missing file must never break the game.
            }
        }
    }

    fun play(effect: Sfx) {
        if (!sfxEnabled || sfxVolume <= 0) return
        val id = soundIds[effect] ?: return
        if (id !in loaded) return
        val now = SystemClock.elapsedRealtime()
        val last = lastPlayed[effect]
        if (last != null && now - last < effect.minGapMs) return
        lastPlayed[effect] = now
        val volume = (sfxVolume / 100f) * effect.gain
        try {
            pool.play(id, volume, volume, 1, 0, 1f)
        } catch (_: Exception) {
        }
    }

    fun updateSfxEnabled(enabled: Boolean) {
        sfxEnabled = enabled
        settings.sfxEnabled = enabled
    }

    fun updateSfxVolume(percent: Int) {
        sfxVolume = percent.coerceIn(0, 100)
        settings.sfxVolume = sfxVolume
    }

    fun updateMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        settings.musicEnabled = enabled
        applyMusic()
    }

    fun updateMusicVolume(percent: Int) {
        musicVolume = percent.coerceIn(0, 100)
        settings.musicVolume = musicVolume
        slots.forEach { it.applyVolume() }
    }

    // ---- Music -------------------------------------------------------------------------

    private inner class Slot(val scene: MusicScene, val player: MediaPlayer) {
        var gain = 0f
        var targetGain = 1f
        var fade: Job? = null
        var retiring = false

        fun applyVolume() {
            val v = (gain * scene.baseVolume * (musicVolume / 100f)).coerceIn(0f, 1f)
            try {
                player.setVolume(v, v)
            } catch (_: Exception) {
            }
        }

        fun fadeTo(target: Float, durationMs: Long, onDone: () -> Unit = {}) {
            targetGain = target
            fade?.cancel()
            val from = gain
            fade = scope.launch {
                val steps = (durationMs / STEP_MS).toInt().coerceAtLeast(1)
                for (i in 1..steps) {
                    gain = from + (target - from) * i / steps
                    applyVolume()
                    delay(STEP_MS)
                }
                gain = target
                applyVolume()
                onDone()
            }
        }

        fun release() {
            fade?.cancel()
            try {
                player.stop()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    private val slots = ArrayList<Slot>()
    private var desiredScene: MusicScene? = null
    private var ducked = false
    private var inForeground = true

    /** Which area of the app is on screen, and whether the game is paused (music is lowered). */
    fun setScene(scene: MusicScene?, duck: Boolean = false) {
        desiredScene = scene
        ducked = duck
        applyMusic()
    }

    fun onAppBackground() {
        inForeground = false
        slots.forEach {
            try {
                if (it.player.isPlaying) it.player.pause()
            } catch (_: Exception) {
            }
        }
    }

    fun onAppForeground() {
        inForeground = true
        applyMusic()
    }

    private fun applyMusic() {
        val wanted = if (musicEnabled && inForeground) desiredScene else null
        val duckGain = if (ducked) DUCKED_GAIN else 1f

        // Fade out whatever is not wanted, one track at a time stays active.
        slots.filter { it.scene != wanted && !it.retiring }.forEach { slot ->
            slot.retiring = true
            slot.fadeTo(0f, FADE_MS) {
                slots.remove(slot)
                slot.release()
            }
        }

        if (wanted == null) return
        val existing = slots.firstOrNull { it.scene == wanted && !it.retiring }
        if (existing != null) {
            try {
                if (!existing.player.isPlaying) existing.player.start()
            } catch (_: Exception) {
            }
            existing.fadeTo(duckGain, DUCK_MS)
            return
        }

        val resId = context.resources.getIdentifier(wanted.raw, "raw", context.packageName)
        if (resId == 0) return // no file shipped for this scene yet
        val player = try {
            MediaPlayer.create(context, resId)
        } catch (_: Exception) {
            null
        } ?: return
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            player.isLooping = true
            val slot = Slot(wanted, player)
            slots += slot
            slot.applyVolume()
            player.start()
            slot.fadeTo(duckGain, FADE_MS)
        } catch (_: Exception) {
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        slots.toList().forEach { it.release() }
        slots.clear()
        scope.cancel()
        try {
            pool.release()
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val FADE_MS = 800L
        const val DUCK_MS = 400L
        const val STEP_MS = 40L
        const val DUCKED_GAIN = 0.3f
    }
}

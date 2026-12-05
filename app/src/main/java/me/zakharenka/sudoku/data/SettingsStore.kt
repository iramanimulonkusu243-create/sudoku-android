package me.zakharenka.sudoku.data

import android.content.Context
import androidx.core.content.edit

/**
 * Only global settings live in SharedPreferences. Records, the current game and
 * the history are stored in sudoku_data.json by [SudokuDataStore].
 */
class SettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    var notesMode: Boolean
        get() = preferences.getBoolean(NOTES_MODE_KEY, false)
        set(value) {
            preferences.edit { putBoolean(NOTES_MODE_KEY, value) }
        }

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(preferences.getString(THEME_MODE_KEY, null))
        set(value) {
            preferences.edit { putString(THEME_MODE_KEY, value.key) }
        }

    var romanNumerals: Boolean
        get() = preferences.getBoolean(ROMAN_NUMERALS_KEY, false)
        set(value) {
            preferences.edit { putBoolean(ROMAN_NUMERALS_KEY, value) }
        }

    var victoryCelebrations: Boolean
        get() = preferences.getBoolean(VICTORY_CELEBRATIONS_KEY, true)
        set(value) {
            preferences.edit { putBoolean(VICTORY_CELEBRATIONS_KEY, value) }
        }

    var keypadSoundEnabled: Boolean
        get() = preferences.getBoolean(KEYPAD_SOUND_KEY, true)
        set(value) {
            preferences.edit { putBoolean(KEYPAD_SOUND_KEY, value) }
        }

    var sameHighlight: Boolean
        get() = preferences.getBoolean(SAME_HIGHLIGHT_KEY, true)
        set(value) {
            preferences.edit { putBoolean(SAME_HIGHLIGHT_KEY, value) }
        }

    var showErrors: Boolean
        get() = preferences.getBoolean(SHOW_ERRORS_KEY, true)
        set(value) {
            preferences.edit { putBoolean(SHOW_ERRORS_KEY, value) }
        }

    var sfxEnabled: Boolean
        get() = preferences.getBoolean(SFX_ENABLED_KEY, true)
        set(value) {
            preferences.edit { putBoolean(SFX_ENABLED_KEY, value) }
        }

    /** Sound-effect volume in percent (default 65). */
    var sfxVolume: Int
        get() = preferences.getInt(SFX_VOLUME_KEY, 65).coerceIn(0, 100)
        set(value) {
            preferences.edit { putInt(SFX_VOLUME_KEY, value.coerceIn(0, 100)) }
        }

    var musicEnabled: Boolean
        get() = preferences.getBoolean(MUSIC_ENABLED_KEY, false)
        set(value) {
            preferences.edit { putBoolean(MUSIC_ENABLED_KEY, value) }
        }

    /** Music volume in percent (default 70, scaled again by each track's recommended level). */
    var musicVolume: Int
        get() = preferences.getInt(MUSIC_VOLUME_KEY, 70).coerceIn(0, 100)
        set(value) {
            preferences.edit { putInt(MUSIC_VOLUME_KEY, value.coerceIn(0, 100)) }
        }

    private companion object {
        const val SFX_ENABLED_KEY = "sfx_enabled"
        const val SFX_VOLUME_KEY = "sfx_volume"
        const val MUSIC_ENABLED_KEY = "music_enabled"
        const val MUSIC_VOLUME_KEY = "music_volume"
        const val PREFERENCES = "sudoku"
        const val NOTES_MODE_KEY = "notes_mode"
        const val THEME_MODE_KEY = "theme_mode"
        const val SAME_HIGHLIGHT_KEY = "same_highlight"
        const val KEYPAD_SOUND_KEY = "keypad_sound_enabled"
        const val VICTORY_CELEBRATIONS_KEY = "victory_celebrations"
        const val ROMAN_NUMERALS_KEY = "roman_numerals"
        const val SHOW_ERRORS_KEY = "show_errors"
    }
}

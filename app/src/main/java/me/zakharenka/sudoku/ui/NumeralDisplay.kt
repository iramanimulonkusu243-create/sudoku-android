package me.zakharenka.sudoku.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Controls the visual representation of Sudoku values 1–9 throughout the game. */
internal val LocalRomanNumerals = staticCompositionLocalOf { false }

internal fun sudokuDigit(value: Int, romanNumerals: Boolean): String {
    if (!romanNumerals) return value.toString()
    return when (value) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        4 -> "IV"
        5 -> "V"
        6 -> "VI"
        7 -> "VII"
        8 -> "VIII"
        9 -> "IX"
        else -> value.toString()
    }
}

package me.zakharenka.sudoku.ui

import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.Difficulty

internal fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.EXPERT -> R.string.difficulty_expert
    Difficulty.NIGHTMARE -> R.string.difficulty_nightmare
}

internal fun Difficulty.noteRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy_note
    Difficulty.MEDIUM -> R.string.difficulty_medium_note
    Difficulty.HARD -> R.string.difficulty_hard_note
    Difficulty.EXPERT -> R.string.difficulty_expert_note
    Difficulty.NIGHTMARE -> R.string.difficulty_nightmare_note
}

/** Short label used by the statistics tabs. */
internal fun Difficulty.tabRes(): Int = when (this) {
    Difficulty.EASY -> R.string.level_tab_easy
    Difficulty.MEDIUM -> R.string.level_tab_medium
    Difficulty.HARD -> R.string.level_tab_hard
    Difficulty.EXPERT -> R.string.level_tab_expert
    Difficulty.NIGHTMARE -> R.string.level_tab_nightmare
}

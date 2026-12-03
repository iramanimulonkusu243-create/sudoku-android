package me.zakharenka.sudoku.game

/** Star and point rewards are based only on counted mistakes, never on elapsed time. */
object StarRating {
    const val MAX_STARS = 3

    fun starsForErrors(errors: Int): Int = when {
        errors <= 0 -> 3
        errors == 1 -> 2
        errors == 2 -> 1
        else -> 0
    }
}

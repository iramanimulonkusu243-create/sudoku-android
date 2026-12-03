package me.zakharenka.sudoku.game

/** Stars earned for a solved game: 3 within 5 minutes, 2 within 7.5 minutes, 1 within 10 minutes. */
object StarRating {
    const val MAX_STARS = 3

    fun starsFor(elapsedSeconds: Long): Int = when {
        elapsedSeconds <= 300 -> 3
        elapsedSeconds <= 450 -> 2
        elapsedSeconds <= 600 -> 1
        else -> 0
    }
}

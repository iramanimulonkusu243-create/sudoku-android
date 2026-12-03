package me.zakharenka.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Test

class StarRatingTest {
    @Test
    fun thresholdsAreInclusive() {
        assertEquals(3, StarRating.starsFor(0))
        assertEquals(3, StarRating.starsFor(300))
        assertEquals(2, StarRating.starsFor(301))
        assertEquals(2, StarRating.starsFor(450))
        assertEquals(1, StarRating.starsFor(451))
        assertEquals(1, StarRating.starsFor(600))
        assertEquals(0, StarRating.starsFor(601))
    }
}

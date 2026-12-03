package me.zakharenka.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Test

class StarRatingTest {
    @Test
    fun starsDependOnMistakeCountOnly() {
        assertEquals(3, StarRating.starsForErrors(0))
        assertEquals(2, StarRating.starsForErrors(1))
        assertEquals(1, StarRating.starsForErrors(2))
        assertEquals(0, StarRating.starsForErrors(3))
        assertEquals(0, StarRating.starsForErrors(10))
    }
}

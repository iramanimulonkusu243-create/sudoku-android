package me.zakharenka.sudoku.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HintEngineTest {
    private fun peers(i: Int): Set<Int> {
        val r = i / 9
        val c = i % 9
        val box = (r / 3 * 3 until r / 3 * 3 + 3).flatMap { rr -> (c / 3 * 3 until c / 3 * 3 + 3).map { rr * 9 + it } }
        return ((0 until 9).map { r * 9 + it } + (0 until 9).map { it * 9 + c } + box).toSet() - i
    }

    @Test
    fun everyHintIsATrueDeduction() {
        val generator = SudokuGenerator(Random(11))
        Difficulty.entries.forEach { difficulty ->
            repeat(5) {
                val g = generator.generate(difficulty)
                val known = g.puzzle.copyOf()
                var guard = 0
                while (guard++ < 81) {
                    val plan = HintEngine.find(known) ?: break
                    // The deduced digit is the real solution digit of an empty cell.
                    assertEquals(0, known[plan.target])
                    assertEquals(g.solution[plan.target], plan.number)
                    assertEquals(9, plan.regionCells.size)
                    // No cross is ever wrong: the digit really cannot go in an eliminated cell.
                    plan.eliminated.forEach { cell ->
                        assertEquals(0, known[cell])
                        assertTrue(
                            "cross on a possible cell",
                            peers(cell).any { known[it] == plan.number },
                        )
                    }
                    if (plan.kind == HintKind.HIDDEN_SINGLE) {
                        assertFalse(plan.regionCells.any { known[it] == plan.number })
                    }
                    known[plan.target] = plan.number
                }
            }
        }
    }

    @Test
    fun lastCellInARowIsFoundFirst() {
        val solution = SudokuGenerator(Random(3)).generateSolved()
        val known = solution.copyOf()
        known[4] = 0 // single missing cell in row 0
        val plan = HintEngine.find(known)
        assertNotNull(plan)
        plan!!
        assertEquals(HintKind.LAST_CELL, plan.kind)
        assertEquals(4, plan.target)
        assertEquals(solution[4], plan.number)
    }
}

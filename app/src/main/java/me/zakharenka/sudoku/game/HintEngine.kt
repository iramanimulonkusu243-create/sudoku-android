package me.zakharenka.sudoku.game

enum class HintRegion { ROW, COLUMN, BOX }

enum class HintKind {
    /** A row, column or box has only one empty cell left. */
    LAST_CELL,

    /** A digit fits in one single cell of a row, column or box. */
    HIDDEN_SINGLE,

    /** A cell has only one digit left that its row, column and box allow. */
    NAKED_SINGLE,
}

/**
 * One genuine logical deduction, computed once and shown in three stages.
 *
 * @property target cell that receives [number]
 * @property regionCells the nine cells of the explained row, column or box
 * @property eliminated empty cells of the region where [number] is impossible (gray crosses)
 * @property blockers for a naked single: cells holding the digits that rule the others out
 */
data class HintPlan(
    val kind: HintKind,
    val target: Int,
    val number: Int,
    val region: HintRegion,
    val regionCells: List<Int>,
    val eliminated: List<Int>,
    val blockers: List<Int>,
)

object HintEngine {
    private fun rowCells(r: Int) = List(9) { r * 9 + it }
    private fun colCells(c: Int) = List(9) { it * 9 + c }
    private fun boxCells(b: Int) = List(9) { (b / 3 * 3 + it / 3) * 9 + b % 3 * 3 + it % 3 }

    private fun units(): List<Pair<HintRegion, List<Int>>> =
        (0 until 9).map { HintRegion.ROW to rowCells(it) } +
            (0 until 9).map { HintRegion.COLUMN to colCells(it) } +
            (0 until 9).map { HintRegion.BOX to boxCells(it) }

    private fun peers(index: Int): Set<Int> {
        val r = index / 9
        val c = index % 9
        return (rowCells(r) + colCells(c) + boxCells(r / 3 * 3 + c / 3)).toSet() - index
    }

    /**
     * [known] holds the correctly placed digits (0 for an empty or wrong cell). Returns the most
     * understandable deduction, or null when only advanced techniques would help. A [preferred]
     * cell wins when it is itself the target of an equally simple deduction.
     */
    fun find(known: IntArray, preferred: Int? = null): HintPlan? {
        require(known.size == 81)
        val candidates = Array(81) { index ->
            if (known[index] != 0) {
                emptySet()
            } else {
                val used = peers(index).map { known[it] }.filter { it != 0 }.toSet()
                (1..9).toSet() - used
            }
        }
        val plans = ArrayList<Pair<Int, HintPlan>>() // rank, plan

        for ((region, cells) in units()) {
            val empties = cells.filter { known[it] == 0 }
            if (empties.isEmpty()) continue
            val rank = region.ordinal

            if (empties.size == 1) {
                val target = empties.first()
                val number = candidates[target].singleOrNull() ?: continue
                plans += (rank) to HintPlan(HintKind.LAST_CELL, target, number, region, cells, emptyList(), emptyList())
                continue
            }

            for (number in 1..9) {
                if (cells.any { known[it] == number }) continue
                val spots = empties.filter { number in candidates[it] }
                if (spots.size != 1) continue
                val others = empties - spots.first()
                plans += (10 + empties.size * 3 + rank) to HintPlan(
                    HintKind.HIDDEN_SINGLE, spots.first(), number, region, cells, others, emptyList(),
                )
            }
        }

        for (index in 0 until 81) {
            val number = candidates[index].singleOrNull() ?: continue
            val r = index / 9
            val c = index % 9
            val blockers = (1..9).filter { it != number }.mapNotNull { digit ->
                peers(index).firstOrNull { known[it] == digit }
            }
            plans += 100 to HintPlan(
                HintKind.NAKED_SINGLE, index, number, HintRegion.BOX,
                boxCells(r / 3 * 3 + c / 3), emptyList(), blockers,
            )
        }

        return plans.minWithOrNull(
            compareBy<Pair<Int, HintPlan>>({ it.first }, { if (it.second.target == preferred) 0 else 1 }),
        )?.second
    }
}

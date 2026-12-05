package me.zakharenka.sudoku.game

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyAndStatsTest {
    private val zone = ZoneId.of("Africa/Bujumbura")
    private val solution = SudokuGenerator(kotlin.random.Random(3)).generateSolved()

    private fun game(
        id: String,
        difficulty: Difficulty = Difficulty.EASY,
        createdAt: Long = 0,
        solved: Boolean = false,
        errors: Int = 0,
        seconds: Long = 100,
        daily: Long? = null,
        solvedAt: Long? = null,
    ): GameRecord {
        val puzzle = solution.copyOf().also { it[0] = 0 }
        return GameRecord(
            id = id,
            difficulty = difficulty,
            showErrors = true,
            errors = errors,
            puzzle = puzzle,
            solution = solution,
            values = if (solved) solution else puzzle,
            notes = emptyMap(),
            hintsUsed = 0,
            elapsedSeconds = seconds,
            createdAt = createdAt,
            updatedAt = createdAt,
            solvedAt = if (solved) (solvedAt ?: createdAt) else null,
            dailyEpochDay = daily,
        )
    }

    private fun millisOf(day: Long): Long =
        LocalDate.ofEpochDay(day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun dailyPuzzleIsDeterministicAndLevelsDiffer() {
        val day = 20_000L
        val a = DailyChallenge.generate(day)
        val b = DailyChallenge.generate(day)
        assertArrayEquals(a.puzzle, b.puzzle)
        assertArrayEquals(a.solution, b.solution)
        (0L..20L).forEach { d ->
            assertNotEquals(DailyChallenge.difficultyFor(d), DailyChallenge.difficultyFor(d + 1))
        }
        assertEquals(Difficulty.entries.toSet(), (0L..4L).map { DailyChallenge.difficultyFor(it) }.toSet())
    }

    @Test
    fun chosenLevelChangesTheNumberOfClues() {
        val day = 20_000L
        val easy = DailyChallenge.generate(day, Difficulty.EASY)
        val hard = DailyChallenge.generate(day, Difficulty.HARD)
        assertTrue(easy.puzzle.count { it != 0 } > hard.puzzle.count { it != 0 })
    }

    @Test
    fun differentDaysGiveDifferentPuzzles() {
        val a = DailyChallenge.generate(20_000L)
        val b = DailyChallenge.generate(20_001L)
        assertTrue(!a.solution.contentEquals(b.solution))
    }

    @Test
    fun solvedDailyGamesCountEvenWhenCaughtUpLater() {
        val day = 20_000L
        val ok = game("a", daily = day, solved = true, solvedAt = millisOf(day))
        val late = game("b", daily = day + 1, solved = true, solvedAt = millisOf(day + 2))
        val open = game("c", daily = day + 2)
        val free = game("d", solved = true, solvedAt = millisOf(day))
        assertEquals(setOf(day, day + 1), DailyChallenge.completedDays(listOf(ok, late, open, free), zone))
    }

    @Test
    fun streaksIgnoreMissedDays() {
        val completed = setOf(10L, 11L, 12L, 14L, 15L)
        assertEquals(3, DailyChallenge.bestStreak(completed))
        assertEquals(2, DailyChallenge.currentStreak(completed, 15))
        // Today not yet played: the streak ending yesterday is kept.
        assertEquals(2, DailyChallenge.currentStreak(completed, 16))
        // A day was missed: the streak is gone.
        assertEquals(0, DailyChallenge.currentStreak(completed, 17))
        assertEquals(0, DailyChallenge.bestStreak(emptySet()))
    }

    @Test
    fun monthProgressAndBadges() {
        val today = LocalDate.of(2026, 12, 10)
        val month = YearMonth.of(2026, 12)
        assertEquals(10, DailyChallenge.monthPlayable(month, today))
        assertEquals(30, DailyChallenge.monthPlayable(YearMonth.of(2026, 11), today))
        assertEquals(0, DailyChallenge.monthPlayable(YearMonth.of(2027, 1), today))

        val days = (1..7).map { LocalDate.of(2026, 12, it).toEpochDay() }.toSet()
        assertEquals(7, DailyChallenge.monthCompleted(days, month))
        val badges = DailyChallenge.badges(days)
        assertTrue(DailyBadge.FIRST_DAY in badges && DailyBadge.STREAK_3 in badges && DailyBadge.STREAK_7 in badges)
        assertTrue(DailyBadge.STREAK_30 !in badges && DailyBadge.MONTH_PERFECT !in badges)

        val full = (1..30).map { LocalDate.of(2026, 11, it).toEpochDay() }.toSet()
        assertTrue(DailyBadge.MONTH_PERFECT in DailyChallenge.badges(full))
        assertTrue(DailyBadge.STREAK_30 in DailyChallenge.badges(full))
    }

    @Test
    fun statsPerDifficulty() {
        val games = listOf(
            game("1", createdAt = 1, solved = true, seconds = 100),
            game("2", createdAt = 2, solved = true, seconds = 200, errors = 2),
            game("3", createdAt = 3),
            game("4", createdAt = 4, solved = true, seconds = 60),
            game("5", difficulty = Difficulty.HARD, createdAt = 5, solved = true, seconds = 500),
            game("6", createdAt = 6),
        )
        val easy = Statistics.forDifficulty(games, Difficulty.EASY, currentGameId = "6")
        assertEquals(5, easy.started)
        assertEquals(3, easy.won)
        assertEquals(60, easy.winRatePercent)
        assertEquals(2, easy.wonWithoutErrors)
        assertEquals(60L, easy.bestSeconds)
        assertEquals(120L, easy.averageSeconds)
        // Game 3 was abandoned and broke the run; game 6 is still being played.
        assertEquals(1, easy.currentStreak)
        assertEquals(2, easy.bestStreak)

        val none = Statistics.forDifficulty(games, Difficulty.NIGHTMARE)
        assertEquals(0, none.started)
        assertEquals(0, none.winRatePercent)
        assertNull(none.bestSeconds)
        assertNull(none.averageSeconds)
    }

    @Test
    fun dailyStats() {
        val day = 20_000L
        val games = listOf(
            game("a", daily = day, solved = true, solvedAt = millisOf(day), seconds = 90),
            game("b", daily = day + 1, solved = true, solvedAt = millisOf(day + 1), seconds = 150, errors = 1),
            game("c", daily = day + 3),
            game("free", solved = true, solvedAt = millisOf(day)),
        )
        val stats = Statistics.forDaily(games, day + 1, zone)
        assertEquals(3, stats.started)
        assertEquals(2, stats.won)
        assertEquals(1, stats.wonWithoutErrors)
        assertEquals(90L, stats.bestSeconds)
        assertEquals(120L, stats.averageSeconds)
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun dailyFieldSurvivesCodecRoundTrip() {
        val g = game("x", daily = 20_000L, solved = true, solvedAt = millisOf(20_000L))
        val raw = me.zakharenka.sudoku.data.SudokuDataCodec.encode(SudokuData(games = listOf(g)))
        val decoded = me.zakharenka.sudoku.data.SudokuDataCodec.decode(raw)
        val data = (decoded as me.zakharenka.sudoku.data.DataDecodeResult.Success).data
        assertEquals(20_000L, data.games.single().dailyEpochDay)
    }
}

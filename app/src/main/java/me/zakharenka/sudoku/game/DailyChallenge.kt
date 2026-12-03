package me.zakharenka.sudoku.game

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.random.Random

/** Rewards that are derived from saved daily games, so they survive export/import. */
enum class DailyBadge(val key: String) {
    FIRST_DAY("first_day"),
    STREAK_3("streak_3"),
    STREAK_7("streak_7"),
    STREAK_30("streak_30"),
    MONTH_15("month_15"),
    MONTH_PERFECT("month_perfect"),
}

data class DailyOverview(
    val completedDays: Set<Long>,
    val currentStreak: Int,
    val bestStreak: Int,
    val monthCompleted: Int,
    /** Days of the month that could be played so far (all of them for a past month). */
    val monthPlayable: Int,
    val badges: Set<DailyBadge>,
)

/**
 * Offline daily challenges. The puzzle of a day depends only on the date, so it is the same
 * on every device running the same version of the generator.
 */
object DailyChallenge {
    const val POINTS_PER_DAILY = 3

    /** Points are derived from the saved games, so they travel with exports and any future sync. */
    fun points(completed: Set<Long>): Int = completed.size * POINTS_PER_DAILY

    fun epochDay(date: LocalDate): Long = date.toEpochDay()

    /** The level rotates every day, so two consecutive days never share a level. */
    fun difficultyFor(epochDay: Long): Difficulty {
        val levels = Difficulty.entries
        return levels[Math.floorMod(epochDay, levels.size.toLong()).toInt()]
    }

    fun seedFor(epochDay: Long): Long = epochDay * 2_654_435_761L + 40_503L

    fun generate(epochDay: Long): GeneratedPuzzle =
        SudokuGenerator(Random(seedFor(epochDay))).generate(difficultyFor(epochDay))

    /**
     * A daily game counts only when it was solved on the day of its own challenge:
     * there is no catch-up for missed days.
     */
    fun isCompleted(game: GameRecord, zone: ZoneId): Boolean {
        val day = game.dailyEpochDay ?: return false
        val solvedAt = game.solvedAt ?: return false
        return Instant.ofEpochMilli(solvedAt).atZone(zone).toLocalDate().toEpochDay() == day
    }

    fun completedDays(games: List<GameRecord>, zone: ZoneId): Set<Long> =
        games.filter { isCompleted(it, zone) }.mapNotNull { it.dailyEpochDay }.toSet()

    /** Streak ending today, or yesterday while today is still to be played. */
    fun currentStreak(completed: Set<Long>, today: Long): Int {
        var day = if (today in completed) today else today - 1
        var count = 0
        while (day in completed) {
            count += 1
            day -= 1
        }
        return count
    }

    fun bestStreak(completed: Set<Long>): Int {
        var best = 0
        var run = 0
        var previous: Long? = null
        completed.sorted().forEach { day ->
            run = if (previous != null && day == previous!! + 1) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        return best
    }

    fun monthCompleted(completed: Set<Long>, month: YearMonth): Int =
        completed.count { YearMonth.from(LocalDate.ofEpochDay(it)) == month }

    fun monthPlayable(month: YearMonth, today: LocalDate): Int {
        val current = YearMonth.from(today)
        return when {
            month.isBefore(current) -> month.lengthOfMonth()
            month == current -> today.dayOfMonth
            else -> 0
        }
    }

    fun badges(completed: Set<Long>): Set<DailyBadge> {
        val result = mutableSetOf<DailyBadge>()
        if (completed.isNotEmpty()) result += DailyBadge.FIRST_DAY
        val best = bestStreak(completed)
        if (best >= 3) result += DailyBadge.STREAK_3
        if (best >= 7) result += DailyBadge.STREAK_7
        if (best >= 30) result += DailyBadge.STREAK_30
        val perMonth = completed.groupingBy { YearMonth.from(LocalDate.ofEpochDay(it)) }.eachCount()
        if (perMonth.values.any { it >= 15 }) result += DailyBadge.MONTH_15
        if (perMonth.any { (month, count) -> count == month.lengthOfMonth() }) {
            result += DailyBadge.MONTH_PERFECT
        }
        return result
    }

    fun overview(
        games: List<GameRecord>,
        month: YearMonth,
        today: LocalDate,
        zone: ZoneId,
    ): DailyOverview {
        val completed = completedDays(games, zone)
        return DailyOverview(
            completedDays = completed,
            currentStreak = currentStreak(completed, today.toEpochDay()),
            bestStreak = bestStreak(completed),
            monthCompleted = monthCompleted(completed, month),
            monthPlayable = monthPlayable(month, today),
            badges = badges(completed),
        )
    }
}

package me.zakharenka.sudoku.game

data class LevelStats(
    val started: Int = 0,
    val won: Int = 0,
    val wonWithoutErrors: Int = 0,
    val bestSeconds: Long? = null,
    val averageSeconds: Long? = null,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
) {
    /** Whole percent of started games that were won. */
    val winRatePercent: Int
        get() = if (started == 0) 0 else (won * 100.0 / started).toInt()
}

/** Statistics are always derived from the saved games; nothing is stored separately. */
object Statistics {
    fun forDifficulty(
        games: List<GameRecord>,
        difficulty: Difficulty,
        currentGameId: String? = null,
    ): LevelStats {
        val level = games.filter { it.difficulty == difficulty }
            .sortedWith(compareBy({ it.createdAt }, { it.id }))
        val wins = level.filter { it.solved }

        var run = 0
        var best = 0
        level.forEach { game ->
            when {
                game.solved -> {
                    run += 1
                    best = maxOf(best, run)
                }
                // The game being played right now has not been lost yet.
                game.id == currentGameId -> Unit
                else -> run = 0
            }
        }

        return LevelStats(
            started = level.size,
            won = wins.size,
            wonWithoutErrors = wins.count { it.errors == 0 },
            bestSeconds = wins.minOfOrNull { it.elapsedSeconds },
            averageSeconds = if (wins.isEmpty()) null else wins.sumOf { it.elapsedSeconds } / wins.size,
            currentStreak = run,
            bestStreak = best,
        )
    }

    /** Statistics over every daily challenge, whatever its level. */
    fun forDaily(
        games: List<GameRecord>,
        today: Long,
        zone: java.time.ZoneId,
    ): LevelStats {
        val daily = games.filter { it.dailyEpochDay != null }
        val wins = daily.filter { it.solved }
        val completed = DailyChallenge.completedDays(games, zone)

        return LevelStats(
            started = daily.size,
            won = wins.size,
            wonWithoutErrors = wins.count { it.errors == 0 },
            bestSeconds = wins.minOfOrNull { it.elapsedSeconds },
            averageSeconds = if (wins.isEmpty()) null else wins.sumOf { it.elapsedSeconds } / wins.size,
            currentStreak = DailyChallenge.currentStreak(completed, today),
            bestStreak = DailyChallenge.bestStreak(completed),
        )
    }

    fun all(games: List<GameRecord>, currentGameId: String? = null): Map<Difficulty, LevelStats> =
        Difficulty.entries.associateWith { forDifficulty(games, it, currentGameId) }
}

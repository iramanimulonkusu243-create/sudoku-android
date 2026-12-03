package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.Difficulty
import me.zakharenka.sudoku.game.Statistics
import me.zakharenka.sudoku.game.formatTime
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

@Composable
internal fun StatsScreen(state: GameUiState) {
    val colors = SudokuTheme.colors
    var selectedLevel by rememberSaveable { mutableIntStateOf(0) }
    val dailyIndex = Difficulty.entries.size
    val zone = remember { java.time.ZoneId.systemDefault() }
    val stats = remember(state.savedGames, state.currentGameId, state.today, selectedLevel) {
        if (selectedLevel >= dailyIndex) {
            Statistics.forDaily(state.savedGames, state.today, zone)
        } else {
            Statistics.forDifficulty(
                state.savedGames,
                Difficulty.entries[selectedLevel.coerceIn(0, Difficulty.entries.lastIndex)],
                state.currentGameId,
            )
        }
    }
    val none = "—"

    ScreenColumn {
        Text(
            text = stringResource(R.string.stats_title),
            color = colors.ink,
            fontSize = 28.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        // Prepared for a future sync: informative only, nothing to tap yet.
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8A9499))
                        .border(1.dp, colors.gridLine, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    SketchIcon(
                        icon = SketchIcon.USER,
                        tint = Color(0xFFE6ECEE),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.padding(horizontal = 6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_login_title),
                        color = colors.ink,
                        fontSize = 17.sp,
                        fontFamily = AppFont,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.stats_login_body),
                        color = colors.inkSoft,
                        fontSize = 13.sp,
                        fontFamily = AppFont,
                        lineHeight = 18.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth()) {
            (0..dailyIndex).forEach { index ->
                val active = index == selectedLevel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ButtonMetrics.statsDifficultyTabMinHeight)
                        .semantics { this.selected = active }
                        .clickable(role = Role.Tab) { selectedLevel = index }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(
                        text = stringResource(
                            if (index == dailyIndex) R.string.level_tab_daily else Difficulty.entries[index].tabRes(),
                        ),
                        style = TextStyle(
                            color = if (active) colors.brand else colors.inkSoft,
                            fontFamily = AppFont,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 9.sp,
                            maxFontSize = 15.sp,
                            stepSize = 1.sp,
                        ),
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.8f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) colors.brand else Color.Transparent),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        GlassCard {
            SectionTitle(stringResource(R.string.stats_games))
            StatRow(stringResource(R.string.stats_started), stats.started.toString())
            StatRow(stringResource(R.string.stats_won), stats.won.toString())
            StatRow(stringResource(R.string.stats_win_rate), "${stats.winRatePercent} %")
            StatRow(stringResource(R.string.stats_won_clean), stats.wonWithoutErrors.toString())
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            SectionTitle(stringResource(R.string.stats_time))
            StatRow(stringResource(R.string.stats_best), stats.bestSeconds?.let(::formatTime) ?: none)
            StatRow(stringResource(R.string.stats_average), stats.averageSeconds?.let(::formatTime) ?: none)
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            SectionTitle(stringResource(R.string.stats_streak))
            StatRow(stringResource(R.string.stats_current), stats.currentStreak.toString())
            StatRow(stringResource(R.string.stats_best_streak), stats.bestStreak.toString())
        }
    }
}

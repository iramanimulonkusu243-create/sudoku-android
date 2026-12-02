package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as DateTextStyle
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.DailyChallenge
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

@Composable
internal fun HomeScreen(
    state: GameUiState,
    onSettings: () -> Unit,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onPlayDaily: (Long) -> Unit,
) {
    val colors = SudokuTheme.colors
    val zone = remember { ZoneId.systemDefault() }
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.ofEpochDay(state.today)
    val completed = remember(state.savedGames) { DailyChallenge.completedDays(state.savedGames, zone) }
    val doneToday = state.today in completed
    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val weekDays = (0L until 7L).map { weekStart.plusDays(it) }
    val doneThisWeek = weekDays.count { it.toEpochDay() in completed }

    ScreenColumn {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ShellIconButton(
                icon = SketchIcon.SETTINGS,
                description = stringResource(R.string.home_settings),
                onClick = onSettings,
            )
        }

        Spacer(Modifier.height(4.dp))
        LogoGrid(cell = 38.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = colors.ink,
            fontSize = 36.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(22.dp))

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_daily_title),
                        color = colors.ink,
                        fontSize = 20.sp,
                        fontFamily = AppFont,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.home_daily_level,
                            stringResource(DailyChallenge.difficultyFor(state.today).labelRes()),
                        ),
                        color = colors.inkSoft,
                        fontSize = 15.sp,
                        fontFamily = AppFont,
                    )
                }
                SketchIcon(
                    icon = SketchIcon.TROPHY,
                    tint = if (doneToday) colors.accent else colors.inkSoft,
                    modifier = Modifier.size(34.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            val weekDescription = stringResource(R.string.home_week, doneThisWeek)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = weekDescription },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                weekDays.forEach { date ->
                    WeekDot(
                        label = date.dayOfWeek.getDisplayName(DateTextStyle.NARROW, locale),
                        done = date.toEpochDay() in completed,
                        isToday = date == today,
                        future = date.isAfter(today),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            PrimaryButton(
                text = stringResource(
                    if (doneToday) R.string.home_daily_done else R.string.home_daily_play,
                ),
                enabled = !doneToday,
                onClick = { onPlayDaily(state.today) },
            )
        }

        Spacer(Modifier.height(18.dp))

        if (state.canContinue) {
            PrimaryButton(
                text = stringResource(R.string.home_continue),
                subtitle = state.continueDifficulty?.let { stringResource(it.labelRes()) },
                onClick = onContinue,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = stringResource(R.string.home_new_game), onClick = onNewGame)
        } else {
            PrimaryButton(text = stringResource(R.string.home_new_game), onClick = onNewGame)
        }
    }
}

@Composable
private fun WeekDot(label: String, done: Boolean, isToday: Boolean, future: Boolean) {
    val colors = SudokuTheme.colors

    Column(
        modifier = Modifier.clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = colors.inkSoft,
            fontSize = 12.sp,
            fontFamily = AppFont,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (done) colors.accent else colors.paperSunken)
                .border(
                    width = if (isToday) 2.dp else 1.dp,
                    color = when {
                        isToday -> colors.accent
                        future -> colors.gridLine.copy(alpha = 0.4f)
                        else -> colors.gridLine
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                SketchIcon(
                    icon = SketchIcon.CHECK,
                    tint = colors.paper,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** The 3×3 mark: nine glass cells carrying the digits of a magic square. */
@Composable
private fun LogoGrid(cell: Dp) {
    val colors = SudokuTheme.colors
    val digits = listOf(listOf(8, 1, 6), listOf(3, 5, 7), listOf(4, 9, 2))

    Column(
        modifier = Modifier.clearAndSetSemantics { },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        digits.forEachIndexed { row, values ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                values.forEachIndexed { col, digit ->
                    val center = row == 1 && col == 1
                    Box(
                        modifier = Modifier
                            .size(cell)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (center) colors.accent else colors.paperSunken)
                            .border(1.dp, colors.gridLine, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = digit.toString(),
                            color = if (center) colors.paper else colors.ink,
                            fontSize = 20.sp,
                            fontFamily = AppFont,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

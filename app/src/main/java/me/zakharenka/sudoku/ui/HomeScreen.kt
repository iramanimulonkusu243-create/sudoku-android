package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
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
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.DailyChallenge
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.sketch.SketchButton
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
    val dailyDate = remember(today, locale) {
        today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }

    ScreenColumn {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ShellIconButton(
                icon = SketchIcon.SETTINGS,
                description = stringResource(R.string.home_settings),
                onClick = onSettings,
            )
        }

        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(colors.paperSunken)
                .border(1.dp, colors.gridLine, RoundedCornerShape(24.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            LogoGrid(cell = 34.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = colors.ink,
            fontSize = 34.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(20.dp))

        SketchButton(
            onClick = { if (!doneToday) onPlayDaily(state.today) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ButtonMetrics.homeDailyCardMinHeight),
            enabled = !doneToday,
            fill = if (doneToday) colors.paperSunken else colors.accentWash,
            border = if (doneToday) colors.gridLine else colors.accent.copy(alpha = 0.55f),
            shape = ButtonMetrics.homeDailyCardShape,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            description = stringResource(R.string.home_daily_card_description, dailyDate),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SketchIcon(
                        icon = SketchIcon.TROPHY,
                        tint = Color(0xFFFFC44D),
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 2.2.dp,
                    )
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_daily_title),
                        color = colors.ink,
                        fontSize = 20.sp,
                        fontFamily = AppFont,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = dailyDate,
                        color = colors.inkSoft,
                        fontSize = 15.sp,
                        fontFamily = AppFont,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.paperSunken),
                    contentAlignment = Alignment.Center,
                ) {
                    SketchIcon(
                        icon = SketchIcon.BACK,
                        tint = colors.inkSoft,
                        modifier = Modifier.size(ButtonMetrics.homeDailyArrowGlyphSize).rotate(180f),
                        strokeWidth = 2.2.dp,
                    )
                }
            }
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

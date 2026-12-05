package me.zakharenka.sudoku.ui

import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import me.zakharenka.sudoku.game.formatTime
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

    val nameWords = stringResource(R.string.app_name).trim().split(" ", limit = 2)
    val titleMain = nameWords.first().uppercase(locale)
    val titleSub = nameWords.getOrNull(1)
    val bottomReserve = ButtonMetrics.homeActionHeight * 2 + 10.dp + 28.dp

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomReserve),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShellIconButton(
                    icon = SketchIcon.SETTINGS,
                    description = stringResource(R.string.home_settings),
                    onClick = onSettings,
                )
                PointsPill(points = state.totalPoints)
            }

            Text(
                text = titleMain,
                color = colors.ink,
                fontSize = 38.sp,
                letterSpacing = 2.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
            )
            if (titleSub != null) {
                Text(
                    text = titleSub,
                    color = colors.ink,
                    fontSize = 24.sp,
                    letterSpacing = 1.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Normal,
                )
            }
            Spacer(Modifier.height(22.dp))

            DailyCard(
                date = dailyDate,
                done = doneToday,
                description = stringResource(R.string.home_daily_card_description, dailyDate),
                onClick = { onPlayDaily(state.today) },
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.canContinue) {
                ContinueButton(
                    level = state.continueDifficulty?.let { stringResource(it.labelRes()) }.orEmpty(),
                    time = formatTime(state.continueSeconds),
                    progressPercent = state.continueProgressPercent,
                    onClick = onContinue,
                )
            }
            NewGameButton(hasCurrentGame = state.canContinue, onClick = onNewGame)
        }
    }
}

private val RoyalBlue = Color(0xFF3867E8)

/** The player's points, derived from the saved daily challenges (3 points each). */
@Composable
private fun PointsPill(points: Int) {
    val colors = SudokuTheme.colors
    val description = stringResource(R.string.home_points, points)

    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.brandWash)
            .border(1.dp, colors.brand.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .semantics { contentDescription = description }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StarMark(filled = true, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(8.dp))
        Text(
            text = points.toString(),
            color = colors.brand,
            fontSize = 18.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Coral card: a soft diagonal gradient with a gentle shadow for depth. */
@Composable
private fun DailyCard(date: String, done: Boolean, description: String, onClick: () -> Unit) {
    val colors = SudokuTheme.colors
    val shape = ButtonMetrics.homeDailyCardShape
    val brush = Brush.verticalGradient(
        listOf(Color(0xFFFFB19F), Color(0xFFFF826B), Color(0xFFF56F5B)),
    )
    val textColor = Color(0xFF3D1A15)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homeDailyCardMinHeight)
            .shadow(8.dp, shape, ambientColor = Color(0xFFFFC94A), spotColor = Color(0xFFFFC94A))
            .clip(shape)
            .background(brush)
            .semantics { contentDescription = description }
            .clickable(enabled = !done, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .shadow(5.dp, CircleShape, ambientColor = Color(0xFFFFD34F), spotColor = Color(0xFFFFD34F))
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFF2A8), Color(0xFFFFC52E)))),
                contentAlignment = Alignment.Center,
            ) {
                SketchIcon(
                    icon = SketchIcon.TROPHY,
                    tint = Color(0xFFFFFBEA),
                    modifier = Modifier.size(36.dp),
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (done) R.string.win_title else R.string.home_daily_title),
                    color = textColor,
                    fontSize = 20.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                if (done) {
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(R.string.home_daily_done_line, date))
                            append(" ")
                            withStyle(SpanStyle(color = Color(0xFF005A22), fontWeight = FontWeight.Bold)) {
                                append(stringResource(R.string.home_daily_points))
                            }
                        },
                        color = textColor.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontFamily = AppFont,
                    )
                } else {
                    Text(
                        text = date,
                        color = textColor.copy(alpha = 0.8f),
                        fontSize = 15.sp,
                        fontFamily = AppFont,
                    )
                }
            }
            if (!done) {
                SketchIcon(
                    icon = SketchIcon.BACK,
                    tint = textColor,
                    modifier = Modifier.size(ButtonMetrics.homeDailyArrowGlyphSize).rotate(180f),
                )
            }
        }
    }
}

@Composable
private fun ContinueButton(
    level: String,
    time: String,
    progressPercent: Int,
    onClick: () -> Unit,
) {
    val shape = ButtonMetrics.homeActionShape

    Column(
        modifier = Modifier
            .fillMaxWidth(ButtonMetrics.homeActionWidthFraction)
            .height(ButtonMetrics.homeActionHeight)
            .shadow(5.dp, shape, ambientColor = RoyalBlue, spotColor = RoyalBlue)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF5481F2), RoyalBlue)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.home_continue),
            color = Color.White,
            fontSize = 15.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = level,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 9.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = time,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 9.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$progressPercent%",
                color = Color.White,
                fontSize = 10.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun NewGameButton(hasCurrentGame: Boolean, onClick: () -> Unit) {
    val shape = ButtonMetrics.homeActionShape
    val fill = if (hasCurrentGame) {
        Brush.verticalGradient(listOf(Color.White, Color.White))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF5481F2), RoyalBlue))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(ButtonMetrics.homeActionWidthFraction)
            .height(ButtonMetrics.homeActionHeight)
            .shadow(2.dp, shape, ambientColor = RoyalBlue, spotColor = RoyalBlue)
            .clip(shape)
            .background(fill)
            .then(if (hasCurrentGame) Modifier.border(2.dp, RoyalBlue, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.home_new_game),
            color = if (hasCurrentGame) RoyalBlue else Color.White,
            fontSize = 16.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

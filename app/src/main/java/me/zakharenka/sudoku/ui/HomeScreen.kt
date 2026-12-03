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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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
    val bottomReserve = ButtonMetrics.homeActionHeight * 2 + 12.dp + 28.dp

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
                PointsPill(points = DailyChallenge.points(completed))
            }

            Text(
                text = titleMain,
                color = colors.ink,
                fontSize = 40.sp,
                letterSpacing = 4.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.ExtraBold,
            )
            if (titleSub != null) {
                Text(
                    text = titleSub,
                    color = colors.inkSoft,
                    fontSize = 24.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(18.dp))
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
            Spacer(Modifier.height(20.dp))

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.canContinue) {
                ContinueButton(
                    level = state.continueDifficulty?.let { stringResource(it.labelRes()) }.orEmpty(),
                    time = formatTime(state.continueSeconds),
                    onClick = onContinue,
                )
            }
            NewGameButton(onClick = onNewGame)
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
    // The card keeps its colour once done; only the date line changes into the congratulation.
    val brush = Brush.linearGradient(listOf(Color(0xFFFF9A80), Color(0xFFFF7B68)))
    val textColor = Color(0xFF3B1710)
    val pointsColor = Color(0xFF005A22)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homeDailyCardMinHeight)
            .shadow(6.dp, shape, ambientColor = Color(0xFFFF826B), spotColor = Color(0xFFFF826B))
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
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                SketchIcon(
                    icon = SketchIcon.TROPHY,
                    tint = textColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_daily_title),
                    color = textColor,
                    fontSize = 20.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                if (done) {
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(R.string.home_daily_done_message, date))
                            append(" ")
                            withStyle(SpanStyle(color = pointsColor, fontWeight = FontWeight.Bold)) {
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
private fun ContinueButton(level: String, time: String, onClick: () -> Unit) {
    val shape = ButtonMetrics.homeActionShape

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homeActionHeight)
            .shadow(4.dp, shape, ambientColor = RoyalBlue, spotColor = RoyalBlue)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF5481F2), RoyalBlue)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.home_continue),
            color = Color.White,
            fontSize = 19.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = level,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Light,
            )
            Text(
                text = time,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Light,
            )
        }
    }
}

@Composable
private fun NewGameButton(onClick: () -> Unit) {
    val shape = ButtonMetrics.homeActionShape

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homeActionHeight)
            .shadow(1.5.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, RoyalBlue, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.home_new_game),
            color = RoyalBlue,
            fontSize = 19.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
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
                            .background(if (center) colors.brand else colors.paperSunken)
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

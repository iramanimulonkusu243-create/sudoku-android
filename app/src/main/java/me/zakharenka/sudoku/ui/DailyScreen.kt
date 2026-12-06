package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.DailyBadge
import me.zakharenka.sudoku.game.DailyChallenge
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

private const val MAX_MONTHS_BACK = 24
private val DaySelectedGreen = Color(0xFF2ECC71)

@Composable
internal fun DailyScreen(
    state: GameUiState,
    onPlay: (Long) -> Unit,
) {
    val colors = SudokuTheme.colors
    val zone = remember { ZoneId.systemDefault() }
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.ofEpochDay(state.today)
    val currentIndex = today.year * 12 + today.monthValue - 1
    var monthIndex by rememberSaveable { mutableIntStateOf(currentIndex) }
    var selectedDay by rememberSaveable { mutableLongStateOf(state.today) }
    val shownIndex = monthIndex.coerceIn(currentIndex - MAX_MONTHS_BACK, currentIndex)
    val month = YearMonth.of(shownIndex / 12, shownIndex % 12 + 1)
    val overview = remember(state.savedGames, month, state.today) {
        DailyChallenge.overview(state.savedGames, month, today, zone)
    }

    var showRewards by rememberSaveable { mutableStateOf(false) }
    val shortMonth = month.month.getDisplayName(DateTextStyle.SHORT, locale)
        .replaceFirstChar { it.titlecase(locale) }

    val selected = LocalDate.ofEpochDay(selectedDay)
    val allCompleted = remember(state.savedGames) { DailyChallenge.completedDays(state.savedGames, zone) }
    val selectedDone = selectedDay in allCompleted
    val isToday = selectedDay == state.today
    val isFuture = selectedDay > state.today
    val dateText = remember(selectedDay, locale) {
        selected.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    }

    // Full-screen page: the banner is attached to the calendar, both reach the screen edges.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DailyHero(
            title = "$shortMonth ${month.year}",
            prevLabel = stringResource(R.string.daily_prev),
            nextLabel = stringResource(R.string.daily_next),
            rewardsLabel = stringResource(R.string.daily_badges),
            canPrev = shownIndex > currentIndex - MAX_MONTHS_BACK,
            canNext = shownIndex < currentIndex,
            onPrev = { monthIndex = shownIndex - 1 },
            onNext = { monthIndex = shownIndex + 1 },
            onRewards = { showRewards = true },
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
        ) {
            WeekdayHeader(locale)
            Spacer(Modifier.height(6.dp))
            val first = month.atDay(1)
            val offset = first.dayOfWeek.value - 1
            val rows = (offset + month.lengthOfMonth() + 6) / 7

            repeat(rows) { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { col ->
                        val dayNumber = row * 7 + col - offset + 1
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (dayNumber in 1..month.lengthOfMonth()) {
                                val date = month.atDay(dayNumber)
                                DayCell(
                                    date = date,
                                    done = date.toEpochDay() in overview.completedDays,
                                    isToday = date == today,
                                    isSelected = date.toEpochDay() == selectedDay,
                                    future = date.isAfter(today),
                                    onClick = { selectedDay = date.toEpochDay() },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = dateText.replaceFirstChar { it.titlecase(locale) },
                color = colors.ink,
                fontSize = 18.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
            )
            val startedLevel = state.savedGames
                .firstOrNull { it.dailyEpochDay == selectedDay }?.difficulty
            Text(
                text = if (startedLevel != null) {
                    stringResource(R.string.daily_level, stringResource(startedLevel.labelRes()))
                } else {
                    stringResource(R.string.daily_level_wheel)
                },
                color = colors.inkSoft,
                fontSize = 15.sp,
                fontFamily = AppFont,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    when {
                        selectedDone -> R.string.daily_done
                        isToday -> R.string.daily_today_ready
                        isFuture -> R.string.daily_future
                        else -> R.string.daily_catch_up
                    },
                ),
                color = if (selectedDone) colors.success else colors.inkSoft,
                fontSize = 15.sp,
                fontFamily = AppFont,
            )
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = stringResource(if (selectedDone) R.string.daily_done else R.string.daily_play),
                enabled = !isFuture && !selectedDone,
                onClick = { onPlay(selectedDay) },
            )
        }
    }

    if (showRewards) {
        RewardsDialog(state = state, onDismiss = { showRewards = false })
    }
}

@Composable
private fun WeekdayHeader(locale: java.util.Locale) {
    val colors = SudokuTheme.colors

    Row(Modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            Text(
                text = day.getDisplayName(DateTextStyle.NARROW, locale),
                color = colors.inkSoft,
                fontSize = 13.sp,
                fontFamily = AppFont,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    done: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    future: Boolean,
    onClick: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val description = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) +
        when {
            done -> ", " + stringResource(R.string.daily_done)
            else -> ""
        }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.9f)
            .padding(2.dp)
            .alpha(if (future) 0.45f else 1f)
            .clip(CircleShape)
            .background(if (isSelected) DaySelectedGreen else Color.Transparent)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(2.dp, colors.brand, CircleShape)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = when {
                isSelected -> Color.White
                isToday -> colors.brand
                else -> colors.ink
            },
            fontSize = 15.sp,
            fontFamily = AppFont,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
        )
        Spacer(Modifier.height(2.dp))
        if (done) {
            SketchIcon(
                icon = SketchIcon.TROPHY,
                tint = if (isSelected) Color.White else colors.brand,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun BadgeRow(badge: DailyBadge, unlocked: Boolean) {
    val colors = SudokuTheme.colors
    val (title, description) = when (badge) {
        DailyBadge.FIRST_DAY -> R.string.badge_first_day to R.string.badge_first_day_desc
        DailyBadge.STREAK_3 -> R.string.badge_streak_3 to R.string.badge_streak_3_desc
        DailyBadge.STREAK_7 -> R.string.badge_streak_7 to R.string.badge_streak_7_desc
        DailyBadge.STREAK_30 -> R.string.badge_streak_30 to R.string.badge_streak_30_desc
        DailyBadge.MONTH_15 -> R.string.badge_month_15 to R.string.badge_month_15_desc
        DailyBadge.MONTH_PERFECT -> R.string.badge_month_perfect to R.string.badge_month_perfect_desc
    }
    val state = stringResource(if (unlocked) R.string.daily_unlocked else R.string.daily_locked)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .alpha(if (unlocked) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (unlocked) colors.brandWash else colors.paperSunken)
                .border(1.5.dp, if (unlocked) colors.brand else colors.gridLine, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            SketchIcon(
                icon = SketchIcon.TROPHY,
                tint = if (unlocked) colors.brand else colors.inkSoft,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(title),
                color = colors.ink,
                fontSize = 16.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(description),
                color = colors.inkSoft,
                fontSize = 13.sp,
                fontFamily = AppFont,
            )
        }
        Text(
            text = state,
            color = if (unlocked) colors.success else colors.inkSoft,
            fontSize = 12.sp,
            fontFamily = AppFont,
        )
    }
}

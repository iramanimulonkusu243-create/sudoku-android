package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.DailyBadge
import me.zakharenka.sudoku.game.DailyChallenge
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

/** Small round trophy button, shown top-right on the home and daily screens. */
@Composable
internal fun RewardsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SudokuTheme.colors
    val label = stringResource(R.string.daily_badges)

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.brandWash)
            .border(1.dp, colors.brand.copy(alpha = 0.5f), CircleShape)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SketchIcon(icon = SketchIcon.TROPHY, tint = colors.brand, modifier = Modifier.size(24.dp))
    }
}

/** The rewards (badges and streaks) of the current month, in a dialog. */
@Composable
internal fun RewardsDialog(state: GameUiState, onDismiss: () -> Unit) {
    val colors = SudokuTheme.colors
    val zone = remember { ZoneId.systemDefault() }
    val today = LocalDate.ofEpochDay(state.today)
    val overview = remember(state.savedGames, state.today) {
        DailyChallenge.overview(state.savedGames, YearMonth.from(today), today, zone)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.paper)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.daily_badges),
                color = colors.ink,
                fontSize = 22.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.daily_streak) + " : " + overview.currentStreak,
                    color = colors.ink,
                    fontSize = 14.sp,
                    fontFamily = AppFont,
                )
                Text(
                    text = stringResource(R.string.daily_best_streak) + " : " + overview.bestStreak,
                    color = colors.ink,
                    fontSize = 14.sp,
                    fontFamily = AppFont,
                )
            }
            Spacer(Modifier.height(8.dp))
            DailyBadge.entries.forEach { badge ->
                BadgeRow(badge = badge, unlocked = badge in overview.badges)
            }
        }
    }
}

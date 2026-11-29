package me.zakharenka.sudoku.ui

import me.zakharenka.sudoku.ui.sketch.SketchIcon.CHECK
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.zakharenka.sudoku.GameUiState
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.Cell
import me.zakharenka.sudoku.game.Difficulty
import me.zakharenka.sudoku.game.formatTime
import me.zakharenka.sudoku.ui.sketch.SketchButton
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.sketch.SketchIcon.CLOCK
import me.zakharenka.sudoku.ui.sketch.SketchIcon.ERASE
import me.zakharenka.sudoku.ui.sketch.SketchIcon.HINT
import me.zakharenka.sudoku.ui.sketch.SketchIcon.NOTES
import me.zakharenka.sudoku.ui.sketch.SketchIcon.UNDO
import me.zakharenka.sudoku.ui.sketch.SketchSpinner
import me.zakharenka.sudoku.ui.sketch.SketchSurface
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

@Composable
fun TopToolbar(
    difficulty: Difficulty,
    mistakes: Int,
    showErrors: Boolean,
    elapsedSeconds: Long,
    onNewGame: () -> Unit,
) {
    val time = formatTime(elapsedSeconds)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val timerMinWidth = remember(density, textMeasurer) {
        with(density) {
            textMeasurer.measure(
                text = "00:00",
                style = TextStyle(fontFamily = AppFont, fontSize = 18.sp),
            ).size.width.toDp() + 4.dp
        }
    }
    val statsDescription = if (showErrors) {
        stringResource(difficulty.labelRes()) + ", " +
            pluralStringResource(R.plurals.mistakes, mistakes, mistakes) +
            ", " + stringResource(R.string.timer_content_description, time)
    } else {
        stringResource(difficulty.labelRes()) + ", " +
            stringResource(R.string.timer_content_description, time)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .semantics { contentDescription = statsDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DifficultyTitle(
            difficulty = difficulty,
            onNewGame = onNewGame,
            modifier = Modifier.weight(1f),
        )

        if (showErrors) {
            MistakesCounter(mistakes = mistakes)
            Spacer(Modifier.width(16.dp))
        }

        TimerValue(time = time, minWidth = timerMinWidth)
    }
}

private val ToolbarTextStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

@Composable
private fun DifficultyTitle(
    difficulty: Difficulty,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SudokuTheme.colors

    BasicText(
        text = stringResource(difficulty.labelRes()),
        style = TextStyle(
            color = colors.ink,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 6.sp,
            maxFontSize = 18.sp,
            stepSize = 1.sp,
        ),
        modifier = modifier.clickable(onClick = onNewGame),
    )
}

@Composable
private fun MistakesCounter(mistakes: Int) {
    val colors = SudokuTheme.colors

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "×",
            color = colors.danger,
            fontSize = 20.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            style = ToolbarTextStyle,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = mistakes.toString(),
            color = colors.accent,
            fontSize = 18.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            style = ToolbarTextStyle,
        )
    }
}

@Composable
private fun TimerValue(time: String, minWidth: Dp) {
    val colors = SudokuTheme.colors

    Row(verticalAlignment = Alignment.CenterVertically) {
        SketchIcon(
            icon = CLOCK,
            tint = colors.inkSoft,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = time,
            color = colors.accent,
            fontSize = 18.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            style = ToolbarTextStyle,
            maxLines = 1,
            modifier = Modifier.widthIn(min = minWidth),
        )
    }
}

@Composable
fun NumberPad(
    cells: List<Cell>,
    enabled: Boolean,
    onNumber: (Int) -> Unit,
    columns: Int,
    keyHeight: Dp,
) {
    val colors = SudokuTheme.colors
    val counts = remember(cells) {
        val result = IntArray(10)
        cells.forEach { cell ->
            if (cell.value in 1..9) {
                result[cell.value] += 1
            }
        }
        result
    }
    val spacing = if (columns == 3) 8.dp else 4.dp
    val countSize = with(LocalDensity.current) { 12.dp.toSp() }

    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        (1..9).chunked(columns).forEach { numbers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                numbers.forEach { number ->
                    val remaining = (9 - counts[number]).coerceAtLeast(0)
                    val complete = remaining == 0
                    val description = if (complete) {
                        stringResource(R.string.number_complete, number)
                    } else {
                        stringResource(R.string.number_remaining, number, remaining)
                    }

                    SketchButton(
                        onClick = { onNumber(number) },
                        modifier = Modifier
                            .weight(1f)
                            .height(keyHeight),
                        enabled = enabled && !complete,
                        fill = colors.paperSunken,
                        border = colors.gridLine,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(0.dp),
                        description = description,
                    ) {
                        if (columns == 3) {
                            DigitText(value = number, color = colors.accent, size = 30.dp)
                            Text(
                                text = remaining.toString(),
                                color = colors.inkSoft,
                                fontSize = countSize,
                                fontFamily = AppFont,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp),
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                DigitText(value = number, color = colors.accent, size = 30.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = remaining.toString(),
                                    color = colors.inkSoft,
                                    fontSize = countSize,
                                    fontFamily = AppFont,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Undo, Erase, Notes and Hint: always one row, in this order. */
@Composable
fun ActionRow(
    state: GameUiState,
    onUndo: () -> Unit,
    onErase: () -> Unit,
    onNotes: () -> Unit,
    onHint: () -> Unit,
) {
    val locked = state.loading || state.paused || state.won

    Row(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        ActionButton(
            icon = UNDO,
            label = stringResource(R.string.action_undo),
            enabled = !locked && state.canUndo,
            onClick = onUndo,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = ERASE,
            label = stringResource(R.string.action_erase),
            enabled = !locked && state.canErase,
            onClick = onErase,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = NOTES,
            label = stringResource(R.string.action_notes),
            enabled = !locked,
            active = state.notesMode,
            onClick = onNotes,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = HINT,
            label = stringResource(R.string.action_hint),
            enabled = !locked && state.hintsRemaining > 0,
            badge = state.hintsRemaining.toString(),
            onClick = onHint,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ActionButton(
    icon: SketchIcon,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    badge: String? = null,
) {
    val colors = SudokuTheme.colors
    val contentColor = if (active) colors.accent else colors.inkSoft
    val labelSize = with(LocalDensity.current) { 12.dp.toSp() }
    val description = if (badge == null) label else "$label $badge"

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            SketchButton(
                onClick = onClick,
                modifier = Modifier
                    .size(56.dp)
                    .semantics { selected = active },
                enabled = enabled,
                fill = colors.paperSunken,
                border = colors.gridLine,
                active = active,
                contentPadding = PaddingValues(0.dp),
                description = description,
            ) {
                SketchIcon(icon = icon, tint = contentColor, modifier = Modifier.size(28.dp))
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .background(colors.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badge,
                        color = colors.paper,
                        fontSize = labelSize,
                        fontFamily = AppFont,
                        fontWeight = FontWeight.Bold,
                        style = ToolbarTextStyle,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = labelSize,
            fontFamily = AppFont,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun LoadingOverlay() {
    val colors = SudokuTheme.colors

    BoardOverlay {
        SketchSpinner(
            color = colors.accent,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.loading_generating),
            color = colors.inkSoft,
            fontSize = 19.sp,
            fontFamily = AppFont,
        )
    }
}

@Composable
fun PauseOverlay(onResume: () -> Unit) {
    val colors = SudokuTheme.colors

    BoardOverlay {
        BasicText(
            text = stringResource(R.string.pause_title),
            style = TextStyle(
                color = colors.ink,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 24.sp,
                maxFontSize = 36.sp,
                stepSize = 1.sp,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.pause_subtitle),
            color = colors.inkSoft,
            fontSize = 16.sp,
            fontFamily = AppFont,
        )
        Spacer(Modifier.height(18.dp))
        OverlayButton(
            text = stringResource(R.string.action_resume),
            primary = true,
            seed = 600,
            onClick = onResume,
        )
    }
}

/** Centered victory panel: success mark, title, solving time and two buttons. */
@Composable
fun WinPanel(
    elapsedSeconds: Long,
    onNewGame: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SudokuTheme.colors

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .background(colors.paperAlt, RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.success.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                SketchIcon(
                    icon = CHECK,
                    tint = colors.success,
                    modifier = Modifier.size(32.dp),
                    strokeWidth = 3.dp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.win_title),
                color = colors.ink,
                fontSize = 28.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = formatTime(elapsedSeconds),
                color = colors.inkSoft,
                fontSize = 22.sp,
                fontFamily = AppFont,
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WinButton(
                    text = stringResource(R.string.new_game),
                    primary = true,
                    onClick = onNewGame,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                WinButton(
                    text = stringResource(R.string.win_close),
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun WinButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SudokuTheme.colors

    SketchButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        fill = if (primary) colors.accent else colors.paperSunken,
        border = if (primary) colors.accent else colors.gridLine,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = if (primary) colors.paper else colors.ink,
            fontSize = 15.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BoardOverlay(content: @Composable ColumnScope.() -> Unit) {
    val colors = SudokuTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

@Composable
fun OverlayButton(
    text: String,
    primary: Boolean,
    seed: Int,
    onClick: () -> Unit,
) {
    val colors = SudokuTheme.colors

    SketchButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 120.dp),
        fill = if (primary) colors.accentWash else colors.paperSunken,
        border = if (primary) colors.accent else colors.gridLine,
        active = primary,
        seed = seed,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = if (primary) colors.accent else colors.inkSoft,
            fontSize = 18.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.EXPERT -> R.string.difficulty_expert
}

package me.zakharenka.sudoku.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import me.zakharenka.sudoku.game.StarRating
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    dailyEpochDay: Long? = null,
    mistakes: Int,
    showErrors: Boolean,
    elapsedSeconds: Long,
    onNewGame: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val time = formatTime(elapsedSeconds)
    val dateLabel = dailyEpochDay?.let { day ->
        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
        java.time.LocalDate.ofEpochDay(day).format(
            java.time.format.DateTimeFormatter
                .ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
                .withLocale(locale),
        )
    }
    val level = dateLabel ?: stringResource(difficulty.labelRes())
    val timeDescription = stringResource(R.string.timer_content_description, time)
    val statsDescription = if (showErrors) {
        level + ", " + pluralStringResource(R.plurals.mistakes, mistakes, mistakes) +
            ", " + timeDescription
    } else {
        "$level, $timeDescription"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics { contentDescription = statsDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            DifficultyTitle(difficulty = difficulty, label = dateLabel, onNewGame = onNewGame)
            if (showErrors) {
                Text(
                    text = stringResource(R.string.mistakes_label, mistakes),
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontFamily = AppFont,
                    style = ToolbarTextStyle,
                    maxLines = 1,
                )
            }
        }
        Text(
            text = time,
            color = colors.ink,
            fontSize = 24.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Light,
            style = ToolbarTextStyle,
            maxLines = 1,
        )
    }
}

private val ToolbarTextStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

@Composable
private fun DifficultyTitle(
    difficulty: Difficulty,
    label: String? = null,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SudokuTheme.colors

    BasicText(
        text = label ?: stringResource(difficulty.labelRes()),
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NumberPad(
    cells: List<Cell>,
    enabled: Boolean,
    onNumber: (Int, () -> Unit) -> Unit,
    keyHeight: Dp,
    soundEnabled: Boolean,
    brushDigit: Int = 0,
    highlightOnly: Boolean = false,
    clickToken: Long = 0,
    onLongPress: (Int) -> Unit = {},
) {
    val colors = SudokuTheme.colors
    val keyClickPlayer = remember { KeyClickPlayer() }
    DisposableEffect(keyClickPlayer) {
        onDispose { keyClickPlayer.release() }
    }
    val lastToken = remember { mutableStateOf(clickToken) }
    androidx.compose.runtime.LaunchedEffect(clickToken) {
        if (clickToken != lastToken.value) {
            lastToken.value = clickToken
            if (soundEnabled) keyClickPlayer.play()
        }
    }
    val counts = remember(cells) {
        val result = IntArray(10)
        cells.forEach { cell ->
            if (cell.value in 1..9) {
                result[cell.value] += 1
            }
        }
        result
    }
    val countSize = with(LocalDensity.current) { 12.dp.toSp() }

    Row(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (number in 1..9) {
            val remaining = (9 - counts[number]).coerceAtLeast(0)
            val complete = remaining == 0
            val description = if (complete) {
                stringResource(R.string.number_complete, number)
            } else {
                stringResource(R.string.number_remaining, number, remaining)
            }
            val keyEnabled = enabled && (!complete || highlightOnly)

            // Plain big blue digits with the remaining count below: no frame around the keys.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (number == brushDigit) colors.brandWash else Color.Transparent)
                    .alpha(if (complete) 0.35f else 1f)
                    .semantics { contentDescription = description }
                    .combinedClickable(
                        enabled = keyEnabled,
                        role = Role.Button,
                        onLongClick = { if (!complete) onLongPress(number) },
                        onClick = {
                            // The ViewModel invokes this immediately before mistake vibration,
                            // keeping the audio and haptic start commands in the same click path.
                            onNumber(number) {
                                if (soundEnabled) {
                                    keyClickPlayer.play()
                                }
                            }
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                DigitText(
                    value = number,
                    color = if (colors.scenic) colors.ink else colors.brand,
                    size = 46.dp,
                    thin = true,
                )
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
            badge = stringResource(if (state.notesMode) R.string.notes_on_badge else R.string.notes_off_badge),
            badgeOn = state.notesMode,
            onClick = onNotes,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = HINT,
            label = stringResource(R.string.action_hint),
            enabled = !locked && state.hintsRemaining > 0,
            badge = stringResource(R.string.hint_free_badge, state.hintsRemaining),
            badgeOn = true,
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
    badgeOn: Boolean = false,
) {
    val colors = SudokuTheme.colors
    val contentColor = if (active) colors.brand else colors.inkSoft
    val description = if (badge == null) label else "$label $badge"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .alpha(if (enabled) 1f else 0.4f)
            .semantics {
                selected = active
                contentDescription = description
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(34.dp)) {
            SketchIcon(
                icon = icon,
                tint = contentColor,
                modifier = Modifier.align(Alignment.Center).size(30.dp),
            )
            if (badge != null) {
                Text(
                    text = badge,
                    color = if (badgeOn) Color.White else colors.ink,
                    fontSize = 11.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    style = ToolbarTextStyle,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                        .offset(x = 26.dp, y = (-4).dp)
                        .background(
                            if (badgeOn) colors.brand else colors.inkSoft.copy(alpha = 0.25f),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 15.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Normal,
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

/** What tapping the tip card of the pause screen does. */
enum class PauseAction { UNDO, THEME, ERASE, NOTES, HINT, ROTATE, BRUSH }

private class PauseTip(
    val icon: SketchIcon,
    val titleRes: Int,
    val descRes: Int,
    val action: PauseAction,
)

private val PauseTips = listOf(
    PauseTip(UNDO, R.string.action_undo, R.string.pause_undo_desc, PauseAction.UNDO),
    PauseTip(SketchIcon.SETTINGS, R.string.settings_theme, R.string.pause_tip_theme, PauseAction.THEME),
    PauseTip(ERASE, R.string.action_erase, R.string.pause_tip_erase, PauseAction.ERASE),
    PauseTip(NOTES, R.string.action_notes, R.string.pause_tip_notes, PauseAction.NOTES),
    PauseTip(HINT, R.string.action_hint, R.string.pause_tip_hint, PauseAction.HINT),
    PauseTip(SketchIcon.ROTATE, R.string.pause_tip_rotate_title, R.string.pause_tip_rotate, PauseAction.ROTATE),
    PauseTip(SketchIcon.CHECK, R.string.pause_tip_brush_title, R.string.pause_tip_brush, PauseAction.BRUSH),
)

/**
 * Pause card shown in its own window, so the whole game screen stays visible but dimmed
 * behind it. The inner card shows a different feature tip every time the game is paused.
 */
@Composable
fun PauseOverlay(
    state: GameUiState,
    onResume: () -> Unit,
    onTip: (PauseAction) -> Unit,
    onRestart: () -> Unit,
) {
    val colors = SudokuTheme.colors
    var confirmRestart by remember { mutableStateOf(false) }
    val tip = remember { PauseTips.random() }
    val cardShape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onResume,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .background(colors.paperAlt, cardShape)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.pause_title),
                color = colors.ink,
                fontSize = 26.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                PauseStat(
                    label = stringResource(R.string.stats_time),
                    value = formatTime(state.elapsedSeconds),
                    modifier = Modifier.weight(1f),
                )
                PauseStat(
                    label = stringResource(R.string.pause_stat_errors),
                    value = "${state.mistakes.coerceAtMost(3)}/3",
                    modifier = Modifier.weight(1f),
                )
                PauseStat(
                    label = stringResource(R.string.pause_stat_level),
                    value = stringResource(state.difficulty.labelRes()),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
            val tipEnabled = when (tip.action) {
                PauseAction.UNDO -> state.canUndo
                PauseAction.ERASE -> state.canErase
                PauseAction.HINT -> state.hintsRemaining > 0
                else -> true
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.brandWash)
                    .alpha(if (tipEnabled) 1f else 0.5f)
                    .clickable(
                        enabled = tipEnabled,
                        role = Role.Button,
                        onClick = { onTip(tip.action) },
                    )
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(colors.brand.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    SketchIcon(
                        icon = tip.icon,
                        tint = colors.brand,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(tip.titleRes),
                    color = colors.ink,
                    fontSize = 17.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(tip.descRes),
                    color = colors.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = AppFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(colors.buttonPrimary)
                    .clickable(role = Role.Button, onClick = onResume)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                SketchIcon(
                    icon = SketchIcon.PLAY,
                    tint = colors.buttonOnPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pause_resume_game),
                    color = colors.buttonOnPrimary,
                    fontSize = 18.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.pause_restart),
                color = colors.inkSoft,
                fontSize = 14.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button) { confirmRestart = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }

    if (confirmRestart) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text(stringResource(R.string.pause_restart_confirm_title)) },
            text = { Text(stringResource(R.string.pause_restart_confirm_body)) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        confirmRestart = false
                        onRestart()
                    },
                ) { Text(stringResource(R.string.pause_restart)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmRestart = false }) {
                    Text(stringResource(R.string.pause_restart_cancel))
                }
            },
        )
    }
}

@Composable
private fun PauseStat(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = SudokuTheme.colors

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = colors.inkSoft,
            fontSize = 13.sp,
            fontFamily = AppFont,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = colors.ink,
            fontSize = 17.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Centered victory panel: success mark, congratulations, stars, solving time and two buttons. */
@Composable
fun WinPanel(
    elapsedSeconds: Long,
    mistakes: Int,
    daily: Boolean = false,
    newRecord: Boolean = false,
    celebrate: Boolean = true,
    onNewGame: () -> Unit,
    onHome: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val stars = StarRating.starsForErrors(mistakes)
    val level = when {
        daily -> CelebrationLevel.DAILY
        stars == StarRating.MAX_STARS || newRecord -> CelebrationLevel.RICH
        else -> CelebrationLevel.NORMAL
    }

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
                fontSize = 26.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            val starsDescription = stringResource(R.string.win_stars, stars)
            VictoryStars(
                stars = stars,
                level = level,
                animate = celebrate,
                modifier = Modifier.semantics { contentDescription = starsDescription },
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
                    text = stringResource(R.string.win_back_menu),
                    primary = false,
                    onClick = onHome,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                WinButton(
                    text = stringResource(R.string.new_game),
                    primary = true,
                    onClick = onNewGame,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

private val StarGold = Color(0xFFFFB800)
private val CelebrationCoral = Color(0xFFFF7B68)

/** How rich the victory celebration is: plain win, 3 stars or record, or a daily challenge. */
internal enum class CelebrationLevel(val particles: Int, val reach: Int, val glow: Boolean) {
    NORMAL(6, 38, false),
    RICH(12, 56, true),
    DAILY(14, 62, true),
}

private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val y = x - 1f
    return 1f + c3 * y * y * y + c1 * y * y
}

/**
 * The earned stars pop in one after the other, each with a short burst of sparkles; richer
 * levels add a golden glow, and the daily challenge adds coral sparkles. The whole thing
 * lasts about 2.4 s. With [animate] off the stars are simply shown.
 */
@Composable
internal fun VictoryStars(
    stars: Int,
    level: CelebrationLevel,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val total = 2400f
    val clock = remember { androidx.compose.animation.core.Animatable(if (animate) 0f else total) }
    androidx.compose.runtime.LaunchedEffect(animate) {
        if (animate) {
            clock.snapTo(0f)
            clock.animateTo(
                total,
                androidx.compose.animation.core.tween(
                    total.toInt(),
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            )
        } else {
            clock.snapTo(total)
        }
    }

    val starStart = { i: Int -> 150f + i * 400f }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            if (t >= total) return@Canvas
            val step = 42.dp.toPx()
            val cy = size.height / 2f
            val accent = if (level == CelebrationLevel.DAILY) CelebrationCoral else StarGold

            if (level.glow) {
                val lastStart = starStart((stars - 1).coerceAtLeast(0))
                val p = ((t - lastStart) / 1100f).coerceIn(0f, 1f)
                if (stars > 0 && p > 0f && p < 1f) {
                    val a = kotlin.math.sin(p * PI.toFloat()) * 0.35f
                    drawCircle(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            listOf(accent.copy(alpha = a), Color.Transparent),
                            center = Offset(size.width / 2f, cy),
                            radius = 110.dp.toPx(),
                        ),
                        radius = 110.dp.toPx(),
                        center = Offset(size.width / 2f, cy),
                    )
                }
            }

            for (i in 0 until stars) {
                val p = ((t - starStart(i)) / 700f).coerceIn(0f, 1f)
                if (p <= 0f || p >= 1f) continue
                val cx = size.width / 2f + (i - 1) * step
                val ease = 1f - (1f - p) * (1f - p)
                for (k in 0 until level.particles) {
                    val angle = k * 2f * PI.toFloat() / level.particles + i * 0.7f
                    val dist = level.reach.dp.toPx() * ease * (0.7f + 0.3f * ((k * 7) % 3) / 2f)
                    val x = cx + cos(angle) * dist
                    val y = cy + sin(angle) * dist
                    val color = if (level == CelebrationLevel.DAILY && k % 2 == 1) CelebrationCoral else StarGold
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    val r = (if (k % 2 == 0) 3.dp.toPx() else 2.dp.toPx()) * (1f - 0.5f * p)
                    drawCircle(color.copy(alpha = alpha), r, Offset(x, y))
                    if (k % 3 == 0) {
                        val arm = r * 2.2f
                        drawLine(color.copy(alpha = alpha), Offset(x - arm, y), Offset(x + arm, y), 1.5.dp.toPx())
                        drawLine(color.copy(alpha = alpha), Offset(x, y - arm), Offset(x, y + arm), 1.5.dp.toPx())
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(StarRating.MAX_STARS) { index ->
                val earned = index < stars
                val scale = if (!earned) {
                    1f
                } else {
                    easeOutBack(((clock.value - starStart(index)) / 350f).coerceIn(0f, 1f))
                }
                StarMark(
                    filled = earned,
                    modifier = Modifier
                        .size(36.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
        }
    }
}

/** A five-point star: filled gold when earned, an empty outline otherwise. */
@Composable
internal fun StarMark(filled: Boolean, modifier: Modifier = Modifier) {
    val colors = SudokuTheme.colors
    val outline = colors.inkSoft.copy(alpha = 0.55f)

    Canvas(modifier) {
        val outer = size.minDimension / 2f
        val inner = outer * 0.45f
        val path = Path()
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = -PI / 2 + i * PI / 5
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat() + outer * 0.05f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (filled) {
            drawPath(path, StarGold)
        }
        drawPath(
            path,
            if (filled) StarGold else outline,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
        )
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
    val shape = ButtonMetrics.dialogShape
    val background = if (primary) {
        Modifier.background(Brush.verticalGradient(listOf(Color(0xFF3FCB74), Color(0xFF1FA657))), shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .heightIn(min = ButtonMetrics.dialogButtonMinHeight)
            .clip(shape)
            .then(background)
            .then(if (primary) Modifier else Modifier.border(1.5.dp, colors.brand, shape))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) Color.White else colors.brand,
            fontSize = 15.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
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
            .heightIn(min = ButtonMetrics.overlayButtonMinHeight)
            .widthIn(min = 120.dp),
        fill = if (primary) colors.buttonPrimary else colors.buttonSecondary,
        border = if (primary) colors.buttonPrimary else colors.buttonOutline,
        active = primary,
        seed = seed,
        shape = ButtonMetrics.dialogShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = if (primary) colors.buttonOnPrimary else colors.buttonOnSecondary,
            fontSize = 18.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
    }
}


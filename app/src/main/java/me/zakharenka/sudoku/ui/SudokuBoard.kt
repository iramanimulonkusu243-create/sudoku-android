package me.zakharenka.sudoku.ui

import androidx.compose.ui.geometry.CornerRadius
import me.zakharenka.sudoku.ui.theme.AppFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Text
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.Cell
import me.zakharenka.sudoku.ui.theme.SudokuTheme

/** Stroke width of the outer board frame. */
private val BoardFrameStroke = 2.5.dp

private val SelectedBlue = Color(0xFF5AB8FF)
private val SelectedGlow = Color(0xFFBFE6FF)
private val PeerBlue = Color(0xFF6CB9F5)
private val SameYellow = Color(0xFFFFD84D)
private val FlashGreen = Color(0xFF2ECC71)
private val FlashRed = Color(0xFFFF3B30)
private val DigitYellow = Color(0xFFFFE600)
private val ErrorRedOnDark = Color(0xFFFF4D4D)

private val EmptyCells = List(81) { Cell() }

/** Current board rotation in degrees; digits turn the opposite way to stay upright. */
internal val LocalBoardRotation = androidx.compose.runtime.compositionLocalOf { 0f }

@Composable
fun SudokuBoard(
    cells: List<Cell>,
    selectedIndex: Int?,
    highlightSameDigits: Boolean,
    gameId: Long,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    flash: me.zakharenka.sudoku.MoveFlash? = null,
    completion: me.zakharenka.sudoku.CompletionFlash? = null,
    digitFlash: me.zakharenka.sudoku.DigitFlash? = null,
    highlightDigit: Int = 0,
) {
    val colors = SudokuTheme.colors
    val displayCells = if (cells.size == 81) cells else EmptyCells
    val selectedValue = selectedIndex?.let { displayCells.getOrNull(it)?.value } ?: 0
    val highlightedDigit = if (highlightDigit in 1..9) highlightDigit else selectedValue

    // One linear clock drives every completion sweep: 0.5 s in total, the green fill
    // ripples through the nine cells in the first half and drains in the same order after.
    val sweep = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(completion?.token) {
        if (completion == null) return@LaunchedEffect
        sweep.snapTo(0f)
        sweep.animateTo(1f, androidx.compose.animation.core.tween(500, easing = androidx.compose.animation.core.LinearEasing))
    }
    val digitAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(digitFlash?.token) {
        if (digitFlash == null) return@LaunchedEffect
        digitAlpha.animateTo(1f, androidx.compose.animation.core.tween(250))
        digitAlpha.animateTo(0f, androidx.compose.animation.core.tween(250))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cellSize = maxWidth / 9

        Column(Modifier.fillMaxSize()) {
            repeat(9) { row ->
                Row(Modifier.weight(1f)) {
                    repeat(9) { col ->
                        val index = row * 9 + col
                        val cell = displayCells[index]

                        key(gameId, cells.size, index) {
                            SudokuCell(
                                cell = cell,
                                row = row,
                                col = col,
                                cellSize = cellSize,
                                selected = selectedIndex == index,
                                peer = selectedIndex != null &&
                                    selectedIndex != index &&
                                    arePeers(selectedIndex, index),
                                same = (highlightSameDigits || highlightDigit != 0) &&
                                    highlightedDigit != 0 &&
                                    selectedIndex != index &&
                                    cell.value == highlightedDigit,
                                highlightedNote = highlightedDigit.takeIf {
                                    (highlightSameDigits || highlightDigit != 0) &&
                                        it != 0 &&
                                        cell.notes.contains(it)
                                },
                                enabled = enabled,
                                flash = flash?.takeIf { it.index == index },
                                sweepOrder = completion?.order?.getOrNull(index) ?: -1,
                                sweepProgress = { sweep.value },
                                digitGlow = {
                                    if (digitFlash != null && cell.value == digitFlash.digit && !cell.error) digitAlpha.value else 0f
                                },
                                onClick = { onSelect(index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val cellPx = size.width / 9f

            // Thin lines first, so the 3x3 block separators are never cut.
            for (thick in listOf(false, true)) {
                for (index in 1..8) {
                    if ((index % 3 == 0) != thick) continue
                    val color = if (thick) colors.gridLineStrong else colors.gridLine
                    val width = if (thick) 2.5.dp.toPx() else 1.dp.toPx()
                    val offset = index * cellPx

                    drawLine(color, Offset(offset, 0f), Offset(offset, size.height), width)
                    drawLine(color, Offset(0f, offset), Offset(size.width, offset), width)
                }
            }
        }
    }
}

/** Outer border of the 9×9 grid, drawn above the cells and the overlays. */
@Composable
internal fun SudokuBoardFrame(modifier: Modifier = Modifier) {
    val colors = SudokuTheme.colors

    Canvas(modifier.fillMaxSize()) {
        val stroke = BoardFrameStroke.toPx()
        val corner = if (colors.scenic) 12.dp.toPx() - stroke / 2f else 0f
        drawRoundRect(
            color = colors.gridLineStrong,
            cornerRadius = CornerRadius(corner),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
private fun SudokuCell(
    cell: Cell,
    row: Int,
    col: Int,
    cellSize: Dp,
    selected: Boolean,
    peer: Boolean,
    same: Boolean,
    highlightedNote: Int?,
    enabled: Boolean,
    flash: me.zakharenka.sudoku.MoveFlash?,
    sweepOrder: Int,
    sweepProgress: () -> Float,
    digitGlow: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SudokuTheme.colors
    // Correct entry: one green pulse. Incorrect entry: two shorter red pulses.
    val flashAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(flash?.token) {
        val current = flash ?: return@LaunchedEffect
        val blinks = if (current.correct) 1 else 2
        val half = if (current.correct) 250 else 150
        repeat(blinks) {
            flashAlpha.animateTo(1f, androidx.compose.animation.core.tween(half))
            flashAlpha.animateTo(0f, androidx.compose.animation.core.tween(half))
        }
    }
    val flashColor = if (flash?.correct == false) FlashRed else FlashGreen
    // Selected cell: bright light blue with a luminous border. Row, column and 3x3 box share
    // one discreet light blue. Identical digits get a soft yellow glow. Errors are only a red
    // digit (no red fill), so ordinary cells stay transparent.
    val wash = when {
        selected -> colors.selectFill
        same -> colors.sameFill
        peer -> colors.peerFill
        else -> Color.Transparent
    }

    val textColor = when {
        cell.error -> if (colors.isDark) ErrorRedOnDark else colors.danger
        selected -> colors.ink
        same -> colors.ink
        cell.given -> colors.ink
        else -> if (colors.scenic) colors.accent else colors.brand
    }

    val interactionSource = remember { MutableInteractionSource() }
    val description = when {
        cell.error && cell.value != 0 -> stringResource(
            R.string.cell_error,
            row + 1,
            col + 1,
            cell.value,
        )
        cell.value != 0 && cell.given -> stringResource(
            R.string.cell_given,
            row + 1,
            col + 1,
            cell.value,
        )
        cell.value != 0 -> stringResource(
            R.string.cell_value,
            row + 1,
            col + 1,
            cell.value,
        )
        cell.notes.isNotEmpty() -> stringResource(
            R.string.cell_notes,
            row + 1,
            col + 1,
            cell.notes.sorted().joinToString(" "),
        )
        else -> stringResource(R.string.cell_empty, row + 1, col + 1)
    }

    Box(
        modifier = modifier
            .then(if (selected) Modifier.zIndex(1f) else Modifier)
            .drawBehind {
                drawRect(wash)
                if (flashAlpha.value > 0f) {
                    drawRect(flashColor.copy(alpha = 0.7f * flashAlpha.value))
                }
                if (sweepOrder >= 0) {
                    val t = sweepProgress()
                    val start = sweepOrder * 0.0556f
                    val on = ((t - start) / 0.04f).coerceIn(0f, 1f)
                    val off = ((t - 0.5f - start) / 0.04f).coerceIn(0f, 1f)
                    val a = on * (1f - off)
                    if (a > 0f) drawRect(FlashGreen.copy(alpha = 0.8f * a))
                }
                val glow = digitGlow()
                if (glow > 0f) {
                    drawRect(DigitYellow.copy(alpha = 0.85f * glow))
                }
                if (selected && colors.scenic) {
                    val outer = 3.dp.toPx()
                    drawRect(
                        color = SelectedGlow.copy(alpha = 0.35f),
                        topLeft = Offset(outer / 2f, outer / 2f),
                        size = Size(size.width - outer, size.height - outer),
                        style = Stroke(outer),
                    )
                    val inner = 1.5.dp.toPx()
                    drawRect(
                        color = SelectedGlow,
                        topLeft = Offset(inner / 2f, inner / 2f),
                        size = Size(size.width - inner, size.height - inner),
                        style = Stroke(inner),
                    )
                } else if (same && colors.scenic) {
                    val width = 1.5.dp.toPx()
                    drawRect(
                        color = SameYellow.copy(alpha = 0.45f),
                        topLeft = Offset(width / 2f, width / 2f),
                        size = Size(size.width - width, size.height - width),
                        style = Stroke(width),
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
                if (selected) {
                    liveRegion = LiveRegionMode.Polite
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Short, discreet motion when a digit is entered or erased.
        AnimatedContent(
            targetState = cell.value,
            transitionSpec = {
                if (targetState == 0) {
                    EnterTransition.None togetherWith
                        (fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.6f))
                } else {
                    (fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.7f)) togetherWith
                        fadeOut(tween(80))
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "cell-digit",
        ) { value ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (value != 0) {
                    DigitText(
                        value = value,
                        color = textColor,
                        size = cellSize * 0.66f,
                        bold = colors.scenic && (cell.given || cell.error),
                        thin = !colors.scenic,
                    )
                }
            }
        }

        if (cell.value == 0 && cell.notes.isNotEmpty()) {
            NotesGrid(
                notes = cell.notes,
                color = textColor,
                highlightedNote = highlightedNote,
                seed = 8_000 + row * 9 + col,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

/**
 * Notes are shown as a 3×3 mini-grid inside the cell: each candidate digit
 * keeps its standard position, from 1 in the top-left to 9 in the bottom-right.
 * A highlighted note paints only its own mini-cell, not the whole board cell.
 */
@Composable
private fun NotesGrid(
    notes: Set<Int>,
    color: Color,
    highlightedNote: Int?,
    seed: Int,
    modifier: Modifier = Modifier,
) {
    val colors = SudokuTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(1.dp),
    ) {
        for (row in 0..2) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                for (col in 0..2) {
                    val digit = row * 3 + col + 1
                    val highlighted = digit == highlightedNote && digit in notes

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (highlighted) {
                                    colors.highlight
                                } else {
                                    Color.Transparent
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val digitSize = minOf(maxWidth, maxHeight) * 0.88f

                        if (digit in notes) {
                            DigitText(
                                value = digit,
                                color = if (highlighted) colors.ink else color,
                                size = digitSize,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun arePeers(first: Int, second: Int): Boolean {
    if (first == second) {
        return false
    }

    val firstRow = first / 9
    val firstCol = first % 9
    val secondRow = second / 9
    val secondCol = second % 9

    return firstRow == secondRow ||
        firstCol == secondCol ||
        (firstRow / 3 == secondRow / 3 && firstCol / 3 == secondCol / 3)
}

/** A digit sized in dp, so the system font scale cannot make it overflow its cell. */
@Composable
internal fun DigitText(value: Int, color: Color, size: Dp, bold: Boolean = false, thin: Boolean = false) {
    val romanNumerals = LocalRomanNumerals.current
    val fontSize = with(LocalDensity.current) { size.toSp() } * if (romanNumerals) 0.62f else 1f
    val boardRotation = LocalBoardRotation.current

    Text(
        text = sudokuDigit(value, romanNumerals),
        color = color,
        maxLines = 1,
        modifier = if (boardRotation == 0f) {
            Modifier
        } else {
            Modifier.graphicsLayer { rotationZ = -boardRotation }
        },
        style = TextStyle(
            fontFamily = AppFont,
            fontWeight = if (bold) FontWeight.SemiBold else if (thin) FontWeight.Light else FontWeight.Normal,
            fontSize = fontSize,
            lineHeight = fontSize,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

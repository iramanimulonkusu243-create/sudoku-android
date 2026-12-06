package me.zakharenka.sudoku.ui

import android.view.Gravity
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.PI
import kotlin.math.sin
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.HintKind
import me.zakharenka.sudoku.game.HintPlan
import me.zakharenka.sudoku.game.HintRegion
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

private val RegionBlue = Color(0xFF5BB5FF)
private val TargetGreen = Color(0xFF2ECC71)
private val OutlineBlue = Color(0xFF2F7DEA)
private val CrossGray = Color(0xFF7A808A)

/**
 * Drawn above the real grid while a hint is explained: light-blue zone, green target cell,
 * blue outline, gray crosses (blinking in stage 2, still in stage 3) and the revealed digit.
 * The puzzle values themselves are never touched.
 */
@Composable
internal fun HintBoardOverlay(plan: HintPlan, stage: Int, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val rotation = LocalBoardRotation.current
    val brand = SudokuTheme.colors.brand
    val transition = rememberInfiniteTransition(label = "hint")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "hint-phase",
    )

    Canvas(modifier.fillMaxSize()) {
        val cell = size.width / 9f
        fun topLeft(index: Int) = Offset((index % 9) * cell, (index / 9) * cell)
        fun center(index: Int) = topLeft(index) + Offset(cell / 2f, cell / 2f)

        // Zone tint: the explained row/column/box (a naked single shows all three).
        val zone: Set<Int> = if (plan.kind == HintKind.NAKED_SINGLE) {
            val r = plan.target / 9
            val c = plan.target % 9
            (0 until 9).map { r * 9 + it }.toSet() + (0 until 9).map { it * 9 + c }.toSet() + plan.regionCells
        } else {
            plan.regionCells.toSet()
        }
        for (index in zone) {
            drawRect(RegionBlue.copy(alpha = 0.30f), topLeft(index), Size(cell, cell))
        }
        drawRect(TargetGreen.copy(alpha = 0.55f), topLeft(plan.target), Size(cell, cell))

        if (stage >= 2) {
            // Blue rounded outline around the explained zone.
            val rows = plan.regionCells.map { it / 9 }
            val cols = plan.regionCells.map { it % 9 }
            val left = cols.min() * cell
            val top = rows.min() * cell
            val w = (cols.max() - cols.min() + 1) * cell
            val h = (rows.max() - rows.min() + 1) * cell
            drawRoundRect(
                OutlineBlue,
                Offset(left + 1.5.dp.toPx(), top + 1.5.dp.toPx()),
                Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
                CornerRadius(10.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )

            plan.eliminated.forEachIndexed { k, index ->
                val alpha = if (stage == 2) {
                    0.45f + 0.45f * (0.5f + 0.5f * sin(2f * PI.toFloat() * (phase + k * 0.11f)))
                } else {
                    0.85f
                }
                val c = center(index)
                val arm = cell * 0.17f
                rotate(-rotation, pivot = c) {
                    val stroke = 3.dp.toPx()
                    drawLine(CrossGray.copy(alpha = alpha), c - Offset(arm, arm), c + Offset(arm, arm), stroke, StrokeCap.Round)
                    drawLine(CrossGray.copy(alpha = alpha), c - Offset(arm, -arm), c + Offset(arm, -arm), stroke, StrokeCap.Round)
                }
            }

            for (index in plan.blockers) {
                drawCircle(
                    OutlineBlue.copy(alpha = 0.85f),
                    radius = cell * 0.4f,
                    center = center(index),
                    style = Stroke(2.5.dp.toPx()),
                )
            }
        }

        if (stage == 3) {
            val pulse = 0.5f + 0.5f * sin(2f * PI.toFloat() * phase)
            val layout = measurer.measure(
                plan.number.toString(),
                TextStyle(
                    color = brand.copy(alpha = 0.78f + 0.22f * pulse),
                    fontSize = (cell * 0.55f / density / fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFont,
                ),
            )
            val c = center(plan.target)
            rotate(-rotation, pivot = c) {
                scale(1f + 0.07f * pulse, pivot = c) {
                    drawText(layout, topLeft = c - Offset(layout.size.width / 2f, layout.size.height / 2f))
                }
            }
        }
    }
}

/** White bottom sheet that walks through the three stages; the board stays visible above it. */
@Composable
internal fun HintSheet(
    plan: HintPlan,
    stage: Int,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val region = stringResource(
        when (plan.region) {
            HintRegion.ROW -> R.string.hint_region_row
            HintRegion.COLUMN -> R.string.hint_region_column
            HintRegion.BOX -> R.string.hint_region_box
        },
    )
    val number = plan.number.toString()
    val title = stringResource(if (plan.kind == HintKind.NAKED_SINGLE) R.string.hint_title_naked else R.string.hint_title_last)
    val text: AnnotatedString = when (stage) {
        1 -> AnnotatedString(stringResource(R.string.hint_stage1_desc))
        2 -> when (plan.kind) {
            HintKind.HIDDEN_SINGLE -> blueHighlight(stringResource(R.string.hint_stage2_hidden, region, number), listOf(region, number))
            HintKind.LAST_CELL -> blueHighlight(stringResource(R.string.hint_stage2_last, region, number), listOf(region, number))
            HintKind.NAKED_SINGLE -> AnnotatedString(stringResource(R.string.hint_stage2_naked))
        }
        else -> if (plan.kind == HintKind.NAKED_SINGLE) {
            blueHighlight(stringResource(R.string.hint_stage3_naked, number), listOf(number))
        } else {
            blueHighlight(stringResource(R.string.hint_stage3, number), listOf(number))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setGravity(Gravity.BOTTOM)
            window?.setDimAmount(0.4f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.paper)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = title,
                    color = colors.ink,
                    fontSize = 22.sp,
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                SketchIcon(
                    icon = SketchIcon.INFO,
                    tint = colors.brand,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Crossfade(targetState = stage to text, label = "hint-text") { (_, shown) ->
                Text(
                    text = shown,
                    color = colors.inkSoft,
                    fontSize = 17.sp,
                    fontFamily = AppFont,
                    modifier = Modifier.heightIn(min = 52.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (stage > 1) {
                    HintButton(stringResource(R.string.hint_back), filled = false, onClick = onBack)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                HintButton(
                    stringResource(if (stage < 3) R.string.hint_next else R.string.hint_apply),
                    filled = true,
                    onClick = if (stage < 3) onNext else onApply,
                )
            }
        }
    }
}

@Composable
private fun HintButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val colors = SudokuTheme.colors
    val shape = RoundedCornerShape(27.dp)

    Box(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .width(140.dp)
            .clip(shape)
            .then(
                if (filled) Modifier.background(colors.buttonPrimary)
                else Modifier.border(BorderStroke(2.dp, colors.brand), shape),
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (filled) colors.buttonOnPrimary else colors.brand,
            fontSize = 17.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

private fun blueHighlight(text: String, parts: List<String>): AnnotatedString = buildAnnotatedString {
    append(text)
    for (part in parts) {
        val start = text.indexOf(part)
        if (start >= 0) {
            addStyle(SpanStyle(color = Color(0xFF2F7DEA), fontWeight = FontWeight.Bold), start, start + part.length)
        }
    }
}

package me.zakharenka.sudoku.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import me.zakharenka.sudoku.audio.LocalGameAudio
import me.zakharenka.sudoku.audio.Sfx
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.game.Difficulty
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

private val WheelColors = listOf(
    Color(0xFF2ECC71),
    Color(0xFF3867E8),
    Color(0xFFFFB800),
    Color(0xFFFF7B68),
    Color(0xFF8E44AD),
)

/**
 * Lucky wheel that spins by itself when a daily challenge is started and picks its level.
 * The level is drawn first, then the wheel is animated so that it stops on that level.
 */
@Composable
internal fun LuckyWheelDialog(
    onResult: (Difficulty) -> Unit,
    onCancel: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val levels = Difficulty.entries
    val target = remember { levels[Random.nextInt(levels.size)] }
    val rotation = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }
    val sector = 360f / levels.size
    val measurer = rememberTextMeasurer()
    val labels = levels.map { stringResource(it.labelRes()) }

    val audio = LocalGameAudio.current

    // One tick each time the pointer passes a real boundary between two levels, so the
    // click rate follows the wheel's actual speed and stops as soon as the wheel does.
    LaunchedEffect(Unit) {
        var lastBoundary = 0
        snapshotFlow { rotation.value }.collect { angle ->
            val boundary = (angle / sector).toInt()
            if (boundary > lastBoundary) {
                audio?.play(Sfx.WHEEL_TICK)
            }
            lastBoundary = boundary
        }
    }

    LaunchedEffect(Unit) {
        audio?.play(Sfx.WHEEL_START)
        val center = levels.indexOf(target) * sector + sector / 2f
        val jitter = (Random.nextFloat() - 0.5f) * sector * 0.6f
        val finalAngle = 360f * 5 + (360f - center) + jitter
        rotation.animateTo(finalAngle, tween(3600, easing = FastOutSlowInEasing))
        finished = true
        audio?.play(Sfx.WHEEL_RESULT)
        delay(1300)
        onResult(target)
    }

    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .background(colors.paperAlt, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.wheel_title),
                color = colors.ink,
                fontSize = 22.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Box(contentAlignment = Alignment.TopCenter) {
                Canvas(
                    Modifier
                        .padding(top = 14.dp)
                        .size(240.dp),
                ) {
                    val radius = size.minDimension / 2f
                    rotate(rotation.value, pivot = center) {
                        levels.indices.forEach { i ->
                            val start = -90f + i * sector
                            drawArc(
                                color = WheelColors[i % WheelColors.size],
                                startAngle = start,
                                sweepAngle = sector,
                                useCenter = true,
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = start,
                                sweepAngle = sector,
                                useCenter = true,
                                style = Stroke(3.dp.toPx()),
                            )
                            val mid = (start + sector / 2f) * (PI.toFloat() / 180f)
                            val layout = measurer.measure(
                                labels[i],
                                TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            val r = radius * 0.62f
                            val cx = center.x + r * cos(mid)
                            val cy = center.y + r * sin(mid)
                            drawText(
                                layout,
                                topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
                            )
                        }
                    }
                    drawCircle(Color.White, radius = 14.dp.toPx(), center = center)
                    drawCircle(Color(0xFF3867E8), radius = 14.dp.toPx(), center = center, style = Stroke(3.dp.toPx()))
                }
                // Fixed pointer at the top of the wheel.
                Canvas(Modifier.size(width = 28.dp, height = 28.dp)) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, size.height)
                        close()
                    }
                    drawPath(path, Color(0xFFE53935))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (finished) {
                    stringResource(R.string.daily_level, stringResource(target.labelRes()))
                } else {
                    stringResource(R.string.wheel_spinning)
                },
                color = colors.ink,
                fontSize = 18.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

package me.zakharenka.sudoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RAY_COUNT = 24
private const val STAR_SLOTS = 8

/**
 * Blue "trophy" banner of the daily screen. The light rays turn slowly behind the trophy, and
 * small sparkles rotate on their own axis while they fade in and out at ever-changing places.
 * Everything animates inside the banner; the trophy itself never moves.
 */
@Composable
internal fun DailyHero(modifier: Modifier = Modifier) {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameMillis { time.floatValue = it / 1000f }
        }
    }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(shape)
            .clearAndSetSemantics { },
    ) {
        Canvas(Modifier.fillMaxWidth().height(230.dp)) {
            val t = time.floatValue
            val center = Offset(size.width / 2f, size.height * 0.52f)
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF2F7DEA), Color(0xFF3A86F0), Color(0xFF2E78E4))),
            )
            drawRays(center, t)
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0x995FBFFF), Color.Transparent),
                    center = center,
                    radius = size.width * 0.5f,
                ),
            )
            drawStars(t)
            drawTrophy(center)
        }
    }
}

private fun DrawScope.drawRays(center: Offset, t: Float) {
    val reach = size.width * 1.1f
    val step = 360f / RAY_COUNT
    // One full turn in 3 minutes: slow, but visible.
    rotate(degrees = t * 2f, pivot = center) {
        for (i in 0 until RAY_COUNT) {
            if (i % 2 != 0) continue
            // Each lit ray breathes at its own pace.
            val pulse = 0.5f + 0.5f * sin(t * 0.9f + i * 1.7f)
            val alpha = 0.10f + 0.12f * pulse
            val a0 = Math.toRadians((i * step).toDouble())
            val a1 = Math.toRadians(((i + 1) * step).toDouble())
            val path = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + reach * cos(a0).toFloat(), center.y + reach * sin(a0).toFloat())
                lineTo(center.x + reach * cos(a1).toFloat(), center.y + reach * sin(a1).toFloat())
                close()
            }
            drawPath(path, Color.White.copy(alpha = alpha))
        }
    }
}

private fun hash(a: Int, b: Int): Float {
    var h = a * 374761393 + b * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFFFF) / 16777215f
}

private fun DrawScope.drawStars(t: Float) {
    for (slot in 0 until STAR_SLOTS) {
        // Every slot has its own period and offset, so nothing is synchronised.
        val period = 4.5f + hash(slot, 1) * 3.5f
        val shifted = t + hash(slot, 2) * period
        val cycle = (shifted / period).toInt()
        val phase = (shifted / period) - cycle
        // Smooth fade in / out: 0 -> 1 -> 0 over the cycle.
        val fade = sin(phase * PI.toFloat()).let { it * it }
        val x = size.width * (0.06f + 0.88f * hash(slot * 31 + cycle, 3))
        val y = size.height * (0.08f + 0.84f * hash(slot * 17 + cycle, 4))
        val radius = (5f + 6f * hash(slot, 5)).dp.toPx()
        val spin = shifted * (20f + 30f * hash(slot, 6)) * if (slot % 2 == 0) 1f else -1f
        val twinkle = 0.75f + 0.25f * sin(t * 2.3f + slot * 2.1f)
        val alpha = (fade * twinkle * 0.9f).coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue
        rotate(degrees = spin, pivot = Offset(x, y)) {
            drawSparkle(Offset(x, y), radius, Color.White.copy(alpha = alpha))
        }
    }
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val k = r * 0.28f
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x + k * 0.4f, c.y - k * 0.4f, c.x + r, c.y)
        quadraticBezierTo(c.x + k * 0.4f, c.y + k * 0.4f, c.x, c.y + r)
        quadraticBezierTo(c.x - k * 0.4f, c.y + k * 0.4f, c.x - r, c.y)
        quadraticBezierTo(c.x - k * 0.4f, c.y - k * 0.4f, c.x, c.y - r)
        close()
    }
    drawPath(path, color)
}

/** A simple, original trophy drawn with paths; it is static. */
private fun DrawScope.drawTrophy(center: Offset) {
    val u = size.height / 230f
    val cx = center.x
    val steel = Brush.horizontalGradient(
        listOf(Color(0xFF2C3A66), Color(0xFF5A6AA0), Color(0xFF2C3A66)),
        startX = cx - 50 * u,
        endX = cx + 50 * u,
    )
    val dark = Color(0xFF141C3A)

    // Handles
    val handle = Stroke(width = 7 * u, cap = StrokeCap.Round)
    for (side in listOf(-1f, 1f)) {
        val p = Path().apply {
            moveTo(cx + side * 46 * u, 62 * u)
            cubicTo(
                cx + side * 88 * u, 52 * u,
                cx + side * 84 * u, 110 * u,
                cx + side * 36 * u, 112 * u,
            )
        }
        drawPath(p, Color(0xFF4A5A90), style = handle)
    }

    // Cup
    val cup = Path().apply {
        moveTo(cx - 52 * u, 56 * u)
        lineTo(cx + 52 * u, 56 * u)
        cubicTo(cx + 52 * u, 100 * u, cx + 30 * u, 118 * u, cx + 10 * u, 124 * u)
        lineTo(cx - 10 * u, 124 * u)
        cubicTo(cx - 30 * u, 118 * u, cx - 52 * u, 100 * u, cx - 52 * u, 56 * u)
        close()
    }
    drawPath(cup, steel)
    // Rim and lid
    drawRoundRect(Color(0xFF3B4A7C), Offset(cx - 56 * u, 50 * u), Size(112 * u, 10 * u), androidx.compose.ui.geometry.CornerRadius(5 * u))
    drawCircle(Color(0xFF5A6AA0), 5 * u, Offset(cx, 44 * u))
    // Soft highlight on the cup
    drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(cx - 34 * u, 66 * u), Size(10 * u, 34 * u), androidx.compose.ui.geometry.CornerRadius(5 * u))

    // Stem
    drawRect(Color(0xFF3B4A7C), Offset(cx - 7 * u, 124 * u), Size(14 * u, 26 * u))
    // Dome and base
    val dome = Path().apply {
        moveTo(cx - 36 * u, 172 * u)
        cubicTo(cx - 36 * u, 140 * u, cx - 14 * u, 148 * u, cx, 148 * u)
        cubicTo(cx + 14 * u, 148 * u, cx + 36 * u, 140 * u, cx + 36 * u, 172 * u)
        close()
    }
    drawPath(dome, steel)
    drawRoundRect(dark, Offset(cx - 52 * u, 170 * u), Size(104 * u, 30 * u), androidx.compose.ui.geometry.CornerRadius(6 * u))
    drawRoundRect(Color(0xFF6C7BB0), Offset(cx - 16 * u, 178 * u), Size(32 * u, 14 * u), androidx.compose.ui.geometry.CornerRadius(3 * u))
}

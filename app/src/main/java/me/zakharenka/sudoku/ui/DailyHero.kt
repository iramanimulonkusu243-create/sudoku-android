package me.zakharenka.sudoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RAY_COUNT = 36
private const val STAR_SLOTS = 8

/**
 * Full-width blue banner of the daily screen: month title and arrows, the owner's trophy picture
 * (never animated), slowly turning light rays and sparkles that spin and fade in and out.
 */
@Composable
internal fun DailyHero(
    title: String,
    prevLabel: String,
    nextLabel: String,
    rewardsLabel: String,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRewards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameMillis { time.floatValue = it / 1000f }
        }
    }
    // The banner goes under the status bar: the screen applies no top inset here.
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp + statusBar),
    ) {
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
            val t = time.floatValue
            val center = Offset(size.width / 2f, size.height * 0.58f)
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
        }

        // The trophy picture stays perfectly still.
        Image(
            painter = painterResource(R.drawable.daily_trophy),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .height(230.dp),
        )

        Text(
            text = title,
            color = Color.White,
            fontSize = 24.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBar + 14.dp),
        )
        // Small clickable trophy, top right: opens the rewards.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = statusBar + 6.dp, end = 12.dp)
                .size(44.dp)
                .clip(CircleShape)
                .semantics { contentDescription = rewardsLabel }
                .clickable(role = Role.Button, onClick = onRewards),
            contentAlignment = Alignment.Center,
        ) {
            SketchIcon(icon = SketchIcon.TROPHY, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        HeroArrow(prevLabel, forward = false, enabled = canPrev, onClick = onPrev, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp))
        HeroArrow(nextLabel, forward = true, enabled = canNext, onClick = onNext, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp))
    }
}

@Composable
private fun HeroArrow(label: String, forward: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp).clearAndSetSemantics { }) {
            val w = size.width
            val h = size.height
            val x0 = if (forward) w * 0.3f else w * 0.7f
            val x1 = if (forward) w * 0.7f else w * 0.3f
            val path = Path().apply {
                moveTo(x0, h * 0.1f)
                lineTo(x1, h * 0.5f)
                lineTo(x0, h * 0.9f)
            }
            drawPath(path, Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawRays(center: Offset, t: Float) {
    val reach = size.width * 1.1f
    val step = 360f / RAY_COUNT
    // One full turn per minute (3x faster).
    rotate(degrees = t * 6f, pivot = center) {
        for (i in 0 until RAY_COUNT) {
            if (i % 2 != 0) continue
            // Each lit ray breathes at its own pace.
            val pulse = 0.5f + 0.5f * sin(t * 2.7f + i * 1.7f)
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
        val period = 1.5f + hash(slot, 1) * 1.2f
        val shifted = t + hash(slot, 2) * period
        val cycle = (shifted / period).toInt()
        val phase = (shifted / period) - cycle
        // Smooth fade in / out: 0 -> 1 -> 0 over the cycle.
        val fade = sin(phase * PI.toFloat()).let { it * it }
        val x = size.width * (0.06f + 0.88f * hash(slot * 31 + cycle, 3))
        val y = size.height * (0.08f + 0.84f * hash(slot * 17 + cycle, 4))
        val radius = (5f + 6f * hash(slot, 5)).dp.toPx()
        val spin = shifted * (60f + 90f * hash(slot, 6)) * if (slot % 2 == 0) 1f else -1f
        val twinkle = 0.75f + 0.25f * sin(t * 6.9f + slot * 2.1f)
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


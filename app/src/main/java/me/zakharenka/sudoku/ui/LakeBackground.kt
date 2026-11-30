package me.zakharenka.sudoku.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Original sunset-over-a-lake scenery, drawn in code (no third-party image). */
internal fun DrawScope.lakeBackground() {
    val w = size.width
    val h = size.height
    val shore = h * 0.46f

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF3F5C8C),
            0.45f to Color(0xFF9A87AE),
            0.8f to Color(0xFFEBA98F),
            1f to Color(0xFFFFD79A),
            endY = shore,
        ),
        size = Size(w, shore),
    )
    val sun = Offset(w * 0.88f, shore - h * 0.035f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xCCFFF0C2), Color(0x00FFD08A)),
            center = sun,
            radius = w * 0.45f,
        ),
        radius = w * 0.45f,
        center = sun,
    )
    drawCircle(Color(0xFFFFF3CF), w * 0.045f, sun)

    fun ridge(color: Color, vararg points: Pair<Float, Float>) {
        val path = Path().apply {
            moveTo(0f, shore)
            points.forEach { (x, y) -> lineTo(w * x, shore - h * y) }
            lineTo(w, shore)
            close()
        }
        drawPath(path, color)
    }
    ridge(
        Color(0xFF6E6E92),
        0f to 0.09f, 0.18f to 0.13f, 0.34f to 0.06f, 0.55f to 0.11f,
        0.72f to 0.05f, 0.9f to 0.02f, 1f to 0.07f,
    )
    ridge(
        Color(0xFF294F5E),
        0f to 0.14f, 0.12f to 0.1f, 0.26f to 0.04f, 0.42f to 0.055f,
        0.6f to 0.015f, 0.8f to 0.035f, 1f to 0.012f,
    )

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFFE3A98C),
            0.35f to Color(0xFF6C7595),
            1f to Color(0xFF0B2E38),
            startY = shore,
            endY = h,
        ),
        topLeft = Offset(0f, shore),
        size = Size(w, h - shore),
    )
    // Sun reflection and calm ripples.
    for (index in 0 until 14) {
        val y = shore + h * 0.012f + index * h * 0.017f
        val half = w * (0.025f + (index % 3) * 0.018f)
        drawLine(
            color = Color(0xFFFFE2AE).copy(alpha = 0.55f - index * 0.033f),
            start = Offset(sun.x - half, y),
            end = Offset(sun.x + half, y),
            strokeWidth = h * 0.0025f,
        )
    }
    // Darkens the area behind the controls so that labels stay readable.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0x00062029), Color(0xB3062029)),
            startY = h * 0.55f,
            endY = h * 0.8f,
        ),
        topLeft = Offset(0f, h * 0.55f),
        size = Size(w, h * 0.45f),
    )
}

package me.zakharenka.sudoku.ui.sketch

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class SketchIcon {
    UNDO,
    ERASE,
    NOTES,
    HINT,
    PAUSE,
    PLAY,
    PLUS,
    REFRESH,
    TROPHY,
    INFO,
    SETTINGS,
    CLOCK,
    CLOSE,
    LANGUAGE,
    HISTORY,
    EXPORT,
    IMPORT,
    CHECK,
    HOME,
    CALENDAR,
    STATS,
    BACK,
    USER,
    ROTATE,
    PALETTE,
    SHARE,
}

/**
 * The app's unified clean vector icon family. Icons share rounded caps/joins
 * and a consistent 2 dp default stroke; callers may use the same family at
 * larger sizes for emphasis without changing its visual style.
 */
@Composable
fun SketchIcon(
    icon: SketchIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.0.dp,
) {
    // Alternative way to change an icon without touching the code: add a drawable
    // named ic_custom_<icon>, e.g. res/drawable/ic_custom_settings.xml (vector) or .png.
    // See docs/custom-icons.md.
    val context = LocalContext.current
    val overrideId = remember(icon) { customIconResource(context, icon) }

    if (overrideId != 0) {
        Icon(
            painter = painterResource(overrideId),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    } else {
        BuiltInSketchIcon(icon, tint, modifier, strokeWidth)
    }
}

@SuppressLint("DiscouragedApi")
private fun customIconResource(context: Context, icon: SketchIcon): Int =
    context.resources.getIdentifier("ic_custom_" + icon.name.lowercase(), "drawable", context.packageName)

@Composable
private fun BuiltInSketchIcon(
    icon: SketchIcon,
    tint: Color,
    modifier: Modifier,
    strokeWidth: Dp,
) {
    Canvas(modifier) {
        val side = min(size.width, size.height)
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val stroke = strokeWidth.toPx()

        fun point(x: Float, y: Float): Offset =
            Offset(centerX + x * side, centerY + y * side)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float, seed: Int, width: Float = stroke) {
            sketchLine(point(x1, y1), point(x2, y2), tint, width, seed, wobble = 0.8f)
        }

        fun ofsLine(y: Float, seed: Int, width: Float = stroke) {
            line(-0.22f, y, 0.26f, y, seed, width)
        }

        fun circle(radius: Float, seed: Int, width: Float = stroke) {
            sketchOval(
                center = point(0f, 0f),
                radiusX = radius * side,
                radiusY = radius * side,
                color = tint,
                strokeWidth = width,
                seed = seed,
                wobble = 0.5f,
            )
        }

        when (icon) {
            SketchIcon.UNDO -> {
                val path = Path().apply {
                    val start = point(0.24f, 0.24f)
                    moveTo(start.x, start.y)
                    val c1 = point(0.24f, -0.1f)
                    val c2 = point(0.04f, -0.1f)
                    val end = point(-0.22f, -0.1f)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                line(-0.22f, -0.1f, -0.04f, -0.21f, 11)
                line(-0.22f, -0.1f, -0.04f, 0.01f, 12)
            }

            SketchIcon.ERASE -> {
                val path = Path().apply {
                    val first = point(-0.28f, 0.1f)
                    moveTo(first.x, first.y)
                    listOf(
                        point(-0.05f, -0.24f),
                        point(0.28f, -0.02f),
                        point(0.05f, 0.3f),
                    ).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                line(-0.13f, 0.03f, 0.12f, 0.2f, 13)
            }

            SketchIcon.NOTES -> {
                line(-0.22f, 0.24f, 0.22f, -0.22f, 14, stroke)
                line(-0.3f, 0.3f, -0.22f, 0.24f, 15)
                line(-0.3f, 0.3f, -0.14f, 0.3f, 16)
                line(-0.14f, 0.3f, -0.22f, 0.24f, 17)
            }

            SketchIcon.HINT -> {
                sketchOval(
                    center = point(0f, -0.08f),
                    radiusX = 0.16f * side,
                    radiusY = 0.19f * side,
                    color = tint,
                    strokeWidth = stroke,
                    seed = 18,
                    wobble = 0.6f,
                )
                line(-0.09f, 0.16f, 0.09f, 0.16f, 19)
                line(-0.06f, 0.23f, 0.06f, 0.23f, 20)
                line(-0.03f, 0.3f, 0.03f, 0.3f, 21)
            }

            SketchIcon.PAUSE -> {
                line(-0.12f, -0.24f, -0.12f, 0.24f, 22, stroke)
                line(0.12f, -0.24f, 0.12f, 0.24f, 23, stroke)
            }

            SketchIcon.PLAY -> {
                line(-0.14f, -0.24f, -0.14f, 0.24f, 22, stroke)
                line(-0.14f, 0.24f, 0.24f, 0f, 23, stroke)
                line(0.24f, 0f, -0.14f, -0.24f, 24, stroke)
            }

            SketchIcon.PLUS -> {
                line(-0.24f, 0f, 0.24f, 0f, 40)
                line(0f, -0.24f, 0f, 0.24f, 41)
            }

            SketchIcon.REFRESH -> {
                val radius = 0.21f * side
                val startAngle = 60f
                val sweepAngle = 270f
                val segments = 16

                repeat(segments) { index ->
                    val from = (startAngle + sweepAngle * index / segments) * PI / 180.0
                    val to = (startAngle + sweepAngle * (index + 1) / segments) * PI / 180.0
                    sketchLine(
                        start = Offset(
                            centerX + cos(from).toFloat() * radius,
                            centerY + sin(from).toFloat() * radius,
                        ),
                        end = Offset(
                            centerX + cos(to).toFloat() * radius,
                            centerY + sin(to).toFloat() * radius,
                        ),
                        color = tint,
                        strokeWidth = stroke,
                        seed = 24 + index,
                        wobble = 0.25f,
                        passes = 1,
                    )
                }

                val angle = (startAngle + sweepAngle) * PI / 180.0
                val base = Offset(
                    centerX + cos(angle).toFloat() * radius,
                    centerY + sin(angle).toFloat() * radius,
                )
                val tangent = Offset(
                    -sin(angle).toFloat(),
                    cos(angle).toFloat(),
                )
                val tip = base + tangent * (0.16f * side)
                val normal = Offset(-tangent.y, tangent.x) * (0.1f * side)
                sketchLine(
                    tip,
                    base + normal,
                    tint,
                    stroke,
                    45,
                    0.25f,
                    passes = 1,
                )
                sketchLine(
                    tip,
                    base - normal,
                    tint,
                    stroke,
                    46,
                    0.25f,
                    passes = 1,
                )
            }

            SketchIcon.TROPHY -> {
                val path = Path().apply {
                    val start = point(-0.18f, -0.2f)
                    moveTo(start.x, start.y)
                    lineTo(point(-0.18f, 0f).x, point(-0.18f, 0f).y)
                    val c1 = point(-0.1f, 0.22f)
                    val c2 = point(0.1f, 0.22f)
                    val end = point(0.18f, 0f)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                    lineTo(point(0.18f, -0.2f).x, point(0.18f, -0.2f).y)
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                line(-0.18f, -0.12f, -0.3f, -0.08f, 26)
                line(-0.3f, -0.08f, -0.18f, 0.02f, 27)
                line(0.18f, -0.12f, 0.3f, -0.08f, 28)
                line(0.3f, -0.08f, 0.18f, 0.02f, 29)
                line(0f, 0.22f, 0f, 0.32f, 30)
                line(-0.12f, 0.34f, 0.12f, 0.34f, 31)
            }

            SketchIcon.INFO -> {
                circle(0.28f, 32)
                drawCircle(tint, radius = 0.03f * side, center = point(0f, -0.12f))
                line(0f, -0.02f, 0f, 0.16f, 33, stroke)
            }

            SketchIcon.SETTINGS -> {
                circle(0.22f, 34)
                circle(0.09f, 35)
                repeat(8) { index ->
                    val angle = index * PI / 4.0
                    val innerX = cos(angle).toFloat() * 0.22f
                    val innerY = sin(angle).toFloat() * 0.22f
                    val outerX = cos(angle).toFloat() * 0.32f
                    val outerY = sin(angle).toFloat() * 0.32f
                    line(innerX, innerY, outerX, outerY, 36 + index, stroke)
                }
            }

            SketchIcon.CLOCK -> {
                circle(0.28f, 44)
                line(0f, 0f, 0f, -0.16f, 45, stroke)
                line(0f, 0f, 0.12f, 0.06f, 46, stroke)
            }

            SketchIcon.CLOSE -> {
                line(-0.2f, -0.2f, 0.2f, 0.2f, 47)
                line(-0.2f, 0.2f, 0.2f, -0.2f, 48)
            }

            SketchIcon.LANGUAGE -> {
                circle(0.28f, 49)
                sketchOval(
                    center = point(0f, 0f),
                    radiusX = 0.13f * side,
                    radiusY = 0.28f * side,
                    color = tint,
                    strokeWidth = stroke,
                    seed = 50,
                    wobble = 0.5f,
                )
                line(-0.27f, 0f, 0.27f, 0f, 51)
                line(-0.24f, -0.13f, 0.24f, -0.13f, 52, stroke)
                line(-0.24f, 0.13f, 0.24f, 0.13f, 53, stroke)
            }

            SketchIcon.HISTORY -> {
                ofsLine(-0.18f, 54, stroke)
                ofsLine(0.02f, 55, stroke)
                ofsLine(0.22f, 56, stroke)
                drawCircle(tint, radius = 0.028f * side, center = point(-0.29f, -0.18f))
                drawCircle(tint, radius = 0.028f * side, center = point(-0.29f, 0.02f))
                drawCircle(tint, radius = 0.028f * side, center = point(-0.29f, 0.22f))
            }

            SketchIcon.EXPORT -> {
                line(-0.3f, 0.2f, -0.3f, 0.32f, 57)
                line(-0.3f, 0.32f, 0.3f, 0.32f, 58)
                line(0.3f, 0.2f, 0.3f, 0.32f, 59)
                line(0f, 0.14f, 0f, -0.28f, 60, stroke)
                line(0f, -0.28f, -0.14f, -0.12f, 61)
                line(0f, -0.28f, 0.14f, -0.12f, 62)
            }

            SketchIcon.IMPORT -> {
                line(-0.3f, 0.2f, -0.3f, 0.32f, 63)
                line(-0.3f, 0.32f, 0.3f, 0.32f, 64)
                line(0.3f, 0.2f, 0.3f, 0.32f, 65)
                line(0f, -0.28f, 0f, 0.14f, 66, stroke)
                line(0f, 0.14f, -0.14f, -0.02f, 67)
                line(0f, 0.14f, 0.14f, -0.02f, 68)
            }

            SketchIcon.ROTATE -> {
                drawArc(
                    color = tint,
                    startAngle = -60f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = point(-0.24f, -0.24f),
                    size = Size(0.48f * side, 0.48f * side),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                line(0.12f, -0.21f, 0.28f, -0.2f, 82)
                line(0.12f, -0.21f, 0.15f, -0.37f, 83)
            }

            SketchIcon.PALETTE -> {
                // Painter's palette: a blob outline with four colour dots.
                val blob = Path().apply {
                    val a = point(0f, -0.32f)
                    moveTo(a.x, a.y)
                    cubicTo(point(0.3f, -0.32f).x, point(0.3f, -0.32f).y, point(0.4f, -0.05f).x, point(0.4f, -0.05f).y, point(0.3f, 0.14f).x, point(0.3f, 0.14f).y)
                    cubicTo(point(0.22f, 0.3f).x, point(0.22f, 0.3f).y, point(0.08f, 0.14f).x, point(0.08f, 0.14f).y, point(0.04f, 0.22f).x, point(0.04f, 0.22f).y)
                    cubicTo(point(0f, 0.34f).x, point(0f, 0.34f).y, point(-0.14f, 0.34f).x, point(-0.14f, 0.34f).y, point(-0.26f, 0.26f).x, point(-0.26f, 0.26f).y)
                    cubicTo(point(-0.44f, 0.12f).x, point(-0.44f, 0.12f).y, point(-0.42f, -0.32f).x, point(-0.42f, -0.32f).y, point(0f, -0.32f).x, point(0f, -0.32f).y)
                    close()
                }
                drawPath(blob, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                listOf(-0.24f to -0.08f, -0.14f to -0.2f, 0.02f to -0.2f, -0.26f to 0.1f).forEach { (x, y) ->
                    drawCircle(tint, radius = stroke * 0.8f, center = point(x, y))
                }
            }

            SketchIcon.SHARE -> {
                // Open square with an arrow leaving through its top-right corner.
                line(-0.3f, -0.3f, 0.02f, -0.3f, 90)
                line(-0.3f, -0.3f, -0.3f, 0.3f, 91)
                line(-0.3f, 0.3f, 0.3f, 0.3f, 92)
                line(0.3f, 0.3f, 0.3f, -0.02f, 93)
                line(-0.02f, 0.02f, 0.32f, -0.32f, 94)
                line(0.32f, -0.32f, 0.12f, -0.32f, 95)
                line(0.32f, -0.32f, 0.32f, -0.12f, 96)
            }

            SketchIcon.HOME -> {
                line(-0.3f, -0.02f, 0f, -0.28f, 60)
                line(0f, -0.28f, 0.3f, -0.02f, 61)
                line(-0.2f, -0.02f, -0.2f, 0.28f, 62)
                line(0.2f, -0.02f, 0.2f, 0.28f, 63)
                line(-0.2f, 0.28f, 0.2f, 0.28f, 64)
            }

            SketchIcon.CALENDAR -> {
                line(-0.28f, -0.2f, 0.28f, -0.2f, 65)
                line(-0.28f, 0.28f, 0.28f, 0.28f, 66)
                line(-0.28f, -0.2f, -0.28f, 0.28f, 67)
                line(0.28f, -0.2f, 0.28f, 0.28f, 68)
                line(-0.28f, -0.06f, 0.28f, -0.06f, 69)
                line(-0.14f, -0.3f, -0.14f, -0.14f, 70)
                line(0.14f, -0.3f, 0.14f, -0.14f, 71)
            }

            SketchIcon.STATS -> {
                line(-0.2f, 0.28f, -0.2f, 0.06f, 72, stroke)
                line(0f, 0.28f, 0f, -0.1f, 73, stroke)
                line(0.2f, 0.28f, 0.2f, -0.24f, 74, stroke)
                line(-0.3f, 0.32f, 0.3f, 0.32f, 75)
            }

            SketchIcon.BACK -> {
                line(0.22f, 0f, -0.22f, 0f, 76)
                line(-0.22f, 0f, -0.04f, -0.18f, 77)
                line(-0.22f, 0f, -0.04f, 0.18f, 78)
            }

            SketchIcon.USER -> {
                drawCircle(
                    color = tint,
                    radius = 0.13f * side,
                    center = point(0f, -0.14f),
                    style = Stroke(stroke),
                )
                line(-0.26f, 0.3f, -0.2f, 0.14f, 79)
                line(-0.2f, 0.14f, 0.2f, 0.14f, 80)
                line(0.2f, 0.14f, 0.26f, 0.3f, 81)
            }

            SketchIcon.CHECK -> {
                line(-0.28f, 0f, -0.06f, 0.2f, 70, stroke)
                line(-0.06f, 0.2f, 0.28f, -0.22f, 71, stroke)
            }
        }
    }
}

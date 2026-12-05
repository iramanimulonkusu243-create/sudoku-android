package me.zakharenka.sudoku.ui.sketch

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.zakharenka.sudoku.ui.ButtonMetrics
import me.zakharenka.sudoku.ui.theme.SudokuTheme

// Clean geometric primitives. The seed/wobble parameters are kept so that
// existing callers stay unchanged; they no longer affect the drawing.
fun DrawScope.sketchLine(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    seed: Int,
    wobble: Float = 0f,
    passes: Int = 1,
) {
    drawLine(color, start, end, strokeWidth, StrokeCap.Round)
}

fun DrawScope.sketchRect(
    topLeft: Offset,
    size: Size,
    color: Color,
    strokeWidth: Float,
    seed: Int,
    wobble: Float = 0f,
    passes: Int = 1,
) {
    drawRect(color, topLeft, size, style = Stroke(width = strokeWidth))
}

fun DrawScope.sketchFill(
    topLeft: Offset,
    size: Size,
    color: Color,
    seed: Int,
    wobble: Float = 0f,
) {
    drawRect(color, topLeft, size)
}

fun DrawScope.sketchOval(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    color: Color,
    strokeWidth: Float,
    seed: Int,
    wobble: Float = 0f,
) {
    drawOval(
        color = color,
        topLeft = Offset(center.x - radiusX, center.y - radiusY),
        size = Size(radiusX * 2f, radiusY * 2f),
        style = Stroke(width = strokeWidth),
    )
}

fun DrawScope.paperTexture(
    base: Color,
    speckle: Color,
    seed: Int,
) {
    drawRect(base)
}

@Composable
fun SketchSurface(
    modifier: Modifier = Modifier,
    fill: Color,
    border: Color?,
    strokeWidth: Dp = 1.dp,
    seed: Int = 0,
    shadow: Color? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .then(if (border == null) Modifier else Modifier.border(strokeWidth, border, shape))
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** A square button is drawn as a circle; a wider one as a pill, unless [shape] is given. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun SketchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    fill: Color,
    border: Color,
    active: Boolean = false,
    seed: Int = 0,
    shape: Shape = ButtonMetrics.iconShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    description: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = SudokuTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val background = when {
        !enabled -> colors.buttonDisabled
        pressed -> colors.buttonPressed
        active -> colors.buttonSelected
        else -> fill
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.82f)
            .then(
                if (description == null) {
                    Modifier
                } else {
                    Modifier.semantics {
                        contentDescription = description
                        if (!enabled) {
                            disabled()
                        }
                        selected = active
                    }
                },
            )
            .clip(shape)
            .background(background)
            .border(
                width = when {
                    focused -> 2.5.dp
                    active -> 2.dp
                    else -> 1.dp
                },
                color = when {
                    focused -> colors.buttonFocused
                    active -> colors.buttonPrimary
                    else -> colors.buttonOutline
                },
                shape = shape,
            )
            .combinedClickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = indication,
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun SketchSpinner(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "sketch-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "sketch-spinner-angle",
    )

    Canvas(modifier) {
        rotate(angle) {
            val stroke = 2.dp.toPx()
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

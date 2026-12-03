package me.zakharenka.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import me.zakharenka.sudoku.ui.sketch.SketchButton
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

/** The player's own landscape photo for the lake theme; plain paper for the other themes. */
@Composable
internal fun AppBackground() {
    val colors = SudokuTheme.colors

    if (colors.scenic) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(me.zakharenka.sudoku.R.drawable.default_landscape),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
    } else {
        // Transparency-style checkerboard is confined to the wallpaper layer.
        // Game panels, the 9x9 board and controls keep their own opaque surfaces.
        Canvas(Modifier.fillMaxSize()) {
            val tileSize = 18.dp.toPx()
            val tileA = if (colors.isDark) Color(0xFF111317) else Color(0xFFF8F8F8)
            val tileB = if (colors.isDark) Color(0xFF292B30) else Color(0xFFE5E5E5)

            drawRect(tileA)
            val columns = (size.width / tileSize).toInt() + 1
            val rows = (size.height / tileSize).toInt() + 1
            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    if ((row + column) % 2 == 1) {
                        drawRect(
                            color = tileB,
                            topLeft = Offset(column * tileSize, row * tileSize),
                            size = Size(tileSize, tileSize),
                        )
                    }
                }
            }
        }
    }
}

private val ContentMaxWidth = 560.dp

/** Scrollable, centred column used by the three main screens; adapts to any width. */
@Composable
internal fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SudokuTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.paperSunken)
            .border(1.dp, colors.gridLine, shape)
            .padding(16.dp),
        content = content,
    )
}

@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subtitle: String? = null,
) {
    val colors = SudokuTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val background = when {
        !enabled -> colors.buttonDisabled
        pressed -> colors.buttonPressed
        else -> colors.buttonPrimary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homePrimaryHeight)
            .alpha(1f)
            .shadow(elevation = if (pressed) 0.dp else 3.dp, shape = ButtonMetrics.pillShape)
            .clip(ButtonMetrics.pillShape)
            .background(background)
            .then(
                when {
                    focused -> Modifier.border(2.5.dp, colors.buttonFocused, ButtonMetrics.pillShape)
                    pressed -> Modifier.border(1.dp, colors.buttonPrimary, ButtonMetrics.pillShape)
                    else -> Modifier
                },
            )
            .clickable(enabled = enabled, interactionSource = interaction, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = when {
                    !enabled -> colors.inkSoft
                    pressed -> colors.buttonOnSecondary
                    else -> colors.buttonOnPrimary
                },
                fontSize = 19.sp,
                fontFamily = AppFont,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = when {
                        !enabled -> colors.inkSoft
                        pressed -> colors.buttonOnSecondary.copy(alpha = 0.86f)
                        else -> colors.buttonOnPrimary.copy(alpha = 0.86f)
                    },
                    fontSize = 13.sp,
                    fontFamily = AppFont,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SudokuTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val background = when {
        !enabled -> colors.buttonDisabled
        pressed -> colors.buttonPressed
        else -> colors.buttonSecondary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ButtonMetrics.homeSecondaryHeight)
            .alpha(1f)
            .shadow(elevation = if (pressed) 0.dp else 1.5.dp, shape = ButtonMetrics.pillShape)
            .clip(ButtonMetrics.pillShape)
            .background(background)
            .border(
                width = if (focused) 2.5.dp else 1.5.dp,
                color = if (focused) colors.buttonFocused else colors.buttonOutline,
                shape = ButtonMetrics.pillShape,
            )
            .clickable(enabled = enabled, interactionSource = interaction, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) colors.buttonOnSecondary else colors.inkSoft,
            fontSize = 19.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ShellIconButton(
    icon: SketchIcon,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = SudokuTheme.colors

    SketchButton(
        onClick = onClick,
        modifier = Modifier.size(ButtonMetrics.toolbarIconSize),
        enabled = enabled,
        fill = colors.paperSunken,
        border = colors.gridLine,
        contentPadding = PaddingValues(0.dp),
        description = description,
    ) {
        me.zakharenka.sudoku.ui.sketch.SketchIcon(
            icon = icon,
            tint = colors.inkSoft,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
internal fun StatRow(label: String, value: String) {
    val colors = SudokuTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.inkSoft,
            fontSize = 17.sp,
            fontFamily = AppFont,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = colors.brand,
            fontSize = 20.sp,
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        color = SudokuTheme.colors.ink,
        fontSize = 20.sp,
        fontFamily = AppFont,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

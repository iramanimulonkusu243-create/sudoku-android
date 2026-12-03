package me.zakharenka.sudoku.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shared geometry for interactive controls. Keep these values independent
 * from the 9x9 board geometry and adapt only where the layout requires it.
 */
internal object ButtonMetrics {
    val homePrimaryHeight = 54.dp
    val homeSecondaryHeight = 48.dp
    val toolbarIconSize = 44.dp
    val toolbarGlyphSize = 24.dp
    val homeDailyArrowGlyphSize = 24.dp
    val actionIconSize = 48.dp
    val actionGlyphSize = 24.dp
    val dialogButtonMinHeight = 52.dp
    val overlayButtonMinHeight = 48.dp
    val homeDailyCardMinHeight = 96.dp
    val calendarArrowSize = 44.dp
    val calendarArrowGlyphSize = 24.dp
    val bottomNavItemMinHeight = 64.dp
    val bottomNavGlyphSize = 24.dp
    val statsDifficultyTabMinHeight = 48.dp

    val homeActionHeight = 61.dp
    val homeActionWidthFraction = 0.9f
    val homeActionShape: Shape = CircleShape

    val homeDailyCardShape: Shape = RoundedCornerShape(20.dp)

    val pillShape: Shape = RoundedCornerShape(14.dp)
    val iconShape: Shape = RoundedCornerShape(14.dp)
    val actionShape: Shape = RoundedCornerShape(14.dp)
    val keypadShape: Shape = RoundedCornerShape(14.dp)
    val dialogShape: Shape = RoundedCornerShape(14.dp)
}

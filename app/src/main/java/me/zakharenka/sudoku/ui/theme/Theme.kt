package me.zakharenka.sudoku.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import me.zakharenka.sudoku.data.ThemeMode

data class SketchColors(
    val isDark: Boolean,
    val paper: Color,
    val paperAlt: Color,
    val paperSunken: Color,
    val ink: Color,
    val inkSoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentWash: Color,
    val highlight: Color,
    val danger: Color,
    val dangerWash: Color,
    val success: Color,
    val shadow: Color,
    val gridLine: Color,
    val gridLineStrong: Color,
    val paperSpeckle: Color,
    /** True for the lake theme: scenic background behind translucent glass surfaces. */
    val scenic: Boolean = false,
    val boardFill: Color = Color.Transparent,
    val badge: Color = accent,
    val onBadge: Color = paper,
    // Semantic button palette: consistent button roles across themes.
    val buttonPrimary: Color = accent,
    val buttonOnPrimary: Color = paper,
    val buttonSecondary: Color = paperAlt,
    val buttonOnSecondary: Color = accent,
    val buttonOutline: Color = gridLine,
    val buttonSelected: Color = accentWash,
    val buttonPressed: Color = accentWash,
    val buttonFocused: Color = accent,
    val buttonDisabled: Color = inkSoft.copy(alpha = 0.22f),
    // Brand blue for icons, tabs and highlights outside the board (board colours are separate).
    val brand: Color = accent,
    val brandWash: Color = accentWash,
    // Game screen: page background and board highlight fills.
    val gameBg: Color = paper,
    val selectFill: Color = Color(0x8C5AB8FF),
    val peerFill: Color = Color(0x2E6CB9F5),
    val sameFill: Color = Color(0x47FFD84D),
)

val LightSketchColors = SketchColors(
    isDark = false,
    paper = Color(0xFFFFFFFF),
    paperAlt = Color(0xFFFFFFFF),
    paperSunken = Color(0xFFFFFFFF),
    ink = Color(0xFF243447),
    inkSoft = Color(0xFF5E6B7A),
    accent = Color(0xFF1F6F9C),
    accentSoft = Color(0xFF4C9AC4),
    accentWash = Color(0xFFCFE7F2),
    highlight = Color(0xFFF2DFA8),
    danger = Color(0xFFB83A3A),
    dangerWash = Color(0xFFF4D2CE),
    success = Color(0xFF2F7D4E),
    shadow = Color(0x2E243447),
    gridLine = Color(0x59243447),
    gridLineStrong = Color(0xBF243447),
    paperSpeckle = Color(0x0D243447),
    boardFill = Color(0xFFFFFFFF),
    buttonPrimary = Color(0xFF3867E8),
    buttonOnPrimary = Color(0xFFFFFFFF),
    buttonSecondary = Color(0xFFFFFFFF),
    buttonOnSecondary = Color(0xFF315FD2),
    buttonOutline = Color(0xFFD9DEE7),
    buttonSelected = Color(0xFFEAF0FF),
    buttonPressed = Color(0xFFDCE6FF),
    buttonFocused = Color(0xFF244FC4),
    buttonDisabled = Color(0xFFE6E9EF),
    brand = Color(0xFF3867E8),
    brandWash = Color(0xFFEAF0FF),
    gameBg = Color(0xFFF5F6FB),
    selectFill = Color(0xFFC2D3FF),
    peerFill = Color(0xFFE8EAF6),
    sameFill = Color(0xFFC5C9E0),
)

val DarkSketchColors = SketchColors(
    isDark = true,
    paper = Color(0xFF000000),
    paperAlt = Color(0xFF000000),
    paperSunken = Color(0xFF000000),
    ink = Color(0xFFE9E4D8),
    inkSoft = Color(0xFFB0AA9E),
    accent = Color(0xFF7DD3FC),
    accentSoft = Color(0xFFA5E3FF),
    accentWash = Color(0xFF1E3A4A),
    highlight = Color(0xFF4A422A),
    danger = Color(0xFFF87171),
    dangerWash = Color(0xFF4A2528),
    success = Color(0xFF6EE7B7),
    shadow = Color(0x73000000),
    gridLine = Color(0x4DE9E4D8),
    gridLineStrong = Color(0xCCE9E4D8),
    paperSpeckle = Color(0x0DE9E4D8),
    boardFill = Color(0xFF000000),
    buttonPrimary = Color(0xFF7C9BFF),
    buttonOnPrimary = Color(0xFF101827),
    buttonSecondary = Color(0xFF202329),
    buttonOnSecondary = Color(0xFFC9D5FF),
    buttonOutline = Color(0xFF414856),
    buttonSelected = Color(0xFF29364F),
    buttonPressed = Color(0xFF344766),
    buttonFocused = Color(0xFFA5E3FF),
    buttonDisabled = Color(0xFF30343D),
    brand = Color(0xFF7C9BFF),
    brandWash = Color(0xFF29364F),
    gameBg = Color(0xFF000000),
    selectFill = Color(0xFF2B4A8F),
    peerFill = Color(0xFF1B1F2E),
    sameFill = Color(0xFF353B57),
)

val LakeSketchColors = SketchColors(
    isDark = true,
    paper = Color(0xFF0F3A46),
    paperAlt = Color(0xFF164955),
    paperSunken = Color(0x7A123F4C),
    ink = Color(0xFFFFFFFF),
    inkSoft = Color(0xFFE3F3F4),
    accent = Color(0xFF8EEBE6),
    accentSoft = Color(0xFFFF8A84),
    accentWash = Color(0xFF2F7481),
    highlight = Color(0x995AAFB8),
    danger = Color(0xFFFFB4A9),
    dangerWash = Color(0xCC9B1C1C),
    success = Color(0xFF8FF0C0),
    shadow = Color(0x73000000),
    gridLine = Color(0x80BFE9EC),
    gridLineStrong = Color(0xF2A5DEE2),
    paperSpeckle = Color.Transparent,
    scenic = true,
    boardFill = Color(0xDB0E3440),
    badge = Color(0xFFC0392B),
    onBadge = Color.White,
    buttonPrimary = Color(0xFF75D7F2),
    buttonOnPrimary = Color(0xFF08313B),
    buttonSecondary = Color(0xFF164955),
    buttonOnSecondary = Color(0xFFE5F7FA),
    buttonOutline = Color(0xFF4A7982),
    buttonSelected = Color(0xFF245C6B),
    buttonPressed = Color(0xFF2E7180),
    buttonFocused = Color(0xFFB9FFF6),
    buttonDisabled = Color(0xFF30505A),
)

private val LocalSketchColors = staticCompositionLocalOf { LightSketchColors }

object SudokuTheme {
    val colors: SketchColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSketchColors.current
}

@Composable
fun SudokuTheme(
    themeMode: ThemeMode = ThemeMode.LAKE,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.LAKE, ThemeMode.DARK -> true
    }
    val colors = when {
        themeMode == ThemeMode.LAKE -> LakeSketchColors
        dark -> DarkSketchColors
        else -> LightSketchColors
    }

    CompositionLocalProvider(LocalSketchColors provides colors) {
        ApplySystemBars()
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            content = content,
        )
    }
}

private fun SketchColors.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = paper,
        secondary = accentSoft,
        background = paper,
        onBackground = ink,
        surface = paperAlt,
        onSurface = ink,
        surfaceVariant = paperSunken,
        onSurfaceVariant = inkSoft,
        error = danger,
        onError = paper,
        outline = gridLineStrong,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = paper,
        secondary = accentSoft,
        background = paper,
        onBackground = ink,
        surface = paperAlt,
        onSurface = ink,
        surfaceVariant = paperSunken,
        onSurfaceVariant = inkSoft,
        error = danger,
        onError = paper,
        outline = gridLineStrong,
    )
}

@Composable
private fun ApplySystemBars() {
    val colors = LocalSketchColors.current
    val view = LocalView.current
    val context = LocalContext.current

    if (view.isInEditMode) {
        return
    }

    SideEffect {
        val window = context.findActivity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !colors.isDark
            isAppearanceLightNavigationBars = !colors.isDark
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

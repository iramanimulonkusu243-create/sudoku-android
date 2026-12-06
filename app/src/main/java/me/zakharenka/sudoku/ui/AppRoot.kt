package me.zakharenka.sudoku.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import me.zakharenka.sudoku.audio.LocalGameAudio
import me.zakharenka.sudoku.audio.MusicScene
import me.zakharenka.sudoku.audio.Sfx
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.zakharenka.sudoku.AppTab
import me.zakharenka.sudoku.R
import me.zakharenka.sudoku.SudokuViewModel
import me.zakharenka.sudoku.ui.sketch.SketchIcon
import me.zakharenka.sudoku.ui.sketch.paperTexture
import me.zakharenka.sudoku.ui.theme.AppFont
import me.zakharenka.sudoku.ui.theme.SudokuTheme

/** The play screen when a game is open, otherwise the three-tab shell. */
@Composable
fun AppRoot(viewModel: SudokuViewModel) {
    val state = viewModel.uiState
    val audio = viewModel.audio

    // The ambient track follows the screen: menu, classic game or daily challenge.
    LaunchedEffect(state.inGame, state.dailyEpochDay, state.paused) {
        val scene = when {
            !state.inGame -> MusicScene.MENU
            state.dailyEpochDay != null -> MusicScene.DAILY
            else -> MusicScene.GAME
        }
        audio.setScene(scene, duck = state.inGame && state.paused)
    }

    CompositionLocalProvider(LocalGameAudio provides audio) {
        if (state.inGame) {
            SudokuScreen(viewModel)
        } else {
            MainShell(viewModel)
        }
    }
}

/** Plays the open/close effect whenever [open] changes (not on first composition). */
@Composable
internal fun OpenCloseSound(open: Boolean) {
    val audio = LocalGameAudio.current
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(open) {
        if (first) {
            first = false
        } else {
            audio?.play(if (open) Sfx.OPEN else Sfx.CLOSE)
        }
    }
}

@Composable
private fun MainShell(viewModel: SudokuViewModel) {
    val colors = SudokuTheme.colors
    val state = viewModel.uiState
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showNewGame by rememberSaveable { mutableStateOf(false) }

    OpenCloseSound(showSettings || showNewGame)

    BackHandler(enabled = state.tab != AppTab.MAIN && !showSettings && !showNewGame) {
        viewModel.selectTab(AppTab.MAIN)
    }

    Box(Modifier.fillMaxSize()) {
        // Fixed wallpaper for the three menu tabs. Gameplay keeps its selected background.
        Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.sudoku_key_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        // The daily banner goes under the status bar.
                        if (state.tab == AppTab.DAILY) {
                            androidx.compose.foundation.layout.WindowInsetsSides.Horizontal
                        } else {
                            androidx.compose.foundation.layout.WindowInsetsSides.Top +
                                androidx.compose.foundation.layout.WindowInsetsSides.Horizontal
                        },
                    ),
                ),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (state.tab) {
                    AppTab.MAIN -> HomeScreen(
                        state = state,
                        onSettings = { showSettings = true },
                        onContinue = viewModel::continueGame,
                        onNewGame = { showNewGame = true },
                        onPlayDaily = viewModel::startDaily,
                    )

                    AppTab.DAILY -> DailyScreen(
                        state = state,
                        onPlay = viewModel::startDaily,
                    )

                    AppTab.STATS -> StatsScreen(state = state)
                }
            }

            BottomNav(selected = state.tab, onSelect = viewModel::selectTab)
        }
    }

    if (showSettings) {
        SettingsDialog(
            themeMode = viewModel.themeMode,
            onThemeModeChange = viewModel::updateThemeMode,
            sameHighlight = viewModel.sameHighlight,
            onSameHighlightChange = viewModel::updateSameHighlight,
            romanNumerals = viewModel.romanNumerals,
            onRomanNumeralsChange = viewModel::updateRomanNumerals,
            keypadSoundEnabled = viewModel.keypadSoundEnabled,
            onKeypadSoundChange = viewModel::updateKeypadSound,
            victoryCelebrations = viewModel.victoryCelebrations,
            onVictoryCelebrationsChange = viewModel::updateVictoryCelebrations,
            onExport = viewModel::exportData,
            onImport = viewModel::importData,
            onDismiss = { showSettings = false },
        )
    }

    state.wheelDay?.let { day ->
        LuckyWheelDialog(
            onResult = { level -> viewModel.startDaily(day, level) },
            onCancel = viewModel::cancelWheel,
        )
    }

    if (showNewGame) {
        NewGameDialog(
            initialDifficulty = state.difficulty,
            initialShowErrors = viewModel.showErrorsDefault,
            onStart = { difficulty, showErrors ->
                showNewGame = false
                viewModel.newGame(difficulty, showErrors)
            },
            onDismiss = { showNewGame = false },
        )
    }
}

@Composable
private fun BottomNav(selected: AppTab, onSelect: (AppTab) -> Unit) {
    val colors = SudokuTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.paperSunken)
            // The bar's own background runs down to the very bottom edge of the screen;
            // the navigation-bar inset is applied inside it.
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    androidx.compose.foundation.layout.WindowInsetsSides.Bottom,
                ),
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        NavItem(
            icon = SketchIcon.HOME,
            label = stringResource(R.string.nav_main),
            active = selected == AppTab.MAIN,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(AppTab.MAIN) },
        )
        NavItem(
            icon = SketchIcon.CALENDAR,
            label = stringResource(R.string.nav_daily),
            active = selected == AppTab.DAILY,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(AppTab.DAILY) },
        )
        NavItem(
            icon = SketchIcon.STATS,
            label = stringResource(R.string.nav_stats),
            active = selected == AppTab.STATS,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(AppTab.STATS) },
        )
    }
}

@Composable
private fun NavItem(
    icon: SketchIcon,
    label: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = SudokuTheme.colors
    val tint = if (active) colors.brand else colors.inkSoft

    Column(
        modifier = modifier
            .heightIn(min = ButtonMetrics.bottomNavItemMinHeight)
            .semantics { this.selected = active }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SketchIcon(icon = icon, tint = tint, modifier = Modifier.size(ButtonMetrics.bottomNavGlyphSize))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 13.sp,
            fontFamily = AppFont,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) colors.brand else androidx.compose.ui.graphics.Color.Transparent),
        )
    }
}

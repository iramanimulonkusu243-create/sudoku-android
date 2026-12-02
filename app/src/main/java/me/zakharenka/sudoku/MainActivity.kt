package me.zakharenka.sudoku

import android.view.ViewTreeObserver
import android.view.View
import android.os.SystemClock
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import me.zakharenka.sudoku.ui.AppRoot
import me.zakharenka.sudoku.ui.LocalRomanNumerals
import me.zakharenka.sudoku.ui.theme.SudokuTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SudokuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        holdSplash(coldStart = savedInstanceState == null)
        setContent {
            SudokuTheme(themeMode = viewModel.themeMode) {
                CompositionLocalProvider(LocalRomanNumerals provides viewModel.romanNumerals) {
                    AppRoot(viewModel = viewModel)
                }
            }
        }
    }

    /** Keeps the native splash screen on screen for about one second on a cold start. */
    private fun holdSplash(coldStart: Boolean) {
        if (!coldStart) {
            viewModel.onUiVisible()
            return
        }

        val content = findViewById<View>(android.R.id.content)
        val releaseAt = SystemClock.uptimeMillis() + SPLASH_MILLIS
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (SystemClock.uptimeMillis() < releaseAt) {
                        return false
                    }

                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    viewModel.onUiVisible()
                    return true
                }
            },
        )
        content.postDelayed({ content.invalidate() }, SPLASH_MILLIS)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()

        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
    }

    private companion object {
        const val SPLASH_MILLIS = 1_000L
    }
}

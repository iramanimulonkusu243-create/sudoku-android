package me.zakharenka.sudoku

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.zakharenka.sudoku.data.DataDecodeResult
import me.zakharenka.sudoku.data.DataError
import me.zakharenka.sudoku.data.DataTransferResult
import me.zakharenka.sudoku.audio.GameAudio
import me.zakharenka.sudoku.audio.Sfx
import me.zakharenka.sudoku.data.SettingsStore
import me.zakharenka.sudoku.data.SudokuDataCodec
import me.zakharenka.sudoku.data.SudokuDataStore
import me.zakharenka.sudoku.data.ThemeMode
import me.zakharenka.sudoku.game.Cell
import me.zakharenka.sudoku.game.DailyChallenge
import me.zakharenka.sudoku.game.Difficulty
import me.zakharenka.sudoku.game.GameRecord
import me.zakharenka.sudoku.game.MoveOutcome
import me.zakharenka.sudoku.game.RecordStats
import me.zakharenka.sudoku.game.SudokuData
import me.zakharenka.sudoku.game.StarRating
import me.zakharenka.sudoku.game.SudokuGenerator
import me.zakharenka.sudoku.game.SudokuSession

enum class AppTab { MAIN, DAILY, STATS }

/** One-off cell feedback after a digit is placed: green when correct, red when wrong. */
data class MoveFlash(val index: Int, val correct: Boolean, val token: Long)

/**
 * Row/column/box completion sweep. [order] has 81 entries: -1 for cells outside a
 * completed unit, otherwise the position (0..8) used to stagger the green fill and drain.
 */
data class CompletionFlash(val order: List<Int>, val token: Long)

/** All nine instances of [digit] are now on the board: flash them once in bright yellow. */
data class DigitFlash(val digit: Int, val token: Long)

data class GameUiState(
    /** True while the play screen is shown; otherwise the three-tab shell is shown. */
    val inGame: Boolean = false,
    val tab: AppTab = AppTab.MAIN,
    val canContinue: Boolean = false,
    val moveFlash: MoveFlash? = null,
    val completionFlash: CompletionFlash? = null,
    /** Digit whose cells are shown in yellow because its key was tapped on a filled cell (0 = none). */
    val highlightDigit: Int = 0,
    /** Guided hint being explained (null = none) and its stage 1..3. */
    val hintPlan: me.zakharenka.sudoku.game.HintPlan? = null,
    val hintStage: Int = 0,
    /** Digit "painted" onto empty cells by tapping them after a long press on its key (0 = none). */
    val brushDigit: Int = 0,
    /** Bumped when a tap outside the keypad must still play the key sound. */
    val clickToken: Long = 0,
    /** Epoch day of the daily challenge being played, or null for a free game. */
    val dailyEpochDay: Long? = null,
    /** Day for which the lucky wheel must be spun before the daily game can start. */
    val wheelDay: Long? = null,
    val digitFlash: DigitFlash? = null,
    val continueDifficulty: Difficulty? = null,
    val continueSeconds: Long = 0,
    val continueProgressPercent: Int = 0,
    val today: Long = LocalDate.now().toEpochDay(),
    val savedGames: List<GameRecord> = emptyList(),
    val totalPoints: Int = 0,
    val dataLoaded: Boolean = false,
    val difficulty: Difficulty = Difficulty.EASY,
    val cells: List<Cell> = emptyList(),
    val selectedIndex: Int? = null,
    val notesMode: Boolean = false,
    val showErrors: Boolean = true,
    val mistakes: Int = 0,
    val hintsRemaining: Int = SudokuSession.MAX_HINTS,
    val elapsedSeconds: Long = 0,
    val paused: Boolean = false,
    val won: Boolean = false,
    val loading: Boolean = true,
    val records: Map<Difficulty, RecordStats> = emptyMap(),
    val history: List<GameRecord> = emptyList(),
    val currentGameId: String? = null,
    val isNewRecord: Boolean = false,
    val canUndo: Boolean = false,
    val canErase: Boolean = false,
    val gameId: Long = 0,
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = SettingsStore(application)
    val audio = GameAudio(application, settings)
    private val dataStore = SudokuDataStore(application)
    private val generator = SudokuGenerator()
    private val saveMutex = Mutex()

    private var data = SudokuData()
    private var session: SudokuSession? = null
    private var generationJob: Job? = null
    private var timerJob: Job? = null
    private var elapsedMillis = 0L
    private var timerStartedAt = 0L
    private var uiVisible = false
    private var notesMode = settings.notesMode

    var themeMode by mutableStateOf(settings.themeMode)
        private set

    var romanNumerals by mutableStateOf(settings.romanNumerals)
        private set

    var victoryCelebrations by mutableStateOf(settings.victoryCelebrations)
        private set

    var keypadSoundEnabled by mutableStateOf(settings.keypadSoundEnabled)
        private set

    var sameHighlight by mutableStateOf(settings.sameHighlight)
        private set

    var showErrorsDefault by mutableStateOf(settings.showErrors)
        private set

    var uiState by mutableStateOf(
        GameUiState(
            notesMode = notesMode,
            showErrors = showErrorsDefault,
        ),
    )
        private set

    init {
        viewModelScope.launch {
            data = dataStore.load()

            // The home screen is shown at every launch; nothing is started here.
            uiState = uiState.copy(dataLoaded = true)
            refreshHome()
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab != uiState.tab) audio.play(Sfx.CLICK)
        uiState = uiState.copy(tab = tab)
        refreshHome()
    }

    /** Called when the app comes back to the foreground, so "today" is never stale. */
    fun onAppForeground() {
        audio.onAppForeground()
        refreshHome()
    }

    fun goHome() {
        if (uiState.loading) {
            generationJob?.cancel()
            generationJob = null
            session = null
        } else {
            pause()
        }

        uiState = uiState.copy(inGame = false, tab = AppTab.MAIN)
        refreshHome()
        saveData()
    }

    fun continueGame() {
        val live = session

        if (live != null && !uiState.loading && !live.won) {
            uiState = uiState.copy(inGame = true)
            resume()
            return
        }

        val current = data.currentGame()?.takeIf { !it.solved } ?: return
        uiState = uiState.copy(inGame = true)
        restoreGame(current, startPaused = false)
    }

    /**
     * Any day up to today can be played, so missed days can be caught up. A day without a saved
     * game first asks the lucky wheel for its level ([difficulty] is the wheel's answer).
     */
    fun startDaily(epochDay: Long, difficulty: Difficulty? = null) {
        if (epochDay > LocalDate.now().toEpochDay()) {
            return
        }

        val existing = data.games.firstOrNull { it.dailyEpochDay == epochDay }

        if (existing == null) {
            // The grid of this very day is already being generated: do not ask the wheel again.
            if (uiState.loading && uiState.dailyEpochDay == epochDay) {
                return
            }

            if (difficulty == null) {
                uiState = uiState.copy(wheelDay = epochDay)
                return
            }

            uiState = uiState.copy(wheelDay = null)
            startGame(difficulty, showErrorsDefault, dailyEpochDay = epochDay)
            return
        }

        if (existing.solved) {
            return
        }

        if (session?.id == existing.id && !uiState.loading) {
            uiState = uiState.copy(inGame = true)
            resume()
            return
        }

        generationJob?.cancel()
        stopTimer()
        persistCurrentGame()
        data = data.copy(currentGameId = existing.id)
        saveData()
        uiState = uiState.copy(inGame = true)
        restoreGame(existing, startPaused = false)
    }

    fun cancelWheel() {
        uiState = uiState.copy(wheelDay = null)
    }

    private fun refreshHome() {
        val today = LocalDate.now().toEpochDay()
        val live = session?.takeIf { !it.won && !uiState.loading }
        val stored = data.currentGame()?.takeIf { !it.solved }
        val dailyDay = if (live != null) live.dailyEpochDay else stored?.dailyEpochDay
        val playable = (live != null || stored != null) && (dailyDay == null || dailyDay <= today)
        val puzzle = live?.puzzleCells ?: stored?.puzzle
        val filledValues = live?.cells?.count { !it.given && it.value != 0 }
            ?: stored?.let { game ->
                game.values.indices.count { index -> game.puzzle[index] == 0 && game.values[index] != 0 }
            }
            ?: 0
        val emptyUserCells = puzzle?.count { it == 0 } ?: 0
        val progressPercent = if (emptyUserCells == 0) {
            0
        } else {
            (filledValues * 100 / emptyUserCells).coerceIn(0, 100)
        }

        uiState = uiState.copy(
            today = today,
            savedGames = data.games,
            totalPoints = data.totalPoints,
            canContinue = playable,
            continueDifficulty = if (playable) live?.difficulty ?: stored?.difficulty else null,
            continueSeconds = if (!playable) 0 else if (live != null) elapsedMillis / 1000 else stored?.elapsedSeconds ?: 0,
            continueProgressPercent = if (playable) progressPercent else 0,
        )
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        settings.themeMode = mode
    }

    fun updateRomanNumerals(enabled: Boolean) {
        romanNumerals = enabled
        settings.romanNumerals = enabled
    }

    fun updateVictoryCelebrations(enabled: Boolean) {
        victoryCelebrations = enabled
        settings.victoryCelebrations = enabled
    }

    fun updateKeypadSound(enabled: Boolean) {
        keypadSoundEnabled = enabled
        settings.keypadSoundEnabled = enabled
    }

    fun updateSameHighlight(enabled: Boolean) {
        sameHighlight = enabled
        settings.sameHighlight = enabled
    }

    fun openRecords() {
        uiState = uiState.copy(records = data.recordsByDifficulty())
    }

    fun newGame(
        difficulty: Difficulty = uiState.difficulty,
        showErrors: Boolean = showErrorsDefault,
    ) {
        showErrorsDefault = showErrors
        settings.showErrors = showErrors
        startGame(difficulty, showErrors)
    }

    fun openHistory() {
        val current = session?.takeIf { !it.won && !uiState.loading }

        if (current != null) {
            val record = current.toGameRecord(
                elapsedSeconds = elapsedMillis / 1000,
                updatedAt = System.currentTimeMillis(),
            )
            data = data.upsertGame(record).copy(currentGameId = record.id)
            saveData()
        }

        uiState = uiState.copy(
            history = data.games.sortedByDescending { it.createdAt },
            currentGameId = data.currentGameId,
        )
    }

    fun loadGame(gameId: String) {
        val game = data.games.firstOrNull { it.id == gameId } ?: return

        if (session?.id == gameId) {
            return
        }

        generationJob?.cancel()
        stopTimer()
        persistCurrentGame()

        data = data.copy(currentGameId = game.id)
        saveData()
        restoreGame(game, startPaused = !game.solved)
    }

    fun select(index: Int) {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        if (session.won) {
            return
        }

        uiState = uiState.copy(highlightDigit = 0)
        session.select(index)

        val brush = uiState.brushDigit
        val cell = session.cells[index]
        if (brush in 1..9 && cell.value == 0 && !cell.given) {
            applyNumber(session, brush)
            val finished = session.cells.count { it.value == brush && !it.error } >= 9
            uiState = uiState.copy(
                clickToken = uiState.clickToken + 1,
                brushDigit = if (finished) 0 else brush,
            )
            return
        }

        refresh()
    }

    fun moveSelection(rowDelta: Int, colDelta: Int) {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        if (session.won) {
            return
        }

        session.moveSelection(rowDelta, colDelta)
        refresh()
    }

    fun enter(number: Int) {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        val before = FlashContext.of(session)
        val outcome = session.enter(number)
        playEntrySound(session, before, outcome, fallbackClick = {})
        handleOutcome(session, outcome)
        postFlash(session, before, number, outcome.changed)
    }

    /**
     * Correct/error sound for a digit entry. Only when mistakes are shown, so the sound never
     * reveals whether a hidden-mistake entry was right. Returns true if an effect was played.
     */
    private fun playEntrySound(
        session: SudokuSession,
        before: FlashContext,
        outcome: MoveOutcome,
        fallbackClick: () -> Unit,
    ) {
        val sound = when {
            outcome.won || !outcome.changed || before.notes || !session.showErrors -> null
            session.mistakes > uiState.mistakes -> Sfx.ERROR
            else -> Sfx.CORRECT
        }
        if (sound != null && audio.sfxEnabled && audio.sfxVolume > 0) {
            audio.play(sound)
        } else {
            fallbackClick()
        }
    }

    private fun applyNumber(session: SudokuSession, number: Int) {
        val before = FlashContext.of(session)
        val outcome = session.enter(number)
        handleOutcome(session, outcome)
        postFlash(session, before, number, outcome.changed)
    }

    fun pressPadNumber(number: Int, playClick: () -> Unit) {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        if (session.won || number !in 1..9) {
            return
        }

        if (uiState.brushDigit == number) {
            // Tapping the active "brush" key switches the brush off.
            uiState = uiState.copy(brushDigit = 0)
            playClick()
            return
        }

        val selected = session.selected?.let { session.cells[it] }
        if (selected != null && selected.value != 0 && !selected.error) {
            // A filled, valid cell is not overwritten and the key stays silent: it only shows where its digit is.
            uiState = uiState.copy(highlightDigit = number)
            return
        }

        uiState = uiState.copy(highlightDigit = 0)
        val before = FlashContext.of(session)
        val outcome = session.enter(number)
        // Start the sound immediately before handleOutcome can start the mistake
        // vibration. Both feedback requests run synchronously in this same click event.
        playEntrySound(session, before, outcome, fallbackClick = playClick)
        handleOutcome(session, outcome)
        postFlash(session, before, number, outcome.changed)
    }

    /** Long press on a key: the next taps on empty cells enter that digit until switched off. */
    fun toggleBrush(number: Int) {
        if (uiState.loading || uiState.paused || number !in 1..9) {
            return
        }

        val session = session ?: return
        if (session.won) {
            return
        }

        val remaining = session.cells.count { it.value == number && !it.error } < 9
        uiState = if (uiState.brushDigit == number) {
            uiState.copy(brushDigit = 0)
        } else if (remaining) {
            uiState.copy(brushDigit = number, highlightDigit = 0)
        } else {
            uiState
        }
    }

    private class FlashContext(val index: Int?, val notes: Boolean) {
        companion object {
            fun of(session: SudokuSession) = FlashContext(session.selected, session.notesMode)
        }
    }

    private var flashCounter = 0L

    /** Never reveal a wrong digit when the player has hidden error indicators. */
    private fun postFlash(session: SudokuSession, before: FlashContext, number: Int, changed: Boolean) {
        val index = before.index ?: return
        if (!changed || before.notes || !session.showErrors) return

        val cell = session.cells[index]
        if (cell.value != number) return

        val token = ++flashCounter
        uiState = uiState.copy(moveFlash = MoveFlash(index, correct = !cell.error, token = token))
        viewModelScope.launch {
            delay(1_000)
            if (uiState.moveFlash?.token == token) {
                uiState = uiState.copy(moveFlash = null)
            }
        }
        if (!cell.error) postCompletion(session, index, number)
    }

    private fun postCompletion(session: SudokuSession, index: Int, number: Int) {
        val cells = session.cells
        fun filled(i: Int) = cells[i].value != 0 && !cells[i].error
        val row = index / 9
        val col = index % 9
        val boxRow = row / 3 * 3
        val boxCol = col / 3 * 3
        val units = listOf(
            List(9) { row * 9 + it },
            List(9) { it * 9 + col },
            List(9) { (boxRow + it / 3) * 9 + boxCol + it % 3 },
        ).filter { unit -> unit.all(::filled) }

        if (units.isNotEmpty()) {
            val order = MutableList(81) { -1 }
            for (unit in units) {
                unit.forEachIndexed { k, i ->
                    order[i] = if (order[i] < 0) k else minOf(order[i], k)
                }
            }
            val token = ++flashCounter
            uiState = uiState.copy(completionFlash = CompletionFlash(order, token))
            viewModelScope.launch {
                delay(1_000)
                if (uiState.completionFlash?.token == token) {
                    uiState = uiState.copy(completionFlash = null)
                }
            }
        }

        if (cells.count { it.value == number && !it.error } == 9) {
            val token = ++flashCounter
            uiState = uiState.copy(digitFlash = DigitFlash(number, token))
            viewModelScope.launch {
                delay(1_000)
                if (uiState.digitFlash?.token == token) {
                    uiState = uiState.copy(digitFlash = null)
                }
            }
        }
    }

    fun erase() {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        val outcome = session.erase()
        if (outcome.changed) audio.play(Sfx.ERASE)
        handleOutcome(session, outcome)
    }

    fun undo() {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        val outcome = session.undo()
        if (outcome.changed) audio.play(Sfx.UNDO)
        handleOutcome(session, outcome)
    }

    /** Pause screen: take back the last move, then carry on playing. */
    fun undoAndResume() {
        val session = session ?: return
        if (uiState.loading || !uiState.paused || !session.canUndo) {
            return
        }

        val outcome = session.undo()
        if (outcome.changed) audio.play(Sfx.UNDO)
        handleOutcome(session, outcome)
        resume(silent = true)
    }

    /** Pause screen: start the same puzzle again from its initial state. */
    fun restartCurrent() {
        val session = session ?: return
        if (uiState.loading || session.won) {
            return
        }

        stopTimer()
        val now = System.currentTimeMillis()
        val fresh = session.toGameRecord(elapsedSeconds = 0, updatedAt = now).copy(
            errors = 0,
            hintsUsed = 0,
            values = session.puzzleCells.copyOf(),
            notes = emptyMap(),
            solvedAt = null,
        )
        data = data.upsertGame(fresh).copy(currentGameId = fresh.id)
        saveData()
        restoreGame(fresh, startPaused = false)
    }

    /**
     * "Indice" button: explains one real deduction in three stages. Nothing is placed before the
     * player taps "Appliquer". When only advanced techniques remain, the hint is applied directly.
     */
    fun hint() {
        if (uiState.loading || uiState.paused || uiState.hintPlan != null) {
            return
        }

        val session = session ?: return
        if (session.won || session.hintsRemaining <= 0) {
            return
        }

        val plan = me.zakharenka.sudoku.game.HintEngine.find(session.knownDigits(), session.selected)
        if (plan == null) {
            val outcome = session.hint()
            if (outcome.changed) audio.play(Sfx.HINT)
            handleOutcome(session, outcome)
            return
        }

        uiState = uiState.copy(hintPlan = plan, hintStage = 1)
        // The clock stands still while the explanation is read.
        stopTimer()
    }

    fun hintNext() {
        val stage = uiState.hintStage
        if (uiState.hintPlan != null && stage in 1..2) {
            uiState = uiState.copy(hintStage = stage + 1)
        }
    }

    fun hintBack() {
        val stage = uiState.hintStage
        if (uiState.hintPlan != null && stage in 2..3) {
            uiState = uiState.copy(hintStage = stage - 1)
        }
    }

    fun hintDismiss() {
        uiState = uiState.copy(hintPlan = null, hintStage = 0)
        startTimer()
    }

    fun hintApply() {
        val plan = uiState.hintPlan ?: return
        val session = session
        uiState = uiState.copy(hintPlan = null, hintStage = 0)
        if (session == null || session.won) {
            return
        }

        startTimer()

        // Never apply a stale or wrong deduction: the cell must still be open and the digit right.
        if (session.solution[plan.target] != plan.number) {
            return
        }

        val outcome = session.hintAt(plan.target)
        if (outcome.changed) audio.play(Sfx.HINT)
        handleOutcome(session, outcome)
    }

    fun toggleNotes() {
        if (uiState.loading || uiState.paused) {
            return
        }

        val session = session ?: return
        if (session.won) {
            return
        }

        session.toggleNotes()
        notesMode = session.notesMode
        settings.notesMode = notesMode
        refresh()
    }

    fun togglePause() {
        if (uiState.paused) {
            resume()
        } else {
            pause()
        }
    }

    fun pause(silent: Boolean = false) {
        if (uiState.loading || uiState.paused || uiState.won) {
            return
        }

        if (!silent) audio.play(Sfx.PAUSE)

        stopTimer()
        uiState = uiState.copy(paused = true)
        persistCurrentGame()
        saveData()
    }

    fun resume(silent: Boolean = false) {
        if (!uiState.paused) {
            return
        }

        if (!silent) audio.play(Sfx.RESUME)

        uiState = uiState.copy(paused = false)
        startTimer()
    }

    fun onAppBackgrounded() {
        audio.onAppBackground()
        if (!uiState.loading && !uiState.won) {
            if (!uiState.paused) {
                pause(silent = true)
            } else {
                persistCurrentGame()
                saveData()
            }
        } else {
            saveData()
        }
    }

    fun exportData(uri: Uri, onResult: (DataTransferResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                persistCurrentGame()
                saveCurrentData()
                val payload = SudokuDataCodec.encode(data)

                withContext(Dispatchers.IO) {
                    val output = getApplication<Application>().contentResolver
                        .openOutputStream(uri, "wt")
                        ?: throw IOException("Cannot open export stream")

                    output.use { stream ->
                        stream.write(payload.toByteArray())
                    }
                }
            }

            onResult(
                if (result.isSuccess) {
                    DataTransferResult.Success
                } else {
                    DataTransferResult.Failure(DataError.IO_ERROR)
                },
            )
        }
    }

    fun importData(uri: Uri, onResult: (DataTransferResult) -> Unit) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes().decodeToString() }
                }.getOrNull()
            }

            if (raw == null) {
                onResult(DataTransferResult.Failure(DataError.IO_ERROR))
                return@launch
            }

            when (val decoded = SudokuDataCodec.decode(raw)) {
                is DataDecodeResult.Failure -> {
                    onResult(DataTransferResult.Failure(decoded.error))
                    return@launch
                }

                is DataDecodeResult.Success -> {
                    val imported = decoded.data.normalized()
                    val saved = runCatching { saveCurrentData(imported) }

                    if (saved.isFailure) {
                        onResult(DataTransferResult.Failure(DataError.IO_ERROR))
                        return@launch
                    }

                    generationJob?.cancel()
                    stopTimer()
                    session = null
                    elapsedMillis = 0
                    timerStartedAt = 0
                    data = imported
                    uiState = uiState.copy(
                        history = data.games.sortedByDescending { it.createdAt },
                        currentGameId = data.currentGameId,
                    )

                    val current = data.currentGame()

                    if (current != null) {
                        restoreGame(current)
                    } else {
                        startGame(uiState.difficulty, showErrorsDefault, startPaused = true, enterGame = false)
                    }

                    refreshHome()
                    onResult(DataTransferResult.Success)
                }
            }
        }
    }

    private fun startGame(
        difficulty: Difficulty,
        showErrors: Boolean,
        startPaused: Boolean = false,
        dailyEpochDay: Long? = null,
        enterGame: Boolean = true,
    ) {
        generationJob?.cancel()
        stopTimer()

        val previous = session?.takeIf { !it.won && !uiState.loading }

        if (previous != null) {
            data = data.upsertGame(
                previous.toGameRecord(
                    elapsedSeconds = elapsedMillis / 1000,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }

        session = null
        elapsedMillis = 0
        timerStartedAt = 0

        uiState = uiState.copy(
            inGame = uiState.inGame || enterGame,
            difficulty = difficulty,
            dailyEpochDay = dailyEpochDay,
            highlightDigit = 0,
            brushDigit = 0,
            showErrors = showErrors,
            cells = emptyList(),
            selectedIndex = null,
            notesMode = notesMode,
            mistakes = 0,
            hintsRemaining = SudokuSession.MAX_HINTS,
            elapsedSeconds = 0,
            paused = startPaused,
            won = false,
            loading = true,
            isNewRecord = false,
            canUndo = false,
            canErase = false,
            currentGameId = data.currentGameId,
            gameId = uiState.gameId + 1,
        )

        saveData()

        generationJob = viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                if (dailyEpochDay != null) {
                    DailyChallenge.generate(dailyEpochDay, difficulty)
                } else {
                    generator.generate(difficulty)
                }
            }

            if (!isActive) {
                return@launch
            }

            val now = System.currentTimeMillis()
            val newSession = SudokuSession(
                difficulty = difficulty,
                solution = generated.solution,
                puzzle = generated.puzzle,
                notesMode = notesMode,
                showErrors = showErrors,
                dailyEpochDay = dailyEpochDay,
            )

            session = newSession
            data = data.upsertGame(
                newSession.toGameRecord(
                    elapsedSeconds = 0,
                    updatedAt = now,
                ),
            ).copy(currentGameId = newSession.id)
            saveData()

            uiState = uiState.copy(loading = false)
            refresh()

            if (!startPaused && uiState.inGame) {
                startTimer()
            }
        }
    }

    private fun handleOutcome(session: SudokuSession, outcome: MoveOutcome) {
        // Only counted mistakes vibrate, so hidden-mistake games never reveal an error.
        if (session.mistakes > uiState.mistakes) {
            vibrateForMistake()
        }

        if (outcome.won) {
            finishWin(session)
            return
        }

        if (outcome.changed) {
            refresh()
            persistCurrentGame()
            saveData()
        }
    }

    private fun vibrateForMistake() {
        val app = getApplication<Application>()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            app.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator != null && vibrator.hasVibrator()) {
            // A moderate, clearly perceptible pulse for an incorrect entry.
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(280L, 128)
            } else {
                VibrationEffect.createOneShot(280L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }

    private fun finishWin(session: SudokuSession) {
        stopTimer()

        val now = System.currentTimeMillis()
        val record = session.toGameRecord(
            elapsedSeconds = elapsedMillis / 1000,
            updatedAt = now,
            solvedAt = now,
        ).copy(pointsAwarded = StarRating.starsForErrors(session.mistakes))
        val badgesBefore = earnedBadges(data)
        val win = data.withWin(record)
        data = win.data
        saveData()
        playWinSounds(
            daily = record.dailyEpochDay != null,
            stars = true,
            newRecord = win.isNewRecord,
            newBadge = earnedBadges(data).size > badgesBefore.size,
        )

        refresh(isNewRecord = win.isNewRecord)
    }

    private fun earnedBadges(source: SudokuData) = DailyChallenge.badges(
        DailyChallenge.completedDays(source.games, java.time.ZoneId.systemDefault()),
    )

    /** Victory, then stars, then record and unlock; each one at most once per win. */
    private fun playWinSounds(daily: Boolean, stars: Boolean, newRecord: Boolean, newBadge: Boolean) {
        viewModelScope.launch {
            audio.play(if (daily) Sfx.DAILY_COMPLETE else Sfx.VICTORY)
            if (stars) {
                delay(900)
                audio.play(Sfx.STARS)
            }
            if (newRecord) {
                delay(800)
                audio.play(Sfx.NEW_RECORD)
            }
            if (newBadge) {
                delay(900)
                audio.play(Sfx.UNLOCK)
            }
        }
    }

    private fun refresh(
        isNewRecord: Boolean = uiState.isNewRecord,
    ) {
        val session = session ?: return
        uiState = uiState.copy(
            difficulty = session.difficulty,
            dailyEpochDay = session.dailyEpochDay,
            showErrors = session.showErrors,
            cells = session.cells.toList(),
            selectedIndex = session.selected,
            notesMode = session.notesMode,
            mistakes = session.mistakes,
            hintsRemaining = session.hintsRemaining,
            won = session.won,
            isNewRecord = isNewRecord,
            canUndo = session.canUndo,
            canErase = session.canErase,
            elapsedSeconds = elapsedMillis / 1000,
            currentGameId = data.currentGameId,
            savedGames = data.games,
            totalPoints = data.totalPoints,
        )
    }

    /** Called when the launch splash is gone, so hidden time is never counted. */
    fun onUiVisible() {
        if (uiVisible) {
            return
        }

        uiVisible = true
        startTimer()
    }

    private fun startTimer() {
        if (!uiVisible || timerJob?.isActive == true) {
            return
        }

        val session = session ?: return
        if (session.won || uiState.paused || uiState.loading || uiState.hintPlan != null) {
            return
        }

        timerStartedAt = SystemClock.elapsedRealtime() - elapsedMillis
        var lastCheckpointAt = SystemClock.elapsedRealtime()
        timerJob = viewModelScope.launch {
            while (isActive) {
                elapsedMillis = SystemClock.elapsedRealtime() - timerStartedAt
                val seconds = elapsedMillis / 1000

                if (seconds != uiState.elapsedSeconds) {
                    uiState = uiState.copy(elapsedSeconds = seconds)
                    // A discreet warning five seconds before each star threshold (5, 7.5, 10 min).
                    if (seconds in STAR_WARNING_SECONDS) audio.play(Sfx.TIMER_WARNING)
                }

                if (SystemClock.elapsedRealtime() - lastCheckpointAt >= CHECKPOINT_INTERVAL_MS) {
                    lastCheckpointAt = SystemClock.elapsedRealtime()
                    persistCurrentGame()
                    saveData()
                }

                delay(250)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null

        if (timerStartedAt > 0) {
            elapsedMillis = maxOf(elapsedMillis, SystemClock.elapsedRealtime() - timerStartedAt)
            timerStartedAt = 0
        }

        uiState = uiState.copy(elapsedSeconds = elapsedMillis / 1000)
    }

    private fun restoreGame(
        game: GameRecord,
        startPaused: Boolean = true,
    ) {
        val restored = runCatching { SudokuSession.restore(game, notesMode) }.getOrNull()

        if (restored == null) {
            data = data.copy(currentGameId = null)
            saveData()
            startGame(Difficulty.EASY, showErrorsDefault)
            return
        }

        session = restored
        notesMode = restored.notesMode
        settings.notesMode = notesMode
        elapsedMillis = game.elapsedSeconds * 1000
        timerStartedAt = 0
        data = data.copy(currentGameId = game.id)

        uiState = uiState.copy(
            difficulty = restored.difficulty,
            dailyEpochDay = restored.dailyEpochDay,
            highlightDigit = 0,
            brushDigit = 0,
            showErrors = restored.showErrors,
            cells = restored.cells.toList(),
            selectedIndex = restored.selected,
            notesMode = restored.notesMode,
            mistakes = restored.mistakes,
            hintsRemaining = restored.hintsRemaining,
            elapsedSeconds = game.elapsedSeconds,
            paused = startPaused && !restored.won,
            won = restored.won,
            loading = false,
            isNewRecord = false,
            canUndo = false,
            canErase = restored.canErase,
            currentGameId = data.currentGameId,
            gameId = uiState.gameId + 1,
        )

        if (!startPaused && !restored.won) {
            startTimer()
        }
    }

    private fun persistCurrentGame() {
        val current = session ?: return

        if (current.won || uiState.loading) {
            return
        }

        val record = current.toGameRecord(
            elapsedSeconds = elapsedMillis / 1000,
            updatedAt = System.currentTimeMillis(),
        )
        data = data.upsertGame(record).copy(currentGameId = record.id)
    }

    private fun saveData() {
        viewModelScope.launch {
            saveMutex.withLock {
                runCatching { dataStore.save(data) }
            }
        }
    }

    private suspend fun saveCurrentData(dataToSave: SudokuData = data) {
        saveMutex.withLock {
            dataStore.save(dataToSave)
        }
    }

    private companion object {
        const val CHECKPOINT_INTERVAL_MS = 10_000L
        val STAR_WARNING_SECONDS = setOf(295L, 445L, 595L)
    }

    override fun onCleared() {
        audio.release()
        stopTimer()
        generationJob?.cancel()
        timerJob?.cancel()
    }
}

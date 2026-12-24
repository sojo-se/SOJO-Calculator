package se.sojo.calculator

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Entry point used by Android, iOS, JavaScript and WasmJS. */
@Composable
fun App() {
    CalculatorTheme {
        CalculatorApp()
    }
}

/**
 * The shared calculator surface.
 *
 * This composable owns the long-lived engine, the persisted history store and
 * the feedback preference. The desktop app wraps the same surface in a custom
 * undecorated window with its own close button. Physical keyboard input is
 * handled here for the desktop and web builds (and any device with a keyboard).
 */
@Composable
fun CalculatorApp(modifier: Modifier = Modifier) {
    val historyStore = rememberHistoryStore()
    val settingsStore = rememberSettingsStore()
    val keyFeedback = rememberKeyFeedback()
    val region = remember { systemRegionalSettings() }
    val engine = remember(region, historyStore) {
        CalculatorEngine(region, historyStore = historyStore)
    }
    var state by remember { mutableStateOf(engine.state) }
    var showHistory by remember { mutableStateOf(false) }
    var selectedHistoryIndex by remember { mutableStateOf(0) }
    var feedbackEnabled by remember {
        mutableStateOf(
            runCatching { settingsStore.isKeyFeedbackEnabled() }.getOrDefault(true),
        )
    }

    val focusRequester = remember { FocusRequester() }
    val pressedKeys = remember { mutableSetOf<Key>() }
    var memoryChordPending by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    // A pending "m" memory chord expires on its own after two seconds.
    LaunchedEffect(memoryChordPending) {
        if (memoryChordPending) {
            delay(2000)
            memoryChordPending = false
        }
    }

    val onFeedback: () -> Unit = {
        if (feedbackEnabled) keyFeedback.perform()
    }
    val onToggleFeedback: () -> Unit = {
        feedbackEnabled = !feedbackEnabled
        runCatching { settingsStore.setKeyFeedbackEnabled(feedbackEnabled) }
        keyFeedback.perform()
    }
    val onKey: (CalculatorKey) -> Unit = { key ->
        onFeedback()
        engine.applyKey(key)
        state = engine.state
    }

    val openHistory: () -> Unit = {
        selectedHistoryIndex = 0
        showHistory = true
    }
    val onClearHistory: () -> Unit = {
        engine.clearHistory()
        state = engine.state
        selectedHistoryIndex = 0
    }
    val onDeleteHistory: (Long) -> Unit = { id ->
        engine.deleteHistory(id)
        state = engine.state
        selectedHistoryIndex = selectedHistoryIndex
            .coerceAtMost((engine.state.history.size - 1).coerceAtLeast(0))
    }
    val onSelectHistory: (HistoryEntry) -> Unit = { entry ->
        if (engine.loadHistoryEntry(entry)) {
            state = engine.state
            showHistory = false
        }
    }

    val handleKeyEvent: (KeyEvent) -> Boolean = handler@{ event ->
        when (event.type) {
            KeyEventType.KeyUp -> {
                pressedKeys.remove(event.key)
                return@handler false
            }
            KeyEventType.KeyDown -> Unit
            else -> return@handler false
        }

        // Leave system and browser shortcuts (Ctrl/Cmd/Alt) alone.
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
            memoryChordPending = false
            return@handler false
        }

        val isRepeat = !pressedKeys.add(event.key)
        val shift = event.isShiftPressed
        val key = event.key
        val char = event.utf16CodePoint.let { if (it > 0) it.toChar() else null }

        if (showHistory) {
            when {
                key == Key.DirectionUp -> {
                    if (state.history.isNotEmpty()) {
                        selectedHistoryIndex = (selectedHistoryIndex - 1).coerceAtLeast(0)
                        onFeedback()
                    }
                    return@handler true
                }
                key == Key.DirectionDown -> {
                    if (state.history.isNotEmpty()) {
                        selectedHistoryIndex =
                            (selectedHistoryIndex + 1).coerceAtMost(state.history.lastIndex)
                        onFeedback()
                    }
                    return@handler true
                }
                key == Key.Enter || key == Key.NumPadEnter -> {
                    if (!isRepeat) {
                        state.history.getOrNull(selectedHistoryIndex)?.let { entry ->
                            onFeedback()
                            onSelectHistory(entry)
                        }
                    }
                    return@handler true
                }
                key == Key.Delete || key == Key.Backspace -> {
                    if (!isRepeat) {
                        if (shift) {
                            onFeedback()
                            onClearHistory()
                        } else {
                            state.history.getOrNull(selectedHistoryIndex)?.let { entry ->
                                onFeedback()
                                onDeleteHistory(entry.id)
                            }
                        }
                    }
                    return@handler true
                }
                key == Key.Escape || char == 'h' || char == 'H' -> {
                    if (!isRepeat) {
                        onFeedback()
                        showHistory = false
                    }
                    return@handler true
                }
                else -> return@handler false
            }
        }

        // Memory keys use a chord: m, then c/r/s/+/- for MC/MR/MS/M+/M−.
        if (memoryChordPending) {
            memoryChordPending = false
            val memoryKey = char?.let(::memoryKeyForCharacter)
            if (memoryKey != null) {
                if (!isRepeat) onKey(CalculatorKey.Memory(memoryKey))
                return@handler true
            }
        }
        if (char == 'm' || char == 'M') {
            if (!isRepeat) memoryChordPending = true
            return@handler true
        }

        if (char == 'f' || char == 'F') {
            if (!isRepeat) onToggleFeedback()
            return@handler true
        }
        if (char == 'h' || char == 'H') {
            if (!isRepeat) {
                onFeedback()
                openHistory()
            }
            return@handler true
        }

        val calculatorKey =
            calculatorKeyForSpecialKey(key) ?: char?.let(::calculatorKeyForCharacter)
        if (calculatorKey != null) {
            val repeatable = calculatorKey is CalculatorKey.Digit ||
                calculatorKey is CalculatorKey.OperatorKey ||
                calculatorKey is CalculatorKey.Unary ||
                calculatorKey == CalculatorKey.Decimal ||
                calculatorKey == CalculatorKey.Backspace
            if (repeatable || !isRepeat) onKey(calculatorKey)
            return@handler true
        }
        return@handler false
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent(handleKeyEvent)
                .focusRequester(focusRequester)
                .focusable()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (showHistory) {
                HistoryView(
                    state = state,
                    selectedIndex = selectedHistoryIndex,
                    onBack = { showHistory = false },
                    onClear = onClearHistory,
                    onDelete = onDeleteHistory,
                    onSelect = onSelectHistory,
                    onFeedback = onFeedback,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CalculatorView(
                    state = state,
                    region = region,
                    onKey = onKey,
                    onOpenHistory = openHistory,
                    onFeedback = onFeedback,
                    feedbackEnabled = feedbackEnabled,
                    showFeedbackToggle = supportsKeyFeedback,
                    onToggleFeedback = onToggleFeedback,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

package se.sojo.calculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
 * undecorated window with its own close button.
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
    var feedbackEnabled by remember {
        mutableStateOf(
            runCatching { settingsStore.isKeyFeedbackEnabled() }.getOrDefault(true),
        )
    }

    val onFeedback: () -> Unit = {
        if (feedbackEnabled) keyFeedback.perform()
    }
    val onToggleFeedback: () -> Unit = {
        feedbackEnabled = !feedbackEnabled
        runCatching { settingsStore.setKeyFeedbackEnabled(feedbackEnabled) }
        keyFeedback.perform()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (showHistory) {
                HistoryView(
                    state = state,
                    onBack = { showHistory = false },
                    onClear = {
                        engine.clearHistory()
                        state = engine.state
                    },
                    onDelete = { id ->
                        engine.deleteHistory(id)
                        state = engine.state
                    },
                    onSelect = { entry ->
                        if (engine.loadHistoryEntry(entry)) {
                            state = engine.state
                            showHistory = false
                        }
                    },
                    onFeedback = onFeedback,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CalculatorView(
                    engine = engine,
                    state = state,
                    region = region,
                    onStateChanged = { state = engine.state },
                    onOpenHistory = { showHistory = true },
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

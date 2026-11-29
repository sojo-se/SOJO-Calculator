package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

actual val supportsKeyFeedback: Boolean = true

@Composable
actual fun rememberKeyFeedback(): KeyFeedback = remember {
    KeyFeedback { vibrate() }
}

@Composable
actual fun rememberSettingsStore(): SettingsStore = remember { BrowserSettingsStore() }

private class BrowserSettingsStore : SettingsStore {
    override fun isKeyFeedbackEnabled(): Boolean =
        storageGet(KEY_FEEDBACK_STORAGE_KEY)?.toBooleanStrictOrNull() ?: true

    override fun setKeyFeedbackEnabled(enabled: Boolean) {
        storageSet(KEY_FEEDBACK_STORAGE_KEY, enabled.toString())
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun vibrate(): Unit =
    js("if (navigator.vibrate) navigator.vibrate(8)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun storageGet(key: String): String? =
    js("localStorage.getItem(key)")

@OptIn(ExperimentalWasmJsInterop::class)
private fun storageSet(key: String, value: String): Unit =
    js("localStorage.setItem(key, value)")

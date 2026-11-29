package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

private fun vibrate() {
    js("if (navigator.vibrate) navigator.vibrate(8)")
}

private fun storageGet(key: String): String? =
    js("localStorage.getItem(key)") as String?

private fun storageSet(key: String, value: String) {
    js("localStorage.setItem(key, value)")
}

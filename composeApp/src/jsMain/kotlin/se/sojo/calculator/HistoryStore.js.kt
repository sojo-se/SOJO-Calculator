package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.js.js

@Composable
actual fun rememberHistoryStore(): HistoryStore = remember { BrowserHistoryStore() }

private class BrowserHistoryStore : HistoryStore {
    override fun load(): List<HistoryEntry> = try {
        decodeHistory(storageGet(HISTORY_STORAGE_KEY))
    } catch (_: Throwable) {
        emptyList()
    }

    override fun save(entries: List<HistoryEntry>) {
        try {
            storageSet(HISTORY_STORAGE_KEY, encodeHistory(entries))
        } catch (_: Throwable) {
            // History persistence must never break the calculator.
        }
    }
}

private fun storageGet(key: String): String? =
    js("localStorage.getItem(key)") as String?

private fun storageSet(key: String, value: String) {
    js("localStorage.setItem(key, value)")
}

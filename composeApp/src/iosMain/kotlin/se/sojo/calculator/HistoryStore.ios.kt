package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
actual fun rememberHistoryStore(): HistoryStore = remember { IosHistoryStore() }

private class IosHistoryStore : HistoryStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun load(): List<HistoryEntry> = try {
        decodeHistory(defaults.stringForKey(HISTORY_STORAGE_KEY))
    } catch (_: Exception) {
        emptyList()
    }

    override fun save(entries: List<HistoryEntry>) {
        try {
            defaults.setObject(encodeHistory(entries), forKey = HISTORY_STORAGE_KEY)
        } catch (_: Exception) {
            // History persistence must never break the calculator.
        }
    }
}

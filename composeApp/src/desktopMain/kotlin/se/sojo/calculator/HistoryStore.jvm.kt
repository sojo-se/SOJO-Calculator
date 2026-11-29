package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File

@Composable
actual fun rememberHistoryStore(): HistoryStore = remember { DesktopHistoryStore() }

private class DesktopHistoryStore : HistoryStore {
    private val file = File(System.getProperty("user.home"), ".sojo-calculator/history.txt")

    override fun load(): List<HistoryEntry> = try {
        if (file.isFile) decodeHistory(file.readText(Charsets.UTF_8)) else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    override fun save(entries: List<HistoryEntry>) {
        try {
            file.parentFile?.mkdirs()
            file.writeText(encodeHistory(entries), Charsets.UTF_8)
        } catch (_: Exception) {
            // History persistence must never break the calculator.
        }
    }
}

package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File

@Composable
actual fun rememberHistoryStore(): HistoryStore = remember { DesktopHistoryStore() }

private class DesktopHistoryStore : HistoryStore {
    private val file = File(DesktopDirs.dataDir, "history.txt")
    private val legacyFile = File(DesktopDirs.legacyDir, "history.txt")

    override fun load(): List<HistoryEntry> = try {
        val content = when {
            file.isFile -> file.readText(Charsets.UTF_8)
            legacyFile.isFile -> legacyFile.readText(Charsets.UTF_8).also { raw ->
                migrateLegacy(raw)
            }
            else -> null
        }
        if (content == null) emptyList() else decodeHistory(content)
    } catch (_: Exception) {
        emptyList()
    }

    /**
     * Copies history from the old `~/.sojo-calculator/history.txt` location
     * to the shared SOJO.se data folder and removes the old file and folder.
     */
    private fun migrateLegacy(raw: String) {
        try {
            file.parentFile?.mkdirs()
            file.writeText(raw, Charsets.UTF_8)
            legacyFile.delete()
            legacyFile.parentFile?.delete()
        } catch (_: Exception) {
            // Leave the legacy file in place if the copy fails.
        }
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

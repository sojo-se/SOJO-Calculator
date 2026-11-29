package se.sojo.calculator

import androidx.compose.runtime.Composable

/**
 * Persistence boundary for the calculator history.
 *
 * Implementations are platform-specific (SharedPreferences, NSUserDefaults,
 * a desktop file or browser localStorage) and must swallow storage errors so a
 * failed write never interrupts a calculation.
 */
interface HistoryStore {
    fun load(): List<HistoryEntry>
    fun save(entries: List<HistoryEntry>)
}

@Composable
expect fun rememberHistoryStore(): HistoryStore

internal const val HISTORY_STORAGE_KEY = "sojo_calculator_history_v1"

// Control characters cannot appear in calculator expressions or results.
private const val FIELD_SEPARATOR = '\u001F'
private const val ENTRY_SEPARATOR = '\u001E'
private const val MAX_PERSISTED_HISTORY = 100

/**
 * Line-oriented encoding:
 * `id<FS>expression<FS>result<FS>rawResult<ES>...`.
 * The raw result was added later; [decodeHistory] also accepts the legacy
 * three-field form.
 */
internal fun encodeHistory(entries: List<HistoryEntry>): String =
    entries.joinToString(ENTRY_SEPARATOR.toString()) { entry ->
        listOf(
            entry.id.toString(),
            entry.expression,
            entry.result,
            entry.rawResult.orEmpty(),
        ).joinToString(FIELD_SEPARATOR.toString())
    }

/** Decodes new four-field entries and legacy three-field entries. */
internal fun decodeHistory(value: String?): List<HistoryEntry> {
    if (value.isNullOrEmpty()) return emptyList()

    return value
        .split(ENTRY_SEPARATOR)
        .mapNotNull { line ->
            val parts = line.split(FIELD_SEPARATOR)
            if (parts.size !in 3..4) return@mapNotNull null

            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            HistoryEntry(
                id = id,
                expression = parts[1],
                result = parts[2],
                rawResult = parts.getOrNull(3)?.takeIf { it.isNotEmpty() },
            )
        }
        .take(MAX_PERSISTED_HISTORY)
}

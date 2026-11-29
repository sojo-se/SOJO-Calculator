package se.sojo.calculator

import androidx.compose.runtime.Composable

/**
 * Platform-backed storage for the calculator history.
 */
interface HistoryStore {
    fun load(): List<HistoryEntry>
    fun save(entries: List<HistoryEntry>)
}

@Composable
expect fun rememberHistoryStore(): HistoryStore

internal const val HISTORY_STORAGE_KEY = "sojo_calculator_history_v1"

private const val FIELD_SEPARATOR = '\u001F'
private const val ENTRY_SEPARATOR = '\u001E'
private const val MAX_PERSISTED_HISTORY = 100

internal fun encodeHistory(entries: List<HistoryEntry>): String =
    entries.joinToString(ENTRY_SEPARATOR.toString()) { entry ->
        listOf(
            entry.id.toString(),
            entry.expression,
            entry.result,
            entry.rawResult.orEmpty(),
        ).joinToString(FIELD_SEPARATOR.toString())
    }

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

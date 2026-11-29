package se.sojo.calculator

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberHistoryStore(): HistoryStore {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidHistoryStore(context) }
}

private class AndroidHistoryStore(context: Context) : HistoryStore {
    private val preferences = context.getSharedPreferences("sojo_calculator", Context.MODE_PRIVATE)

    override fun load(): List<HistoryEntry> =
        decodeHistory(preferences.getString(HISTORY_STORAGE_KEY, null))

    override fun save(entries: List<HistoryEntry>) {
        preferences.edit()
            .putString(HISTORY_STORAGE_KEY, encodeHistory(entries))
            .apply()
    }
}

package se.sojo.calculator

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

actual val supportsKeyFeedback: Boolean = true

@Composable
actual fun rememberKeyFeedback(): KeyFeedback {
    val view = LocalView.current
    return remember(view) {
        KeyFeedback {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
}

@Composable
actual fun rememberSettingsStore(): SettingsStore {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidSettingsStore(context) }
}

private class AndroidSettingsStore(context: Context) : SettingsStore {
    private val preferences = context.getSharedPreferences("sojo_calculator", Context.MODE_PRIVATE)

    override fun isKeyFeedbackEnabled(): Boolean =
        preferences.getBoolean(KEY_FEEDBACK_STORAGE_KEY, true)

    override fun setKeyFeedbackEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_FEEDBACK_STORAGE_KEY, enabled).apply()
    }
}

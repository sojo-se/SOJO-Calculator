package se.sojo.calculator

import androidx.compose.runtime.Composable

/** Performs the platform-appropriate feedback for a key press. */
fun interface KeyFeedback {
    fun perform()
}

/** Persisted user settings that are not part of the calculation history. */
interface SettingsStore {
    fun isKeyFeedbackEnabled(): Boolean
    fun setKeyFeedbackEnabled(enabled: Boolean)
}

@Composable
expect fun rememberKeyFeedback(): KeyFeedback

@Composable
expect fun rememberSettingsStore(): SettingsStore

/** False on platforms without a useful key feedback implementation. */
expect val supportsKeyFeedback: Boolean

internal const val KEY_FEEDBACK_STORAGE_KEY = "sojo_calculator_key_feedback_v1"

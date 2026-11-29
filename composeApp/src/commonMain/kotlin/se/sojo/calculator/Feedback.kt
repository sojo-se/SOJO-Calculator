package se.sojo.calculator

import androidx.compose.runtime.Composable

/**
 * Performs platform-appropriate feedback for a user interaction.
 *
 * Android uses direct vibration with a tone fallback, iOS uses a light impact
 * generator, desktop plays a short synthesized click and the web targets use
 * `navigator.vibrate` where available.
 */
fun interface KeyFeedback {
    fun perform()
}

/**
 * Persisted user settings that are separate from calculation history.
 * The feedback preference defaults to enabled when no value has been stored.
 */
interface SettingsStore {
    fun isKeyFeedbackEnabled(): Boolean
    fun setKeyFeedbackEnabled(enabled: Boolean)
}

@Composable
expect fun rememberKeyFeedback(): KeyFeedback

@Composable
expect fun rememberSettingsStore(): SettingsStore

/** False on platforms without a useful interaction feedback implementation. */
expect val supportsKeyFeedback: Boolean

internal const val KEY_FEEDBACK_STORAGE_KEY = "sojo_calculator_key_feedback_v1"

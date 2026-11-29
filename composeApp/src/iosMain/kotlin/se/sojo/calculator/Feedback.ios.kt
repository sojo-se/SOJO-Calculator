package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

actual val supportsKeyFeedback: Boolean = true

@Composable
actual fun rememberKeyFeedback(): KeyFeedback = remember {
    val generator = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    KeyFeedback { generator.impactOccurred() }
}

@Composable
actual fun rememberSettingsStore(): SettingsStore = remember { IosSettingsStore() }

private class IosSettingsStore : SettingsStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun isKeyFeedbackEnabled(): Boolean =
        if (defaults.objectForKey(KEY_FEEDBACK_STORAGE_KEY) == null) {
            true
        } else {
            defaults.boolForKey(KEY_FEEDBACK_STORAGE_KEY)
        }

    override fun setKeyFeedbackEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_FEEDBACK_STORAGE_KEY)
    }
}

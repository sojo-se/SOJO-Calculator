package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

actual val supportsKeyFeedback: Boolean = true

@Composable
actual fun rememberKeyFeedback(): KeyFeedback = remember {
    val click = runCatching { createClickClip() }.getOrNull()
    KeyFeedback {
        click?.let {
            it.stop()
            it.framePosition = 0
            it.start()
        }
    }
}

@Composable
actual fun rememberSettingsStore(): SettingsStore = remember { DesktopSettingsStore() }

private class DesktopSettingsStore : SettingsStore {
    private val preferences = Preferences.userRoot().node("se/sojo/calculator")

    override fun isKeyFeedbackEnabled(): Boolean =
        preferences.getBoolean(KEY_FEEDBACK_STORAGE_KEY, true)

    override fun setKeyFeedbackEnabled(enabled: Boolean) {
        preferences.putBoolean(KEY_FEEDBACK_STORAGE_KEY, enabled)
    }
}

private fun createClickClip(): Clip {
    val sampleRate = 44_100
    val sampleCount = sampleRate * 8 / 1_000
    val data = ByteArray(sampleCount * 2)

    for (index in 0 until sampleCount) {
        val time = index.toDouble() / sampleRate
        val envelope = exp(-time * 420.0)
        val sample = (
            sin(2.0 * PI * 1_750.0 * time) *
                envelope *
                Short.MAX_VALUE *
                0.22
            ).toInt()

        data[index * 2] = (sample and 0xFF).toByte()
        data[index * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
    }

    val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
    return AudioSystem.getClip().apply {
        open(format, data, 0, data.size)
    }
}

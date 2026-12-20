package se.sojo.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.util.Properties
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
    private val file = File(DesktopDirs.configDir, "settings.properties")
    private val legacyPreferences = Preferences.userRoot().node("se/sojo/calculator")

    private fun readSettings(): Properties = Properties().apply {
        runCatching {
            if (file.isFile) file.inputStream().use { load(it) }
        }
    }

    override fun isKeyFeedbackEnabled(): Boolean {
        readSettings().getProperty(KEY_FEEDBACK_STORAGE_KEY)
            ?.toBooleanStrictOrNull()
            ?.let { return it }
        val legacy = runCatching {
            legacyPreferences.get(KEY_FEEDBACK_STORAGE_KEY, null)
        }.getOrNull()
        return legacy?.toBooleanStrictOrNull() ?: true
    }

    override fun setKeyFeedbackEnabled(enabled: Boolean) {
        try {
            val settings = readSettings()
            settings.setProperty(KEY_FEEDBACK_STORAGE_KEY, enabled.toString())
            file.parentFile?.mkdirs()
            file.outputStream().use { settings.store(it, "SOJO Calculator settings") }
            // Drop the old Java Preferences entry once the file holds the value.
            runCatching { legacyPreferences.removeNode() }
        } catch (_: Exception) {
            // A failed preference write must not break the calculator.
        }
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

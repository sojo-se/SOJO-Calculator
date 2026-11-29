package se.sojo.calculator

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

actual val supportsKeyFeedback: Boolean = true

@Composable
actual fun rememberKeyFeedback(): KeyFeedback {
    val context = LocalContext.current.applicationContext
    val vibrator = remember(context) { context.systemVibrator() }
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 30) }.getOrNull()
    }

    DisposableEffect(toneGenerator) {
        onDispose { toneGenerator?.release() }
    }

    return remember(vibrator, toneGenerator) {
        KeyFeedback {
            val vibrated = runCatching {
                if (vibrator?.hasVibrator() == true) {
                    vibrator.vibrateOnce()
                    true
                } else {
                    false
                }
            }.getOrDefault(false)

            if (!vibrated) {
                runCatching {
                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 20)
                }
            }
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

private fun Context.systemVibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

private fun Vibrator.vibrateOnce() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrate(VibrationEffect.createOneShot(20L, 120))
    } else {
        @Suppress("DEPRECATION")
        vibrate(20L)
    }
}

package se.sojo.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.awt.Dimension
import javax.imageio.ImageIO

/**
 * Desktop entry point.
 *
 * The app uses a single undecorated, resizable window. Compose Desktop's
 * [WindowDraggableArea] handles native-feeling window dragging through AWT
 * mouse-motion events. The window size and position are remembered between
 * launches (see [WindowPlacementStore]).
 */
fun main() = application {
    val initialWindow = remember { computeInitialWindow() }
    val windowState = rememberWindowState(
        size = initialWindow.toWindowSize(),
        position = WindowPosition(initialWindow.x.dp, initialWindow.y.dp),
    )
    val settingsStore = rememberSettingsStore()
    val keyFeedback = rememberKeyFeedback()
    // Read the preference at click time so toggling feedback takes effect
    // immediately, including for the window close button.
    val closeApplication = {
        saveWindowPlacement(windowState)
        val feedbackEnabled = runCatching {
            settingsStore.isKeyFeedbackEnabled()
        }.getOrDefault(true)

        if (feedbackEnabled) keyFeedback.perform()
        exitApplication()
    }

    Window(
        onCloseRequest = closeApplication,
        title = "Calculator – by SOJO.se",
        state = windowState,
        undecorated = true,
        resizable = true,
    ) {
        val appIcon = remember {
            object {}.javaClass
                .getResourceAsStream("/sojo-icon.png")
                ?.use { ImageIO.read(it) }
        }

        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(initialWindow.minWidth, initialWindow.minHeight)
            appIcon?.let { window.iconImage = it }
        }

        // Persist the size and position while the user drags or resizes the window.
        LaunchedEffect(windowState) {
            snapshotFlow {
                Triple(windowState.size, windowState.position, windowState.placement)
            }.collectLatest {
                delay(300)
                saveWindowPlacement(windowState)
            }
        }

        CalculatorTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(Modifier.fillMaxSize()) {
                    WindowDraggableArea {
                        DesktopTitleBar(onClose = closeApplication)
                    }
                    CalculatorApp(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Integrated desktop title bar with the app name and a single close button. */
@Composable
private fun DesktopTitleBar(onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Calculator – by SOJO.se",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            CloseIcon(
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

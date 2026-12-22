package se.sojo.calculator

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Toolkit
import java.io.File
import java.util.Properties
import kotlin.math.roundToInt

/** Default window size in Compose dp (1 dp equals 1 AWT user-space unit on desktop). */
internal const val DEFAULT_WINDOW_WIDTH = 420
internal const val DEFAULT_WINDOW_HEIGHT = 760
internal const val MIN_WINDOW_WIDTH = 360
internal const val MIN_WINDOW_HEIGHT = 640

/** Saved window bounds, stored in dp / AWT user-space units. */
internal data class SavedWindow(
    val width: Int,
    val height: Int,
    val x: Int,
    val y: Int,
)

/** Window bounds and minimum size to use when the window is created. */
internal data class InitialWindow(
    val width: Int,
    val height: Int,
    val x: Int,
    val y: Int,
    val minWidth: Int,
    val minHeight: Int,
)

/**
 * Persists the desktop window size and position in `window.properties` in the
 * per-user config folder, so the next launch restores the same size and the
 * same monitor.
 */
internal object WindowPlacementStore {
    private val file = File(DesktopDirs.configDir, "window.properties")

    fun load(): SavedWindow? = try {
        if (file.isFile) {
            val props = Properties()
            file.inputStream().use { props.load(it) }
            val width = props.getProperty("width")?.toIntOrNull()
            val height = props.getProperty("height")?.toIntOrNull()
            val x = props.getProperty("x")?.toIntOrNull()
            val y = props.getProperty("y")?.toIntOrNull()
            if (width != null && height != null && x != null && y != null && width > 0 && height > 0) {
                SavedWindow(width, height, x, y)
            } else {
                null
            }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    fun save(window: SavedWindow) {
        try {
            val props = Properties()
            props.setProperty("width", window.width.toString())
            props.setProperty("height", window.height.toString())
            props.setProperty("x", window.x.toString())
            props.setProperty("y", window.y.toString())
            file.parentFile?.mkdirs()
            file.outputStream().use { props.store(it, "SOJO Calculator window") }
        } catch (_: Exception) {
            // Window placement must never prevent the app from closing.
        }
    }
}

/** Work area (screen bounds minus taskbar/dock) of every attached screen, in user space. */
internal fun screenWorkAreas(): List<Rectangle> = try {
    val toolkit = Toolkit.getDefaultToolkit()
    GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { device ->
        val config = device.defaultConfiguration
        val bounds = config.bounds
        val insets = runCatching { toolkit.getScreenInsets(config) }.getOrNull()
        if (insets == null) {
            bounds
        } else {
            Rectangle(
                bounds.x + insets.left,
                bounds.y + insets.top,
                bounds.width - insets.left - insets.right,
                bounds.height - insets.top - insets.bottom,
            )
        }
    }
} catch (_: Exception) {
    emptyList()
}

/**
 * Chooses the initial window bounds:
 *
 * - A saved size and position is restored and clamped to the screen it was on,
 *   so it stays reachable if the monitor layout changed.
 * - If the saved position is on a screen that is no longer attached, the window
 *   is centred on the primary screen with its saved size.
 * - On first launch the default size is clamped to the primary work area, so
 *   the whole window (including its corners) is always reachable on small or
 *   heavily scaled screens.
 */
internal fun computeInitialWindow(
    screens: List<Rectangle>,
    saved: SavedWindow?,
): InitialWindow {
    val usable = screens.filter { it.width > 0 && it.height > 0 }
        .ifEmpty { listOf(Rectangle(0, 0, DEFAULT_WINDOW_WIDTH, DEFAULT_WINDOW_HEIGHT)) }
    val primary = usable.first()

    if (saved != null) {
        val centerX = saved.x + saved.width / 2
        val centerY = saved.y + saved.height / 2
        val screen = usable.firstOrNull { it.contains(centerX, centerY) }
            ?: usable.firstOrNull { it.contains(saved.x, saved.y) }
        if (screen != null) {
            val width = saved.width.coerceIn(minOf(MIN_WINDOW_WIDTH, screen.width), screen.width)
            val height = saved.height.coerceIn(minOf(MIN_WINDOW_HEIGHT, screen.height), screen.height)
            val x = saved.x.coerceIn(screen.x, screen.x + screen.width - width)
            val y = saved.y.coerceIn(screen.y, screen.y + screen.height - height)
            return InitialWindow(
                width = width,
                height = height,
                x = x,
                y = y,
                minWidth = minOf(MIN_WINDOW_WIDTH, screen.width),
                minHeight = minOf(MIN_WINDOW_HEIGHT, screen.height),
            )
        }
    }

    val width: Int
    val height: Int
    if (saved != null) {
        // The saved monitor is gone: keep the saved size but centre on the primary screen.
        width = saved.width.coerceIn(minOf(MIN_WINDOW_WIDTH, primary.width), primary.width)
        height = saved.height.coerceIn(minOf(MIN_WINDOW_HEIGHT, primary.height), primary.height)
    } else {
        width = minOf(DEFAULT_WINDOW_WIDTH, primary.width)
        height = minOf(DEFAULT_WINDOW_HEIGHT, primary.height)
    }
    return InitialWindow(
        width = width,
        height = height,
        x = primary.x + (primary.width - width) / 2,
        y = primary.y + (primary.height - height) / 2,
        minWidth = minOf(MIN_WINDOW_WIDTH, width),
        minHeight = minOf(MIN_WINDOW_HEIGHT, height),
    )
}

internal fun computeInitialWindow(): InitialWindow =
    computeInitialWindow(screenWorkAreas(), WindowPlacementStore.load())

/** Saves the current floating window bounds; maximized or minimized states are ignored. */
internal fun saveWindowPlacement(windowState: WindowState) {
    if (windowState.placement != WindowPlacement.Floating) return
    val position = windowState.position as? WindowPosition.Absolute ?: return
    val size = windowState.size
    WindowPlacementStore.save(
        SavedWindow(
            width = size.width.value.roundToInt(),
            height = size.height.value.roundToInt(),
            x = position.x.value.roundToInt(),
            y = position.y.value.roundToInt(),
        ),
    )
}

internal fun InitialWindow.toWindowSize(): DpSize = DpSize(width.dp, height.dp)

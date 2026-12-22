package se.sojo.calculator

import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WindowPlacementTest {
    @Test
    fun firstLaunchFitsInsideTheWorkArea() {
        // Laptop at 250% scaling: 2880x1920 becomes 1152x768 user-space units,
        // and the taskbar leaves a work area of 1152x700.
        val workArea = Rectangle(0, 0, 1152, 700)
        val window = computeInitialWindow(listOf(workArea), saved = null)

        assertEquals(420, window.width)
        assertEquals(700, window.height)
        assertEquals(366, window.x)
        assertEquals(0, window.y)
        assertTrue(window.x + window.width <= workArea.width)
        assertTrue(window.y + window.height <= workArea.height)
    }

    @Test
    fun savedSizeAndPositionOnSecondMonitorAreRestored() {
        val leftScreen = Rectangle(0, 0, 1920, 1040)
        val rightScreen = Rectangle(1920, 0, 1280, 984)
        val saved = SavedWindow(width = 520, height = 700, x = 2300, y = 120)

        val window = computeInitialWindow(listOf(leftScreen, rightScreen), saved)

        assertEquals(520, window.width)
        assertEquals(700, window.height)
        assertEquals(2300, window.x)
        assertEquals(120, window.y)
    }

    @Test
    fun savedWindowOnDetachedMonitorIsCentredOnPrimary() {
        val primary = Rectangle(0, 0, 1920, 1040)
        val saved = SavedWindow(width = 520, height = 700, x = 2600, y = 120)

        val window = computeInitialWindow(listOf(primary), saved)

        assertEquals(520, window.width)
        assertEquals(700, window.height)
        assertEquals((1920 - 520) / 2, window.x)
        assertEquals((1040 - 700) / 2, window.y)
    }

    @Test
    fun savedWindowLargerThanNewScreenIsClamped() {
        val smallScreen = Rectangle(0, 0, 1152, 700)
        val saved = SavedWindow(width = 900, height = 900, x = 100, y = 50)

        val window = computeInitialWindow(listOf(smallScreen), saved)

        assertEquals(900, window.width)
        assertEquals(700, window.height)
        assertEquals(100, window.x)
        assertEquals(0, window.y)
    }
}

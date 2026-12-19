package se.sojo.calculator

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Calculator-specific semantic colors, aligned with the SOJO.se palette:
 * paper `#F6F3EE`, paper-deep `#EFEAE1`, ink `#0C1524`, muted `#5C6A7D`,
 * line `#E2DCD2`, gold `#E9B44C`, gold-deep `#8A5A13` and the light accent
 * `#F7D390`.
 *
 * Memory, function, number and operator keys deliberately have separate
 * backgrounds; `DEL` and `CE/C` always share the red clear-key color.
 * Gold is reserved for the `=` key, the memory indicator and the dark-theme
 * memory labels so it stays a single brand accent.
 */
internal data class CalculatorPalette(
    val displayBackground: Color,
    val displayContent: Color,
    val expressionContent: Color,
    val memoryContent: Color,
    val memoryButton: Color,
    val memoryButtonContent: Color,
    val functionButton: Color,
    val functionContent: Color,
    val numberButton: Color,
    val numberContent: Color,
    val operatorButton: Color,
    val operatorContent: Color,
    val clearButton: Color,
    val clearContent: Color,
    val deleteButton: Color,
    val deleteContent: Color,
    val equalsButton: Color,
    val equalsContent: Color,
    val divider: Color,
)

private val LightPalette = CalculatorPalette(
    // Ink display on paper background, like the SOJO.se logo tile.
    displayBackground = Color(0xFF0C1524),
    displayContent = Color(0xFFF6F3EE),
    expressionContent = Color(0xFF9AA7B8),
    memoryContent = Color(0xFFE9B44C),
    memoryButton = Color(0xFF5C6A7D),
    memoryButtonContent = Color(0xFFF6F3EE),
    functionButton = Color(0xFFF7D390),
    functionContent = Color(0xFF0C1524),
    numberButton = Color(0xFF2A3A50),
    numberContent = Color(0xFFF6F3EE),
    operatorButton = Color(0xFF0C1524),
    operatorContent = Color(0xFFF6F3EE),
    clearButton = Color(0xFFC62828),
    clearContent = Color(0xFFFFFFFF),
    deleteButton = Color(0xFFC62828),
    deleteContent = Color(0xFFFFFFFF),
    equalsButton = Color(0xFFE9B44C),
    equalsContent = Color(0xFF0C1524),
    divider = Color(0xFF223048),
)

private val DarkPalette = CalculatorPalette(
    displayBackground = Color(0xFF0C1524),
    displayContent = Color(0xFFF6F3EE),
    expressionContent = Color(0xFF93A0B4),
    memoryContent = Color(0xFFE9B44C),
    memoryButton = Color(0xFF1B2839),
    memoryButtonContent = Color(0xFFE9B44C),
    functionButton = Color(0xFF1F2D40),
    functionContent = Color(0xFFF6F3EE),
    numberButton = Color(0xFF2A3B53),
    numberContent = Color(0xFFF6F3EE),
    operatorButton = Color(0xFF121D2E),
    operatorContent = Color(0xFFF6F3EE),
    clearButton = Color(0xFFB3261E),
    clearContent = Color(0xFFFFFFFF),
    deleteButton = Color(0xFFB3261E),
    deleteContent = Color(0xFFFFFFFF),
    equalsButton = Color(0xFFE9B44C),
    equalsContent = Color(0xFF0C1524),
    divider = Color(0xFF1F2D42),
)

private val LightScheme = lightColorScheme(
    primary = LightPalette.equalsButton,
    onPrimary = LightPalette.equalsContent,
    background = Color(0xFFF6F3EE),
    onBackground = Color(0xFF0C1524),
    surface = Color(0xFFF6F3EE),
    onSurface = Color(0xFF0C1524),
)

private val DarkScheme = darkColorScheme(
    primary = DarkPalette.equalsButton,
    onPrimary = DarkPalette.equalsContent,
    background = Color(0xFF080E18),
    onBackground = Color(0xFFF6F3EE),
    surface = Color(0xFF080E18),
    onSurface = Color(0xFFF6F3EE),
)

internal val LocalCalculatorPalette = staticCompositionLocalOf { LightPalette }

/**
 * Applies the Material3 scheme and exposes [LocalCalculatorPalette] to the
 * calculator components. Light mode uses the SOJO.se paper surface with an
 * ink display; dark mode uses the deeper ink background with the same key
 * grouping.
 */
@Composable
fun CalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalCalculatorPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            content = content,
        )
    }
}

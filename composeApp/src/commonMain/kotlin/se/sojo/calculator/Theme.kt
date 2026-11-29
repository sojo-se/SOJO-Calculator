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
 * Calculator-specific semantic colors.
 *
 * Memory, function, number and operator keys deliberately have separate
 * backgrounds; `DEL` and `CE/C` always share the red clear-key color.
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
    displayBackground = Color(0xFF16171A),
    displayContent = Color(0xFFFFFFFF),
    expressionContent = Color(0xFF9CA2AC),
    memoryContent = Color(0xFFFFB74D),
    memoryButton = Color(0xFF8F97A3),
    memoryButtonContent = Color(0xFF1D1F23),
    functionButton = Color(0xFFB8B8B8),
    functionContent = Color(0xFF1D1F23),
    numberButton = Color(0xFF3F4B5E),
    numberContent = Color(0xFFFFFFFF),
    operatorButton = Color(0xFF23272E),
    operatorContent = Color(0xFFFFFFFF),
    clearButton = Color(0xFFC62828),
    clearContent = Color(0xFFFFFFFF),
    deleteButton = Color(0xFFC62828),
    deleteContent = Color(0xFFFFFFFF),
    equalsButton = Color(0xFF1B7A36),
    equalsContent = Color(0xFFFFFFFF),
    divider = Color(0xFF2D3037),
)

private val DarkPalette = CalculatorPalette(
    displayBackground = Color(0xFF0A0B0D),
    displayContent = Color(0xFFF4F5F7),
    expressionContent = Color(0xFF9AA0AA),
    memoryContent = Color(0xFFFFB74D),
    memoryButton = Color(0xFF5E6672),
    memoryButtonContent = Color(0xFFFFFFFF),
    functionButton = Color(0xFF30363E),
    functionContent = Color(0xFFF4F5F7),
    numberButton = Color(0xFF2F4058),
    numberContent = Color(0xFFF4F5F7),
    operatorButton = Color(0xFF171B21),
    operatorContent = Color(0xFFF4F5F7),
    clearButton = Color(0xFFB3261E),
    clearContent = Color(0xFFFFFFFF),
    deleteButton = Color(0xFFB3261E),
    deleteContent = Color(0xFFFFFFFF),
    equalsButton = Color(0xFF1E7A36),
    equalsContent = Color(0xFFFFFFFF),
    divider = Color(0xFF24272D),
)

private val LightScheme = lightColorScheme(
    primary = LightPalette.equalsButton,
    onPrimary = LightPalette.equalsContent,
    background = Color(0xFFF2F2F2),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFF2F2F2),
    onSurface = Color(0xFF1A1A1A),
)

private val DarkScheme = darkColorScheme(
    primary = DarkPalette.equalsButton,
    onPrimary = DarkPalette.equalsContent,
    background = Color(0xFF111317),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF111317),
    onSurface = Color(0xFFF4F5F7),
)

internal val LocalCalculatorPalette = staticCompositionLocalOf { LightPalette }

/**
 * Applies the Material3 scheme and exposes [LocalCalculatorPalette] to the
 * calculator components. Light mode mirrors the original SOJO design; dark
 * mode keeps the same grouping with lower-luminance surfaces.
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

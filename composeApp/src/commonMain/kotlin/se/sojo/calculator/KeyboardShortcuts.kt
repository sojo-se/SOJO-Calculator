package se.sojo.calculator

import androidx.compose.ui.input.key.Key

/**
 * Physical keyboard mapping for the desktop app and the web builds.
 *
 * Character keys are read from the produced character
 * (`KeyEvent.utf16CodePoint`), so a Swedish keyboard types `,` for the decimal
 * separator and `-` for subtraction. Functions without a natural character get
 * letter shortcuts (documented in the README).
 */
internal fun calculatorKeyForCharacter(char: Char): CalculatorKey? = when (char) {
    in '0'..'9' -> CalculatorKey.Digit(char)
    '.', ',' -> CalculatorKey.Decimal
    '+' -> CalculatorKey.OperatorKey(Operator.ADD)
    '-', '−' -> CalculatorKey.OperatorKey(Operator.SUBTRACT)
    '*', '×', 'x', 'X' -> CalculatorKey.OperatorKey(Operator.MULTIPLY)
    '/', '÷' -> CalculatorKey.OperatorKey(Operator.DIVIDE)
    '=' -> CalculatorKey.Equals
    '%' -> CalculatorKey.Unary(UnaryOperation.PERCENT)
    '^', 'e', 'E' -> CalculatorKey.OperatorKey(Operator.POWER)
    'q', 'Q' -> CalculatorKey.Unary(UnaryOperation.SQUARE)
    'c', 'C' -> CalculatorKey.Unary(UnaryOperation.CUBE)
    's' -> CalculatorKey.Unary(UnaryOperation.SQUARE_ROOT)
    'S' -> CalculatorKey.Unary(UnaryOperation.CUBE_ROOT)
    'i', 'I' -> CalculatorKey.Unary(UnaryOperation.RECIPROCAL)
    'p', 'P' -> CalculatorKey.Pi
    'r', 'R' -> CalculatorKey.Random
    'd', 'D' -> CalculatorKey.OperatorKey(Operator.MOD)
    'n', 'N' -> CalculatorKey.ToggleSign
    else -> null
}

/**
 * Second key of the `m …` memory chord: `m c` = MC, `m r` = MR, `m s` = MS,
 * `m +` = M+ and `m -` = M−.
 */
internal fun memoryKeyForCharacter(char: Char): MemoryKey? = when (char) {
    'c', 'C' -> MemoryKey.CLEAR
    'r', 'R' -> MemoryKey.RECALL
    's', 'S' -> MemoryKey.STORE
    '+' -> MemoryKey.ADD
    '-', '−' -> MemoryKey.SUBTRACT
    else -> null
}

/** Special keys that do not arrive as ordinary characters. */
internal fun calculatorKeyForSpecialKey(key: Key): CalculatorKey? = when (key) {
    Key.Enter, Key.NumPadEnter, Key.NumPadEquals -> CalculatorKey.Equals
    Key.Backspace -> CalculatorKey.Backspace
    Key.Delete, Key.Escape -> CalculatorKey.Clear
    Key.F9 -> CalculatorKey.ToggleSign
    Key.NumPad0 -> CalculatorKey.Digit('0')
    Key.NumPad1 -> CalculatorKey.Digit('1')
    Key.NumPad2 -> CalculatorKey.Digit('2')
    Key.NumPad3 -> CalculatorKey.Digit('3')
    Key.NumPad4 -> CalculatorKey.Digit('4')
    Key.NumPad5 -> CalculatorKey.Digit('5')
    Key.NumPad6 -> CalculatorKey.Digit('6')
    Key.NumPad7 -> CalculatorKey.Digit('7')
    Key.NumPad8 -> CalculatorKey.Digit('8')
    Key.NumPad9 -> CalculatorKey.Digit('9')
    Key.NumPadAdd -> CalculatorKey.OperatorKey(Operator.ADD)
    Key.NumPadSubtract -> CalculatorKey.OperatorKey(Operator.SUBTRACT)
    Key.NumPadMultiply -> CalculatorKey.OperatorKey(Operator.MULTIPLY)
    Key.NumPadDivide -> CalculatorKey.OperatorKey(Operator.DIVIDE)
    Key.NumPadDot, Key.NumPadComma -> CalculatorKey.Decimal
    else -> null
}

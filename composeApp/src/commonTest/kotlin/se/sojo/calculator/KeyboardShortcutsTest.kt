package se.sojo.calculator

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyboardShortcutsTest {
    @Test
    fun mapsDigitsAndDecimalSeparators() {
        assertEquals(CalculatorKey.Digit('7'), calculatorKeyForCharacter('7'))
        assertEquals(CalculatorKey.Decimal, calculatorKeyForCharacter('.'))
        assertEquals(CalculatorKey.Decimal, calculatorKeyForCharacter(','))
        assertNull(calculatorKeyForCharacter('z'))
    }

    @Test
    fun mapsOperatorsAndEquals() {
        assertEquals(CalculatorKey.OperatorKey(Operator.ADD), calculatorKeyForCharacter('+'))
        assertEquals(CalculatorKey.OperatorKey(Operator.SUBTRACT), calculatorKeyForCharacter('-'))
        assertEquals(CalculatorKey.OperatorKey(Operator.MULTIPLY), calculatorKeyForCharacter('*'))
        assertEquals(CalculatorKey.OperatorKey(Operator.MULTIPLY), calculatorKeyForCharacter('x'))
        assertEquals(CalculatorKey.OperatorKey(Operator.DIVIDE), calculatorKeyForCharacter('/'))
        assertEquals(CalculatorKey.OperatorKey(Operator.POWER), calculatorKeyForCharacter('^'))
        assertEquals(CalculatorKey.OperatorKey(Operator.POWER), calculatorKeyForCharacter('e'))
        assertEquals(CalculatorKey.OperatorKey(Operator.MOD), calculatorKeyForCharacter('d'))
        assertEquals(CalculatorKey.Equals, calculatorKeyForCharacter('='))
    }

    @Test
    fun mapsFunctions() {
        assertEquals(CalculatorKey.Unary(UnaryOperation.PERCENT), calculatorKeyForCharacter('%'))
        assertEquals(CalculatorKey.Unary(UnaryOperation.SQUARE), calculatorKeyForCharacter('q'))
        assertEquals(CalculatorKey.Unary(UnaryOperation.CUBE), calculatorKeyForCharacter('c'))
        assertEquals(CalculatorKey.Unary(UnaryOperation.SQUARE_ROOT), calculatorKeyForCharacter('s'))
        assertEquals(CalculatorKey.Unary(UnaryOperation.CUBE_ROOT), calculatorKeyForCharacter('S'))
        assertEquals(CalculatorKey.Unary(UnaryOperation.RECIPROCAL), calculatorKeyForCharacter('i'))
        assertEquals(CalculatorKey.Pi, calculatorKeyForCharacter('p'))
        assertEquals(CalculatorKey.Random, calculatorKeyForCharacter('r'))
        assertEquals(CalculatorKey.ToggleSign, calculatorKeyForCharacter('n'))
    }

    @Test
    fun mapsMemoryChord() {
        assertEquals(MemoryKey.CLEAR, memoryKeyForCharacter('c'))
        assertEquals(MemoryKey.RECALL, memoryKeyForCharacter('r'))
        assertEquals(MemoryKey.STORE, memoryKeyForCharacter('s'))
        assertEquals(MemoryKey.ADD, memoryKeyForCharacter('+'))
        assertEquals(MemoryKey.SUBTRACT, memoryKeyForCharacter('-'))
        assertNull(memoryKeyForCharacter('x'))
    }

    @Test
    fun mapsSpecialKeys() {
        assertEquals(CalculatorKey.Equals, calculatorKeyForSpecialKey(Key.Enter))
        assertEquals(CalculatorKey.Equals, calculatorKeyForSpecialKey(Key.NumPadEnter))
        assertEquals(CalculatorKey.Backspace, calculatorKeyForSpecialKey(Key.Backspace))
        assertEquals(CalculatorKey.Clear, calculatorKeyForSpecialKey(Key.Delete))
        assertEquals(CalculatorKey.Clear, calculatorKeyForSpecialKey(Key.Escape))
        assertEquals(CalculatorKey.Digit('4'), calculatorKeyForSpecialKey(Key.NumPad4))
        assertEquals(
            CalculatorKey.OperatorKey(Operator.DIVIDE),
            calculatorKeyForSpecialKey(Key.NumPadDivide),
        )
        assertNull(calculatorKeyForSpecialKey(Key.Tab))
    }
}

package se.sojo.calculator

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculatorEngineTest {

    private val dotRegion = RegionalSettings(decimalSeparator = '.', groupingSeparator = '\u0000')

    private fun engine() = CalculatorEngine(dotRegion)

    private fun engine(store: HistoryStore) =
        CalculatorEngine(dotRegion, historyStore = store)

    private fun CalculatorEngine.enter(text: String): CalculatorEngine {
        text.forEach { character ->
            when (character) {
                '.' -> inputDecimalSeparator()
                '-' -> toggleSign()
                else -> inputDigit(character)
            }
        }
        return this
    }

    private fun CalculatorEngine.operator(operator: Operator): CalculatorEngine =
        apply { setOperator(operator) }

    private fun CalculatorEngine.unary(operation: UnaryOperation): CalculatorEngine =
        apply { applyUnary(operation) }

    private fun CalculatorEngine.equalsNow(): CalculatorEngine = apply { equals() }

    @Test
    fun addsDecimalsWithoutFloatingPointRoundingErrors() {
        val calculator = engine()
            .enter("0.1")
            .operator(Operator.ADD)
            .enter("0.2")
            .equalsNow()

        assertEquals("0.3", calculator.state.display)
        assertEquals("0.1 + 0.2 =", calculator.state.expression)
        assertEquals("0.3", calculator.state.history.first().result)
    }

    @Test
    fun keepsArbitraryPrecision() {
        val calculator = engine()
            .enter("9999999999999999")
            .operator(Operator.ADD)
            .enter("1")
            .equalsNow()

        assertEquals("10000000000000000", calculator.state.display)
    }

    @Test
    fun raisesToPower() {
        val calculator = engine()
            .enter("5")
            .operator(Operator.POWER)
            .enter("3")
            .equalsNow()

        assertEquals("125", calculator.state.display)
        assertEquals("5 ^ 3 =", calculator.state.history.first().expression)
    }

    @Test
    fun squaresAndCubes() {
        val square = engine().enter("9").unary(UnaryOperation.SQUARE)
        assertEquals("81", square.state.display)
        assertEquals("9²", square.state.expression)

        val cube = engine().enter("2").unary(UnaryOperation.CUBE)
        assertEquals("8", cube.state.display)
        assertEquals("2³", cube.state.expression)
    }

    @Test
    fun takesRoots() {
        val squareRoot = engine().enter("9").unary(UnaryOperation.SQUARE_ROOT)
        assertEquals("3", squareRoot.state.display)

        val cubeRoot = engine().enter("27").unary(UnaryOperation.CUBE_ROOT)
        assertEquals("3", cubeRoot.state.display)
    }

    @Test
    fun takesReciprocal() {
        val calculator = engine().enter("4").unary(UnaryOperation.RECIPROCAL)
        assertEquals("0.25", calculator.state.display)
        assertEquals("1/(4)", calculator.state.expression)
    }

    @Test
    fun calculatesModulo() {
        val calculator = engine()
            .enter("56")
            .operator(Operator.MOD)
            .enter("9")
            .equalsNow()

        assertEquals("2", calculator.state.display)
        assertEquals("56 mod 9 =", calculator.state.history.first().expression)
    }

    @Test
    fun percentEvaluatesImmediatelyInContext() {
        val addition = engine()
            .enter("200")
            .operator(Operator.ADD)
            .enter("10")
            .unary(UnaryOperation.PERCENT)

        assertEquals("220", addition.state.display)
        assertEquals("200 + 10% =", addition.state.expression)
        assertEquals(1, addition.state.history.size)

        val subtraction = engine()
            .enter("200")
            .operator(Operator.SUBTRACT)
            .enter("10")
            .unary(UnaryOperation.PERCENT)

        assertEquals("180", subtraction.state.display)
        assertEquals("200 − 10% =", subtraction.state.expression)
        assertEquals("180", subtraction.state.history.first().result)
    }

    @Test
    fun longDivisionIsRoundedForTheDisplay() {
        val calculator = engine()
            .enter("1")
            .operator(Operator.DIVIDE)
            .enter("3")
            .equalsNow()

        assertEquals("0.3333333333333333", calculator.state.display)
        assertEquals("0.3333333333333333", calculator.state.history.first().result)
    }

    @Test
    fun chainedExpressionIsOneHistoryEntryAfterEquals() {
        val calculator = engine()
            .enter("5")
            .operator(Operator.ADD)
            .enter("6")
            .operator(Operator.ADD)
            .enter("9")
            .operator(Operator.SUBTRACT)

        assertTrue(calculator.state.history.isEmpty())
        assertEquals("20", calculator.state.display)

        calculator.enter("3").equalsNow()

        assertEquals("17", calculator.state.display)
        assertEquals(1, calculator.state.history.size)
        assertEquals("5 + 6 + 9 − 3 =", calculator.state.history.first().expression)
        assertEquals("17", calculator.state.history.first().result)
    }

    @Test
    fun unaryOperationCreatesHistoryEntry() {
        val calculator = engine().enter("25").unary(UnaryOperation.SQUARE_ROOT)

        assertEquals("5", calculator.state.display)
        assertEquals("√(25)", calculator.state.expression)
        assertEquals("√(25) =", calculator.state.history.first().expression)
        assertEquals("5", calculator.state.history.first().result)

        calculator.equalsNow()
        assertEquals(1, calculator.state.history.size)
    }

    @Test
    fun unaryInsideBinaryExpressionCreatesBothHistoryEntries() {
        val calculator = engine()
            .enter("5")
            .operator(Operator.ADD)
            .enter("25")
            .unary(UnaryOperation.SQUARE_ROOT)
            .equalsNow()

        assertEquals(2, calculator.state.history.size)
        assertEquals("5 + √(25) =", calculator.state.history[0].expression)
        assertEquals("10", calculator.state.history[0].result)
        assertEquals("√(25) =", calculator.state.history[1].expression)
        assertEquals("5", calculator.state.history[1].result)
    }

    @Test
    fun constantsCreateHistoryEntries() {
        val pi = engine().apply { inputPi() }
        assertEquals("π =", pi.state.history.first().expression)
        assertEquals("3.141592653589793", pi.state.history.first().result)
        assertEquals("π", pi.state.expression)

        val random = engine().apply { inputRandom() }
        assertEquals("rnd =", random.state.history.first().expression)
        assertTrue(random.state.history.first().result.toDouble() in 0.0..0.999999)
    }

    @Test
    fun historyPersistsAcrossEngineInstances() {
        val store = FakeHistoryStore()
        engine(store)
            .enter("5")
            .operator(Operator.ADD)
            .enter("6")
            .equalsNow()

        val restored = engine(store)
        assertEquals(1, restored.state.history.size)
        assertEquals("5 + 6 =", restored.state.history.first().expression)
        assertEquals("11", restored.state.history.first().result)
    }

    @Test
    fun historyClearIsPersisted() {
        val store = FakeHistoryStore()
        val calculator = engine(store)
            .enter("5")
            .operator(Operator.ADD)
            .enter("6")
            .equalsNow()

        calculator.clearHistory()
        assertTrue(engine(store).state.history.isEmpty())
    }

    @Test
    fun historyEntryCanBeRecalledAndContinued() {
        val calculator = engine()
            .enter("5")
            .operator(Operator.ADD)
            .enter("6")
            .equalsNow()

        val entry = calculator.state.history.first()
        assertTrue(calculator.loadHistoryEntry(entry))
        assertEquals("11", calculator.state.display)
        assertEquals("5 + 6 =", calculator.state.expression)

        calculator.operator(Operator.MULTIPLY).enter("3").equalsNow()
        assertEquals("33", calculator.state.display)
        assertEquals(2, calculator.state.history.size)
        assertEquals("11 × 3 =", calculator.state.history.first().expression)
    }

    @Test
    fun historyEntryCanBeRecalledFromLocalizedDisplayValue() {
        val regional = RegionalSettings(
            decimalSeparator = ',',
            groupingSeparator = '\u00A0',
        )
        val calculator = CalculatorEngine(regional)
        val entry = HistoryEntry(
            id = 1,
            expression = "1 000 + 234,5 =",
            result = "1\u00A0234,5",
        )

        assertTrue(calculator.loadHistoryEntry(entry))
        assertEquals("1\u00A0234,5", calculator.state.display)
        assertEquals("1 000 + 234,5 =", calculator.state.expression)
    }

    @Test
    fun historyEncodingRoundTrips() {
        val entries = listOf(
            HistoryEntry(1, "√(25) =", "5", "5"),
            HistoryEntry(2, "5 + 6 =", "11", "11"),
        )

        assertEquals(entries, decodeHistory(encodeHistory(entries)))
    }

    @Test
    fun legacyHistoryWithoutRawResultStillLoads() {
        val encoded = "1\u001F5 + 6 =\u001F11"
        val entry = decodeHistory(encoded).single()

        assertEquals("5 + 6 =", entry.expression)
        assertEquals("11", entry.result)
        assertEquals(null, entry.rawResult)
    }

    @Test
    fun storesRecallsAddsAndSubtractsMemory() {
        val calculator = engine()
            .enter("42")
            .apply { memoryStore() }

        assertTrue(calculator.state.memoryActive)

        calculator.clearEntryOrAll()
        calculator.memoryRecall()
        assertEquals("42", calculator.state.display)

        calculator.enter("8").apply { memoryAdd() }
        calculator.memoryRecall()
        assertEquals("50", calculator.state.display)

        calculator.enter("3").apply { memorySubtract() }
        calculator.memoryRecall()
        assertEquals("47", calculator.state.display)

        calculator.memoryClear()
        assertFalse(calculator.state.memoryActive)
    }

    @Test
    fun usesSystemStyleSeparatorsForDisplay() {
        val regional = RegionalSettings(
            decimalSeparator = ',',
            groupingSeparator = '\u00A0',
        )
        val calculator = CalculatorEngine(regional)
            .enter("1234.5")

        assertEquals("1\u00A0234,5", calculator.state.display)

        calculator.operator(Operator.ADD).enter("1").equalsNow()
        assertEquals("1\u00A0235,5", calculator.state.display)
        assertEquals("1\u00A0234,5 + 1 =", calculator.state.expression)
    }

    @Test
    fun chainedOperationsUseTheIntermediateResult() {
        val calculator = engine()
            .enter("2")
            .operator(Operator.ADD)
            .enter("3")
            .operator(Operator.MULTIPLY)
            .enter("4")
            .equalsNow()

        assertEquals("20", calculator.state.display)
    }

    @Test
    fun repeatedEqualsRepeatsTheLastOperation() {
        val calculator = engine()
            .enter("5")
            .operator(Operator.ADD)
            .enter("3")
            .equalsNow()

        assertEquals("8", calculator.state.display)

        calculator.equalsNow()
        assertEquals("11", calculator.state.display)
        assertEquals(2, calculator.state.history.size)
    }

    @Test
    fun clearEntryThenClearAll() {
        val calculator = engine()
            .enter("12")
            .operator(Operator.ADD)
            .enter("7")

        calculator.clearEntryOrAll()
        assertEquals("0", calculator.state.display)
        assertEquals("12 +", calculator.state.expression)

        calculator.clearEntryOrAll()
        assertEquals("0", calculator.state.display)
        assertEquals("", calculator.state.expression)
    }

    @Test
    fun divisionByZeroShowsAnErrorAndKeepsHistory() {
        val calculator = engine()
            .enter("7")
            .operator(Operator.DIVIDE)
            .enter("0")
            .equalsNow()

        assertTrue(calculator.state.isError)
        assertEquals("Error", calculator.state.display)
        assertEquals("Cannot divide by zero", calculator.state.expression)

        calculator.enter("5")
        assertEquals("5", calculator.state.display)
        assertFalse(calculator.state.isError)
    }

    @Test
    fun historyCanBeDeletedAndCleared() {
        val calculator = engine()
            .enter("1")
            .operator(Operator.ADD)
            .enter("1")
            .equalsNow()
            .enter("2")
            .operator(Operator.MULTIPLY)
            .enter("3")
            .equalsNow()

        assertEquals(2, calculator.state.history.size)
        val id = calculator.state.history.first().id
        calculator.deleteHistory(id)
        assertEquals(1, calculator.state.history.size)

        calculator.clearHistory()
        assertTrue(calculator.state.history.isEmpty())
    }

    @Test
    fun piIsRoundedForTheDisplay() {
        val calculator = engine().apply { inputPi() }

        assertEquals("3.141592653589793", calculator.state.display)
        assertEquals("π", calculator.state.expression)
    }

    @Test
    fun derivesSeparatorsFromLocalizedSample() {
        val swedish = regionalSettingsFromSample("1\u00A0234,5")
        assertEquals(',', swedish.decimalSeparator)
        assertEquals('\u00A0', swedish.groupingSeparator)
        assertEquals(3, swedish.groupingSize)

        val plain = regionalSettingsFromSample("1234.5")
        assertEquals('.', plain.decimalSeparator)
        assertEquals('\u0000', plain.groupingSeparator)
        assertFalse(plain.usesGrouping)
    }

    @Test
    fun randomValueIsBetweenZeroAndOne() {
        repeat(20) {
            val calculator = engine().apply { inputRandom() }
            val value = calculator.state.display.toDouble()
            assertTrue(value >= 0.0)
            assertTrue(value < 1.0)
        }
    }
}

private class FakeHistoryStore(
    var savedEntries: List<HistoryEntry> = emptyList(),
) : HistoryStore {
    override fun load(): List<HistoryEntry> = savedEntries

    override fun save(entries: List<HistoryEntry>) {
        savedEntries = entries
    }
}

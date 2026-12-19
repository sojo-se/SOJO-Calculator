package se.sojo.calculator

import io.github.sojose.bigdecimal.BigDecimal
import io.github.sojose.bigdecimal.MathContext
import io.github.sojose.bigdecimal.RoundingMode
import kotlin.random.Random

/** The binary operations available on the keypad. */
enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷"),
    POWER("^"),
    MOD("mod"),
}

/** The unary scientific functions available on the keypad. */
enum class UnaryOperation {
    RECIPROCAL,
    SQUARE,
    CUBE,
    SQUARE_ROOT,
    CUBE_ROOT,
    PERCENT,
}

/** One completed calculation shown in the history list. */
data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    /** Canonical dot-decimal value used when recalling the entry. */
    val rawResult: String? = null,
)

/** Immutable snapshot of everything the UI needs to render. */
data class CalculatorState(
    val display: String = "0",
    val expression: String = "",
    val isError: Boolean = false,
    val memoryActive: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
)

/**
 * Immediate-execution calculator model.
 *
 * Binary operators are evaluated as they are entered, but the original
 * expression is kept in [chainParts] so a completed chain can be written to
 * history as one line when `=` is pressed. Unary operations and constants are
 * written immediately. Arithmetic is delegated to the multiplatform
 * `kmp-bigdecimal` library, so Android, iOS, JVM, JavaScript and WebAssembly
 * produce identical results.
 *
 * Values keep full DECIMAL128 precision internally. [publish] rounds only the
 * displayed value, and [addHistory] stores the same rounded representation.
 *
 * [historyStore] is optional: tests can use the in-memory default, while the
 * app passes a platform-backed store.
 */
class CalculatorEngine(
    private val region: RegionalSettings = RegionalSettings(),
    private val mathContext: MathContext = MathContext.DECIMAL128,
    private val historyStore: HistoryStore? = null,
) {
    private val loadedHistory = runCatching {
        historyStore?.load().orEmpty()
    }.getOrDefault(emptyList()).take(MAX_HISTORY)

    var state: CalculatorState = CalculatorState(history = loadedHistory)
        private set

    /** Canonical dot-decimal representation of the current entry. */
    private var entry: String = "0"
    private var replaceOnNextDigit: Boolean = true
    private var hasOperand: Boolean = true
    private var accumulator: BigDecimal? = null
    private var pendingOperator: Operator? = null
    private var lastOperator: Operator? = null
    private var lastOperand: BigDecimal? = null
    private var memory: BigDecimal? = null

    /** Display label such as `√(25)` or `π` for the current right operand. */
    private var operandExpression: String? = null

    private var unaryExpression: String? = null
    private var expressionText: String = ""
    private var error: String? = null

    /** When true, [publish] rounds [entry] to [DISPLAY_CONTEXT] for display. */
    private var roundDisplay: Boolean = false

    /** Newest first. Every mutation is written through [historyStore]. */
    private val history = loadedHistory.toMutableList()

    /**
     * Tokens for the current binary expression, e.g.
     * `["5", "+", "6", "+", "9", "-"]`. It is used only for history so the
     * on-screen display can keep showing the immediate intermediate result.
     */
    private val chainParts = mutableListOf<String>()
    private var nextHistoryId: Long = (loadedHistory.maxOfOrNull { it.id } ?: 0L) + 1L

    fun inputDigit(digit: Char) {
        require(digit in '0'..'9') { "Only digits 0-9 are supported" }
        if (error != null) resetAll()

        if (replaceOnNextDigit) {
            if (pendingOperator == null) {
                accumulator = null
                lastOperator = null
                lastOperand = null
                chainParts.clear()
            }
            entry = digit.toString()
            replaceOnNextDigit = false
            hasOperand = true
            operandExpression = null
            unaryExpression = null
        } else {
            if (digitCount(entry) >= MAX_INPUT_DIGITS) return
            entry = when (entry) {
                "0" -> digit.toString()
                "-0" -> "-$digit"
                else -> entry + digit
            }
        }

        roundDisplay = false
        updateTypingExpression()
        publish()
    }

    fun inputDecimalSeparator() {
        if (error != null) resetAll()

        if (replaceOnNextDigit) {
            if (pendingOperator == null) {
                accumulator = null
                lastOperator = null
                lastOperand = null
                chainParts.clear()
            }
            entry = "0."
            replaceOnNextDigit = false
            hasOperand = true
            operandExpression = null
            unaryExpression = null
        } else if ('.' !in entry) {
            if (digitCount(entry) >= MAX_INPUT_DIGITS) return
            entry += "."
            operandExpression = null
            unaryExpression = null
        }

        roundDisplay = false
        updateTypingExpression()
        publish()
    }

    fun toggleSign() {
        if (error != null) resetAll()

        if (!hasOperand) {
            entry = "0"
        }

        entry = if (entry.startsWith("-")) {
            entry.removePrefix("-")
        } else {
            "-$entry"
        }
        replaceOnNextDigit = false
        hasOperand = true
        operandExpression = null
        unaryExpression = null
        if (pendingOperator == null) {
            lastOperator = null
            lastOperand = null
        }

        updateTypingExpression()
        publish()
    }

    /**
     * Starts or advances a binary chain. Intermediate arithmetic is computed
     * immediately, but nothing is written to history until `=` or `%` closes
     * the expression.
     */
    fun setOperator(operator: Operator) {
        if (error != null) return

        val current = parseEntry()
        val activeOperator = pendingOperator
        val currentText = if (hasOperand) historyOperandText() else null

        if (activeOperator != null) {
            if (hasOperand) {
                chainParts += currentText ?: format(current)
                chainParts += operator.symbol

                val result = compute(accumulator ?: BigDecimal.ZERO, activeOperator, current)
                    ?: return publish()
                accumulator = result
                entry = canonical(result)
                roundDisplay = true
            } else {
                if (chainParts.isNotEmpty()) {
                    chainParts[chainParts.lastIndex] = operator.symbol
                } else {
                    chainParts += format(accumulator ?: BigDecimal.ZERO)
                    chainParts += operator.symbol
                }
            }
        } else {
            chainParts.clear()
            chainParts += currentText ?: format(current)
            chainParts += operator.symbol
            accumulator = current
        }

        pendingOperator = operator
        replaceOnNextDigit = true
        hasOperand = false
        lastOperator = null
        lastOperand = null
        operandExpression = null
        unaryExpression = null
        expressionText = "${format(accumulator ?: BigDecimal.ZERO)} ${operator.symbol}"
        publish()
    }

    /**
     * Completes the pending operation. The full binary chain is persisted as a
     * single history entry, then the result becomes the current operand for a
     * possible new calculation.
     */
    fun equals() {
        if (error != null) return
        roundDisplay = true

        val operator = pendingOperator
        if (operator != null) {
            val left = accumulator ?: BigDecimal.ZERO
            val right = if (hasOperand) parseEntry() else left
            val rightText = if (hasOperand) {
                historyOperandText()
            } else {
                format(left)
            }

            val result = compute(left, operator, right) ?: return publish()
            val expression = if (chainParts.isNotEmpty()) {
                "${chainParts.joinToString(" ")} $rightText ="
            } else {
                "${format(left)} ${operator.symbol} $rightText ="
            }
            addHistory(expression, result)

            entry = canonical(result)
            expressionText = expression
            accumulator = null
            pendingOperator = null
            lastOperator = operator
            lastOperand = right
            replaceOnNextDigit = true
            hasOperand = true
            operandExpression = null
            unaryExpression = null
            chainParts.clear()
            publish()
            return
        }

        val previousOperator = lastOperator
        val previousOperand = lastOperand
        if (previousOperator != null && previousOperand != null) {
            val left = parseEntry()
            val result = compute(left, previousOperator, previousOperand) ?: return publish()
            val expression = "${format(left)} ${previousOperator.symbol} ${format(previousOperand)} ="
            addHistory(expression, result)

            entry = canonical(result)
            expressionText = expression
            replaceOnNextDigit = true
            hasOperand = true
            operandExpression = null
            unaryExpression = null
            chainParts.clear()
            publish()
            return
        }

        val unary = unaryExpression
        if (unary != null) {
            val result = parseEntry()
            val expression = "$unary ="
            addHistory(expression, result)

            expressionText = expression
            replaceOnNextDigit = true
            hasOperand = true
            unaryExpression = null
            operandExpression = null
            chainParts.clear()
            publish()
            return
        }

        expressionText = "${format(parseEntry())} ="
        replaceOnNextDigit = true
        hasOperand = true
        chainParts.clear()
        publish()
    }

    /**
     * Applies a unary operation. Unary results are persisted immediately,
     * independently of a pending binary operator.
     */
    fun applyUnary(operation: UnaryOperation) {
        if (error != null) return

        if (operation == UnaryOperation.PERCENT && pendingOperator != null && hasOperand) {
            evaluatePercent()
            return
        }

        val operand = parseEntry()
        val operandText = format(operand)
        val result = try {
            when (operation) {
                UnaryOperation.RECIPROCAL -> {
                    if (operand.isZero()) throw ArithmeticException("Cannot divide by zero")
                    BigDecimal.ONE.divide(operand, mathContext)
                }

                UnaryOperation.SQUARE -> operand.square()
                UnaryOperation.CUBE -> operand.cube()
                UnaryOperation.SQUARE_ROOT -> {
                    if (operand.signum < 0) {
                        throw ArithmeticException("Cannot take the square root of a negative value")
                    }
                    operand.sqrt(mathContext)
                }

                UnaryOperation.CUBE_ROOT -> operand.cbrt(mathContext)
                UnaryOperation.PERCENT -> percentValue(operand)
            }
        } catch (exception: ArithmeticException) {
            fail(exception.message ?: "Calculation error")
            publish()
            return
        } catch (exception: IllegalArgumentException) {
            fail(exception.message ?: "Calculation error")
            publish()
            return
        }

        val unaryText = when (operation) {
            UnaryOperation.RECIPROCAL -> "1/($operandText)"
            UnaryOperation.SQUARE -> "$operandText²"
            UnaryOperation.CUBE -> "$operandText³"
            UnaryOperation.SQUARE_ROOT -> "√($operandText)"
            // Built from "³" and "√" rather than U+221B "∛": the font used by
            // the web build has no glyph for U+221B and would show a box.
            UnaryOperation.CUBE_ROOT -> "³√($operandText)"
            UnaryOperation.PERCENT -> "$operandText%"
        }

        entry = canonical(result)
        replaceOnNextDigit = true
        hasOperand = true
        lastOperator = null
        lastOperand = null

        addHistory(expression = "$unaryText =", result = result)

        val activeOperator = pendingOperator
        if (activeOperator != null) {
            operandExpression = unaryText
            unaryExpression = null
            expressionText = "${format(accumulator ?: BigDecimal.ZERO)} ${activeOperator.symbol} $unaryText"
        } else {
            operandExpression = null
            unaryExpression = null
            expressionText = unaryText
        }

        roundDisplay = true
        publish()
    }

    fun inputPi() {
        inputConstant(BigDecimal.PI, "π")
    }

    fun inputRandom() {
        val value = BigDecimal.valueOf(Random.nextLong(0, 1_000_000), 6)
        inputConstant(value, "rnd")
    }

    fun backspace() {
        if (error != null) {
            resetAll()
            publish()
            return
        }
        if (!hasOperand) return

        if (replaceOnNextDigit) {
            entry = "0"
            replaceOnNextDigit = true
            hasOperand = true
        } else {
            entry = entry.dropLast(1)
            if (entry.isEmpty() || entry == "-") entry = "0"
        }

        operandExpression = null
        unaryExpression = null
        roundDisplay = false
        if (pendingOperator == null) {
            lastOperator = null
            lastOperand = null
        }
        updateTypingExpression()
        publish()
    }

    /** `CE/C`: clears the current entry first, then the whole calculation. */
    fun clearEntryOrAll() {
        if (error != null) {
            resetAll()
            publish()
            return
        }

        val operator = pendingOperator
        val entryAlreadyCleared = entry == "0" && replaceOnNextDigit
        if (operator != null && !entryAlreadyCleared) {
            entry = "0"
            replaceOnNextDigit = true
            hasOperand = true
            operandExpression = null
            unaryExpression = null
            roundDisplay = false
            expressionText = "${format(accumulator ?: BigDecimal.ZERO)} ${operator.symbol}"
        } else {
            resetAll()
        }
        publish()
    }

    fun memoryClear() {
        memory = null
        publish()
    }

    fun memoryRecall() {
        if (error != null) resetAll()
        val value = memory ?: return

        entry = canonical(value)
        replaceOnNextDigit = true
        hasOperand = true
        operandExpression = null
        unaryExpression = null
        roundDisplay = true
        if (pendingOperator == null) {
            lastOperator = null
            lastOperand = null
        }
        updateTypingExpression()
        publish()
    }

    fun memoryStore() {
        if (error != null) return
        memory = parseEntry()
        publish()
    }

    fun memoryAdd() {
        if (error != null) return
        memory = (memory ?: BigDecimal.ZERO).add(parseEntry())
        publish()
    }

    fun memorySubtract() {
        if (error != null) return
        memory = (memory ?: BigDecimal.ZERO).subtract(parseEntry())
        publish()
    }

    fun deleteHistory(id: Long) {
        history.removeAll { it.id == id }
        persistHistory()
        publish()
    }

    fun clearHistory() {
        history.clear()
        persistHistory()
        publish()
    }

    /**
     * Loads the result of a history entry into the display so the user can
     * continue calculating from it. The entry remains in history.
     *
     * @return false when the stored result cannot be parsed.
     */
    fun loadHistoryEntry(historyEntry: HistoryEntry): Boolean {
        val value = historyEntryValue(historyEntry) ?: return false

        if (error != null) resetAll()

        entry = canonical(value)
        replaceOnNextDigit = true
        hasOperand = true
        accumulator = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        operandExpression = null
        unaryExpression = null
        expressionText = historyEntry.expression
        roundDisplay = true
        error = null
        chainParts.clear()
        publish()
        return true
    }

    /** Inserts `π` or `rnd` and records the value immediately. */
    private fun inputConstant(value: BigDecimal, label: String) {
        if (error != null) resetAll()

        entry = canonical(value)
        replaceOnNextDigit = true
        hasOperand = true
        lastOperator = null
        lastOperand = null

        addHistory(expression = "$label =", result = value)

        val operator = pendingOperator
        if (operator != null) {
            operandExpression = label
            unaryExpression = null
            expressionText = "${format(accumulator ?: BigDecimal.ZERO)} ${operator.symbol} $label"
        } else {
            operandExpression = null
            unaryExpression = null
            expressionText = label
        }
        roundDisplay = true
        publish()
    }

    /**
     * Percent is context-aware: for `+`/`-` the percentage is calculated from
     * the accumulated value; for other operators the operand is divided by
     * 100. The completed expression is persisted immediately.
     */
    private fun evaluatePercent() {
        val operator = pendingOperator ?: return
        val left = accumulator ?: BigDecimal.ZERO
        val operand = parseEntry()
        val percentOperand = percentValue(operand)
        val result = compute(left, operator, percentOperand) ?: return publish()
        val percentText = "${format(operand)}%"
        val expression = if (chainParts.isNotEmpty()) {
            "${chainParts.joinToString(" ")} $percentText ="
        } else {
            "${format(left)} ${operator.symbol} $percentText ="
        }
        addHistory(expression, result)

        entry = canonical(result)
        expressionText = expression
        accumulator = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        replaceOnNextDigit = true
        hasOperand = true
        operandExpression = null
        unaryExpression = null
        roundDisplay = true
        chainParts.clear()
        publish()
    }

    private fun percentValue(operand: BigDecimal): BigDecimal {
        val activeOperator = pendingOperator
        val base = accumulator
        return if (
            base != null &&
            (activeOperator == Operator.ADD || activeOperator == Operator.SUBTRACT)
        ) {
            base.multiply(operand).divide(BigDecimal.HUNDRED, mathContext)
        } else {
            operand.divide(BigDecimal.HUNDRED, mathContext)
        }
    }

    private fun compute(
        left: BigDecimal,
        operator: Operator,
        right: BigDecimal,
    ): BigDecimal? = try {
        when (operator) {
            Operator.ADD -> left.add(right)
            Operator.SUBTRACT -> left.subtract(right)
            Operator.MULTIPLY -> left.multiply(right)
            Operator.DIVIDE -> {
                if (right.isZero()) throw ArithmeticException("Cannot divide by zero")
                left.divide(right, mathContext)
            }

            Operator.POWER -> {
                val integerExponent = if (right.isInteger()) {
                    right.toBigInteger().toString().toIntOrNull()
                } else {
                    null
                }
                if (integerExponent != null) {
                    left.pow(integerExponent, mathContext)
                } else {
                    left.pow(right, mathContext)
                }
            }

            Operator.MOD -> {
                if (right.isZero()) throw ArithmeticException("Cannot divide by zero")
                left.remainder(right)
            }
        }
    } catch (exception: ArithmeticException) {
        fail(exception.message ?: "Calculation error")
        null
    } catch (exception: IllegalArgumentException) {
        fail(exception.message ?: "Calculation error")
        null
    }

    private fun fail(message: String) {
        error = message
        expressionText = message
        entry = "0"
        accumulator = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        operandExpression = null
        unaryExpression = null
        replaceOnNextDigit = true
        hasOperand = true
        roundDisplay = false
        chainParts.clear()
    }

    private fun resetAll() {
        entry = "0"
        replaceOnNextDigit = true
        hasOperand = true
        accumulator = null
        pendingOperator = null
        lastOperator = null
        lastOperand = null
        operandExpression = null
        unaryExpression = null
        expressionText = ""
        error = null
        roundDisplay = false
        chainParts.clear()
    }

    private fun updateTypingExpression() {
        val operator = pendingOperator
        val acc = accumulator
        expressionText = when {
            operator != null && acc != null -> {
                val right = operandExpression
                    ?: if (hasOperand) formatEntry(entry) else ""
                if (right.isEmpty()) {
                    "${format(acc)} ${operator.symbol}"
                } else {
                    "${format(acc)} ${operator.symbol} $right"
                }
            }

            unaryExpression != null -> unaryExpression!!
            else -> ""
        }
    }

    /**
     * Adds a history entry in display order and persists it immediately.
     * The rounded value is stored both for display and for locale-safe recall.
     */
    private fun addHistory(expression: String, result: BigDecimal) {
        val rounded = result.round(DISPLAY_CONTEXT)
        history.add(
            0,
            HistoryEntry(
                id = nextHistoryId++,
                expression = expression,
                result = formatPlain(canonical(rounded), region),
                rawResult = canonical(rounded),
            ),
        )
        if (history.size > MAX_HISTORY) {
            history.removeAt(history.lastIndex)
        }
        persistHistory()
    }

    /** Persistence is best-effort and must never break a calculation. */
    private fun persistHistory() {
        runCatching { historyStore?.save(history.toList()) }
    }

    /** Label used for the current operand when building a history expression. */
    private fun historyOperandText(): String =
        operandExpression ?: format(parseEntry())

    /**
     * Prefers the canonical [HistoryEntry.rawResult] so recall is independent
     * of the locale that formatted the visible result. Older persisted entries
     * have no raw value; those are parsed from the localized display string.
     */
    private fun historyEntryValue(entry: HistoryEntry): BigDecimal? {
        entry.rawResult?.let { raw ->
            return runCatching { BigDecimal.parse(raw) }.getOrNull()
        }

        var text = entry.result
        if (region.usesGrouping) {
            text = text.replace(region.groupingSeparator.toString(), "")
        }
        text = text.replace(region.decimalSeparator, '.')
        text = text.replace("\u00A0", "").replace(" ", "")
        return runCatching { BigDecimal.parse(text) }.getOrNull()
    }

    private fun parseEntry(): BigDecimal {
        var text = entry
        if (text.endsWith(".")) text = text.dropLast(1)
        if (text.isEmpty() || text == "-" || text == "-.") text = "0"
        if (text == "-0") text = "0"
        return BigDecimal.parse(text)
    }

    private fun format(value: BigDecimal): String =
        formatPlain(canonical(value.round(DISPLAY_CONTEXT)), region)

    private fun formatEntry(text: String): String = formatPlain(text, region)

    private fun canonical(value: BigDecimal): String {
        if (value.isZero()) return "0"

        val stripped = value.stripTrailingZeros()
        return if (stripped.scale < 0) {
            stripped.setScale(0).toPlainString()
        } else {
            stripped.toPlainString()
        }
    }

    private fun digitCount(text: String): Int = text.count { it in '0'..'9' }

    private fun publish() {
        state = CalculatorState(
            display = when {
                error != null -> "Error"
                roundDisplay -> format(parseEntry())
                else -> formatEntry(entry)
            },
            expression = expressionText,
            isError = error != null,
            memoryActive = memory != null,
            history = history.toList(),
        )
    }

    private companion object {
        const val MAX_INPUT_DIGITS = 34
        const val MAX_HISTORY = 100

        /**
         * Results stay at full internal precision. The display and history use
         * 16 significant digits so PI, roots and long divisions remain easy to
         * read on a phone.
         */
        val DISPLAY_CONTEXT = MathContext(16, RoundingMode.HALF_EVEN)
    }
}

/** Formats a canonical number (dot decimal separator) for the current locale. */
internal fun formatPlain(text: String, region: RegionalSettings): String {
    if (text.isEmpty()) return "0"

    val negative = text.startsWith('-')
    val unsigned = if (negative) text.substring(1) else text
    val decimalIndex = unsigned.indexOf('.')
    val integerPart = if (decimalIndex >= 0) {
        unsigned.substring(0, decimalIndex)
    } else {
        unsigned
    }
    val fractionPart = if (decimalIndex >= 0) {
        unsigned.substring(decimalIndex + 1)
    } else {
        null
    }

    return buildString {
        if (negative) append('-')
        append(groupDigits(integerPart.ifEmpty { "0" }, region))
        if (fractionPart != null) {
            append(region.decimalSeparator)
            append(fractionPart)
        }
    }
}

private fun groupDigits(digits: String, region: RegionalSettings): String {
    if (!region.usesGrouping || digits.length <= region.groupingSize) return digits

    val builder = StringBuilder(digits.length + digits.length / region.groupingSize)
    var count = 0
    for (index in digits.lastIndex downTo 0) {
        if (count > 0 && count % region.groupingSize == 0) {
            builder.append(region.groupingSeparator)
        }
        builder.append(digits[index])
        count++
    }
    return builder.reverse().toString()
}

package se.sojo.calculator

/**
 * Locale information used by the display. The calculator stores numbers
 * internally with a dot as the decimal separator and only localizes the text
 * that is shown to the user.
 */
data class RegionalSettings(
    val decimalSeparator: Char = '.',
    val groupingSeparator: Char = ',',
    val groupingSize: Int = 3,
) {
    internal val usesGrouping: Boolean
        get() = groupingSeparator != '\u0000' && groupingSize > 0
}

/** Reads the decimal and grouping separators from the host platform. */
expect fun systemRegionalSettings(): RegionalSettings

/**
 * Derives separators from a localized sample such as `1 234,5`. Used by the
 * JavaScript and WasmJS implementations, which can access `Intl.NumberFormat`.
 */
internal fun regionalSettingsFromSample(sample: String): RegionalSettings {
    val decimalIndex = sample.indexOfLast { !it.isDigit() }
    if (decimalIndex <= 0) return RegionalSettings()

    val decimal = sample[decimalIndex]
    val integerPart = sample.substring(0, decimalIndex)
    val grouping = integerPart.firstOrNull { !it.isDigit() } ?: '\u0000'
    val lastGroupIndex = integerPart.indexOfLast { !it.isDigit() }
    val groupingSize = if (lastGroupIndex >= 0) {
        integerPart.substring(lastGroupIndex + 1).count(Char::isDigit)
    } else {
        3
    }

    return RegionalSettings(
        decimalSeparator = decimal,
        groupingSeparator = grouping,
        groupingSize = groupingSize.coerceAtLeast(1),
    )
}

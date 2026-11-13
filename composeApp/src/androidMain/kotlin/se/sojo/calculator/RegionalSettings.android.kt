package se.sojo.calculator

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

actual fun systemRegionalSettings(): RegionalSettings {
    val locale = Locale.getDefault()
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val numberFormat = NumberFormat.getNumberInstance(locale) as? DecimalFormat

    return RegionalSettings(
        decimalSeparator = symbols.decimalSeparator,
        groupingSeparator = symbols.groupingSeparator,
        groupingSize = numberFormat?.groupingSize?.takeIf { it > 0 } ?: 3,
    )
}

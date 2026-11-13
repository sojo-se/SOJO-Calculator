package se.sojo.calculator

import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle

actual fun systemRegionalSettings(): RegionalSettings {
    val formatter = NSNumberFormatter().apply {
        numberStyle = NSNumberFormatterDecimalStyle
    }

    return RegionalSettings(
        decimalSeparator = formatter.decimalSeparator.firstOrNull() ?: '.',
        groupingSeparator = formatter.groupingSeparator.firstOrNull() ?: '\u00A0',
        groupingSize = formatter.groupingSize.toInt().takeIf { it > 0 } ?: 3,
    )
}

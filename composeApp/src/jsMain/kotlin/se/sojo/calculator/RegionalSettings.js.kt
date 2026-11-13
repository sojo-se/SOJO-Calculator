package se.sojo.calculator

import kotlin.js.js

actual fun systemRegionalSettings(): RegionalSettings =
    regionalSettingsFromSample(js("new Intl.NumberFormat().format(1234.5)") as String)

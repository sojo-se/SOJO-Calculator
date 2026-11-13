package se.sojo.calculator

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@OptIn(ExperimentalWasmJsInterop::class)
private fun intlNumberSample(): String =
    js("new Intl.NumberFormat().format(1234.5)")

actual fun systemRegionalSettings(): RegionalSettings =
    regionalSettingsFromSample(intlNumberSample())

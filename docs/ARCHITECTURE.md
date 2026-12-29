# SOJO Calculator – architecture

This document describes how the calculator is put together. Each diagram exists
as a PDF export for reading and as an editable draw.io file.

- Flowchart: [PDF](diagrams/flowchart.pdf) · [draw.io](diagrams/flowchart.drawio)
- Sequence diagram: [PDF](diagrams/sequence.pdf) · [draw.io](diagrams/sequence.drawio)
- UML class diagram: [PDF](diagrams/class-diagram.pdf) · [draw.io](diagrams/class-diagram.drawio)

The `.drawio` files can be edited in
[diagrams.net](https://app.diagrams.net), the draw.io desktop app or the draw.io
VS Code extension.

## Overview

SOJO Calculator is a single Compose Multiplatform UI backed by a platform-neutral
calculation engine. Arithmetic and persistence are separated so the same
calculator behaves identically on Android, iOS, JVM desktop, JavaScript and
WasmJS.

```text
┌──────────────────────────────────────────────┐
│ Compose UI                                   │
│ App.kt / CalculatorScreen.kt / Theme.kt      │
└───────────────────────┬──────────────────────┘
                        │ actions and immutable state
┌───────────────────────▼──────────────────────┐
│ CalculatorEngine                             │
│ immediate execution, unary functions,        │
│ expression chain, history and memory         │
└───────────┬───────────────────────┬──────────┘
            │                       │
┌───────────▼──────────┐  ┌─────────▼──────────┐
│ kmp-bigdecimal       │  │ HistoryStore       │
│ exact decimal math   │  │ platform storage   │
└──────────────────────┘  └─────────┬──────────┘
                                    │
                     ┌──────────────▼──────────────┐
                     │ SharedPreferences /         │
                     │ NSUserDefaults / file /     │
                     │ localStorage                │
                     └─────────────────────────────┘
```

The feedback preference is handled separately through `SettingsStore` and
`KeyFeedback`.

## Source sets

| Source set | Responsibility |
| --- | --- |
| `commonMain` | Calculator engine, UI, theme, locale formatting, history model and expect declarations |
| `commonTest` | Engine, history formatting and persistence tests |
| `androidMain` | Activity, Android locale, SharedPreferences, vibrator/tone feedback |
| `iosMain` | Compose view controller, Foundation locale and UserDefaults |
| `desktopMain` | Undecorated window, desktop preferences, Java Sound click, desktop locale |
| `jsMain` / `wasmJsMain` | Browser entry points, `Intl.NumberFormat`, `localStorage` and vibration |

## Calculation model

`CalculatorEngine` is an immediate-execution state machine:

1. Digits build the current operand.
2. An operator computes any pending operation immediately and starts the next
   part of the chain.
3. `=` closes the chain and returns the result.
4. Unary operations (`√`, `x²`, `1/x`, …) apply to the current operand.
5. `π` and `rnd` insert constants.
6. Memory operations keep a separate `Memory` value.

The original chain is kept separately in `chainParts`, so:

```text
5 + 6 + 9 − 3 =
```

is written to history as one entry:

```text
5 + 6 + 9 − 3 = 17
```

Intermediate arithmetic is still displayed while typing, but it is not written
to history. Unary operations and constants are written immediately because they
are complete actions on their own.

### Precision and display

- Internal arithmetic uses `MathContext.DECIMAL128` (34 significant digits).
- `DISPLAY_CONTEXT` rounds displayed values and history to **16 significant
  digits** so `π` and long divisions stay readable.
- The engine keeps the entry as a canonical dot-decimal string; locale
  separators are applied only by the view layer.

### Errors

Division by zero, invalid roots and invalid powers set an error state. Pressing
a digit after an error starts a fresh calculation. Persistence failures are
caught and never interrupt calculation.

## History

`HistoryEntry` contains:

- `id`
- localized `expression`
- localized `result`
- canonical `rawResult` used for locale-safe recall

Each mutation (`add`, `delete`, `clear`) is persisted immediately through
`HistoryStore`. History is capped at 100 entries and shown newest first.

Clicking a history row:

1. closes the history view,
2. parses the canonical result (or falls back to the localized result),
3. loads it into the display,
4. leaves the source entry in the history list.

The persistence format is versioned by `HISTORY_STORAGE_KEY` and accepts legacy
three-field entries without a raw result.

## Feedback

`KeyFeedback` is a small interface with one `perform()` method. Interaction
feedback is implemented through `expect`/`actual`:

| Platform | Feedback |
| --- | --- |
| Android | Direct `Vibrator`/`VibratorManager` vibration; short `ToneGenerator` fallback when there is no vibration motor |
| iOS | Light `UIImpactFeedbackGenerator` |
| Desktop | Short synthesized Java Sound click |
| JS / WasmJS | `navigator.vibrate` where supported |

`SettingsStore` persists the on/off preference. Feedback is triggered by:

- keypad and memory/function keys,
- history open/close and swipe gestures,
- selecting, deleting or clearing history entries,
- the feedback toggle itself,
- the desktop window close button.

The preference is read when the UI is created and can be changed at runtime from
the vibration icon in the display.

## UI and layout

- `CalculatorScreen.kt` contains the shared calculator and history UI.
- Portrait: display above the keypad.
- Landscape: 50/50 row with the display on the left.
- History open: vertical swipe on the display or tap the centre arrow.
- History close: vertical swipe on the history header or tap the top arrow.
- Display and expression text auto-size to stay readable on narrow phones.
- Light and dark palettes are supplied by `CalculatorTheme` and use the
  SOJO.se tokens: paper `#F6F3EE`, ink `#0C1524`, gold `#E9B44C` and the
  light accent `#F7D390`.
- Physical keyboard shortcuts are mapped in `KeyboardShortcuts.kt` and handled
  by `CalculatorApp` in `App.kt`; the web `index.html` focuses the Compose
  canvas so key input works without clicking first.

## Platform integration

### Android

- `MainActivity` uses edge-to-edge Compose.
- `RegionalSettings.android.kt` reads `DecimalFormatSymbols`.
- `HistoryStore.android.kt` and `Feedback.android.kt` use the same private
  SharedPreferences file with separate keys.
- The manifest requests `VIBRATE` for direct haptic feedback.

### iOS

- `MainViewController.kt` hosts Compose.
- `RegionalSettings.ios.kt` uses `NSNumberFormatter`.
- History and feedback are stored in `NSUserDefaults`.
- iOS signing is configured locally in `Config.local.xcconfig`; the file is
  git-ignored.

### Desktop

- `Main.kt` creates one undecorated window with an integrated title bar.
- `WindowDraggableArea` provides native-feeling window dragging.
- `DesktopDirs.jvm.kt` resolves the per-user data folder under a shared
  `SOJO.se` vendor directory: `%LOCALAPPDATA%\SOJO.se\Calculator\` on Windows,
  `~/Library/Application Support/SOJO.se/Calculator/` on macOS, and
  `~/.local/share/sojo.se/calculator/` plus `~/.config/sojo.se/calculator/` on
  Linux.
- History is stored in `history.txt` and settings in `settings.properties`
  inside that folder. Legacy `~/.sojo-calculator/` history and Java Preferences
  are read once and migrated.
- Packaged desktop icons are configured in `composeApp/build.gradle.kts`.

### Web

- `ComposeViewport` renders into `#composeApp`.
- `Intl.NumberFormat` supplies locale separators.
- `localStorage` persists history and settings.
- `navigator.vibrate` is used when available.
- The web build is an installable PWA: `manifest.webmanifest` declares the
  standalone display and 192/512/maskable icons, and `sw.js` precaches the app
  shell (plus the generated `precache-manifest.js` listing every build file) for
  offline use. Navigations use network-first with a cached `index.html`
  fallback; other same-scope assets use cache-first with a background refresh.
  The Pages workflow stamps `CACHE_VERSION` with the commit SHA on every deploy.

## Dependencies

- Compose Multiplatform `1.9.3`
- Kotlin `2.2.21`
- `kmp-bigdecimal:0.2.0` from JitPack, nested coordinate
  `com.github.sojo-se.kmp-bigdecimal:kmp-bigdecimal`

See [README](../README.md#bigdecimal-dependency) for dependency
troubleshooting.

## Tests and verification

Shared tests cover:

- exact decimal arithmetic,
- power/root/modulo/percent behavior,
- memory,
- locale separators and display rounding,
- grouped history expressions,
- unary/constant history entries,
- history persistence and legacy decoding,
- history recall.

Run:

```bash
./gradlew :composeApp:desktopTest
```

Additional target verification:

```bash
./gradlew :composeApp:assembleDebug
./gradlew :composeApp:compileKotlinJs
./gradlew :composeApp:compileKotlinWasmJs
./gradlew :composeApp:compileKotlinIosX64
```

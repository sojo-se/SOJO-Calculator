# SOJO Calculator

A Kotlin Multiplatform calculator for Android, iOS, JVM desktop, JavaScript and
WebAssembly. All arithmetic uses the pure-Kotlin
[`kmp-bigdecimal`](https://github.com/sojo-se/kmp-bigdecimal) library, so
`0.1 + 0.2` is exactly `0.3` on every target.

The desktop app is a single undecorated window with an integrated title bar and
one close button. The shared calculator surface is also used unchanged by
Android, iOS and the web targets.

## Screens and functions

- Large auto-sized display with a history arrow and memory indicator.
- History list (`Historik`) with per-entry delete and clear-all.
- Memory: `MC`, `MR`, `MS`, `M+`, `M−`.
- Scientific: `^` (power), `x³`, `∛`, `π`, `rnd`, `1/x`, `x²`, `√`, `mod`, `%`.
- Basic arithmetic with exact decimal addition, subtraction and multiplication.
- `DEL` backspace and a two-stage `CE/C` key (clear entry, then clear all).
- Distinct memory, function, number and operator key groups in both themes.
  `DEL` and `CE/C` share the red clear-key color.
- Locale-aware decimal and thousands separators, read from the host system.
- Landscape layout with the display on the left and the keypad on the right.

The percent key is context-aware and evaluates immediately:
`200 − 10%` gives `180` without pressing `=`.

Computed results keep full internal precision, while the display and history are
rounded to 16 significant digits so values such as `π` stay large and readable.
Only completed calculations are written to history; intermediate chain steps
such as `5 + 6` in `5 + 6 − 2` are not duplicated there.

## Toolchain

| Component | Version |
| --- | --- |
| Kotlin | 2.2.21 |
| Android Gradle Plugin | 8.10.1 |
| Compose Multiplatform | 1.9.3 |
| Gradle wrapper | 8.11.1 |
| Android minSdk | 24 |
| Android compile/target SDK | 35 |
| iOS deployment target | 15.0 |
| kmp-bigdecimal | 0.2.0 |

## Targets

- Android application (`se.sojo.calculator`)
- iOS Xcode app (`se.sojo.calculator`)
- JVM desktop application
- JavaScript browser app
- WasmJS browser app

## BigDecimal dependency

`composeApp/build.gradle.kts` uses the requested coordinates:

```kotlin
commonMain.dependencies {
    implementation("io.github.sojo-se:kmp-bigdecimal:0.2.0")
}
```

`settings.gradle.kts` includes `mavenLocal()` so the current `0.2.0` publication
in `~/.m2/repository` is resolved. If it is missing on another machine, publish
it from the sibling project first:

```bash
cd ../kmp-bigdecimal
./gradlew publishToMavenLocal
```

## Run

```bash
# Desktop
./gradlew :composeApp:run

# Android debug APK
./gradlew :composeApp:assembleDebug

# JavaScript in a browser
./gradlew :composeApp:jsBrowserDevelopmentRun

# WasmJS in a browser
./gradlew :composeApp:wasmJsBrowserDevelopmentRun

# Common tests on the JVM/desktop target
./gradlew :composeApp:desktopTest
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode 15.2 or newer, set your
`TEAM_ID` in `iosApp/Configuration/Config.xcconfig`, and run the `iosApp`
scheme. The Xcode build phase invokes
`:composeApp:embedAndSignAppleFrameworkForXcode` through `bash ./gradlew`, so
the wrapper does not need to be marked executable on Windows.

## Icons

Platform icons are generated from `icons/app.svg` / `icons/generate-icons.ps1`:

- Android adaptive, round and legacy launcher icons
- iOS `Assets.xcassets/AppIcon.appiconset`
- Windows `.ico`, macOS `.icns` and Linux `.png` desktop icons
- JS/WasmJS favicons and Apple touch icon

The desktop `iconFile.set(...)` lines in `composeApp/build.gradle.kts` are
intentionally commented out. The files already exist in `icons/`, so uncomment
the line for the platform you are packaging.

## Layout

```
SOJOCalculator/
├── composeApp/
│   └── src/
│       ├── commonMain/kotlin/se/sojo/calculator/
│       │   ├── App.kt
│       │   ├── CalculatorEngine.kt
│       │   ├── CalculatorScreen.kt
│       │   ├── Icons.kt
│       │   ├── RegionalSettings.kt
│       │   └── Theme.kt
│       ├── commonTest/…/CalculatorEngineTest.kt
│       ├── androidMain/
│       ├── iosMain/
│       ├── desktopMain/
│       ├── jsMain/
│       └── wasmJsMain/
├── icons/
├── iosApp/
└── gradle/libs.versions.toml
```

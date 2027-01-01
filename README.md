# SOJO Calculator

Published as **Calculator – by SOJO.se**. The launcher label is **Calculator**.

A Kotlin Multiplatform calculator for Android, iOS, JVM desktop, JavaScript and
WebAssembly. All arithmetic uses the pure-Kotlin
[`kmp-bigdecimal`](https://github.com/sojo-se/kmp-bigdecimal) library, so
`0.1 + 0.2` is exactly `0.3` on every target.

The desktop app is a single undecorated window with an integrated title bar and
one close button. The shared calculator surface is also used unchanged by
Android, iOS and the web targets.

**Try it in the browser:** <https://sojo-se.github.io/SOJO-Calculator/>

The web demo is the JavaScript build, published to GitHub Pages by the
[Web demo](.github/workflows/pages.yml) workflow. It runs in every browser,
including Safari versions without stable WasmGC support. The WasmJS target can
still be built locally with `:composeApp:wasmJsBrowserDevelopmentRun`.

The web build is also an installable **Progressive Web App** with offline
support (`manifest.webmanifest`, `sw.js` and icons in the JS/WasmJS resource
folders). In Chrome or Edge, use the install icon in the address bar or
**Install app** in the browser menu; in Safari on iPhone/iPad, use **Share →
Add to Home Screen**. The Pages workflow generates `precache-manifest.js` with
all built files and stamps the service-worker cache version with the commit
SHA, so each deployment refreshes the offline cache automatically. For a local
build, bump `CACHE_VERSION` in `sw.js` when testing updates.

## Download

Installable packages are published on the
[releases page](https://github.com/sojo-se/SOJO-Calculator/releases).

| Platform | Package |
| --- | --- |
| Android 7.0+ | `Calculator-<version>.apk` – signed release APK, label Calculator |
| Windows 10/11 | `Calculator-<version>.msi` – installer, or `Calculator-<version>-windows-x64.zip` – portable |
| macOS (Intel x86_64) | `Calculator-<version>.dmg` – needs Rosetta 2 on Apple Silicon |
| Linux x86_64 (Debian/Ubuntu) | `sojo-calculator_<version>_amd64.deb` – Debian/Ubuntu package |
| Linux x86_64 (Fedora/RHEL/openSUSE) | `sojo-calculator-<version>-1.x86_64.rpm` – RPM package |
| Linux x86_64 (portable) | `Calculator-<version>-linux-x64.tar.gz` – extract and run `Calculator/bin/Calculator` |

Android asks you to allow installs from unknown sources. The MSI is not
code-signed, so Windows SmartScreen may warn before running it. macOS packages
should be signed with a Developer ID Application certificate and notarized;
an unnotarized build triggers Gatekeeper.

Other platforms can be built from source with `:composeApp:packageDmg`,
`:composeApp:notarizeDmg`, `:composeApp:packageDeb`,
`:composeApp:packageRpm`, `:composeApp:packageMsi` or
`:composeApp:createDistributable` (portable app folder; archive it as
`.tar.gz` on Linux, `.zip` on Windows or macOS). See the
[Linux release guide](docs/LINUX_RELEASE.md) for the Ubuntu prerequisites and
the [macOS and iOS release guide](docs/SIGNING.md) for Developer ID signing,
notarization, the standalone `.app` bundle and App Store submission.

## Screenshots

| Light | Dark | History |
| :---: | :---: | :---: |
| <img src="docs/screenshots/calculator-light.png" width="240" alt="Calculator in light mode"> | <img src="docs/screenshots/calculator-dark.png" width="240" alt="Calculator in dark mode"> | <img src="docs/screenshots/history-light.png" width="240" alt="History list"> |

## Quick guide

- **Feedback:** tap the vibrating-phone icon at the top-right of the display.
  A slash means it is off. The setting is saved between launches.
- **History:** tap the centre arrow or swipe on the display to open it. Select a
  row to close history and continue from its result. The row trash icon deletes
  that entry; the header trash icon clears all history.
- **Keyboard (desktop and web):** every key and function has a physical
  keyboard shortcut, including memory and history navigation; see
  [Keyboard shortcuts](#keyboard-shortcuts).
- **Detailed guide (Swedish):** [Markdown](docs/USER_GUIDE.md) ·
  [PDF](docs/USER_GUIDE.pdf)

## Documentation

- [Architecture and platform notes](docs/ARCHITECTURE.md)
- [Linux release guide](docs/LINUX_RELEASE.md)

| Diagram | Read | Edit | Open in the browser |
| :--- | :--- | :--- | :--- |
| Flowchart | [PDF](docs/diagrams/flowchart.pdf) | [.drawio](docs/diagrams/flowchart.drawio) | [diagrams.net](https://app.diagrams.net/?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsojo-se%2FSOJO-Calculator%2Fmaster%2Fdocs%2Fdiagrams%2Fflowchart.drawio) |
| Sequence diagram | [PDF](docs/diagrams/sequence.pdf) | [.drawio](docs/diagrams/sequence.drawio) | [diagrams.net](https://app.diagrams.net/?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsojo-se%2FSOJO-Calculator%2Fmaster%2Fdocs%2Fdiagrams%2Fsequence.drawio) |
| UML class diagram | [PDF](docs/diagrams/class-diagram.pdf) | [.drawio](docs/diagrams/class-diagram.drawio) | [diagrams.net](https://app.diagrams.net/?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsojo-se%2FSOJO-Calculator%2Fmaster%2Fdocs%2Fdiagrams%2Fclass-diagram.drawio) |

The PDFs are static exports for reading. The `.drawio` files stay editable in
[diagrams.net](https://app.diagrams.net), the draw.io desktop app and the draw.io
VS Code extension; the diagrams.net links open the file directly from this
repository.

## Screens and functions

- Large auto-sized display with a history arrow and memory indicator.
- History list (`Historik`) with per-entry delete and clear-all.
- Click a history entry to close the history, load its result into the display,
  and continue calculating from there.
- Toggleable feedback for all buttons and interactions: haptics on Android/iOS,
  a short click on desktop and vibration on supported web devices. Android uses
  direct vibration and falls back to a short tone on devices without a vibrator.
- Swipe the display to open history and swipe the history header to close it.
  The history arrow also has a larger touch target.
- Memory: `MC`, `MR`, `MS`, `M+`, `M−`.
- Scientific: `^` (power), `x³`, `³√`, `π`, `rnd`, `1/x`, `x²`, `√`, `mod`, `%`.
- Basic arithmetic with exact decimal addition, subtraction and multiplication.
- `DEL` backspace and a two-stage `CE/C` key (clear entry, then clear all).
- Distinct memory, function, number and operator key groups in both themes.
  `DEL` and `CE/C` share the red clear-key color.
- Locale-aware decimal and thousands separators, read from the host system.
- Landscape layout with a 50/50 split: display on the left, keypad on the right.
- History records unary operations and `π`/`rnd` immediately. Binary chains are
  stored as one complete expression when `=` is pressed.
- History is persisted locally and restored on the next app launch.
- The desktop app and the web demo accept a physical keyboard for every key and
  history action; see [Keyboard shortcuts](#keyboard-shortcuts).

The percent key is context-aware and evaluates immediately:
`200 − 10%` gives `180` without pressing `=`.

Computed results keep full internal precision, while the display and history are
rounded to 16 significant digits so values such as `π` stay large and readable.

Examples of history entries:

```text
√(25) = 5
π = 3.141592653589793
5 + 6 + 9 − 3 = 17
```

Intermediate binary steps such as `5 + 6 = 11` are not stored separately.
Clicking an entry recalls its result without removing the entry from history.

Memory is still session-only. History and the key-feedback setting are stored in
platform-local storage: SharedPreferences on Android, `NSUserDefaults` on iOS,
`localStorage` on JS/WasmJS, and for the desktop in a shared `SOJO.se` data
folder per platform:

- Windows: `%LOCALAPPDATA%\SOJO.se\Calculator\`
- macOS: `~/Library/Application Support/SOJO.se/Calculator/`
- Linux: `~/.local/share/sojo.se/calculator/` (history) and
  `~/.config/sojo.se/calculator/` (settings)

Earlier desktop builds stored history in `~/.sojo-calculator/history.txt` and
the feedback setting in Java Preferences; both are read once and migrated.

## Keyboard shortcuts

The desktop app and the web demo support a physical keyboard for every
calculator key and history action. The web page focuses the Compose canvas
automatically; pressing any key after switching tabs or windows resumes control.

| Action | Keys |
| --- | --- |
| Digits | `0`–`9` (top row or numeric keypad) |
| Decimal separator | `.` or `,` |
| Add, subtract, multiply, divide | `+`, `-`, `*` (or `x`), `/` |
| Equals | `Enter`, numeric keypad `=` or `=` |
| Power (`^`) | `^` or `e` |
| Square (`x²`), cube (`x³`) | `q`, `c` |
| Square root (`√`), cube root (`³√`) | `s`, `Shift+S` |
| Reciprocal (`1/x`), modulo (`mod`), percent (`%`) | `i`, `d`, `%` |
| Pi (`π`), random (`rnd`) | `p`, `r` |
| Toggle sign (`+/−`) | `n` or `F9` |
| `DEL` (delete last character) | `Backspace` |
| `CE/C` (clear entry, press again to clear all) | `Escape` or `Delete` |
| Memory `MC`, `MR`, `MS`, `M+`, `M−` | `m` then `c`, `r`, `s`, `+`, `-` (within two seconds) |
| Feedback on/off | `f` |
| Open/close history | `h` |
| History: move selection | `↑` / `↓` |
| History: recall the selected entry | `Enter` |
| History: delete the selected entry | `Delete` or `Backspace` |
| History: clear all history | `Shift+Delete` |
| History: close | `Escape` or `h` |

Ctrl/Cmd/Alt combinations are left to the operating system and the browser. The
selected history row is highlighted so keyboard navigation is visible.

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

The calculator depends on the sibling
[`kmp-bigdecimal`](https://github.com/sojo-se/kmp-bigdecimal) library. That
library is **not published to Maven Central**; it is built on demand by
[JitPack](https://jitpack.io) from the Git tags in its GitHub repository.

Two things are required for a fresh clone to resolve it:

1. `settings.gradle.kts` declares the JitPack repository:

   ```kotlin
   dependencyResolutionManagement {
       repositories {
           mavenLocal()
           maven("https://jitpack.io")
           google { /* ... */ }
           mavenCentral()
       }
   }
   ```

2. `gradle/libs.versions.toml` uses the **nested** JitPack coordinate:

   ```toml
   kmp-bigdecimal = "0.2.0"
   kmp-bigdecimal = { module = "com.github.sojo-se.kmp-bigdecimal:kmp-bigdecimal", version.ref = "kmp-bigdecimal" }
   ```

   Do not use `com.github.sojo-se:kmp-bigdecimal`. That top-level JitPack
   artifact has no Gradle Module Metadata, so Gradle falls back to its POM and
   tries to put the Android, JVM, JS, Wasm and iOS artifacts on every target's
   classpath. The build then fails with `No matching variant` errors. The
   nested `com.github.sojo-se.kmp-bigdecimal:kmp-bigdecimal` artifact is the
   Kotlin Multiplatform root module and carries the metadata needed to pick the
   correct variant per target.

Then build normally:

```bash
./gradlew :composeApp:run
```

The first build may take a few minutes while JitPack compiles the library. Later
builds use the Gradle cache.

### Updating to a new library version

1. Tag and push the release in `kmp-bigdecimal`:

   ```bash
   git tag 0.3.0
   git push origin 0.3.0
   ```

2. Wait until <https://jitpack.io/#sojo-se/kmp-bigdecimal/0.3.0> reports a green
   build. JitPack builds a tag the first time it is requested.

3. Update `kmp-bigdecimal` in `gradle/libs.versions.toml` and refresh:

   ```bash
   ./gradlew --refresh-dependencies :composeApp:compileKotlinDesktop
   ```

### Troubleshooting

**`Could not find io.github.sojo-se:kmp-bigdecimal:0.2.0`** — the project is
still using the old Maven Local coordinates. Apply the two changes above. If
your Gradle cache still holds the failed lookup:

```bash
rm -rf ~/.gradle/caches/modules-2/files-2.1/com.github.sojo-se.kmp-bigdecimal
rm -rf ~/.gradle/caches/modules-2/files-2.1/io.github.sojo-se
./gradlew --refresh-dependencies :composeApp:compileKotlinDesktop
```

**`No matching variant of com.github.sojo-se.kmp-bigdecimal:...`** — you are
using the top-level `com.github.sojo-se:kmp-bigdecimal` coordinate. Switch to
the nested coordinate shown above.

**JitPack build fails or is still building** — open
<https://jitpack.io/#sojo-se/kmp-bigdecimal> and check the build log. JitPack can
only build public repositories, or private ones after you authorize JitPack in
your GitHub account. Once the build is green, re-run Gradle.

**`./gradlew: Permission denied`** — older clones of this repository stored
`gradlew` without its executable bit. Run `chmod +x gradlew`, or invoke it as
`bash ./gradlew`.

### Working on the library locally

If you need to test unpublished changes from `kmp-bigdecimal`, publish it to
Maven Local and temporarily switch the version catalog back to the local
coordinates:

```bash
cd ../kmp-bigdecimal
./gradlew publishToMavenLocal
```

```toml
kmp-bigdecimal = { module = "io.github.sojo-se:kmp-bigdecimal", version.ref = "kmp-bigdecimal" }
```

`mavenLocal()` is already listed first in `settings.gradle.kts`. Remember to
restore the JitPack coordinate before committing so other clones keep working.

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

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode 15.2 or newer. Copy
`iosApp/Configuration/Config.local.xcconfig.example` to
`iosApp/Configuration/Config.local.xcconfig`, set your Apple Development
`TEAM_ID` there, and run the `iosApp` scheme. The local file is ignored by git,
so the team ID is not committed. The Xcode build phase invokes
`:composeApp:embedAndSignAppleFrameworkForXcode` through `bash ./gradlew`, so
the wrapper does not need to be marked executable on Windows. See the
[macOS and iOS release guide](docs/SIGNING.md) for archiving and App Store
Connect submission.

## Icons

Platform icons are generated from `icons/app.svg` / `icons/generate-icons.ps1`:

- Android adaptive, round and legacy launcher icons
- iOS `Assets.xcassets/AppIcon.appiconset`
- Windows `.ico`, macOS `.icns` and Linux `.png` desktop icons
- JS/WasmJS favicons and Apple touch icon

The desktop `iconFile.set(...)` lines in `composeApp/build.gradle.kts` point to
the generated files in `icons/` and are active for packaged desktop builds.

## License

MIT License. See [LICENSE](LICENSE).

## Layout

```
SOJOCalculator/
├── composeApp/
│   └── src/
│       ├── commonMain/kotlin/se/sojo/calculator/
│       │   ├── App.kt
│       │   ├── CalculatorEngine.kt
│       │   ├── CalculatorScreen.kt
│       │   ├── Feedback.kt
│       │   ├── HistoryStore.kt
│       │   ├── Icons.kt
│       │   ├── RegionalSettings.kt
│       │   └── Theme.kt
│       ├── commonTest/…/CalculatorEngineTest.kt
│       ├── androidMain/
│       ├── iosMain/
│       ├── desktopMain/
│       ├── jsMain/
│       └── wasmJsMain/
├── docs/
│   ├── ARCHITECTURE.md
│   ├── LINUX_RELEASE.md
│   ├── USER_GUIDE.md
│   ├── diagrams/
│   └── screenshots/
├── icons/
├── iosApp/
└── gradle/libs.versions.toml
```

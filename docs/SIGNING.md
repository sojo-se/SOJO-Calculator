# macOS and iOS release guide

This guide covers the macOS packages for the SOJO.se app store and the iOS
App Store submission. Never commit certificates, private keys, passwords,
app-specific passwords or signed release artifacts to the repository.

## macOS (own store: DMG and standalone `.app`)

macOS packages must be built on a Mac with Xcode command line tools and JDK 17
or newer. The Compose desktop plugin only builds for the host architecture:
an Intel Mac produces x86_64 binaries and Apple Silicon produces arm64 binaries.
Run the build for each architecture separately if both are needed.

### 1. Prerequisites

1. Have an active Apple Developer Program membership and a **Developer ID
   Application** certificate installed in the login Keychain. Create it at
   <https://developer.apple.com/account/resources/certificates> using a
   certificate signing request from Keychain Access, then double-click the
   downloaded `.cer` file.
2. Find the signing identity:

   ```bash
   security find-identity -v -p codesigning
   # Example:
   # 1) XXXXXXXX "Developer ID Application: Your Name (TEAMID)"
   ```

3. Create an **app-specific password** for your Apple Account at
   <https://account.apple.com> and keep it out of the repository.

The Gradle build reads signing and notarization settings from environment
variables:

| Variable | Value |
| --- | --- |
| `CALCULATOR_MACOS_SIGNING_IDENTITY` | `Developer ID Application: Your Name (TEAMID)` |
| `CALCULATOR_NOTARIZATION_APPLE_ID` | Apple Account email used for notarization |
| `CALCULATOR_NOTARIZATION_PASSWORD` | App-specific password for that Apple Account |
| `CALCULATOR_NOTARIZATION_TEAM_ID` | Apple Developer Team ID |

Signing is enabled when `CALCULATOR_MACOS_SIGNING_IDENTITY` is set.
Notarization settings are used by the `notarizeDmg` task when all three
notarization variables are set.

### 2. Build the DMG and standalone app

```bash
export CALCULATOR_MACOS_SIGNING_IDENTITY="Developer ID Application: Your Name (TEAMID)"
export CALCULATOR_NOTARIZATION_APPLE_ID="you@example.com"
export CALCULATOR_NOTARIZATION_PASSWORD="xxxx-xxxx-xxxx-xxxx"
export CALCULATOR_NOTARIZATION_TEAM_ID="TEAMID"

# Signed and notarized installer image
./gradlew :composeApp:notarizeDmg

# Signed standalone .app bundle (no installer)
./gradlew :composeApp:createDistributable
```

Outputs:

- DMG: `composeApp/build/compose/binaries/main/dmg/Calculator-<version>.dmg`
- Standalone `.app`: `composeApp/build/compose/binaries/main/app/Calculator.app`

The standalone `.app` is signed by `createDistributable` when the signing
identity is set. Notarize it separately before zipping it for distribution,
then staple the ticket to the app and package it with `ditto` so executable
permissions and symlinks inside the bundle are preserved:

```bash
cd composeApp/build/compose/binaries/main/app
ditto -c -k --keepParent Calculator.app Calculator-notarize.zip
xcrun notarytool submit Calculator-notarize.zip \
  --apple-id "$CALCULATOR_NOTARIZATION_APPLE_ID" \
  --team-id "$CALCULATOR_NOTARIZATION_TEAM_ID" \
  --password "$CALCULATOR_NOTARIZATION_PASSWORD" --wait
xcrun stapler staple Calculator.app
rm Calculator-notarize.zip
ditto -c -k --keepParent Calculator.app Calculator-<version>-macos-x64.zip
```

Use `macos-arm64` in the file name when building on Apple Silicon.

To build only a signed DMG without notarization, run
`./gradlew :composeApp:packageDmg` with the signing identity set. To notarize
an app or DMG manually, use `xcrun notarytool submit ... --wait`, then
`xcrun stapler staple <file>`, and verify with:

```bash
spctl -a -vv --type open Calculator.app
xcrun stapler validate Calculator-<version>.dmg
codesign --verify --deep --strict --verbose=2 Calculator.app
```

### 3. Publish on sojo.se

Upload the signed and notarized DMG and/or the zip containing the standalone
`.app` as a macOS release for Calculator in SojoCMS (Appar → Calculator →
Releaser). Use the `macos` platform, the correct architecture (`x86_64` or
`arm64`), `dmg` or `zip` format, and the `stable` channel. Do not publish an
unnotarized build: Gatekeeper will block it or show a security warning.

## iOS App Store

The iOS host app is in `iosApp/`. The Kotlin framework is compiled by the
Xcode build phase through `:composeApp:embedAndSignAppleFrameworkForXcode`.

1. Copy `iosApp/Configuration/Config.local.xcconfig.example` to
   `iosApp/Configuration/Config.local.xcconfig` and set `TEAM_ID` to your Apple
   Developer Team ID. The local file is ignored by git.
2. Open `iosApp/iosApp.xcodeproj` in Xcode. Select the `iosApp` target and
   verify **Signing & Capabilities** uses your team (automatic signing is
   configured). The bundle ID is `se.sojo.calculator`.
3. In App Store Connect, create the app with platform **iOS**, bundle ID
   `se.sojo.calculator`, the primary language, name, SKU and user access.
4. Fill in App Information, pricing and availability, the privacy policy URL
   (`https://sojo.se/privacy`) and support URL, the App Privacy questionnaire
   (Calculator stores history and settings locally and collects no personal
   data), age rating and the required screenshots.
5. In Xcode select a real device or **Any iOS Device (arm64)** as the run
   destination, then choose **Product → Archive**. In the Organizer choose
   **Distribute App → App Store Connect → Upload**.
6. After Apple processes the build it appears under TestFlight. Test it, then
   select the build on the App Store Connect version page and submit for App
   Review. Release manually or automatically after approval.

The iOS marketing version and build number are in
`iosApp/iosApp/Info.plist` (`CFBundleShortVersionString` and `CFBundleVersion`);
increment both before each App Store upload.

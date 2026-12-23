# Linux release guide

How to build the Linux packages for **Calculator – by SOJO.se** on Ubuntu:

- `.deb` for Debian, Ubuntu, Mint and Pop!_OS
- `.rpm` for Fedora, RHEL and openSUSE
- a portable `.tar.gz` that runs on most distributions without installation

Everything is built on the Ubuntu machine. The `.rpm` does not need a Fedora
machine: `jpackage` uses `rpmbuild` (available on Ubuntu) to create the package.

## Requirements

- Ubuntu 22.04 or newer, with a JDK 17 or newer (`java -version`).
  Build on the **oldest Ubuntu you want to support**: the app needs at least
  the glibc version of the build machine, and glibc is not backward compatible.
- Packaging tools:

  ```bash
  sudo apt update
  sudo apt install rpm fakeroot
  ```

  - `rpm` provides `rpmbuild`, which is required for `packageRpm`.
  - `fakeroot` is used by `jpackage` when it creates the `.deb`.
  - `dpkg-deb` and `ldd` are already part of Ubuntu.

  Check the tools:

  ```bash
  java -version
  which rpmbuild
  which fakeroot
  ```

- No Android SDK is needed for the desktop packaging tasks.
- The Gradle wrapper downloads Gradle and the project dependencies on the first
  run.

## Build

```bash
git pull
./gradlew :composeApp:packageDeb :composeApp:packageRpm
```

| Gradle task | Output |
| --- | --- |
| `:composeApp:packageDeb` | `composeApp/build/compose/binaries/main/deb/sojo-calculator_<version>_amd64.deb` |
| `:composeApp:packageRpm` | `composeApp/build/compose/binaries/main/rpm/sojo-calculator-<version>-1.x86_64.rpm` |
| `:composeApp:createDistributable` | `composeApp/build/compose/binaries/main/app/Calculator/` |
| `:composeApp:packageDistributionForCurrentOS` | all Linux formats for the current OS (deb and rpm) |

The `rpm` license type (`rpmLicenseType = "MIT"`) is already set in
`composeApp/build.gradle.kts`; `rpmbuild` refuses to build without it.

### Portable tar.gz

```bash
./gradlew :composeApp:createDistributable
tar -czf Calculator-<version>-linux-x64.tar.gz \
  -C composeApp/build/compose/binaries/main/app Calculator
```

The archive runs without installation: extract it and start
`Calculator/bin/Calculator`.

## Verify the packages

```bash
dpkg-deb -I composeApp/build/compose/binaries/main/deb/sojo-calculator_*_amd64.deb | head -20
rpm -qip composeApp/build/compose/binaries/main/rpm/sojo-calculator-*.rpm
rpm -qlp composeApp/build/compose/binaries/main/rpm/sojo-calculator-*.rpm | head
```

- The `.deb` should list `Package: sojo-calculator`, `Version: <version>` and
  the `Depends:` libraries (`libasound2`, `libgl1`, `libx11-6`, ...).
- The `.rpm` should list the same name and version with soname dependencies
  such as `libX11.so.6()(64bit)`, which Fedora and openSUSE satisfy with their
  own libraries.

Install test on Ubuntu:

```bash
sudo apt install ./composeApp/build/compose/binaries/main/deb/sojo-calculator_<version>_amd64.deb
/opt/sojo-calculator/bin/Calculator
```

Install test on Fedora / openSUSE:

```bash
sudo dnf install ./sojo-calculator-<version>-1.x86_64.rpm
```

## Where the app stores things

- Program files: `/opt/sojo-calculator/` (launcher `bin/Calculator`).
- Menu entry: `/opt/sojo-calculator/lib/sojo-calculator-Calculator.desktop`
  with the categories `Utility;Calculator`.
- User data: `~/.local/share/sojo.se/calculator/` (history) and
  `~/.config/sojo.se/calculator/` (settings and window placement).

If the menu entry is missing after `sudo apt install`, install it system-wide:

```bash
sudo xdg-desktop-menu install --mode system \
  /opt/sojo-calculator/lib/sojo-calculator-Calculator.desktop
```

The apt notice `Download is performed unsandboxed as root as file '...'
couldn't be accessed by user '_apt'` is harmless. Copy the `.deb` to `/tmp`
first to avoid it:

```bash
cp sojo-calculator_<version>_amd64.deb /tmp/
sudo apt install /tmp/sojo-calculator_<version>_amd64.deb
```

## Publish to the GitHub release

Upload the files and refresh the checksum list:

```bash
gh release upload v<version> \
  composeApp/build/compose/binaries/main/deb/sojo-calculator_<version>_amd64.deb \
  composeApp/build/compose/binaries/main/rpm/sojo-calculator-<version>-1.x86_64.rpm \
  Calculator-<version>-linux-x64.tar.gz --clobber

sha256sum sojo-calculator_<version>_amd64.deb \
  sojo-calculator-<version>-1.x86_64.rpm \
  Calculator-<version>-linux-x64.tar.gz
```

Add the new hashes to `SHA256SUMS.txt` (one line per file,
`<sha256>  <filename>`) and upload it with `--clobber` as well.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `rpmbuild: command not found` | `sudo apt install rpm` |
| `fakeroot: command not found` | `sudo apt install fakeroot` |
| `jpackage` not found or wrong Java version | Use JDK 17+ (`JAVA_HOME` or the default `java`) |
| `GLIBC_2.xx not found` on an older distribution | Build on the oldest Ubuntu you want to support |
| App not in the menu after `sudo apt install` | `sudo xdg-desktop-menu install --mode system /opt/sojo-calculator/lib/sojo-calculator-Calculator.desktop` |
| `TargetFormat.AppImage` in `build.gradle.kts` | Compose's `AppImage` is jpackage's unpacked app image (the same folder as `createDistributable`), not the AppImage file format. A real `.AppImage` needs `appimagetool` on top of the portable folder. |

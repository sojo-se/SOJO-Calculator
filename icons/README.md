# Calculator icons

- `app.svg` – editable master artwork.
- `app.png` – 1024 px opaque icon used for iOS, web and desktop packaging.
- `app-round.png` – 1024 px circular Android legacy icon.
- `app-foreground.png` – transparent Android adaptive-icon foreground.
- `app.ico` – Windows icon (16–256 px).
- `app.icns` – macOS icon (16–1024 px).
- `app-512.png` – Linux/desktop icon.

Generated platform assets:

- Android: `composeApp/src/androidMain/res/mipmap-*` plus the adaptive icon in `mipmap-anydpi-v26`.
- iOS: `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset`.
- Web: `favicon.ico`, `favicon-32.png`, `apple-touch-icon.png`, `icon-192.png`, `icon-512.png` and `icon-maskable-512.png` in the JS and WasmJS resource folders. The maskable icon places the foreground artwork on an opaque `#0C1524` canvas with a safe-zone margin.
- Desktop runtime window icon: `composeApp/src/desktopMain/resources/sojo-icon.png`.

Regenerate the raster assets on Windows with:

```powershell
powershell -ExecutionPolicy Bypass -File .\icons\generate-icons.ps1
```

The desktop `iconFile.set(...)` lines in `composeApp/build.gradle.kts` are
intentionally left commented out. Uncomment the relevant line when you want to
use `icons/app.ico`, `icons/app.icns` or `icons/app.png` in packaged desktop
builds.

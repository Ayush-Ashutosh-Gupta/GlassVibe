# GlassVibe

A crystal-glass Android app with a large widget collection and built-in games, built to stay light and smooth.

GlassVibe turns your home screen into a calm, premium set of live glass widgets. It ships 139 home-screen widgets across 10 categories, 22 built-in games, six full colour themes with dark violet as the default, and a crystal-glass interface with blur, sensor-driven liquid physics, and live notifications. The app stays small and fast: glass brushes are cached, blur runs only where the system supports it, and the release build uses minification and resource shrinking.

## Features

- **Widgets** - 139 widgets across 10 categories, served by 10 widget providers. Each widget pins to the home screen and updates on its own.
- **Games** - 22 built-in games with score, pause, resume, and restart. Two of them use device tilt.
- **Colour themes** - six full palettes (Violet default, Midnight Blue, Emerald, Amber Sand, Rose, Graphite), each with surface, text, accent, highlight, and shadow roles in light and dark ladders. Pick a theme in Profile under "Colour Themes & Appearance", or use the theme strip on Home. A System / Light / Dark mode switch works with every theme; System follows the phone setting.
- **Widgets match the app theme** - the same shared renderer draws the in-app preview and the home-screen widget. Widgets follow the chosen theme and refresh when the theme changes.
- **Glass blur** - real blur on Android 12 and newer (API 31+), with a plain fallback on older versions.
- **Sensor tilt** - liquid-physics widgets react to device tilt; some games are controlled by tilting the phone.
- **Notifications** - a GlassVibe Live foreground notification and a media listener for playback controls, with permission-based access.
- **Liquid Lab** - real-time liquid physics playground.
- **Theme Studio** - build and save custom glass themes.
- **Ambient mode** - always-on ambient display.
- **Remix Studio** - sample glass styles to try.
- **Navigation** - five tabs: Home, Discover, Arcade, Studio, and Profile.

### Widget categories

| Category | Count |
|---|---|
| Clock and Time | 12 |
| Weather | 11 |
| Battery and Power | 6 |
| System and Network | 8 |
| Calendar and Tasks | 13 |
| Music and Media | 9 |
| Liquid Physics | 11 |
| Lifestyle and Personal | 16 |
| Decorative Glass | 10 |
| Game Launchers | 10 |
| **Total** | **139** |

### Colour themes

| Theme | Character |
|---|---|
| Violet | Deep violet glass with violet-to-blue accents (default) |
| Midnight Blue | Deep navy glass with cyan-blue accents |
| Emerald | Deep green glass with emerald accents |
| Amber Sand | Warm sand glass with amber accents |
| Rose | Soft rose glass with pink accents |
| Graphite | Graphite glass with a violet accent |

## Widget setup

1. Open GlassVibe and go to Home or Discover.
2. Choose a widget and tap Pin.
3. Confirm the pin in the launcher dialog. If your launcher does not support direct pinning, add the widget from the launcher's Widgets tray (the provider label is shown in the app).
4. Resize a placed widget by long-pressing it and dragging the handles. Supported sizes include 1x1, 2x2, 4x2, and 4x4 where the launcher allows.

The app stays light with no bloat: widgets update on their own and the release build is minified and shrunk.

## Build

Requirements: JDK 17 or newer (tested on JDK 21) and the Android SDK with API 36. Source and target compatibility is Java 11. Minimum supported Android version is API 24.

Build the debug app:

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Build the signed release APK (needs `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in the environment):

```bash
./gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

Run the tests and lint:

```bash
./gradlew testDebugUnitTest lintDebug
```

No API keys are needed to build GlassVibe.

Builds from this round use a new signing key, so uninstall the old app before installing this APK.

## Project structure

```
GlassVibe/
├── app/
│   ├── src/main/
│   │   ├── java/com/aagstudios/glassvibe/
│   │   │   ├── MainActivity.kt
│   │   │   ├── games/        (22 games + aqua/arcade engines)
│   │   │   ├── live/         (live service, notifications, media)
│   │   │   ├── model/        (data models)
│   │   │   ├── physics/      (liquid physics engine)
│   │   │   ├── repository/   (widget catalogue)
│   │   │   ├── ui/           (screens, components, theme)
│   │   │   ├── utils/        (system data, haptics)
│   │   │   └── widgets/      (providers, store, renderers)
│   │   └── res/              (layouts, drawables, values, xml)
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── LICENSE
└── README.md
```

## Version and package

- Package id: `com.aagstudios.glassvibe`
- Version name: `1.0`
- Version code: `1`
- Min SDK: 24
- Target / compile SDK: 36

## Credits

AAG Studios - AAG AI Maniac Builder

See [LICENSE](LICENSE).

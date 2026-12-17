# GlassVibe

**Crystal-glass widgets and arcade games for Android.**

GlassVibe is a native Android app that turns the home screen into a calm, premium set of live glass widgets. It combines 139 home-screen widgets across 10 categories, the Glass Icons provider, 22 built-in games, six colour themes, sensor-driven liquid physics, and a live notification service in one focused app.

Glass surfaces use a shared renderer, so in-app previews and home-screen widgets match. Glass brushes are cached, blur runs only where the system supports it, and the release build uses code minification and resource shrinking.

## Features

- **139 widgets across 10 categories** - clocks, weather, battery, system, calendar and tasks, music, liquid physics, lifestyle, decorative glass, and game launchers. The catalogue is served by 11 widget providers: 10 category providers plus Glass Icons.
- **Glass Icons** - installed app icons remade as glass in 7 styles. Tap a glass icon to open the real app.
- **22 built-in games** - Arcade and Aqua Arcade titles with score, pause, resume, and restart support. Two games use device tilt.
- **Six colour themes** - Violet (default), Midnight Blue, Emerald, Amber Sand, Rose, and Graphite. A System / Light / Dark mode switch works with every theme.
- **Widgets match the app theme** - the shared renderer draws the in-app preview and the home-screen widget. Widgets follow the selected theme and refresh when it changes.
- **Glass blur** - real blur on Android 12 (API 31) and newer, with a plain fallback on older versions.
- **Sensor tilt** - liquid-physics widgets react to device tilt, and selected games use tilt controls.
- **Live services** - a GlassVibe Live foreground notification and a media listener for playback controls, both using permission-based access.
- **Creative tools** - Liquid Lab for real-time liquid physics, Theme Studio for custom glass themes, Ambient mode for an always-on display, and AI Vibe Remix Studio for sample glass styles.
- **Five-tab navigation** - Home, Discover, Arcade, Studio, and Profile.

### Widget categories

| Category | Count |
|---|---:|
| Clock & Time | 15 |
| Weather | 11 |
| Battery & Power | 6 |
| System & Network | 8 |
| Calendar & Tasks | 20 |
| Music & Media | 10 |
| Liquid Physics | 10 |
| Lifestyle & Personal | 27 |
| Decorative Glass | 10 |
| Game Launchers | 22 |
| **Total** | **139** |

Glass Icons is an additional provider and is not part of the 139-widget catalogue total.

### Colour themes

| Theme | Character |
|---|---|
| Violet | Deep violet glass with violet-to-blue accents (default) |
| Midnight Blue | Deep navy glass with cyan-blue accents |
| Emerald | Deep green glass with emerald accents |
| Amber Sand | Warm sand glass with amber accents |
| Rose | Soft rose glass with pink accents |
| Graphite | Graphite glass with a violet accent |

## Install

**Requirements:** Android 7.0 (API 24) or newer. Native glass blur requires Android 12 (API 31) or newer.

### Install the release APK

1. Download the signed release APK from [`app/build/outputs/apk/release/app-release.apk`](app/build/outputs/apk/release/app-release.apk).
2. Open the APK on your Android device.
3. If prompted, allow installation from your browser or file manager, then confirm the install.
4. If Android reports a signature conflict with an older copy, uninstall the previous GlassVibe app and install the APK again.

Debug builds use a different signing key. Uninstall the release app before installing a debug build.

To build the app yourself, see [Build](#build).

## Usage

- **Pin a widget:** open Home or Discover, choose a widget, and tap **Pin**. Confirm the pin in the launcher dialog. If your launcher does not support direct pinning, add the widget from the launcher's Widgets tray under the provider label shown in the app.
- **Resize a widget:** long-press a placed widget and drag the handles. Supported sizes include 2x1, 2x2, 4x1, 4x2, and 4x4 where the launcher allows.
- **Change the theme:** open Profile and go to **Colour Themes & Appearance**, or use the theme strip on Home. Choose a palette and a System, Light, or Dark mode.
- **Play games:** open Arcade to browse Arcade and Aqua Arcade titles.
- **Open creative tools:** open Studio for Theme Studio, AI Vibe Remix Studio, Liquid Lab, and Ambient. The same tools are also available from Home shortcuts.
- **Add Glass Icons:** add **GlassVibe Glass Icons** from your launcher's Widgets tray. Each icon opens its installed app.

## Tech Stack

- **Language:** Kotlin 2.2.10
- **UI:** Jetpack Compose with Material 3 and Material Icons
- **Architecture:** Android apps with Kotlin Coroutines and Flow, lifecycle-aware Compose state, and a shared glass renderer
- **Widgets:** Android AppWidget (`RemoteViews`) with custom Canvas and Bitmap drawing
- **Networking:** OkHttp 4.10 with public Open-Meteo weather and CoinGecko crypto APIs. No API key is needed.
- **Platform APIs:** Android sensors, foreground services, notifications, and media session controls
- **Testing:** JUnit 4, Robolectric, Compose UI test, and Roborazzi
- **Build:** Gradle 9.3.1, Android Gradle Plugin 9.1.1, JDK 17 or newer, Java 11 bytecode target
- **Android support:** minimum SDK 24, target and compile SDK 36

## Build

Requirements: JDK 17 or newer (tested on JDK 21) and the Android SDK with API 36.

Build the debug app:

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Build the signed release APK. Set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in the environment:

```bash
./gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

Run the unit tests and lint checks:

```bash
./gradlew testDebugUnitTest lintDebug
```

No API keys are needed to build GlassVibe.

## Project structure

```
GlassVibe/
├── app/
│   ├── src/main/
│   │   ├── java/com/aagstudios/glassvibe/
│   │   │   ├── MainActivity.kt
│   │   │   ├── games/        (22 games and Arcade / Aqua Arcade engines)
│   │   │   ├── live/         (live service, notifications, media)
│   │   │   ├── model/        (data models)
│   │   │   ├── physics/      (liquid physics engine)
│   │   │   ├── repository/   (widget catalogue and data sources)
│   │   │   ├── ui/           (screens, components, theme)
│   │   │   ├── utils/        (system data, haptics)
│   │   │   └── widgets/      (providers, store, renderers)
│   │   └── res/              (layouts, drawables, values, xml)
│   └── build.gradle.kts
├── gradle/                   (wrapper and version catalogue)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── LICENSE
└── README.md
```

## Version and package

- Package id: `com.aagstudios.glassvibe`
- Version name: `1.1.0`
- Version code: `2`
- Min SDK: 24
- Target / compile SDK: 36

## Credits

AAG Studios - AAG AI Maniac Builder

See [LICENSE](LICENSE).

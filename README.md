# GlassVibe

**Crystal-glass widgets, icon styles and arcade games for Android.**

GlassVibe is a native Android app that turns the home screen into a calm, polished glass workspace. It brings together 138 carefully crafted widgets across 10 categories, a Glass Icons provider with 7 styles, 22 built-in games, 10 free theme palettes, sensor-driven liquid physics and optional live services in one focused app.

The app uses a shared glass renderer, so previews inside GlassVibe and widgets on the home screen match. Glass brushes are cached, blur is used only where the system supports it, and the release build is minified and resource-shrunk for a smaller download.

## Who it is for

- Android users who want a clean, cohesive glass look across their home screen.
- Widget collectors who want useful live tiles for time, weather, power, tasks, music, finance, health and system status.
- People who like a little play on the same home screen, with 22 quick arcade and liquid games.
- Users who want optional extras without giving up their current launcher. GlassVibe can run as an ordinary app, supply widgets and icons to an existing launcher, or act as a full optional home launcher.
- Anyone installing from a signed APK or building the project from source.

## Highlights

- **138 widgets across 10 categories** - clocks, weather, battery and power, system and network, calendar and tasks, music and media, liquid physics, lifestyle and personal tools, decorative glass, and game launchers. The catalogue is served by 10 category providers, with a standalone Glass App Icon shortcut entry and the Glass Icons provider alongside them.
- **Dark violet glass by default** - Violet Night is the default theme, with deep violet crystal glass, soft lilac light and a calm blue rim. Nine more built-in themes and custom themes give the whole app and its widgets a different mood.
- **7 icon styles** - installed apps can be remade as clear crystal, frosted, dark crystal, tinted, outline, neon glow or coloured glass icons. Tap a glass icon to open the real app.
- **22 built-in games** - 12 Arcade titles and 10 Aqua Arcade titles, with score tracking, pause, resume and restart. Two games use device tilt controls.
- **Optional GlassVibe launcher** - a glass home screen with an app search field, a grid of remade glass icons that open the real apps, and a shortcut to Android's home settings to switch the default launcher. It is completely optional.
- **Theme-aware widgets** - the shared renderer draws the in-app preview and the home-screen widget. Widgets follow the active theme and refresh when it changes.
- **Custom glass creation** - Theme Studio builds and saves custom palettes with custom accents. Vibe Remix Studio creates sample glass styles. Liquid Lab simulates liquid physics in real time, and Ambient mode provides an always-on style clock display.
- **Live services** - optional live notification updates, an opt-in floating overlay pill, and a media session listener for playback controls. Each uses Android permission-based access.
- **Five-tab navigation** - Home, Discover, Arcade, Studio and Profile.
- **Android-aware rendering** - real blur on Android 12 (API 31) and newer, with frosted fallbacks on older versions.

## Widget library

| Category | Count |
|---|---:|
| Clock and Time | 15 |
| Weather | 11 |
| Battery and Power | 6 |
| System and Network | 8 |
| Calendar and Tasks | 20 |
| Music and Media | 10 |
| Liquid Physics | 10 |
| Lifestyle and Personal | 26 |
| Decorative Glass | 10 |
| Game Launchers | 22 |
| **Total** | **138** |

The catalogue also includes one standalone Glass App Icon shortcut entry, which gives 139 routable widget entries in total. Glass Icons is an additional provider and is not part of the 138-widget total.

Widgets support the sizes allowed by the launcher, including 2x1, 2x2, 4x1, 4x2 and 4x4 layouts.

## Themes

GlassVibe ships with 10 built-in themes and supports personal custom themes.

| Theme | Character |
|---|---|
| Violet Night | Deep violet crystal glass with soft lilac light and a calm blue rim (default, dark) |
| Rose Quartz | Blush rose glass with warm coral light and a soft pink rim |
| Glacier Blue | Clear glacier glass with icy blue light and a crisp daylight rim |
| Amber Dusk | Warm sand glass with an amber glow and a brass horizon rim |
| Lilac Mist | Airy lilac glass with lavender light and a gentle finish |
| Aurora Teal | Deep teal glass with sea-foam light and a bright mint rim |
| Graphite Slate | Cool slate glass with a violet accent and thin quiet edges |
| Deep Ocean | Abyssal navy glass with sea-blue light and an aqua reflection |
| Emerald Forest | Deep green glass with jade light and a misted forest rim |
| Sapphire Day | Luminous sapphire glass with clear azure prism accents |

A System, Light and Dark mode switch works with every theme. Custom themes, accent colours, secondary colours and hex input are available in Theme Studio and Profile.

## Icon styles

Glass Icons remakes installed app icons as glass artwork. The 7 styles are:

1. Clear Crystal
2. Frosted
3. Dark Crystal
4. Tinted
5. Outline
6. Neon Glow
7. Coloured Glass

Popular apps receive hand-tuned recipes so their icons stay recognisable and sharp at home-screen size. The icon style can also be applied to the GlassVibe launcher icon through the app's icon aliases.

## Games

GlassVibe includes 22 games in two collections.

### Arcade (12)

2048 Glass, Memory Match, Sliding Puzzle, Tic-Tac-Toe, Reaction Test, Color Match, Bubble Pop, Sudoku Mini, Word Puzzle, Block Puzzle, Pipe Connect and Number Merge.

### Aqua Arcade (10)

Water Sort Challenge, Liquid Pour, Fill The Glass, Color Mixing Lab, Water Ripple, Floating Ball Maze, Liquid Balance, Bubble Escape, Aqua Sort and Perfect Pour.

Games support score, pause, resume and restart. Selected games use device tilt, and game sounds and haptics can be controlled from Profile.

## Optional GlassVibe launcher

GlassVibe does not replace your existing launcher unless you choose it. You can keep your current home screen and use only the widgets and Glass Icons you want.

To try the launcher:

1. Open the Glass Icons screen in GlassVibe.
2. Tap **Open Launcher**.
3. Browse installed apps in the glass grid, search for an app, and tap any icon to open the real app.
4. Tap **Default home** in the launcher, or choose GlassVibe in Android's home app settings, to make it your default home screen.
5. To return to your previous launcher, open Android Settings and select another home app.

## Install

**Requirements:** Android 7.0 (API 24) or newer. Native glass blur requires Android 12 (API 31) or newer.

### Get the latest APK

The latest signed release APK is tracked in this repository at:

[`app/build/outputs/apk/release/app-release.apk`](app/build/outputs/apk/release/app-release.apk)

Pull the newest commit on `main`, then copy or download that file to your Android device. Version 1.3.0 (version code 4) is the current release.

### Install the APK

1. Download or copy `app-release.apk` to the device.
2. Open the APK in your file manager or browser.
3. If prompted, allow installation from that source, then confirm the install.
4. If Android reports a signature conflict with an older copy, uninstall the previous GlassVibe app and install this APK again.

Debug builds use a different signing key from the release build. Uninstall the release app before installing a debug build, or uninstall the debug build before installing the release APK.

### Build from source

See [Build](#build) for setup, debug and release build commands.

## Quick start

- **Pin a widget:** open Home or Discover, choose a widget and tap **Pin**. Confirm the request in the launcher dialog. If your launcher does not support direct pinning, add the widget from the launcher's Widgets tray under the matching GlassVibe provider label.
- **Resize a widget:** long-press a placed widget and drag its handles. Supported sizes include 2x1, 2x2, 4x1, 4x2 and 4x4 where the launcher allows.
- **Change the theme:** open Profile and go to **Colour Themes and Appearance**, or use the theme strip on Home. Pick a palette and a System, Light or Dark mode. Open Theme Studio for custom themes.
- **Play games:** open Arcade to browse Arcade and Aqua Arcade titles.
- **Create and manage:** open Studio for Theme Studio, Vibe Remix Studio, Liquid Lab, Ambient, installed widgets, saved presets and the customize-any-widget template.
- **Add Glass Icons:** use the Glass Icons screen to choose a style and pin glass shortcuts, or add **GlassVibe Glass Icons** from your launcher's Widgets tray.
- **Manage live services:** open Profile to control notification access, the opt-in floating overlay pill, media session access and other permissions.

## Tech stack

- **Language:** Kotlin 2.2.10
- **UI:** Jetpack Compose with Material 3 and Material Icons
- **Architecture:** Kotlin Coroutines and Flow, lifecycle-aware Compose state, and a shared glass renderer for app and widget drawing
- **Widgets:** Android AppWidget with RemoteViews plus custom Canvas and Bitmap rendering
- **Networking:** OkHttp 4.10 with public weather and crypto market endpoints. No API key is required.
- **Platform APIs:** Android sensors, foreground services, notifications, media session controls and launcher intents
- **Testing:** JUnit 4, Robolectric, Compose UI test and Roborazzi
- **Build:** Gradle 9.3.1, Android Gradle Plugin 9.1.1, JDK 17 or newer, Java 11 bytecode target
- **Android support:** minimum SDK 24, target and compile SDK 36

## Project structure

```
GlassVibe/
├── app/
│   ├── src/main/
│   │   ├── java/com/aagstudios/glassvibe/
│   │   │   ├── MainActivity.kt
│   │   │   ├── games/
│   │   │   │   ├── arcade/      (12 Arcade titles)
│   │   │   │   └── aqua/        (10 Aqua Arcade titles)
│   │   │   ├── launcher/        (optional GlassVibe launcher and icon customizer)
│   │   │   ├── live/            (live services, notifications and media controls)
│   │   │   ├── model/           (data models)
│   │   │   ├── physics/         (liquid physics engine)
│   │   │   ├── repository/      (widget catalogue and data sources)
│   │   │   ├── ui/              (screens, components, editor and theme)
│   │   │   ├── utils/           (system data, haptics and helpers)
│   │   │   └── widgets/         (providers, configuration and renderers)
│   │   │       └── shared/      (shared glass rendering kit)
│   │   └── res/                 (layouts, drawables, values and XML)
│   ├── src/test/                (unit and UI test suite)
│   └── build.gradle.kts
├── gradle/                      (wrapper and version catalogue)
├── .env.example                 (empty local settings template; no keys required)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── LICENSE
└── README.md
```

## Build

**Requirements:** JDK 17 or newer (tested on JDK 21) and the Android SDK with API 36.

Set `JAVA_HOME` and `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) for your machine before building. No API keys or `.env` values are required.

### Debug APK

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Release APK

The release build reads signing details from environment variables:

- `KEYSTORE_PATH`: path to the release keystore file
- `STORE_PASSWORD`: keystore password
- `KEY_PASSWORD`: key password

Export these variables in your shell, then run:

```bash
./gradlew assembleRelease
```

The signed release APK is written to `app/build/outputs/apk/release/app-release.apk`. Keep signing values out of the repository and out of the README. Use a local environment, a password manager or your build machine's secret store to supply them.

### Clean build

```bash
./gradlew clean
```

## Testing

Run the unit and UI test suite:

```bash
./gradlew test
```

Run debug unit tests and Android lint:

```bash
./gradlew testDebugUnitTest lintDebug
```

The test suite lives under `app/src/test` and covers widget catalogue and routing checks, renderer output, theme and preference behavior, game rules, launcher and icon behavior, live services, and Compose screens with Robolectric and Roborazzi.

## Version and package

- Package id: `com.aagstudios.glassvibe`
- Version name: `1.3.0`
- Version code: `4`
- Minimum SDK: 24
- Target and compile SDK: 36
- Release APK: `app/build/outputs/apk/release/app-release.apk`

## Credits

AAG Studios - AAG AI Maniac Builder

## License

See [LICENSE](LICENSE).

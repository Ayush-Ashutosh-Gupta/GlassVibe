# GlassVibe

GlassVibe is a crystal-glass widget app for Android. It turns your home screen into a calm, premium set of live glass widgets.

## Features

- 105 glass widgets across 10 categories, including battery, clock, screen time, system stats, calendar, quick launch, weather, music, decorative, and games.
- 10 home-screen widget providers. Widgets pin to the home screen and update on their own.
- 22 built-in games with score, pause, resume, and restart.
- 5 tabs: Home, Discover, Arcade, Studio, and Profile.
- Five colour themes in the same premium glass style: Monochrome (crystal grey, the default), Ocean (deep blue/teal), Sunset (warm amber/rose), Forest (green/emerald), and Violet (purple/magenta). Each theme is a full palette - surface tints, text, accents, highlights and shadows - in both light and dark ladders. Pick a theme in Profile under "Colour Themes & Appearance", or use the theme strip on Home. A System/Light/Dark mode switch works with every theme; System follows your phone setting.
- Home-screen widgets match the in-app previews: the same shared drawing renders both, the launcher preview uses the same hybrid layout the widget runs on, and widgets follow the chosen theme and refresh when the theme changes.
- Liquid Lab with real-time liquid physics, Theme Studio, Ambient always-on mode, and a Remix Studio for sample glass styles.
- Small file size and fast screens. Glass brushes are cached and blur runs only where the system supports it, so the look stays light.

## Build

Requirements: JDK 17 or newer and the Android SDK (API 36).

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the tests and lint with:

```bash
./gradlew testDebugUnitTest lintDebug
```

No API keys are needed to build GlassVibe.

## Licence

See [LICENSE](LICENSE). All rights reserved.

## Credit

AAG Studios - AAG AI Maniac Builder

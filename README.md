# GlassVibe

GlassVibe is a crystal-glass widget app for Android. It turns your home screen into a calm, premium set of live glass widgets.

## Features

- 105 glass widgets across 10 categories, including battery, clock, screen time, system stats, calendar, quick launch, weather, music, decorative, and games.
- 10 home-screen widget providers. Widgets pin to the home screen and update on their own.
- 22 built-in games with score, pause, resume, and restart.
- 5 tabs: Home, Discover, Arcade, Studio, and Profile.
- Liquid glass look in true monochrome. Light and dark modes both stay grey from near-black to near-white.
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

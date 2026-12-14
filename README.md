# Nue Launcher

A custom Android launcher with a diagonal stripe-based home screen.

## The Concept

Instead of a traditional app grid, Nue Launcher presents **5 colored diagonal stripes** across the bottom third of the screen. Tap or press a stripe to open it — app icons appear inside, arranged along the stripe's diagonal axis. Swipe down to switch stripes, swipe up to close.

| Stripe | Color | Purpose |
|--------|-------|---------|
| Red | 🔴 | Camera, Chrome, Clock, Calendar |
| Orange | 🟠 | Contacts, Phone, Messages, Gmail |
| Green | 🟢 | Maps, Photos, Drive, Settings |
| Blue | 🔵 | YouTube, YouTube Music, Google Search |
| White | ⚪ | Top 6 launchable apps (1-2-3 triangle layout) |

## Features

- **Diagonal stripe gesture interface** — tap, drag, and swipe to navigate
- **Pre-configured "folder" stripes** — stripes 0-3 group apps by category
- **White stripe** — shows your most-used apps in a triangular layout
- **Custom geometry engine** — polygon clipping, icon slotting, selection hysteresis
- **Debug mode** — long-press anywhere on the home screen to see an app list
- **Full HOME launcher** — set as your default launcher from system settings
- **Unit-tested geometry** — stripe math, hit detection, and hysteresis verified

## Architecture

```
app/src/main/java/com/nue/launcher/
├── data/          App discovery & repository
│   ├── AppInfo.kt         Data model for an installed app
│   └── AppRepository.kt   Scans device for launchable apps
├── stripes/       Stripe geometry & rendering
│   ├── StripeConfig.kt    Configuration constants
│   ├── FolderConfig.kt    Default folder assignments
│   ├── StripeGeometry.kt  Polygon clipping, selection, hit testing
│   ├── StripeIconLayout.kt Icon slotting for folders & white stripe
│   └── StripeOverlay.kt   Canvas-based stripe rendering
├── ui/            Compose UI & state management
│   ├── LauncherScreen.kt  Gesture handling, animation, layout
│   ├── LauncherViewModel.kt App loading & launching
│   └── DebugAppList.kt    Debug-mode app picker
└── MainActivity.kt  Entry point
```

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3, Canvas API)
- **Architecture:** MVVM with StateFlow
- **Concurrency:** Kotlin Coroutines
- **Min SDK:** 26 (Android 8.0)
- **Target SDK:** 37 (Android 15)
- **Test:** JUnit 4

## Building & Running

1. Open the project in Android Studio
2. Connect a device or start an emulator (tested on Pixel 8 Pro)
3. Run the `app` module
4. Set Nue Launcher as your default home app: **Settings → Home app**

## License

MIT — see [LICENSE](LICENSE)
Create a new Android project in this folder: a minimal custom home-screen launcher. This is step 1 of a larger build, so do ONLY what's listed here. No gestures, animations, folders, or theming beyond what's specified.

Environment (already set up, don't reinstall)
- OS: CachyOS (Linux), shell is fish
- JDK 21 is the system default
- ANDROID_HOME=/home/darkughh/Android/Sdk (platform-tools, emulator, cmdline-tools, and build-tools are installed)
- SDK platforms installed: Android 17 (API 37) and Android 16 (API 36)
- Two emulators are running: Pixel 8 Pro and Pixel 9, both on Android 17. Check serials with `adb devices`. Because two devices are connected, always target one explicitly (adb -s <serial>, or set ANDROID_SERIAL) when installing or launching.

Stack
- Kotlin, Jetpack Compose (Material 3), single-activity
- compileSdk 37, targetSdk 37, minSdk 26
- Gradle with Kotlin DSL and a version catalog. Pick a current stable Android Gradle Plugin compatible with compileSdk 37 and JDK 21.

Requirements

1. Register as a home app
   - MainActivity declares intent filters for MAIN + HOME + DEFAULT, in addition to the normal LAUNCHER filter
   - launchMode="singleTask" so pressing Home returns to the existing instance
   - Back button does nothing on the home screen (a launcher should never finish itself)
   - Edge-to-edge layout

2. Background
   - Full-screen solid gray (#2B2B2B). Nothing else visible by default.

3. Installed apps
   - Query launchable apps through PackageManager (queryIntentActivities for ACTION_MAIN / CATEGORY_LAUNCHER)
   - Do NOT use QUERY_ALL_PACKAGES. Use a <queries> block in the manifest with the MAIN/LAUNCHER intent so it works on Android 11+
   - Exclude this launcher's own package
   - Sort alphabetically by label
   - Model each app as: label, packageName, activityName, icon (Drawable)
   - Load the list off the main thread

4. Temporary debug UI (will be deleted later)
   - Long-press anywhere on the gray background to show or hide a plain scrolling list of the apps (icon + label)
   - Tapping an item launches that app with the correct intent and NEW_TASK flag
   - Keep this isolated in its own composable (DebugAppList) so it can be removed cleanly

5. Structure
   - AppRepository (data), a ViewModel exposing the app list as StateFlow, and composables for UI
   - Keep code small and readable. No extra libraries beyond Compose, lifecycle, and coroutines.

Acceptance criteria
- `./gradlew installDebug` builds and installs on the Pixel 8 Pro emulator
- After install, pressing Home shows the "Select a home app" chooser with this launcher listed
- Once selected, the home screen is solid gray and nothing else
- Long-press shows the app list, and tapping an app launches it
- Pressing Home from inside a launched app returns to the gray screen
- Back button on the gray screen does nothing

When finished, report: the project structure, anything you assumed, and how you tested it.
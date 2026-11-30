# toxi Launcher

Minimalist Android home launcher built with Kotlin and Jetpack Compose. It scans installed launchable packages, groups them into fixed functional folders, and stores user overrides locally.

## Features

- **Automatic Categorization**: Organizes installed applications into 10 categories (`AI`, `Social & Comm`, `Browsers`, `Finance`, `Dev & Git`, `Media`, `Shopping & Travel`, `Gov & Health`, `Games`, `System & Tools`) using package-name and label rules with `ApplicationInfo.category` fallbacks.
- **Persistent Manual Overrides**: Long-press any app icon to move it to a different folder or open system app details. Assignments are written synchronously to `SharedPreferences`.
- **Customizable 4-Slot Dock**: Pin up to four preferred apps in the bottom dock by long-pressing a slot or assigning an app from its action menu.
- **Live Search**: Filter installed apps by label or category name directly from the home screen.
- **Automatic Package Sync**: Listens to `PACKAGE_ADDED`, `PACKAGE_REMOVED`, `PACKAGE_REPLACED`, and `PACKAGE_CHANGED` broadcasts as well as `ON_RESUME` lifecycle events to update the app list without manual refresh controls.
- **Display & UI**: Requests the highest supported display refresh rate (`preferredDisplayModeId`), renders a VSYNC-synced dual-wave canvas backdrop, and supports instant Turkish (`TR`) and English (`EN`) UI switching.

## Tech Stack

- Kotlin / Jetpack Compose
- Android SDK 35 (`minSdk 26`, `targetSdk 35`)
- Gradle 8.10.2
- GitHub Actions CI for signed release APK builds

## Build

```bash
gradle :app:assembleRelease
```

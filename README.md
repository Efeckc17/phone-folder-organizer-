# toxi Launcher

Minimalist Android home launcher that automatically groups installed applications into categorized squircle folders. Built with Kotlin and Jetpack Compose.

## Features

- **Automatic Categorization:** Scans launchable packages and sorts them into 10 fixed categories:
  - AI
  - Social & Comm
  - Browsers
  - Finance
  - Dev & Git
  - Media
  - Shopping & Travel
  - Gov & Health
  - Games
  - System & Tools
- **Persistent Manual Overrides:** Long-press any app icon to move it to a different folder or open Android app info. Folder assignments are written synchronously to `SharedPreferences` (`commit()`).
- **Customizable 4-Slot Bottom Dock:** Long-press any of the four dock slots (or use the app long-press menu) to assign pinned applications.
- **Instant Filtering:** Top search bar filters across application labels and category names in real time.
- **Automatic Package Sync:** Listens to `PACKAGE_ADDED`, `PACKAGE_REMOVED`, `PACKAGE_REPLACED`, and `PACKAGE_CHANGED` broadcasts alongside `ON_RESUME` lifecycle events to update the app list without manual refresh buttons.
- **Bilingual Interface:** Supports Turkish and English (`TR` / `EN` toggle in the header, defaulting to system locale).
- **Display & Rendering:** Requests the highest supported display refresh rate (`preferredDisplayModeId`) and renders a VSYNC-synced dual-wave canvas background.

## Tech Stack

- Kotlin 2.0.21
- Jetpack Compose (Material3, Foundation)
- Android SDK 35 (`minSdk 26`, `targetSdk 35`)
- Gradle 8.10.2

## Build & Release

Signed release APKs are built via GitHub Actions (`.github/workflows/build.yml`) when a version tag matching `v*` is pushed:

```bash
git tag v0.4.0
git push origin v0.4.0
```

To build locally:

```bash
gradle :app:assembleRelease
```

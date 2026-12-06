# MetroTile

**MetroTile** is a Windows Phone 8.1–inspired Metro launcher for Android built with Kotlin and Jetpack Compose. It pairs an OLED pitch-black Start Screen mosaic of customizable square and rectangular Live Tiles with real-time system updates, tactile 3D tilt and flip animations, and an alphabetical All Apps panorama drawer.

---

## Key Features

### Start Screen & 4-Column Metro Grid
- **Square & Rectangular Live Tiles**: Supports **Small (`1×1`)**, **Medium (`2×2`)**, and **Wide (`4×2`)** tile dimensions packed automatically by `MetroGridLayoutEngine` into a responsive 4-column grid.
- **Authentic Metro Animations**:
  - **3D Press Tilt**: Pressing any tile tilts it along the touch axis in 3D perspective before springing back on release.
  - **Live 3D Flip & Slide**: Supported tiles perform smooth X-axis 3D flips and vertical slide/crossfade transitions.
  - **Edit Mode Wobble**: Long-pressing a tile dims unselected tiles with a gentle wobble and highlights corner controls to resize, reorder, unpin, or customize.

### Real-Time Updating Live Tiles
- **Live Gallery Tile**: Cycles and crossfades through curated scenic photography presets (`Glacial Sunrise`, `Northern Lights`, `Basalt Twilight`, `Amber Dunes`). Tapping opens a full-screen scenic photo pager with thumbnail navigation.
- **Clock & Date Live Tile**: Real-time ticking clock (`hh:mm:ss AM/PM`) that flips smoothly to a bold day-of-week and calendar date face.
- **Device Stats Live Tile**: Live telemetry using Android `BatteryManager` (charge level and charging status), `ConnectivityManager` (Wi-Fi / Cellular / Ethernet / Offline), and `StatFs` (free storage in GB and percent used).
- **App Notification Badges & Live Tickers**: Uses `MetroNotificationListenerService` (when granted Android Notification Access) to show real-time unread counts and flip to show the latest notification title and preview text.

### All Apps Drawer & Alphabetical Jump Grid
- **Installed App Discovery**: Queries all launchable installed apps via Play-compliant `<queries>` declarations in `AndroidManifest.xml` and listens for package install/uninstall broadcasts.
- **Alphabetical Directory & Jump Grid**: Groups apps under accent-colored letter headers (`#`, `a`–`z`). Tapping any letter header opens a full-screen Metro Jump Grid to jump directly to any section.
- **Instant Search & Context Actions**: Filter apps by name in real time, or long-press / tap the menu icon on any app to pin it as Small, Medium, or Wide, unpin it, open App Info, or uninstall it.

### Tile Customization & Theme Studio
- **Per-Tile Inspector**: Rename tile labels, switch between `Small`, `Medium`, and `Wide`, override individual tile colors from 16 classic Metro accents, toggle monochrome vs. full-color app icons, and enable/disable live animations.
- **Global Metro Settings**: Switch between **Pitch Black (`#000000`)** Dark Mode and **Metro Light (`#FFFFFF`)**, choose from 16 signature Windows Phone 8.1 accent swatches, adjust tile grid spacing (`tight`, `classic`, `open`), toggle labels on `1×1` tiles, enable Notification Access, or set MetroTile as the default Home screen.

---

## Architecture & Tech Stack

- **UI & Motion**: Jetpack Compose, Material Design 3 (`0.dp` Metro shapes), `HorizontalPager`, custom `graphicsLayer` 3D tilt/flip modifiers, and bundled `Open Sans` typography (`res/font/open_sans.ttf`).
- **State Management**: MVVM with `LauncherViewModel` combining reactive Kotlin `StateFlow` streams via `collectAsStateWithLifecycle()`.
- **Local Persistence**:
  - **Room (`MetroDatabase`)**: Persists pinned tiles, grid ordering, dimensions, custom labels, per-tile accent overrides, and icon/live settings.
  - **DataStore Preferences (`ThemePreferencesRepository`)**: Stores theme mode, global accent color, tile spacing, and small-tile label preferences.
- **System Integrations**:
  - `MainActivity` registered with both `CATEGORY_LAUNCHER` and `CATEGORY_HOME` (`launchMode="singleTask"`).
  - `InstalledAppsRepository` (`PackageManager` + `ACTION_PACKAGE_ADDED`/`REMOVED`/`CHANGED` receiver).
  - `SystemTelemetryRepository` (`BatteryManager`, `ConnectivityManager.NetworkCallback`, `StatFs`, `Calendar`).
  - `MetroNotificationListenerService` (`NotificationListenerService`).

---

## Permissions

MetroTile follows least-privilege Android & Google Play guidelines:
- `ACCESS_NETWORK_STATE` — reads active network transport (`Wi-Fi`, `Cellular`, `Ethernet`) for the Device Stats live tile.
- `REQUEST_DELETE_PACKAGES` — supports launching the standard Android uninstall prompt from the All Apps action menu.
- `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) — lists launchable installed apps without requesting `QUERY_ALL_PACKAGES`.
- `BIND_NOTIFICATION_LISTENER_SERVICE` *(optional, user-granted in Android Settings)* — enables real-time unread counts and notification previews on pinned app tiles.

---

## Building & Running

1. Open the project in Android Studio or run via Gradle:
   ```bash
   gradle :app:assembleDebug
   ```
2. Run unit tests for the 4-column tile packing engine:
   ```bash
   gradle :app:testDebugUnitTest --tests com.example.MetroGridLayoutEngineTest
   ```
3. To use MetroTile as your device Home screen, open **theme & tiles** at the bottom of the Start Screen and tap **default home launcher**.

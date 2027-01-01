# WiFi Scope

A Wi-Fi analyzer for Android, built with **Jetpack Compose** and **Material 3 Expressive**.
Inspired by the feature set of [WiFiAnalyzer](https://github.com/VREMSoftwareDevelopment/WiFiAnalyzer)
and written from scratch. Licensed under the **GNU GPL v3.0** (see [LICENSE](LICENSE)).

**Download:** grab the latest `WiFiScope-x.y.z-release.apk` from the
[Releases](../../releases) page and open it on your phone (Android 8.0+). You may need to
allow "Install unknown apps" for your browser or file manager.

## Features

| Tab | What it shows | Why it's useful |
|---|---|---|
| **Networks** | Every access point (AP) nearby: signal, channel, width, security, Wi-Fi generation, estimated distance. Tap one for full details. Pull down to rescan. | See what's around you and how strong it is |
| **Channels** | A graph of the spectrum. Each network is a shape: width = how much spectrum it uses, height = signal strength. | Spot crowded / overlapping channels at a glance |
| **Time** | Signal strength over the last 60 scans; tap a network to highlight it. | Walk around to find dead spots |
| **Rating** | 1–5 stars per channel plus the 3 best channels. | Pick the best channel for your router |

Also: filtering (name/MAC, band, minimum signal, security), sort order, pause/resume,
CSV export via the share sheet, light/dark/system theme, dynamic color, keep-screen-on.

## Building

1. Open the `WiFiScope` folder in **Android Studio** (a recent version that supports AGP 9.5).
2. Let it sync. It downloads Gradle 9.7, the Android SDK platform 37, and the libraries.
3. Plug in a phone with USB debugging on and press **Run**. Emulators don't have real Wi-Fi scanning.

Command line (needs `ANDROID_HOME` or `local.properties` pointing at the SDK):

| Command | Produces |
|---|---|
| `./gradlew assembleDebug` | `app/build/outputs/apk/debug/WiFiScope-1.0.0-debug.apk`. Installs alongside the release as "WiFi Scope (debug)" |
| `./gradlew assembleRelease` | `app/build/outputs/apk/release/WiFiScope-1.0.0-release.apk`. Signed only if the signing variables below are set |
| `./gradlew testDebugUnitTest lintDebug` | Unit tests + Android Lint |

> **Scan throttling:** Android lets a foreground app scan only **4 times every 2 minutes**.
> For live updates, enable *Developer options → Wi-Fi scan throttling → off*. The app shows a
> card when it's being throttled.

## How the code is organised

```
app/src/main/java/app/wifiscope/
├── MainActivity.kt          Entry point. Just hosts Compose.
├── model/                   Pure Kotlin. No Android code, so it's unit-testable on a PC
│   ├── WifiBand.kt          Bands + channel⇄frequency formulas
│   ├── ChannelWidth.kt      20/40/80/160/320 MHz + centre-frequency logic
│   ├── AccessPoint.kt       Our clean model of one AP
│   ├── Security.kt          Parses Android's "[WPA2-PSK-CCMP]..." strings
│   ├── SignalQuality.kt     dBm → Excellent/Good/…, distance estimate
│   ├── ChannelRating.kt     The channel scoring algorithm
│   └── SignalHistory.kt     Rolling history for the time graph
├── data/                    Talks to Android
│   ├── WifiScanner.kt       WifiManager wrapper: request scan, listen, read results
│   ├── SettingsRepository   Saved settings (Jetpack DataStore)
│   ├── NetworkFilter.kt     Filter + sort logic
│   └── Export.kt            CSV + share sheet
└── ui/
    ├── MainViewModel.kt     Holds state, runs the scan loop
    ├── WifiScopeApp.kt      Scaffold: top bar, bottom nav, sheets
    ├── theme/               Colors, Expressive theme, signal colors
    ├── components/          Shared bits (band selector, signal badge, …)
    ├── networks/ graphs/ rating/ filter/ settings/ permission/
```

**Data flow (one direction):**
`WifiManager → WifiScanner → MainViewModel (StateFlow<ScanUiState>) → Composables`.
The UI never touches Android Wi-Fi APIs directly. It draws whatever state it's given and
calls ViewModel functions when you tap something.

## Design choices

- **Material 3 Expressive, kept functional.** We use the Expressive theme and motion, the
  `ShortNavigationBar`, connected toggle-button groups, segmented lists, and the morphing
  `LoadingIndicator`. Data stays dense and readable; nothing is decorative for its own sake.
- **Signal colors are semantic** (green/amber/orange/red) and don't follow your wallpaper, so
  "red" always means "bad".
- **Graphs are hand-drawn on a Compose `Canvas`**, not a chart library. That's fewer
  dependencies, and the drawing code is short enough to read.

## Performance

Debug builds are **much** slower than release builds. They skip R8, and Android
deliberately runs debuggable apps with fewer optimisations. Always judge smoothness on a release build.

What the release build does to stay smooth:

- **R8** shrinks and optimises the code (the APK goes from ~21 MB to ~1.7 MB).
- **Baseline Profile** (`app/src/main/baseline-prof.txt` + `profileinstaller`): Android
  compiles the app's code ahead of time at install, so the first launch and first scrolls
  don't stutter while the JIT warms up. Compose's own profiles are applied too.
- **Nothing heavy on the main thread:** reading scan results (a call into the system Wi-Fi
  service), sorting, filtering and history updates run on background threads, so a scan
  landing mid-scroll can't drop a frame.
- **Lists** use stable `key`s (scroll position survives re-sorting) and `contentType`
  (rows are recycled, not rebuilt).
- **Graphs** scroll by moving an already-drawn layer, and text labels are cached between scans.

## Publishing a release

Releases are built and signed by GitHub Actions (`.github/workflows/release.yml`).

1. One-time setup: add four repository secrets under *Settings → Secrets and variables →
   Actions*: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
   The signing key is **never** committed to the repo. Back it up: without it you can't
   publish updates.
2. Bump `appVersionName` and `appVersionCode` in `app/build.gradle.kts` and commit.
3. Start the release: **Actions → Release → Run workflow**. (Or push a tag yourself:
   `git tag v1.0.1 && git push origin v1.0.1`.)
4. The workflow takes the version from `appVersionName`, builds and signs the APK, creates
   the `v1.0.1` tag and publishes the APK on the Releases page.

To sign locally instead, set `WIFISCOPE_KEYSTORE_PATH`, `WIFISCOPE_KEYSTORE_PASSWORD`,
`WIFISCOPE_KEY_ALIAS` and `WIFISCOPE_KEY_PASSWORD` before running `assembleRelease`.

## Not included (vs. the original)

- Vendor (manufacturer) lookup from the MAC address. Possible to add later: the original's
  vendor database is also GPL-3.0, so it's license-compatible.
- Per-country channel lists. All commonly used channels are shown.
- Translations.

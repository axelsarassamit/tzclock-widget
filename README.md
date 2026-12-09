# TZClock v1.8.1 native Android

TZClock is a native Android 4x2 world clock widget with a main clock and four optional city clocks. Android 8 or later is required. The application ID remains `dev.axels.tzclock`.

## Set up a widget

1. Open TZClock and tap **Add widget**, then confirm in your launcher. You can also use the home screen widget picker. The separate test build is labelled **TZClock Preview (4x2)**.
2. Tap the widget to select its theme and main timezone, edit or clear each secondary city, and choose 12-hour or 24-hour time. Main time font offers Monospace, Light sans, Sans medium and Serif; size offers Small, Default, Large and Extra large. Extra large removes outer padding and tightens caption/divider spacing to maximize the clock area. Time automatically shrinks to fit.
3. Choose a date format, optional city weather, and Celsius or Fahrenheit. Main weather display offers icon/temperature, full condition text such as `🌧 33°C (Rainy)`, temperature only, or hidden.
4. For the Photo theme, paste a Google Photos shared-album link. New and removed photos are checked automatically. Optional bundled artwork is also available. Adjust dimming, blur, and rotation.
5. Tap Save. Cancel discards staged settings.

Photo rotation uses WorkManager with intervals from 15 minutes to one day. Android may delay background updates during battery saving. Clocks and dates use native TextClock views and continue independently. Live weather scenes combine real-time astronomical solar sky phases (Dawn, Daylight, Dusk, and Night) with 21 continuous native animated vector scenes across clear skies, partly cloudy, overcast, fog, rain, snow, and thunderstorms on all supported Android versions. Motion runs in the launcher without per-frame widget updates, and the companion app includes an interactive Dawn/Day/Dusk/Night preview bar. Calendar-day offset badges refresh with widget content and may lag a city midnight until Android permits a refresh.

Weather prefers current station observations from [NOAA Aviation Weather Center](https://aviationweather.gov/data/api/). It ranks complete reports within 50 km and 90 minutes using freshness-weighted distance (preferring fresh nearby reports over stale ones, and falling back to [Open-Meteo `best_match`](https://open-meteo.com/) when the nearest NOAA station is both over 25 km away and over 45 minutes old). The app shows the current sky phase, station, distance and observation age; the widget keeps its single-line caption. A station observation describes conditions at that station and may differ from conditions at your exact position. When NOAA is unavailable, a still-fresh cached observation is retained before using a timestamp-validated Open-Meteo `best_match` forecast, clearly identified in the app. Unknown or expired weather never becomes simulated Clear weather; when coordinates are known, the Live Weather theme still renders the real-time astronomical sky while honestly showing unavailable weather. Routine refreshes reuse a 9-minute cache, run multi-city updates in parallel, cache 195 global timezone cities in memory (plus legacy IANA aliases), schedule automatic WorkManager + 30-minute launcher heartbeats with online retry on connectivity recovery, and respect server retry deadlines.

Automatic main time can use optional phone location permission; background refreshes passively adopt fresher OS-cached location updates without waking GPS, and opening the app or settings refreshes location directly. Background refresh uses the saved location for up to 24 hours, then falls back to the timezone city. Pinned main and secondary timezones use their representative city. NOAA receives a bounded area around that point; Open-Meteo receives coordinates only for fallback. Unsupported zones show unavailable. City temperatures sit beside the city labels, matching the AI Studio layout.

Open Update Center in the companion app to automatically check published stable GitHub releases, read release notes, and tap **Install update** to download, SHA-256 verify, and install updates in-app via Android's package installer. Android enforces update signatures against the original publisher key.

Google Photos automatic updates use the public shared-album page, not account access or the restricted Library API. Anyone with the shared link can view the album. Wi-Fi-only syncing is enabled by default. Cached photos remain available offline; a failed refresh retains the last complete album. Albums requiring pagination or exceeding 500 photos are rejected rather than silently importing only part of the album. Google may change its shared-page format.

## Build the native app

Use JDK 25, Android SDK platform 37.0/build tools 37.0.0, and the included Gradle 9.9.1 wrapper. The native build uses AGP 9.5.1 with built-in Kotlin 2.4.21. Open `android/` in Android Studio, or run:

```shell
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

Outputs are `app/build/outputs/apk/debug/app-debug.apk` and `app/build/outputs/apk/release/app-release-unsigned.apk`. The debug APK uses a development certificate and must not replace the installed permanent-key release. Do not uninstall the stable app to test it; use an emulator.

For side-by-side phone testing, `./gradlew assemblePreview` builds **TZClock Preview** (`dev.axels.tzclock.preview`) with isolated app data. This does not replace the permanent-key app. Preview testing does not prove upgrade migration.

The release build is deliberately unsigned locally. The existing release workflow requires `TZCLOCK_KEYSTORE_B64` and `TZCLOCK_KEYSTORE_PASSWORD`, signs with alias `tzclock`, and checks the certificate against published v1.4.2 before preparing a draft release. There is no debug-key fallback. No release is published by a feature branch or PR build.

## Validate on an emulator

```shell
cd android
./gradlew connectedDebugAndroidTest
```

For the isolated phone preview, `./gradlew -PtestBuildType=preview connectedPreviewAndroidTest` targets only TZClock Preview.

Instrumentation checks legacy preferences, new options, all seven RemoteViews themes, missing-photo fallback, expired weather, and 12-hour rendering at minimum widget width. It also writes rendered widget previews to app-private files for visual review. The compact layout retains a 110dp minimum height and a 4 by 2 cell target. Launcher cell sizing can vary.

## AI Studio reference

The root React/Vite app preserves the supplied November 13 export, including its weather scene layer and artwork. It is a reference and standalone web app, not the Android widget runtime.

```shell
npm ci
npm run build
npm run dev
```

See [the parity audit](docs/native-v1.6.0-audit.md) for source provenance, integration decisions, and validation limits. Third-party font notices remain under `third_party_fonts/`.


Widget fonts use Android's built-in families so the launcher and settings preview match. Bundled JetBrains and Manrope remain available for companion-app typography but are not advertised as widget fonts because the restricted widget host blocks app font resources. The widget omits the location label; date and weather share one horizontal caption with a single line each. Location source details remain in the companion app.

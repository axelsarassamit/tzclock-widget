# TZ Clock v1.5.1 — Phone-Ready PWA & Native Android 4×2 World Clock Widget

**TZ Clock** (`dev.axels.tzclock`, **v1.5.1 / versionCode 9**) ships in two ways:
1. **Installable Phone PWA (React + TypeScript + Vite)**: Install directly to your Android or iPhone home screen with full offline caching, bundled wallpapers, live Open-Meteo weather, 12h/24h & city reordering controls, and a fullscreen Keep-Awake standby clock mode.
2. **Native Android AppWidget & Jetpack Compose Companion (`/android/`)**: A genuine Kotlin Android home-screen 4×2 widget (`AppWidgetProvider` + `<TextClock>` + `DataStore` + `WorkManager`) built with AGP 8.7 / JDK 17 and automated via GitHub Actions.

---

## Option 1: Install on Your Phone Immediately (PWA)

1. Open the deployed web app URL in **Chrome (Android)** or **Safari (iOS)**.
2. Tap **Install App** in the top bar (or browser menu → **Add to Home Screen**).
3. Launch **TZ Clock** from your home screen in standalone full-screen mode — works offline, persists multiple widget configurations locally, and supports **Fullscreen Standby Mode** with optional Screen Wake Lock.

## Option 2: Real Native Android Home-Screen Widget APK (`/android/`)

The `/android/` directory contains the full native Kotlin project:
- **Package**: `dev.axels.tzclock` (`versionCode = 9`, `versionName = "1.5.1"`)
- **4×2 Fixed-Grid Widget**: `TZClockWidgetProvider` + `widget_tzclock_4x2.xml` using Android's system `<TextClock>` for battery-free minute ticks across the main clock and 4 secondary time zones.
- **Jetpack Compose Companion App**: Multi-instance widget editor (`MainActivity` & `WidgetConfigActivity`) with live 4×2 preview, theme selector, city manager & reordering, 12h/24h toggle, date format selector, weather unit toggle, and Android Photo Picker (`PickMultipleVisualMedia`).
- **Background Updates**: `WidgetUpdateWorker` (`WorkManager`, 30-minute interval with `CONNECTED` network constraint) refreshes Open-Meteo temperatures and rotates photo album backgrounds safely within Android background limits.

### Build Locally in Android Studio or via Gradle
```bash
cd android
gradle assembleRelease
# Output APK: android/app/build/outputs/apk/release/app-release.apk
```
*(Requires JDK 17 and Android SDK 35. If `keystore.properties` is not provided, builds sign with `android/app/debug.keystore` for upgrade compatibility with prior debug-signed builds; configure GitHub Secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` for production signing.)*

### Build & Release via GitHub Actions
Push a `v1.5.1` tag to trigger `.github/workflows/release.yml`, which runs unit tests (`testDebugUnitTest`), `lintDebug`, builds & verifies `TZClock-v1.5.1-release.apk` with `apksigner` and `aapt2`, and attaches the real APK to the GitHub Release:
```bash
git add -A
git commit -m "Release v1.5.1"
git tag -a v1.5.1 -m "TZ Clock v1.5.1"
git push origin main --tags
```

## Themes & Styles
1. **Midnight Glass** (`glass-dark`): Deep navy gradient (`#18223C` → `#101827`) with mint accent (`#69E5D1`).
2. **Porcelain Daylight** (`daylight`): Warm off-white (`#F6F5F1` → `#ECEAE4`) with deep teal accent (`#087E83`).
3. **Mono Graphite** (`minimal-mono`): Dark slate (`#17191D`) with crisp light typography (`#F5F5F4`).
4. **Aurora Night** (`aurora`): Indigo twilight gradient (`#172449` → `#0C1226`) with ice blue accent (`#8CEBFF`).
5. **Warm Paper** (`papercut`): Editorial cream (`#F3ECDC`) with terracotta accent (`#9D4E45`).
6. **Rotating Photo Album** (`photo`): Built-in offline photography or custom device photos with dimming and rotation interval.
7. **Live Visual Weather** (`weather`): Dynamic background matching real-time Open-Meteo weather conditions & `°C`/`°F` badge.

## Web Development
```bash
npm install
npm run dev
```
Open `http://localhost:3000`.

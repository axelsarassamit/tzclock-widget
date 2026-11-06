# TZ Clock — simple Android home-screen clock

A single **4×2** Android widget that shows a large centered 24-hour clock,
the weekday directly beneath it, and **four small city clocks** in one row.

There is no weather, calendar, news, account, network access, or other data.
This is only a clock.

## Widget

- **4 columns × 2 rows** on the home screen, with no resize controls.
- Main time follows the phone's timezone by default. You may pin a different zone.
- Full weekday beneath the main time.
- Four configurable city clocks in equal-width columns beneath a thin divider.
- Five simple visual styles: Midnight Glass, Daylight, Mono Slate, Aurora, Papercut.
- Always 24-hour `HH:mm` (even when the phone uses 12-hour time).
- **Live Android `TextClock`** views automatically update the time in the
  launcher itself. No background alarm, recurring service, location permission,
  or network permission is used.
- Daylight saving changes are handled by Android's timezone rules.

## Install

From the GitHub Actions page, open a successful **Build Android clock APK**
workflow run and download the `tzclock-1.1.0-debug-apk` artifact. Unzip and
install `app-debug.apk`. The phone must allow installation from your browser
or file manager.

**Important:** This build uses a fresh GitHub Actions debug signing key, so it
may not install over the older `v1.0.0` APK signed elsewhere. If Android reports
an app signature conflict, remove the existing TZ Clock app first, then install
the new APK. This also clears existing clock settings.

To add the widget: long-press the Android home screen → Widgets → TZ Clock
(4×2) → drag it to the home screen → choose cities and style → Save.

Tap the widget later to edit its cities or style.

## Build from source

Open the repository in Android Studio with Android SDK 34 and JDK 17, then
run the `app` configuration, or build from a terminal that has Gradle 8.14:

```bash
gradle :app:assembleDebug
```

The APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Implementation

The Android project is in `app/`. The only widget provider advertised in
`AndroidManifest.xml` is `Wide4x2Widget`. Each time display is a native
`TextClock`. Widget configuration is persisted per widget instance in
`WidgetPrefs`. `BootReceiver` redraws static labels after boot,
timezone/locale changes and app updates.

Version: 1.1.0.

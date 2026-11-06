# TZ Clock — simple Android home-screen clock

A single **4×2** Android widget that shows a large centered 24-hour clock,
the weekday directly beneath it, and **four small city clocks** in one row. The main clock uses **82sp JetBrains Mono**, city clocks **16sp JetBrains Mono**, and day/city labels **Manrope**. The weekday is independently anchored above the divider so large clock fonts cannot clip it on Xiaomi/HyperOS.

There is no weather, calendar, news, account, network access, or other data.
This is only a clock.

## Widget

- **4 columns × 2 rows** on the home screen, with no resize controls.
- Main time follows the phone's timezone by default. You may pin a different zone.
- Full weekday beneath the main time.
- Four configurable city clocks in equal-width columns beneath a thin divider.
- Five cohesive visual styles: Midnight Glass, Porcelain Daylight, Mono Graphite, Aurora Night, Warm Paper.
- Always 24-hour `HH:mm` (even when the phone uses 12-hour time).
- **Live Android `TextClock`** views automatically update the time in the
  launcher itself. No background alarm, recurring service, location permission,
  or network permission is used.
- Daylight saving changes are handled by Android's timezone rules.

## Install

For upgradeable APKs, use a signed release built with the permanent signing certificate. From the GitHub Actions page, open a successful **Build Android clock APK**
workflow run and download the signed-release artifact once repository signing secrets are configured. Never use a one-off debug build for future upgrades. The phone must allow installation from your browser
or file manager.

**Important:** v1.3.1 is the first version signed with a permanent signing key. Older debug-signed APKs must be uninstalled once. Preserve the v1.3.1 signing key for all subsequent updates. Never commit the key or password to GitHub. See `SIGNING.md`.

To add the widget: long-press the Android home screen → Widgets → TZ Clock
(4×2) → drag it to the home screen → choose cities and style → Save.

Tap the widget later to edit its cities or style.

## Build from source

Open the repository in Android Studio with Android SDK 34 and JDK 17, then
run the `app` configuration, or build from a terminal that has Gradle 8.14:

```bash
gradle :app:assembleDebug
```

The unsigned release is produced at `app/build/outputs/apk/release/app-release-unsigned.apk` and must be signed. See `SIGNING.md`.

## Implementation

The Android project is in `app/`. The only widget provider advertised in
`AndroidManifest.xml` is `Wide4x2Widget`. Each time display is a native
`TextClock`. Widget configuration is persisted per widget instance in
`WidgetPrefs`. `BootReceiver` redraws static labels after boot,
timezone/locale changes and app updates.

Version: 1.3.1.

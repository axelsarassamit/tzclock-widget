# TZ Clock — Android 4×2 world clock

A simple, clock-only Android home-screen widget. **One size: 4×2.**

## Display
- Large centered 24-hour local clock, with weekday below it.
- Four configurable secondary city clocks in one row.
- Five matching visual themes.
- Manrope labels and JetBrains Mono digits.
- Native Android TextClock views update without alarms or background polling.

## Settings
Tap the widget to change the theme, main timezone or any of the four cities.
Changes are staged until **Save**; **Cancel** discards edits.
The app includes one compact configuration screen, without obsolete 2×4 and 4×1 variants.

## Installation and updates
Package ID: `dev.axels.tzclock`.
v1.4.0 uses versionCode 6. It must be signed with the **same permanent certificate** as v1.3.0 and v1.3.1 for in-place upgrades.
See [SIGNING.md](SIGNING.md). Never distribute unsigned APKs as installable releases.

## Xiaomi/HyperOS
After updating, if the widget picker still shows the retired 2×4 or 4×1 cards, restart the launcher or phone to clear its widget picker cache. The current manifest registers **only** `Wide4x2Widget`.

## Build
Run `gradle :app:assembleRelease` with JDK 17 and Android SDK 34.
GitHub Actions builds the release and publishes a GitHub release after a successful main-branch build. An APK asset is attached only when the secure signing secrets are configured.

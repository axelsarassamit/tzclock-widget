# TZ Clock — Android multi-timezone home-screen widget

Native Android widget (Kotlin + `AppWidgetProvider`) that shows one main clock in
**24-hour `HH:mm`** format plus up to three user-selected secondary timezones.
The main clock follows your phone's current timezone by default, and every
slot can be re-pinned to any IANA zone. Three widget sizes ship out of the box.

## What's in this folder

| Path                              | Contents                                                              |
| --------------------------------- | --------------------------------------------------------------------- |
| `app/`                            | The full Android Studio project (Gradle Kotlin DSL).                  |
| `app/src/main/res/layout/`        | Widget layouts (`widget_wide_4x2.xml`, `widget_wide_4x1.xml`, `widget_tall_2x4.xml`) and screens. |
| `app/src/main/res/xml/`           | `appwidget-provider` metadata for each widget size.                   |
| `app/src/main/java/dev/axels/tzclock/widget/` | Providers, minute-tick alarm, renderer, configuration activity. |
| `app/src/main/java/dev/axels/tzclock/data/`   | Zone catalog and per-widget prefs.                          |
| `design/`                         | Canva spec reference + design tokens (colors, type, geometry).        |

## Widget sizes

| Name             | Cells | Slots (main + secondary) | Notes                                    |
| ---------------- | ----- | ------------------------ | ---------------------------------------- |
| Wide 4×2 (default) | 4×2 | 1 + 3                    | Main on top, three zones in a row below. |
| Wide 4×1         | 4×1   | 1 + 2                    | Slim single-row strip; third slot hidden. |
| Tall 2×4         | 2×4   | 1 + 3                    | Main on top, zones stacked vertically.   |

The size is picked when the widget is dropped onto the home screen, not inside
the app. Tap a widget on the home screen to open its configuration screen and
change zones.

## Build & install

Requirements: **Android Studio Ladybug or newer**, JDK 17, Android SDK Platform 34.

1. Open the `tzclock-widget/` folder as an existing project.
2. Wait for Gradle sync (first run downloads AGP 8.5.2 + Kotlin 1.9.24).
3. Run `app` on a connected phone or emulator (minSdk 26 = Android 8.0+).
4. Long-press the home screen → **Widgets** → scroll to *TZ Clock*.
5. Pick a size and drop it. The configuration dialog opens automatically.
6. Choose which timezones appear in each slot; hit **Save**.

Or from a terminal in the project root:

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## How the live time updates

- Each widget instance is repainted by a `BroadcastReceiver` (`WidgetTickReceiver`)
  fired by `AlarmManager.setRepeating(ELAPSED_REALTIME_WAKEUP, ...)` aligned to the
  next whole minute. The alarm is scheduled on widget enable and on every
  configuration change; a `BootReceiver` re-arms it after a reboot.
- Times are formatted in Kotlin with `ZonedDateTime.now(zone).format(HH:mm)`,
  so the widget honours IANA rules including DST without extra work.
- Widget's own `updatePeriodMillis` is set to `0` — the OS would throttle it to
  30 minutes, so we drive updates from the alarm instead.

## Configuration screen

- Slot 0 (main) shows **Local** by default; you can pin a specific zone if you
  want a stable clock while travelling.
- Slots 1..3 each pick one IANA zone from a searchable dialog that lists 22
  favourites first, then every zone in `ZoneId.getAvailableZoneIds()`.
- A `×` button hides a secondary slot if you want fewer rows.
- Preferences are stored per `appWidgetId`, so multiple widgets on the same
  phone can show different sets of zones.

## Files map

```
tzclock-widget/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/dev/axels/tzclock/
        │   ├── MainActivity.kt
        │   ├── data/{ZoneCatalog.kt, WidgetPrefs.kt}
        │   └── widget/{BaseTZWidget.kt, WidgetRenderer.kt, WidgetConfigActivity.kt,
        │                WidgetAlarmScheduler.kt, WidgetTickReceiver.kt, BootReceiver.kt}
        └── res/
            ├── layout/{widget_wide_4x2.xml, widget_wide_4x1.xml, widget_tall_2x4.xml,
            │           activity_widget_config.xml, activity_main.xml}
            ├── xml/widget_info_*.xml
            ├── drawable/{widget_background.xml, ic_launcher_foreground.xml}
            ├── mipmap-anydpi-v26/ic_launcher*.xml
            ├── values/{colors,strings,dimens,themes}.xml
            └── values-night/colors.xml
```

## Design handoff

`design/design-tokens.md` captures the colours, type scale, geometry, and per-slot
content used across the widget. The Canva spec (link in the chat) is the editable
mockup source; if you change something there, mirror the values into
`res/values/colors.xml`, `res/values/dimens.xml`, and the three widget layouts.

## Notes & gotchas

- On Android 12+ the launcher shows a live preview via `android:previewLayout`.
  On older devices the widget preview is blank — acceptable since minSdk 26.
- The scheduler uses `AlarmManager.setRepeating(ELAPSED_REALTIME_WAKEUP, ...)`,
  which is inexact on Android 6+. A tick may drift up to a few minutes under
  deep doze. If you need strict minute accuracy, swap to
  `setExactAndAllowWhileIdle` and re-arm inside the receiver; the manifest
  already declares `WAKE_LOCK` and `RECEIVE_BOOT_COMPLETED` for that.
- If the user changes the system timezone, slot 0 (main, "Local") automatically
  follows because `resolvedZoneOrNull` falls back to `ZoneId.systemDefault()`.
  Pinning a specific zone keeps it fixed instead.
- The widget cannot be resized below the layout's minimum; if you drag it to
  1 row the OS will hide overflow secondary slots.

## Licence

MIT — do whatever, no warranty.

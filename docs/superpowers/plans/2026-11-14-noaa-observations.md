# NOAA-first Weather Implementation Plan

> **For agentic workers:** Execute inline with superpowers:executing-plans. Use one independent review at the end.

**Goal:** Prefer fresh nearby NOAA/AWC observations, retain an explicitly identified forecast fallback, and preserve all widget design and signing contracts.

**Architecture:** Pure selection/parsing code validates station age, distance, measurements and reported weather. WeatherRepository owns bounded HTTP, caching and fallback. Source/station/distance/age stay in the companion/config screens; the widget remains one caption row without location text.

**Tech Stack:** Existing Kotlin, org.json, HttpURLConnection, native RemoteViews and WorkManager.

## Decisions
- NOAA station radius 50km; maximum observation age 90 minutes; future clock tolerance 5 minutes.
- Closest valid station wins; latest report breaks station/distance ties. Unknown/missing data never becomes Clear.
- No fresh station: retain a still-valid cached observation first, otherwise use timestamp-validated Open-Meteo forecast with a visible fallback explanation in the app.
- Normal UI saves use cached weather; only explicit Refresh forces weather requests. Respect NOAA 429 Retry-After.
- Day/night derives from position and UTC time, without another forecast call.
- Stable release v1.7.3/code14; preserve dev.axels.tzclock, permanent certificate, widgets and preferences. No private user location in source or release notes.

## Tasks
- [x] Write failing station-selection, condition, solar and forecast-validation tests.
- [x] Implement pure parsers/selection and prove tests pass.
- [x] Implement NOAA-first transport/cache/fallback and source detail UI; add deterministic integration tests and optional private-coordinate live check.
- [x] Run existing layout/font/animation/album regressions, lint and optimized assembly; independent review.
- [ ] PR, exact-source CI, permanent-key draft, in-place phone installation and source verification; publish stable and record artifacts.

Ruling: The user explicitly chose the closest fresh station over a hard 5km cutoff. Always select the nearest valid report; the wider radius remains an outer safety cap, with actual station distance disclosed in the app.

Validation: 32 JVM tests passed; 17 Android tests passed including live NOAA and shared album checks; lint and optimized assembly passed. Independent review found one retry-deadline cap, now fixed with a two-hour regression.

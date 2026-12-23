# Changelog

All notable changes to TZClock are documented here, with full per-release notes in [docs/releases/](docs/releases/).

## [v1.9.0](docs/releases/v1.9.0.md) — 2026-12-23
- **Fixed Rain Bias**: Filtered zero/trace-precipitation model drizzle/showers (`<= 0.1 mm`) via `cloud_cover` on Open-Meteo and MET Norway, and cross-checked light model rain against nearby dry NOAA airport observations (`<= 25 km`).
- **Fixed MET Norway Cache Bug**: Accepted valid future hourly MET Norway slots up to +60 min in `WeatherCache.decode()`.
- **Fixed Automatic Background & App Updates**: Fixed WorkManager periodic timer resets (`KEEP` after version-upgrade `UPDATE`), fixed offline stale-fallback retry scheduling, added live preview observation, and added automatic GitHub update checks with a one-tap install banner on `MainActivity`.

## [v1.8.2](docs/releases/v1.8.2.md) — 2026-12-09
- **Hyper-Local Exact-GPS Weather**: Default **Auto (Hyper-local)** mode prioritizes exact GPS coordinates via Open-Meteo `best_match` and MET Norway / Yr.no (`Locationforecast 2.0`), using NOAA airport stations only when ≤ 10 km away and ≤ 30 min old.
- **Selectable Providers & Optional WeatherAPI.com Key**: Added **Weather provider** selector and optional **WeatherAPI.com** API key support in widget settings.

## [v1.8.1](docs/releases/v1.8.1.md) — 2026-12-09
- **One-Tap In-App Updates**: Automatic update check on open, HTTPS APK download with progress, SHA-256 & package verification, and direct Android installer handoff via `FileProvider`.
- **More Accurate Weather**: Freshness-weighted NOAA station ranking, raw METAR cloud-group parsing, and automatic Open-Meteo `best_match` fallback when the nearest station is >25 km away and >45 minutes old.
- **Automatic Background Refresh**: 9-minute cache window, 30-minute launcher widget heartbeat + 15-minute WorkManager sync, online-recovery retry job, and passive OS-cached location updates.
- **Release Documentation Enforcement**: Added release notes under `docs/releases/` and configured CI to publish notes automatically via `body_path`.

## [v1.8.0](docs/releases/v1.8.0.md) — 2026-12-09
- **Dynamic Sky & Live Weather**: 4-phase real-time astronomical sky engine (Dawn, Daylight, Dusk, Night) with 21 continuous native `AnimatedVectorDrawable` scenes and sky-harmonized typography tints.
- **Expanded City Catalog & Parallel Refresh**: In-memory cached 195-city coordinate catalog with 50+ IANA aliases and bounded parallel multi-city weather refresh.
- **Companion & Update Center Polish**: Interactive Dawn/Day/Dusk/Night preview bar, highlighted theme chips, edge-to-edge Material 3 Update Center, and distinct HTTP status error handling.

## v1.7.3 — 2026-11-14
- Preferred closest fresh NOAA Aviation Weather Center station observations within 50 km and 90 minutes, with Open-Meteo fallback, launcher-safe built-in widget fonts, single-line caption, and Extra large clock spacing.

# TZ Clock v1.5.0 — 4×2 World Clock Widget

A faithful React + TypeScript web port of **TZ Clock**, the 4×2 world clock widget for Android (`dev.axels.tzclock`), upgraded to **v1.5.0 (versionCode 8)**.

## What's New in v1.5.0
- **Rotating Photo Album Clock Theme**: Select any Google Photos album or custom collection to automatically cycle through photos as the clock background at configurable intervals (5s, 10s, 15s, 30s, 1m).
- **Live Visual Weather Theme & Temperature**:
  - Live weather condition background animations (sunny rays, passing rain drops, light snowfall, clear night stars, thunderstorm effects).
  - Main clock location temperature display (`°C` / `°F` toggleable) and condition badge (`24°C · Sunny`).
  - Secondary city clocks display mini location temperature badges (e.g., `STOCKHOLM 18°`).
  - Fetches live weather from Open-Meteo API or simulates condition per location.
- **Day & Date Display**: Uppercase weekday and calendar date display (`THURSDAY · 12 NOV` or `THURSDAY · 12 NOV 2026`) with multiple format options.
- **In-Place Upgrade Compatibility**: Version 1.5.0 (`versionCode 8`) preserves signing certificate compatibility with previous v1.3.x and v1.4.x releases for seamless in-place updates.

## All Themes & Styles
1. **Midnight Glass**: Dark navy gradient (`#18223C` → `#101827`) with mint accent (`#69E5D1`).
2. **Porcelain Daylight**: Soft daylight gradient (`#F6F5F1` → `#ECEAE4`) with deep teal accent (`#087E83`).
3. **Mono Graphite**: Crisp monochromatic dark slate (`#17191D`) with pure white digits (`#F5F5F4`).
4. **Aurora Night**: Deep purple/indigo gradient (`#172449` → `#101832` → `#0C1226`) with ice blue accent (`#8CEBFF`).
5. **Warm Paper**: Cream paper finish (`#F3ECDC`) with terracotta crimson accent (`#9D4E45`).
6. **Rotating Photo Album Background**: Clock background cycles through photos from a selected Google Photos album with dimming & blur overlays.
7. **Live Visual Weather**: Dynamic background matching the location's live weather condition + temperature badge.

## Tech Stack
- React 18 + TypeScript + Vite
- Tailwind CSS
- Open-Meteo Weather API
- Lucide React icons
- JetBrains Mono & Manrope Google Fonts

## Development
```bash
npm install
npm run dev
```
Open `http://localhost:3000` to run the app.

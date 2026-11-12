# TZ Clock — React 4×2 World Clock Widget

A faithful React + TypeScript web port of the **TZ Clock** 4×2 world clock widget originally for Android.

## Features
- **Hero Display**: Large centered 24-hour local clock in JetBrains Mono with tabular figures.
- **Day & Date**: Shows uppercase weekday and calendar date (e.g. `THURSDAY · 12 NOV` or `THURSDAY · 12 NOV 2026`), configurable in widget settings.
- **Secondary City Clocks**: Four configurable secondary city clocks in a bottom row, separated by fine hairlines, with timezone and relative day indicators (+1d / -1d).
- **Themes & Visual Styles**:
  1. **Midnight Glass**: Dark navy gradient (`#18223C` → `#101827`) with mint accent (`#69E5D1`).
  2. **Porcelain Daylight**: Soft daylight gradient (`#F6F5F1` → `#ECEAE4`) with deep teal accent (`#087E83`).
  3. **Mono Graphite**: Crisp monochromatic dark slate (`#17191D`) with pure white digits (`#F5F5F4`).
  4. **Aurora Night**: Deep purple/indigo gradient (`#172449` → `#101832` → `#0C1226`) with ice blue accent (`#8CEBFF`).
  5. **Warm Paper**: Cream paper finish (`#F3ECDC`) with terracotta crimson accent (`#9D4E45`).
  6. **Photo Album Background Theme**: Applies photos directly as the background *inside* the clock widget itself, with customizable dimming (15%–80%) and blur (0–10px) overlays.
- **Google Photos Album Integration**:
  - Curated collections (*Google Earth & Landscapes*, *City Lights & Skylines*, *Aurora & Cosmic Skies*, *Minimalist & Calm*).
  - Add custom Google Photos shared album links or direct image URLs.
  - Upload local photo files directly from your device.
  - "Set on Clock" action instantly applies any photo as the clock theme background.
- **Interactive Configuration**: Tap any widget to customize the theme, select clock photo backgrounds, format day dates, pin primary timezones, or hide/show secondary city slots.

## Tech Stack
- React 18 + TypeScript + Vite
- Tailwind CSS
- Lucide React icons
- JetBrains Mono & Manrope Google Fonts

## Development
```bash
npm install
npm run dev
```
Open `http://localhost:3000` to run the app.

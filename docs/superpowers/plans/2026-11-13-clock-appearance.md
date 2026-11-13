# Main clock appearance and weather badge

Per-widget options: mainWeatherDisplay (compact default, condition, temperature, hidden), mainClockFont (jetbrains default, manrope, sans, serif), mainClockSize (normal default, small, large, extraLarge). Keep old preferences and defaults. Full weather format follows the supplied icon + temperature + (condition) reference. No simulated weather.

1. Add failing rules tests for badge modes, missing weather and validated font/size choices.
2. Add compatible options/persistence/state restoration and settings rows with native live previews.
3. Generate font/size resource layouts from the single widget template using the Android variant resource API. Native TextClocks retain independent minute updates and automatic fitting. Select bounded resource IDs, never arbitrary font paths.
4. Add Android checks for all 16 layouts, settings roundtrip, full weather text and minimum-width fitting. Run JVM tests, lint and builds; install Preview, update PR and follow clean CI. Preserve stable signing and checkout.

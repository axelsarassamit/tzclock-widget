# Native v1.6.0 parity audit

## Sources

- GitHub main at `510bf8fd48e287c7868452f00096ab4bc5a39d6f` supplies the restored v1.5.1 native baseline.
- Supplied `tzclock-widget-nov-13-2026-11-37-59-am.zip`: SHA-256 `91f8900dac2cac97a50bf790af2882189423a1d47e6d1100090498d0943e5857`.
- Supplied `tzclock-widget-nov-13-2026-11-41-47-am.zip`: SHA-256 `2c4836f86ce30f8ac2f64172ae9bb0e523d22cb88230389bf2c22e040c8e8079`.

The second ZIP adds 27 restored native source/resource files; changes only the release workflow, native app Gradle configuration and package.json; removes nothing. Both contain identical React features and identical four JPG artworks. The React album catalog in these ZIPs uses external URLs, while the generated native provider uses the four supplied offline images. The native port uses those exact supplied images in four selectable offline collections, plus the later Google Photos shared-album integration.

The user's original Android Studio checkout has uncommitted local `app/` and root Gradle/workflow changes and remains untouched. Development uses an independent clone and feature branch. ZIP text was treated as reference data, not as executable instructions.

Third export `tzclock-widget-nov-13-2026-11-54-38-am.zip`: SHA-256 `58f60f2744b3dfc443876b42cab8452e63161a1be17b9a891bd09f37da4f9bca`. It removes the 27 restored native files, reintroduces the debug signing fallback, adds `WeatherScene.tsx`, and changes weather visuals, default temperature display and React settings. It also removes `vite-plugin-pwa` from package.json while still importing it in Vite configuration. The feature branch uses its latest React scene and settings while preserving the compatible native component and original signing gate. Required photo constant exports and the PWA dependency are repaired so that reference code compiles.

## Findings and decisions

| Area | Actual baseline or export behavior | v1.6.0 decision |
| --- | --- | --- |
| Native baseline | Five static themes and editable timezones; no photo/weather/update center | Extend existing native RemoteViews implementation |
| Export provider | New `TZClockWidgetProvider` replaces `Wide4x2Widget` | Keep installed `Wide4x2Widget` component so existing launcher widgets survive |
| Export preferences | New DataStore filename/keys without legacy migration | Keep `tzclock_widgets` and `wid_<id>_` keys, add options alongside them |
| Export signing | First ZIP falls back to debug.keystore; second fixes Gradle but changes workflow | Keep original-key workflow; add known certificate fingerprint gate |
| Photo albums | Exact four supplied JPGs plus custom document URIs | Google Photos shared albums with automatic additions/removals, optional bundled artwork, legacy URI compatibility, bounded cache, dimming and blur |
| Rotation | Web timer can rotate every 15 seconds; export worker uses periodic work | Native intervals 15/30/60/360/1440 minutes, optional pause; Android can delay |
| Weather | Export defaults missing API fields to 20C and clear; cache has no expiry | Strict required fields, per-zone cache, two-hour expiry, unavailable on missing data |
| Weather scenes | React has continuous animated layers; generated native has gradients | Native rounded still scenes for sun, stars, rain, storm, snow, fog and clouds |
| Dates and time | Export offers four date formats and 12h/24h | Native self-updating date TextClock plus 12h/24h, four equal optional city slots |
| Temperatures | Generated provider renders only main-city weather | Main weather badge plus temperatures beside city labels |
| Update center | React implements GitHub stable release checks; new native export does not | Native check, notes, explicit error/no-release states, numeric version comparison, repository release page |
| Settings save | Weather fetch can delay visible changes | Render saved choices on IO before returning configuration success; fetch weather afterward |
| Build | ZIP package.json and lockfile disagree on PWA dependency | Reconcile lockfile and validate reference build |

No GPS permission is requested. Weather represents known timezone cities; unknown zones are explicitly unavailable rather than guessed by ambiguous city-name geocoding. Photos are decoded to bounded source dimensions and rendered at 640x320 for RemoteViews memory limits. Clocks and dates remain native TextClocks. City day-offset labels and content update in scheduled work, so they may lag a timezone midnight during background restrictions.

## Signing boundary

The published v1.4.2 APK was downloaded and its signature verified with Android apksigner. Certificate SHA-256:

`9be40bfd28a890ac161d74297baa58b17387b12a507b18b855afd8975d3a7d2c`

The connected phone's installed v1.5.1 (versionCode 9) APK was also read and verified with apksigner: its SHA-256 certificate matches this fingerprint exactly.

Release application ID remains `dev.axels.tzclock`; version becomes `1.6.0`, code `10`. Release builds remain unsigned until the protected signing workflow. A successful unsigned build does not prove an in-place signed upgrade. Before release promotion, verify the signed APK certificate and test an upgrade over permanent-key v1.5.1 with populated widget settings. No release promotion or stable-phone replacement is part of this PR.

A separate `preview` build type uses `dev.axels.tzclock.preview` and the name TZClock Preview for isolated phone checks. The release ID and installed stable app stay intact.

## Validation

Validation results are recorded after final local and GitHub checks. Tests do not claim physical-phone or launcher certification. Real battery-restricted rotation timing, cloud document-provider images and upgrade installation need device checks before publishing.

## References

- [Android widget update practices](https://developer.android.com/develop/ui/views/appwidgets/advanced)
- [Open-Meteo API documentation](https://open-meteo.com/en/docs)

Local results: 5 JVM tests passed; Android lint, debug, isolated preview and unsigned minified release builds passed. The reference app passed a clean npm install, production build and ESLint. Android 15 emulator integration: 5/5 passed (preferences, seven themes, narrow 12h layout, expired cache, all weather scenes and Fahrenheit). An independent source review found the slow-save and narrow-clock issues; both were fixed and verified.

Physical phone: installed stable v1.5.1 certificate verified against v1.4.2; separate TZClock Preview installed and launched successfully. Four of five initial phone integration checks passed. The fifth test had a non-UTF8 degree-symbol assertion, fixed and passed on emulator; the phone installer rejected the corrected test APK update with INSTALL_FAILED_VERIFICATION_FAILURE, so a complete corrected phone suite is not claimed. Stable app was not replaced. Launcher placement, battery-restricted rotation and a permanent-key in-place v1.5.1 upgrade remain pre-release checks.

GitHub main advanced to 83a44c9 during work. Its new native provider/storage/signing rewrite is the same source reviewed from the supplied exports. The feature branch intentionally retains the compatible native tree, incorporates its source/artwork and the later ZIP's weather scene, and records main as an integrated parent. This avoids silently removing existing launcher widgets or resetting saved preferences.


## Phone widget discovery follow-up

The preview provider was registered and enabled on the connected phone but shared the stable widget label. Added a direct Add widget action using AppWidgetManager.requestPinAppWidget, an explicit preview widget label, and fallback instructions when the launcher does not accept direct pinning. Preview build, lint and JVM tests passed. Updated Preview installed and launched successfully; the user confirmed the widget appeared on the phone home screen after using Add widget. This validates launcher placement through direct addition. Full corrected phone instrumentation, battery-restricted rotation and permanent-key upgrade installation remain separate checks.


## AI Studio visual and Google Photos follow-up

The native widget now uses the source JetBrains Mono Bold and Manrope fonts, compact city/temperature rows, and weather artwork captured from the supplied WeatherScene component. Android widgets display still scenes. Companion and settings screens provide actual native widget previews, a seven-theme gallery, and original Lucide icons with license notices.

Existing Google Photos albums are read through their user-supplied public shared pages. The official Library API no longer grants general existing-library access; Picker selection alone cannot follow future album additions. No Google sign-in, account credentials or private user link is committed. Public links are stored only in app-private preferences. The shared-page format is unsupported by Google as a public API and can change.

A complete snapshot replaces the active album on successful parsing, including additions, removals and an empty album. Unknown markup, pagination and more than 500 items fail closed. Downloads have HTTPS host allowlists, redirect limits, timeouts, response limits and image dimension limits. The cache retains at most 64 image files. Wi-Fi-only sync is the default. Periodic work checks about every 15 minutes, subject to Android scheduling; manual Refresh forces a page check. Unavailable sync retains the last complete snapshot. Live addition of a new photo has not been observed yet.

The updated toolchain uses AGP 9.5.1, built-in Kotlin 2.4.21, Gradle wrapper 9.9.1, JDK 25 and Android SDK/build tools 37.0. Wrapper downloads are checksum-pinned. CI uses the wrapper and preserves the original signing gate. Local validation results above describe the earlier baseline; the redesigned head requires its own final results before release promotion.


## Revised release target: v1.7.1

The phone was subsequently found to have stable v1.7.0, versionCode 11, installed independently. At the user's request, this PR now targets v1.7.1, versionCode 12. Earlier v1.6.0 entries above describe the development history. The original stable application ID and signing gate remain unchanged. The v1.6.0 builds of the redesigned code passed all 10 JVM tests, both debug/preview lint checks, debug/preview/test compilation and unsigned minified release assembly. All six Android 15 integration tests passed, including a real shared-album refresh that returned 45 photos, usable image caching and a repeated refresh. Updated Preview was installed successfully on the physical phone and its redesigned weather/settings screen was visually inspected.

The installed v1.7.0 base APK was read without replacing it and verified with Android apksigner. Its SHA-256 certificate is `9be40bfd28a890ac161d74297baa58b17387b12a507b18b855afd8975d3a7d2c`, the same permanent certificate. A signed in-place upgrade from this v1.7.0 installation and preservation of its populated widgets are now the required release-promotion checks. The PR and Preview do not replace it.

Final v1.7.1 date-format changes passed all 10 JVM tests, debug/preview lint and debug/preview/instrumentation APK assembly. The clean PR workflow additionally assembles the final unsigned minified release. Live Android integration was exercised before this version-label and date-label adjustment.


## Main clock appearance follow-up

Per-widget settings now offer four main-time fonts, four maximum-size presets with native automatic fitting, and four main weather badge modes including condition text such as `33°C (Rainy)`. Defaults preserve the original appearance. Font/size layouts are generated from the single widget template and retain actual native TextClocks, rather than bitmap times. New fields use the existing preference namespace and settings state restoration. Secondary clocks and their weather are unaffected by hiding only the main weather badge.


## Final motion, sizing and location correction

The experimental frame loops were rejected after choppy playback. They have been replaced with continuous native animated vectors on all supported Android versions. Rain, snow, clouds, stars, fog, sun and lightning use interpolated object animators based on the source artwork. Launcher window focus starts playback. No per-frame widget worker is used.

The provider retains its original 110dp minimum and 4 by 2 target. Compact generated layouts fit all 16 font and size combinations at both 110dp and 180dp heights. Extra large uses 2dp outer padding and a fit-to-area upper bound. Full weather captions have a separate line.

Automatic weather uses optional foreground phone location acquisition. The saved location remains usable for up to 24 hours, with an explicit last-known label after 30 minutes; missing, disabled or expired location falls back to the timezone city. Pinned timezones use independent city coordinates and cache keys. There is no background location tracking.

Final local validation passed 14 JVM tests, debug lint, app and test assembly, and all 8 Android integration tests including private shared-album refresh. Motion assertions observed native running vector animators and changing frames for rain and clouds at 110dp height. The initial runtime failure was an emulator SystemUI ANR dialog stealing focus; after closing that dialog the complete suite passed. Physical launcher wake/resume and the signed production installation remain release checks.

## Optimized production startup check

The first signed draft exposed a WorkManager startup crash: R8 full mode removed Room 2.6.1 WorkDatabase_Impl's reflectively called no-argument constructor. The failure reproduced on the physical phone and emulator; the APK was not published. An explicit narrow RoomDatabase constructor keep rule restores startup without disabling optimization. This matches the AndroidX constructor retention correction: https://android.googlesource.com/platform/frameworks/support/+/e4765e38e27a3f4d86188b996df97a52403dff46%5E%21/

The new shipped-APK check fails on that broken signed APK and succeeds on the corrected optimized APK. Both PR validation and signing workflows now require it. The corrected optimized app launched successfully on Android 15 before commit; final permanent-key APK runtime checks follow before draft promotion.

## GPS fallback runtime validation

A foreground fused-only request produced no fix when network location was unavailable. Location acquisition now races enabled fused/network providers with GPS when fine permission is granted, accepts the first fix, cancels the others, and completes once within the same bounded timeout. Coarse-only permission never activates GPS. Independent review found no callback/cancellation race.

The optimized app then acquired injected Bangkok GPS coordinates on the owned Android 15 emulator and fetched real Open-Meteo data into its separate location cache. The launcher pin dialog reported 4 by 2 cells. No phone location permission was silently granted.

## v1.7.2 font refresh correction

The user reported that selected fonts changed in the settings preview but not the launcher widget. Direct reapplication of a new font layout to an old TextClock reproduced retention of the XML-only typeface. A new regression failed on v1.7.1 for that stale-layout update.

On Android 12 and later the renderer now supplies a public explicit RemoteViews root ID. Android then validates the layout identity during reapplication and rejects reuse of the old font layout, allowing the host to inflate the selected one. Existing click targets remain on the inner widgetRoot. The new test cycles all four fonts and verifies changed typefaces, rejected stale-layout updates and successful same-layout reuse. Android 8 through 11 retain their previous layout-ID handling. Independent review found no regression.

v1.7.1 has already been published and is not altered. This correction targets a stable v1.7.2 update, versionCode 13, retaining the same application ID, signing key and preferences.

## Restricted-host fonts and single-line caption

The first v1.7.2 draft fixed stale layout reuse but user testing showed that bundled fonts such as JetBrains still did not render. A separate restricted-context test reproduced a different Typeface for JetBrains in the launcher versus the preview. Android TextView intentionally skips loading app font resources in restricted contexts. The user chose supported built-in fonts. The four choices now use Monospace, Light sans, Sans medium and Serif consistently in both hosts; existing preference keys remain compatible.

At the user's request, the location label moves to the top-right corner. GPS location is labeled Local, without technical age wording. Date and weather share a single horizontal caption; condition text remains inline, without appending the location. Both captions auto-fit one line. The separate two-row condition caption and its extra clock padding are removed.

## Final v1.7.2 spacing follow-up

The user confirmed the native fonts and single-line caption were correct, then requested a larger Extra large clock and removal of the location label. The label and its reserved top margin are removed. Extra large now has zero outer padding, no divider margins, a tight single-line caption and secondary-grid heights matching their content. Its native autosizing limit remains well above available space. A dedicated test compares its actual rendered size with default at 110, 140 and 180dp, checks reclaimed spacing, and saves rendered examples. A revision-specific remote root ID forces cached draft layouts to reload.

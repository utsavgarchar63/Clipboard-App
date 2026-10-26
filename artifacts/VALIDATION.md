# Validation — 26 October 2026

## Recovered client, build 97

`LumaKeyboard-build97-preview.apk` is package `com.lumakeys.android.restored`,
version `2.5.5-luma.1` (97), min SDK 26, target SDK 36, with ARMv7 and ARM64 libraries.
Its persistent local signature and 16 KB ZIP-alignment check pass. Payload hashes
match the device-tested APK after excluding signing metadata.

[Run 40318891326](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40318891326) passes the named device suite:

- Eight screen openings and nine actual key-touch cases.
- Home/Themes catalogs with real artwork; all four DIY tabs contain data.
- Six real theme thumbnail taps across online/offline modes, with the loader gone.
- Four Store tabs in both modes: Sticker, Insta Fonts, Text Arts and Kaomoji.
- Actual public theme download/extraction, Apply, typing and deletion.
- Original DIY Save, saved-theme selection, typing and deletion.
- Sticker detail with 18 actual first-pack previews and free Unlock/download/Room registration.
- Original Composer UI, selected-text transfer, bounded unavailable-provider state,
  Back restoration, disabled password control and actual password typing afterward.
- Clipboard off → explicit Turn On, copied-text chip paste, history reopen/row paste;
  an actual visible Emoji cell inserts its source Unicode into the external editor.
- No client crash-buffer entries during this run.

The APK includes 796 catalog images and 229 real free-pack previews. These are
previews, not entitlements or invented server results. Package downloads still
need the specifically allowed public asset host. AI generation is unconfigured
and unverified. Full feature/UI parity and every lifecycle path are not certified.

The process runs through ARM translation on a fresh API 30 x86_64 emulator with
4 KB pages. Physical ARM64 and 16 KB runtime checks remain separate. The draft
AAB passes bundletool/JAR checks and requests 16 KB native ZIP alignment; no Play
upload or release acceptance is claimed.

## Earlier independent MVP

The original Android MVP compiles successfully using Android Gradle Plugin 8.13.2, Gradle 8.13, JDK 21, and SDK 36. It supports Android API 26 and newer.

- `assembleDebug`: passed.
- `assembleDebugAndroidTest`: passed.
- `testDebugUnitTest`: nine tests passed, no failures or skipped tests.
- `lintDebug`: passed with zero errors and zero warnings.
- APK metadata confirms `com.lumakeys.android`, version `0.1.0`, min SDK 26, target SDK 36, and only the vibration permission.
- The generated debug APK's v2 signature was verified using `apksigner`.

The earlier MVP's [separate Android 15 run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/39932816542) passed its ten device checks. That evidence belongs to `com.lumakeys.android`, not the recovered client above.

The custom instrumentation runner is included in a separate test APK. Its ten checks cover bounded private photo import, styled insertion, Unicode deletion, selected text, password and email restrictions, number entry, and emoji insertion against actual keyboard keys. The QA script also captures Themes, Studio, Styles, Settings, and the actual IME.

This is a development MVP. Physical-device, landscape, accessibility, additional languages, and release distribution testing remain future work.

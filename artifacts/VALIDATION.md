# Validation — 24 October 2026

## Current recovered client

Install `LumaKeyboard-fixed-preview.apk` (`com.lumakeys.android.restored`). It uses
the recovered 2.5.5 UI/engine and the persistent local upload certificate. The
same certificate signed the previous local `LumaKeyboard-restored-release.apk`.
Application payload hashes are unchanged from the CI candidate after signing.

[Device run 40086865185](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40086865185)
passed on a fresh API 30 emulator:

- Eight screen openings; Home has 11 sections and Themes has 229 records with real previews.
- Four visible DIY tabs contain data; bundled key/font files and preview artwork load.
- Actual public theme metadata, download, encrypted package extraction, Apply and key typing/deletion pass.
- The original DIY Save button persists/selects a usable theme; the saved keyboard types and deletes.
- Nine actual source-key touch checks pass, covering ordinary, selected, password, numeric and phone text plus Unicode deletion.
- Luma Classic is extracted/selected and the app's actual input-method window is visible.
- Client crash log is empty during this run.

The process runs as ARM64 through the x86_64 emulator's ARM translation, with
4 KB pages. Physical ARM64, 16 KB runtime, all languages, editors, lifecycle paths
and complete feature/UI parity are not certified by these checks.

The signed draft AAB passes bundletool structural validation and JAR signature
verification, and requests 16 KB native ZIP alignment. The installable APK passes
`zipalign -c -P 16 4` and signature verification. These are separate from Play
acceptance. Owned AI/GIF/account/billing integrations and Play Console access are
unavailable; no Play upload has occurred. There is no zero-bug guarantee.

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

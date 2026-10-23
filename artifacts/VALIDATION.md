# Validation — 23 October 2026

The original Android MVP compiles successfully using Android Gradle Plugin 8.13.2, Gradle 8.13, JDK 21, and SDK 36. It supports Android API 26 and newer.

- `assembleDebug`: passed.
- `assembleDebugAndroidTest`: passed.
- `testDebugUnitTest`: nine tests passed, no failures or skipped tests.
- `lintDebug`: passed with zero errors and zero warnings.
- APK metadata confirms `com.lumakeys.android`, version `0.1.0`, min SDK 26, target SDK 36, and only the vibration permission.
- The generated debug APK's v2 signature was verified using `apksigner`.

Local runtime testing is blocked by emulator startup and available disk capacity. A clean Android 15 emulator check has been added to GitHub Actions; its results are pending. Device behavior and screenshots are not yet claimed as verified.

The custom instrumentation runner is included in a separate test APK. Its ten checks cover bounded private photo import, styled insertion, Unicode deletion, selected text, password and email restrictions, number entry, and emoji insertion against actual keyboard keys. The QA script also captures Themes, Studio, Styles, Settings, and the actual IME.

This is a development MVP. Physical-device, landscape, accessibility, additional languages, and release distribution testing remain future work.

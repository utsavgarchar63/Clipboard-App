# Earlier independent MVP

This archived module is not the active recovered-client app. Its build and privacy
statements below apply only to the old `com.lumakeys.android` package.


The root `app` module is an independently written native keyboard and companion
theme studio. It implements the offline foundation described below. Running
that module in Android Studio opens the earlier design.

## Implemented

- English QWERTY with shift, double-tap caps lock, symbols, editor actions, and hold-to-delete.
- Number, phone, and date/time field layouts; native input method switching by holding space.
- Unicode emoji panel and five text styles: Original, Bold, Italic, Monospace, Fullwidth.
- Six original themes, persistent selection, and a live palette-based keyboard preview.
- Photo backgrounds through the Android document picker, bounded image decoding, private file storage, center-to-fill rendering, and adjustable shade.
- Enable/select setup, typing playground, haptic and sound preferences.
- Plain text in password, email, URL, and numeric fields. Typed text is never saved by the app.

The app requests vibration permission and has no Internet permission. Settings and the selected photo remain on the device; backups and device transfer are excluded. The typing playground does not save its field contents.

## Run

Open this folder in Android Studio, let Gradle sync, and run `app`. Requirements: JDK 17 or newer, Android SDK platform 36, and Gradle 8.13. The pinned Android Gradle plugin is 8.13.2.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest lintDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. A ready-to-install copy is delivered in `artifacts/LumaKeys-0.1.0-debug.apk` after validation. It is a development build signed with a debug key, not a store release.

On your Android device, install the APK, open **Luma Keys**, tap **1. Enable**, enable Luma Keys in Android's input settings, then tap **2. Choose Luma**. Use **Try it** to open the typing playground. Android controls the keyboard permission and input selection screens.

## Project map

| Code | Responsibility |
|---|---|
| `MainActivity` | Themes, Studio, Styles, Settings, enable/select workflow |
| `SandboxActivity` | In-memory playground for text, email, password, and number fields |
| `LumaInputMethodService` | Android editor integration and grapheme-aware deletion |
| `KeyboardPanel` | Accessible native key views, layouts, shift, emoji, style controls |
| `ThemeSpec`, `ThemeBackground`, `KeyboardPreview` | Original palettes and rendering |
| `Prefs`, `PhotoStore` | Settings and bounded photo import into private storage |
| `TextStyles`, `EditorPolicy` | Unicode transformations and field restrictions |

## Validation

Unit tests cover Unicode transformations, unsupported-character preservation, password variants, email/URL restrictions, and field selection. The dependency-free `SmokeInstrumentation` exercises the installed IME using accessibility clicks on an isolated emulator, including supplementary characters, ZWJ emoji, combining marks, selected-text replacement, passwords, email, numbers, and emoji insertion.

```powershell
.\gradlew.bat assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# Only on a dedicated test emulator:
adb shell ime enable com.lumakeys.android/.LumaInputMethodService
adb shell ime set com.lumakeys.android/.LumaInputMethodService
adb shell am instrument -w com.lumakeys.android.test/com.lumakeys.android.SmokeInstrumentation
# Or run installation, all ten device checks, and screenshots together:
python scripts/run_device_tests.py --serial emulator-5554
```

See `artifacts/VALIDATION.md` for the actual checks and results from this delivery. The test runner is present only in the separate test APK.

The GitHub Actions workflow builds the APK, runs unit tests and lint, then exercises the installed keyboard on an Android 15 emulator. It uploads the debug APK, reports, and five actual app screenshots as a workflow artifact. Third-party actions are pinned to commit hashes. CI results are recorded separately from local build results.

## Scope of this edition

This is a working offline MVP, not full parity with FotoAI. Prediction, autocorrection, swipe typing, additional language dictionaries, GIF search, downloadable sticker/theme catalogs, AI translation/avatars, accounts, billing, and publishing remain future work. Photo positioning currently uses center-to-fill rather than a crop editor. Styled Unicode characters may render differently in receiving apps. Accessibility uses native keys, but comprehensive TalkBack, switch-access, landscape, and physical-device testing remain release work.

For online features, implement an owned backend and provider integrations. The local reverse engineering workspace is intentionally kept outside this repository.

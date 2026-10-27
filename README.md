# Luma Keyboard

**Install the recovered-client APK named in [the current delivery](artifacts/DELIVERY.md).**
Its package is `com.lumakeys.android.restored`. The small root `app-debug.apk` and
`LumaKeys-0.1.0-debug.apk` are the earlier MVP, with a different UI and feature set.
The MVP workflow is manual and its artifacts are explicitly marked `LEGACY-MVP`.

Android app work for the `Clipboard-App` repository. The current target is the
authorized reference client's UI and features, plus a complete bundled keyboard
template. The earlier independently written Gradle app below is a development
control; it is not the reference-parity implementation.

## Active recovered client

Use [`restored-client/`](restored-client/README.md). Its reproducible build recipe
uses the supplied 2.5.5 smali, XML, artwork, layouts, dictionaries, and feature
routing under the separate package `com.lumakeys.android.restored`. It preserves
the local reference workspace. The encrypted Actions fixture is authenticated
before decoding; original SDK configuration is not committed as plaintext.

The reconstruction now includes **Luma Classic**, a complete 82-file template
using the real engine's archive format. It retains the reference default
appearance, supplies portrait and landscape key assets, and corrects three
asset mappings. Home, Themes and DIY use the recovered bundled catalog loaders.
Theme details resolve the selected bundled record. Public theme and DIY packages
download from the original asset host through the retained download/extraction
pipeline; private backend services require owned replacements.

The manual **Rebuild recovered client** workflow produces the installable
research APK, template/caching receipts, and device evidence. Checks cover
eight screen openings, Home/Themes populated adapters and real theme thumbnails,
all four visible DIY tabs, selected template files, the visible input method,
nine actual key-touch cases, public theme download/Apply/typing and DIY Save/typing. Only completed checks
count as passing; see [`reference/PARITY.md`](reference/PARITY.md) for remaining
feature acceptance work. A successful build alone is not full functionality.

This candidate permits HTTPS public assets from `s3.growsolutions.tech` and blocks
other inherited OkHttp hosts. It includes the supplied ARMv7 native
libraries and verified ARM64 counterparts from the same signed client version;
Physical ARM64/16 KB runtime acceptance remains pending. AI, GIF services, accounts, billing, remote catalog updates and
Play publishing still require owned integrations and release verification.
Listing copy and graphics in [`store/`](store/ASO_RESEARCH.md) remain drafts.

Current local delivery: `artifacts/LumaKeyboard-build97-preview.apk` (version 97).
The matching signed draft is `artifacts/LumaKeyboard-build97-DRAFT.aab`; it is not
ready for Play upload. [Device evidence](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40318891326) and
[`artifacts/VALIDATION.md`](artifacts/VALIDATION.md) cover actual online/offline
thumbnail taps, four Store tabs, theme/DIY application, Sticker installation,
Clipboard paste, Emoji insertion and original Composer UI/password safeguards.
Actual AI generation and owned service integrations remain unavailable.

## Earlier native development control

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

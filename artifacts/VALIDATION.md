# Validation — 5 November 2026

## Recovered client build 107

Package `com.lumakeys.android.restored`, version `2.5.5-luma.11` (107).
[Passing run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/41966022343); detailed results in `build107-ai-r1-evidence/summary.json`.
The persistent signature, native ZIP alignment and draft bundle structure pass.
Device-tested and delivered application payload hashes are identical.

- Both My Themes previews match bundled pixels; two 82-file packs pass offline
  Apply, selection, real key typing and deletion.
- Online/offline Premium shows 24 records, including 20 newly free licensed designs;
  real Happy Easter download/extraction, Apply and typing pass.
- Composer input/delete leaves the recipient unchanged; Back/password restart and
  Hindi/Arabic labels retaining canonical wire options pass.
- GIF internal search input/delete, Emoji Unicode insertion/fallback, Clipboard
  enable/chip/history, fonts/persistence/password/Default pass.
- Eight source screens, nine key cases, Home/Themes, all four Store tabs,
  DIY Save/Apply, original theme download/Apply, Sticker installation,
  Search/Clear/tag navigation and Kaomoji/Text Art insertion pass.
- Nine-screen visible text branding and About version checks pass. Ten known
  reference loading/default images were replaced by neutral vectors.
- Client crash record is empty for this run; this is not a zero-bug guarantee.

The APK contains 231 themes (229 recovered plus two owned), 796 recovered catalog
previews, 229 Sticker previews and two owned previews. Generated preview renders
are separate from actual Android captures. AI generation and live GIF results
remain unconfigured. The API 30 x86_64 emulator uses ARM translation and 4 KB pages;
physical ARM64/16 KB runtime and full parity remain unverified. The AAB/store kit
are drafts, and no Play upload or acceptance is claimed.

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

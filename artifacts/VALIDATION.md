# Validation — 5 November 2026

## Recovered client build 109

Package `com.lumakeys.android.restored`, version `2.5.5-luma.13` (109).
[Passing run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42007094571); detailed results in `build109-evidence/summary.json`.
Signature, 16 KB native ZIP alignment and draft bundle structure pass.
Device-tested and delivered application payload hashes are identical.

- Ten exact My Themes preview matches and ten offline Apply/type/delete flows pass.
- Each native theme pack contains 82 CRC-verified files. Catalog totals are 239
  themes (229 recovered + ten owned), 796 catalog previews, 229 Sticker previews
  and ten owned previews. Three light styles use dark text and native glyphs.
- Both connectivity modes show the 24-entry free collection; licensed download,
  extraction, Apply and typing pass. Twenty licensed packages have integrity audits.
- Composer input/delete, saved draft/error recovery, localized wire options and
  explicit Insert pass. Sixteen injected Android transport cases and eight backend
  contract tests pass; these tests do not call a live provider.
- GIF search typing, Emoji fallback/insertion, clipboard enable/chip/history,
  fonts/persistence/password/Default, Search, Kaomoji/Text Art, DIY, theme and
  Sticker routes pass. Nine-screen text branding and About identity pass.
- Client crash record is empty for this scoped run; this is not a zero-bug guarantee.

Generated previews are layout renders; Android captures are separately identified.
AI generation and live GIF results remain unconfigured. The API 30 x86_64 emulator
uses ARM translation and 4 KB pages. Physical ARM64/16 KB runtime, complete parity
and Play acceptance remain unverified. No upload has occurred.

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

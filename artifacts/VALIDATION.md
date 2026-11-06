# Validation — 6 November 2026

## Recovered client build 110

Package `com.lumakeys.android.restored`, version `2.5.5-luma.14` (110).
[Full suite](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42162003417) and [lifecycle/typing stress](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42165372646) pass.
Detailed results are in `build110-evidence/`. Device-tested and delivered
application payload hashes match. Persistent signature, native ZIP alignment
and draft bundle structural checks pass.

- Twelve exact preview matches and twelve offline Apply/type/delete flows pass.
- All 72 actual native toolbar icon renders pass the 4.5:1 contrast threshold.
- Eight native detach/reattach cycles, 32 rapid typing/delete cycles and 1,280
  physical key taps pass. Baseline 109 reproduces the preview ownership exception.
- The named keyboard, catalog, DIY, Store, licensed theme, Sticker, Emoji,
  clipboard, font, Search, Kaomoji/Text Art and internal Composer/GIF checks pass.
- Nine screen branding checks, About identity and 16 injected AI cases pass.
- Catalog totals are 241 themes (229 + twelve owned) and 1,037 cached images.
- Client crash buffers are empty for the accepted scoped runs.

The user's phone stack trace is unavailable. No zero-bug/full-parity guarantee,
physical ARM64/16 KB acceptance, live AI/GIF results or Play acceptance is claimed.
Generated layout previews are distinct from actual Android screenshots.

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

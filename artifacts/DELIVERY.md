# Luma Keyboard build 110

Install **LumaKeyboard-build110-preview.apk**, package `com.lumakeys.android.restored`,
version **2.5.5-luma.14 (110)**. Its persistent signer matches builds 97–109.
Enable/select Luma Keyboard in Android's keyboard picker. The old Luma Keys MVP
is a separate app.

## Keyboard stability

The recovered native key view added its drawing-preview overlay unconditionally
on attach, while detach only emptied the overlay's children. A valid reattachment
of the same native view reproduced the existing-parent IllegalStateException in
[baseline build 109](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42161505640).
The owned patch removes old overlay ownership and makes attachment idempotent.
It preserves key-preview cleanup and does not catch/suppress keyboard exceptions.

[Fixed-build stability run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42165372646) passes eight real native reattachments
with typing/delete, then 32 rapid typing/delete cycles across normal, email,
password and numeric editors, eight activity instances and repeated hide/reopen.
The rapid burst check sends 1,280 physical key taps. Its input is synthetic only.
No client crash was observed in this run. The user's exact phone stack trace,
device model and Android version remain unavailable; this is a demonstrated
native lifecycle repair, not a guarantee that every phone-specific crash is fixed.

An incomplete 720-second stress attempt is preserved as `IME_STRESS_TIMEOUT_110.json`.
It reached 31 complete cycles and 1,246 taps before the harness deadline terminated
instrumentation. The accepted run allows 1,080 seconds for the same 32-cycle test;
all key, reopen, lifecycle and crash assertions remain in place.

## Twelve ready themes

Open **Themes → My Themes**. New **Web Circuit** and **Web Noir** are first in the
collection. Their native key assets add glossy gradients, double bevels and
corner-web engraving, with separate pressed/action states. The previous ten
styles remain available: Golden Claw, Web Weaver, Cyber Matrix, Cosmic Nebula,
Emerald Aurora, Sakura Silk, Sunset Glass, Kawaii Clouds, Moonlit Peaks and Ocean Reef.
There are nine dark and three light styles. Each complete native pack has 82
files, both orientations, model, font, icons, sound and state artwork.

All twelve exact preview matches and offline original Apply/type/delete flows
pass. All 72 rendered toolbar icons pass the 4.5:1 contrast check. New key designs
and the three light toolbars were reviewed in actual Android screenshots.
Saved DIY themes are retained.

Two new abstract web wallpapers were generated with the built-in `image_gen` tool.
Their untouched PNGs are in `restored-client/themes/my-themes/artwork/`; exact
prompts and the character-art tool rejection are recorded in
`GENERATION-WEB-2026-11-06.json`. A Spider-Man character illustration was rejected
by the tool, so no character image was generated or substituted. Older art has
per-asset provenance in the other GENERATION JSON files. The native font/glyph/
template uses the user's authorized recovered baseline. See
`../reference/THEME_COMPETITOR_REVIEW_2026-11-06.md` for competitor download/review scope.
No competitor artwork or code is copied into the new packs. Catalog preview JPGs
are native UI layout renders; listing screenshots are actual Android captures.
This is a ready-theme collection, without an in-app image-generation service.

## Verified scope and files

[Full source-client suite](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42162003417) passes the named core keyboard, My Themes,
24 free collection records (20 newly free licensed designs), licensed theme
download/Apply, DIY Save/Apply, Sticker installation, Emoji/clipboard, source fonts,
Search, Kaomoji/Text Art, Composer/GIF internal typing and nine-screen text branding
checks. Sixteen injected Android AI transport cases pass. Tested and delivered
application payload hashes are identical; only signing differs.

- `LumaKeyboard-build110-preview.apk`: signed installable APK.
- `LumaKeyboard-build110-themes.zip`: twelve tested packs/previews, original PNGs,
  manifests, key renderer, contrast audit and all available prompt/provenance sets.
- `LumaKeyboard-build110-DRAFT.aab`: signed, structurally validated draft bundle.
- `LumaKeyboard-build110-store-DRAFT.zip`: listing, icon, banner, eight actual
  screenshots, ASO research and readiness notes.
- `build110-evidence/`: core, lifecycle, rapid typing and payload evidence.
- `.restored-work/client-build110/`: local Apktool reconstruction; named patches,
  manifest, 1,037 cached images and separately compiled Java match the CI source.

Tests use an API 30 emulator with ARM translation and 4 KB pages. Physical
ARM64/16 KB runtime and complete editor/language/lifecycle coverage remain unverified.
AI endpoint and live GIF provider remain unconfigured. Eight earlier backend
contract tests use injected transport, not a live provider. SDK/rights review,
support/privacy details and Play setup remain outstanding. AAB/store files are
drafts and no Play upload occurred. Credentials are excluded from Git/exports.

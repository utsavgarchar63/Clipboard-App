# Luma Keyboard build 109

Install **LumaKeyboard-build109-preview.apk**, package `com.lumakeys.android.restored`,
version **2.5.5-luma.13 (109)**. The persistent signer matches build 97.
Enable and select **Luma Keyboard** in Android's keyboard picker after installing.
The old Luma Keys MVP is a separate application.

## Ten ready themes

Open **Themes → My Themes**: Golden Claw, Web Weaver, Cyber Matrix, Cosmic Nebula, Emerald Aurora, Sakura Silk, Sunset Glass, Kawaii Clouds, Moonlit Peaks, Ocean Reef.
Eight designs were added to the previous two-theme collection. Three are light
and seven are dark, with distinct key shapes, palettes and press states.
Each complete 82-file pack includes portrait/landscape artwork, keys, model, font,
toolbar glyphs and sound. All ten install from bundled APK assets, open through
the original detail/Apply route, and pass offline selection, typing and deletion.
All 60 native toolbar icons pass the rendered 4.5:1 contrast check; the three
light themes also passed manual Android screenshot review after their toolbar fix.
All ten preview bitmaps match the exact bundled images. User DIY themes are retained.

Five new backgrounds (Sakura, Sunset, Kawaii, Moonlit and Ocean) were generated
with the built-in `image_gen` tool. Untouched PNGs and per-asset prompts are in
`restored-client/themes/my-themes/artwork/` and the three `GENERATION*.json` files.
Cosmic/Aurora use pre-existing workspace art with limited historical provenance;
this is recorded explicitly. Original style art adds no third-party character
images or logos. The native font/glyph/template uses the user's authorized
recovered baseline. See `../reference/THEME_STYLE_REVIEW.md` and the static contrast
audit. Preview JPGs are layout renders; store screenshots are actual Android captures.
The collection does not add an in-app image-generation service.

## Verification and files

[Passing API 30 emulator run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42007094571) covers all ten owned theme flows, 24 free
Premium collection records, real licensed theme download/Apply, Composer and GIF
search typing, fonts, Emoji, clipboard, Search, Kaomoji/Text Art, DIY, Sticker
installation, nine-screen text branding and About identity. No client crash was
observed during this suite. This does not certify every screen or zero bugs.

- `LumaKeyboard-build109-preview.apk`: signed installable APK, ~189 MB decimal.
- `LumaKeyboard-build109-DRAFT.aab`: signed, structurally validated draft bundle.
- `LumaKeyboard-build109-themes.zip`: all ten tested packs/previews, original art,
  palette manifest, contrast audit and prompt/provenance records.
- `LumaKeyboard-build109-store-DRAFT.zip`: listing, ASO research, icon, banner,
  eight actual app screenshots and readiness notes.
- `build109-evidence/`: named device checks, hashes and payload equivalence.
- `.restored-work/client-build109/`: local Apktool reconstruction; 44 named patches,
  manifest and 1,035 cached image files match the CI candidate. Bootstrap Java is
  compiled separately from `restored-client/bootstrap/`.

The tested and delivered application payload hashes match; only signing differs.
Sixteen Android AI transport fixtures and eight backend contract tests pass, and
original error recovery/Insert are verified with test transport. The AI endpoint
remains empty; live text generation and GIF provider results need owned service
configuration. Physical ARM64/16 KB runtime, full parity, SDK/rights review and
Play listing setup remain unverified. AAB and store kit remain drafts; no Play
upload occurred. Credentials are excluded. See `../reference/DATA_SETUP_HI.md`.

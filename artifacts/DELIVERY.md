# Luma Keyboard build 107 AI-r1

Install **LumaKeyboard-build107-ai-r1-preview.apk**, package `com.lumakeys.android.restored`,
version **2.5.5-luma.11 (107)**. It has the same persistent local signer as build 97.
Enable and select **Luma Keyboard** in Android's keyboard picker after installing.
The old **Luma Keys** MVP is a different application.

## AI Generate

Composer error recovery and original Insert are verified with test transport.
Service setup/access/quota/timeout/invalid/blocked/incomplete errors have distinct
safe messages; Edit draft preserves input and rejected insertion keeps the result.
Sixteen Android transport fixture cases and eight backend tests pass.
`build107-ai-r1-evidence/restored-ime-setup.txt` records explicit Luma selection
on the disposable emulator; it does not certify onboarding gestures. These tests
do not call a provider. The app still has an empty AI endpoint and cannot generate
live text until the owner supplies an authorized backend/provider account. No
reference account credential is reused. See `../reference/AI_GENERATE_STATUS.md`.

## Two ready themes

Open **Themes → My Themes**. **Golden Claw** and **Web Weaver** include complete
portrait/landscape keys, backgrounds, font, toolbar glyphs and source-format model.
Both 82-file packs are bundled in the APK and work offline. Actual preview pixels,
original Apply, selection, typing and deletion passed for each theme.
Saved DIY themes are retained. Backgrounds were created with the built-in
`image_gen` tool; these are original abstract designs without Marvel characters or
logos. Exact prompts and untouched PNGs are in
`restored-client/themes/my-themes/GENERATION.json` and `artwork/`.
This implements two ready themes; it does not add in-app image generation.

## Verification and files

[Passing device run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/41966022343) covers My Themes, 24 free Premium collection records
(including 20 newly free licensed designs), real licensed theme download/Apply,
Composer typing/delete and localized request options, GIF search typing, fonts,
Emoji, clipboard, Kaomoji/Text Art, local Search, DIY and original theme routes.
Nine screen text-branding checks and About identity pass. Ten known reference
loading/default designs use neutral keyboard vectors. This is a scoped API 30
emulator test; it does not certify all app screens or zero bugs.

- `LumaKeyboard-build107-ai-r1-preview.apk`: signed installable app, ~181 MB decimal.
- `LumaKeyboard-build107-ai-r1-DRAFT.aab`: signed, structurally validated draft bundle.
- `LumaKeyboard-build107-ai-r1-store-DRAFT.zip`: listing, ASO research, icon, banner,
  eight actual app screenshots and setup/readiness notes.
- `build107-ai-r1-evidence/`: machine-readable acceptance and delivery payload evidence.
- `LumaKeyboard-build107-ai-r1-themes.zip`: exact two theme packs from this APK, original generated PNGs, previews and prompts.
- `build107-ai-r1-themes.json`: archive checksum and packaging receipt.
- `.restored-work/client-build107/`: locally reconstructed smali/resources;
  44 named patches, manifest and 1,027 cached images match CI.
  `SOURCE_SYNC.json` records the match. Bootstrap Java compiles separately from
  `restored-client/bootstrap/`. This is an Apktool reconstruction. Older generated copies 98–104 and 106
  are preserved under `D:/Luma-generated-build-backups/` after the workspace disk filled.

The tested and delivered app payload hashes match; only the signature differs.
No client crash was observed in this run. AI generation/translation and live GIF
results still need owned provider configuration. Physical ARM64/16 KB runtime,
full editor/language/lifecycle coverage, SDK review and Play release setup remain.
No Play upload has occurred. Credentials are excluded from Git and store exports.
[Data setup guide](../reference/DATA_SETUP_HI.md) explains where services/data come from.

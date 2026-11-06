# My Themes

Twelve bundled, free Luma Keyboard designs: Web Circuit, Web Noir, Golden Claw, Web Weaver, Cyber Matrix,
Cosmic Nebula, Emerald Aurora, Sakura Silk, Sunset Glass, Kawaii Clouds, Moonlit Peaks and Ocean Reef. Nine dark styles and
three light styles have separate palettes, key silhouettes and press states.
Find them under **Themes → My Themes**.
The packs install from APK assets into the app's private OwnedThemes directory;
the original downloaded-theme database, detail screen, Apply action and keyboard
engine select them. Internet access and subscription status are unnecessary.
Existing user-created DIY themes are preserved.

The collection includes backgrounds generated with the built-in `image_gen` tool. Per-asset prompts
and provenance are in [GENERATION.json](GENERATION.json) and
[GENERATION-2026-11-05.json](GENERATION-2026-11-05.json) and
[GENERATION-EXTRA-2026-11-05.json](GENERATION-EXTRA-2026-11-05.json) and
[GENERATION-WEB-2026-11-06.json](GENERATION-WEB-2026-11-06.json); untouched PNG originals
are in `artwork/`. These are original theme styles with no added third-party character art or logos.

Each `packs/*.zip` contains all 82 source-format files, including portrait and
landscape key states, model, font, toolbar glyphs and sound. The font, glyphs and
engine template come from the user's authorized recovered baseline; the generated
wallpaper and theme colors are new. This directory does not grant separate rights
to third-party baseline material.

`build.py` exports production wallpapers and renders the keyboard's code-native
keys and preview layout. It does not paint character art. Rebuild with Pillow:

```powershell
python restored-client/themes/my-themes/build.py --source .restored-work/client/assets/DefaultTheme/Default.zip
```

`themes.json` pins asset sizes and SHA-256 values. `owned_themes.py` validates ZIP
paths, CRCs, all entries and active model references before packaging. Runtime
installation verifies the checksum, bounds extraction and registers the pack
through the source Room DAO. QA requires real previews and offline
Apply/type/delete flows. The generated JPG previews are layout renders; actual
Android screenshots and runtime acceptance reports are exported separately.

Web Circuit and Web Noir use glossy gradient key caps, double bevels, corner web
engraving and separate normal/pressed/action states. These are native button
assets, independent of the generated wallpaper; older styles are retained.

This adds twelve ready themes; it does not add an in-app image-generation service.

[Reference format/style review](../../../reference/THEME_STYLE_REVIEW.md) and
[contrast audit](STYLE_AUDIT.json) explain the design and static validation.

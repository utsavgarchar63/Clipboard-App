# My Themes

Two bundled, free Luma Keyboard designs: **Golden Claw** (navy and gold) and
**Web Weaver** (navy, crimson and blue). Find them under **Themes → My Themes**.
The packs install from APK assets into the app's private OwnedThemes directory;
the original downloaded-theme database, detail screen, Apply action and keyboard
engine select them. Internet access and subscription status are unnecessary.
Existing user-created DIY themes are preserved.

The backgrounds were generated with the built-in `image_gen` tool. Exact prompts
and provenance are in [GENERATION.json](GENERATION.json); untouched PNG originals
are in `artwork/`. These are original abstract designs with no Marvel characters,
logos or likenesses. They are not licensed Marvel merchandise.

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
through the source Room DAO. QA requires both real previews and both offline
Apply/type/delete flows. The generated JPG previews are layout renders; actual
Android screenshots and runtime acceptance reports are exported separately.

This adds two ready themes; it does not add an in-app image-generation service.

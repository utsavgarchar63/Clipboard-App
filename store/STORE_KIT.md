# Luma Keyboard listing draft

Use `listing/en-US/title.txt`, `short-description.txt` and `full-description.txt`
for the editable English listing. The checked lengths are 29, 80 and 1,301
characters. `ASO_RESEARCH.md` explains the qualitative keyword hypotheses and
official source material; no search-volume or ranking claims are made.

Artwork:

- `assets/icon-512.png`: opaque 512×512 icon.
- `assets/feature-graphic-1024x500.png`: 1024×500 feature graphic.
- `screenshots/phone/`: eight actual 1080×1920 replacement-app captures.
- `screenshots/provenance.json`: exact APK/run and image hashes. Only RGB/sRGB
  normalization is applied; UI content is not invented or retouched.

`package_draft.py` creates `artifacts/LumaKeyboard-store-DRAFT.zip` after asset
validation. The APK and draft AAB are delivered separately in `artifacts/`.
The private signing key and credentials are never included in this archive.

This kit is a draft. `RELEASE_STATUS.json` and `validation.json` list the missing
owned integrations, support contact, privacy policy, Console access and remaining
runtime acceptance. No app or listing has been uploaded to Play Console.

The ZIP includes a `readiness/` folder with the Roman-Hindi setup guide, detailed
Play/data report, catalog inventory, manifest inventory, 219 original free-package
URL checks, 20 newly licensed theme URL checks and their archive/key-artwork
integrity audit. The AI endpoint/setup guide is
included under `services/ai/`; `readiness/AI_GENERATE_STATUS.md` records the Generate diagnosis. These identify actual sources and remaining provider,
permission/SDK and content-licensing requirements.

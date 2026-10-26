# Build 97 delivery

Install **LumaKeyboard-build97-preview.apk** (`com.lumakeys.android.restored`,
version `2.5.5-luma.1`, code 97). It uses the same persistent local upload key as
the earlier recovered-client delivery, so it can update that app and retain its data.
Android enable/select steps may be needed if another keyboard is active.

This build fixes theme thumbnail navigation and the false No Data Found overlay,
loads all four Store tabs online/offline, restores real Sticker detail previews and
free-pack installation, exposes the original Composer panel, and fixes Clipboard's
explicit Turn On preference. Theme download/Apply/typing, DIY Save/typing,
Clipboard chip/history paste and real Emoji-cell insertion pass actual-touch checks.
AI generation is **not configured**; Composer shows an honest unavailable state.

[Passing device evidence](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40318891326) and `build97-evidence/` record the scope.
The tested and locally signed APK have identical application payload hashes.
No client crashes were observed in this run; this is not a zero-bug certification.

Other files:

- `LumaKeyboard-build97-DRAFT.aab`: signed, structurally validated draft bundle.
- `LumaKeyboard-build97-store-DRAFT.zip`: listing, ASO notes, icon, feature graphic
  and eight actual screenshots with provenance.
- `LumaClassic-fixed-template.zip`: complete 82-file template; the archive is
  byte-identical to the template in build 97.
- Local `.restored-work/client-feature-fix/`: recovered smali/resources, 244 DIY
  defaults and 1,025 cached images. `SOURCE_SYNC.json` records the source match.
  Compile bootstrap Java separately as described in `restored-client/README.md`.
  This is an Apktool reconstruction, not the original Android Studio project.

Owned AI/translation/GIF/auth/billing services, full language/editor/lifecycle
acceptance, physical ARM64/16 KB checks and Play Console setup remain outstanding.
No Play upload has occurred. Signing credentials remain in ignored local storage.

# Current app delivery

Install **LumaKeyboard-fixed-preview.apk**. This is the recovered client with the
DIY/catalog/theme fixes, not the earlier independently designed 81 KB MVP. It
uses package `com.lumakeys.android.restored` and the same local upload certificate
as the previous `LumaKeyboard-restored-release.apk`, so it can update that build.
The older APK does not contain the latest fixes.

Open Luma Keyboard and use Android's enable/select steps if it is not already
your selected keyboard. DIY has populated Bg, Auto, Keys and Fonts tabs. The
original Save flow creates/selects a local theme. New theme/DIY package downloads
need internet access to the allowed public asset host; catalog previews/defaults
are bundled.

`restored-validation.json` and `fixed-client-evidence/` record the passing device
checks and payload equivalence between the tested and signed APK. The run
observed no client crashes; it does not certify every feature or a bug-free app.

Other deliverables:

- `LumaKeyboard-fixed-DRAFT.aab`: signed bundle; bundletool/JAR verification and
  16 KB ZIP-alignment configuration pass. This is not a production Play release.
- `LumaKeyboard-store-DRAFT.zip`: listing text, ASO notes, icon, feature graphic,
  eight actual app screenshots, provenance and draft status.
- `LumaClassic-fixed-template.zip`: exact complete 82-file keyboard template
  extracted from the delivered APK.
- `../.restored-work/client-fixed/`: complete local Apktool smali/resource
  reconstruction, 244 DIY default files and 568 verified cached previews. Build
  it with the pinned recipe in `../restored-client/README.md`, including the
  separately compiled bootstrap Java. This is not an Android Studio Gradle project.

Owned backend/AI/GIF/auth/billing integrations, complete feature/UI acceptance,
physical ARM64/16 KB tests and Play Console setup remain outstanding. No upload
has occurred. The signing key and passwords remain local in ignored storage.

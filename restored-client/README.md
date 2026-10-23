# Source-faithful client restoration

The root Gradle app is the earlier independently written MVP. It does **not** meet the later request for exact FotoAI parity.

This directory restores the supplied client's actual smali, XML geometry, artwork, keyboards, dictionaries, and feature routing. The input is the local `reverse_engineering/` workspace, not guessed replacement screens. The generated project stays in `.restored-work/` because it contains original SDK configuration and executable dependencies. The public repository records the reproducible recipe and input provenance; the encrypted fixture is only for isolated Actions observations.

```powershell
python restored-client/prepare.py --reference-root ../reverse_engineering
java -Xmx1536m -jar ../reverse_engineering/tools/apktool_3.0.3.jar b .restored-work/client -o artifacts/LumaKeyboard-restored-unsigned.apk
```

The initial research application ID is `com.lumakeys.android.restored`, so it can be installed beside the reference and the MVP. The recipe changes the package, authorities, launcher branding, and icon, merges the supplied density/native splits, and disables network access for the reconstructed research candidate. It leaves the reference workspace untouched and refuses to overwrite a generated project.

This is an offline candidate. The recovered package does not contain server implementation or provider accounts, and its supplied native libraries are only ARMv7. It must not be uploaded as a completed Play release. Exact runtime parity, startup after disabling SDK network access, native feature behavior, and all lifecycle paths require testing. Decompilation is not equivalent to the original Android Studio source project.

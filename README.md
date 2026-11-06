# Luma Keyboard

**Install the recovered-client APK named in [the current delivery](artifacts/DELIVERY.md).**
Its package is `com.lumakeys.android.restored`. The small root `app-debug.apk` and
`LumaKeys-0.1.0-debug.apk` are the earlier MVP, with a different UI and feature set.
The MVP workflow is manual and its artifacts are explicitly marked `LEGACY-MVP`.

Android app work for the `Clipboard-App` repository. The current target is the
authorized reference client's UI and features, plus a complete bundled keyboard
template. The earlier independently written Gradle app below is a development
control; it is not the reference-parity implementation.

## Active recovered client

Use [`restored-client/`](restored-client/README.md). Its reproducible build recipe
uses the supplied 2.5.5 smali, XML, artwork, layouts, dictionaries, and feature
routing under the separate package `com.lumakeys.android.restored`. It preserves
the local reference workspace. The encrypted Actions fixture is authenticated
before decoding; original SDK configuration is not committed as plaintext.

The reconstruction now includes **Luma Classic**, a complete 82-file template
using the real engine's archive format. It retains the reference default
appearance, supplies portrait and landscape key assets, and corrects three
asset mappings. Home, Themes and DIY use the recovered bundled catalog loaders.
Theme details resolve the selected bundled record. Public theme and DIY packages
download from the original asset host through the retained download/extraction
pipeline; private backend services require owned replacements.

The manual **Rebuild recovered client** workflow produces the installable
research APK, template/caching receipts, and device evidence. Checks cover
eight screen openings, Home/Themes populated adapters and real theme thumbnails,
all four visible DIY tabs, selected template files, the visible input method,
nine actual key-touch cases, public theme download/Apply/typing and DIY Save/typing. Only completed checks
count as passing; see [`reference/PARITY.md`](reference/PARITY.md) for remaining
feature acceptance work. A successful build alone is not full functionality.

This candidate permits HTTPS public assets from `s3.growsolutions.tech` and blocks
other inherited OkHttp hosts. It includes the supplied ARMv7 native
libraries and verified ARM64 counterparts from the same signed client version;
Physical ARM64/16 KB runtime acceptance remains pending. AI, GIF services, accounts, billing, remote catalog updates and
Play publishing still require owned integrations and release verification.
Listing copy and graphics in [`store/`](store/ASO_RESEARCH.md) remain drafts.

Current local delivery: `artifacts/LumaKeyboard-build110-preview.apk` (version 110).
**Themes → My Themes** contains twelve complete offline designs, including new
Web Circuit and Web Noir with glossy web-pattern key caps. The native drawing-preview
reattachment bug is fixed; eight reattachments and 32 rapid typing/delete cycles pass.
[Full device evidence](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42162003417) and [delivery notes](artifacts/DELIVERY.md) describe
the verified scope. AAB/store files are drafts. Actual AI generation and owned service integrations remain unavailable.

## Install and select the active keyboard

Use the APK in [`artifacts/DELIVERY.md`](artifacts/DELIVERY.md). After installation,
open **Luma Keyboard**, complete Android's enable/select steps and choose **Luma
Keyboard** as the active input method. **Luma Keys** is the earlier MVP and has a
separate package. Installing the new APK alone does not switch Android's active
keyboard automatically.

For source builds, use [`restored-client/README.md`](restored-client/README.md) or
the **Rebuild recovered client** workflow. The root Gradle `app` module builds the
old MVP. Its instructions remain in [`reference/LEGACY_MVP.md`](reference/LEGACY_MVP.md).

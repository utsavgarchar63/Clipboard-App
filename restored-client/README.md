# Source-faithful client restoration

The root Gradle app is the earlier independently written MVP. It does **not** meet the later request for exact FotoAI parity.

This directory restores the supplied client's actual smali, XML geometry, artwork, keyboards, dictionaries, and feature routing. The input is the local `reverse_engineering/` workspace, not guessed replacement screens. The generated project stays in `.restored-work/` because it contains original SDK configuration and executable dependencies. The public repository records the reproducible recipe and input provenance; the encrypted fixture is only for isolated Actions observations.

```powershell
python restored-client/prepare.py --reference-root ../reverse_engineering --output .restored-work/client-review
python restored-client/cache_previews.py --project .restored-work/client-review
python restored-client/cache_stickers.py --project .restored-work/client-review
# Use the same framework directory when decoding and rebuilding the supplied splits.
java -Xmx2048m -jar ../reverse_engineering/tools/apktool_3.0.3.jar b .restored-work/client-review -p .tools/framework -j 2 -o .tools/restored-unsigned.apk
python restored-client/bootstrap/build.py --apk .tools/restored-unsigned.apk
```

The resulting unsigned APK still needs `zipalign` and signing. The manual
`Rebuild recovered client` workflow contains the complete pinned build, alignment,
signature and device-check sequence. It uses separate build/device runners so
decoded files do not consume emulator storage. Local `bootstrap/build.py` requires
`JAVA_HOME` and `ANDROID_HOME`; `sign_preview.py` uses the ignored persistent key.
Choose a new generated-source directory on each preparation run.
For Windows draft AAB conversion, the verified packager is AAPT2
`2.20-14304508`; SDK 35's older converter rejects these hashed asset entries with
`Invalid entry name`. Pass the working binary to `make_bundle.py --aapt2`.
The bundle receipt records the converter version/hash separately from device QA.
The CI artifact/APK names retain the earlier `offline` suffix for compatibility;
the current client permits the scoped public HTTPS downloads described below.

For changes confined to `bootstrap/*.java`, **Rebuild owned client adapters**
can reuse a source-built candidate containing the current hooks. It replaces only
`classes5.dex` and signing metadata and verifies every other ZIP payload hash.
`BOOTSTRAP_REBUILD.json` records the base run and Java source hashes. Changes to
smali, resources, manifest, assets or native libraries require the full rebuild.
Both paths run the same separate device acceptance suite.

The application ID is `com.lumakeys.android.restored`, so it can be installed beside the reference and the MVP. The recipe changes the package, authorities, launcher branding, and icon and merges the supplied density/native splits. HTTPS public assets are allowed on `s3.growsolutions.tech`; other inherited service hosts are blocked. It leaves the reference workspace untouched and refuses to overwrite a generated project.

The default archive is generated as **Luma Classic** using `build_template.py`
and `templates/luma-classic.json`. All 82 original template components remain;
period-key, convenient-toolbar and settings-icon mappings are corrected. The
archive remains identified as `Default` to match the source bootstrap contract.
`TEMPLATE.json` records its hash. Format validation is separate from the device
check that confirms the selected model and extracted portrait/landscape keys.

`themes/my-themes/` supplies twelve ready designs, including glossy web-pattern
keys, dark neon/space/aurora and light floral/glass styles, under **Themes → My Themes**.
`owned_themes.py` validates and packages
their 82-file archives and previews. `OwnedThemes.java` installs these immutable
packs into private storage and registers them through the source Room DAO, using
the original detail/Apply controls. User-created DIY themes are outside that
directory. `OWNED_THEMES.json` records package integrity; separate device checks
require all actual previews and every offline Apply/type/delete flow.
The background prompts and original PNGs are preserved with the packs. These
are ready assets; no in-app image-generation endpoint is added.

`offline_catalogs.py` changes the Home/Themes fragments and render observers to execute
their existing bundled JSON loaders without a network prerequisite. It suppresses
the corresponding remote refresh calls. It does not change global connectivity,
purchase status, authentication, or provider responses. `OFFLINE_CATALOGS.json`
records exact before/after hashes. `cache_previews.py` caches public catalog
artwork for these screens; cached previews are not downloaded theme packages.
The shared image loader accepts hash-named files inside the bundled
`offline_previews` asset directory and HTTPS images on the exact public asset host.
Fast local Home results can bind the inflated
view before it becomes visible, with the source's lifecycle guards retained.

Device inspection is a separate, same-signature APK. Full inspection and the native
view regression have a twelve-minute deadline; the 32-cycle, 1,280-touch typing
stress scope allows eighteen minutes for synchronous emulator input. All scopes
preserve partial results, activity state and crash logs on failure. The production
client has no exported test activity or instrumentation hooks.

`ime_lifecycle.py` routes the native key-preview overlay's attach/detach calls
through `ImeViewLifecycle.java`. Detach clears transient children and removes old
parent ownership; attach is idempotent. `IME_LIFECYCLE.json` pins the source patch.
The separate `view-lifecycle` and `typing-stability` device scopes check real
native reattachment and synthetic typing/delete/reopen flows. Baseline 109's
existing-parent exception and the incomplete 720-second stress attempt are
preserved separately from passing delivery evidence.

The private `BootstrapProvider` installs the three verified default DIY packs
before screens load. Its 244 files are recovered from the supplied archives, with
checksums; saved user themes are outside its destination. See `bootstrap/README.md`.

Other OkHttp hosts fail before DNS/network IO through the normal
`UnknownHostException` path. The public asset host uses ordinary DNS and system
TLS trust. `offline_diy.py` retains all seven original bundled loaders, suppresses
remote refresh overwrites, bypasses the account prerequisite only for the named
local operations, and resolves theme details from the actual bundled catalog.
The original package download, extraction, Room registration and Apply callbacks
remain intact. `OFFLINE_DIY.json` and `OFFLINE_TRANSPORT.json` record the patches.

The app label remains a string resource because the recovered keyboard resolves
its resource package from `ApplicationInfo.labelRes`. A literal label caused a
reproducible input-method startup crash. `qa/verify_apk.py` checks this requirement
in the compiled APK. [`KEYBOARD_ACCEPTANCE.md`](../reference/KEYBOARD_ACCEPTANCE.md) records the reference
platform contract used for decomposed accents.

Fresh generated source is prepared with the command above; `RESTORATION.json`
marks completed preparation. Earlier directories can contain older network
policies and must not be substituted for the current recipe. The output contains
all supplied smali/resources and 244 default DIY files; `cache_previews.py` adds
the public preview cache. Bootstrap Java source remains here and is compiled separately
into `classes5.dex`; the generated folder alone is not an Android Studio Gradle
project. It also includes the matching ARM64 native counterparts described
below. Use the recipe above for a new clean reconstruction.

If GitHub Actions artifact storage is full, dispatch **Rebuild recovered client**
with `draft_artifacts=true`. Candidate/evidence ZIPs stay in an unpublished QA
draft in this repository; the workflow never publishes or deletes a release.
`preview_cache_run_id` optionally reuses artwork from an earlier owned build only
after checking every image's size and SHA-256. Generated catalog changes remain
intact. **Rebuild owned client adapters** can use `artifact_transport=draft` and a
build-107-or-later base; its payload comparison prevents changes to source DEX,
resources, catalogs or native libraries.

Older generated folders and deliveries retain the recipes used when they were
created. Re-run preparation and both cache commands for the current reconstruction;
`RESTORATION.json` and the patch/cache receipts identify its actual contents.

Build 97 (`2.5.5-luma.1`) adds real full-size theme previews and catalog-backed
recommendations so the original detail observer can finish its loading state.
`OFFLINE_THEME_DETAILS.json` records the exact patches. The device checks require
the actual overlay to disappear and use touch injection for Download and Apply.

`offline_store.py` preserves the original Sticker snapshot reader and prevents a
failed private refresh from overwriting it. `cache_stickers.py` reads the ten free
packs' public ZIPs and bundles their 229 actual preview images, with source pricing
and original package download/extraction/Room registration retained. The source
Sticker detail response is reconstructed from this verified data, not fake images.
The new checks inspect all four Store tabs online and offline and test actual Add.

`keyboard_features.py` exposes the supplied Composer toolbar slot and layout.
`bootstrap/ReferenceAiPanel.java` connects open/back/selected-text/error behavior
and excludes password editors. No AI provider is configured, so Generate displays
an explicit unavailable state and sends no text. UI checks never certify generation.

`clipboard_features.py` fixes the recovered Turn On Clipboard button's missing
preference write. The change happens only after that explicit action. Its regression
disables history, taps Turn On, copies text, uses the copied-text chip, then reopens
history and pastes the saved row. `CLIPBOARD_FEATURES.json` records the source patch.

Build 98 (`2.5.5-luma.2`) routes the original Search page and category/tag result
operations through the bundled theme metadata. Matching covers names, categories,
tags, hashtags and colors, with normalized case/spacing and existing pagination.
The original response models, adapters, clear button, tag routing and empty-state
views remain in use. `OFFLINE_SEARCH.json` records the patches. Acceptance requires
online/offline queries, empty-result recovery, latest-query behavior, tag touches,
and actual Kaomoji/Text Art insertion; source preparation alone proves none of these.

Build 99 (`2.5.5-luma.3`) adds Composer typing through the original GIF internal
editor connection, restores the external connection on exit, and keeps original
keys visible beneath the Composer. It adds selectable format/tone controls and a
short fade that respects Android's animator setting. The original theme filter
now preserves all 20 premium-flagged records, and missing Emoji images fall back
to Android system Unicode rendering. The original font picker is enabled only
for safe ordinary text in this app's playground. Visible text branding and About
artwork/version are replaced with Luma identity. These changes require their
named device checks; no live AI/GIF results or purchases are simulated.

`CatalogArtwork` decodes hash-named bundled PNG/JPEG/WebP previews on two worker
threads with bounded dimensions and a 16 MB cache. Request tokens protect recycled
cells from late results; GIF animation and public remote assets retain the source
pipeline. This prevents a small intermediate thumbnail becoming the final theme
grid image. The Premium check matches at least six visible row bitmaps pixel-for-pixel to
their own bundled catalog assets; a large loading bitmap cannot count as content.
Ten known reference loading/default designs are replaced by neutral keyboard
vectors through their original drawable IDs.

`BundledFonts` immediately binds the original Default/Circles/Lovely records and
merges incoming source records by ID. The original adapter is initialized before
synchronous LiveData delivery; predefined selection and its 52-character mapping
apply on the calling UI thread, before the next key event. Non-predefined fonts
retain the original download and entitlement path. The strip close action hides
the strip; Default and the full-picker reset have separate source handlers. Composer keeps the original keyboard attached and uses the XML's
existing above-keyboard anchors; detaching it triggers a source popup-parent error.
The test APK includes a separate MIME-capable recipient for GIF search typing,
and exercises the reported input regressions before the full catalog suite.

See [data sources and Play readiness](../reference/DATA_AND_PLAY_READINESS.md)
for the provider/account inputs and content rights still required.

The supplied archive contains ARMv7 libraries. The matching signed 2.5.5 ARM64
variant has byte-identical DEX code and provides eleven counterparts, recorded
in [`native/`](native/README.md). `native_support.py` verifies their hashes,
architecture, counterpart coverage and static 16 KB load-segment alignment.
ARM64 and 16 KB runtime acceptance remain separate checks.

This is a development candidate with bundled content and public asset downloads.
The recovered package does not contain server implementation or provider accounts.
It must not be uploaded as a completed Play release. Exact runtime parity, native
feature behavior, and all lifecycle paths require testing. Decompilation is not
equivalent to the original Android Studio source project.


## Free licensed collection and owned AI integration (build 100)

The owner requested their licensed Premium designs free. `licensed_free_themes.py`
changes pricing metadata for those 20 IDs in the generated catalogs and retains
four existing free Premium-category designs (24 entries total). The top crown
opens that collection. Original download, extraction, Room registration and Apply
callbacks run; account subscription state and purchase receipts are untouched.
`LICENSED_FREE_THEMES.json` records the scope and changed hashes.

`AiService` sends only an explicit Composer draft to a configured owned HTTPS
endpoint, with bounded input/response sizes and timeouts. The default endpoint is
empty because no provider key or backend was supplied. The Composer remains
usable for draft typing, and Generate explains that the service is not set up.
This does not certify live generation. [Backend/setup guide](../services/ai/README.md)
explains the contract, key storage and remaining deployment/authentication work.

The Composer request uses stable format/tone protocol values even when the
source default labels are localized. A device regression loads the actual Hindi
and Arabic strings, verifies Standard/Polite wire values, and checks explicit
Rewrite/Friendly choices. This verifies request options, not provider generation.

# Bundled DIY defaults

Runtime inspection found the DIY default font/key directories absent, with a
different key appearance from the reference capture. The installer prepares the
three free packs supplied in the authorized APK before client screens load.

`prepare_assets.py` decodes the app's bundled ZIP password in memory and recovers
244 files (1,580,746 bytes). It validates archive paths and records content hashes.
The original archives stay intact. No provider credentials, paid downloads or
entitlements are changed.

`BootstrapProvider` is private to the application. It verifies and repairs only
`files/DIY/DefaultData/{default_key,diy_default,diy_love}/` against the packaged
manifest, including fonts and portrait/landscape key images. It does not delete
directories or modify `SavedThemes`. Failed preparation is logged and leaves the
recovered loader available to retry; it does not deliberately crash startup.

`build.py` compiles this small owned component and adds `classes5.dex` to the
unsigned four-DEX client before alignment and signing. The final provider and
all original client code are loaded by Android's API 26+ multidex support.
`BOOTSTRAP.json` and `BOOTSTRAP_DEX.json` record the data and code provenance.

The same owned class exposes `isBundledPreview`: hash-named images under
`file:///android_asset/offline_previews/` and HTTPS images on the exact public
asset host `s3.growsolutions.tech` are accepted. The legacy method name is retained.
`resolveAllowedHost` permits that host for actual theme and DIY package downloads;
other OkHttp hosts fail with `UnknownHostException`. Android network security also
restricts system TLS trust to that host and, when configured, the exact owned AI
endpoint host. Cleartext traffic is forbidden.

`useBundledOperation` lets the seven specific DIY catalog operations and the
theme-detail lookup run without the original account/token scheduler. The
existing bundled loaders and callbacks are retained. `themeDetails` resolves the
selected actual theme record from the bundled catalog; unknown IDs remain empty.
Account, billing, reactions and subscription state are unchanged. The owner chose
free pricing for 20 licensed theme IDs in this new app's generated catalog;
`LICENSED_FREE_THEMES.json` records that separate catalog transformation.

Additional owned adapters preserve source UI/models:

- `CatalogSearch`: queries and category/color/Premium filtering over real metadata.
- `CatalogArtwork`: bounded background decoding of bundled preview images, with
  recycled-cell request tracking and a small bitmap cache.
- `ReferenceAiPanel`: source Composer controls, internal typing connection,
  password/editor-change cleanup and explicit missing-service state. `AiService`
  implements owned HTTPS generation requests when a service is configured;
  no endpoint/key was supplied for the current build.
- `FreeThemeCollection`: crown navigation to 24 free collection designs (20 newly
  free licensed themes plus four already free designs), using the source grid.
- `OwnedThemes`: checksum-verified installation of the two bundled My Themes packs
  into private `files/OwnedThemes`, then source Room entity registration. The
  existing detail screen and Apply callback select the packs. Installation runs
  on a single worker; lifecycle binding returns to the main thread. ZIP paths,
  expanded size and entry count are bounded; saved DIY themes are preserved.
- `EmojiGlyph`: Android system Unicode rendering when optional image artwork is absent.
- `BundledFonts`: original built-in font records, merged with actual incoming
  source records without altering paid or downloaded status.

Compilation and source receipts prove what was packaged. Only the separate named
device evidence establishes which interactions passed; no adapter certifies live
AI generation, live GIF results, purchases or full feature parity.

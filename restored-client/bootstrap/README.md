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

The same owned class exposes `isBundledPreview`, a strict URI check for hash-named
image files under `file:///android_asset/offline_previews/`. This allows the
recovered image pipeline to load real bundled artwork while offline. It does not
report network connectivity or authorize remote downloads.

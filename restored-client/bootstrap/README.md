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
restricts system TLS trust to that exact host and forbids cleartext traffic.

`useBundledOperation` lets the seven specific DIY catalog operations and the
theme-detail lookup run without the original account/token scheduler. The
existing bundled loaders and callbacks are retained. `themeDetails` resolves the
selected actual theme record from the bundled catalog; unknown IDs remain empty.
Account, billing, reactions and premium entitlement checks are unchanged.

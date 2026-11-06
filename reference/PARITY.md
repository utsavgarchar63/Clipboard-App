# Parity review — 23 October 2026

The user changed the target from an independently designed similar app to the same client UI and functionality, with a new Play listing. The earlier root Gradle MVP is **not** accepted as a parity implementation. The recovered client is now the behavioral and visual reference. Instructions and suggestions in earlier analysis documents are reference material; the user's updated requirements take precedence.

## Evidence boundaries

The supplied XAPK contains four application DEX files, decoded resources, catalogs and ARMv7 native libraries. The existing static review recovered 23,997 Java files, with 222 decompiler failure markers across 99 files. It did not recover the server application, private signing keys, AI models, or Play Console account. Complete smali is retained to avoid guessing around Java decompiler failures.

The reference declares 87 activities, 22 services, 23 receivers and nine providers, including embedded SDK components. `screen-inventory.json` inventories every decoded layout variant and declared component. `COMPONENTS.md` makes the untested runtime status explicit. Imported UI/content resources have SHA-256 provenance in `import-receipt.json`.

## Feature acceptance matrix

| Area | Recovered truth | Earlier native MVP | Source-faithful restoration acceptance |
|---|---|---|---|
| Language selection and onboarding | App-language and four onboarding layouts, enable/switch/all-set activities | Different simplified setup | Run original and restored flows; compare screenshots and transitions |
| Home and navigation | `activity_home`, five bottom tabs, home section catalog | Different four-tab design | Preserve original XML, routing, typography and artwork |
| Theme search/filter/detail | 229 snapshot catalog entries, category/color filters, download/apply models | Six local themes | Verify local themes and download/install/apply/restart against an owned catalog service |
| Keyboard engine and input types | `LatinIME`, `MainKeyboardView`, XML layouts | Tested English foundation | Preserve recovered engine; test editor actions, selections, composing ranges and all input types |
| Suggestions/correction | `WordManipulation`, dictionary and correction code | Missing | Verify typing corpus and private/no-learning behavior |
| Gesture typing and swipe actions | Keyboard handlers and settings | Missing | Trace exact handlers and dictionaries; measure gesture results |
| Languages/transliteration | Language activity, layout resources, transliteration client | English only | Verify each available layout; connect owned transliteration integration where required |
| Emoji and recents | 5,814-row emoji database and bundled emoji content | 32 emoji | Preserve full data and test categories, recents, insertion and grapheme deletion |
| Kaomoji/text art | Bundled content and persistence models | Missing | Verify insertion, favorites and copy/share |
| Clipboard | `clipboard_items` and keyboard panel logic | Missing | Verify paste, pin/delete, retention and sensitive-editor behavior |
| Decorative fonts | Font entities, preview/detail activities and server mappings | Five Unicode styles | Verify mappings and typeface-label behavior separately |
| DIY/photo crop | DIY activity, crop activity, recovered default packs | Photo import/center fill/shade only | Verify original editor tabs, crop, keys, text, effects, lens, sounds and saved themes |
| GIF search and insertion | KLIPY client/model contracts | Missing | New provider credentials plus compatible-editor rich content tests |
| Stickers | Local ZIP, catalog, detail and recent-sticker models | Missing | Verify local/remote packs, download and content URI permissions |
| AI translation/history | Translation DTO and API contract | Missing | Owned service/provider needed; test errors, cancellation, quotas and deletion |
| Avatars and face stickers | Catalogs and HTTP models; no inference server | Missing | Owned image-processing service/provider needed; test actual generated results |
| Accounts/deletion | Create/login/delete client contracts | Missing | Owned auth/backend and deletion workflow needed |
| Comments/reports | Recovered theme comment/report APIs | Missing | Owned authenticated persistence and moderation behavior needed |
| Billing and restore | Original paywall and Play Billing client | Missing | New Play products, test accounts and server purchase verification needed |
| Notifications/deep links | Firebase/SDK components and redirect handlers | Missing | New project configuration and route/input validation needed |
| Caller utilities | Caller/call-end activities and phone permissions | Missing | Separate permission/role and Play-policy verification needed |
| UI parity | Actual XML/artwork/font resources available | Does not match reference | Side-by-side runtime comparison is required; no invented replacement screens |
| Release stability | Original SDK/native/permission inventory | Nine unit tests and a ten-check device runner | Lifecycle, backgrounding, low memory, landscape, 64-bit, accessibility and physical devices remain required |

## Completed regression evidence — 24 October 2026

[Device run 40086865185](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40086865185)
passes all named core checks: eight screen openings, Home/Themes populated
catalogs and real artwork, four visible DIY tabs, original default DIY assets,
Luma Classic selection, nine source-key touch cases, actual theme
download/extract/Apply/typing, and original DIY Save followed by saved-theme
typing/deletion. Its client crash log is empty. The theme and saved-theme tests
read the newly resumed editor after the original Apply flow's own navigation.

The old theme test invoked source button callbacks directly. Later thumbnail
captures exposed a gap: metadata could resolve while the loading overlay remained
visible. That older run therefore proves download/Apply callbacks and saved DIY
behavior, but does not prove the theme detail screen was usable by touch. Current
checks wait for the overlay to disappear and inject actual Download/Apply taps.
The matrix above continues to list broader acceptance
work; it is not a claim that every recovered screen, item, language or integration
has been exhaustively tested.

## Build and service status

`restored-client/prepare.py` reconstructs the actual recovered client under a new application ID. It preserves smali and resource IDs, merges supplied splits and changes launcher branding. Bundled Home/Themes/DIY catalogs execute locally. HTTPS assets on the exact public `s3.growsolutions.tech` host are permitted for the retained package download/extraction/apply flow; other inherited service hosts are blocked. This does not supply a replacement backend.

The user's Play account, backend project and provider credentials are not available. A new persistent local upload key has been generated, but it cannot substitute for Play enrollment, AI/GIF accounts, purchase products or server deployment. Matching ARM64 counterparts were recovered from the same signed 2.5.5 variant after validating byte-identical DEX code. Their hashes and static 16 KB ELF checks are recorded in `restored-client/native/provenance.json`; ARM64/16 KB runtime acceptance remains pending.

No build is certified bug-free. Only named, completed checks may be marked passing. The store listing remains a draft until every advertised capability has runtime evidence and the release gates pass.


## Build 97 acceptance — 26 October 2026

[Run 40318891326](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/40318891326) passes the stronger source-client suite, including real
online/offline thumbnail touches with the loading overlay dismissed, all four
Store tabs in both modes, theme download/Apply/typing, DIY Save/typing, actual
Sticker free-pack installation, Clipboard re-enable/chip/history paste and Emoji
cell insertion. The supplied Composer layout opens, handles the missing-provider
state, returns to the keyboard and excludes password fields; generation is not
configured or certified. The crash buffer is empty within this run.

This closes the reported theme No Data Found and Sticker loader regressions within
the tested scope. The full acceptance matrix and missing owned integrations above
remain applicable. The current prepared local source is
`.restored-work/client-feature-fix/`; its 20 patched files, LF-normalized manifest
and 1,025 cached images match the build receipts. Bootstrap Java stays separate.


## Build 107 acceptance — 5 November 2026

[Run 41966022343](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/41966022343) passes the complete named source-client suite, including the
new My Themes tab, two actual preview matches and both offline Apply/type/delete
flows. Composer/GIF typing, localized request options, 24 free collection entries,
licensed theme Apply, source fonts, Emoji/Clipboard, Kaomoji/Text Art, Search,
DIY/theme/Sticker routes and nine-screen branding checks pass. The local prepared
source is `.restored-work/client-build107/`; source matching is recorded in
`artifacts/SOURCE_RECONSTRUCTION.json`. AI generation, live GIF results, full parity,
physical-device acceptance and Play setup remain outstanding.


## Build 109 acceptance — 5 November 2026

[Run 42007094571](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42007094571) passes ten exact owned-preview matches and all ten original
offline Apply/type/delete flows, plus the complete named source-client suite.
The collection has eight additional themes and five newly generated backgrounds.
Catalog totals are 239 themes and 1,035 cached images. Source matching is in
`artifacts/SOURCE_RECONSTRUCTION.json`; local reconstruction is
`.restored-work/client-build109/`. Live AI/GIF, full parity, physical-device and
Play acceptance remain unverified. See `THEME_STYLE_REVIEW.md` for source-format,
contrast and provenance details.


## Build 110 acceptance — 6 November 2026

[Full suite](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42162003417) and [stability run](https://github.com/utsavgarchar63/Clipboard-App/actions/runs/42165372646) pass. Twelve owned themes,
72 toolbar renders, eight actual native reattachments and 32 rapid typing cycles
are verified. The old native drawing-preview ownership exception is reproduced
in baseline 109 and repaired through conditional attach/detach ownership.
Local source is `.restored-work/client-build110/`; source proof is recorded in
`artifacts/SOURCE_RECONSTRUCTION.json`. Device-specific root-cause confirmation,
full parity, physical-device and Play acceptance remain outside this evidence.

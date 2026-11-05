# Keyboard theme review — 5 November 2026

Reviewed the recovered 229-record catalog, its native theme model and complete
82-file Luma Classic archive. Category memberships overlap: Cute has 48 records,
Simple 36, Cartoon 27, Neon 23, Anime 21, Love 19, Classic 18 and Festival 15.
These are catalog counts, not a certification of every reference theme on a device.

The existing UI combines large 36:25 preview cards, category/color filtering and
the original detail/Apply flow. Each theme needs its model, font, both key
orientations, normal/pressed states, alternate keys, action glyphs and toolbar
assets. A wallpaper alone is insufficient. Popup text, number-pad colors and
toolbar contrast must remain consistent with the theme.

The new collection keeps that engine format and adds eight alternatives to the
two delivered designs:

| Theme | Style | Keys and text |
|---|---|---|
| Golden Claw | Navy/gold brushed material | Dark outlined caps, white text |
| Web Weaver | Crimson/blue geometric threads | Dark outlined caps, white text |
| Cyber Matrix | Cyan circuits on obsidian | Angular caps, darker cyan action key |
| Cosmic Nebula | Purple/gold space atmosphere | Soft rounded caps, white text |
| Emerald Aurora | Green/teal night sky | Strongly rounded caps, white text |
| Sakura Silk | Ivory/pink floral stationery | Light caps, dark plum glyphs |
| Sunset Glass | Cream/apricot glass ribbons | Light caps, dark warm glyphs |
| Kawaii Clouds | Original pastel cloud friends | Soft light caps, indigo glyphs |
| Moonlit Peaks | Indigo mountains and mist | Crisp dark caps, silver accents |
| Ocean Reef | Deep teal sea and coral | Rounded dark caps, seafoam accents |

Normal, pressed and action-key text colors pass a conservative 4.5:1 contrast
check after key opacity is composited over the worst backing color. Source
glyph shapes are retained; light themes recolor their alpha masks to dark text.
This is deterministic native UI rendering. The wallpaper PNG originals remain
untouched; previews are layout renders rather than Android screenshots.

Actual Android review found that the native toolbar uses `secondary_color` for
its circular buttons and keeps white icons. Light themes therefore use the dark
toolbar color for those button fills, independently of the light key caps.
Runtime QA samples the six rendered native toolbar icons in every owned theme
and requires at least 4.5:1 icon/background contrast.

`restored-client/themes/my-themes/STYLE_AUDIT.json` records the calculated ratios.
`GENERATION.json`, `GENERATION-2026-11-05.json` and `GENERATION-EXTRA-2026-11-05.json` record per-artwork provenance:
Sakura Silk, Sunset Glass, Kawaii Clouds, Moonlit Peaks and Ocean Reef were generated with the built-in image tool in this
session. Cosmic Nebula and Emerald Aurora were existing workspace files whose
original prompts are unavailable. No third-party character art was added.

Packaging checks validate all 82 files, CRCs, paths and active model references.
Separate device tests must scroll the complete My Themes collection, match each
preview to its bundled pixels and Apply/type/delete with every theme offline.
The original 229 catalog records and user-created DIY themes remain available.

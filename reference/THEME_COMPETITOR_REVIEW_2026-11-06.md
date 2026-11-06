# Keyboard review — 6 November 2026

Downloaded the official [HeliBoard 4.2 release APK](https://github.com/HeliBorg/HeliBoard/releases/tag/v4.2)
(22,431,797 bytes). Its SHA-256 matches the publisher's release digest:
`69b2b2fb349934371b1ed2d3569541cc0bda987f8aaf5eb5f5b157961f76de86`.
APK signature verification succeeds; certificate SHA-256 is
`5ec0a5313aa43558ee75b20b58ccd8194cdbf066df94a43ba288d933d60b86ce`.
Reviewed APK resource inventory, theme customization and its published
[native key-view source](https://raw.githubusercontent.com/HeliBorg/HeliBoard/v4.2/app/src/main/java/helium314/keyboard/keyboard/MainKeyboardView.java).
This was static review, not a claim of installing or exercising HeliBoard.

Reviewed the actual publisher screenshot from
[Neon Spider Hero Theme](https://play.google.com/store/apps/details?id=com.ikeyboard.theme.neon.spider.hero):
blue lower key glow, thin red contours, a different treatment for Shift/Delete/
Enter, a decorated spacebar and high-contrast letters. The
[Wave Spider listing](https://play.google.com/store/apps/details?id=com.wave.keyboard.theme.spideranimatedkeyboard)
shows a separate wallpaper/theme product. Its listing screenshot was reviewed;
its advertised live effects were not runtime-tested. A public Neon Spider APK
download attempt timed out. No competitor executable was installed on a user's device.

Downloaded references and hashes are kept in
`D:/Luma-generated-build-backups/theme-research-2026-11-06/DOWNLOADS.json`.
Competitor artwork/code is not copied into the new theme packs.

## Implementation decisions

- Web Circuit: navy-to-cobalt key glow, red double contours and small corner webs.
- Web Noir: obsidian/cyan palette, angular bevels, silver-toned web detail.
- Action keys and pressed keys use distinct palettes; white labels remain clear.
- Each pack retains 82 native files, both orientations, model, icons, font and sound.
- Original abstract wallpapers were generated with the built-in image tool.
  A Spider-Man character-art request was rejected by that tool; no character art
  was generated or substituted. Exact prompts are in `GENERATION-WEB-2026-11-06.json`.

## Stability finding

The recovered MainKeyboardView unconditionally adds its drawing-preview overlay
on attach, but detach only empties that overlay's children. Reattaching the same
native view can leave the overlay parented and cause an addView ownership error.
The owned patch makes attachment idempotent and removes overlay ownership during
detach. A real native detach/reattach fixture and rapid typing checks provide
separate device evidence; the user's particular phone stack trace is unavailable.

# Data aur Play setup — 5 November 2026

Nayi app ka naam **Luma Keyboard** hai. Package
`com.lumakeys.android.restored` hai. Purani **Luma Keys** MVP alag app hai.
Naya APK install karne ke baad Android ke keyboard picker mein **Luma Keyboard**
select karna zaroori hai. Sirf APK install karne se active keyboard nahi badalta.

Current candidate `LumaKeyboard-build109-preview.apk` hai: version
`2.5.5-luma.13` (109). Install/update ke baad About mein yahi version check karein.
Android Settings ke on-screen keyboards mein Luma Keyboard enable karein, phir
keyboard picker mein ise select karein. Purana Luma Keys MVP same app nahi hai.

| Feature | Data kahan se milega / kya karna hai |
|---|---|
| Themes aur DIY | Diye hue XAPK ke `assets/*_static.json` catalogs aur bundled default packs abhi source hain. Production ke liye apne licensed images/fonts/sounds aur apna storage/CDN use karein. |
| My Themes | Themes → My Themes mein 10 complete bundled packs hain: Golden Claw, Web Weaver, Cyber Matrix, Cosmic Nebula, Emerald Aurora, Sakura Silk, Sunset Glass, Kawaii Clouds, Moonlit Peaks aur Ocean Reef. Sabka offline Apply/type/delete tested hai. Five new backgrounds image_gen se banaye; prompt aur provenance themes folder mein hain. |
| Premium tab | Aapke nirdesh par 20 recovered licensed Premium designs free hain; collection mein total 24 entries hain. Crown se wahi collection khulti hai; theme Download/Apply ke liye subscription nahi chahiye. Yeh purchase ya subscription spoof nahi karta. |
| Stickers | Snapshot mein 10 packs aur 229 recovered previews hain. Naye packs apne banayein ya redistribution ki written licence lein. |
| GIF | [KLIPY documentation](https://docs.klipy.com/) se Partner Panel kholein; apni Android app/platform key aur production access banayein. Reference app ki key reuse nahi hui hai. Key milne ke baad API integration aur actual search/share testing karni hogi. |
| AI writing/translation | [Google AI Studio key guide](https://ai.google.dev/gemini-api/docs/api-key) ya apna doosra provider use karein. Secret backend par rahe; app ko authenticated HTTPS endpoint mile. Owned HTTPS Composer client aur `services/ai/` backend starter implemented hain. Abhi key, deployed endpoint aur live generation configured nahi hain; [setup guide](../services/ai/README.md) dekhein. |
| Emoji | Missing image par Android system Unicode glyph fallback hai. Apna downloadable style dene ke liye us font/artwork ki licence chahiye. |
| Account/notifications | Apna authentication/Firebase/FCM project aur deletion flow chahiye. Decoded reference ke project IDs aapka naya backend nahi banate. |

Reference ke full server ka data XAPK mein nahi milta. Static preview, real AI
generation aur live GIF search alag cheezein hain. API keys/passwords chat ya public
Git mein paste na karein.

[Free package URLs](ASSET_AVAILABILITY.json) mein 209 free theme aur 10 Sticker
ZIP links milenge. 27 October ko sabhi 219 ka HEAD response HTTP 200 tha. Har ZIP
ka Apply test ya copyright licence is check se verify nahi hota; paid records
is purane availability check mein include nahi hain. Aapki free-distribution authorization ke baad [20 licensed design ZIPs](LICENSED_THEME_AVAILABILITY.json) ka bhi 28 October ko HEAD check hua: sabhi HTTP 200. Yeh availability hai, har pack ka Apply ya licence audit nahi.

## Licensed replacement data ke sources

[20 licensed packs ke integrity audit](LICENSED_PACK_AUDIT.json) mein sabhi ZIP
entries ke CRC, theme model aur portrait/landscape normal-key artwork pass hue.
Yeh static package check hai; actual Apply/typing evidence delivery report mein
alag diya jata hai. Isse copyright licence ya full visual parity verify nahi hoti.

Yeh integration ke liye options hain; inke naye packs current APK mein add nahi hue:

- **Fonts:** [Google Fonts FAQ](https://developers.google.com/fonts/faq) commercial
  use allow karta hai, lekin har downloaded family ka licence/notice saath rakhein.
- **Emoji font:** [Noto Emoji font licence](https://github.com/googlefonts/noto-emoji/blob/main/fonts/LICENSE)
  SIL OFL 1.1 hai. Font ko bundle karte waqt uski conditions aur notices follow karein.
- **Emoji/sticker artwork:** [OpenMoji FAQ](https://github.com/hfg-gmuend/openmoji/blob/master/FAQ.md)
  CC BY-SA 4.0 batata hai: attribution aur adapted artwork ke share-alike terms
  follow karne honge. Isse kisi aur brand/character ki permission assume na karein.
- **Keyboard click sounds:** [Kenney UI Audio](https://kenney.nl/assets/ui-audio)
  CC0 listed hai. Download ke saath licence record rakhein; Kenney ka logo use na karein.
- **Backgrounds:** apni photographs/illustrations ya specifically licensed assets
  use karein. Random Google images aur public download URL licence proof nahi hain.

## Play Store par abhi kya baaki hai

Sirf FotoAI naam hatana copyright clearance nahi hai. Code, theme media, fonts,
stickers aur listing screenshots mein jo actual content hai uski permission verify
karni hogi. Naye app ko distinct content/value chahiye; renamed duplicate par Play
ki repetitive-content policy ka issue aa sakta hai.

Apna Play account/app entry, support email, public privacy policy, Data safety,
service setup aur remaining device/permission checks abhi chahiye. Draft AAB aur
graphics ko approved release na samjhein. Official policies aur actual manifest
inventory [detailed readiness report](DATA_AND_PLAY_READINESS.md) mein hain.

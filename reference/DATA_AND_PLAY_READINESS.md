# Data sources and Play readiness — 27 October 2026

The current candidate is **not ready for Play upload**. Renaming the app does not
clear content rights, configure services or establish full functional acceptance.
The user's stated authorization to copy the client is recorded; the scope of
third-party content licences has not been verified. No Play approval is promised.

## Where the data comes from

| Feature | Available now | Where production data/configuration must come from |
|---|---|---|
| Themes, DIY backgrounds, keys, effects, fonts, sounds | Authorized XAPK catalogs/resources; 229 theme records, 244 default DIY files and 796 cached images | Your own licensed catalog and owned storage/CDN. Continued availability or redistribution rights for the original public asset host are not guaranteed. |
| Stickers | Ten source free-pack records and 229 actual previews | Your owned/licensed sticker packs and catalog. A public ZIP URL is not proof of a redistribution licence. |
| Premium themes | Source catalog includes 20 records marked premium; only six are assigned to its Premium category | Preserve flags while fixing catalog filtering. Purchase/restore needs your Play products and server-side verification; catalog access is not an entitlement. |
| Emoji | Bundled Unicode data and original picker | Android's system emoji rendering, or an explicitly licensed font/image package. Vendor emoji artwork is separately protected. |
| GIF | Source snapshot contains 20 KLIPY records; live provider is unconfigured | Create your app/platform key in the [KLIPY Partner Panel](https://docs.klipy.com/), request production access and follow its attribution/content-filter requirements. Never reuse the reference app's key. |
| AI writing/translation | Client layouts and request models; no generation service | Create an owned project/key in [Google AI Studio](https://ai.google.dev/gemini-api/docs/api-key) or another licensed provider, and connect an owned HTTPS backend. Provider secrets belong on that backend, not in the APK or chat. No text is sent while unconfigured. |
| Account and deletion | Recovered client contracts only | Your owned authentication/backend project, persistence and account-deletion endpoints. The original Firebase project is not yours merely because its identifiers occur in a decoded APK. |
| Notifications | Original client components; automatic inherited collection disabled | Your own Firebase/FCM project and sender configuration, with actual permission/consent behavior tested. |
| Subscription/restore | Original billing client; no configured products | Your [Play Console products](https://developer.android.com/google/play/billing/integrate), test users and backend purchase verification. Missing products must produce a bounded unavailable state, never fake prices or purchases. |

## What the official policies require

- [Intellectual property](https://support.google.com/googleplay/android-developer/answer/9888072?hl=en): obtain rights covering the actual content used in the app/listing. Modifying or renaming content does not establish permission. Keep written authorization and asset licences.
- [Impersonation](https://support.google.com/googleplay/android-developer/answer/9888374?hl=en): app names, icons and in-app elements must not imply an unauthorized relationship with another app/developer. Visible reference branding is being replaced; internal class namespaces are not a user-facing brand.
- [Repetitive content](https://support.google.com/googleplay/android-developer/answer/9899034/spam?hl=en-GB): the listing needs distinct content or services and user value. A renamed duplicate can still have a policy problem even if some assets are licensed.
- [Functional experience](https://support.google.com/googleplay/android-developer/answer/9898783?hl=en): hanging loaders, broken input and empty advertised features must be resolved before release.
- [User data](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en): review the app and all bundled SDK behavior; publish an accurate privacy policy and Data safety declaration. This has not been certified from static analysis.
- [Emoji images and rights](https://www.unicode.org/emoji/images.html): Unicode characters and vendors' colored artwork are different licensing questions.
- [KLIPY API terms](https://klipy.com/support/api-terms) and [current usage guidelines](https://docs.klipy.com/): integrate with your own app key and the required attribution. Do not assume an extracted snapshot can replace a provider licence.

## Remaining release inputs and checks

An owned Play account/app entry, support contact, public privacy-policy URL,
service configuration and relevant content licences are still unavailable. The
full component/editor/language/lifecycle matrix and physical ARM64/16 KB runtime
checks remain incomplete. Build/source receipts and named emulator checks are
evidence for their stated scope, not legal clearance or a zero-bug guarantee.

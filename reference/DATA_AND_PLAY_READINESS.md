# Data sources and Play readiness — 27 October 2026

For the short Roman-Hindi setup guide and licensed replacement sources, see
[`DATA_SETUP_HI.md`](DATA_SETUP_HI.md).

The current candidate is **not ready for Play upload**. Renaming the app does not
clear content rights, configure services or establish full functional acceptance.
The user's stated authorization to copy the client is recorded; the scope of
third-party content licences has not been verified. No Play approval is promised.

[`MANIFEST_REVIEW.json`](MANIFEST_REVIEW.json) records the actual candidate's
permissions and component counts: 87 activities, 22 services, 23 receivers and
10 providers. It retains caller/overlay/settings permissions and foreground
service types from the reference, alongside advertising SDK declarations. These
need feature-by-feature runtime review and accurate Play declarations, including
the [foreground service declaration requirements](https://support.google.com/googleplay/android-developer/answer/13392821?hl=en).
Disabling inherited analytics initialization does not certify every SDK's privacy
behavior. The manifest reports Billing Library 9.1.0, within Google's
[current supported timeline](https://developer.android.com/google/play/billing/deprecation-faq);
working products, purchase verification and restore still need integration.

## Where the data comes from

[`DATA_INVENTORY.json`](DATA_INVENTORY.json) records the actual 15 supplied static
catalogs, their hashes, list counts and asset-host names. Local input lives under
`../reverse_engineering/apktool/base/assets/`; prepared data lives under
`.restored-work/client-build100/assets/`. The generated folder contains inherited
configuration and must not be committed as a public source dump.

The relevant files are `themes_static.json`, `themes_color_category_static.json`,
`home_screen_static.json`, the seven `diy_*_static.json` catalogs,
`sticker_static.json` and `gif_static.json`. AI face-sticker/avatar files describe
20 face-sticker records, 23 categories and 18 packs; these are catalogs and previews,
not an AI model or the server implementation. `PREVIEW_CACHE.json`,
`STICKER_CACHE.json` and `BOOTSTRAP.json` separately record cached files/defaults.

[`ASSET_AVAILABILITY.json`](ASSET_AVAILABILITY.json) contains the source URLs for
209 free theme ZIPs and ten Sticker ZIPs. On 27 October 2026, all 219 answered
HTTP HEAD with status 200. Paid records were skipped. This establishes current
endpoint availability only; it does not verify every ZIP's integrity, every Apply
flow, future availability or redistribution rights.

| Feature | Available now | Where production data/configuration must come from |
|---|---|---|
| Themes, DIY backgrounds, keys, effects, fonts, sounds | Authorized XAPK catalogs/resources; 229 theme records, 244 default DIY files and 796 cached images | Your own licensed catalog and owned storage/CDN. Continued availability or redistribution rights for the original public asset host are not guaranteed. |
| Stickers | Ten source free-pack records and 229 actual previews | Your owned/licensed sticker packs and catalog. A public ZIP URL is not proof of a redistribution licence. |
| Premium themes | Source catalog includes 20 records marked premium; only six are assigned to its Premium category | For build 100, the owner explicitly requested these 20 licensed designs free. The generated catalog clears pricing flags and assigns all 20 to the existing Premium design collection. No purchase receipt, account subscription or remote entitlement is changed. The crown opens this collection. |
| Emoji | Bundled Unicode data and original picker | Android's system emoji rendering, or an explicitly licensed font/image package. Vendor emoji artwork is separately protected. |
| GIF | Source snapshot contains 20 KLIPY records; live provider is unconfigured | Create your app/platform key in the [KLIPY Partner Panel](https://docs.klipy.com/), request production access and follow its attribution/content-filter requirements. Never reuse the reference app's key. |
| AI writing/translation | Client layouts, explicit owned HTTPS Composer requests and a loopback backend starter; no configured provider/deployed service | Create an owned project/key in [Google AI Studio](https://ai.google.dev/gemini-api/docs/api-key) or another licensed provider, and connect an owned HTTPS backend. Provider secrets belong on that backend, not in the APK or chat. No text is sent while unconfigured. |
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

As checked on 27 October 2026, ordinary new phone apps must target **API 36 or
higher** under the [current target API policy](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en).
This candidate declares API 36; that declaration alone does not verify Android 16
behavior. The [current 16 KB compatibility guide](https://developer.android.com/guide/practices/page-sizes)
requires support for 64-bit devices and currently lists 1 February 2027 as the
update enforcement date. Static ELF/ZIP checks here do not substitute for runtime
testing. Personal accounts created after 13 November 2023 need a closed test with
at least **12 testers continuously opted in for 14 days**, followed by an
application for production access; see [Google's account testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en).

## How to supply the missing services

1. **GIF:** create a new Android app/platform in the KLIPY Partner Panel linked
   from its documentation. Obtain your own app key, complete testing and request
   production access. Follow provider attribution, filtering, pagination and
   sharing requirements. The current APK has no owned key and blocks inherited
   provider traffic; saving a key somewhere does not automatically enable it.
   Integration and real GIF search/download/recipient checks remain required.
2. **AI:** create your provider project, keep its secret in your backend's secret
   store, and expose an authenticated HTTPS generation/translation endpoint.
   Supply the endpoint and authentication design for integration. Do not place a
   provider secret in an APK, a Git commit or this chat. Client Composer typing
   and a provider's successful generation are separate checks. See
   [`services/ai/README.md`](../services/ai/README.md) for the implemented contract
   and public-endpoint configuration. No key or endpoint was supplied.
3. **Premium designs:** the 20 licensed themes are free in build 100, as requested.
   No billing product is required to use those designs. If paid products are added
   later, create owned Play products and server verification; the reference app's
   product identifiers do not create products for this new listing.
4. **Themes/stickers/fonts/sounds:** put owned or licensed files in storage you
   control, record each asset's licence and replace catalog URLs with your CDN.
   The current bundled snapshot is a finite recovered catalog, not access to the
   reference developer's full server or future content.
5. **Publishing:** provide your public support contact, privacy policy and Play
   account/app setup. Complete Data safety from observed behavior, including all
   inherited SDKs, before using the draft store package.

An owned Play account/app entry, support contact, public privacy-policy URL,
service configuration and relevant content licences are still unavailable. The
full component/editor/language/lifecycle matrix and physical ARM64/16 KB runtime
checks remain incomplete. Build/source receipts and named emulator checks are
evidence for their stated scope, not legal clearance or a zero-bug guarantee.

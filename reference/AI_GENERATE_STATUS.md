# Generate diagnosis — 5 November 2026

The supplied APK contains the AI user interface and remote API contracts. The
source Retrofit interface declares `aiChat/translateText` in
`smali/com/grow/fotoaikeyboard/o00ooO0o.6/o00OO0O0.smali`. That is a server call,
not a bundled translation model or a provider account transfer. File SHA-256:
`17434fcc25e675e25fb65cc3e197e687108d14ebc9df26d4433a6c0e94ac953b`.
The recovered `TranslateTextRequest` DTO has `text`, `targetLanguage` and
`packageName` fields. This records the client contract only; no request was sent
to the reference developer's service.

Local checks found no `.signing/services.json`, configured owned endpoint,
`GEMINI_API_KEY` or `GEMINI_MODEL`. The delivered build's `ai_endpoint` is empty.
Generate therefore cannot produce live output; no draft is sent in that state.
No reference credential was copied, displayed or used to make an AI request.
The user's permission to copy app files does not establish access to its original
developer's provider billing account. No private backend implementation or AI
account is recovered by copying a client API route.

## Implemented corrections

- Known service error codes map to useful, fixed messages for setup, account
  access, quota, timeout, blocked/incomplete output and invalid responses.
  Arbitrary provider error strings never appear in the keyboard.
- The error action returns to the saved draft. It does not imply an unconfigured
  service can generate on retry.
- Result insertion closes the panel only when the recipient accepts the commit.
  Detached keyboard views cancel pending requests.
- The development backend rejects blocked and truncated provider responses instead
  of presenting partial writing as complete output. It keeps safe error codes
  and closes upstream error responses.

Backend tests use injected HTTP transport. Android tests use labelled in-memory
HTTPS fixtures and the original result/Insert controls; these establish client
behavior, not live AI generation. Production has no test fixture or simulated
provider result. Full device results are recorded separately with the candidate.
[Backend test evidence](AI_BACKEND_TESTS.json) records the eight passing cases,
source hashes and zero live provider requests.

## Needed for live output

Use an account the app owner controls. Keep its provider key on an owned server,
choose a model enabled for that account and deploy an authenticated HTTPS gateway.
Then place only `{"ai_endpoint":"https://YOUR-OWNED-HOST/v1/compose"}` in the
ignored `.signing/services.json`, rebuild and test a real request. The sample
address is not a working service. See [backend setup](../services/ai/README.md).
The loopback development server alone does not provide a public production API.

Provider response/error handling was checked against the official
[generateContent reference](https://aistudio.google.com/api-reference/generate-content)
and [troubleshooting guide](https://aistudio.google.com/docs/troubleshooting).
No Play upload, live AI result or complete feature parity is certified here.

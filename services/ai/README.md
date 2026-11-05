# AI Composer setup

The client has a real HTTPS request/response path in the original Composer panel.
Its default endpoint is empty because no owned AI account/key was supplied.
The delivered build therefore says the service is not set up and sends no draft.
This is not a live-generation acceptance claim.

The provider key belongs only on an owned server. Follow Google's
[key setup](https://ai.google.dev/gemini-api/docs/api-key) and
[generateContent API](https://ai.google.dev/api/generate-content). Choose a model
actually enabled for your project and review its pricing and data terms.

For local backend development, set `GEMINI_API_KEY` and `GEMINI_MODEL` in the server
process environment, then run `python services/ai/server.py`. This starter listens
only on `127.0.0.1:8080`. `python -m unittest discover -s services/ai -v` checks the
HTTP contract with injected transport; it makes no paid provider calls.

Before exposing it, add an owned HTTPS gateway, real app/user authentication,
quotas, budget limits and an appropriate privacy notice. These deployment pieces
are not provided by an extracted reference-app key or an API token inside an APK.
The development server is not a production service.

After the service exists, create the ignored `.signing/services.json`:

```json
{"ai_endpoint":"https://YOUR-OWNED-HOST/v1/compose"}
```

Only `ai_endpoint` is accepted. Provider keys, passwords, URL credentials, query
tokens and HTTP endpoints are rejected. Preparation adds system TLS trust for
that exact host. Rebuild and rerun acceptance; CI currently uses an empty endpoint.
Never commit the provider secret. This sample URL is not an available service.

Protocol: `POST /v1/compose` with JSON `text` (1–4000 characters), `format`
(`Standard`, `Rewrite`, `Shorten`, `Expand`, `Fix grammar`) and `tone`
(`Polite`, `Friendly`, `Professional`, `Casual`). Return `200 application/json`
with `{"text":"generated writing"}`. Errors use non-200 status and no generated text.
Errors also carry a safe `code`, such as `provider_unconfigured`, `access_denied`,
`quota_exceeded`, `timeout`, `response_blocked` or `response_incomplete`. The client
uses fixed messages and never displays arbitrary provider diagnostics. Editing
after an error preserves the draft. Blocked/truncated provider output is rejected.
The client rejects redirects, oversized/empty responses and late results after
the editor changes or Composer closes. It inserts only after the user's Insert tap.

The client/backend do not implement GIF search, photo generation, avatars or
translation accounts; each still needs its own owned provider integration.
The source/account diagnosis and current limits are in
[AI_GENERATE_STATUS.md](../../reference/AI_GENERATE_STATUS.md).

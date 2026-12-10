# MULTI LIVE STUDIO API — Cloudflare Worker

This is an infrastructure scaffold for a low-cost HTTPS backend. It is deliberately **not an OAuth implementation yet**.

Cloudflare provides a `workers.dev` hostname, so a custom domain is not required for initial development. The free plan has usage limits; check the current Cloudflare pricing and limits before relying on it for production.

## Current endpoints

- `GET /health`: basic Worker health.
- `GET /api/v1/readiness`: reports whether database and secret bindings exist.
- Other `/api/*` routes return HTTP 501 until they are implemented and security-tested.

No tokens are accepted or stored by this scaffold. It does not create YouTube broadcasts and must not be connected to the production app as if OAuth were ready.

## Deploy without buying a domain

1. Create a free Cloudflare account and open **Workers & Pages**.
2. Create a Worker named `multi-live-studio-api`; keep its `workers.dev` subdomain enabled.
3. Create a D1 database named `multi-live-studio`.
4. Copy the real D1 database ID into `wrangler.toml` (replace the placeholder).
5. Apply `migrations/0001_initial.sql` to that D1 database.
6. Deploy the Worker from the Cloudflare dashboard editor or using Wrangler from a supported Node.js environment.
7. Open `https://<your-worker>.<your-subdomain>.workers.dev/health` and confirm `ok: true`.
8. Open `/api/v1/readiness`. It should report missing secrets until they are configured.

## Secrets — do not commit them

When OAuth implementation is added, configure these as Worker secrets, not plain variables:

- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`
- `TOKEN_ENCRYPTION_KEY` (random high-entropy key generated for this environment)

Do not paste secrets into GitHub issues, commits, screenshots, or ChatGPT. The client secret and encryption key must never be placed in the Android APK.

## Security gates before OAuth can be enabled

- Implement one-time OAuth state with expiry and replay prevention.
- Use Authorization Code flow with PKCE where applicable and exact redirect URI matching.
- Encrypt refresh/access tokens before database writes; support rotation and revocation.
- Add authenticated app-to-backend session pairing; do not expose connected-account status publicly.
- Add rate limiting, origin policy, audit-safe redacted logs, and deletion/disconnect behavior.
- Implement YouTube Live API create/bind/start/stop only after OAuth tests pass.
- Test denial, expired state, replay, token refresh, revocation, and real eligible channel broadcasts.

## Free-tier caveat

Cloudflare Workers and D1 have quotas and can reject requests when free limits are exceeded. This is suitable for development/prototyping, not a guarantee of unlimited free production hosting. Review:
- https://developers.cloudflare.com/workers/platform/pricing/
- https://developers.cloudflare.com/workers/platform/limits/
- https://developers.cloudflare.com/workers/configuration/routing/workers-dev/

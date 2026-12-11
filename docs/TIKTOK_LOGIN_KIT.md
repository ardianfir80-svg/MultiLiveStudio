# TikTok Login Kit — implementation and owner setup

## What this branch implements

- Official TikTok OpenSDK Android Login Kit dependencies are pinned to 2.4.0.
- Android generates a fresh PKCE verifier and unpredictable OAuth state for each attempt.
- The app starts TikTok authorization through the official SDK.
- The callback is checked against the configured HTTPS redirect URI and the saved state.
- The authorization code and PKCE verifier are sent over HTTPS to the Cloudflare Worker.
- The Worker exchanges the code with TikTok and stores access/refresh tokens encrypted with AES-GCM in D1.
- Android stores only connection metadata (connected flag, open_id and granted scopes), never OAuth tokens.
- TikTok Login Kit authenticates the account; it does not itself grant a general LIVE creation/RTMP-key API.

## GitHub Actions configuration

Set these repository settings before building a test APK:

**Actions secret**
- \`TIKTOK_CLIENT_KEY\`: TikTok app Client Key. This is an app identifier, not the Client Secret.

**Actions variables**
- \`TIKTOK_REDIRECT_URI\`: exact HTTPS redirect URI registered under Android Login Kit in TikTok Developer Portal.
- \`TIKTOK_BACKEND_URL\`: base HTTPS URL of the deployed Cloudflare Worker, without a trailing slash.

If any value is missing, the APK still builds but the app will explain that TikTok Login Kit is not configured. It will not claim the account is connected.

## TikTok Developer Portal

1. Open the registered TikTok app and add the Login Kit product.
2. Configure Android and register the exact HTTPS redirect URI.
3. Confirm package name \`com.multilivestudio.app\`.
4. Register MD5 app signature and SHA-256 signing certificate fingerprint for the actual release signing certificate. If Play App Signing is enabled, use the Play App Signing certificate.
5. Confirm \`user.info.basic\` is enabled.

The redirect URI must match exactly in TikTok Developer Portal, GitHub Actions variable, Android manifest app-link filter, and Cloudflare Worker secret.

## Cloudflare Worker deployment

From \`backend/cloudflare\`:

1. Install dependencies with \`npm install\`.
2. Confirm the D1 database binding in \`wrangler.toml\` points to the intended database.
3. Apply schema: \`npx wrangler d1 migrations apply multi-live-studio-db --remote\`.
4. Set Worker secrets:
   - \`npx wrangler secret put TIKTOK_CLIENT_KEY\`
   - \`npx wrangler secret put TIKTOK_CLIENT_SECRET\`
   - \`npx wrangler secret put TIKTOK_REDIRECT_URI\`
   - \`npx wrangler secret put TOKEN_ENCRYPTION_KEY\`
5. Generate a 32-byte AES key encoded as Base64 with \`openssl rand -base64 32\`; use the output only for \`TOKEN_ENCRYPTION_KEY\`.
6. Deploy with \`npm run deploy\`.
7. Copy the deployed Worker HTTPS URL into the GitHub Actions variable \`TIKTOK_BACKEND_URL\`.

Never add the TikTok Client Secret, encryption key, authorization codes, access tokens, refresh tokens, or stream keys to Git, GitHub Actions variables, the APK, or chat messages. The Client Secret and encryption key belong only in Cloudflare Worker secrets.

## Android App Links

The callback is registered as an HTTPS Android App Link using the host and path parsed from \`TIKTOK_REDIRECT_URI\`. The callback domain must publish a valid \`/.well-known/assetlinks.json\` for package \`com.multilivestudio.app\` and the SHA-256 fingerprint of the signing certificate used by the installed APK.

## Backend endpoint

\`POST /api/v1/oauth/tiktok/exchange\`

JSON body:
- \`code\`
- \`code_verifier\`
- \`redirect_uri\`

The Worker checks the redirect URI against its server-side configuration, exchanges the one-time authorization code with TikTok, encrypts both tokens, and writes them to D1. It returns only connection metadata (open_id, granted scopes and expiry timestamps). Tokens are never returned to Android.

## Remaining acceptance gates

- Token refresh rotation and revocation/disconnect UI are not implemented in this first connection milestone.
- A user-facing account status endpoint and authenticated multi-device account model are not implemented.
- YouTube and Meta/Facebook OAuth are separate integrations.
- TikTok Login Kit does not grant LIVE creation rights. Automatic TikTok LIVE destination creation remains disabled unless TikTok explicitly approves the required product/API access.
- A real login must be tested on a physical Android device with the exact registered redirect URI, signing certificate, deployed Worker and D1 database.

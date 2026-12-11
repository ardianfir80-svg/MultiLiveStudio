# TikTok Login Kit — implementation and owner setup

## What is implemented in this branch

- Official TikTok OpenSDK Android Login Kit dependencies are pinned to 2.4.0.
- Android creates a fresh PKCE verifier and unpredictable OAuth state for each login attempt.
- The app launches the TikTok authorization flow using the official SDK.
- The callback is matched against the configured HTTPS redirect URI and returned state.
- The authorization code and PKCE verifier are sent over HTTPS to the Cloudflare Worker.
- The Worker exchanges the code with TikTok and stores access/refresh tokens encrypted with AES-GCM in D1.
- The Android app stores only the connected flag, TikTok open_id and granted scopes; it does not store OAuth tokens.
- Login Kit is identity authorization only. TikTok has not granted this app a general LIVE creation/RTMP-key API by virtue of login.

## GitHub Actions configuration

Set these repository settings before building a test APK:

**Actions secret**
- `TIKTOK_CLIENT_KEY`: TikTok app Client Key. This is an app identifier; do not put the Client Secret in the Android build.

**Actions variables**
- `TIKTOK_REDIRECT_URI`: exact HTTPS redirect URI registered under the TikTok app's Android Login Kit settings.
- `TIKTOK_BACKEND_URL`: base HTTPS URL of the deployed Cloudflare Worker, without a trailing slash.

If any of these are missing, the app still builds, but the TikTok connect button explains that the integration is not configured and does not pretend the account is connected.

## TikTok Developer Portal

1. Open the registered TikTok app and add the Login Kit product.
2. Configure Android and register the exact HTTPS redirect URI used by the build.
3. Confirm the package name is `com.multilivestudio.app`.
4. Register the MD5 app signature and SHA-256 signing certificate fingerprint for the actual release signing certificate. If Play App Signing is enabled, use the Play App Signing certificate, not the upload key.
5. Confirm the `user.info.basic` scope is enabled.

The redirect URI must match exactly in TikTok Developer Portal, GitHub Actions variable, Android manifest app-link filter, and Cloudflare Worker secret.

## Cloudflare Worker deployment

From `backend/cloudflare`:

1. Install dependencies with `npm install`.
2. Confirm the D1 database binding in `wrangler.toml` points to the intended database.
3. Apply schema: `npx wrangler d1 migrations apply multi-live-studio-db --remote`.
4. Set Worker secrets:
   - `npx wrangler secret put TIKTOK_CLIENT_KEY`
   - `npx wrangler secret put TIKTOK_CLIENT_SECRET`
   - `npx wrangler secret put TIKTOK_REDIRECT_URI`
   - `npx wrangler secret put TOKEN_ENCRYPTION_KEY`
5. Generate a 32-byte AES key encoded as Base64 with `openssl rand -base64 32`; use the output only for `TOKEN_ENCRYPTION_KEY`.
6. Deploy with `npm run deploy`.
7. Copy the deployed Worker HTTPS URL into the GitHub Actions variable `TIKTOK_BACKEND_URL`.

Never add the TikTok Client Secret, encryption key, authorization codes, access tokens, refresh tokens, or stream keys to Git, GitHub Actions variables, the APK, or chat messages. The Client Secret and encryption key belong only in Cloudflare Worker secrets.

## Android App Links

The callback is registered as an HTTPS Android App Link using the host and path parsed from `TIKTOK_REDIRECT_URI`. The callback domain must publish a valid `/.well-known/assetlinks.json` for package `com.multilivestudio.app` and the release signing SHA-256 fingerprint. Use the exact fingerprint of the APK that users install.

## Backend endpoint

`POST /api/v1/oauth/tiktok/exchange`

JSON body:
- `code`
- `code_verifier`
- `redirect_uri`

The Worker verifies the redirect URI against its server-side configuration, exchanges the one-time authorization code with TikTok, encrypts both tokens, and writes them to D1. It returns only connection metadata (open_id, granted scopes and expiry timestamps). Tokens are never returned to Android.

## Not yet enabled / acceptance gates

- Token refresh rotation and revocation/disconnect UI are not implemented in this first connection milestone.
- A user-facing account status endpoint and authenticated multi-device account model are not implemented.
- YouTube and Meta/Facebook OAuth are separate integrations.
- TikTok Login Kit does not grant LIVE creation rights. Automatic TikTok LIVE destination creation remains disabled unless TikTok explicitly approves the required product/API access.
- A real login must be tested on a physical Android device with the exact registered redirect URI, signing certificate, deployed Worker and D1 database.

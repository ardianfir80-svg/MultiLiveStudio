# Official platform account integration plan

## Purpose

Move MULTI LIVE STUDIO from manually entered RTMP destinations toward official, user-authorized account connections. This plan deliberately separates identity login from permission to create and start a live broadcast.

## Verified platform capabilities and constraints

### YouTube

- Use Google OAuth 2.0 for the channel owner.
- Use YouTube Live Streaming API resources to create/manage `liveBroadcast` and `liveStream`, bind them, and transition broadcast state.
- The API returns stream configuration for the authorized channel; keep ingest URLs and stream keys secret.
- The channel owner must authorize the API calls. Enable YouTube Data API v3 in a Google Cloud project and configure OAuth consent, redirect URI, and production verification as applicable.
- Official reference: https://developers.google.com/youtube/v3/live/getting-started

### TikTok

- TikTok Login Kit is OAuth 2.0. Android uses TikTok OpenSDK and PKCE; authorization code plus verifier must be exchanged by a trusted server.
- TikTok client secret and refresh token must remain server-side. Request only approved scopes.
- Login Kit authenticates the user; it does not itself grant a general-purpose Live creation/RTMP-key API. Do not infer LIVE access from successful login.
- Live streaming API access/eligibility must be confirmed with TikTok for the registered app before enabling automatic destination creation.
- Official references:
  - https://developers.tiktok.com/docs/en/login-kit-overview
  - https://developers.tiktok.com/docs/en/login-kit-android

### Facebook

- Meta Graph API exposes Live Video creation for supported targets such as Pages, returning secure stream endpoint fields.
- Account eligibility, target type, permissions, app review, and access level must be validated. Current documentation notes account-age and audience eligibility requirements.
- Implement Page Live Video creation only after a Meta app, OAuth redirect, required permissions, and review are configured. Do not promise personal-profile support by default.
- Official reference: https://developers.facebook.com/docs/graph-api/reference/page/live_videos

### Instagram

- Meta documents Instagram Live media endpoints, but availability depends on the Instagram account type, linked assets, permissions, app review, and current API eligibility.
- Treat Instagram Live creation as gated until the app's actual permissions and account eligibility are confirmed. Do not treat Instagram login alone as Live API access.
- Official reference: https://developers.facebook.com/docs/graph-api/reference/ig-user/live_media/

## Target architecture

1. Android app starts platform authorization using official SDK/browser OAuth.
2. Android receives an authorization code (and PKCE verifier where required), validates callback state, then sends the short-lived code to the trusted backend over HTTPS.
3. Backend exchanges codes, stores refresh/access tokens encrypted, refreshes tokens, and never returns client secrets to Android.
4. Backend exposes a minimal account connection status and platform-specific live-destination creation operation.
5. For each destination, backend returns a short-lived/authorized ingest configuration to the Android app only when the platform API supports it. Android stores any stream key using the existing Android Keystore encrypted preference pattern.
6. Streaming engine starts one independent RTMP/RTMPS destination per authorized target and reports per-target status/reconnect.
7. Disconnect/revoke removes stored credentials and invalidates the connection.

## Security requirements

- Never embed Google, TikTok, or Meta client secrets in the APK.
- Never commit credentials, access tokens, refresh tokens, or RTMP stream keys.
- Use HTTPS only; validate OAuth state; use PKCE for public Android OAuth clients where required.
- Encrypt server-side token storage; restrict logs and redact authorization headers, callback codes, stream URLs, and keys.
- Provide disconnect/revoke and token-expiry states.
- Do not use browser cookies or scrape dashboard pages to simulate OAuth or extract keys.

## Implementation sequence

- [x] Document current manual RTMP limitation and existing reconnect behavior.
- [x] Record official API capabilities and approval boundaries.
- [x] Add a YouTube-first OAuth setup checklist covering required owner configuration, secure callback handling, and acceptance tests (`docs/YOUTUBE_OAUTH_SETUP_CHECKLIST.md`).
- [ ] Add backend deployment and secret-management configuration (requires owner-controlled hosting and domain).
- [ ] Register Google, TikTok, and Meta developer apps; configure package/signing fingerprints and HTTPS callback URLs.
- [ ] Implement and test YouTube OAuth + Live Streaming API first.
- [ ] Implement TikTok Login Kit; enable Live destination only if TikTok grants the required product/API access.
- [ ] Implement Facebook Page Live Video API after permissions/app review.
- [ ] Implement Instagram Live API only after eligibility and permissions are confirmed.
- [ ] Add account connection UI, token refresh/revocation, and multi-destination start/stop.
- [ ] Test actual broadcasts on physical devices and all approved target account types.

## Current state

The current PR adds planning and owner-setup documentation only. It does not claim that OAuth, automatic stream-key retrieval, or platform live creation is implemented. The next coding step is blocked until an owner-controlled HTTPS backend, Google Cloud project/OAuth client, and exact callback URL are configured. No credentials, developer app IDs, callback domain, or backend host are fabricated.

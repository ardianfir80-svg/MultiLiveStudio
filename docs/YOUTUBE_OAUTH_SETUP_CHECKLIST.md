# YouTube OAuth setup checklist (first platform)

This checklist prepares the first real account integration. It does not activate OAuth by itself.

## Current app facts

- Android package/application ID: `com.multilivestudio.app`
- YouTube integration target: YouTube Data API v3 / Live Streaming API
- Android must never contain a Google client secret or a long-lived refresh token.
- The app currently streams to manually entered RTMP/RTMPS destinations. This checklist does not change that behavior.

## Owner setup in Google Cloud

1. Create or select a Google Cloud project owned by the app operator.
2. Enable **YouTube Data API v3**.
3. Configure the OAuth consent screen with the real app name, support contact, authorized domains, privacy policy, and terms URL.
4. Create the OAuth client appropriate to the chosen architecture. For the planned HTTPS backend, create a **Web application** OAuth client and register the exact HTTPS callback URL that the backend will expose.
5. Keep the client secret in the backend's secret manager only. Do not put it in GitHub source, Gradle files, Android resources, screenshots, or chat messages.
6. Request only the YouTube scopes needed for the selected features. The Live Streaming API requires user authorization; the channel must also be enabled and eligible for live streaming.

## Values required before implementation can be activated

Record these in the operator's private deployment notes, not in this repository:

- Google Cloud project ID
- OAuth Web Client ID (not secret)
- Exact HTTPS OAuth callback URL
- Backend base URL
- Authorized privacy-policy and terms domains
- SHA-256 fingerprint of the Android signing certificate used for the distributed build (debug and release fingerprints differ)

The OAuth client secret must be added directly to the backend secret manager. Never send it to the app developer through chat or commit it.

## Planned authorization and broadcast flow

1. Android opens the Google authorization flow in a system browser / supported identity library, not an embedded WebView.
2. The callback returns an authorization response. The flow validates a one-time, unpredictable `state` value.
3. The authorization code is sent over HTTPS to the backend.
4. The backend exchanges the code and stores refresh credentials encrypted server-side.
5. The backend creates a YouTube `liveBroadcast` and `liveStream`, binds them, and returns only the ingest configuration required by the Android streaming service.
6. Android stores any returned stream key with the existing Android Keystore-backed encrypted preference mechanism.
7. Disconnect revokes or deletes server-side credentials and clears local stream configuration.

## Acceptance tests before enabling the UI

- OAuth cancel and denial return safely to the app.
- Invalid, missing, replayed, or mismatched `state` is rejected.
- No client secret, authorization code, access token, refresh token, ingest URL, or stream key appears in logs.
- Token refresh and revocation are tested.
- A channel without Live eligibility receives a clear actionable error.
- Create, bind, test, start, and stop are tested on a real eligible YouTube channel.
- Manual RTMP destinations continue working when YouTube OAuth is not configured.

## Current blocker

No owner-controlled backend URL, Google Cloud project, OAuth client, or callback URL has been supplied/configured yet. Therefore the application must remain in manual RTMP mode; a fake callback or placeholder credential must never be used to pretend account linking works.

## Official references

- https://developers.google.com/youtube/data/live/getting-started
- https://developers.google.com/youtube/data/guides/authentication
- https://developers.google.com/identity/protocols/oauth2/resources

# TikTok Login Kit integration

## Verified Android SDK setup

The app uses the official TikTok OpenSDK Android Login Kit artifacts at version 2.4.0 and the official AwemeOpenSDK Maven repository. Application ID: `com.multilivestudio.app`.

The successful CI build confirms dependency resolution and packaging only. Interactive TikTok login is not active yet.

## Build-time configuration added

Generated `BuildConfig` fields are now available:

- `TIKTOK_CLIENT_KEY`
- `TIKTOK_REDIRECT_URI`
- `TIKTOK_LOGIN_CONFIGURED`

Configure GitHub repository settings:

1. Add Actions secret `TIKTOK_CLIENT_KEY` using the Client Key from TikTok Developer Portal.
2. Add Actions variable `TIKTOK_REDIRECT_URI` using the exact HTTPS redirect URI registered for Android Login Kit.
3. Run the Android workflow again.

For local builds, use Gradle properties `tiktokClientKey` and `tiktokRedirectUri`. Do not put credentials in tracked files. Client Key is an app identifier, not a Client Secret. Never add `client_secret`, access tokens, or refresh tokens to the Android app or build output.

Gradle validates that a configured redirect URI is HTTPS and has no user information or fragment. If either value is absent, the app builds with Login Kit marked unconfigured.

## Still required before enabling live login

1. Add Login Kit product to the TikTok app in Developer Portal.
2. Confirm and register the exact HTTPS redirect URI.
3. Register release signing MD5 (32 hexadecimal characters without colons) and SHA-256 for the actual distributed signing certificate. If Google Play App Signing is enabled, use the Play App Signing certificate fingerprints.
4. Provide a trusted HTTPS backend endpoint for exchanging authorization code and PKCE verifier for tokens.

## Required Android authorization flow

1. Create `AuthApi(activity)`.
2. Generate a fresh PKCE verifier with `PKCEUtils.generateCodeVerifier()` for each authorization attempt.
3. Create `AuthRequest(clientKey, scope, redirectUri, codeVerifier)`, starting with approved `user.info.basic`.
4. Call `authorize()` using `AuthMethod.TikTokApp` or `AuthMethod.ChromeTab`.
5. Receive the callback in an activity matching the registered HTTPS redirect URI and parse it with `getAuthResponseFromIntent()`.
6. Validate returned state and handle errors.
7. Send authorization code and PKCE verifier to the trusted backend over HTTPS. Exchange and store tokens server-side only.
8. Mark the account connected only after backend confirmation.

No callback activity or hard-coded redirect filter is added until the exact registered URI is known, avoiding a callback that cannot match TikTok Developer Portal settings.

## Official references

- https://developers.tiktok.com/docs/en/login-kit-android-quickstart-v2
- https://developers.tiktok.com/docs/en/mobile-sdk-android-quickstart
- https://developers.tiktok.com/docs/en/login-kit-manage-user-access-tokens
- https://github.com/tiktok/tiktok-opensdk-android

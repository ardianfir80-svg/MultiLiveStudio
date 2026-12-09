# TikTok Login Kit integration status

This project uses the current TikTok OpenSDK Android artifacts (not the retired legacy OpenSDK):

- `com.tiktok.open.sdk:tiktok-open-sdk-core:2.3.1`
- `com.tiktok.open.sdk:tiktok-open-sdk-auth:2.3.1`
- Maven repository: `https://artifact.bytedance.com/repository/AwemeOpenSDK`

The app's Android application ID is `com.multilivestudio.app`. TikTok package visibility declarations are present in the manifest.

## Values still required from the TikTok Developer Portal

Do not replace these with sample/demo credentials:

1. **Client Key** from the app's Credentials section.
2. **Android redirect URI** configured under the Login Kit product. It must be an HTTPS URI and must match exactly between the portal and app.
3. **Release signing certificate fingerprints** for the APK that will be submitted. TikTok asks for the MD5 digest (32 hex characters, no colons) and SHA-256 fingerprint.

The repository currently has no confirmed Client Key or registered redirect URI, so the login callback activity and manifest deep-link filter must not be guessed or hard-coded yet. Once the real redirect URI is known, its HTTPS host/path can be wired to the callback activity.

## Required authentication flow

1. Generate a fresh PKCE verifier for each login attempt using TikTok's `PKCEUtils`.
2. Create `AuthApi` and `AuthRequest` with the Client Key, approved scope (initially `user.info.basic`), registered redirect URI, and verifier.
3. Call `authorize` using TikTok App or Chrome Tab.
4. Parse the callback with `getAuthResponseFromIntent`; reject empty authorization codes and handle errors.
5. Send the authorization code and PKCE verifier to a trusted HTTPS backend for token exchange.
6. Keep the TikTok Client Secret and refresh token on the backend only. Never put the Client Secret in the Android app, Git history, or logs.

## Build configuration

The SDK dependencies are staged in Gradle. The interactive authorization flow is not enabled yet because the portal credentials, exact redirect URI, and release signing identity are not confirmed. This is intentional: an incorrect callback URI or signing fingerprint causes TikTok to reject the client.

Official references:
- https://developers.tiktok.com/docs/en/mobile-sdk-android-quickstart
- https://developers.tiktok.com/docs/en/login-kit-android-quickstart-v2
- https://developers.tiktok.com/docs/en/login-kit-manage-user-access-tokens
- https://github.com/tiktok/tiktok-opensdk-android

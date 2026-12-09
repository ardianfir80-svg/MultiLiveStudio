# TikTok Login Kit integration status

## Current implementation status

The Android project currently includes TikTok OpenSDK Android Login Kit dependencies at version **2.4.0**:

- `com.tiktok.open.sdk:tiktok-open-sdk-core:2.4.0`
- `com.tiktok.open.sdk:tiktok-open-sdk-auth:2.4.0`
- Maven repository: `https://artifact.bytedance.com/repository/AwemeOpenSDK`

The dependencies resolve and the Android CI build succeeds. This confirms build compatibility only; it does **not** mean that TikTok account login or OAuth is implemented or working yet.

The app application ID is `com.multilivestudio.app`. TikTok package visibility declarations are present in the Android manifest. The current platform buttons still open TikTok's website, and TikTok streaming selection currently uses the app's manual RTMP workflow.

## Required values from TikTok for Developers

Do not use sample credentials or guess callback values. Before enabling the interactive Login Kit flow, obtain and verify:

1. **Client Key** from the TikTok app's Credentials section.
2. **Exact Android redirect URI** configured for Login Kit. It must match the value used by the app exactly.
3. **Release signing certificate MD5 fingerprint** (32 hexadecimal characters without colons) and SHA-256 fingerprint for the actual release keystore used to sign the distributed APK.

The repository does not currently contain a confirmed Client Key, registered redirect URI, or confirmed release signing fingerprint. Therefore, no callback activity, deep-link filter, or production authorization request should be hard-coded yet.

## Required authentication flow

Once the portal configuration is complete:

1. Generate a fresh PKCE verifier for each authorization attempt using the API supported by the pinned SDK version.
2. Create the SDK authorization request using the real Client Key, approved scopes (start with `user.info.basic`), exact redirect URI, and PKCE challenge/verifier as required by the SDK.
3. Launch authorization through the supported TikTok app / Chrome Tab flow.
4. Handle the callback in a dedicated activity; validate state, errors, and the returned authorization code.
5. Exchange the authorization code and PKCE verifier on a trusted HTTPS backend.
6. Keep the TikTok Client Secret and refresh/access tokens off the Android client where possible; never commit secrets or write them to logs.

Do not mark the account as connected until the backend has successfully validated the authorization and returned a safe application session.

## Next steps

- Add the real Client Key through a build-time configuration mechanism after it is supplied.
- Register and verify the exact redirect URI in TikTok for Developers.
- Confirm the release signing certificate fingerprint from the release keystore.
- Implement and test the callback and token exchange against the official TikTok Login Kit documentation.
- Update the privacy policy and data-safety disclosures before enabling collection or processing of TikTok profile data.

## Official references

- https://developers.tiktok.com/docs/en/mobile-sdk-android-quickstart
- https://developers.tiktok.com/docs/en/login-kit-android-quickstart-v2
- https://developers.tiktok.com/docs/en/login-kit-manage-user-access-tokens
- https://github.com/tiktok/tiktok-opensdk-android

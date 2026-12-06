# Google Play Data safety — worksheet (review before submission)

This is a preparation worksheet, **not a completed legal declaration**. Re-check the exact release APK/AAB, all transitive SDKs, and current Google Play Console questions before submitting.

## Current app behavior to disclose

- The app does not provide developer-operated accounts, cloud storage, advertising, or analytics in the current build.
- The user can explicitly start a manual RTMP/RTMPS broadcast. During that session, camera video and microphone audio are transmitted to the RTMP/RTMPS server and stream key entered by the user.
- The configured stream URL and stream key are stored locally encrypted with AES-GCM using Android Keystore. They are sent to the user-selected RTMP endpoint as required to establish the stream.
- Local photos, videos, and audio can be browsed for preview/playback. The current broadcast encoder uses the device camera and microphone; it does not automatically upload the local media library to the app developer.
- No ads or analytics SDK is intentionally included in the current dependency list.

## Data types requiring careful review

| Data type | Current behavior | Play Console review |
|---|---|---|
| Photos and videos | Accessed locally for user-selected preview/playback; camera video is transmitted only after the user explicitly starts a broadcast. | Review whether the current Google form treats user-initiated streaming as sharing. |
| Audio files / voice or sound recordings | Audio library can be played locally; microphone audio is transmitted only during a user-started broadcast. | Review whether this is considered sharing with the destination service. |
| Authentication information | RTMP stream key is stored encrypted locally and sent to the destination server to authenticate the stream. | Confirm the appropriate category and disclosure with the current form. |
| App activity / diagnostics | No analytics or diagnostic SDK is intentionally included. | Verify the final dependency tree and SDK behavior. |

## Before completing the form

1. Inspect the final release AAB and its full dependency/SDK inventory.
2. Confirm how Google Play classifies explicit user-initiated live streaming to a server selected by the user.
3. Declare all data transmitted to third-party RTMP destinations accurately; do not answer “no data shared” without checking this point.
4. Confirm whether any data is processed ephemerally, retained by the receiving platform, or linked to a user/account.
5. Keep the privacy policy consistent with the final declarations.
6. Revisit this worksheet whenever advertising, analytics, platform APIs, cloud services, or account features are added.

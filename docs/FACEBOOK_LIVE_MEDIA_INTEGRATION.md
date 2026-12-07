# Facebook Live media-source integration

## Product requirement

Facebook is a broadcast destination inside MULTI LIVE STUDIO. The broadcast source must be the app's existing media tools, not Android screen capture/gameplay.

Supported source modes:
1. **Video player** — selected local video, with repeat and the existing video volume/mute control.
2. **Music player** — optional background music, independently start/replace/mute and independently controlled volume while video continues.
3. **Live camera** — front or rear camera with microphone audio.
4. **Video + music** — video remains the visual source while optional music is mixed into the outgoing stream.
5. **Camera + music** — live camera remains the visual source while optional music is mixed into the outgoing stream.

The music source is optional and must be independently controllable without stopping the video or camera source.

## Current repository implementation (verified)

- `MainActivity` and `PlaybackService` provide local video/music playback controls.
- `RtmpBroadcastService` currently creates a `MultiCamera2` camera stream and sends it to manually configured RTMP destinations.
- The RTMP encoder currently captures camera + microphone. The existing local video and music playback are not routed into the RTMP encoder.
- README explicitly documents that video/music volume controls are local playback controls and are not mixed into RTMP audio.
- Platform selection currently stores manually configured RTMP endpoints. It is not Meta OAuth and does not create a Facebook Live broadcast through Graph API.

Therefore, do not label the feature as integrated or working until the media pipeline and an actual Facebook test broadcast have passed.

## Implementation design

### A. Broadcast media pipeline

Introduce a single broadcast source pipeline with explicit source selection:
- `VIDEO`: render the selected video into the encoder's video input.
- `CAMERA`: render the selected camera into the encoder's video input.
- Optional `MUSIC`: decode the selected audio track and mix it with source audio using a PCM mixer before AAC encoding.
- Preserve separate video and music gain/mute controls. Do not change the user's local playback settings as a side effect of changing broadcast mix levels.
- Keep audio timestamps monotonic and synchronize audio/video clocks. Handle pause, seek, loop, replacement, and end-of-file without terminating the broadcast.
- Keep camera microphone audio available only in camera mode; avoid accidental microphone capture in video-player mode unless explicitly selected by the user.
- Continue using the foreground service and never put stream keys in notifications or logs.

Before implementing, inspect the exact RootEncoder 2.8.2 APIs available in the dependency. Do not assume the camera-only `MultiCamera2` class accepts a custom decoded video/audio source. If it does not, use the library's supported custom OpenGL/MediaCodec input path or introduce a dedicated mux/encoder pipeline; do not fake this by screen-capturing the app.

### B. Facebook destination

Phase 1: Facebook Live Producer RTMPS
- Add a clearly named Facebook destination using the RTMPS server URL and stream key obtained by the user from Meta's Live Producer.
- Reuse the existing encrypted endpoint storage and RTMPS transport.
- Explain that a stream key is a secret; keep it encrypted at rest, mask it in UI, and never log it.
- Validate RTMPS and provide a test/connection status.
- This phase is manual RTMPS, not Facebook account OAuth.

Phase 2: Official Meta account workflow (separate work)
- Evaluate current Meta Graph API Live Video creation and permissions for the app's intended account/page targets.
- Implement Meta Login/OAuth only after configuring a Meta app, redirect URI, app domains, privacy policy, and required permissions.
- Create/select a supported Page Live Video through Graph API and retrieve the secure stream endpoint/key without exposing secrets.
- Complete Meta App Review / business verification requirements where applicable.
- Do not promise personal-profile streaming or all account types until confirmed against current Meta API capabilities and permissions.

## Acceptance criteria

1. User can choose Video Player, Music Player, or Live Camera as the broadcast source.
2. Video Player output—not the camera preview—is what viewers receive in video mode.
3. Music is optional and can be changed/muted independently while video continues.
4. Video and music broadcast gains are independent and audible at the receiver.
5. Camera mode sends live camera video and selected audio correctly.
6. Switching source while live either works without disconnecting or clearly requires a safe stop/restart; never silently send a different source.
7. Facebook RTMPS connection is verified in an actual Facebook Live test, not merely a successful local preview.
8. No stream key appears in logs, crash reports, notifications, screenshots, or exported diagnostics.
9. Test on at least two Android devices and verify background operation, audio focus, thermal behavior, network loss/reconnect, and stop behavior.

## Current implementation status (partial)

The media-file RTMP path has been added on branch `feature/media-source-rtmp`:
- When a local video URI is selected, the broadcast service uses RootEncoder `MultiFromFile` and sends the decoded file video to the same configured RTMP destinations. This is a media decoder/encoder path, not Android screen capture.
- If a music URI is also selected, its audio track is used as the outgoing audio source while the selected video supplies the picture. This currently **replaces** the video's original audio; it is not a simultaneous PCM mix.
- If no music is selected, the video file's own audio track is used when present; a video with no audio track can be sent without audio.
- The existing camera + microphone RTMP path remains available when no video file is selected.
- The file broadcast uses the mediaPlayback foreground-service type; camera/microphone permissions are not required for this file-source path.

Still not implemented / not verified:
- Camera + music mixing and music-only broadcast with a generated visual.
- Simultaneous mixing of original video audio + background music, independent outgoing video/music gain and mute controls.
- A receiver-side LIVE test on Facebook, TikTok, Instagram, or YouTube, and physical-device validation.
- Platform OAuth/API integrations. Destinations remain manually configured RTMP/RTMPS server + stream key, subject to each platform/account's eligibility.

Do not represent the overall requested integration as complete until the remaining items above are implemented, the Android build passes, and receiver-side tests have been completed.

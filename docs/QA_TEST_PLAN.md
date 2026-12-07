# QA test plan — MULTI LIVE STUDIO

This plan must be run on physical Android devices before public release. Automated build success is not a substitute for device testing.

## Installation and permissions
- [ ] Install the signed APK over a clean device profile.
- [ ] Launch with all permissions denied; confirm the app remains usable and explains unavailable features.
- [ ] Grant/revoke camera and microphone permissions.
- [ ] Android 13+: allow and deny notification permission; verify music and broadcast controls behave safely.
- [ ] Android 13 (API 33): verify image, video, and audio buttons request the matching READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, and READ_MEDIA_AUDIO permissions.
- [ ] Android 14+: test full and selected-photo/video access for the media library.
- [ ] Android 6–12: test legacy shared storage access and media listing.

## Media library and player
- [ ] Open image and video gallery; confirm thumbnails and filenames match the selected item.
- [ ] Select several videos from the quick library; confirm each selection replaces the previous preview.
- [ ] Test a large video, rotated video, unsupported codec, deleted media, and unavailable URI.
- [ ] Confirm video looping, play, and pause behavior.
- [ ] Set video volume to 0%, 30%, and 100%; confirm mute/unmute and persistence after app restart.
- [ ] Set music volume to 0%, 30%, and 100%; confirm mute/unmute, live changes during playback, and persistence after app restart.
- [ ] Confirm changing music volume does not change video volume, and vice versa.
- [ ] Confirm local volume controls are not presented as RTMP broadcast audio mixing.
- [ ] Play music, minimize app, lock screen, pause/resume/stop from notification.
- [ ] Test incoming call/audio focus interruption and Bluetooth headset route changes.
- [ ] Deny notification permission and confirm no crash or false success state.

## Camera and manual RTMP/RTMPS
- [ ] Test front and rear cameras on more than one device.
- [ ] Verify camera and microphone permission prompts happen before capture.
- [ ] Confirm the broadcast disclosure is visible before the user starts sending.
- [ ] Test one RTMP destination and then two or more RTMP destinations.
- [ ] Test RTMPS destination, invalid host, invalid port, empty key, and malformed URL.
- [ ] Confirm one destination failing does not silently report all destinations as connected.
- [ ] Confirm status and notification reflect connect, auth failure, disconnect, and stop.
- [ ] Minimize app and lock screen; verify broadcast continues and stop action ends all streams.
- [ ] Switch camera while streaming.
- [ ] Test Wi-Fi to mobile data transition, weak upload, packet loss, and reconnect.
- [ ] Confirm Stream Keys are never printed in logs, notifications, or user-facing errors.

## Regression checks added during implementation
- [ ] Stop a screen/game broadcast, then start a second screen/game broadcast without force-stopping the app; verify the second session can be stopped normally.
- [ ] Configure two RTMP destinations; verify each destination keeps its own connecting/connected/failed/auth-rejected/disconnected state and one destination's callback does not overwrite the others.
- [ ] Reconnect after one destination fails while another remains connected; verify the displayed aggregate count is accurate.

## Security and lifecycle
- [ ] Enable app lock and verify it on cold launch and after returning from background.
- [ ] Verify app lock behavior after cancelling device credential prompt.
- [ ] Save, read, and delete RTMP credentials; clear app data and verify key invalidation is handled safely.
- [ ] Verify backup is disabled and cleartext network policy remains enabled.
- [ ] Test rotation, multi-window, process recreation, low memory, and force-stop.
- [ ] Run a dependency/SBOM scan and independent security review.

## Release and store
- [ ] Review the final AAB, signing certificate, package ID, version code, and target API.
- [ ] Verify privacy policy and terms URLs on a public browser.
- [ ] Complete Data safety based on the final binary and explicit user-initiated RTMP transmission.
- [ ] Capture genuine screenshots from the final app on a physical device.
- [ ] Complete content rating, target audience, app access, and support contact details.
- [ ] Run internal testing before any production rollout.

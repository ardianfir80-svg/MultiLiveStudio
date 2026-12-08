# AI Developer Instructions — MultiLiveStudio

## Product scope
- This is an Android live-streaming and local-media application.
- Preserve the existing application ID `com.multilivestudio.app`, current package structure, media workflow, and release/signing configuration.
- Do not describe manual RTMP/RTMPS as official platform OAuth/API integration. Keep the documented distinction between manual streaming and official account integration.

## Platform and build
- Primary platform: Android. Do not claim Windows or Web support unless a real implementation is added and tested.
- Use the repository's existing Gradle/Android toolchain and GitHub Actions workflows.
- Run unit tests and `assembleDebug` for changes; run the release build only when signing configuration is available.
- Device camera, microphone, foreground-service, background playback, network resilience, and actual RTMP streaming require real-device testing. A successful compile alone does not verify these behaviors.

## Coding workflow
1. Inspect README, source modules, permissions, services, Gradle files, and current workflows.
2. Preserve existing media and streaming behavior unless the request explicitly changes it.
3. Make small, isolated changes; do not replace working modules with placeholders.
4. Run tests, lint/static checks where configured, and build the debug APK.
5. Report tested devices/OS versions, workflow run, commit, artifact, and unverified behavior.

## Security and privacy
- Keep stream keys and platform credentials encrypted using the existing Android Keystore-based design.
- Never log, commit, or expose stream keys, OAuth tokens, or passwords.
- Request only permissions needed for the feature and explain any permission changes.

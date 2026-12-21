# Lucksoy

Lucksoy is an Android assistant foundation built with Kotlin and Jetpack Compose.

## Build an APK
GitHub Actions builds a debug APK on every push to main and on manual runs:
1. Open the Actions tab.
2. Select Build Lucksoy APK.
3. Open a successful run and download the Lucksoy-debug-apk artifact.
4. Extract the ZIP and install app-debug.apk.

Requirements for local builds: JDK 17, Android SDK platform 35, Gradle 8.9.

## Current implementation
- Dark purple/blue Compose interface.
- Conversation screen with local demonstration replies.
- Catalog of 20 specialist agent roles.
- Android speech-recognition handoff with runtime microphone permission.
- About screen documenting current scope.

## Limitations
This is an initial runnable foundation, not yet a full online AI assistant. Replies are local demonstrations; no LLM/API connection, persistent memory, app-launch automation, messaging/calling automation, default-assistant gesture integration, or advanced device controls are implemented. These require deliberate integrations, secure credential storage, runtime permissions, and device testing. The app does not claim to perform actions it cannot perform.
# Foxy Is Watching

Native Android port of the "1 in 10000 chance of Foxy jumpscare per second" idea.

## Features
- Checks the configured probability once per second.
- Android foreground service with a persistent notification.
- Jumpscare overlay over other apps after the user grants Android's overlay permission.
- Attempts to restart after boot where Android permits it.
- Configurable chance per second (for example `1/10000`) and volume.
- Manual jumpscare test.
- No in-app stop button, as requested.

## Android limitations
No ordinary Android app can guarantee permanent execution. Android, battery management, force-stop, permission revocation, and manufacturer-specific process management can stop it. This app does not attempt to bypass those controls. The overlay is shown only while the display is interactive and the device is unlocked; Android does not guarantee overlays over secure lock-screen surfaces. The foreground notification remains visible while the service is running.

## Build
GitHub Actions builds a debug APK on pushes to `mobile` and uploads it as an artifact.

## Assets and licensing
The application source is licensed under MIT. The included Foxy atlas and jumpscare audio are third-party FNAF-related assets; their copyright remains with their respective rights holders. Their presence in this repository does not grant permission to redistribute them. Do not publish APKs containing these assets unless you have the necessary rights.

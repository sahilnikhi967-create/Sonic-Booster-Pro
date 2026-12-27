# Sonic Booster Pro

Native Android audio engine built with Kotlin, Jetpack Compose (Material 3), AndroidX Media3 ExoPlayer, and Preferences DataStore.

## Architecture
- **SYSTEM 1 — In-App Audio Engine (`audio/`):** Attaches real `Equalizer`, `BassBoost`, and `LoudnessEnhancer` instances exclusively to the active `ExoPlayer` audio session, with soft-knee gain limiting and Android 13+ `Spatializer` capability inspection.
- **SYSTEM 2 — Compatibility Diagnostics (`AudioCompatibilityManager`):** Queries `AudioEffect.queryEffects()` and `AudioManager.getDevices()`, explains Android platform limits honestly, and never attaches insert effects to session ID `0` or uses microphone capture.
- **Music Player (`player/` & `service/`):** Single shared `ExoPlayer` hosted with a foreground `MediaSessionService`, permission-aware `MediaStore` discovery, zero-permission SAF audio file picker, queue management, audio focus handling, and headphone disconnect pause.
- **Zero-Permission Visualizer (`PcmTelemetryAudioProcessor`):** Pass-through Media3 `BaseAudioProcessor` tapping decoded PCM samples directly from ExoPlayer to power Spectrum, Waveform, Circular, Bass Pulse, and Neon Particles styles with zero `RECORD_AUDIO` permission.
- **Persistence (`data/`):** Offline-first Preferences DataStore with JSON export/import validation and safe default reset.

## Permissions (Least Privilege)
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `POST_NOTIFICATIONS` (Android 13+ playback notification)
- `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`)

No microphone, location, contacts, or network tracking permissions are requested.

## Build & Test Commands
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

See [BUILD_DOCS.md](BUILD_DOCS.md) for release signing configuration and the physical-device testing checklist.

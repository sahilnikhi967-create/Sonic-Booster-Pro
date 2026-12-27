# Build & Device Testing Documentation

## 1. Prerequisites
- Android Studio / JDK 17+ (or JDK 11+ compatible with AGP)
- `ANDROID_SDK_ROOT` configured by your build environment (do **not** commit `local.properties`).

## 2. Debug APK Build
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

## 3. Release APK Configuration
The `release` signing config reads credentials from environment variables:
- `KEYSTORE_PATH` (path to your `.jks` keystore)
- `STORE_PASSWORD`
- `KEY_PASSWORD`

```bash
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=*** KEY_PASSWORD=*** ./gradlew :app:assembleRelease
```

## 4. Automated Local Verification (JVM / Robolectric)
```bash
./gradlew :app:testDebugUnitTest
```
Includes:
- `PresetRepositoryTest` — 11 presets and 10-band interpolation onto variable hardware band counts
- `AppSettingsAndGainTest` — Safe/Normal/Boost clamping, soft-knee limiter math, JSON export/import
- `MusicQueueTest` — queue deduplication, reorder, removal, and timecode formatting
- `SonicBoosterRobolectricTest` — session-0 rejection, non-global compatibility report, effect lifecycle safety

## 5. Physical Device Testing Checklist
These scenarios require real Android audio hardware (cannot be fully verified on headless JVM):
1. First launch (dark theme, default safe gain, empty library state).
2. Grant `READ_MEDIA_AUDIO` / `POST_NOTIFICATIONS` and verify `MediaStore` scan.
3. Deny audio permission and confirm zero-permission **Open Audio File** picker still plays.
4. No music files present — confirm empty-state artwork and messaging.
5. Real music playback, seek, shuffle, repeat, and queue reorder/remove.
6. Background playback when switching apps.
7. Lock-screen and notification transport controls.
8. Headphone unplug pause (`ACTION_AUDIO_BECOMING_NOISY`).
9. Bluetooth A2DP connection/disconnection output route update & Spatializer refresh.
10. Real-time 10-band Equalizer audible changes & hardware band count readout.
11. BassBoost toggle, strength slider, and Low/Medium/High/Custom presets.
12. Effect unavailable / control loss behavior (test alongside another EQ app).
13. Audio session replacement across consecutive tracks.
14. Audio focus loss (phone call, alarm, navigation ducking).
15. Screen rotation & tablet/foldable `NavigationRail` adaptation.
16. Process death / app restart and DataStore settings restoration.
17. Settings Export JSON, Import JSON, and Reset All Defaults.
18. Device Compatibility screen accurately reports unsupported system-wide mode.

# ZeeLux HillRider

**Conquer Every Hill. Master Every Ride.**

A 2D side-scrolling physics-based hill-climbing racing game built natively for Android in **Kotlin & Jetpack Compose** with a custom 60 FPS sub-stepped vehicle physics engine, offline procedural `AudioTrack` sound synthesizer, and local JSON save persistence.

> Note: Built natively with Kotlin, Jetpack Compose `Canvas`, and Gradle (rather than HTML5/Capacitor) so the app runs at smooth native frame rates directly in Android and builds directly to APK/AAB.

## Features

- **11 Unlockable Vehicles** across 3 categories with distinct physics:
  - **Motorbikes:** Dirt Bike, Sports Bike, Heavy Bike, Super Bike
  - **Cars:** Off-Road Jeep, Rally Car, Sports Car, 4x4 SUV
  - **Monster Trucks:** Classic Monster, Heavy Monster, Extreme Monster
- **6 Distinct Worlds & 36 Levels:**
  1. Green Hills
  2. Desert Storm
  3. Snow Mountain (low grip ice)
  4. Rocky Canyon
  5. Volcano Valley (drifting embers & moving crushers)
  6. Sky Tracks (low gravity & chasms)
- **4 Game Modes:** Adventure, Endless Hill, Time Attack, and Stunt Pro
- **6 Individual Upgrade Categories** per vehicle (Engine, Tires, Suspension, Fuel Tank, Brakes, Balance) with before/after stat previews
- **Custom 2D Physics & Controls:** Dual-wheel spring-damper suspension, wheelies, front/back flips, big air combos, crash & fuel detection, continuous multi-touch Gas/Brake pedals, optional Air Rotation buttons, optional calibrated Tilt Controls (`SensorManager`), and pinch-to-zoom camera
- **Offline Audio:** Synthesized dynamic engine sound, background music loop, and crisp SFX with separate Music & SFX volume controls
- **Persistent Local Save:** Automatically saves coins, unlocked vehicles, upgrades, stars, best distances, high scores, and settings

## Build the Debug APK

### Option 1: GitHub Actions (Automatic)
Push this project to GitHub. The included workflow (`.github/workflows/build-apk.yml`) automatically runs unit tests, builds `:app:assembleDebug`, and uploads `ZeeLux-HillRider-Debug-APK` as a downloadable artifact.

### Option 2: Locally with Gradle
```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

`debug.keystore` is excluded by `.gitignore`. Both GitHub Actions and the root Gradle `ensureDebugKeystore` task automatically restore `debug.keystore` from `debug.keystore.base64` (or generate a standard debug keystore via `keytool` if missing), so no manual upload or signing secrets are required for debug builds.

## Signed Release APK / AAB
1. Create an upload keystore:
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` as environment variables (or GitHub Actions secrets).
3. Run:
   ```bash
   ./gradlew :app:bundleRelease   # For Google Play AAB
   ./gradlew :app:assembleRelease # For signed APK
   ```

# Rubik's Cube Master (Android)

A native Android 3×3 Rubik's Cube helper with a premium black interface. V1 includes manual sticker entry, camera-assisted color sampling, a local Kociemba two-phase solver, and step-by-step move explanations.

## V1 features

- Manual entry for all six faces (54 stickers), with fixed face centers and per-color counts.
- CameraX live preview and one-face-at-a-time color sampling.
- On-device solving using the pinned `cs0x7f/min2phase` Java implementation.
- Cube color-count validation plus solver validation for impossible states.
- Move-by-move notation, beginner-friendly turn instructions, previous/next controls, and copyable move sequence.
- A short beginner layer-by-layer learning guide.
- Premium dark Jetpack Compose interface.

## Important camera note

The camera scanner estimates sticker colors from the center of each square. Lighting, glare, shadows, stickers, and camera angle can affect the estimate. Review and correct all 54 stickers in Manual Input before solving; camera output is not guaranteed to be correct automatically.

## Not yet in V1

A fully animated 3D cube that applies every move, advanced camera color calibration, and a more detailed scan-review workflow are planned follow-up improvements. Test on real devices before distributing a release build.

## Build

1. Open this repository in a recent Android Studio version with JDK 17 or newer.
2. Allow Gradle sync and install Android SDK Platform 36 and Build Tools 36.0.0 if Android Studio requests them.
3. Build the debug variant from Android Studio, or run:
   - Linux/macOS: `sh gradlew assembleDebug`
   - Windows: `gradlew.bat assembleDebug`
4. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The first build needs internet access to download Gradle, Android dependencies, and the pinned solver source files. After setup, cube solving itself runs on-device and does not need an internet connection.

## GitHub Actions

The workflow at `.github/workflows/android-debug.yml` runs unit tests and assembles a debug APK on pushes, pull requests, and manual workflow dispatch. When the run succeeds, download the `RubiksCubeMaster-debug-apk` artifact from the Actions run page.

## Face order

The solver uses Kociemba facelet order `U, R, F, D, L, B`, with nine stickers per face. Follow the orientation hints on the camera screen. Always verify the scanned colors and face orientation before solving.

## Third-party code and licensing

The two-phase solver sources are fetched from [cs0x7f/min2phase](https://github.com/cs0x7f/min2phase) at pinned revision `4d183b9eff8119cac72bc50ef35a7d8990740e06`. Upstream source notices require GPL-3.0-or-later; see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

The MIT-licensed [0x1DA9430/CubeSolver](https://github.com/0x1DA9430/CubeSolver) repository was reviewed for high-level UI and validation ideas only. Its source files and assets are not copied into this project.

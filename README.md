# Rubik's Cube Master (Android)

Native Android 3x3 Rubik's Cube solver starter.

## Planned V1 features
- Premium black Jetpack Compose interface
- Manual entry for all 54 stickers
- Camera-assisted face color sampling with user correction
- Offline Kociemba two-phase solving
- Move-by-move explanations and beginner lessons

## Project source package
The Android Studio starter ZIP is available in the ChatGPT conversation as **RubiksCubeMaster-Android-starter.zip**. Extract it and upload its contents to this repository (not the ZIP itself) to make the source tree buildable.

## Build
Open the project root in Android Studio, allow Gradle sync, then run:
`./gradlew assembleDebug`

The debug APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

The solver source is fetched from the pinned upstream revision of https://github.com/cs0x7f/min2phase at build time. The first build needs internet; cube solving inside the installed app is designed to work offline.

## Current status
Repository initialized. This README is a bootstrap commit; the full Android source tree and build workflow still need to be uploaded before GitHub Actions can produce an APK.

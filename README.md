# Chicken Mod Lab

Android app for importing and organizing personal Chicken Gun mod packs.

## Build

Open the project in Android Studio or run:

```bash
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Import format

Choose a ZIP archive renamed to `.cgmod`, or a normal `.zip` file. The archive may contain a root-level `manifest.json`:

```json
{
  "name": "My item pack",
  "itemName": "Neon helmet",
  "version": "1.0",
  "description": "A personal offline pack"
}
```

Supported asset extensions are JSON, MD, TXT, PNG, JPG/JPEG, WEBP, OGG, WAV, MP3, OBJ, MTL, GLB, GLTF and FBX. The app validates paths and size limits and does not execute archive contents.

## Important limitation

This first version stores imported packs in the app's private storage and can detect/open the installed Chicken Gun app (package `com.chaloapps.roosterrudy`). It does **not** patch the game, replace its APK, or inject assets. No official Chicken Gun modding API or documented offline asset-loader format has been established in this project, so importing a pack must not be presented as an in-game item installation.

Everything is processed locally on the device.

## CI

Pushing to `main` runs `.github/workflows/build-apk.yml`. The generated debug APK is uploaded as the `chicken-mod-lab-debug-apk` Actions artifact.

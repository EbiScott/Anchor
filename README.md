# Anchor

Native Android focus lock and usage-limits app. Working title: Anchor.

## Status

Phase 0 scaffold. The app has Compose, the design tokens, a 3×5 block digit renderer, and a GitHub Actions debug APK workflow. The timer and session engine are not built yet.

## Build

Pushes to `main` run `.github/workflows/android.yml` and upload the debug APK as `anchor-debug-apk`.

A local build needs JDK 17 and Android SDK 37:

```powershell
gradle :app:assembleDebug
```

The owner's 4 GB laptop is not expected to run Android Studio or Gradle locally; GitHub Actions is the build path.

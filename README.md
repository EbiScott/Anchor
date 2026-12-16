# Anchor

Native Android focus lock and usage-limits app. Working title: Anchor.

## Status

Phase 1 timer setup: presets, vertical duration bezel, heat-gradient block clock, slide-to-start, 3-2-1 countdown with haptics, and a dark session preview. On-device feel check is pending. The persistent session engine is not built yet.

## Build

Pushes to `main` run `.github/workflows/android.yml` and upload the debug APK as `anchor-debug-apk`.

For a local build, use JDK 17 and Android SDK 37:

```powershell
gradle :app:assembleDebug
```

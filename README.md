# Anchor

Native Android focus lock and usage-limits app. Working title: Anchor.

## Status

Phase 1 timer and Phase 2 session engine are implemented and verified in CI. The timer has presets, a vertical duration bezel, heat-gradient block clock, slide-to-start, haptic countdown, and a dark active-session view. The persistent session engine adds a pure Kotlin state machine, foreground service, exact-alarm milestone and ending alerts, up to four +15-minute extensions, a Done summary, and reboot recovery. On-device feel and session acceptance checks are pending.

## Build

Pushes to `main` run `.github/workflows/android.yml` and upload the debug APK as `anchor-debug-apk` and Gradle output as `gradle-build-log`.

For a local build, use JDK 17 and Android SDK 37:

```powershell
gradle :app:assembleDebug
```

# Nexo

**Nexo** is a private, offline-first Android account and quota tracker built with Kotlin and Jetpack Compose.

## Alpha 02

- Native Android app (not a web app or PWA)
- Dark Liquid Glass-inspired Compose interface
- Eleven initial account slots in the requested sequence, with preserved account ordering
- Account editing and archiving without losing history
- Per-service cooldowns and usage history
- Local AES-256-GCM vault with key material stored by Android Keystore
- No account credentials or personal account details in source control; personal data is entered inside the encrypted on-device vault

## Build

The cloud build workflow is `.github/workflows/android-build.yml`. It runs unit tests, assembles a debug APK and uploads it as a GitHub Actions artifact. See `docs/BUILD_PIPELINE.md`. Account placeholder mapping is documented in `docs/ACCOUNT_ORDER.md`.

## Toolchain

- Android Gradle Plugin 9.5.0
- Gradle 9.6.0
- Kotlin 2.5.0 / Compose compiler Gradle plugin
- Compose BOM 2026.09.00
- Android SDK 37.2, minSdk 26, targetSdk 36

## Status

This is an early alpha. A full Android SDK build and device test are pending the first cloud CI run.

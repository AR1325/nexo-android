# Nexo cloud build

Nexo is built with GitHub Actions so an APK can be produced without a local computer.

The workflow `.github/workflows/android-build.yml` runs on pushes to `main` and can also be started manually from the repository's Actions tab. It installs JDK 17, Android SDK platform 37.2 / Build Tools 37.0.0, and Gradle 9.6.0; runs `:app:testDebugUnitTest`; builds `:app:assembleDebug`; and uploads `app/build/outputs/apk/debug/app-debug.apk` as the `Nexo-Android-alpha02-APK` artifact for 14 days.

The build uses AGP 9.5.0, Gradle 9.6.0, Kotlin 2.5.0 through the Compose compiler Gradle plugin, and Compose BOM 2026.09.00. AGP 9 has built-in Kotlin support, so the legacy `org.jetbrains.kotlin.android` plugin is intentionally not applied.

No accounts, email addresses, passwords, signing keys, or other personal account data are included in this source package. The debug APK is suitable for direct testing. A signed release build and backup/restore hardening remain separate release tasks.

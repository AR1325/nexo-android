# Nexo alpha 02 validation status

## Changes in this revision

- Added a persistent `sortOrder` field to accounts and serialize it inside the encrypted vault payload.
- The Accounts screen now follows the saved order instead of sorting alphabetically by alias.
- A fresh installation starts with 11 empty account slots in this sequence: `cuenta-01`, `cuenta-02`, `cuenta-03`, `multi01`, `multi02`, `multi03`, `multi04`, `multi05`, `multi06`, `multi07`, `cuenta-11`.
- New accounts are appended after the current final slot.
- The untouched six-slot alpha seed migrates to the 11-slot layout. Existing edited or additional accounts are preserved.
- Real names, emails and passwords are intentionally not embedded in source code or the APK. They should be entered in the app, where the vault encrypts them with AES-256-GCM and Android Keystore.

## Checks performed in this environment

- Kotlin data model source compiled using `kotlinc` with minimal `org.json` API stubs.
- A runtime smoke check passed for all 11 account aliases and their monotonically increasing sort positions.
- Source changes were inspected for whitespace and obvious patch errors.

## Not yet verified

- The Android Gradle build and JUnit suite have not been run because this environment does not have the Android SDK or a usable Gradle installation.
- Jetpack Compose type-checking and runtime UI behavior remain unverified.
- Encryption/decryption, Android Keystore behavior, process-death recovery, accessibility, and installation still require testing on the Galaxy A55.
- No installable APK is included in this source archive.

This is an updated alpha source project, not a compiled or device-tested APK.

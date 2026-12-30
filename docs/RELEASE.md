# Release process (Android)

UniMate ships exclusively as a native Android application (APK / AAB).

## 1. Versioning

- Android version: `app/build.gradle.kts` (`versionCode` and `versionName`). Bump on every Android release.

## 2. CI builds

- `ci.yml` builds the Debug APK, runs unit/Robolectric tests, and runs the `release-size` job comparing Release APK size with and without R8.
- `release.yml` builds signed Release APK and AAB artifacts using GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

## 3. R8 and size

- Release builds use R8 (code shrinking, obfuscation) and resource shrinking. Keep rules are in `app/proguard-rules.pro`.
- Each CI run (`ci.yml`, job `release-size`) builds the release APK with and without R8 and writes the size comparison to the run summary. It also uploads `mapping.txt` as the `unimate-r8-mapping` artifact.
- To deobfuscate a release crash, use the `mapping.txt` from the same build with `retrace`.
- To build a non-R8 baseline locally: `./gradlew assembleRelease -Punimate.disableR8=true`.

## 4. Design source of truth

- The Android color tokens live in `app/src/main/java/com/thepoo7an/unimate/presentation/theme/Color.kt`.

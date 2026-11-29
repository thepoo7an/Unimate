# UniMate (UniMate Pro) — Architecture

## Overview
UniMate is an offline-first, native Android student-organizer built in Kotlin and Jetpack Compose (Material 3) for Iranian university students. Version 1 operates **100% offline** with zero network calls, while preserving a sync-ready data boundary for future cloud synchronization (Phase 6 / Supabase).

## Architectural Pattern
UniMate follows **MVVM + Repository** with **Hilt** dependency injection and **StateFlow** unidirectional UI state:

- **`presentation/`**: Jetpack Compose screens, `@HiltViewModel` ViewModels, Material 3 theme (`Color`, `Type`, `Shape`, `Theme`), and Jalali / Persian numeral formatters.
  - All ViewModels expose immutable `StateFlow` UI states (`sealed interface` / `data class`) collected via `collectAsStateWithLifecycle()`.
  - ViewModels never access Room DAOs directly.
- **`domain/`**: Pure Kotlin domain models, enums, configurable `GradingRules`, and **targeted UseCases** solely for real business logic:
  - GPA calculation (semester, cumulative, what-if predictor, probation alerts, repeated course policy `LATEST`/`BEST`)
  - Class-time conflict detection (with `EVERY` / `ODD` / `EVEN` week parity)
  - Attendance & absence warning rules
  - Grading rule evaluation
  - Simple CRUD operations flow directly `ViewModel -> Repository -> DAO` without boilerplate pass-through UseCases.
- **`data/`**:
  - Room database (`exportSchema = true`, explicit `Migration` objects, never `fallbackToDestructiveMigration`)
  - Preferences DataStore for user settings and grading rules
  - Repository implementations
  - Versioned JSON export/import backup engine with schema validation
  - `SyncDataSource` interface stub (unimplemented in v1)
- **`di/`**: Hilt `@Module` bindings for dispatchers, database, DAOs, repositories, and DataStore.

## Localization & Calendar Strategy
- **Bilingual**: Persian (`fa`, default) and English (`en`), with full RTL support in Persian.
- **Typography**: Bundled `Vazirmatn` font in `app/src/main/res/font/vazirmatn.ttf`.
- **Dates & Timezones**: All timestamps are persisted in **UTC** (`Long` epoch millis). Conversion to Jalali is performed strictly in the presentation layer using Android's native ICU Persian calendar (`android.icu.util.Calendar` with `fa_IR@calendar=persian`, backed by ICU `PersianCalendar`, with no external date libraries).
- **Numerals**: Digits are rendered as Persian numerals (`۰-۹`) whenever the active language is Persian.

## Build & CI/CD
- Single Gradle module `:app` (`com.thepoo7an.unimate`), `minSdk = 26`, Gradle Version Catalog (`gradle/libs.versions.toml`), and KSP (never kapt).
- Reproducible command-line builds via the committed Gradle Wrapper (`./gradlew`).
- GitHub Actions:
  - `.github/workflows/ci.yml`: Runs unit/Robolectric tests and builds `app-debug.apk` on every push and pull request.
  - `.github/workflows/release.yml`: Builds signed release APK and AAB on manual dispatch or `v*` tags using GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

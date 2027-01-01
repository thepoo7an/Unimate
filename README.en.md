<div align="center">

<img src="docs/assets/banner.jpg" alt="UniMate — Offline-First Android Student Companion" width="100%" />

# UniMate

**A 100% offline-first native Android student organizer crafted for Iranian university students.**

![Version](https://img.shields.io/badge/version-1.3.0-7CB8FF?style=flat-square&labelColor=0D1322)
![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-34D399?style=flat-square&labelColor=0D1322)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-A5B4FC?style=flat-square&labelColor=0D1322)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-7CB8FF?style=flat-square&labelColor=0D1322)
![Offline](https://img.shields.io/badge/Core%20Features-Offline--First-34D399?style=flat-square&labelColor=0D1322)
![OCR](https://img.shields.io/badge/Photo%20Scan-On--Device%20OCR-A5B4FC?style=flat-square&labelColor=0D1322)
![License](https://img.shields.io/badge/License-MIT-FBBF24?style=flat-square&labelColor=0D1322)

**[فارسی (Persian README)](README.md)** · [Features](#key-features) · [Tech Stack](#tech-stack) · [Build](#build-from-source) · [Contributing](CONTRIBUTING.md) · [Privacy](docs/PRIVACY.md)

</div>

---

## Why UniMate?

Most student planners are either cloud-locked, ad-heavy, or completely unaware of how Iranian universities actually work (Jalali calendar, Saturday-start weeks, odd/even weeks, 20-point GPA scale, academic probation rules, and prerequisite chains).

**UniMate** solves that with zero tracking, zero ads, and offline-first local storage — plus an **offline Photo Scanner** (on-device Persian OCR with Tesseract, no internet) that turns timetable/exam card screenshots straight into structured courses, weekly sessions, and Jalali exam dates.

| Highlight | UniMate |
| :--- | :--- |
| Internet / Account Required | **None** — 100% local on-device |
| Release APK Size | **~10 MB** (arm64, R8 + resource shrinking; includes the offline OCR engine) |
| Calendar | Native `android.icu.util.PersianCalendar` (Jalali UI, UTC storage) |
| Languages | **Persian (RTL, default)** & **English (LTR)** |
| Open Source | **MIT License** |

---

## Key Features

- **Personalized 3-Step Onboarding**: Captures name, major, term, and units, then estimates term load, daily Pomodoro target, weekly study hours, and semesters remaining.
- **Smart Dashboard**: Animated semester progress ring, odd/even week badge, upcoming exam cluster alerts, next class today, 7-day academic timeline, study streak, and milestone badges.
- **Weekly Timetable & Schedule Builder**: Saturday-start layout, `EVERY` / `ODD` / `EVEN` week support, automatic conflict detection, smart conflict-free schedule builder, and exportable timetable wallpaper.
- **Courses, Absences & Degree Roadmap**: Track units, instructors, final grades, absence warnings before hitting limits, category targets (General/Basic/Core/Specialized), prerequisite rules, and a Next-Term Planner.
- **GPA Calculator & Exam Survival Mode**: Term & cumulative GPA, "what-if" grade/drop simulator, customizable probation rules, minimum final-exam score calculator, topic checklists, and auto-generated daily cram schedules.
- **Focus Timer (Pomodoro)**: Built-in focus timer with notification controls, session history, study streaks, and earned badges.
- **Student News Hub**: Dedicated navigation tab with 5 curated/live sources (UniMate announcements, ISNA, SNN, Mehr, IRNA), unread badge counter, offline caching, search, and bookmarks.
- **Calendar (.ics) & Wallpaper Export**: RFC 5545 `.ics` export for recurring classes (`EVERY`/`ODD`/`EVEN`) and exams (compatible with Google/Apple/Outlook Calendar) plus exportable timetable wallpaper PNGs.
- **Native System Integration**: Two resizable home screen widgets (Next Class + Focus and dedicated **Exam Countdown Widget**), offline QR schedule sharing (ZXing), boot-safe reminders, and optional automatic Do-Not-Disturb during class.
- **Optional In-App Updates**: GitHub Releases checker with smart device ABI selection and mandatory **SHA-256** verification before launching the Android package installer.
- **Versioned Full JSON Backup**: Validated local export/restore covering semesters, courses, profile, personalized plan, degree roadmap, exam checklists, and focus sessions — plus backward compatibility and a 30-day backup reminder.
- **Tactile Obsidian Glass Motion**: Gentle ambient Persian Girih backdrop drift, machined specular glass rims, spring press compression, animated progress ring launch, directional RTL/LTR tab transitions, and subtle haptic dock ticks.

---

## Download

Get the latest signed multi-ABI APKs, universal APK, AAB, and `SHA256SUMS.txt` from the [Releases page](https://github.com/thepoo7an/Unimate/releases/latest). Current version: **1.3.0**.

| Asset | Best for |
| :--- | :--- |
| `*-arm64-v8a-*.apk` | Modern 64-bit Android phones (recommended, smallest) |
| `*-armeabi-v7a-*.apk` | Older 32-bit Android phones |
| `*-x86_64-*.apk` / `*-x86-*.apk` | Emulators & x86 tablets |
| `*-universal-*.apk` | Works on all Android devices if unsure |
| `*.aab` | Store distribution |

## Privacy & Permissions

All core features stay local on your device. Only three permissions exist, and there is no `INTERNET` permission at all in `AndroidManifest.xml`:

- `POST_NOTIFICATIONS` — class, exam, task, and focus-timer alerts (Android 13+)
- `RECEIVE_BOOT_COMPLETED` — restores scheduled reminders after reboot or app update
- `ACCESS_NOTIFICATION_POLICY` — optional auto Do-Not-Disturb during classes

> Checked and tuned for **Android 10 through 17** across Samsung One UI, Xiaomi HyperOS, Nothing OS, and Pixel (`minSdk 26`, `targetSdk 36`).

---

## Tech Stack

- **Language & UI**: Kotlin 2.4, Jetpack Compose (Material 3), Haze glass effects, bundled `Vazirmatn` font
- **Architecture**: MVVM + Repository + UseCases, Hilt DI, Coroutines & `StateFlow`
- **Persistence**: Room 2.7 (`exportSchema = true`, soft delete) + Preferences DataStore
- **Offline OCR**: Tesseract4Android 4.9 (bundled Persian LSTM model, multi-pass on-device processing; release APKs target `arm64-v8a`)
- **Serialization & Offline QR**: `kotlinx.serialization`, ZXing Core
- **Calendar**: Native `android.icu.util.PersianCalendar`
- **Build & CI**: Gradle Kotlin DSL (`9.3.1`), AGP `9.1.1`, KSP, JUnit & Robolectric, GitHub Actions CI/Release with R8 size reporting

---

## Build from Source

Requires **JDK 21** and Android SDK.

```bash
# Run unit tests & build Debug APK
./gradlew test assembleDebug

# Compare Release APK size with R8 disabled
./gradlew assembleRelease -Punimate.disableR8=true
```

---

## Contributing

Contributions are warmly welcomed! Good first ways to help:

- Add your university's major curriculum / course catalog using the [Curriculum issue template](.github/ISSUE_TEMPLATE/university_catalog.yml)
- Report UI/reminder quirks on Samsung, Xiaomi, Nothing, or other OEM devices
- Improve English/Persian translations or Robolectric test coverage

Read the full guide in [CONTRIBUTING.md](CONTRIBUTING.md).

---

## License

Released under the [MIT License](LICENSE) by **Pooyan Karimi (`thepoo7an`)**.

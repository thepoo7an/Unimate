# UniMate (UniMate Pro) — یونی‌میت

**دستیار دانشجویی آفلاین‌محور برای دانشجویان دانشگاه‌های ایران**  
**Offline-First Native Android Student Organizer for Iranian University Students**

---

## معرفی (فارسی)

**UniMate** یک اپلیکیشن اندرویدی بومی (Kotlin + Jetpack Compose + Material 3) است که بدون نیاز به اینترنت و با حفظ کامل داده‌ها روی دستگاه کاربر، تمام نیازهای روزمره دانشجویی را پوشش می‌دهد:

- **داشبورد هوشمند**: تمرکز بر امتحانات و کارهای نزدیک پیش رو، کلاس بعدی امروز و خلاصه ترم.
- **برنامه هفتگی (Timetable)**: شروع هفته از شنبه، پشتیبانی از هفته‌های زوج و فرد (`EVERY` / `ODD` / `EVEN`) و تشخیص خودکار تداخل زمانی.
- **مدیریت ترم‌ها و دروس**: ثبت واحدها، استاد، نمره نهایی و کنترل غیبت‌ها با هشدار پیش از رسیدن به سقف مجاز.
- **ماشین‌حساب و پیش‌بینی معدل (GPA)**: محاسبه معدل ترم و معدل کل، شبیه‌ساز «چه می‌شود اگر» و هشدار مشروطی بر اساس قوانین قابل تنظیم هر دانشگاه.
- **تقویم جلالی و یادآورها**: تقویم بومی `PersianCalendar` بدون کتابخانه خارجی و اعلان‌های زمان‌بندی‌شده مقاوم در برابر ریبوت.
- **دوزبانه و راست‌به‌چپ**: پشتیبانی کامل از فارسی (پیش‌فرض، ارقام فارسی، فونت Vazirmatn) و انگلیسی، با تم تاریک ذغالی/نقره‌ای و تم روشن سفید/آبی ملایم.
- **پشتیبان‌گیری آفلاین و یادآور ماهانه**: خروجی و بازیابی JSON نسخه‌دار با اعتبارسنجی ساختار، نمایش تاریخ آخرین پشتیبان‌گیری و یادآور ۳۰ روزه در داشبورد.
- **گزارش خطای محلی بدون اینترنت**: ثبت خودکار حداکثر ۵ گزارش کرش روی حافظه داخلی دستگاه و امکان اشتراک‌گذاری دستی یا پاک‌سازی در تنظیمات.

> 🔒 **حریم خصوصی**: نسخه ۱ هیچ دسترسی به اینترنت ندارد. جزئیات کامل در [سیاست حریم خصوصی (PRIVACY.md)](docs/PRIVACY.md) قرار دارد.

---

## نسخه وب و PWA (اجرا و نصب روی گوشی از طریق مرورگر)

نسخه وب استاتیک و آفلاین‌محور **UniMate Web PWA** در پوشه [`web/`](web/) قرار دارد و از طریق گردش‌کار [`.github/workflows/pages.yml`](.github/workflows/pages.yml) به‌صورت خودکار روی **GitHub Pages** منتشر می‌شود:

- **آدرس وب اپ**: `https://thepoo7an.github.io/Unimate/`
- **راه‌اندازی یک‌باره در گیت‌هاب**: در مخزن گیت‌هاب به مسیر **Settings -> Pages -> Build and deployment** بروید و **Source** را روی **GitHub Actions** قرار دهید.
- **شماره نسخه وب**: در **تنظیمات → نسخه وب‌اپ** نمایش داده می‌شود و از فایل `web/version.js` خوانده می‌شود. هر بار که وب را منتشر می‌کنید، این شماره را افزایش دهید.
- **بروزرسانی**: وقتی نسخه جدید آماده باشد، نواری پایین صفحه نمایش داده می‌شود و تا وقتی شما دکمه «بارگذاری نسخه جدید» را نزنید، صفحه خودکار رفرش نمی‌شود.
- **یادآور تکالیف (هم‌تراز با APK)**: برای هر تکلیف ددلاین (تاریخ + ساعت) و یادآور (در زمان ددلاین، ۱۵ دقیقه، ۱ ساعت یا ۱ روز قبل) تنظیم کنید. با فعال‌سازی اعلان در **تنظیمات → یادآور تکالیف**، یادآور به‌صورت اعلان مرورگر/PWA و در غیر این صورت به‌صورت پیام داخل برنامه نمایش داده می‌شود. **محدودیت:** وقتی برنامه کاملاً بسته است یادآوری ارسال نمی‌شود؛ این قابلیت نیازمند سرور Push است (فاز ۳).
- **پیوست فایل در یادداشت‌ها**: هر یادداشت می‌تواند یک فایل تا ۵۱۲ کیلوبایت داشته باشد (داخل خود داده برنامه ذخیره می‌شود و در پشتیبان JSON هم هست).
- **فایل‌های پیوست در IndexedDB**: فایل‌های یادداشت‌ها در IndexedDB ذخیره می‌شوند نه در `localStorage`، و در بکاپ JSON به‌صورت کامل داخل فایل قرار می‌گیرند.
- **گزارش خطای محلی**: آخرین ۵ خطای برنامه فقط روی همین دستگاه ذخیره می‌شود و از **تنظیمات** قابل اشتراک‌گذاری یا پاک‌سازی است. هیچ‌چیز به اینترنت ارسال نمی‌شود.
- **نکته مهم**: گردش‌کار `pages.yml` فقط از شاخه `main` منتشر می‌کند. تغییرات وب روی شاخه‌های دیگر (مثل `arena/...`) تا merge شدن در `main` روی آدرس GitHub Pages دیده نمی‌شوند.
- **نصب روی گوشی بدون نیاز به APK / Keystore**: پس از باز کردن آدرس بالا در کروم (اندروید) یا سافاری (آیفون)، گزینه **Add to Home Screen / Install app** را بزنید تا اپ مانند یک برنامه مستقل روی گوشی نصب شود و با Service Worker به‌صورت آفلاین نیز کار کند.
- **سازگاری کامل با بکاپ اندروید**: فایل‌های پشتیبان JSON (`schemaVersion = 1`) بین نسخه اندروید و نسخه وب کاملاً قابل جابه‌جایی هستند.

---

## Overview (English)

**UniMate** is a 100% offline-first Android application built with Kotlin, Jetpack Compose (Material 3), Hilt, Room, and DataStore.

### Tech Stack
- **Language & UI**: Kotlin, Jetpack Compose (Material 3), bundled `Vazirmatn` font
- **Architecture**: MVVM + Repository + targeted UseCases, Hilt DI, `StateFlow`
- **Persistence**: Room (`exportSchema = true`, explicit migrations, soft delete) + Preferences DataStore
- **Calendar**: Native `android.icu.util.PersianCalendar` (UTC stored in DB, Jalali rendered in UI)
- **Build System**: Gradle Kotlin DSL, Version Catalog (`gradle/libs.versions.toml`), KSP (`minSdk 26`, `targetSdk 36`)

---

## ساخت پروژه از خط فرمان بدون Android Studio (CLI Build)

### ۱. Gradle Wrapper
فایل‌های `gradlew`، `gradlew.bat` و `gradle/wrapper/gradle-wrapper.jar` از قبل در مخزن قرار دارند و نیازی به ساخت دوباره نیست (نسخه Gradle: `9.3.1`).

### ۲. اجرای تست‌ها و ساخت Debug APK
```bash
./gradlew test assembleDebug
```
خروجی APK دیباگ در مسیر زیر قرار می‌گیرد:
`app/build/outputs/apk/debug/app-debug.apk`

---

## تنظیم CI و GitHub Secrets برای ساخت خودکار Debug و Release

### ساخت Debug در GitHub Actions
فایل `debug.keystore` در مخزن gitignore شده است؛ به همین دلیل گردش‌کار `.github/workflows/ci.yml` پیش از اجرای `./gradlew test assembleDebug` به‌صورت خودکار یک `debug.keystore` موقت با `keytool` می‌سازد تا ساخت بیلد دیباگ روی CI بدون خطا انجام شود.

### تنظیم GitHub Secrets برای نسخه Release امضاشده
گردش‌کار `.github/workflows/release.yml` با اجرای دستی (`workflow_dispatch`) یا تگ نسخه (`v*`) فایل‌های امضاشده `.apk` و `.aab` را تولید می‌کند (و نیازی به `debug.keystore` ندارد). **هرگز فایل keystore را در مخزن commit نکنید** و همیشه برای آپدیت‌های بعدی از همان کلید اولیه استفاده کنید.

1. ساخت کلید امضا (یک‌بار برای همیشه):
```bash
keytool -genkey -v -keystore unimate-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
2. تبدیل keystore به Base64:
```bash
base64 -w 0 unimate-release.jks
```
3. ثبت چهار Secret زیر در **GitHub Repository -> Settings -> Secrets and variables -> Actions**:
- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS` (**حتماً باید دقیقاً برابر `upload` باشد**، چون در `app/build.gradle.kts` این نام به‌صورت ثابت تنظیم شده است)
- `KEY_PASSWORD`

---

## نقشه راه فازها و اسناد محصول (Phases & Docs)
- **اسناد جدید طراحی محصول و همگام‌سازی (Phase 0 Discovery)**:
  - [سند رسمی محصول و ممیزی فنی (PRD.md)](docs/PRD.md)
  - [معماری همگام‌سازی ابری Supabase (SYNC_ARCHITECTURE.md)](docs/SYNC_ARCHITECTURE.md)
  - [راهنمای پژوهش میدانی با دانشجویان دانشگاه آزاد تهران شرق (DISCOVERY_INTERVIEW.md)](docs/DISCOVERY_INTERVIEW.md)
  - [معماری فنی v1 (architecture.md)](docs/architecture.md) و [مدل داده (data-model.md)](docs/data-model.md)
- **Phase 0**: تعریف هویت محصول، ممیزی مخزن، پرسونا و مستندسازی پایه (تکمیل‌شده)
- **Phase 1**: پایدارسازی نسخه آفلاین Android (`v1.0` — کد پایه کامل و در مرحله تست میدانی)
- **Phase 2**: پلتفرم Web PWA واکنش‌گرا در `web/` و انتشار روی GitHub Pages (پایه مستقر و آماده تکمیل UX)
- **Phase 3**: حساب کاربری و همگام‌سازی Local-First با Supabase
- **Phase 4**: هوشمندی تحصیلی (Target GPA Solver، تحلیل روند و خط زمانی یکپارچه)
- **Phase 5**: Community & Campus (شروع از دانشگاه آزاد تهران شرق)
- **Phase 6**: مدل Freemium Pro و گسترش ملی

---

## تصاویر برنامه (Screenshots)

> اسکرین‌شات‌های واقعی از گوشی به‌زودی در مسیر `docs/screenshots/` (با نام‌های `dashboard.png`، `timetable.png`، `courses.png`، `gpa.png`، `calendar_tasks.png`، `settings.png`) اضافه می‌شوند.

---: | :---: | :---: |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Timetable](docs/screenshots/timetable.png) | ![Courses](docs/screenshots/courses.png) |

| محاسبه‌گر معدل (GPA) | تقویم و کارها (Calendar & Tasks) | تنظیمات و پشتیبان‌گیری (Settings) |
| :---: | :---: | :---: |
| ![GPA](docs/screenshots/gpa.png) | ![Calendar & Tasks](docs/screenshots/calendar_tasks.png) | ![Settings](docs/screenshots/settings.png) |

---

## Testing (Web)
- واحد: `node --test web/tests/domain.test.mjs web/tests/reminders.test.mjs web/tests/shared-fixtures.test.mjs web/tests/attachments.test.mjs`
- مرورگر (Playwright): `npm install --prefix web/e2e && npx --prefix web/e2e playwright install chromium && npm test --prefix web/e2e`
- هر PR که کد وب را تغییر دهد باید `UNIMATE_WEB_VERSION` را در `web/version.js` افزایش دهد؛ CI این را بررسی می‌کند. نسخه پیش‌نمایش هر PR به‌صورت artifact در GitHub Actions ذخیره می‌شود.
- منطق مشترک با اندروید در `shared/fixtures/academic.json` تعریف شده است (جزئیات در `docs/SHARED_FIXTURES.md`).

## Privacy & License
- Read the [Privacy Policy (Persian & English)](docs/PRIVACY.md).
- Released under the [MIT License](LICENSE).

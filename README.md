<div align="center">

<img src="docs/assets/banner.jpg" alt="UniMate — دستیار دانشجویی آفلاین‌محور" width="100%" />

# UniMate — یونی‌میت

**دستیار دانشجویی ۱۰۰٪ آفلاین برای دانشجویان دانشگاه‌های ایران**

![Version](https://img.shields.io/badge/version-1.1.0-7CB8FF?style=flat-square&labelColor=0D1322)
![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-34D399?style=flat-square&labelColor=0D1322)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-A5B4FC?style=flat-square&labelColor=0D1322)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-7CB8FF?style=flat-square&labelColor=0D1322)
![Release APK](https://img.shields.io/badge/Release%20APK-~3%20MB-34D399?style=flat-square&labelColor=0D1322)
![Offline](https://img.shields.io/badge/Internet%20Permission-None-34D399?style=flat-square&labelColor=0D1322)
![License](https://img.shields.io/badge/License-MIT-FBBF24?style=flat-square&labelColor=0D1322)

**[English README](README.en.md)** • [چرا یونی‌میت؟](#چرا-یونیمیت) • [امکانات](#امکانات-کلیدی) • [ساخت پروژه](#ساخت-پروژه-از-خط-فرمان) • [مشارکت](CONTRIBUTING.md) • [حریم خصوصی](#حریم-خصوصی-و-مجوزها)

</div>

---

<div dir="rtl">

## معرفی

**یونی‌میت (UniMate)** یک اپلیکیشن اندرویدی بومی (Kotlin + Jetpack Compose + Material 3) است که **بدون نیاز به اینترنت، سرور یا حساب کاربری** تمام نیازهای روزمره دانشجویان دانشگاه‌های ایران را در یک محیط مدرن، سبک و دوزبانه (فارسی و انگلیسی) مدیریت می‌کند.

> اگر این پروژه برایتان مفید است یا ایده طراحی آفلاین و سبک آن را می‌پسندید، با یک **Star ⭐** از ادامه توسعه آن حمایت کنید!

---

## چرا یونی‌میت؟

| ویژگی | یونی‌میت |
| :--- | :--- |
| نیاز به اینترنت یا ثبت‌نام | **صفر** — ۱۰۰٪ آفلاین روی دستگاه |
| حجم نسخه Release (با R8) | **حدود ۳ مگابایت** |
| تبلیغات و ردیابی | **ندارد** |
| بومی‌سازی برای دانشگاه‌های ایران | تقویم جلالی بومی، شروع هفته از شنبه، هفته‌های فرد/زوج، معدل ۲۰ نمره‌ای و قانون مشروطی |
| زبان و طراحی | فارسی (پیش‌فرض، RTL، فونت داخلی `Vazirmatn`) و انگلیسی (LTR) با تم شیشه‌ای تیره/روشن |
| مجوز انتشار | **متن‌باز (MIT)** |

---

## امکانات کلیدی

### شروع هوشمند و شخصی‌سازی‌شده
- **راه‌اندازی اولیه ۳مرحله‌ای**: در اولین اجرا، نام، رشته، ترم و واحدهای انتخابی دانشجو را دریافت و تحلیل می‌کند.
- **برنامه پیشنهادی شخصی**: بر اساس اطلاعات ورودی، سطح بار ترم، تعداد پومودوروی پیشنهادی روزانه، ساعات مطالعه هفتگی و برآورد ترم‌های باقی‌مانده تا فارغ‌التحصیلی را نمایش می‌دهد.

### داشبورد، برنامه هفتگی و دروس
- **داشبورد هوشمند**: نمایش پیشرفت ترم با نمودار حلقه‌ای، هفته زوج/فرد، کلاس بعدی امروز، هشدار تجمیع امتحانات، خلاصه برنامه شخصی، زنجیره مطالعه و خط زمانی ۷ روز آینده.
- **برنامه هفتگی (Timetable)**: شروع هفته از شنبه، پشتیبانی از هفته‌های **هر هفته / فرد / زوج**، تشخیص خودکار تداخل زمانی، **برنامه‌ساز هوشمند بدون تداخل (Schedule Builder)** و خروجی تصویر پس‌زمینه برنامه هفتگی.
- **مدیریت ترم‌ها و دروس**: ثبت دروس، تعداد واحد، نام استاد، نمره نهایی و کنترل دقیق غیبت‌ها با هشدار پیش از رسیدن به سقف مجاز.
- **نقشه راه فارغ‌التحصیلی و ترم بعد**: دسته‌بندی واحدها (عمومی، پایه، اصلی، تخصصی)، قوانین پیش‌نیاز و ابزار برنامه‌ریزی ترم آینده.

### معدل، امتحانات و تمرکز
- **ماشین‌حساب و شبیه‌ساز معدل (GPA)**: محاسبه معدل ترم و کل، شبیه‌سازی «چه می‌شود اگر» (تغییر نمره یا حذف درس)، تشخیص وضعیت مشروطی بر اساس قوانین قابل تنظیم دانشگاه.
- **حالت شب امتحان و محاسبه نمره قبولی**: محاسبه حداقل نمره پایان‌ترم مورد نیاز، چک‌لیست مباحث هر امتحان و تولید خودکار برنامه مطالعاتی روزانه.
- **تایمر تمرکز (پومودورو) و انگیزش**: تایمر تمرکز با اعلان اختصاصی، ثبت جلسات، محاسبه **زنجیره مطالعه (Streak)** و نشان‌های پیشرفت.

### تقویم، ابزارها و تجربه کاربری
- **تقویم جلالی بومی و یادآورها**: مبتنی بر `PersianCalendar` داخلی اندروید، همراه با اعلان‌های مقاوم در برابر راه‌اندازی مجدد گوشی و **حالت سکوت خودکار سر کلاس (DND)**.
- **ویجت صفحه اصلی و اشتراک‌گذاری آفلاین**: ویجت قابل تغییر اندازه برای صفحه اصلی و اشتراک‌گذاری آفلاین برنامه کلاسی با **QR Code**.
- **طراحی شیشه‌ای و پویا**: تم تاریک ذغالی (Obsidian Glass) و تم روشن ملایم با الگوی هندسی ایرانی، فونت داخلی **Vazirmatn**، انیمیشن‌های نرم و بازخورد لمسی ظریف.
- **پشتیبان‌گیری کامل JSON**: خروجی و بازیابی نسخه‌دار و اعتبارسنجی‌شده شامل ترم‌ها، دروس، پروفایل، برنامه شخصی، نقشه راه، چک‌لیست امتحانات و جلسات تمرکز (با سازگاری کامل با نسخه‌های قبلی) + یادآور ماهانه پشتیبان‌گیری.
- **گزارش خطای محلی**: نگهداری حداکثر ۵ گزارش کرش فقط روی دستگاه با امکان اشتراک‌گذاری دستی یا پاک‌سازی در تنظیمات.

---

## دانلود

آخرین APK امضاشده (و AAB) به همراه فایل checksum را از [صفحه‌ی Releases](https://github.com/thepoo7an/Unimate/releases/latest) دریافت کنید. نسخه‌ی فعلی: **1.1.0**.

## حریم خصوصی و مجوزها

یونی‌میت **هیچ دسترسی اینترنت (`INTERNET`) ندارد** و هیچ داده‌ای را به خارج از دستگاه ارسال نمی‌کند. تنها مجوزهای تعریف‌شده در `AndroidManifest.xml` عبارت‌اند از:

| مجوز | دلیل استفاده |
| :--- | :--- |
| `POST_NOTIFICATIONS` | نمایش یادآور کلاس‌ها، امتحانات، کارها و تایمر تمرکز (در اندروید ۱۳ و بالاتر) |
| `RECEIVE_BOOT_COMPLETED` | زمان‌بندی مجدد یادآورها پس از روشن شدن دوباره گوشی یا به‌روزرسانی اپ |
| `ACCESS_NOTIFICATION_POLICY` | اختیاری — فعال‌سازی حالت سکوت خودکار هنگام شروع کلاس‌ها |

جزئیات کامل در [سیاست حریم خصوصی (PRIVACY.md)](docs/PRIVACY.md) و [سیاست امنیت (SECURITY.md)](SECURITY.md) موجود است.

> **نکته برای کاربران شیائومی (HyperOS/MIUI) و سامسونگ (One UI):** برای دریافت به‌موقع اعلان‌ها و حالت سکوت خودکار، تنظیمات بهینه‌سازی باتری یونی‌میت را در گوشی روی حالت «بدون محدودیت / Unrestricted» قرار دهید.

---

## سازگاری و مشخصات فنی

- **حداقل نسخه اندروید:** اندروید ۸.۰ (`minSdk 26`) — **بررسی و بهینه‌سازی‌شده برای اندروید ۱۰ تا ۱۷** (`targetSdk 36`، سازگار با Samsung One UI، Xiaomi HyperOS، Nothing OS و Pixel).
- **شناسه بسته (Package ID):** `com.thepoo7an.unimate`

| لایه | فناوری |
| :--- | :--- |
| زبان و رابط کاربری | Kotlin 2.4، Jetpack Compose (Material 3)، `haze` |
| معماری و تزریق وابستگی | MVVM + Repository + UseCase، Hilt، Coroutines / `StateFlow` |
| ذخیره‌سازی محلی | Room 2.7 (با `exportSchema = true` و حذف نرم) + DataStore Preferences |
| سریال‌سازی و ابزارها | `kotlinx.serialization` (JSON)، ZXing Core (تولید QR Code آفلاین) |
| تقویم | `android.icu.util.PersianCalendar` داخلی اندروید (ذخیره UTC، نمایش جلالی) |
| تست و بیلد | Gradle Kotlin DSL (`9.3.1`)، AGP `9.1.1`، KSP، JUnit و Robolectric |

---

## ساختار پروژه

</div>

```text
.
├── app/
│   ├── src/main/java/com/thepoo7an/unimate/
│   │   ├── data/          # Room، DataStore، پشتیبان‌گیری JSON و اعلان‌ها
│   │   ├── di/            # ماژول‌های Hilt
│   │   ├── domain/        # مدل‌ها، قوانین معدل، برنامه‌ریز و تحلیل‌های تحصیلی
│   │   ├── presentation/  # صفحات Compose (داشبورد، برنامه، دروس، معدل، تمرکز و...)
│   │   └── widget/        # ویجت صفحه اصلی اندروید
│   ├── src/main/res/      # منابع، رشته‌های فارسی/انگلیسی و فونت Vazirmatn
│   └── src/test/          # تست‌های واحد و Robolectric
├── docs/                  # مستندات محصول، معماری، حریم خصوصی و کیت معرفی
└── .github/               # گردش‌کارهای CI/Release و قالب‌های Issue/PR
```

<div dir="rtl">

---

## ساخت پروژه از خط فرمان

پیش‌نیاز: **JDK 21** و ابزارهای Android SDK. فایل‌های Gradle Wrapper از قبل در مخزن قرار دارند (نسخه `9.3.1`).

</div>

```bash
# اجرای تست‌ها و ساخت Debug APK
./gradlew test assembleDebug

# ساخت نسخه Release امضاشده (محلی)
KEYSTORE_PATH=/path/to/unimate-release.jks \
STORE_PASSWORD="YOUR_STORE_PASSWORD" \
KEY_PASSWORD="YOUR_KEY_PASSWORD" \
./gradlew assembleRelease bundleRelease

# مقایسه حجم خروجی بدون R8
./gradlew assembleRelease -Punimate.disableR8=true
```

<div dir="rtl">

---

## ساخت خودکار و انتشار در GitHub Actions

مخزن شامل دو گردش‌کار آماده در `.github/workflows/` است:

1. **CI (`ci.yml`)**: تست‌ها، ساخت Debug APK و گزارش مقایسه حجم Release APK (با و بدون R8) + آپلود `mapping.txt`.
2. **Release (`release.yml`)**: ساخت خودکار فایل‌های امضاشده `.apk` و `.aab` همراه با `SHA256SUMS.txt` و ایجاد **GitHub Release** با زدن تگ نسخه (`v*`).

چهار Secret مورد نیاز در **GitHub Repository → Settings → Secrets and variables → Actions**:

| نام Secret | مقدار |
| :--- | :--- |
| `KEYSTORE_BASE64` | خروجی `base64 -w 0 unimate-release.jks` |
| `KEYSTORE_PASSWORD` | رمز عبور فایل keystore |
| `KEY_ALIAS` | دقیقاً باید برابر **`upload`** باشد |
| `KEY_PASSWORD` | رمز عبور کلید (alias) |

> **هرگز فایل keystore را در مخزن commit نکنید.**

---

## تصاویر برنامه

اسکرین‌شات‌های واقعی دستگاه را می‌توانید در مسیر `docs/screenshots/` قرار دهید تا در این بخش نمایش داده شوند.

---

## مستندات و نقشه راه

- [کیت معرفی و جذب ۱۰۰ استار اول (LAUNCH_KIT.md)](docs/LAUNCH_KIT.md)
- [سند رسمی محصول و ممیزی فنی (PRD.md)](docs/PRD.md)
- [امکانات دانشجویی (STUDENT_FEATURES.md)](docs/STUDENT_FEATURES.md)
- [معماری فنی (architecture.md)](docs/architecture.md) و [مدل داده (data-model.md)](docs/data-model.md)
- [راهنمای انتشار (RELEASE.md)](docs/RELEASE.md) و [چک‌لیست تست دود (SMOKE_TEST.md)](docs/SMOKE_TEST.md)
- [معماری همگام‌سازی آینده با Supabase (SYNC_ARCHITECTURE.md)](docs/SYNC_ARCHITECTURE.md)
- [راهنمای پژوهش میدانی (DISCOVERY_INTERVIEW.md)](docs/DISCOVERY_INTERVIEW.md)
- [سیاست حریم خصوصی (PRIVACY.md)](docs/PRIVACY.md)

---

## مشارکت و مجوز انتشار

به کمک شما برای بهتر کردن **UniMate** خوشامد می‌گوییم! ساده‌ترین راه شروع، [ارسال چارت/سرفصل رشته دانشگاه خودتان](.github/ISSUE_TEMPLATE/university_catalog.yml) یا خواندن [راهنمای مشارکت (CONTRIBUTING.md)](CONTRIBUTING.md) است.

این پروژه تحت مجوز **[MIT](LICENSE)** توسط **Pooyan Karimi (`thepoo7an`)** منتشر شده است.

</div>

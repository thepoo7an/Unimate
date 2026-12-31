<div dir="rtl">

# کیت معرفی و جذب ۱۰۰ استار اول برای یونی‌میت

این راهنما دقیقاً همان کارهایی است که بعد از Push کردن پروژه روی GitHub می‌توانید در کمتر از یک ساعت انجام دهید تا پروژه حرفه‌ای دیده شود و واقعی و ارگانیک به **۱۰۰ استار اول** برسد.

---

## ۱. تنظیمات صفحه مخزن GitHub (مهم‌ترین قدم!)

در صفحه مخزن → آیکون چرخ‌دنده کنار **About**:

- **Description (فارسی/انگلیسی کوتاه):**
  ```text
  Offline-first Android student companion for Iranian universities (Jalali calendar, odd/even timetable, GPA, exam mode) • دستیار دانشجویی ۱۰۰٪ آفلاین (~3MB)
  ```
- **Topics (برای دیده شدن در سرچ گیت‌هاب):**
  ```text
  android, kotlin, jetpack-compose, material3, offline-first, jalali-calendar, persian, iran, university, student-planner, gpa-calculator, pomodoro, room, hilt, robolectric
  ```
- **Social Preview Image** (`Settings → General → Social preview`):
  فایل `docs/assets/banner.jpg` را آپلود کنید تا هر بار لینک مخزن در تلگرام، لینکدین یا X فرستاده می‌شود، این کارت حرفه‌ای نمایش داده شود.
- **Releases**: حتماً تگ `v1.0.0` را Push کنید تا فایل APK آماده دانلود در صفحه Releases ساخته شود — کاربران غیربرنامه‌نویس (دانشجوها) وقتی APK آماده باشد خیلی راحت‌تر نصب می‌کنند و استار می‌دهند.

---

## ۲. متن‌های آماده معرفی (کپی-پیست)

### تلگرام (کانال‌های دانشجویی و برنامه‌نویسی اندروید)

```text
سلام بچه‌ها 🎓
یه اپ اندرویدی رایگان، متن‌باز و کاملاً آفلاین برای دانشجوهای دانشگاه‌های ایران ساختم: UniMate (یونی‌میت)

چرا فرق داره؟
• حجم فقط حدود ۳ مگابایت و بدون حتی یه دسترسی اینترنت
• تقویم شمسی بومی، هفته زوج و فرد و شروع هفته از شنبه
• ماشین‌حساب معدل + شبیه‌ساز «چه می‌شود اگر» و قانون مشروطی
• حالت شب امتحان، محاسبه نمره قبولی و چک‌لیست مباحث
• تایمر تمرکز (پومودورو)، زنجیره مطالعه و نقشه راه فارغ‌التحصیلی
• اشتراک‌گذاری آفلاین برنامه با QR و ویجت صفحه اصلی

اگه براتون مفید بود یا از ایده‌ش خوشتون اومد، یه Star ⭐ روی گیت‌هاب خیلی انگیزه می‌ده (چارت درسی رشته‌تون رو هم می‌تونید از طریق Issues بفرستید تا اضافه بشه):
<لینک مخزن گیت‌هاب>
```

### لینکدین (فارسی)

```text
وقتی با دغدغه‌های روزمره دانشگاه‌های ایران (هفته زوج و فرد، معدل ۲۰ نمره‌ای، قانون مشروطی، پیش‌نیازها و شب امتحان) روبه‌رو می‌شوید، اپ‌های برنامه‌ریزی خارجی خیلی کمکی نمی‌کنند.

برای همین UniMate (یونی‌میت) را به‌صورت ۱۰۰٪ آفلاین و متن‌باز (MIT) برای اندروید ساختم:
• حجم خروجی Release با R8 و resource shrinking حدود ۳ مگابایت
• صفر دسترسی INTERNET، صفر تبلیغات، صفر ردیابی
• ساخته‌شده با Kotlin 2.4، Jetpack Compose (Material 3)، Hilt، Room و DataStore
• بررسی و بهینه‌سازی‌شده برای اندروید ۱۰ تا ۱۷ (سامسونگ، شیائومی، ناتینگ و پیکسل)
• پشتیبانی از زبان فارسی (RTL + فونت Vazirmatn) و انگلیسی

ممنون می‌شوم اگر نگاهی به کدها بیندازید، نظرتان را بنویسید یا اگر به کارتان آمد با یک Star از پروژه حمایت کنید:
<لینک مخزن گیت‌هاب>

#AndroidDev #Kotlin #JetpackCompose #OpenSource #Iran
```

### لینکدین / X / توییتر (انگلیسی — برای جذب دولوپرهای خارجی)

```text
I built UniMate — a 100% offline-first Android student planner crafted for Iranian universities (Jalali calendar, odd/even weeks, GPA what-if simulator, exam survival mode & Pomodoro timer).

• Zero INTERNET permission, zero ads
• ~3 MB R8 Release APK
• Kotlin + Jetpack Compose (M3) + Hilt + Room + DataStore
• Open source (MIT) — PRs & stars welcome!

<GitHub Repo Link>
#AndroidDev #Kotlin #JetpackCompose #OpenSource
```

### Reddit (`r/androiddev` یا `r/Kotlin`)

```text
Title: Built a 100% offline-first ~3MB Compose student planner (zero INTERNET permission, native PersianCalendar, R8 shrinking report in CI)

Body:
I just open-sourced **UniMate** (MIT), a native Android student organizer tailored for universities with Jalali calendars, Saturday-start weeks, odd/even weeks, 20-point GPA rules, and offline QR schedule sharing.

Some technical highlights I'm happy about:
- Zero `INTERNET` permission in the manifest (even local crash reports stay on device, capped at 5)
- ~3 MB Release APK using R8 + resource shrinking (with automated before/after APK size reporting in GitHub Actions)
- Kotlin 2.4, Jetpack Compose (Material 3), Haze glass surfaces with GPU-only motion, Hilt, Room (`exportSchema = true`), DataStore, Robolectric JVM tests
- Tuned for Android 10–17 across One UI, HyperOS, and Nothing OS

Would love feedback on the architecture, Compose motion polish, or anything else!
Repo: <GitHub Repo Link>
```

---

## ۳. نقشه عملی رسیدن به ۱۰۰ استار اول (واقع‌بینانه و بدون اسپم)

| مرحله | اقدام | برآورد استار |
| :--- | :--- | :---: |
| ۱ | ثبت اسکرین‌شات‌های واقعی گوشی داخل `docs/screenshots/` (به‌خصوص داشبورد و برنامه هفتگی) + آپلود `docs/assets/banner.jpg` در Social Preview | تبدیل بازدیدکننده به استار |
| ۲ | اشتراک‌گذاری در گروه‌های تلگرامی دانشجویی دانشگاه خودتان و دوستان (با لینک مستقیم دانلود APK در Releases) | ۲۰ تا ۳۵ استار |
| ۳ | پست فنی کوتاه درباره «چطور حجم APK کامپوز را به ۳ مگابایت رساندم» در لینکدین و کامیونیتی‌های فارسی اندروید | ۳۰ تا ۴۵ استار |
| ۴ | معرفی در `r/androiddev` / `r/Kotlin` (با تمرکز روی R8 و معماری آفلاین، نه تبلیغ ساده) | ۲۰ تا ۴۰ استار |
| ۵ | دعوت از دانشجویان برای فرستادن چارت درسی رشته‌شان از طریق Issue Template «پیشنهاد چارت دانشگاه» و اضافه کردن نامشان به README | رشد ارگانیک + مشارکت‌کننده |

> **نکته طلایی:** قبل از معرفی، یک ویدیو یا GIF کوتاه ۱۵ ثانیه‌ای از انیمیشن داشبورد، پر شدن حلقه پیشرفت و جابه‌جایی تب‌ها بگیرید و بالای README یا در پست‌ها بگذارید؛ نرخ گرفتن استار با یک دموی ۱۵ ثانیه‌ای چند برابر متن خالی است.

</div>

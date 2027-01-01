<div dir="rtl">

# سیاست امنیت (Security Policy)

تمامی امکانات اصلی **UniMate** به‌صورت **آفلاین و محلی** روی دستگاه اجرا می‌شوند و هیچ حساب کاربری، تبلیغات یا ردیابی وجود ندارد.
- قابلیت **اسکن عکس/PDF برنامه و امتحان** با OCR آفلاین (Tesseract) کاملاً روی دستگاه انجام می‌شود و هیچ فایل یا اطلاعات تحصیلی به سرور ارسال نمی‌شود.
- دسترسی `INTERNET` فقط برای **بررسی اختیاری نسخه جدید از GitHub Releases**، **همگام‌سازی داده‌های فقط-JSON** (چارت رشته‌ها و اطلاعیه‌های سبک از مخزن رسمی گیت‌هاب) و **دریافت اختیاری فیدهای خبری دانشجویی** (فقط منابع HTTPS مجاز شامل JSON اختصاصی UniMate و فیدهای RSS دانشگاهی، با کش محلی و بدون ردیابی) استفاده می‌شود و به‌روزرسانی خودکار از **تنظیمات ← به‌روزرسانی** قابل خاموش کردن است.
- هیچ کد اجرایی (`.dex`، `.jar`، `.so`) از سرور دانلود و اجرا نمی‌شود؛ هر APK دانلودشده پیش از نمایش نصب‌کننده‌ی اندروید باید با **SHA-256** فایل `SHA256SUMS.txt` همان ریلیز تأیید شود.
- تمام اطلاعات تحصیلی، گزارش‌های خطای محلی و خروجی پشتیبان‌گیری JSON فقط روی دستگاه کاربر ذخیره می‌شوند.

## گزارش آسیب‌پذیری امنیتی

اگر مشکل امنیتی یا حریم خصوصی پیدا کردید، لطفاً به‌جای باز کردن Issue عمومی، آن را از طریق **GitHub Private Vulnerability Reporting** (تب `Security → Report a vulnerability`) یا ایمیل **`thepoo7an@gmail.com`** گزارش دهید تا در سریع‌ترین زمان بررسی و برطرف شود.

</div>

---

## English

All core features in UniMate run locally on-device with no accounts, ads, or telemetry.  
The Photo/PDF Schedule & Exam Scanner runs fully on-device with offline Tesseract OCR; no student data or files are ever uploaded.  
The `INTERNET` permission is used solely for **optional GitHub Releases update checks**, **data-only JSON sync** (major charts and lightweight announcements from the official repository), and **optional read-only student news feeds** (HTTPS-only allowlisted UniMate JSON and university RSS feeds, cached locally with XXE-hardened parsing and no tracking); automatic checks can be disabled anytime in **Settings → Updates**.  
No executable code (`.dex`, `.jar`, `.so`) is ever loaded dynamically, and downloaded APKs are verified against `SHA256SUMS.txt` (SHA-256) before invoking the Android package installer.  
Please report any security or privacy concern privately via **GitHub Security Advisories** or email **`thepoo7an@gmail.com`**.

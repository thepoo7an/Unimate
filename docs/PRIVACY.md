# سیاست حریم خصوصی UniMate / Privacy Policy

**آخرین به‌روزرسانی / Last updated:** `2026-11-29`

---

## فارسی (Persian)

### ۱. کاملاً آفلاین و بدون مجوز اینترنت
اپلیکیشن **UniMate** (نسخه ۱) به‌صورت ۱۰۰٪ آفلاین طراحی شده است و **هیچ مجوز دسترسی به اینترنت (`INTERNET`) ندارد**. این برنامه هیچ درخواست شبکه‌ای ارسال یا دریافت نمی‌کند.

### ۲. محل نگهداری داده‌ها
تمام اطلاعات شما شامل ترم‌ها، دروس، برنامه هفتگی، نمرات، حضور و غیاب، تکالیف، یادداشت‌ها، تنظیمات ظاهر و قوانین دانشگاهی **فقط به‌صورت محلی روی حافظه داخلی دستگاه شما** (در پایگاه داده **Room** و **Preferences DataStore**) ذخیره می‌شوند. همچنین پشتیبان‌گیری ابری اندروید (`android:allowBackup="false"`) برای حفظ حریم خصوصی غیرفعال شده است.

### ۳. بدون حساب کاربری، تبلیغات یا ردیابی
UniMate فاقد سیستم ثبت‌نام یا حساب کاربری، بدون تبلیغات، بدون ابزارهای آنالیتیکس و بدون کتابخانه‌های ردیابی شخص ثالث است.

### ۴. مجوزهای استفاده‌شده در سیستم‌عامل
- **`POST_NOTIFICATIONS`** (اختیاری در اندروید ۱۳ و بالاتر): فقط برای نمایش اعلان‌های محلی یادآور تکالیف و ددلاین‌هایی که خودتان تنظیم می‌کنید.
- **`RECEIVE_BOOT_COMPLETED`**: فقط برای زمان‌بندی مجدد یادآورهای محلی تکالیف پس از روشن شدن دوباره گوشی.

### ۵. پشتیبان‌گیری دستی با فرمت JSON
فایل‌های پشتیبان JSON **فقط به درخواست مستقیم شما** (با انتخاب گزینه «خروجی JSON») ساخته می‌شوند و از طریق انتخابگر سیستم‌عامل اندروید دقیقاً در مسیری که خودتان انتخاب می‌کنید ذخیره می‌شوند.

### ۶. گزارش‌های خطای محلی (Crash Reports)
در صورت بروز خطای غیرمنتظره، گزارش فنی خطا (شامل Stack Trace، نسخه برنامه، نسخه اندروید و مدل دستگاه) به‌صورت محلی در پوشه خصوصی برنامه ذخیره می‌شود و حداکثر ۵ فایل اخیر نگهداری می‌شوند. این گزارش‌ها **هیچ‌گاه به‌صورت خودکار ارسال نمی‌شوند** و فقط زمانی به اشتراک گذاشته می‌شوند که خودتان در بخش تنظیمات دکمه «اشتراک‌گذاری گزارش خطا» را بزنید.

### ۷. حذف کامل داده‌ها
در هر زمان می‌توانید با **حذف نصب برنامه (Uninstall)** یا **پاک کردن داده‌های برنامه (Clear Storage)** از تنظیمات اندروید، تمام اطلاعات ذخیره‌شده را به‌صورت کامل از روی دستگاه پاک کنید.

### ۸. ارتباط با ما
برای گزارش خطا، پرسش یا پیشنهاد می‌توانید از طریق صفحه Issues گیت‌هاب اقدام کنید:  
https://github.com/thepoo7an/Unimate/issues

---

## English

### 1. Fully Offline with No Internet Permission
**UniMate** (v1) is built to work 100% offline and **does not request the `INTERNET` permission**. The app never sends or receives network traffic.

### 2. Local-Only Data Storage
All your data—semesters, courses, class schedules, grades, attendance records, tasks, study notes, UI preferences, and university rules—is stored **exclusively on your device** using **Room** and **Preferences DataStore**. Android automatic cloud backup and device transfer are disabled (`android:allowBackup="false"`).

### 3. No Accounts, Analytics, or Ads
UniMate requires no sign-in or user account and contains zero advertisements, analytics SDKs, or third-party trackers.

### 4. Android Permissions Used
- **`POST_NOTIFICATIONS`** (Android 13+, optional runtime permission): used solely to display offline local notifications for task deadlines you schedule.
- **`RECEIVE_BOOT_COMPLETED`**: used solely to reschedule your saved offline task reminders after a device reboot.

### 5. User-Initiated JSON Backups
JSON backups are generated **only when you explicitly tap Export** and are written only to the destination you choose via the Android system file picker.

### 6. Local Error Reports
If an unexpected crash occurs, a diagnostic log (stack trace, timestamp, app version, Android SDK level, and device model) is saved locally inside app-private storage (`filesDir/crash_logs/`, keeping at most the latest 5 files). Error reports are **never uploaded automatically** and are shared only if you explicitly tap **Share error report** in Settings.

### 7. Deleting Your Data
You can permanently delete all local data at any time by uninstalling UniMate or clearing app storage in Android system settings.

### 8. Contact
For questions, privacy inquiries, or bug reports, please open an issue at:  
https://github.com/thepoo7an/Unimate/issues

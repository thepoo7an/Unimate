<div dir="rtl">

# راهنمای مشارکت در یونی‌میت (CONTRIBUTING)

ممنون که برای بهتر کردن **UniMate** وقت می‌گذارید! این پروژه کاملاً رایگان، متن‌باز و بدون تبلیغات است و از هر مشارکت کوچک و بزرگ استقبال می‌شود.

## ساده‌ترین راه‌ها برای شروع (`Good First Issues`)

1. **اضافه کردن سرفصل رشته دانشگاه خودتان**: از طریق [فرم پیشنهاد چارت دانشگاه](.github/ISSUE_TEMPLATE/university_catalog.yml) لیست دروس، واحدها و پیش‌نیازهای رشته خود را ثبت کنید تا دانشجوهای دیگر هم راحت‌تر شروع کنند.
2. **گزارش تست روی گوشی‌های مختلف**: مخصوصاً روی **سامسونگ (One UI)**، **شیائومی (HyperOS / MIUI)**، **ناتینگ (Nothing OS)** و نسخه‌های مختلف اندروید ۱۰ تا ۱۷.
3. **بهبود ترجمه فارسی/انگلیسی و متون آموزشی**: اگر عبارتی نامفهوم است یا ترجمه بهتری دارید، حتی با یک PR کوچک می‌توانید کمک کنید.
4. **افزودن تست‌های Robolectric**: تست واحد و منطق برنامه‌ریز، معدل یا پشتیبان‌گیری بدون نیاز به شبیه‌ساز.

## روند ارسال Pull Request

</div>

```bash
# 1. Fork & clone the repository
git clone https://github.com/YOUR_USERNAME/UniMate.git
cd UniMate

# 2. Create a feature/fix branch
git checkout -b feat/your-improvement

# 3. Verify tests & debug build pass locally
./gradlew test assembleDebug
```

<div dir="rtl">

### چند اصل ساده که لطفاً رعایت کنید

- **آفلاین‌محور بمانید**: به نسخه اصلی هیچ دسترسی اینترنت (`INTERNET`) یا کتابخانه ردیابی/آنالیتیکس اضافه نکنید.
- **حجم APK را سبک نگه دارید**: تا جای ممکن از اضافه‌کردن کتابخانه‌های سنگین خودداری کنید.
- **از فونت و سیستم رنگ مرکزی استفاده کنید**: رنگ‌ها را مستقیماً در کامپوزبل‌ها هاردکد نکنید (`MaterialTheme.colorScheme`).
- **متون قابل ترجمه**: رشته‌های کاربری را در `strings.xml` فارسی و انگلیسی اضافه کنید.
- **دست‌نزدن به کلیدها**: هرگز فایل‌های `keystore` یا رمز عبور را commit نکنید.

---

# English Summary

Contributions are welcome! To keep UniMate lightweight and privacy-first:
1. Fork the repo and branch off `main`.
2. Keep the app **100% offline-first** (no `INTERNET` permission, no trackers).
3. Run `./gradlew test assembleDebug` before opening a Pull Request.
4. Use centralized Material 3 theme tokens and localized string resources.

</div>

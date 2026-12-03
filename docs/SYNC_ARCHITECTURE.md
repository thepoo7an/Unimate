# معماری همگام‌سازی Local-First / Cloud-Enabled — UniMate

**نسخه سند:** Phase 0 Architecture Design (`2026-12-03`)  
**پلتفرم‌ها:** Android (`Room + DataStore`) و Web PWA (`IndexedDB / localStorage + Service Worker`)  
**بک‌اند هدف (Phase 3):** Supabase (`PostgreSQL + Supabase Auth + Storage + RLS`)

---

## ۱. اصول بنیادین معماری (Non-Negotiable Principles)

1. **آفلاین اول (Local-First):** تمام عملیات خواندن و نوشتن در رابط کاربری فقط با دیتابیس محلی (`Room` در اندروید و `IndexedDB` در وب) کار می‌کند. شبکه هرگز نباید جلوی ثبت نمره، حضوروغیاب یا دیدن برنامه کلاس را بگیرد.
2. **مالکیت داده با کاربر است:** کاربر می‌تواند **بدون ساخت حساب کاربری** برای همیشه به صورت آفلاین از UniMate استفاده کند و از طریق JSON v1 (`appId = com.thepoo7an.unimate`) بکاپ بگیرد.
3. **ادغام ایمن هنگام ورود اول (Zero Data Loss Onboarding):** اگر دانشجو یک ترم داده‌اش را آفلاین وارد کرده باشد و سپس وارد حساب Supabase شود، داده‌های محلی نباید پاک یا بازنویسی شوند؛ بلکه به حساب کاربر متصل (`LOCAL_ONLY -> PENDING`) و به سرور Push می‌شوند.
4. **همسانی ۱۰۰٪ میان Android، Web و JSON Backup:** هیچ فیلد همگام‌سازی‌شده‌ای نباید اختصاصی یک پلتفرم باشد تا کاربر بتواند هم‌زمان در اندروید و وب کار کند یا فایل JSON خود را بین آن‌ها جابه‌جا نماید.

---

## ۲. ممیزی مرز همگام‌سازی موجود در کد فعلی

در نسخه فعلی مخزن، پایه‌های کلیدی همگام‌سازی از پیش ساخته شده‌اند:

- **مدل‌های Room (`app/src/main/java/com/thepoo7an/unimate/data/local/entity/UniMateEntities.kt`):**
  هر ۷ جدول (`semesters`, `courses`, `class_sessions`, `assessments`, `attendance_records`, `tasks`, `study_notes`) دارای فیلدهای زیر هستند:
  - `id: String` (UUID تولیدشده در کلاینت)
  - `createdAt: Long` (Epoch UTC میلی‌ثانیه)
  - `updatedAt: Long` (Epoch UTC میلی‌ثانیه)
  - `deletedAt: Long?` (حذف نرم — تمام کوئری‌ها `WHERE deletedAt IS NULL` دارند)
  - `syncStatus: SyncStatus` (`LOCAL_ONLY`, `PENDING`, `SYNCED`, `CONFLICT`)
- **قرارداد Sync موجود (`app/src/main/java/com/thepoo7an/unimate/data/sync/SyncDataSource.kt`):**
  ```kotlin
  interface SyncDataSource {
      suspend fun pushPendingChanges(lastSyncTimestampUtc: Long): SyncBatchResult
      suspend fun pullRemoteChanges(sinceTimestampUtc: Long): SyncBatchResult
  }
  ```
- **نیازمندی ارتقا در وب (`web/js/store.js`):**
  اکنون وب از یک کلید `localStorage` (`unimate_web_v1_state`) استفاده می‌کند. در **Phase 2 / Phase 3** قبل از فعال‌سازی Sync و فایل‌های پیوست یادداشت، لایه ذخیره وب بدون تغییر رابط `UniMateStore` به **IndexedDB** مهاجرت می‌کند (با حفظ سازگاری کامل import/export با `schemaVersion = 1`).

---

## ۳. نگاشت به Supabase PostgreSQL و امنیت (RLS)

### الف) ستون‌های اضافه فقط در لایه سرور و همگام‌سازی
برای اینکه همگام‌سازی میان گوشی و وب در حضور اختلاف ساعت دستگاه (Clock Skew) دچار خطا نشود، سرور دو ستون زیر را مدیریت می‌کند:

| ستون در PostgreSQL | نوع | توضیح |
| :--- | :--- | :--- |
| `id` | `uuid PRIMARY KEY` | همان UUID ساخته‌شده توسط کلاینت اندروید یا وب |
| `user_id` | `uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE` | مالک رکورد برای اعمال Row Level Security |
| `client_updated_at` | `bigint NOT NULL` | معادل `updatedAt` محلی (Epoch ms UTC) برای تصمیم‌گیری LWW |
| `server_updated_at` | `timestamptz NOT NULL DEFAULT now()` | ساعت مطمئن سرور (با Trigger خودکار `BEFORE INSERT OR UPDATE`) برای کشیدن تغییرات جدید (`Pull Cursor`) |
| `deleted_at` | `bigint NULL` | همتای `deletedAt` کلاینت برای همگام‌سازی حذف‌ها بدون پاک کردن فیزیکی فوری |
| `version` | `integer NOT NULL DEFAULT 1` | شمارنده نسخه ردیف برای Optimistic Locking در به‌روزرسانی‌های حساس |

> **نکته برای نسخه Android Room (فاز ۳):** در مهاجرت بعدی دیتابیس (`version 1 -> 2` با `Migration(1, 2)` صریح)، می‌توان ستون `serverUpdatedAt: Long?` یا جدول کوچک `sync_metadata` (نگهداری آخرین `cursor` و `deviceId`) را اضافه کرد بدون اینکه داده‌های قبلی کاربر از بین برود.

### ب) جداول متناظر در Supabase
1. `user_preferences` (یک ردیف به ازای هر `user_id` شامل `language`, `calendar_type`, `theme_mode`, و `grading_rules` JSONB — کلیدهای محلی مثل `lastBackupExportAt` و `backupReminderSnoozedUntil` **هرگز** به ابر همگام‌سازی نمی‌شوند چون مختص دستگاه‌اند).
2. `semesters`
3. `courses` (`semester_id -> semesters.id`)
4. `class_sessions` (`course_id -> courses.id`)
5. `assessments` (`course_id -> courses.id`)
6. `attendance_records` (`course_id -> courses.id`)
7. `tasks` (`course_id -> courses.id NULLABLE`)
8. `study_notes` (`course_id -> courses.id NULLABLE`, به‌علاوه `storage_object_path` اختیاری برای فایل پیوست در Supabase Storage در نسخه Pro)

### ج) قوانین Row Level Security (RLS)
در تمامی جداول بالا RLS فعال است و هیچ کاربر لاگین‌شده‌ای نمی‌تواند به ردیف‌های کاربر دیگر دسترسی داشته باشد:
```sql
ALTER TABLE courses ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users manage own courses"
ON courses
FOR ALL
USING (auth.uid() = user_id)
WITH CHECK (auth.uid() = user_id);
```

---

## ۴. پروتکل همگام‌سازی دوطرفه (Push-then-Pull Cycle)

چرخه همگام‌سازی باید **تکرارپذیر (Idempotent)** باشد تا اگر وسط راه اینترنت قطع شد، در تلاش بعدی داده تکراری یا خراب ایجاد نشود:

1. **آماده‌سازی تراکنش (Local Mutation):**
   هر تغییر کاربر (ایجاد، ویرایش یا حذف نرم با پر کردن `deletedAt`) بلافاصله در `Room` / `IndexedDB` ذخیره شده و `updatedAt = nowUtc` و `syncStatus = PENDING` ثبت می‌شود.
2. **فاز ۱ — Push (`pushPendingChanges`):**
   - تمام رکوردهای با `syncStatus == PENDING` به ترتیب سلسله‌مراتب کلید خارجی ارسال می‌شوند:
     `preferences` → `semesters` → `courses` → (`class_sessions`, `assessments`, `attendance_records`, `tasks`, `study_notes`).
   - ارسال به صورت **Upsert دسته‌ای** از طریق RPC یا REST Supabase با بررسی نسخه و `client_updated_at`.
   - رکوردهای موفق در کلاینت به `syncStatus = SYNCED` تغییر می‌کنند.
3. **فاز ۲ — Pull (`pullRemoteChanges`):**
   - کلاینت از سرور می‌پرسد: «تمام ردیف‌هایی (از جمله ردیف‌های دارای `deleted_at IS NOT NULL`) را بده که `server_updated_at > last_pull_cursor` دارند».
   - رکوردهای دریافتی در یک تراکنش واحد در دیتابیس محلی اعمال می‌شوند و `last_pull_cursor` به بیشینه `server_updated_at` دریافتی به‌روزرسانی می‌شود.
4. **پاک‌سازی گورستان‌ها (Tombstone Retention):**
   رکوردهای دارای `deleted_at` تا **۹۰ روز** نگه داشته می‌شوند تا دستگاهی که دو ماه آفلاین بوده هم هنگام اتصال حذف را بفهمد، و سپس توسط کرون سرور پاک‌سازی می‌شوند.

---

## ۵. ماتریس سیاست حل تعارض (Conflict Resolution Policy)

چرا `Last-Write-Wins` ساده به تنهایی کافی نیست؟ مثال: کاربر در موبایل یک درس را حذف می‌کند (`deletedAt != null`)، در همان زمان در وب یک جلسه جدید برای آن درس اضافه می‌کند یا عنوانش را تغییر می‌دهد.

| سناریوی تعارض | برنده / رفتار سیستم | دلیل مهندسی |
| :--- | :--- | :--- |
| **ویرایش هم‌زمان یک فیلد متنی یا عددی** (مثلاً `finalGrade` یا `title` روی دو دستگاه) | ردیف با `client_updated_at` جدیدتر برنده می‌شود (LWW با لاگ در `sync_conflicts` در صورت اختلاف) | ساده، قطعی و قابل پیش‌بینی برای داده‌های تک‌نفره |
| **حذف در دستگاه A در برابر ویرایش در دستگاه B** | **حذف برنده است اگر `deleted_at >= other.updated_at` باشد**؛ اگر ویرایش به وضوح پس از حذف رخ داده باشد، یا رکورد بازیابی می‌شود یا تعارض به کاربر نمایش داده می‌شود | جلوگیری از بازگشت ناگهانی موارد حذف‌شده یا یتیم‌شدن فرزندان |
| **حذف والد (`Course`) و افزودن فرزند جدید (`ClassSession` / `Assessment`) هم‌زمان** | سرور در `Push` به جای شکست کل Batch با خطای FK، فرزند را به حالت `orphaned / soft-deleted` هدایت یا به کلاینت `CONFLICT` برمی‌گرداند تا در برنامه کرش نکند | جلوگیری از قفل‌شدن همیشگی صف Sync روی دستگاه دوم |
| **دو ترم `isActive = true` از دو دستگاه** | دستگاهی که آخرین `updatedAt` را روی انتخاب ترم فعال دارد برنده می‌شود؛ سایر ترم‌ها به `isActive = false` نرمال‌سازی می‌شوند | تضمین اینکه همیشه حداکثر یک ترم فعال وجود دارد |
| **هم‌زمانی تکمیل تکلیف (`Task.isDone`) و ویرایش یادداشت (`Task.notes`)** | **ادغام سطح فیلد (Field-level Merge) در فاز ۳ پیشرفته** یا LWW بر اساس آخرین تعامل کاربر | از دست نرفتن تیک «انجام شد» فقط به خاطر ویرایش توضیح روی دستگاه دیگر |

---

## ۶. انتقال داده‌های آفلاین در اولین ورود (First-Login Claim Flow)

هنگامی که کاربری پس از هفته‌ها کار آفلاین، برای اولین بار وارد حساب کاربری خود می‌شود، سه حالت وجود دارد:
1. **حساب سرور خالی است، دستگاه محلی داده دارد:** کل داده‌های محلی بدون پرسش به `PENDING` تبدیل و Push می‌شوند.
2. **حساب سرور داده دارد، دستگاه محلی خالی است:** Pull کامل انجام و رابط کاربری پر می‌شود.
3. **هر دو طرف داده دارند (حساس‌ترین حالت):** نمایش دیالوگ شفاف به کاربر با سه انتخاب واقعی:
   - **ادغام دوطرفه (Merge — پیشنهادی):** ادغام ترم‌ها و دروس بر اساس UUID و برچسب زمان (در این حالت UUIDهای غیرمشترک هر دو طرف حفظ می‌شوند).
   - **جایگزینی با نسخه ابری:** پاک‌سازی کش محلی و دریافت کامل از سرور.
   - **تهیه بکاپ JSON قبل از ادغام:** تشویق کاربر به ذخیره یک نسخه JSON محلی پیش از تغییر.

---

## ۷. هم‌زمانی JSON Backup v1 و پیوست‌های چندرسانه‌ای

- **بکاپ JSON (`schemaVersion = 1`):** به عنوان یک ابزار نجات آفلاین در کنار Sync باقی می‌ماند. هنگام **Import** یک فایل JSON در زمان لاگین‌بودن کاربر، رکوردهای بازیابی‌شده با `updatedAt = now` و `syncStatus = PENDING` نشانه‌گذاری می‌شوند تا با حساب ابری کاربر نیز همگام شوند.
- **فایل‌های پیوست (`StudyNote.fileUri`):** مسیر `content://` گوشی روی وب معتبر نیست! بنابراین:
  - در فاز آفلاین فقط نام/پیش‌نمایش محلی روی همان دستگاه باز می‌شود و به کاربر یادآوری می‌گردد.
  - در فاز ۳/۶ (Pro)، فایل در باکت خصوصی Supabase Storage (`notes/{user_id}/{note_id}/{filename}`) آپلود شده و یک `remote_file_key` ذخیره می‌شود تا هر دو پلتفرم به آن دسترسی داشته باشند.

---

## ۸. چک‌لیست امنیتی پیش از شروع پیاده‌سازی فاز ۳

- هیچ کلید مخفی (`service_role`) در APK یا کدهای استاتیک `web/` قرار نمی‌گیرد؛ فقط `SUPABASE_URL` و کلید عمومی `ANON_KEY` (که با RLS محافظت شده‌اند) از طریق `BuildConfig` / متغیر محیطی خوانده می‌شوند.
- کلیدهای امنیتی اندروید در **Secrets Panel** محیط توسعه/CI نگهداری می‌شوند و نه در `local.properties` یا سورس‌کد.
- احراز هویت با **PKCE** و پشتیبانی از ورود سریع (ایمیل + رمز / OTP یا Google Sign-In) بدون نیاز به ذخیره پسورد به صورت متن ساده.
- وجود دکمه **خروج ایمن** (با انتخاب نگه داشتن یا پاک کردن داده‌های محلی) و **حذف کامل حساب کاربری و تمام رکوردهای ابری**.

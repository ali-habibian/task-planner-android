# طرح فنی و معماری

## پشته پیشنهادی

- **پلتفرم:** Android بومی
- **زبان:** Kotlin
- **UI:** Jetpack Compose با Material 3
- **ساخت:** Gradle Wrapper و فایل‌های پیکربندی Kotlin DSL
- **معماری UI:** state hoisting و جریان یک‌طرفه داده؛ ViewModel برای وضعیت صفحه
- **ذخیره کارها:** Room روی دستگاه
- **تنظیمات کاربر:** DataStore برای زبان و گزینه‌های ساده
- **آزمون:** تست واحد برای منطق و تست UI/دستگاهی برای جریان‌های اصلی

نسخه‌های ساخت پین شده‌اند: Gradle 8.13، Android Gradle Plugin 8.13.2، Kotlin و Compose compiler plugin نسخه 2.2.20، KSP نسخه 2.2.20-2.0.4، Compose BOM نسخه 2026.06.01، Activity Compose نسخه 1.12.4، Lifecycle نسخه 2.10.0، Room نسخه 2.8.5 و DataStore نسخه 1.3.0. CI از JDK 17 استفاده می‌کند. نسخه Compose عمداً با SDK 36 و AGP 8.13.2 سازگار نگه داشته شده است.

- **شناسه برنامه:** `io.github.alihabibian.taskchin`
- **سطوح SDK:** حداقل 26؛ کامپایل و هدف 36.
- [Android Gradle Plugin 8.13 release notes](https://developer.android.com/build/releases/agp-8-13-0-release-notes)
- [Compose setup and dependencies](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler)
- [Room persistence library](https://developer.android.com/training/data-storage/room)

## مرزهای معماری نسخه اول

- یک ماژول app کافی است تا زمانی که نیاز واقعی به ماژول‌بندی به وجود آید.
- صفحه‌های Compose فقط رویدادهای UI را ارسال می‌کنند و state قابل مشاهده می‌گیرند.
- ViewModel منطق نمایش و رویدادهای صفحه را نگه می‌دارد.
- Repository مرز دسترسی به Room را می‌سازد تا UI به پایگاه داده وابسته نشود.
- همه داده‌ها محلی‌اند؛ API، حساب کاربری و سرور در نسخه اول وجود ندارند.
- تنظیمات زبان از داده‌های کاربر جدا نگهداری شوند.
- تقویم نمایشی از زبان رابط مشتق شود: فارسی از تقویم شمسی و ارقام فارسی، انگلیسی از تقویم میلادی و ارقام لاتین استفاده کند. تبدیل بین تاریخ ذخیره‌شده و تقویم نمایشی در یک لایه مستقل متمرکز باشد.

## داده و هم‌زمانی

- Room منبع اصلی داده کارها باشد.
- جریان‌های داده به UI به صورت قابل مشاهده و lifecycle-aware ارائه شوند.
- ذخیره کار، فهرست و تکرار در تراکنش‌هایی انجام شود که حالت نیمه‌کاره باقی نگذارند.
- حذف فهرست با انتقال کارها به Inbox در یک تراکنش انجام شود.

## یادآورها

- اعلان‌ها محلی و وابسته به اجازه سیستم باشند.
- درخواست اجازه اعلان هنگام فعال‌کردن اولین یادآور ارائه شود، نه در شروع برنامه.
- در صورت رد اجازه، خود کار ذخیره شود و کاربر از وضعیت یادآور مطلع بماند.
- یادآور از تاریخ و ساعت سررسید ساخته می‌شود؛ `AlarmManager.setExactAndAllowWhileIdle` زمان دقیق را هدف می‌گیرد.
- Android 12 به بعد برای آلارم دقیق به `SCHEDULE_EXACT_ALARM` نیاز دارد؛ Android 13 به بعد نیز `POST_NOTIFICATIONS` را می‌خواهد. دسترسی آلارم دقیق فقط هنگام فعال‌کردن یادآور درخواست می‌شود.
- `reminderEnabled` خواستهٔ کاربر و `reminderScheduled` نتیجهٔ واقعی زمان‌بندی را ثبت می‌کنند؛ دسترسی ردشده یا زمان گذشته باید «زمان‌بندی‌نشده» نشان داده شود.
- Receiverهای راه‌اندازی مجدد و اعطای دسترسی آلارم دقیق، یادآورها را دوباره زمان‌بندی می‌کنند. با بازشدن اپ نیز وضعیت یادآورها با دسترسی‌های جاری تطبیق داده می‌شود.
- رفتار پس از تغییر منطقه زمانی و تغییر ساعت باید روی گوشی واقعی آزموده شود.

## CI و تحویل APK

Workflow پیشنهادی GitHub:

1. گرفتن کد و نصب JDK سازگار با نسخه‌های پروژه.
2. استفاده از Gradle Wrapper موجود در مخزن.
3. اجرای تست‌های واحد.
4. ساخت debug APK.
5. بارگذاری APK به عنوان artifact قابل دانلود.

آزمون دستگاهی روی emulator در مرحله بعد اضافه می‌شود؛ برای آزمون اولیه، APK از artifact دانلود و روی گوشی نصب می‌شود.

## حریم خصوصی و نگهداری

- نسخه اول نیازی به حساب یا ارسال اطلاعات شخصی ندارد.
- در صورت انتخاب Room، تغییر ساختار داده‌ها باید migration مشخص داشته باشد.
- پشتیبان‌گیری خودکار سیستم Android و خروجی گرفتن در نسخه اول غیرفعال است؛ داده با حذف برنامه از بین می‌رود.

## منابع

- [Android Developers — Compose](https://developer.android.com/compose)
- [Android Developers — App architecture](https://developer.android.com/topic/architecture)
- [Android Developers — Per-app language preferences](https://developer.android.com/guide/topics/resources/app-languages)

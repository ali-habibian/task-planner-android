# تحقیق بازار و استخراج قابلیت‌ها

**تاریخ بررسی:** ۱۹ دسامبر ۲۰۲۶  
**هدف:** یافتن الگوهای تکرارشونده در برنامه‌های مدیریت کار و تبدیل آن‌ها به دامنه‌ای کوچک و قابل‌آزمون برای نسخه اول.

## روش و محدودیت

صفحات رسمی Todoist، TickTick، Google Tasks و راهنمای Android جست‌وجو شدند. یافته‌های زیر از عنوان و خلاصه‌های صفحات رسمی در نتایج جست‌وجو استخراج شده‌اند؛ واکشی کامل متن صفحات در اتصال فعلی در دسترس نبود. این بررسی، تست کاربری یا مقایسه عملی اپ‌ها نیست و ویژگی‌های طرح ما را از روی ادعای بازاریابی رقبا تعیین نمی‌کند.

## قابلیت‌های مشاهده‌شده

| محصول و منبع | قابلیت‌های ذکرشده در منبع رسمی |
|---|---|
| [Todoist — Features](https://www.todoist.com/features) | ثبت سریع کار؛ تاریخ‌های تکرارشونده؛ یادآور؛ پروژه و بخش؛ اولویت؛ برچسب؛ شرح کار؛ زیرکار؛ نمای امروز و پیش‌رو؛ فیلتر؛ نماهای فهرست، تقویم و برد |
| [TickTick — Features](https://ticktick.com/features) | ویجت موبایل؛ اتصال به Google Calendar؛ یادآور در زمان دلخواه و چند قاعده یادآور؛ تکرار روزانه/هفتگی/ماهانه/سالانه و سفارشی؛ نماهای تقویم ماهانه، هفتگی و دستورکار |
| [Google Tasks — Learn about Tasks](https://support.google.com/tasks/answer/7675772?hl=en) و [افزودن یا ویرایش کار](https://support.google.com/tasks/answer/7675838?hl=en) | جزئیات و زیرکار؛ تاریخ و ساعت؛ تکرار؛ اعلان؛ ساخت و مدیریت کار از محصولات Google مانند Gmail و Calendar |

## برداشت محصولی

الگوهای مشترک و ارزشمند برای نسخه اولیه:

1. ثبت کار با کمترین مراحل.
2. تعیین تاریخ و در صورت نیاز ساعت.
3. مشخص‌کردن اولویت و شکستن کار بزرگ به زیرکارهای کوچک.
4. دیدن کارهای امروز و روزهای آینده در نماهای جداگانه.
5. یادآور و تکرار برای کارهایی که نباید فراموش شوند.
6. دسته‌بندی کارها در فهرست‌ها یا پروژه‌ها.

ویجت، اتصال تقویم، فیلترهای پیشرفته، نماهای برد، ردیابی عادت و یادآور مکانی در رقبا دیده می‌شوند؛ این‌ها برای آزمون اولیه قابل‌تعویق‌اند، چون هسته برنامه‌ریزی روزانه را می‌توان بدون آن‌ها ارزیابی کرد.

## الزامات فارسی و انگلیسی

راهنمای رسمی Android بیان می‌کند که:

- Android 13 به بعد امکان انتخاب زبان جداگانه برای هر برنامه را در تنظیمات سیستم فراهم کرده است؛ برنامه باید زبان‌های پشتیبانی‌شده را اعلام کند.
- رابط فارسی باید راست‌به‌چپ باشد. فارسی در عین راست‌به‌چپ بودن، می‌تواند اعداد، زمان و متن انگلیسی چپ‌به‌راست را در خود داشته باشد؛ نمایش متن ترکیبی باید جداگانه آزموده شود.
- برای سازگاری جهت، از مفاهیم «ابتدا/انتها» به جای چپ/راست ثابت استفاده می‌شود و جهت آیکون‌های معنایی نیز بررسی می‌شود.

منابع:

- [Android — Per-app language preferences](https://developer.android.com/guide/topics/resources/app-languages)
- [Android — Support different languages and cultures](https://developer.android.com/training/basics/supporting-devices/languages)
- [Android — Application manifest: supportsRtl and localeConfig](https://developer.android.com/guide/topics/manifest/application-element)

## بررسی فنی یادآور و سازگاری ساخت

پیش از پیاده‌سازی یادآور، مستندات رسمی Android برای آلارم دقیق، permissionها و اعلان‌ها بررسی شدند:

- `AlarmManager.setExactAndAllowWhileIdle` برای زمان‌بندی دقیق انتخاب شد.
- Android 12 به بعد برای برنامه‌های هدف‌گیرندهٔ SDK 31 یا بالاتر، `SCHEDULE_EXACT_ALARM` و بررسی `canScheduleExactAlarms()` را لازم می‌داند. دسترسی با `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` از تنظیمات Android درخواست می‌شود.
- Android 13 به بعد اجازهٔ runtime جداگانهٔ `POST_NOTIFICATIONS` می‌خواهد.
- پس از اعطای دسترسی آلارم دقیق، broadcast رسمی `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` امکان باززمان‌بندی را می‌دهد. هنگام راه‌اندازی گوشی نیز آلارم‌ها دوباره تنظیم می‌شوند. لغو دسترسی آلارم‌های دقیق را پاک می‌کند؛ بنابراین وضعیت هنگام بازشدن اپ دوباره بررسی می‌شود.
- `USE_EXACT_ALARM` انتخاب نشد؛ این اپ از کاربر دسترسی ویژهٔ `SCHEDULE_EXACT_ALARM` را هنگام فعال‌کردن یادآور می‌گیرد.

در CI، Compose BOM نسخهٔ `2026.12.00` به‌علت نیاز AARها به `compileSdk 37` و Android Gradle Plugin 9.1 با `compileSdk 36` و AGP 8.13.2 سازگار نبود. نسخهٔ پشته به Compose BOM `2026.06.01`، Activity Compose `1.12.4` و Lifecycle `2.10.0` تغییر کرد؛ metadata کتابخانه‌ها با SDK 36/AGP 8.13.2 سازگار است و build CI نتیجهٔ نهایی را تأیید می‌کند.

منابع رسمی:

- [Schedule alarms](https://developer.android.com/develop/background-work/services/alarms/schedule)
- [Android 14: Schedule exact alarms](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms)
- [Notification runtime permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- [AlarmManager reference: exact-alarm permission state broadcast](https://developer.android.com/reference/android/app/AlarmManager#ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)

## تصمیم‌های پیشنهادی بر پایه تحقیق

- **MVP:** ثبت و ویرایش کار، فهرست‌ها، امروز/پیش‌رو، تاریخ/ساعت، اولویت، زیرکار، یادآور محلی، تکرار ساده، ذخیره محلی، انگلیسی و فارسی.
- **مرحله بعد:** نمای تقویم هفتگی/ماهانه، ویجت، جست‌وجو و برچسب.
- **بیرون از نسخه اول:** حساب کاربری و همگام‌سازی، همکاری چندنفره، همگام‌سازی Google Calendar، فایل پیوست، یادآور مکانی، تحلیل بهره‌وری یا قابلیت‌های هوش مصنوعی.
- تصمیم کاربر برای نسخه اول: UI فارسی از تقویم شمسی و ارقام فارسی استفاده کند و UI انگلیسی از تقویم میلادی و ارقام لاتین. راهکار فنی تبدیل تاریخ پیش از طراحی انتخابگر بررسی شود.

## غربال نام محصول

نام انتخابی کاربر **TaskChin** با عنوان فارسی **«تسک‌چین: برنامه‌ریز روزانه»** است. در فارسی، «چین» بازی زبانی با چیدن و مرتب‌سازی تسک‌هاست. جست‌وجوی املای دقیق TaskChin و «تسک‌چین» در وب و نتایج نمایه‌شدهٔ Google Play، کافه‌بازار، مایکت و App Store اپ مدیریت کار دقیقی با همین نام نشان نداد. جست‌وجو یک صفحهٔ LinkedIn با نام TASKCHIN و یک اپ نزدیک‌نام TaskChain در App Store نشان داد؛ بنابراین این بررسی فقط غربال اولیهٔ نام است و استعلام علامت تجاری یا تضمین یکتایی جهانی نیست.

- [جست‌وجوی دقیق TaskChin در وب](https://www.google.com/search?q=%22TaskChin%22)
- [نتایج نمایه‌شدهٔ TaskChin در Google Play](https://www.google.com/search?q=site%3Aplay.google.com%2Fstore%2Fapps+%22TaskChin%22)
- [نتایج نمایه‌شدهٔ «تسک‌چین» در کافه‌بازار](https://www.google.com/search?q=site%3Acafebazaar.ir%2Fapp+%22%D8%AA%D8%B3%DA%A9%E2%80%8C%DA%86%DB%8C%D9%86%22)
- [نتایج نمایه‌شدهٔ «تسک‌چین» در مایکت](https://www.google.com/search?q=site%3Amyket.ir%2Fapp+%22%D8%AA%D8%B3%DA%A9%E2%80%8C%DA%86%DB%8C%D9%86%22)
- [جست‌وجوی TaskChin در App Store](https://apps.apple.com/us/search?term=TaskChin)
- [صفحهٔ LinkedIn با نام TASKCHIN](https://www.linkedin.com/showcase/taskchin/)
- [اپ نزدیک‌نام TaskChain در App Store](https://apps.apple.com/us/app/task-chain/id6752388763)

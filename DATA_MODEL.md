# مدل داده پیشنهادی

این طرح برای نسخه اول محلی و تک‌کاربره است. شناسه‌ها پایدار و مستقل از ترتیب نمایش باشند.

## Task

| فیلد | نوع مفهومی | توضیح |
|---|---|---|
| id | UUID | شناسه پایدار |
| title | متن | اجباری؛ بدون ترجمه |
| notes | متن nullable | توضیح اختیاری |
| listId | UUID | فهرست کار؛ مقدار پیش‌فرض Inbox |
| parentTaskId | UUID nullable | برای زیرکار؛ فقط یک سطح در نسخه اول |
| dueDate | LocalDate nullable | روز انجام به صورت تاریخ میلادی canonical؛ رابط فارسی آن را شمسی نمایش می‌دهد |
| dueTime | LocalTime nullable | ساعت محلی اختیاری |
| priority | enum | low، normal، high |
| isCompleted | boolean | وضعیت انجام |
| completedAt | Instant nullable | زمان تکمیل برای تاریخچه ساده |
| recurrence | enum nullable | none، daily، weekly یا monthly |
| recurrenceCalendar | enum nullable | تقویم مبنای سری (Jalali/Gregorian)؛ در تغییر زبان ثابت می‌ماند |
| recurrenceAnchorDay | integer nullable | روز اصلی ماه برای بازگشت پس از clamp در ماه کوتاه |
| seriesId | UUID nullable | پیوند رخدادهای یک کار تکرارشونده |
| generatedFromId | UUID nullable | رخداد قبلی که این رخداد بعدی از آن ساخته شده؛ برای جلوگیری از تولید تکراری |
| reminderEnabled | boolean | کاربر یادآور در زمان سررسید را خواسته است |
| reminderScheduled | boolean | زمان‌بندی واقعی در Android موفق بوده است |
| createdAt | Instant | زمان ایجاد |
| updatedAt | Instant | زمان آخرین تغییر |

## TaskList

| فیلد | نوع مفهومی | توضیح |
|---|---|---|
| id | UUID | شناسه |
| name | متن | نامی که کاربر می‌نویسد؛ ترجمه نشود |
| sortOrder | عدد | ترتیب نمایش |
| createdAt | Instant | زمان ایجاد |

Inbox یک فهرست سیستمی است و حذف نمی‌شود. هنگام حذف فهرست عادی، کارهای آن به Inbox انتقال می‌یابند.

## UserPreferences

| فیلد | نوع مفهومی | توضیح |
|---|---|---|
| appLanguage | en/fa/system | زبان انتخاب‌شده |
| firstDayOfWeek | enum nullable | در صورت نیاز به تقویم؛ مقدار پیش‌فرض بر اساس locale |
| displayCalendar | derived | از appLanguage مشتق می‌شود: fa=jalali، en=gregorian |
| numberStyle | derived | از appLanguage مشتق می‌شود: fa=persian، en=latin |

تنظیم زبان ممکن است با سیستم Android همگام شود؛ جزئیات پیاده‌سازی در [LOCALIZATION.md](LOCALIZATION.md) آمده است.

## قواعد داده

- عنوان پس از trim نباید خالی باشد.
- تاریخ بدون ساعت معتبر است و به معنای کار تمام‌روز تلقی می‌شود.
- ساعت بدون تاریخ پذیرفته نمی‌شود.
- زیرکار نمی‌تواند خودش زیرکار دیگری داشته باشد.
- تکمیل یک رخداد تکراری، رخداد فعلی را نگه می‌دارد و رخداد آینده را با همان seriesId می‌سازد.
- تاریخ و ساعت سررسید به شکل local date/time نگهداری شوند؛ زمان ایجاد/به‌روزرسانی و تکمیل به شکل instant ذخیره شوند.
- تاریخ canonical در ذخیره‌سازی میلادی بماند؛ تبدیل به تقویم شمسی فقط در مرز UI انجام شود. عوض‌کردن زبان نباید روز سررسید را تغییر دهد.
- یادآور از ترکیب `dueDate` و `dueTime` ساخته می‌شود؛ بدون هر دو فیلد فعال نیست.
- `reminderEnabled` خواستهٔ کاربر را نگه می‌دارد و `reminderScheduled` نتیجهٔ زمان‌بندی Android را؛ این دو وضعیت یکی نیستند.
- تبدیل زمان یادآور به زمان واقعی با منطقه زمانی جاری دستگاه انجام می‌شود؛ تغییر منطقه زمانی باید آزموده شود.
- تاریخ ماهانه با تقویم ثبت‌شده در `recurrenceCalendar` و روز اولیه در `recurrenceAnchorDay` جلو می‌رود؛ ماه کوتاه روز را موقتاً clamp می‌کند و رخدادهای بعدی دوباره به روز اصلی برمی‌گردند.

## شاخص‌های نسخه اول خارج از مدل

برچسب‌ها، فایل پیوست، همگام‌سازی، کاربران همکار، کامنت و تاریخچه کامل ویرایش در نسخه اول ذخیره نمی‌شوند.

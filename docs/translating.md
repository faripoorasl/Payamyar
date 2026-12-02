# ترجمهٔ پیام‌یار / Translating Payamyar

<div dir="rtl">

## ترجمهٔ برنامه (فارسی)

برنامه به انگلیسی منتشر می‌شود و از ترجمه‌های مشارکتی — حتی جزئی — استقبال می‌کند. هر رشتهٔ قابل‌مشاهده توسط کاربر در فایل XML منابع سادهٔ اندروید زیر [`app/src/main/res/values/`](../app/src/main/res/values/) قرار دارد؛ یک ترجمه، کپی همان فایل‌ها در پوشهٔ همسایه به نام زبان است. هیچ تغییری در کد لازم نیست و چیزی در زمان اجرا دانلود نمی‌شود — ترجمه مثل بقیهٔ چیزها داخل APK منتشر می‌شود.

**روش ارسال: pull request باز کنید.** گیت‌هاب فایل‌های `.xml` را به‌عنوان پیوستِ issue نمی‌پذیرد، پس لطفاً فایل‌ها را به issue پیوست نکنید؛ مخزن را فورک کنید، پوشهٔ `values-<code>/` را اضافه و PR باز کنید. اگر با گیت آشنا نیستید، ویرایشگر وب گیت‌هاب می‌تواند فایل‌ها را مستقیماً در فورک شما بسازد.

**نمونهٔ کامل و واقعی برای الگو گرفتن:** [`app/src/main/res/values-hi/`](../app/src/main/res/values-hi/) ترجمهٔ هندی است — همهٔ آیتم‌ها با همان چیدمان دو فایلیِ انگلیسی. می‌توانید آن پوشه را به‌جای انگلیسی به‌عنوان قالب شروع کپی کنید: چیدمان فایل‌ها، escaping، بلوک‌های جمع و نحوهٔ جای‌گذاری پارامترها از قبل به شکلی است که ساخت انتظار دارد، و متن انگلیسی فقط یک جست‌وجوی `name=` فاصله دارد.

### ۱. ساخت پوشه

فایل‌های انگلیسی را در پوشه‌ای تازه کپی کنید که نامش از قالب *resource qualifier* اندروید پیروی می‌کند، نه صرفاً نام زبان:

| زبان | پوشه |
| --- | --- |
| فارسی (منتشرشده) | `values-fa` |
| هندی (منتشرشده) | `values-hi` |
| روسی | `values-ru` |
| آلمانی | `values-de` |
| پرتغالی برزیل | `values-pt-rBR` (ناحیه با پیشوند `r`) |
| هینگلیش (منتشرشده) | `values-b+hi+Latn` (شکل BCP 47 با پیشوند `b+`) |
| صربی با خط لاتین | `values-b+sr+Latn` (شکل BCP 47 با پیشوند `b+`) |

فایل‌های انگلیسی بر اساس *قابل‌ترجمه‌بودن* تقسیم شده‌اند، نه بر اساس بخش برنامه. زیر `app/src/main/res/values/` سه فایل هست و دو تای آن را کپی می‌کنید:

```
strings.xml              هر چیزی که کاربر در برنامه می‌بیند - کپی کنید
strings_platform.xml     متنی که خود اندروید نشان می‌دهد (نام و توضیح کانال‌های
                         اعلان در تنظیمات سیستم، میان‌برهای لانچر، وضعیت
                         تحویل) - این هم کپی شود؛ فقط به این دلیل جدا است که
                         UI خود اندروید محدودیت طولی سخت‌گیرانه‌تری دارد
strings_notranslate.xml  نام محصول و URLها، همه با translatable="false" - کپی نکنید
```

`colors.xml` و `themes.xml` را رها کنید — رشته نیستند. ویژگی‌های `name="..."` را دست‌نخورده نگه دارید؛ فقط متنِ بین تگ‌ها عوض می‌شود. می‌توانید هر `<string>` را که هنوز ترجمه نکرده‌اید حذف کنید (بخش «ترجمهٔ جزئی» را ببینید)، اما هرگز نامی را تغییر ندهید یا نام جدید نسازید: بررسی `ExtraTranslation` در Android Lint برای نامی که در انگلیسی وجود ندارد، ساخت را می‌شکند.

**نام فایل‌های داخل پوشه مهم نیستند — نام رشته‌ها مهم است.** اندروید همهٔ فایل‌های `.xml` داخل `values-<code>/` را می‌خواند و هر رشته را با `name` خودش حل می‌کند؛ فایلی که رشته در آن نشسته برایش نامرئی است. پس می‌توانید همه را در یک فایل نگه دارید، تقسیم انگلیسی را آینه کنید یا هر چیدمانِ راحت دیگری بسازید.

### ۲. صیغه‌های جمع — رایج‌ترین نقطهٔ خطا

`<plurals>` انگلیسی فقط `one` و `other` می‌شناسد، چون انگلیسی همین را لازم دارد. **زبان شما ممکن است به بیشتری نیاز داشته باشد** و اندروید آیتم را با [قواعد جمع CLDR](https://www.unicode.org/cldr/charts/latest/supplemental/language_plural_rules.html) زبان شما انتخاب می‌کند، نه انگلیسی. دقیقاً همان صیغه‌هایی را بدهید که زبانتان استفاده می‌کند؛ صیغه‌ای که زبانتان نمی‌شناسد بی‌سروصدا نادیده گرفته می‌شود و صیغه‌ای که لازم است اما نداده‌اید به `other` برمی‌گردد که ناروان خوانده می‌شود.

فارسی مثل انگلیسی فقط `one` و `other` می‌گیرد؛ روسی به `one`، `few`، `many` و `other` نیاز دارد؛ لهستانی مثل روسی؛ عربی هر شش تا (`zero`، `one`، `two`، `few`، `many`، `other`)؛ ژاپنی و چینی فقط `other`. مرجع اندروید: [Quantity strings (plurals)](https://developer.android.com/guide/topics/resources/string-resource#Plurals).

### ۳. آرگومان‌های ترتیبی

جای‌نگه‌دارهایی مثل `%1$s`، `%2$d` و `%3$s` در زمان اجرا توسط برنامه پر می‌شوند. **همهٔ آن‌ها را با همان شماره و همان حرف نگه دارید** و بر اساس دستور زبان خودتان جابه‌جایشان کنید.

### ۴. چه چیزهایی را نباید ترجمه کرد

- همهٔ `strings_notranslate.xml` — نام برنامه و URLها؛ همه با `translatable="false"` علامت خورده‌اند.
- نام برندها و محصولات داخل رشته‌های قابل‌ترجمه (نام بانک‌ها، اپ‌ها و...).
- ویژگی‌های `name="..."` و جای‌نگه‌دارهای سبک `%1$s`.

### ۵. ترجمهٔ جزئی خوش‌آمدگویی است

برای باز کردن PR لازم نیست کار تمام باشد. اندروید هر رشته را مستقل حل می‌کند و برای هر نامی که پوشهٔ شما تعریف نکرده به انگلیسی برمی‌گردد؛ پس ترجمه‌ای که یک‌سوم برنامه را پوشش می‌دهد همین حالا مفید است و می‌تواند در چند PR رشد کند. پیکربندی Lint مخزن ([`app/lint.xml`](../app/lint.xml)) ترجمهٔ جاافتاده را هشدار می‌گیرد نه خطا. رشته‌های ترجمه‌نشده را حذف کنید و متن انگلیسی را داخلشان باقی نگذارید — متن انگلیسی در فایل ترجمه، در جدول وضعیت «تمام‌شده» به نظر می‌رسد و شکاف را پنهان می‌کند.

### ۶. تست محلی ترجمه

برنامه را طبق [building.md](building.md) بسازید و APK دیباگ را نصب کنید (`./gradlew installDebug`). سپس زبان را از یکی از دو راه عوض کنید:

- **زبان مخصوص برنامه** (اندروید ۱۳ به بالا): *تنظیمات ← برنامه‌ها ← پیام‌یار ← زبان*
- **زبان دستگاه**: *تنظیمات ← سیستم ← زبان‌ها و ورودی ← زبان‌ها*

هر صفحه‌ای را که ترجمه کرده‌اید باز کنید — کلمات بلند ممکن است در دکمه‌ها و عنوان اعلان‌هایی که برای انگلیسی اندازه گرفته شده‌اند سرریز کنند. پیش از push، بررسی کامل را همان‌طور که CI اجرا می‌کند، اجرا کنید:

```bash
./gradlew ktlintCheck lintDebug testDebugUnitTest
```

### ۷. فهرست فروشگاه F-Droid (اختیاری و جدا)

اگر می‌خواهید فهرست فروشگاهِ زبان شما هم ترجمه شود، یک پوشهٔ `fastlane/metadata/android/<code>/` با همان ساختار `en-US` بسازید (عنوان، توضیح کوتاه/بلند و changelogها؛ حداکثر طول‌ها در publishing-fdroid.md آمده است).

### ۸. جدول وضعیت در README

جدول «وضعیت ترجمه‌ها» در README **تولیدشده** است — با دست نپوچید — و این‌طور دوباره ساخته می‌شود:

```bash
python3 scripts/translation_status.py
```

**نحوهٔ شمارش پوشش:** مخرج، همهٔ آیتم‌های قابل‌ترجمه در انگلیسی است (هر `<string>`، `<plurals>` و `<string-array>` بدون `translatable="false"`؛ هر plurals یک آیتم). صورت، تعداد نام‌هایی است که پوشهٔ زبان شما تعریف می‌کند.

**پوشش حضور را می‌سنجد، نه کیفیت را.** اسکریپت فقط می‌داند نامی تعریف شده یا نه.

</div>

---

# Translating Payamyar (English original)

The app ships in English and welcomes community translations, including
partial ones. Every user-visible string lives in plain Android resource XML
under [`app/src/main/res/values/`](../app/src/main/res/values/); a translation
is a copy of those files in a sibling directory named for the language. No
code changes are needed and nothing is downloaded at runtime - a translation
ships inside the APK like everything else.

**How to submit: open a pull request.** GitHub rejects `.xml` files as issue
attachments - so please do not try to attach the files to an issue; fork the
repository, add your `values-<code>/` directory and open a PR. If git is new
to you, GitHub's web editor can create the files in your fork directly.

**A complete, real example to copy from:**
[`app/src/main/res/values-hi/`](../app/src/main/res/values-hi/) is the Hindi
translation. You may copy that directory as your starting template instead of
the English one: the file layout, escaping, plural blocks and placeholder
handling are already in the shape the build expects, and the English text is
one `name=` lookup away.

## 1. Create the directory

Copy the English files into a new directory whose name uses Android's
*resource qualifier* format, not a bare language name:

| Language | Directory |
| --- | --- |
| Persian (shipped) | `values-fa` |
| Hindi (shipped) | `values-hi` |
| Russian | `values-ru` |
| German | `values-de` |
| Brazilian Portuguese | `values-pt-rBR` (region prefixed with `r`) |
| Hinglish (shipped) | `values-b+hi+Latn` (BCP 47 form, `b+` prefix) |
| Serbian in Latin script | `values-b+sr+Latn` (BCP 47 form, `b+` prefix) |

The English strings are split by *whether they are translated*, not by
feature. There are three files under `app/src/main/res/values/`, and you copy
two of them:

```
strings.xml              everything the user sees in the app - copy this
strings_platform.xml     text shown by Android itself (notification channel
                         names and descriptions in system Settings, launcher
                         shortcuts, delivery status) - copy this too
strings_notranslate.xml  the product name and URLs, every one marked
                         translatable="false" - do NOT copy this
```

Leave `colors.xml` and `themes.xml` alone - they are not strings. Keep the
same `name="..."` attributes; only the text between the tags changes. You may
delete any `<string>` you have not translated yet (see "Partial
translations"), but never rename one or invent a new name: Android Lint's
`ExtraTranslation` check fails the build for a name that does not exist in
English.

**File names inside your directory do not matter - string names do.** Android
reads every `.xml` file in `values-<code>/` and resolves each string by its
`name`; the file a string sits in is invisible to it. You may keep everything
in one file, mirror the English split, or use any layout you find convenient.

## 2. Plural quantities - the thing most likely to go wrong

The English `<plurals>` declare only `one` and `other`, because that is all
English needs. **Your language may need more**, and Android picks the item
by your language's [CLDR plural rules](https://www.unicode.org/cldr/charts/latest/supplemental/language_plural_rules.html),
not by English's. Supply exactly the quantities your language uses; a
quantity your language does not use is silently ignored, and a quantity it
does use but you did not provide falls back to `other`, which reads wrongly.

Russian needs `one`, `few`, `many` and `other`; Polish matches Russian;
Arabic uses all six (`zero`, `one`, `two`, `few`, `many`, `other`); Japanese
and Chinese use only `other`. Android's reference is
[Quantity strings (plurals)](https://developer.android.com/guide/topics/resources/string-resource#Plurals).

## 3. Positional arguments

Placeholders such as `%1$s`, `%2$d` and `%3$s` are filled in by the app at
runtime. **Keep every one of them, with its number and its letter**, and feel
free to reorder them to suit your grammar.

## 4. What not to translate

- Everything in `strings_notranslate.xml` - the app name and the URLs, all
  marked `translatable="false"`.
- Brand and product names that appear inside otherwise translatable strings.
- The `name="..."` attributes and the `%1$s`-style placeholders.

## 5. Partial translations are welcome

You do not have to finish before opening a PR. Android resolves each string
independently and falls back to English for any name your directory does not
define, so a translation covering a third of the app is already useful and
can grow over several PRs. The repository's Lint configuration
([`app/lint.xml`](../app/lint.xml)) treats a missing translation as a warning,
not an error, so a partial `values-<code>/` passes the CI build. Simply
delete the `<string>` and `<plurals>` entries you have not translated yet
rather than leaving English text in them - English text in a translation file
looks "done" in the status table and hides the gap.

## 6. Testing a translation locally

Build the app as described in [building.md](building.md) and install the
debug APK on a device or emulator (`./gradlew installDebug`). Then switch
language either way:

- **Per-app language** (Android 13+): *Settings → Apps → Payamyar → Language*
- **Device language**: *Settings → System → Languages & input → Languages*

Open every screen you translated - long words can overflow buttons and
notification titles that were sized for English. Run the full check before
pushing, exactly as CI will:

```bash
./gradlew ktlintCheck lintDebug testDebugUnitTest
```

## 7. The F-Droid store listing (optional, separate)

To translate the store listing for your language too, add a
`fastlane/metadata/android/<code>/` directory mirroring `en-US` (title,
short/full description and changelogs; length limits in publishing-fdroid.md).

## 8. The status table in the README

The "Translation status" table in the README is **generated** - never edit it
by hand - and is regenerated with:

```bash
python3 scripts/translation_status.py
```

**How coverage is counted.** The denominator is every translatable item in
English (each `<string>`, `<plurals>` and `<string-array>` without
`translatable="false"`; each plurals counting as one item). The numerator is
how many of those names your locale directory defines.

**Coverage measures presence, not quality.** The script only knows whether a
name is defined.

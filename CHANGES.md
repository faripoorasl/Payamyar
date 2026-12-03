# CHANGES — فهرست تغییرات نسبت به نسخهٔ اصلی

<div dir="rtl">

این فایل طبق بند 4(b) لایسنس Apache 2.0، تغییرات اعمال‌شده روی پروژهٔ اصلی [Clear SMS](https://github.com/itsluminous/ClearSMS) را مستند می‌کند.

## نسخهٔ 1.1.2 — دسته‌بندی محتوایی تک‌پیام (fa.11)

طبق اصل «دسته‌بندی بر اساس محتوای هر پیام، نه اعتبار شمارهٔ فرستنده»، مکانیزم تشخیص تبلیغ (fa.7) روی پیکرهٔ واقعی ۱۵٬۵۵۳ پیامک فارسی کالیبره شد؛ خروجی تحلیل خط‌به‌خط در گزارش جداگانه مستند است:

- **تبلیغِ فرستندهٔ مهم، فقط خودِ آن پیام به «تبلیغات» می‌رود** — تراکنش‌ها، قبض‌ها و هشدارهای همان فرستنده دست‌نخورده در «مهم» می‌مانند؛ پیام‌های ترکیبی (قبض + دنبالهٔ تبلیغاتی) در «مهم» می‌مانند و هم‌زمان در قرص «تبلیغات» هم نشان داده می‌شوند.
- **ماشین تبلیغ شناخته‌شده‌تر شد:** پانویس لغو۱۱، خرید قسطی/اعتبار خرید، وام فوری/بدون ضامن، فروش بیمه، کلینیک و زیبایی، ملک و تور با قیمت، استخدام/درآمد، پنل پیامکی، دعوت همتا، افتتاح فروشگاه، دوره/وبینار، جمعه سیاه/بلک فرایدی، سود روزشمار و طلا، درصدهای تخفیف و کدهای تخفیف (`کد: ABC123`).
- **کلمات امنیتی/خدماتی دیگر برای تبلیغ، تله نیستند:** «رمز» که داخل کارمزد/ترمز/رمضان/رمزارز پنهان بود، دیگر هر پیامی را از تبلیغ نجات نمی‌دهد؛ شکل‌های خدماتی «رمز پویا/عبور/خود/...» به‌طور دقیق وتو می‌شوند. «درگاه» هم از فهرست وتو خارج شد (۳۳ تبلیغ پیکره به‌خاطر آن گم شده بود).
- **لنگرهای خدماتی تازه** تا پیام واقعی دنبالهٔ تبلیغاتی هم داشته باشد در «مهم» بماند: موجودی/مانده با مبلغ، شناسه قبض/پرداخت، کارمزد ارسال پیامک، سفارش/فاکتور/کد رهگیری، عوارض/آزادراه/خلافی، قطع برق/اختلال، حجم اینترنت تمام‌شده/سرعت سرویس، تعرفه، استفاده کرده اید/انقضا، نگه‌داری سرور/دیتاسنتر، شبای/سهمیه سوخت.
- **۹ قاعدهٔ بانکی فارسی که هرگز اجرا نمی‌شد اصلاح شد:** «واريز/خريد/بانك/تاييد/بانکي/ريال» با ي و ك عربی در الگو بودند در حالی که بدنهٔ پیام‌ها پیش از مقایسه به ی/ک فارسی یکدست می‌شوند — قواعد برداشت بانک ملی، واریز/برداشت بانک مسکن، ورود بانک ملت/سامان و مبلغ ریالی قبض MCI از fa.4 تاکنون مرده بودند.
- **سند قواعد bundled به v1.6:** ۱۸ قاعدهٔ تبلیغ sender-agnostic تازه (`iran-content-ad-*`) با گارد `iran_service_data` افزوده شد تا پیام واقعیِ خدماتی حتی با پانویس تبلیغاتی، در لایهٔ قواعد هم وتو شود.

## نسخهٔ 1.1.1 — ریبرند و انتشار مستقل

- **نام و هویت تازه:** نام برنامه از «Clear SMS» به «پیام‌یار» (Payamyar) تغییر کرد؛ شناسهٔ برنامه از `app.clearsms` به `ir.payamyar.app` تغییر کرد تا نسخهٔ اصلی و نسخهٔ فارسی بتوانند کنار هم نصب باشند.
- **آیکون تازه:** آیکون اجراکننده (adaptive، monochrome و legacy) با طراحی تازه و رنگ‌مایهٔ نیلی/کهربایی جایگزین شد.
- **لینک‌ها:** لینک «کد منبع» و «یادداشت‌های انتشار» در تنظیمات به مخزن فعلی (`faripoorasl/Payamyar`) اشاره می‌کند.
- **دونیت:** ردیف پشتیبانی درون‌برنامه‌ای به لینک زرین‌پالِ نگهدارنده تغییر کرد (ردیف PayPal غیرفعال باقی مانده است).
- **مستندات دوزبانه:** README و همهٔ صفحات مستندات و CONTRIBUTING به دو زبان فارسی و انگلیسی بازنویسی شدند؛ فایل CHANGES.md افزوده شد.
- **برچسب نسخه:** versionName `1.1.1` و versionCode `1` (هویت تازه، شمارش از نو).
- **لیبل اجراکنندهٔ فارسی:** برچسب صفحهٔ اصلی گوشی در دستگاه‌های فارسی «پیام‌یار» نمایش داده می‌شود.

## قابلیت‌های افزوده‌شده در سری fa (منتشرشدهٔ پیشین)

- **fa.5** — انتخابگر زبان درون‌برنامه‌ای: فارسی / انگلیسی / پیش‌فرض سیستم.
- **fa.6** — دکمهٔ «علامت‌گذاری همه به‌عنوان خوانده‌شده» در نوار بالای صندوق پیام.
- **fa.7** — دسته‌بندی تبلیغات بر پایهٔ محتوای پیام به‌جای شمارهٔ فرستنده؛ پشتیبانی از پیام‌های ترکیبی (قبض + تبلیغ در یک پیام، با دستهٔ دومین برای بخش تبلیغ)؛ کالیبراسیون واژگان فارسی (بسته، ریال و...) روی پیکرهٔ پیامک‌های واقعی؛ زیرساخت آزمون زبانی بومی.
- **fa.8** — رفع اشکال: تبلیغاتِ شماره‌های تازه (که پیش‌تر پیامی نفرستاده بودند) حالا درست در «تبلیغات» قرار می‌گیرند.
- **fa.9** — پیام‌های مخاطبین همیشه «شخصی» دسته‌بندی می‌شوند (بدون توجه به محتوا)؛ پاپ‌آپ اعلان فوری برای پیام‌های شخصی و تراکنش‌های بانکی.
- **امنیت** — جریان‌های بازیابی پشتیبان محدودشده، رمزگشایی امن نام پوشه‌ها، هم‌ترازی تست‌های اسکیمای برندها.

## موارد نیمه‌تمام / جایگزین‌های placeholder

- **لینک دونیت:** مقدار فعلی `https://zarinp.al/payamyar` یک placeholder است و باید با لینک واقعی نگهدارنده (زرین‌پال یا IDPay) جایگزین شود — در فایل `app/src/main/res/values/strings_notranslate.xml`.
- **اسکرین‌شات‌ها:** تصاویر فعلی از نسخهٔ اصلی گرفته شده‌اند و در نسخه‌های بعدی با تصاویر رابط فارسی پیام‌یار تازه‌سازی خواهند شد.

</div>

---

# CHANGES — list of modifications vs upstream

Per section 4(b) of the Apache 2.0 license, this file documents the changes applied to the original [Clear SMS](https://github.com/itsluminous/ClearSMS) project.

## v1.1.3 — Persian-first defaults and Important-first categorization (fa.11)

- **Persian is the default app language:** a device that has never picked a language now launches پیام‌یار in Persian on every Android version (the per-app locale on Android 13+ is supplied at attach time; the platform setting stays untouched until the user makes an explicit choice). "Persian / English / System default" all remain in Settings → Appearance → App language; an explicit "System default" is honoured permanently.
- **The default category is Important:** a message that matches no user rule, no bundled rule, no sender-directory entry, no contact and no content parser now files under «مهم» instead of «نامشخص», so nothing unclassified silently leaves the working inbox. The advertising machinery runs before the fold, so pure pitches and first-time-number ads from unmatched senders still go to «تبلیغات».
- **Explicit choices are never overridden:** a user rule or directory entry that files a sender as Unknown still keeps Unknown (the fold only applies to the final fallback), and user rules always keep their action.
- **New default pill order:** مهم، شخصی، رمز یکبار مصرف، نامشخص — then تبلیغات و هرزنامه (Important, Personal, OTP, Unknown, Ads, Spam). Users who customized the order keep their own.
- **Fixed the launcher "New message" shortcut:** the static shortcut still targeted the pre-rebrand `app.clearsms` package and could never open the composer on Payamyar installs; it now targets `ir.payamyar.app`.
- **Recalibrated the ad detector's bundle SERVICE forms (fa.11):** the v1.1.2 service anchors matched the activation CTA and the "تا پایان ماه" deadline of genuine bundle OFFERS, filing two calibrated offers MIXED (kept in Important); the rule now names the service verbs (فعال شد/فعالسازی شد، منقضی، پایان رسید، اتمام) that offers never carry.
- **Specific rules beat generic ones again:** the 18 sender-agnostic `iran-content-ad-*` rules (v1.1.2) outranked the fa.4 brand promo rules (ایرانسل، آسکی، دیجی‌کالا، تکنولایف، دکتردکتر) because of their higher priority; they now rank below every sender-specific rule, and the bundled rules document moved to v1.7.
- **Versioning:** versionName `1.1.3`, versionCode `3`.
- **Tests:** first-time-sender and default-tier tests updated; new regressions pin the default tier and the explicit-Unknown carve-out; the full suite (3,449 tests) runs green — the 7 latent failures shipped inside v1.1.2 are fixed.

## v1.1.2 — per-message content classification

- **Sender-independent ad detection (the user's core principle):** classification is decided by the content of each single message, never by the sender's reputation; only the individual ad message moves to Ads (under its own sender name and shortcode) while that sender's transactions, bills and alerts stay Important. Calibrated against a real 15,553-message Persian inbox corpus.
- **Complete Iranian ad machinery:** لغو۱۱ footer, BNPL credit buys, instant loans, insurance sales, clinics, real-estate/travel price quotes, job ads, SMS panels, referral CTAs, store openings, courses/webinars, Black-Friday, gold/investment pitches, percent-off figures and promo codes.
- **Mixed messages** (a bill or transaction with a marketing tail) stay Important AND surface under the Ads pill.
- **Service content protected from false demotion:** balance/remaining with amount, bill & payment IDs, SMS fees, orders & tracking codes, tolls & fines, power cuts, data-exhaustion warnings, tariffs, usage/expiry notices, server maintenance, Sheba/fuel quota.
- **Fixed 9 Persian bank rules** that could never match (Arabic ي/ك in patterns vs normalized bodies), including Bank Melli withdrawal, Maskan deposits and MCI/TCI/Irancell bill amounts; bundled rules document v1.6 with 18 new sender-agnostic content-ad rules.

## v1.1.1 — rebrand and standalone release

- **New name and identity:** the app is renamed from "Clear SMS" to Payamyar (پیام‌یار); the application id changed from `app.clearsms` to `ir.payamyar.app`, so the Persian edition can be installed alongside the original.
- **New launcher icon:** adaptive, monochrome and legacy icons replaced with a new indigo/amber mark.
- **Links:** the in-app "Source code" and "Release notes" links now point at this repository (`faripoorasl/Payamyar`).
- **Donation:** the in-app support row now opens the maintainer's ZarinPal link (the PayPal row stays disabled).
- **Bilingual documentation:** README, all docs pages and CONTRIBUTING were rewritten in Persian and English; this CHANGES.md was added.
- **Versioning:** versionName `1.1.1`, versionCode `1` (fresh identity, fresh counter).
- **Localized launcher label:** Persian devices show «پیام‌یار» on the home screen.

## Features added in the earlier fa series

- **fa.5** — in-app language picker: Persian / English / system default.
- **fa.6** — "Mark all as read" button in the inbox app bar.
- **fa.7** — content-based promotion classification (instead of sender-number based); mixed messages (bill + ad in one SMS) split across categories; Persian keyword calibration (بسته، ریال, ...) validated against a real-message corpus; native language test lab.
- **fa.8** — bug fix: advertisements from first-time (never-messaged) numbers now land under Promotional.
- **fa.9** — contact messages are always categorized as Personal regardless of content; heads-up notification popups for personal and bank-transaction messages.
- **Security** — bounded restore streams, safe directory-name decoding, brand schema test alignment.

## Open items / placeholders

- **Donation link:** the current `https://zarinp.al/payamyar` is a placeholder and must be replaced with the maintainer's real ZarinPal/IDPay link — see `app/src/main/res/values/strings_notranslate.xml`.
- **Screenshots:** current images come from the upstream app and will be refreshed with Persian Payamyar UI shots in a future release.

# پیام‌یار — Payamyar

<div dir="rtl">

[![CI](https://github.com/faripoorasl/Payamyar/actions/workflows/android.yml/badge.svg)](https://github.com/faripoorasl/Payamyar/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/faripoorasl/Payamyar?sort=semver)](https://github.com/faripoorasl/Payamyar/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/faripoorasl/Payamyar/total?logo=github&label=downloads&color=success)](https://github.com/faripoorasl/Payamyar/releases)
[![Stars](https://img.shields.io/github/stars/faripoorasl/Payamyar?style=flat&color=gold)](https://github.com/faripoorasl/Payamyar/stargazers)

<p align="center">
  <img width="240" alt="دریافت از گیت‌هاب"
       src="docs/badges/get-it-on-github.png" />
&nbsp;
  <img width="240" alt="دریافت با Obtainium"
       src="docs/badges/get-it-on-obtainium.png" />
</p>

**پیام‌یار** یک پیام‌رسان پیامکِ هوشمند، کاملاً آفلاین و متن‌باز برای اندروید است که صندوق پیام‌های شما را خودکار مرتب می‌کند: پیام‌های شخصی، تراکنش‌های بانکی، قبض‌ها، کدهای یک‌بارمصرف (OTP) و تبلیغات را دسته‌بندی می‌کند، تراکنش‌ها را به یک داشبورد مالی شخصی تبدیل می‌کند و یادآور قبض‌ها را نشان می‌دهد — همهٔ این‌ها روی خود گوشی و بدون ارسال حتی یک بایت داده به بیرون.

این پروژه، نسخهٔ شخصی‌سازی‌شدهٔ فارسیِ پروژهٔ متن‌باز [Clear SMS](https://github.com/itsluminous/ClearSMS) است که تحت لایسنس Apache 2.0 منتشر می‌شود؛ فهرست کامل تغییرات نسبت به نسخهٔ اصلی در فایل [CHANGES.md](CHANGES.md) آمده است.

| ![صندوق پیام](docs/screenshots/inbox.png) | ![داشبورد مالی](docs/screenshots/finance.png) | ![هشدارها](docs/screenshots/alerts.png) |
| --- | --- | --- |
| ![جزئیات حساب](docs/screenshots/account-detail.png) | ![تنظیمات](docs/screenshots/settings.png) | ![جستجو](docs/screenshots/search.png) |
| ![اعلان تراکنش](docs/screenshots/notifications.png) | ![اعلان OTP](docs/screenshots/otp-notification.png) | ![قفل اثر انگشتی](docs/screenshots/balance-lock.png) |
| ![حالت تاریک](docs/screenshots/dark-inbox.png) | | |

## ✨ ویژگی‌ها

- **صندوق پیام هوشمند** — پیام‌ها به‌طور خودکار در دسته‌های «مهم»، «تبلیغات»، «شخصی»، «OTP» و «نامشخص» مرتب می‌شوند. موتور دسته‌بندی شفاف و مبتنی بر قاعده است؛ هیچ جعبه‌سیاهی در کار نیست و همهٔ قواعد به‌صورت JSON خوانا و قابل‌ویرایش‌اند. برای پیامک‌های ایرانی، تشخیص بر پایهٔ خودِ متن پیام انجام می‌شود: تبلیغات (تخفیف، بستهٔ اینترنت، لینک‌های کوتاه و...) جدا می‌شوند و اگر یک پیام هم‌زمان قبض و تبلیغ باشد، هر بخش به دستهٔ خودش می‌رود.
- **پیام‌های مخاطبین همیشه شخصی‌اند** — هر پیامی که از مخاطبین دفترچهٔ تلفن برسد، فارغ از محتوایش، در دستهٔ «شخصی» قرار می‌گیرد.
- **پاپ‌آپ پیام‌های مهم** — پیام‌های شخصی و تراکنش‌های بانکی به‌صورت اعلان فوری (heads-up) روی صفحه نمایش داده می‌شوند.
- **داشبورد مالی** — تراکنش‌های واریز و برداشت از پیامک بانکی استخراج و به حساب‌ها، کارت‌ها و خلاصهٔ هزینه‌ها تبدیل می‌شود، با نمودارهای کاملاً محلی.
- **قبض‌ها و هشدارها** — سررسید قبض، قسط، بیمه و کارت اعتباری در یک نمای «هشدارها» جمع می‌شود؛ به‌همراه سفرهای قطار و هواپیما و وضعیت مرسولات پستی.
- **پیام‌رسانی کامل** — ارسال و دریافت SMS و MMS (با فشرده‌سازی تصویر روی دستگاه)، پاسخ سریع، و ارسال مجدد پیامک‌ها به برنامهٔ پیام‌رسان سیستم در صورت نیاز.
- **دکمهٔ «علامت‌گذاری همه به‌عنوان خوانده‌شده»** — درست مثل Google Messages، با یک لمس همهٔ پیام‌ها خوانده می‌شوند.
- **رابط کاربری کاملاً فارسی** — ترجمهٔ ۱۰۰ درصدی فارسی، انتخاب زبان درون‌برنامه‌ای (فارسی / انگلیسی / پیش‌فرض سیستم) و پشتیبانی کامل از راست‌به‌چپ.
- **حریم خصوصی واقعی** — بدون مجوز اینترنت، بدون Firebase، بدون سرویس‌های گوگل؛ هیچ داده‌ای از گوشی خارج نمی‌شود.
- **بکاپ و بازیابی** — پشتیبان‌گیری و بازیابی تنظیمات و داده‌ها به‌صورت فایل، کاملاً محلی.

## 📲 دانلود و نصب

📖 **راهنمای گام‌به‌گام نصب، مجوزها و فعال‌سازی پیام‌رسان پیش‌فرض:** [docs/install-guide.md](docs/install-guide.md)

۱. آخرین APK را از صفحهٔ [Releases](https://github.com/faripoorasl/Payamyar/releases) دانلود کنید (فایل `Payamyar-x.y.z.apk`).
۲. روی اندروید ۶ به بالا اجرا می‌شود؛ روی **گلکسی A05s با اندروید ۱۳ و ۱۴** آزمایش شده است. APK از نوع universal است و روی همهٔ معماری‌ها (arm64-v8a و...) نصب می‌شود.
۳. برای نصب، اجازهٔ «نصب برنامه‌های ناشناس» را به مرورگر یا فایل‌منیجر خود بدهید.
۴. هنگام نخستین اجرا، برنامه را به‌عنوان **پیام‌رسان پیش‌فرض** تنظیم کنید تا دریافت و ارسال پیام درست کار کند.
۵. نکتهٔ سامسونگ: اگر پیام «App was denied access» دیدید، به «تنظیمات ← برنامه‌ها ← پیام‌یار» بروید، از منوی ⋮ گزینهٔ **Allow restricted settings** را فعال کنید و دوباره «تنظیم به‌عنوان پیش‌فرض» را بزنید.
۶. اگر پیش‌تر نسخهٔ دیگری از ClearSMS یا پیام‌یار را نصب داشته‌اید: برای انتقال داده‌ها، در برنامهٔ قبلی از **تنظیمات ← پشتیبان‌گیری** فایل پشتیبان بسازید و در پیام‌یار با **بازیابی** آن را برگردانید. سپس نسخهٔ قبلی را حذف کنید.
۷. **به‌روزرسانی از ۱.۱.۱ به ۱.۱.۲ یا مهاجرت از ClearSMS:** کلید امضای ۱.۱.۱ در بازیافت محیط ساخت از بین رفت و از ۱.۱.۲ کلید تازه‌ای استفاده می‌شود؛ پس هنگام نصب روی نسخهٔ ۱.۱.۱ پیام «برنامه نصب نشد» می‌بینید — اول نسخهٔ قبلی را حذف، پشتیبان را برگردانید، سپس ۱.۱.۲ را نصب کنید.

## 🔄 تغییرات نسبت به نسخهٔ اصلی

- ریبرند کامل: نام تازه (پیام‌یار / Payamyar)، شناسهٔ برنامه (`ir.payamyar.app`)، آیکون تازه و لینک‌های به‌روزشده
- ترجمهٔ کامل فارسی رابط کاربری و مستندات دوزبانه (فارسی/انگلیسی)
- تشخیص تبلیغات بر پایهٔ محتوای پیام (نه شمارهٔ فرستنده) — از جمله تبلیغاتِ شماره‌های تازه‌ناشناس؛ اگر یک فرستندهٔ مهم تبلیغ بفرستد فقط همان پیام به «تبلیغات» می‌رود و پیام‌های خدماتی بعدی همان شماره در «مهم» می‌مانند (کالیبره‌شده روی پیکرهٔ ۱۵٬۵۵۳ پیامک واقعی — v1.1.2)
- دسته‌بندی پیام‌های مخاطبین به‌عنوان «شخصی» بدون توجه به محتوا
- پاپ‌آپ (اعلان فوری) برای پیام‌های شخصی و تراکنش‌های بانکی
- دکمهٔ «علامت‌گذاری همه به‌عنوان خوانده‌شده»
- بهبودهای امنیتی (پایش‌گری محدودشدهٔ بازیابی پشتیبان، رمزگشایی امن نام پوشه‌ها و...)
- فهرست کامل و تاریخ‌دار در [CHANGES.md](CHANGES.md)

## 🌍 وضعیت ترجمه‌ها

</div>

<!-- translation-status:start -->
<!-- Generated by scripts/translation_status.py - do not edit by hand. -->
| Language | Code | Translated | Coverage |
| --- | --- | ---: | ---: |
| Hinglish | `b+hi+Latn` | 824 / 834 | 98% |
| German | `de` | 824 / 834 | 98% |
| Spanish | `es` | 824 / 834 | 98% |
| Persian | `fa` | 834 / 834 | 100% |
| Hindi | `hi` | 824 / 834 | 98% |
| Polish | `pl` | 824 / 834 | 98% |
| Russian | `ru` | 824 / 834 | 98% |

Coverage counts strings the translation defines, out of 834 translatable items in English (each plural counted once); it measures presence, not quality. Regenerate with `python3 scripts/translation_status.py`.
<!-- translation-status:end -->

<div dir="rtl">

## 💖 حمایت مالی

اگر «پیام‌یار» برایتان مفید است و مایلید از ادامهٔ توسعهٔ آن حمایت کنید، می‌توانید از طریق لینک زیر هدیه‌ای کوچک تقدیم کنید:

**زرین‌پال:** [https://zarinp.al/payamyar](https://zarinp.al/payamyar)

هر مبلغی — هرچند کوچک — انگیزهٔ ادامهٔ توسعه، رفع اشکال و افزودن قابلیت‌های تازه است. 🙏
راه‌های دیگر حمایت: ستاره‌دادن به مخزن ⭐، گزارش اشکال و پیشنهاد قابلیت در بخش [Issues](https://github.com/faripoorasl/Payamyar/issues)، بهبود ترجمه‌ها و افزودن قواعد تازه برای بانک‌ها و سازمان‌های ایرانی.

## 📜 مجوز و یادکردها

این پروژه تحت [لایسنس Apache 2.0](LICENSE) منتشر می‌شود.

بر پایهٔ پروژهٔ **Clear SMS** اثر Prakash ([itsluminous/ClearSMS](https://github.com/itsluminous/ClearSMS)) — با سپاس فراوان از نویسندهٔ اصلی و همهٔ مشارکت‌کنندگان. متن اتریبیوشن و یادکردهای لایسنس لوگوها در فایل [NOTICE](NOTICE) حفظ شده است.

## 🛠 ساخت از سورس

پیش‌نیازها و دستورهای ساخت در [docs/building.md](docs/building.md) آمده است؛ سایر صفحات:

- [docs/release-signing.md](docs/release-signing.md) — امضای نسخهٔ منتشرشده
- [docs/adding-rules.md](docs/adding-rules.md) — افزودن قواعد دسته‌بندی تازه
- [docs/translating.md](docs/translating.md) — افزودن یا بهبود ترجمه‌ها
- [docs/publishing-fdroid.md](docs/publishing-fdroid.md) — انتشار در F-Droid
- [CONTRIBUTING.md](CONTRIBUTING.md) — راهنمای مشارکت

---

</div>

# Payamyar (English)

**Payamyar** is a smart, fully offline, open-source SMS app for Android that automatically organizes your inbox: it categorizes personal messages, bank transactions, bills, OTPs and promotions, turns transactions into a personal finance dashboard, and surfaces bill reminders — all completely on-device, with not a single byte of data leaving your phone.

This project is the personalized Persian edition of the open-source [Clear SMS](https://github.com/itsluminous/ClearSMS) project, released under the Apache 2.0 license. The full list of changes compared to upstream lives in [CHANGES.md](CHANGES.md).

## ✨ Features

- **Smart inbox** — messages are automatically sorted into Important, Promotional, Personal, OTP and Unknown using a transparent, rule-based engine: no black box, every rule is human-readable JSON you can inspect and edit. For Iranian messages, detection is content-based: ads (discounts, data bundles, short links, ...) are separated, and a message that mixes a bill with an ad gets each part filed under its own category. When a trusted sender advertises, only that single message moves to Ads - its transactions, bills and alerts stay in Important (calibrated on a real 15,553-message Persian inbox, v1.1.2).
- **Contacts are always personal** — any message from a phone-book contact lands in the Personal category regardless of its content.
- **Heads-up popups** — personal messages and bank transactions pop up instantly as high-priority notifications.
- **Finance dashboard** — debit/credit transactions are extracted from bank SMS into accounts, cards and spend summaries with fully local charts.
- **Bills and alerts** — upcoming bills, installments, insurance and credit-card due dates in one Alerts view, plus train/flight journeys and parcel tracking.
- **Full messaging** — SMS and MMS send/receive (default-SMS-app role) with on-device image compression, quick reply and system-store reinsertion.
- **Mark all as read** — just like Google Messages, one tap marks everything read.
- **Fully Persian UI** — 100% Persian translation, in-app language picker (Persian / English / system) and complete RTL support.
- **Real privacy** — no INTERNET permission, no Firebase, no Google services; nothing ever leaves the phone.
- **Backup & restore** — local, file-based backup and restore of settings and data.

## 📲 Download & install

📖 **Full step-by-step guide — install, permissions and default-SMS activation:** [docs/install-guide.md](docs/install-guide.md)

1. Grab the latest APK from the [Releases](https://github.com/faripoorasl/Payamyar/releases) page (`Payamyar-x.y.z.apk`).
2. Runs on Android 6+ (API 23); tested on a **Galaxy A05s with Android 13/14**. The APK is universal and installs on every ABI (arm64-v8a and friends).
3. Allow "install unknown apps" for your browser or file manager.
4. On first launch, set Payamyar as the **default SMS app** so receiving and sending work.
5. Samsung note: if you see "App was denied access", open Settings → Apps → Payamyar, tap the ⋮ menu, enable **Allow restricted settings**, then retry "Set as default".
6. Coming from another ClearSMS or Payamyar build: use **Settings → Backup** in the old app, then **Restore** in Payamyar to move your data, and uninstall the old one afterwards.
7. **Updating from v1.1.1 to v1.1.2:** the v1.1.1 signing key was lost in a build-environment recycle and v1.1.2 ships with a fresh key, so installing over v1.1.1 fails with "App not installed" — uninstall v1.1.1 first, restore your backup, then install v1.1.2.

## 🌍 Translation status

See the table above — Persian is at 100% coverage.

## 💖 Donate

If Payamyar is useful to you and you would like to support its development, a small gift goes a long way:

**ZarinPal:** [https://zarinp.al/payamyar](https://zarinp.al/payamyar)

Any amount keeps development, bug fixing and new features going. 🙏
Other ways to help: star the repo ⭐, report bugs or propose features in [Issues](https://github.com/faripoorasl/Payamyar/issues), improve translations, and add categorization rules for Iranian banks and organizations.

## 📜 License & notices

This project is released under the [Apache License 2.0](LICENSE).

Based on **Clear SMS** by Prakash ([itsluminous/ClearSMS](https://github.com/itsluminous/ClearSMS)) — many thanks to the original author and all contributors. The original copyright, patent and attribution notices are retained in [NOTICE](NOTICE).

## 🛠 Building from source

Requirements and build commands live in [docs/building.md](docs/building.md); other pages:

- [docs/release-signing.md](docs/release-signing.md) — signing release builds
- [docs/adding-rules.md](docs/adding-rules.md) — adding categorization rules
- [docs/translating.md](docs/translating.md) — adding or improving translations
- [docs/publishing-fdroid.md](docs/publishing-fdroid.md) — publishing to F-Droid
- [CONTRIBUTING.md](CONTRIBUTING.md) — contribution guide

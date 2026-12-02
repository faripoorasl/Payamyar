# مشارکت در قواعد / Contributing rules

<div dir="rtl">

## مشارکت در قواعد (فارسی)

قواعد دسته‌بندی زیر [`rules/`](../rules/) زندگی می‌کنند و هنگام ساخت داخل APK بسته‌بندی می‌شوند — با هر به‌روزرسانی برنامه، آخرین قواعدِ مشارکتی منتشر می‌شود. راهنمای گام‌به‌گام در [adding-rules.md](adding-rules.md) و مرجع کامل اسکیمای JSON در [CONTRIBUTING.md](../CONTRIBUTING.md) است.

دو راه برای مشارکت:

1. **Pull request** — یک فایل JSON زیر `rules/<region>/<category>/` اضافه یا ویرایش کنید و PR باز کنید (در صورت تمایل از قالب issue «Rule contribution» استفاده کنید).
2. **ایمیل از داخل برنامه** — در برنامه به *تنظیمات ← قواعد ← اشتراک‌گذاری قواعد با توسعه‌دهنده* بروید. برنامه ایمیلی با فایل JSON قواعد صادراتی شما می‌سازد؛ موارد بررسی‌شده در انتشار بعدی گنجانده می‌شوند. هیچ دانلود قاعده در زمان اجرا وجود ندارد — برنامه کاملاً آفلاین می‌ماند.

برای آزمایش یا گرفتن اسکرین‌شات با اپلیکیشن پر از دادهٔ واقعی‌نما بدون استفاده از پیام‌های واقعی، پیکرهٔ نمایشی را روی شبیه‌ساز پخش کنید — بخش [`scripts/demo/`](../scripts/demo/).

### یافتن قواعدِ جاافتاده با پیام‌های خودتان

مفیدترین مشارکت این است که بگویید برنامه کدام پیام‌های *شما* را درست دسته‌بندی نمی‌کند. اسکریپت `scripts/audit_rule_coverage.py` قواعدِ همراه و دایرکتوری شناسهٔ فرستنده‌ها را روی یک پیکرهٔ واقعی پیامک اجرا می‌کند و دقیقاً همین را گزارش می‌دهد. روی کامپیوتر شما اجرا می‌شود، به ساخت برنامه نیاز ندارد و به‌طور پیش‌فرض **همهٔ ارقام را ماسک می‌کند** تا خروجی قابل‌اشتراک باشد.

**۱. پیش‌نیازها:** Python 3.8+ (`python3 --version`)، ابزار `adb` از [platform-tools](https://developer.android.com/tools/releases/platform-tools) (در مک: `brew install android-platform-tools`) و کلون مخزن: `git clone https://github.com/faripoorasl/Payamyar.git && cd Payamyar`

**۲. فعال‌سازی USB debugging روی گوشی:** در *تنظیمات ← دربارهٔ گوشی ← اطلاعات نرم‌افزار* هفت بار روی **شمارهٔ Build** بزنید تا گزینه‌های توسعه‌دهنده باز شود؛ سپس *تنظیمات ← گزینه‌های توسعه‌دهنده ← USB debugging* را روشن کنید، گوشی را با USB وصل و پیام «Allow USB debugging?» را تأیید کنید؛ `adb devices` باید دستگاه را با وضعیت `device` نشان دهد.

**۳. اجرای بررسی:**

```bash
python3 scripts/audit_rule_coverage.py --from-device
```

اسکریپت پیامک‌ها را فقط از طریق `adb` در حافظه می‌خواند — هیچ کپی‌ای از پیام‌های شما جایی ذخیره نمی‌کند. روی صندوق بزرگ یک‌دو دقیقه طول می‌کشد.

**۴. خواندن گزارش:**

- **پوشش (Coverage)** — سهم پیام‌هایی که دستهٔ مطمئن گرفتند.
- **تعداد برخورد هر قاعده** — کدام قواعد کار را انجام می‌دهند.
- **پیام‌های unmatched** — گروه‌بندی‌شده بر اساس فرستنده و شکل متن، مرتب بر اساس تکرار؛ همین فهرست ارزش گزارش‌دادن دارد: فرستنده‌های بالای فهرست، بزرگ‌ترین شکاف‌ها هستند.
- **تفکیک قواعد `generic-*`** — پیام‌هایی که فقط قواعد catch-all گرفته‌اند، به تفکیک فرستنده. قواعد عمومی تورِ امنِ آخرِ خط‌اند؛ هر چیز اینجا شایستهٔ یک قاعدهٔ اختصاصی همان فرستنده است.

فلگ‌های مفید: `--top N`، `--generic-top N`، `--no-generic-breakdown` و `--min-coverage N` (زیر آستانه با کد غیرصفر خارج می‌شود تا بتوان CI را گیت کرد).

**۵. اشتراک‌گذاری یافته‌ها:** با قالب **Rule contribution** یک issue باز کنید و بخش‌های *unmatched groups* و *generic breakdown* را بچسبانید. پیش از ارسال، متن را بخوانید: ارقام به `X` ماسک می‌شوند اما **نام‌ها، ایمیل‌ها، URLها و کد سفارش ماسک نمی‌شوند — خودتان بررسی کنید**؛ هرگز روی چیزی که عمومی می‌گذارید `--no-redact` نزنید؛ فایل پیکره را داخل مخزن نگذارید و dump کامل را پیوست نکنید. بهتر از همه، خودتان PR بفرستید: قواعد JSON ساده هستند و اسکیمای آن‌ها در CONTRIBUTING.md مستند است. قواعد فقط باید الگوهای عمومی و نام برندهای عمومی داشته باشند — هرگز شمارهٔ حساب، مبلغ یا جزئیات شخصی.

اگر اصلاً نمی‌خواهید از کامپیوتر استفاده کنید، خود برنامه نسخهٔ ساده‌تری از همین را دارد: *تنظیمات ← قواعد ← اشتراک‌گذاری قواعد با توسعه‌دهنده* فایل JSON قواعد صادراتی شما را ایمیل می‌کند که نشان می‌دهد چه چیزهایی را مجبور شده‌اید دستی اضافه کنید.

**پایش از فایل به‌جای گوشی** — اگر پیکرهٔ صادرات‌شدهٔ JSONL دارید (هر خط یک شیء `{"sender": ..., "body": ...}`):

```bash
python3 scripts/audit_rule_coverage.py corpus.jsonl --min-coverage 80
```

### پایگاه دادهٔ شناسهٔ فرستنده‌ها

دایرکتوری مشارکتیِ شناسهٔ فرستنده‌ها در `rules/sender_ids/india_sender_ids.json.gz` است و با این دستور به دارایی SQLiteِ همراه برنامه تبدیل می‌شود:

```bash
python3 scripts/build_sender_db.py \
  rules/sender_ids/india_sender_ids.json.gz \
  app/src/main/assets/sender_ids.db
```

بعد از ویرایش JSON، فایل `.db` را دوباره بسازید و هر دو فایل را در PR بگنجانید.

برای اصلاح‌های کوچکِ ورودی‌های اشتباه، لازم نیست `.db` بزرگ را بازسازی کنید: اصلاحیه را به [`rules/sender_ids/corrections.json`](../rules/sender_ids/corrections.json) اضافه و در `app/src/main/assets/sender_id_corrections.json` کپی کنید (یک تست واحد دو نسخه را یکسان نگه می‌دارد). اصلاحیه‌ها پیش از دایرکتوریِ همراه بررسی می‌شوند و برای همان شناسهٔ نرمال‌شده همیشه برنده‌اند.

### جدول هویت برندها

آواتار فرستنده‌های برندهای شناخته‌شده از جدول [`rules/brands/brands.json`](../rules/brands/brands.json) می‌آید که به‌صورت `app/src/main/assets/brands.json` داخل APK قرار می‌گیرد (تست واحد دو نسخه را یکسان نگه می‌دارد — نسخهٔ مرجع در `rules/brands/` را ویرایش و کپی کنید). برای برندهایی که لوگوی واقعی ندارند (پایین‌تر)، برنامه یک **نشانِ اصلی** از این مشخصات می‌سازد: کاشی دایره‌ای به رنگ اصلی منتشرشدهٔ برند، یک مونوگرام کوتاه و یک نشانِ دسته؛ رنگ متن بر اساس luminance و طبق WCAG انتخاب می‌شود تا همیشه خوانا بماند.

هر ورودی چنین شکلی دارد:

```json
{
  "key": "hdfc",
  "name": "HDFC Bank",
  "category": "BANK",
  "color": "#004C8F",
  "monogram": "H",
  "senders": ["HDFCBK", "HDFCB"],
  "aliases": ["HDFC", "HDFC BANK"]
}
```

- `key` — شناسهٔ یکتای حروف کوچک (همان کلید نام فایل لوگوی بسته‌بندی‌شده).
- `category` — یکی از `BANK`، `CARD`، `WALLET`، `TELECOM`، `ECOMMERCE`، `DELIVERY`، `GOVERNMENT`، `UTILITY`، `INVESTMENT`، `HEALTH`، `TRAVEL`، `OTHER`.
- `color` — رنگ اصلیِ منتشرشدهٔ برند به شکل `#RRGGBB`.
- `monogram` — ۱ تا ۳ نویسه که روی کاشی کشیده می‌شود.
- `senders` — شناسه‌های دقیق فرستنده پس از نرمال‌سازی TRAI (`VM-HDFCBK` ← `HDFCBK`).
- `aliases` — نام‌های کامل‌کلمه که با نام‌های نمایشیِ حل‌شده مقایسه می‌شوند.

### لوگوهای بسته‌بندی‌شدهٔ فرستنده‌ها

APK برای ۲۷ برند منتخب، تصویر لوگوی واقعی دارد: `app/src/main/assets/logos/` (~۱۸۰ کیلوبایت، PNG، حداکثر ۲۵۶ پیکسل). تصاویر توسط [`scripts/build_logo_pack.py`](../scripts/build_logo_pack.py) `--bundle` از آخرین کامیت‌های دو پروژهٔ MIT ([auraveni/global-bank-logos](https://github.com/auraveni/global-bank-logos) و [cashfree/payments-icons-library](https://github.com/cashfree/payments-icons-library)) گردآوری می‌شوند؛ کامیت دقیقِ هر ساخت در MANIFEST ثبت است تا مجموعهٔ دارایی‌ها ردیابی‌پذیر بماند. منشأ هر فایل در `app/src/main/assets/logos/MANIFEST.md` و متن لایسنس‌های MIT در [NOTICE](../NOTICE) است.

از نظر حقوقی: لایسنس‌های MIT مبدأ فقط بسته‌بندی و توزیع فایل‌ها را پوشش می‌دهند — خود لوگوها علامت تجاری بانک‌ها و پذیرنده‌ها هستند و صرفاً برای برچسب‌گذاری فرستندهٔ پیام در صندوق پیام خودِ کاربر بسته‌بندی می‌شوند. هیچ لوگویی در زمان اجرا دانلود نمی‌شود (برنامه مجوز شبکه ندارد)؛ برندهای بدون لوگو، کاشی تولیدی توضیح‌داده‌شدهٔ بالا را می‌گیرند.

زنجیرهٔ جایگزین آواتار به ترتیب: عکس مخاطب ← لوگوی بسته‌بندی‌شده ← کاشی تولیدی برند ← گلیف دسته ← آواتار حرفی. همهٔ این‌ها پشت تنظیم *تنظیمات ← ظاهر ← نمایش لوگوها و عکس مخاطبین* است و همه‌جا به‌صورت کاشی دایره‌ای یکسان در صندوق پیام، گفتگوها، جستجو، مالی و هشدارها رندر می‌شود.

</div>

---

# Contributing rules (English original)

Categorization rules live under [`rules/`](../rules/) and are bundled into the APK at
build time - every app update ships the latest community rules. See
[adding-rules.md](adding-rules.md) for a step-by-step walkthrough and
[CONTRIBUTING.md](../CONTRIBUTING.md) for the JSON schema.

Two ways to contribute:

1. **Pull request** - add or edit a JSON file under `rules/<region>/<category>/` and
   open a PR (use the "Rule contribution" issue template if you prefer filing an issue).
2. **Email from the app** - in the app, go to *Settings → Rules → Share rules with
   developer*. This composes an email with your exported rules JSON attached; reviewed
   submissions are incorporated into the next release. There are no runtime rule
   downloads - the app stays fully offline.

Want a fully populated app for testing or screenshots without using real
messages? Replay the synthetic demo corpus into an emulator - see
[`scripts/demo/`](../scripts/demo/).

## Finding missing rules using your own messages

The most useful contribution is telling us which of *your* messages the app fails
to categorize. `scripts/audit_rule_coverage.py` replays the bundled rules and the
sender-ID directory against a real SMS corpus and reports exactly that. It runs on
your computer, needs no app build, and **masks all digits by default** so the
output is safe to share.

**1. Install the prerequisites**

- Python 3.8 or newer (`python3 --version`)
- `adb`, from the [Android SDK platform-tools](https://developer.android.com/tools/releases/platform-tools)
  (macOS: `brew install android-platform-tools`)
- This repository: `git clone https://github.com/faripoorasl/Payamyar.git && cd Payamyar`

**2. Enable USB debugging on the phone**

- *Settings → About phone → Software information* and tap **Build number** seven
  times to unlock Developer options
- *Settings → Developer options → USB debugging* → on
- Connect the phone by USB and accept the "Allow USB debugging?" prompt
- Confirm it is visible: `adb devices` should list your device as `device`
  (not `unauthorized`)

**3. Run the check**

```bash
python3 scripts/audit_rule_coverage.py --from-device
```

The script reads your SMS through `adb` into memory only - it writes no copy of
your messages anywhere. Expect it to take a minute or two on a large inbox.

**4. Read the report**

- **Coverage** - the share of messages that got a confident category.
- **Per-rule hit counts** - which rules are doing the work.
- **Unmatched messages** - grouped by sender and body shape, ranked by how often
  they occur. This is the list worth reporting: the senders at the top are the
  biggest gaps.
- **`generic-*` rule breakdown** - messages caught only by the catch-all rules,
  listed per sender. Generic rules are a last-resort safety net, so anything here
  ideally deserves a sender-specific rule.

Useful flags: `--top N` (how many unmatched groups to print), `--generic-top N`
(senders listed per generic rule), `--no-generic-breakdown`, and
`--min-coverage N` (exit non-zero below a threshold, so the audit can gate CI).

**5. Share the findings**

Open an issue using the **Rule contribution** template and paste the *unmatched
groups* and *generic breakdown* sections. Before posting, read what you are about
to share:

- Digits are masked as `X`, but **check the text anyway** - names, email
  addresses, URLs and order references are not masked.
- Never pass `--no-redact` on anything you post publicly.
- Do not attach a full corpus dump, and keep any corpus file outside this
  repository.
- Better still, send a pull request: rules are plain JSON under `rules/`, and the
  schema is documented in [CONTRIBUTING.md](../CONTRIBUTING.md).

Rules must contain only generic patterns and public brand/sender names - never
your account numbers, amounts or personal details.

If you would rather not use a computer at all, the app can do a simpler version of
this: *Settings → Rules → Share rules with developer* emails your exported rules
JSON, which tells us what you have had to add by hand.

**Auditing from a file instead of a phone**

If you already have a corpus exported as JSONL (one
`{"sender": ..., "body": ...}` object per line):

```bash
python3 scripts/audit_rule_coverage.py corpus.jsonl --min-coverage 80
```

## Sender ID database

The community-maintained sender ID directory lives at
`rules/sender_ids/india_sender_ids.json.gz`. It is compiled into the SQLite asset the
app ships (`app/src/main/assets/sender_ids.db`) with:

```bash
python3 scripts/build_sender_db.py \
  rules/sender_ids/india_sender_ids.json.gz \
  app/src/main/assets/sender_ids.db
```

After editing the JSON, rebuild the `.db` and include both files in your PR.

For small fixes to wrong upstream entries (e.g. a sender ID mapped to an
unrelated business), you do not need to regenerate the large `.db` asset:
add the corrected entry to
[`rules/sender_ids/corrections.json`](../rules/sender_ids/corrections.json)
and copy it to `app/src/main/assets/sender_id_corrections.json` (a unit test
keeps the two identical). Corrections are consulted before the bundled
directory, so they always win for the same normalized sender ID.

## Brand identity table

Sender avatars for well-known brands are drawn from a curated table at
[`rules/brands/brands.json`](../rules/brands/brands.json), bundled into the APK as
`app/src/main/assets/brands.json` (a unit test keeps the two copies identical -
edit the `rules/brands/` master and copy it over). For brands without bundled
logo artwork (see below) the app renders an **original** mark from these
facts - a circular tile in the brand's published primary color, a short
monogram, and a category badge - with text color chosen by WCAG luminance so
it stays legible.

Each entry looks like:

```json
{
  "key": "hdfc",
  "name": "HDFC Bank",
  "category": "BANK",
  "color": "#004C8F",
  "monogram": "H",
  "senders": ["HDFCBK", "HDFCB"],
  "aliases": ["HDFC", "HDFC BANK"]
}
```

- `key` - unique lowercase identifier (also the bundled-logo filename key).
- `category` - one of `BANK`, `CARD`, `WALLET`, `TELECOM`, `ECOMMERCE`,
  `DELIVERY`, `GOVERNMENT`, `UTILITY`, `INVESTMENT`, `HEALTH`, `TRAVEL`, `OTHER`.
- `color` - the brand's widely-published primary color as `#RRGGBB`.
- `monogram` - 1–3 characters drawn on the tile.
- `senders` - exact sender IDs after TRAI normalization (`VM-HDFCBK` → `HDFCBK`).
- `aliases` - whole-word names matched against resolved display names.

## Bundled sender logos

The APK ships real logo artwork for 27 of the curated brands under
`app/src/main/assets/logos/` (~180 KB total, PNG, max 256 px). The images
are assembled by [`scripts/build_logo_pack.py`](../scripts/build_logo_pack.py)
`--bundle` from the latest commits of two MIT-licensed projects
([auraveni/global-bank-logos](https://github.com/auraveni/global-bank-logos)
and [cashfree/payments-icons-library](https://github.com/cashfree/payments-icons-library));
the exact commits each build used are recorded in the manifest, so the
committed asset set stays traceable.
Per-file provenance lives in `app/src/main/assets/logos/MANIFEST.md`; the
upstream MIT licence texts are reproduced in [NOTICE](../NOTICE).

On the legal position: the upstream MIT licences cover those projects'
packaging of the files - the logos themselves remain trademarks of the
banks and merchants they identify, and are bundled solely to label message
senders in your own inbox. Logos are never fetched at runtime (the app
requests no network permission); brands without bundled artwork get the
generated brand tiles described above.

The avatar fallback chain, in order: contact photo → bundled logo →
generated brand tile → category glyph → letter avatar. All of it is gated
behind *Settings → Appearance → Show logos and contact photos*, and every
avatar renders as the same circular tile across the inbox, conversations,
search, Finance and Alerts.

# انتشار پیام‌یار در F-Droid / Publishing Payamyar on F-Droid

<div dir="rtl">

## انتشار در F-Droid (فارسی)

این سند توضیح می‌دهد برنامه چگونه در F-Droid منتشر می‌شود و نگهدارنده برای ارائهٔ اولیه و هر انتشار پس از آن باید چه کند.

### اجزای ماجرا چگونه کنار هم می‌نشینند

F-Droid به دو دستهٔ فراداده در دو جای متفاوت نیاز دارد:

1. **در همین مخزن** (انجام‌شده): درخت `fastlane/metadata/android/en-US/` — عنوان، توضیح کوتاه/بلند، آیکون، گرافیک ویژه، اسکرین‌شات‌ها و changelog برای هر versionCode. F-Droid این‌ها را از **آخرین تگ انتشار** می‌خواند؛ پس فقط زمانی اثر می‌کنند که تگی حاوی آن‌ها وجود داشته باشد.
2. **در مخزن [fdroiddata](https://gitlab.com/fdroid/fdroiddata)**: فایل دستورالعمل ساخت `metadata/ir.payamyar.app.yml` که به سرور ساخت F-Droid می‌گوید چطور سورس را بردارد و بسازد. حضور برنامه در F-Droid = پذیرش یک merge request با همین فایل.

> توجه: برای نسخهٔ فارسی پیام‌یار، هنوز درخواستی به F-Droid ثبت نشده است؛ دستورالعمل زیر برای انتشار آیندهٔ همین فورک تنظیم شده است.

### ساخت‌های بازتولیدپذیر: یک کلید امضا همه‌جا

ارائهٔ زیر از حالت *ساخت‌های بازتولیدپذیر* F-Droid استفاده می‌کند (`Binaries:` + `AllowedAPKSigningKeys`). سرور ساخت F-Droid خودش APK را از سورس می‌سازد، تأیید می‌کند بایت‌به‌بایت (منهای امضا) با APK پیوست‌شده در GitHub Release یکی است و سپس **APK امضاشدهٔ توسعه‌دهنده** را منتشر می‌کند. نتیجه:

- APK روی F-Droid همان امضای GitHub Release را دارد؛ کاربر می‌تواند از هر جا نصب کند و از جای دیگر به‌روزرسانی کند.
- اگر نسخه‌ای بازتولید نشود، F-Droid تا رفع مشکل همان نسخه را منتشر نمی‌کند (لاگ چرخهٔ ساخت تفاوت را نشان می‌دهد). ابزار تشخیص: https://f-droid.org/docs/Reproducible_Builds/

اثر انگشت SHA-256 گواهی امضا که در فراداده قفل می‌شود (خروجی `apksigner verify --print-certs` برای کلید پیام‌یار) باید پیش از ارائه جایگزین مقدار نمونهٔ زیر شود:

```
<SHA-256 of the Payamyar release certificate>
```

عوامل حفظ بازتولیدپذیری ساخت (این‌ها را برنگردانید):

- `vcsInfo { include = false }` روی buildType منتشر — وگرنه AGP فایل `META-INF/version-control-info.textproto` حاوی ریویژن گیت و مسیر checkout را داخل APK می‌گذارد. F-Droid پیش از ساخت `build.gradle.kts` را وصله می‌کند، پس آن وضعیت ثبت‌شده قابل‌اتکا نیست.
- هیچ VectorDrawable نباید گرادیان داشته باشد (`aapt:attr` + `<gradient>`). گرادیان‌ها به API 24 نیاز دارند؛ با `minSdk` برابر 23، AGP بی‌سروصدا چنین وکتوری را به شش PNG جایگزین در چند تراکم تبدیل می‌کند (`build/generated/res/pngs/`). خروجی آن‌ها با Java2D/ImageIO ساخته می‌شود که بایت‌به‌بایت به نسخهٔ JDK و میزبان وابسته است — دو ساخت لینوکسی (CI گیت‌هاب و سازندهٔ F-Droid) قبلاً بر سر همین اختلاف پیدا کرده بودند. به همین دلیل `app/src/main/res/drawable/ic_launcher_foreground.xml` از رنگ تخت استفاده می‌کند. بررسی با `find app/build/generated/res/pngs -name '*.png'` — نباید چیزی پیدا کند.
- `isCrunchPngs = false` — فشرده‌ساز PNG در aapt2 بین نسخه‌های build-tools و پلتفرم‌های مختلف بایت‌پایدار نیست.
- `dependenciesInfo { includeInApk = false }` — حذف بلوک رمزگذاری‌شده و غیرقطعی اطلاعات وابستگی گوگل.
- یک APK واحد universal (بدون split بر اساس ABI) — فقط یک خروجی برای تأیید.
- `-dontobfuscate` در `app/proguard-rules.pro` — خروجی پایدار R8.
- ساخت CI با JDK 17 (temurin).

### بازتولیدپذیری را خودتان هم بررسی کنید

پس از انتشار هر نسخه، مطمئن شوید ساخت محلی دقیقاً با APK منتشرشده یکی است — همین بررسی‌ای است که F-Droid اجرا می‌کند:

```bash
pip install apksigcopier
export PATH="$ANDROID_HOME/build-tools/<version>:$PATH"   # برای apksigner
git checkout v<version>
./gradlew clean assembleRelease                            # بدون امضا
curl -sLO https://github.com/faripoorasl/Payamyar/releases/download/v<version>/Payamyar.apk
apksigcopier compare Payamyar.apk --unsigned app/build/outputs/apk/release/Payamyar.apk
```

خروجی خالی و کد بازگشت صفر یعنی دو ساخت یکسان‌اند. برای دیدن اینکه کدام ورودی‌های zip متفاوت‌اند، CRC ورودی‌های دو APK را مقایسه کنید.

### دستورالعمل fdroiddata

این محتوای فایل `metadata/ir.payamyar.app.yml` در مخزن fdroiddata است (نسخهٔ اصلی همین‌جا نگه داشته می‌شود؛ هم‌گامی `CurrentVersion`/`CurrentVersionCode` را ربات checkupdates خودِ F-Droid انجام می‌دهد):

```yaml
Categories:
  - Phone & SMS
  - Finance Manager
License: Apache-2.0
AuthorName: faripoorasl
SourceCode: https://github.com/faripoorasl/Payamyar
IssueTracker: https://github.com/faripoorasl/Payamyar/issues
Changelog: https://github.com/faripoorasl/Payamyar/releases

RepoType: git
Repo: https://github.com/faripoorasl/Payamyar.git
Binaries: https://github.com/faripoorasl/Payamyar/releases/download/v%v/Payamyar.apk

Builds:
  - versionName: 1.1.1
    versionCode: 1
    commit: v1.1.1
    subdir: app
    gradle:
      - yes
    output: build/outputs/apk/release/Payamyar.apk
    scanignore:
      - rules/sender_ids/india_sender_ids.json.gz

AllowedAPKSigningKeys: <SHA-256 of the Payamyar release certificate>

AutoUpdateMode: Version
UpdateCheckMode: Tags ^v[0-9.]+$
CurrentVersion: 1.1.1
CurrentVersionCode: 1
```

نکاتی برای بازبین‌ها (تکرارشان در توضیح merge request می‌ارزد):

- تنها ورودی `scanignore` مربوط به `rules/sender_ids/india_sender_ids.json.gz` است؛ JSON فشرده‌ای که نسخهٔ مرجع دایرکتوری شناسهٔ فرستنده‌هاست؛ اسکریپت `scripts/build_sender_db.py` آن را به دارایی SQLite به نام `app/src/main/assets/sender_ids.db` تبدیل می‌کند. هر دو داخل مخزن و قابل‌ممیزی‌اند. توجه: فقط مسیرهایی که اسکنر واقعاً پرچم می‌زند قابل ذکرند؛ ورودی `scanignore` بلااستفاده خطای سخت است (`Unused scanignore path: ...`).
- برنامه هیچ مجوز INTERNET درخواست نمی‌کند؛ لوگوهای برند زیر `app/src/main/assets/logos/` آثار با لایسنس MIT با خط منشأ در `app/src/main/assets/logos/MANIFEST.md` و متن لایسنس در `NOTICE` هستند.
- `gradle-wrapper.jar` همان wrapper رسمی Gradle است (CI بررسی‌جمعی آن را انجام می‌دهد)؛ fdroidserverهای جدید خودشان تأییدش می‌کنند.

### فرایند انتشار (هر نسخه)

1. `versionCode` و `versionName` را در `app/build.gradle.kts` بالا ببرید.
2. فایل `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` را اضافه کنید (حداکثر ۵۰۰ نویسه).
3. کامیت، تگ `v<versionName>` و push تگ. CI امضا می‌کند و `Payamyar.apk` را به GitHub Release پیوست می‌کند.
4. کار دیگر هیچ است: ربات checkupdates تگ تازه را می‌بیند، بلوک ساخت اضافه می‌کند، دوباره می‌سازد، با APK گیت‌هاب تأیید و منتشر می‌کند.

تگ باید تغییرناپذیر بماند — هرگز نسخهٔ منتشرشده را حذف یا دوباره تگ نزنید؛ به‌جای آن یک نسخهٔ patch تازه منتشر کنید.

</div>

---

## Publishing Payamyar on F-Droid (English)

This documents how the app is published on F-Droid and what the maintainer
must do for the initial submission and for every release afterwards.

> Note: the Persian edition has no F-Droid submission yet; the recipe below
> is pre-adjusted for this fork (`faripoorasl/Payamyar`, application id
> `ir.payamyar.app`) and should be adapted further before a real submission.

## How the pieces fit together

F-Droid needs two sets of metadata, in two different places:

1. **In this repository** (already done): the `fastlane/metadata/android/en-US/`
   tree - title, short/full description, icon, feature graphic, screenshots
   and per-versionCode changelogs. F-Droid reads these from the **latest
   release tag**, so they only take effect once a tag containing them exists.
2. **In F-Droid's [fdroiddata](https://gitlab.com/fdroid/fdroiddata)
   repository**: a build-recipe file `metadata/ir.payamyar.app.yml` that tells
   the F-Droid build server how to check out and build the app. Getting the
   app on F-Droid = getting a merge request with this file accepted.

## Reproducible builds: one signing key everywhere

The submission uses F-Droid's *reproducible builds* mode
(`Binaries:` + `AllowedAPKSigningKeys`). The F-Droid build server rebuilds
the APK from source, verifies it is byte-identical (minus signature) to the
APK attached to the GitHub release, and then **publishes the
developer-signed APK**. Consequences:

- The APK on F-Droid carries the same signature as the GitHub release, so
  users can install from either place and update from the other.
- If a release ever fails to reproduce, F-Droid simply doesn't publish that
  version until fixed (the build-cycle log shows the diff). Tooling for
  diagnosing: https://f-droid.org/docs/Reproducible_Builds/

The signing certificate pinned in the metadata (SHA-256 of the Payamyar
release signing cert, printed by `apksigner verify --print-certs`) must be
filled in before submission - replace the placeholder in the recipe below.

Things that keep the build reproducible (do not undo these):

- `vcsInfo { include = false }` on the release build type - AGP otherwise
  embeds `META-INF/version-control-info.textproto` with the git revision and
  the checkout path. F-Droid patches `build.gradle.kts` before building, so
  that recorded state cannot be relied on to match.
- No VectorDrawable may use a gradient (`aapt:attr` + `<gradient>`). Gradients
  require API 24, so with `minSdk` 23 AGP silently rasterises such a vector
  into six density PNG fallbacks (`build/generated/res/pngs/`). Those are
  rendered through Java2D/ImageIO, whose byte output varies with the JDK build
  and host platform - two Linux builds (GitHub CI and F-Droid's builder)
  already disagreed on them. `app/src/main/res/drawable/ic_launcher_foreground.xml`
  therefore uses a flat fill. Check with
  `find app/build/generated/res/pngs -name '*.png'` - it must find nothing.
- `isCrunchPngs = false` - aapt2's PNG cruncher is not byte-stable across
  build-tools versions and host platforms.
- `dependenciesInfo { includeInApk = false }` - removes Google's
  non-deterministic, encrypted dependency-info block.
- A single universal APK (no ABI splits) - one artifact to verify.
- `-dontobfuscate` in `app/proguard-rules.pro` - stable R8 output.
- CI builds with JDK 17 (temurin).

### Checking reproducibility yourself

After a release is published, verify that a local build matches the
released APK exactly - this is the same check F-Droid runs:

```bash
pip install apksigcopier
export PATH="$ANDROID_HOME/build-tools/<version>:$PATH"   # for apksigner
git checkout v<version>
./gradlew clean assembleRelease                            # unsigned
curl -sLO https://github.com/faripoorasl/Payamyar/releases/download/v<version>/Payamyar.apk
apksigcopier compare Payamyar.apk --unsigned app/build/outputs/apk/release/Payamyar.apk
```

No output and exit code 0 means the builds are identical. To see *which*
entries differ when it fails, compare the zip entry CRCs of the two APKs.

## The fdroiddata recipe

This is the content for `metadata/ir.payamyar.app.yml` in the fdroiddata repo
(kept here as the master copy; `CurrentVersion`/`CurrentVersionCode` drift is
handled automatically by F-Droid's checkupdates bot):

```yaml
Categories:
  - Phone & SMS
  - Finance Manager
License: Apache-2.0
AuthorName: faripoorasl
SourceCode: https://github.com/faripoorasl/Payamyar
IssueTracker: https://github.com/faripoorasl/Payamyar/issues
Changelog: https://github.com/faripoorasl/Payamyar/releases

RepoType: git
Repo: https://github.com/faripoorasl/Payamyar.git
Binaries: https://github.com/faripoorasl/Payamyar/releases/download/v%v/Payamyar.apk

Builds:
  - versionName: 1.1.1
    versionCode: 1
    commit: v1.1.1
    subdir: app
    gradle:
      - yes
    output: build/outputs/apk/release/Payamyar.apk
    scanignore:
      - rules/sender_ids/india_sender_ids.json.gz

AllowedAPKSigningKeys: <SHA-256 of the Payamyar release certificate>

AutoUpdateMode: Version
UpdateCheckMode: Tags ^v[0-9.]+$
CurrentVersion: 1.1.1
CurrentVersionCode: 1
```

Notes for reviewers (worth repeating in the merge-request description):

- The single `scanignore` entry covers `rules/sender_ids/india_sender_ids.json.gz`,
  gzipped JSON that is the community master of the sender-ID directory;
  `scripts/build_sender_db.py` compiles it into the SQLite asset
  `app/src/main/assets/sender_ids.db`. Both are in-repo and auditable. Note
  that only paths the scanner actually flags may be listed: an unused
  `scanignore` entry is a hard error (`Unused scanignore path: ...`).
- The app requests no INTERNET permission; the bundled brand logos under
  `app/src/main/assets/logos/` are MIT-licensed artwork with provenance in
  `app/src/main/assets/logos/MANIFEST.md` and licence texts in `NOTICE`.
- `gradle-wrapper.jar` is the official Gradle wrapper (CI validates its
  checksum); recent fdroidserver verifies it automatically.

## Release process (every release)

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
   (max 500 characters).
3. Commit, tag `v<versionName>`, push the tag. CI signs and attaches
   `Payamyar.apk` to the GitHub release.
4. Nothing else: F-Droid's checkupdates bot sees the new tag, adds a build
   block, rebuilds, verifies against the GitHub APK and publishes.

The tag must stay immutable - never delete/re-tag a published version;
publish a new patch version instead.

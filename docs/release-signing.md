# امضای نسخهٔ منتشرشده / Release signing

<div dir="rtl">

## امضای نسخهٔ منتشرشده (فارسی)

CI با هر push نسخهٔ release را می‌سازد. اگر رمزهای امضا **پیکربندی نشده باشند** (مثلاً روی فورک‌ها)، ساخت همچنان موفق می‌شود و APK بدون امضا تولید می‌کند — انتشار امضاشده به‌محض افزودن رمزها فعال می‌شود.

ساخت یک‌بارهٔ keystore (این فایل و رمزهایش را خصوصی نگه دارید؛ هرگز کامیت نمی‌شود — پسوند `*.jks` در .gitignore است):

```bash
keytool -genkeypair -v -keystore payamyar-release.jks -alias payamyar \
  -keyalg RSA -keysize 4096 -validity 10000
```

سپس چهار secret مخزن را در مسیر *Settings → Secrets and variables → Actions* تنظیم کنید:

| Secret | مقدار |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | خروجی `base64 -i payamyar-release.jks` |
| `SIGNING_KEYSTORE_PASSWORD` | رمز keystore |
| `SIGNING_KEY_ALIAS` | نام alias (مثلاً `payamyar`) |
| `SIGNING_KEY_PASSWORD` | رمز کلید |

یا با GitHub CLI:

```bash
gh secret set SIGNING_KEYSTORE_BASE64 --body "$(base64 -i payamyar-release.jks)"
gh secret set SIGNING_KEYSTORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS --body "payamyar"
gh secret set SIGNING_KEY_PASSWORD
```

پوش کردن تگی با الگوی `v*` (مثلاً `v1.1.1`) یک GitHub Release با فایل امضاشدهٔ `Payamyar.apk` و یادداشت‌های انتشار خودکار می‌سازد. پیش از تگ‌زدن، برای versionCode تازه یک فایل changelog در مسیر `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` بسازید — F-Droid همان را به‌عنوان متن «تغییرات جدید» نشان می‌دهد (بخش [publishing-fdroid.md](publishing-fdroid.md)).

</div>

---

## Release signing (CI) — English

CI builds release APKs on every push. If signing secrets are **not** configured
(e.g. on forks), it still succeeds and produces unsigned APKs - signed
publishing activates automatically once the secrets exist.

One-time keystore generation (keep this file and its passwords private; it is
never committed - `*.jks` is gitignored):

```bash
keytool -genkeypair -v -keystore payamyar-release.jks -alias payamyar \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then configure four repository secrets under
*Settings → Secrets and variables → Actions*:

| Secret | Value |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | `base64 -i payamyar-release.jks` output |
| `SIGNING_KEYSTORE_PASSWORD` | the keystore password |
| `SIGNING_KEY_ALIAS` | the key alias (e.g. `payamyar`) |
| `SIGNING_KEY_PASSWORD` | the key password |

Or with the GitHub CLI:

```bash
gh secret set SIGNING_KEYSTORE_BASE64 --body "$(base64 -i payamyar-release.jks)"
gh secret set SIGNING_KEYSTORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS --body "payamyar"
gh secret set SIGNING_KEY_PASSWORD
```

Pushing a tag matching `v*` (e.g. `v1.1.1`) creates a GitHub Release with the
signed `Payamyar.apk` attached, with auto-generated release notes. Before
tagging, add a changelog file for the new versionCode at
`fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` - F-Droid
shows it as the "What's New" text (see
[publishing-fdroid.md](publishing-fdroid.md)).

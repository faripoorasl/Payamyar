# ساخت پیام‌یار / Building Payamyar

<div dir="rtl">

## ساخت از سورس (فارسی)

پیش‌نیازها: JDK نسخهٔ ۱۷ به بالا و Android SDK با compileSdk 35. افزونهٔ Android Gradle (نسخهٔ 9.x با پشتیبانی داخلی Kotlin) به build-tools نسخهٔ 36.0.0 هم نیاز دارد؛ اگر مجوزهای SDK manager پذیرفته شده باشد، Gradle آن را در نخستین ساخت به‌طور خودکار نصب می‌کند — همان روشی که سرور ساخت F-Droid هم استفاده می‌کند.

```bash
git clone https://github.com/faripoorasl/Payamyar.git
cd Payamyar
# اگر ANDROID_HOME تنظیم نیست، مسیر SDK خود را معرفی کنید:
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
./gradlew assembleDebug
```

اجرای بررسی‌ها، دقیقاً مثل CI:

```bash
./gradlew ktlintCheck lintDebug testDebugUnitTest
```

دستور `./gradlew assembleRelease` یک APK universal واحد زیر مسیر
`app/build/outputs/apk/release/` می‌سازد (پیام‌یار کد بومی — native — ندارد؛ تنها فایل‌های `.so` مربوط به DataStore و کمک‌کننده‌های مسیر گرافیکی AndroidX هستند، به همین دلیل تقسیم per-ABI فقط حدود ۴۵ کیلوبایت صرفه‌جویی ایجاد می‌کرد و یک خروجی بیشتر برای تأیید اضافه می‌کرد). اگر متغیرهای محیطی امضا تنظیم نشده باشند (بخش [release-signing.md](release-signing.md))، خروجی بدون امضا است. APKهای منتشرشده با R8 و کاهش منابع کوچک می‌شوند اما **بدون obfuscate** هستند (قاعدهٔ `-dontobfuscate` در `app/proguard-rules.pro`) تا APK منتشرشده قابل‌ممیزی و ساخت آن برای تأیید F-Droid بازتولیدپذیر بماند.

> کار بعدی: Gradle dependency verification / lockfiles هنوز پیکربندی نشده‌اند؛ CI بررسی‌جمعی wrapper را انجام می‌دهد اما هنوز هش وابستگی‌ها را قفل نمی‌کند.

</div>

---

## Building from source (English)

Requirements: JDK 17+ and the Android SDK (compileSdk 35). The Android Gradle
plugin (9.x, with its built-in Kotlin support) also needs SDK build-tools
36.0.0; Gradle installs it on first build if the SDK manager's licences are
accepted, which is also how the F-Droid build server gets it.

```bash
git clone https://github.com/faripoorasl/Payamyar.git
cd Payamyar
# point to your SDK if ANDROID_HOME is not set:
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
./gradlew assembleDebug
```

Run checks the same way CI does:

```bash
./gradlew ktlintCheck lintDebug testDebugUnitTest
```

`./gradlew assembleRelease` produces a single universal APK under
`app/build/outputs/apk/release/` (Payamyar has no native code of its own -
the only `.so` files come from AndroidX's DataStore and graphics-path
helpers - so per-ABI splits would save about 45 KB and cost an extra
artifact to verify). Without signing environment variables (see
[release-signing.md](release-signing.md)) it is unsigned. Release APKs are
shrunk with R8 and resource shrinking but **not obfuscated**
(`-dontobfuscate` in `app/proguard-rules.pro`), keeping the shipped APK
auditable and the build reproducible for F-Droid verification.

> Follow-up: Gradle dependency verification / lockfiles are not yet
> configured; CI validates the Gradle wrapper checksum but does not yet pin
> dependency hashes.

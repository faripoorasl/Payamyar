package app.clearsms.domain.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * The fa.7 content-based marketing-pitch detector, calibrated on a real
 * Iranian inbox corpus (bank loyalty lotteries, operator data bundles,
 * discount codes on toll bills, FATA anti-scam advisories). Every fixture
 * is a synthetic rewrite of a real shape - the detector's precision is
 * the point: a demotion that swallows a bill or a security warning is
 * worse than an ad left in Important.
 */
class PromoContentDetectorTest {
    private val detector = PromoContentDetector()

    // ------------------------------------------------------------------
    // PURE: an ad with no money movement or obligation.
    // ------------------------------------------------------------------

    @Test
    fun `operator data-bundle pitch is pure`() {
        val body =
            "همراه اول: بسته اینترنت 20 گیگابایت همه‌روزه فقط 120000 تومان! " +
                "تا پایان ماه فعالسازی با تخفیف ویژه. لینک: example.ir/gig20"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.PURE)
    }

    @Test
    fun `bank loyalty lottery pitch is pure`() {
        val body =
            "بانک نمونه | به شما 100 میلیون تومان عیدی میدهد! فقط چند روز تا " +
                "قرعه کشی سور اسفند فرصت دارید. نحوه شرکت: اپلیکیشن بانک نمونه"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.PURE)
    }

    @Test
    fun `shopping-center prize wheel is pure`() {
        val body = "هدیه مركز خرید به مناسبت روز پدر | از گردونه شانس | https://example.com/lw/"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.PURE)
    }

    // ------------------------------------------------------------------
    // MIXED: financial content + marketing block in one body.
    // ------------------------------------------------------------------

    @Test
    fun `bill plus internet-bundle ad is mixed`() {
        // The user's canonical case: a bill announcement that also sells.
        val body =
            "مشترک گرامی، بدهی قبض تلفن شما 480367 ریال است. مهلت پرداخت: 6 دی. " +
                "همین حالا بسته اینترنت 10 گیگابایت را فقط 99000 تومان خریداری کنید: example.ir/d10"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.MIXED)
    }

    @Test
    fun `real package purchase is mixed - the money moved`() {
        val body =
            "آنلاین شدی! 313,940 ریال بابت بسته اینترنت آلفا+ سی روزه 4 گیگابایت " +
                "از حساب شما پرید. موجودی: 249,175,097 ریال"
        assertThat(
            detector.verdict(body, hasTransaction = true),
        ).isEqualTo(PromoVerdict.MIXED)
    }

    @Test
    fun `toll debt with discount code is mixed`() {
        val body =
            "پلاک «ایران50-798د73» با 104000 ریال بدهی آزادراهی | تا 12 امشب از " +
                "کد تخفیف یکبارمصرف عوارض آزادراهی استفاده کنید."
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.MIXED)
    }

    @Test
    fun `usage warning with bundle upsell is mixed`() {
        val body =
            "85 درصد حجم سرویس اینترنت شما مصرف شده است. در صورت نداشتن بسته " +
                "ترافیکی، سرعت سرویس شما کاهش می‌یابد."
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.MIXED)
    }

    // ------------------------------------------------------------------
    // NONE: the negatives a keyword classifier would get wrong.
    // ------------------------------------------------------------------

    @Test
    fun `fata anti-scam advisory quoting lottery wording is none`() {
        val body =
            "شهروند گرامی؛ اعلام برنده شدن در قرعه کشی، شگرد کلاهبرداران برای " +
                "خالی کردن حساب شماست. قرائت کد ارسالی برای افراد دیگر برابر با هک حساب بانکی تان است."
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.NONE)
    }

    @Test
    fun `bank security alert with app link is none`() {
        val body =
            "بانک نمونه | اخذ/تغییر رمز کاربر | نام کاربر: 0083816356 | لینک ورود به اینترنت بانک: https://ibn.example.ir"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.NONE)
    }

    @Test
    fun `plain bill reminder is none`() {
        val body =
            "بدهی پیشین خط شما تا پایان دی ماه 289798 ریال است. مهلت پرداخت تا 6 دی."
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.NONE)
    }

    @Test
    fun `installment reminder with loyalty phrasing is none`() {
        val body =
            "امروز سررسید بازپرداخت قسط اعتبار شماست. با خوش‌حسابی، امتیاز اعتباری " +
                "بیشتری بگیر. مشاهده و پرداخت اقساط: https://tara.example.com"
        assertThat(detector.verdict(body)).isEqualTo(PromoVerdict.NONE)
    }

    @Test
    fun `parser findings force mixed even without corpus wording`() {
        // A full pitch (4 distinct strong markers) + a parser-detected
        // transaction: MIXED. A thin two-word body stays NONE by design -
        // the threshold keeps isolated words like "خرید" from demoting.
        assertThat(
            detector
                .verdict(
                    "فقط امروز تخفیف ویژه فروشگاه ما! همین حالا خرید کنید و هدیه بگیرید.",
                    hasTransaction = true,
                ),
        ).isEqualTo(PromoVerdict.MIXED)
        assertThat(
            detector.verdict("فقط امروز تخفیف ویژه فروشگاه!", hasTransaction = true),
        ).isEqualTo(PromoVerdict.NONE)
    }
}

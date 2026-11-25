package app.clearsms.domain.parser

/** The detector's decision about a message body. */
enum class PromoVerdict {
    /** Not a marketing pitch - leave the categorization alone. */
    NONE,

    /** An ad with no real money movement or payment obligation. */
    PURE,

    /** A marketing block AND real financial content in one message. */
    MIXED,
}

/**
 * Content-based marketing-pitch detector (fa fork, fa.7).
 *
 * The rules, the sender-ID directory and the bundled fa rules decide by
 * SENDER - an operator or an aggregator legitimately bills, warns and
 * advertises from one short code, so sender-driven categories file that
 * sender's ads under IMPORTANT. This detector decides by BODY: its verdict
 * feeds the categorizer's content-override invariant (MessageCategorizer),
 * so
 * - a PURE pitch (an ad with no real money movement or obligation) never
 *   sits in Important just because its sender also sends bills, and
 * - a MIXED body (a bill / transaction PLUS a marketing block, the
 *   "bill announcement that also sells an internet bundle" case) stays
 *   under its financial category AND carries [Category.PROMOTIONAL] as a
 *   secondary category, so the same message surfaces under the Ads pill.
 *
 * All patterns are calibrated against a real Iranian inbox corpus:
 * bank loyalty lotteries (قرعه‌کشی سور سامانیوم), data-bundle offers
 * (بسته اینترنت / گیگابایت), discount codes (کد تخفیف عوارض آزادراهی),
 * loyalty-point upsells, and the NEGATIVES that must never demote:
 * FATA anti-scam advisories that quote lottery wording, bank security
 * alerts with app-download links, installment-due reminders with
 * loyalty phrasing, government notices with observation links.
 */
class PromoContentDetector {
    /**
     * Classifies a FaText-normalized body (ASCII digits; the categorizer
     * normalizes once for every parser - see MessageCategorizer.categorize).
     *
     * @param hasTransaction the transaction parser found a completed
     *   debit/credit in the body.
     * @param hasBillObligation the reminder parser found a payment
     *   obligation (or the stage already tagged BILL).
     * @param hasFinancialEvidence the shared `financial_evidence` guard
     *   matched transactional artifacts (UTR/folio/instalment verbs/...).
     */
    fun verdict(
        body: String,
        hasTransaction: Boolean = false,
        hasBillObligation: Boolean = false,
        hasFinancialEvidence: Boolean = false,
    ): PromoVerdict {
        // Advisory, security and identity wording vetoes the pitch outright:
        // FATA scams warnings quote lottery phrasing, bank security alerts
        // carry app links, government notices carry observation links. A
        // demotion here would hide the ONE message the user must read.
        if (VETO.find(body) != null) return PromoVerdict.NONE

        val ultra = countMatches(ULTRA, body)
        val strong = countMatches(STRONG, body)
        val financial = hasTransaction || hasBillObligation || hasFinancialEvidence ||
            FINANCIAL.containsMatchIn(body)
        val pitch = (ultra >= 1 && strong >= 2) || ultra >= 2 || strong >= 4
        return when {
            pitch && financial -> PromoVerdict.MIXED
            pitch -> PromoVerdict.PURE
            else -> PromoVerdict.NONE
        }
    }

    /** Distinct marker groups matched by [regexes] in [body]. */
    private fun countMatches(
        regexes: List<Regex>,
        body: String,
    ): Int = regexes.count { it.containsMatchIn(body) }

    companion object {
        /** Official/ security/ advisory wording: never demote a body with these. */
        private val VETO =
            Regex(
                "هشدار|کلاهبردار|فیشینگ|مراقب|مطمئن شو|خودداری|سرقت|خالی کردن حساب|" +
                    "پلیس|فتا|مجوز|رمز|امنیتی|دسترسی غیرمجاز|نسخه الکترونیک|کد رهگیری|" +
                    "اکیدا|درگاه",
            )

        /**
         * Near-certain offer machinery. One hit plus support demotes; the
         * shapes come straight from the corpus: discount codes, sale events,
         * data bundles, loyalty lotteries and app-download CTAs.
         */
        private val ULTRA =
            listOf(
                Regex("کد تخفیف"),
                Regex("جشنواره"),
                Regex("فروش ویژه"),
                Regex("حراج"),
                Regex("گردونه"),
                Regex("قرعه.?کشی"),
                Regex("بسته.{0,6}(اینترنت|ترافیکی|دیتا|ترافیک)"),
                Regex("پکیج.{0,6}(اینترنت|دیتا|ترافیک)"),
                Regex("گیگ.{0,14}(رایگان|هدیه)"),
                Regex("دانلود.{0,14}(اپلیکیشن|برنامه)"),
                Regex("اشتراک.{0,8}(ویژه|رایگان)"),
                Regex("گیگابایت.{0,40}(فقط|تنها|رایگان|هدیه|خرید|دریافت)"),
                Regex("(فقط|تنها).{0,24}(تومان|ریال)"),
            )

        /**
         * Supporting marketing vocabulary. Distinct GROUPS matched count
         * toward the threshold, so one phrase only counts once even if its
         * words repeat.
         */
        private val STRONG =
            listOf(
                Regex("تخفیف"),
                Regex("رایگان"),
                Regex("هدیه"),
                Regex("جایزه"),
                Regex("برنده"),
                Regex("خرید"),
                Regex("تمدید"),
                Regex("امتیاز"),
                Regex("ویژه"),
                Regex("لینک"),
                Regex("کلیک"),
                Regex("مشاهده"),
                Regex("تماشا"),
                Regex("دانلود"),
                Regex("اپلیکیشن"),
                Regex("پکیج"),
                Regex("اشتراک"),
                Regex("شارژ"),
                Regex("دیتا"),
                Regex("ترافیک"),
                Regex("گیگابایت"),
                Regex("مگابایت"),
                Regex("تومان"),
                Regex("وام"),
                Regex("قرعه"),
                Regex("دعوت"),
                Regex("بسته"),
                Regex("ریال"),
                Regex("invite|reward|gift|coupon|cashback|discount|promo|offer|deal|subscribe|unlimited|download"),
            )

        /**
         * Real money movement / payment obligation phrasing the parsers may
         * not have caught: package ACTIVATIONS and usage warnings from the
         * operator, installment and bill wording from aggregators. A pitch
         * alongside any of these is MIXED, never PURE.
         */
        private val FINANCIAL =
            Regex(
                "بدهی|قبض|صورتحساب|مهلت پرداخت|سررسید|قسط|بازپرداخت|شناسه قبض|" +
                    "شناسه پرداخت|مبلغ قابل پرداخت|بستانکار|بدهکار|موجودی|واریز|برداشت|" +
                    "پرداخت شد|پرداخت بانکی|خرید شما|آنلاین شدی?|از حساب|فعال شد|مصرف شد|" +
                    "مصرف شده|کسر شد|اعتبار.{0,10}اضافه|هزینه",
            )
    }
}

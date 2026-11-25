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

    /**
     * Lenient second tier for FIRST-TIME senders (fa.8).
     *
     * The calibrated pitch threshold behind [verdict] (ultra >= 2, or
     * ultra + 2 supporting groups, or 4 supporting groups) needs a
     * substantial marketing block, which a registry sender's long-format
     * ad satisfies. A first-time number - no rule, no directory entry, no
     * contact - sends SHORT ads ("خرید شارژ با تخفیف ویژه", "20% تخفیف فقط
     * امروز") whose one or two distinct marketing groups never reach that
     * bar, so the message stayed UNKNOWN and landed in the personal inbox.
     * This tier asks only for one near-certain offer marker or two
     * distinct marketing groups, and keeps the same veto: advisory and
     * security wording never reads as an ad. The categorizer consults it
     * ONLY for results that fell through to UNKNOWN, so contact texts and
     * directory senders are untouched, and the post-invariants still
     * rescue a real OTP, transaction or bill that slipped past the parsers.
     */
    fun isFirstTimeSenderPitch(body: String): Boolean {
        if (VETO.find(body) != null) return false
        // A COMPLETED money movement or an activation confirmation reported
        // by a first-time number is service correspondence, not an ad - the
        // transaction parser reads only English, so this veto is what keeps
        // a Persian "پرداخت شد" confirmation out of the Ads pill. Offers
        // that merely QUOTE money (loan ads, bundle prices, "فعالسازی" as a
        // call to action) do not match these completed forms and stay
        // pitchable. Safety-first: an unknown sender's financial notice
        // rests in the inbox where the user sees it.
        if (MOVEMENT_COMPLETED.find(body) != null) return false
        val ultra = countMatches(ULTRA, body)
        val strong = countMatches(STRONG, body)
        return ultra >= 1 || strong >= 2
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
         * COMPLETED money movement / service-confirmation forms. In the
         * first-time-sender tier these veto the pitch: a body that reports
         * a deposit, a payment, a deduction or a package activation is a
         * service notice, however much marketing vocabulary surrounds it.
         */
        private val MOVEMENT_COMPLETED =
            Regex(
                "واریز شد|پرداخت شد|برداشت شد|کسر شد|فعال شد|خرید شما|موجودی",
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

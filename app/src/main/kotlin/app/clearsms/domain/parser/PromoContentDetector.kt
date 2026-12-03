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
 *
 * fa.10 (v1.1.2) recalibrates the whole pattern set against the
 * 15,553-message Persian corpus behind the content-classification
 * analysis: per-message verdicts must follow the BODY alone, never the
 * sender's reputation - a bank that advertises loses only the ad message,
 * while its transactions, bills and alerts stay IMPORTANT. See the
 * VETO / ULTRA / FINANCIAL / MOVEMENT_COMPLETED notes below for what the
 * corpus changed, message by message.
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
        // pitchable. fa.10 extends the same safety to the service anchors of
        // [FINANCIAL] - a maintenance window, a bundle-usage notice or a
        // tariff report from an unknown number rests in the inbox too ("an
        // unknown sender's financial notice rests in the inbox where the
        // user sees it") instead of reading as a short pitch because a
        // لغو۱۱ footer or a bundle noun happened to appear.
        if (MOVEMENT_COMPLETED.find(body) != null) return false
        if (FINANCIAL.containsMatchIn(body)) return false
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
        /**
         * Official/ security/ advisory wording: never demote a body with these.
         *
         * fa.10 calibration against the real 15,553-message Persian corpus:
         * - The blanket `رمز` veto is gone: the word hides inside ordinary
         *   marketing nouns - کا**رمز**د (fees), **ترمز** (brake pads),
         *   ر**مض**ان, **رمز**ارز (crypto) - and 51 corpus ads sat under
         *   Important because of it. The veto now names the SERVICE forms
         *   of the word (رمز پویا/عبور/دوم/خود/حساب/کارت/سامانه/پنل/...).
         *   Genuine anti-phishing advisories keep their veto through
         *   هشدار/کلاهبردار/فیشینگ/مراقب/پلیس/فتا, which the corpus shows
         *   they always carry, and `درگاه` likewise left the list: 33 ads
         *   name a payment gateway ("تخفیف درگاه اسنپ‌پی") while the genuine
         *   gateway-login alerts carry no pitch markers at all.
         */
        private val VETO =
            Regex(
                "هشدار|کلاهبردار|فیشینگ|مراقب|مطمئن شو|خودداری|سرقت|خالی کردن حساب|" +
                    "پلیس|فتا|مجوز|امنیتی|دسترسی غیرمجاز|نسخه الکترونیک|کد رهگیری|" +
                    "کد پیگیری|اکیدا|" +
                    "رمز\\s*(پویا|پویای|عبور|دوم|یکبار|یک\\s*بار|خود|حساب|کارت|سامانه|پنل|" +
                    "ارقام|جدید|فعالسازی|نگهداری|بازیابی|تلفنی|ثابت|امنیتی|دستی)|کد\\s*رمز",
            )

        /**
         * Near-certain offer machinery. One hit plus support demotes; the
         * shapes come straight from the corpus: discount codes, sale events,
         * data bundles, loyalty lotteries and app-download CTAs.
         *
         * fa.10 adds the machinery the 15,553-message corpus proved decisive
         * (374 ads that sat under Important with the sender-only pipeline):
         * the لغو۱۱ unsubscribe footer carried by 168 of them, BNPL credit
         * buys (خرید قسطی/قسطه, اعتبار خرید), instant-loan offers, insurance
         * sales, clinic/beauty services, real-estate and travel price quotes,
         * job/ income ads, SMS-panel welcome offers, referral CTAs, store
         * openings, courses/webinars, Black-Friday events, gold/investment
         * pitches, surveys, promo-code shapes (`کد: PAYNW` - a leading Latin
         * letter, so a pure-digit OTP code never matches), USSD bundle codes
         * and percent-off figures. Every addition was measured against the
         * corpus negatives (bills, FATA advisories, dunning notices) first.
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
                // fa.10, content-calibrated additions:
                Regex("لغو\\s*[:،]?\\s*1[01]"),
                Regex("کد\\s*[:\\s]*[A-Z][A-Z0-9]{3,}"),
                Regex("وام\\s*(فوری|بدون\\s*ضامن|تا\\s*\\d)|تسهیلات\\s*فوری|بدون\\s*نیاز\\s*به\\s*ضامن"),
                Regex("خرید\\s*قسطی|قسطی\\s*(بخر|کن|پرداخت)|اعتبار\\s*خرید|(خرید|پرداخت)\\s*\\d?\\s*قسطه|\\d\\s*قسطه"),
                Regex("بیمه.{0,25}(بخر|قسطی|فوری)|بیمه\\s*(شخص\\s*ثالث|بدنه|ثالثت|موبایل)"),
                Regex("کلینیک|بوتاکس|لیزر|فیلر|مزوتراپی"),
                Regex("(زمین|آپارتمان|بازار\\s*آهن|سند\\s*تک).{0,60}(فروش|قیمت|میلیارد)|(فروش|قیمت)\\s*متری"),
                Regex("(تور|پرواز|رزرو\\s*هتل).{0,50}(تومان|تومن|دلار|\\$)"),
                Regex("استخدام\\s*(فوری|در\\s|می\\s*کنیم)|درآمد\\s*کسب\\s*کنید|میلیون\\s*تومان\\s*درآمد"),
                Regex("پنل\\s*(ارسال\\s*)?پیامکی"),
                Regex("دعوت\\s*(کن|به\\s*(بلو|اپلیکیشن|برنامه|دوست))|لینک\\s*دعوت|دعوت.?نامه"),
                Regex("افتتاح\\s*(شعبه|فروشگاه|گالری|مرکز|مجتمع)"),
                Regex("\\b(MBA|DBA|PostDBA|IELTS)\\b|وبینار|کلاس\\s*های\\s*آنلاین|دوره\\s*های\\s*آموزشی"),
                Regex("جمعه\\s*سیاه|بلک\\s*فرایدی"),
                Regex("سود\\s*(مؤثر|موثر|روزشمار)|طلا\\s*(دیجیتال|آب.?شده)|فرصت\\s*ویژه\\s*سرمایه"),
                Regex("نظرسنجی|بسنجید"),
                Regex("\\*\\d{2,4}(\\*\\d+)*#"),
                Regex("تا\\s*\\d+\\s*(٪|%)|\\d+\\s*(٪|%)\\s*(تخفیف|تخفيف)"),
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
         * first-time-sender tier these veto the pitch: a body that reports a
         * deposit, a payment, a deduction or a package activation is a
         * service notice, however much marketing vocabulary surrounds it.
         *
         * fa.10 adds the corpus-tuned own-state markers: dynamic PINs, e-payment
         * slips, the user's order/ support reference, deposit interest and
         * instalment dues - each measured near-zero in the corpus ad set.
         */
        private val MOVEMENT_COMPLETED =
            Regex(
                "واریز شد|پرداخت شد|برداشت شد|کسر شد|فعال شد|خرید شما|موجودی|" +
                    "رمز پویا|فیش واریزی|سفارشتان|سفارش شما|سود سپرده|کد پیگیری|سررسید قسط|مهلت پرداخت|" +
                    "استفاده\\s*کرده\\s*اید|استفاده شده|انقضا",
            )

        /**
         * Real money movement / payment obligation phrasing the parsers may
         * not have caught: package ACTIVATIONS and usage warnings from the
         * operator, installment and bill wording from aggregators. A pitch
         * alongside any of these is MIXED, never PURE.
         *
         * fa.10 re-anchors the loose nouns to their SERVICE forms, measured
         * on the corpus (ads / important per token): bare `قسط` (150 ads vs
         * 227 bills) became `قسط(?!ی|ه)` so BNPL marketing "خرید قسطی",
         * "۴قسطه" stops reading as an instalment DUE while "قسط شما",
         * "قسط پرداخت نشده" still anchors; `کارمزد` (33 ads vs 5 notices)
         * narrowed to the SMS-fee form; `هزینه` (15 ads) and `مهلت` (10 ads)
         * to amount/service-anchored forms; `بازپرداخت` and `سررسید` to
         * dues-of-yours forms plus an amount anchor - "سررسید سرویس اعتباری
         * اسنپ‌پی ... بلک‌فرایدی تا ۹۰٪ تخفیف" is a pitch around a BALANCE
         * MENTION, and the corpus classifies it as an ad once no amount is
         * present. Bare `فعال شد` (20 ads: "اشتراک رایگان براتون فعال شد")
         * narrowed to bundle/service activations. Bare `موجودی` (17 ads:
         * "موجودیت رو به حدنصاب جشنواره برسه") narrowed to the
         * colon-amount / card-account forms the bank alerts use. The bare
         * safety anchors ads effectively never carry (واریز، برداشت، از
         * حساب، بدهی، قبض، صورتحساب، شناسه قبض/پرداخت، مبلغ قابل پرداخت،
         * عوارض، آزادراه، خلافی، رمز پویا، فیش واریزی، کد رهگیری، تحویل،
         * سفارش/فاکتور numbers, پلیس/فتا, CVV2, ریال amounts) stay as they
         * were - they are what keeps a REAL bill with an ad tail MIXED.
         * Usage/expiry/tariff and maintenance notices - "شما 80% از حجم
         * بسته ... را استفاده کرده اید", "تعرفه ترجیحی در ترافیک استفاده
         * شده", "مهلت استفاده از بسته ... به پایان رسید", نگه‌داری سرور -
         * anchor through استفاده/انقضا/تعرفه/به پایان رسید/نگه‌داری, since
         * four distinct STRONG words inside a genuine bundle notice would
         * otherwise read as a pitch. fa.11 narrows the bundle SERVICE forms
         * so an OFFER never reads as one: "بسته اینترنت 15 گیگابایت فقط
         * 99000 تومان. فعالسازی" matched `بسته.{0,60}فعال` through the
         * activation CTA and "تا پایان ماه فعالسازی" through the deadline,
         * filing two calibrated bundle offers MIXED. The rule now names the
         * service VERBS - فعال شد/فعالسازی شد, منقضی, (به) پایان رسید, اتمام
         * - which the corpus shows offers never carry. The لغو۱۱ footer
         * deliberately needs
         * the normal threshold: hosting providers sign their SERVICE
         * notices (maintenance, domain info, invoices) with the same
         * footer their ads use, so footer-alone would demote them.
         */
        private val FINANCIAL =
            Regex(
                "موجودی\\s*[:：]\\s*[\\d,،]+|مانده\\s*[:：]|موجودی کارت|موجودی حساب|" +
                    "بدهی|قبض|صورتحساب|" +
                    "مهلت (پرداخت|قسط|تسویه|بازپرداخت|سرسید)|سررسید\\s*(قسط|حساب|شما|پرداخت|بدهی)|سررسید.{0,30}[\\d,،]{4,}|" +
                    "قسط(?!ی|ه)|بازپرداخت (شما|قسط|مبلغ|شور)|موعد (پرداخت|بازپرداخت|قسط)|" +
                    "شناسه (قبض|پرداخت)|مبلغ قابل پرداخت|بستانکار|بدهکار|" +
                    "واریز|برداشت|پرداخت (شد|بانکی|موفق)|خرید شما|آنلاین شدی?|از حساب|به حساب شما|" +
                    "مصرف شد|کسر شد|اعتبار.{0,10}اضاف|بسته.{0,60}(فعالسازی\\s*شد|فعال\\s*(شد|گردید)|منقضی|پایان\\s*رسید|اتمام)|فعال شد.{0,30}(بسته|سرویس|حساب|اعتبار\\s*بانکی)|" +
                    "هزینه\\s*[\\d,،]|هزینه.{0,12}(بسته|سرویس|اشتراک|ارسال|پیامک)|کارمزد (ارسال|پیامک)|" +
                    "رمز پویا|فیش واریزی|سفارش\\s*\\d{4,}|سفارشتان|سفارش شما|فاکتور|" +
                    "تحویل (داده|شو)|عوارض|آزادراه|خلافی|پلاک «|قطع برق|اختلال|" +
                    "سود سپرده|CVV2|احراز هویت|کارت بانکی شما|شماره حساب شما|" +
                    "مبلغ\\s*[\\d,،.]{2,}\\s*ریال|" +
                    "استفاده\\s*کرده\\s*اید|استفاده شده|انقضا|انقضای|مهلت استفاده|به پایان رسید|" +
                    "تعرفه|غیر\\s*فعال|شبای|سهمیه|نگه.?داری|دیتاسنتر|" +
                    "حجم (اینترنت|بسته|ترافیکی).{0,20}(تمام|پایان|اتمام|کاهش)|سرعت (سرویس|اینترنت)|" +
                    "کارکرد (میاندوره|خط)",
            )
    }
}

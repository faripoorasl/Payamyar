package app.clearsms.data.rules

import app.clearsms.domain.categorizer.ContactLookup
import app.clearsms.domain.categorizer.MessageCategorizer
import app.clearsms.domain.categorizer.SenderIdLookup
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SubCategory
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File

/**
 * Guards for the fa.10 / v1.1.2 per-message content classification: the
 * decision that an incoming message is an ADVERTISING message must follow
 * the BODY of that single message, never the reputation of the sender.
 *
 * Every case here is a class of message from the real 15,553-message Persian
 * corpus behind the v1.1.2 analysis (names/numbers fictionalized):
 *
 * 1. A pure ad from an important sender (a bank, an operator, a service)
 *    lands in Ads - the sender's OTHER messages are untouched.
 * 2. A bill / transaction / bundle-confirmation that carries a marketing
 *    tail stays IMPORTANT and ALSO surfaces under Ads (mixed).
 * 3. Service notices the marketing machinery imitates - data-exhaustion
 *    warnings, usage notices, maintenance windows - never demote.
 * 4. OTP codes never become ads, even with an unsubscribe footer.
 * 5. Anti-scam advisories quoting lottery wording stay IMPORTANT.
 *
 * These run against the REAL bundled asset (default_rules.json v1.6, which
 * now carries the sender-agnostic iran-content-ad-* rules behind the
 * `iran_service_data` rule guard).
 */
class IranContentAdsFa10Test {
    private val json = Json { ignoreUnknownKeys = true }

    private fun bundledRules(): List<RuleDefinition> {
        val file =
            listOf(
                File("src/main/assets/default_rules.json"),
                File("app/src/main/assets/default_rules.json"),
            ).firstOrNull { it.exists() }
        checkNotNull(file) { "default_rules.json asset not found" }
        return json.decodeFromString(RuleDocument.serializer(), file.readText()).rules
    }

    private fun categorizer() =
        MessageCategorizer(
            ruleEngine = RuleEngine(),
            senderIdLookup = SenderIdLookup { null },
            contactLookup = ContactLookup { false },
        )

    private fun categorize(
        sender: String,
        body: String,
    ) = categorizer().categorize(
        sender = sender,
        body = body,
        userRules = emptyList(),
        builtinRules = bundledRules(),
    )

    // region 1. pure ads from important senders: the single message goes to Ads

    @Test
    fun `a bank's pure loan ad lands in ads, not important`() {
        val result =
            categorize(
                sender = "MELLI-PROMO",
                body = "همراه گرامی! وام فوری تا 500 میلیون تومان بدون ضامن بگیرید؛ " +
                    "فقط تا پایان هفته. لغو11",
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `a marketplace bnpl ad with promo code lands in ads`() {
        val result =
            categorize(
                sender = "+989850002026",
                body = "تا 50% تخفیف خرید قسطی از سوپرمارکت فوری؛ کد: PAYNW " +
                    "امکان پرداخت تا 5 ام ماه بعد با اعتبار خرید قسطی.",
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a lottery loyalty ad from an unknown shortcode lands in ads`() {
        val result =
            categorize(
                sender = "9830009017777780",
                body = "امروز با زیپاد درخواست کارت بده، تا 4 هفته فرزندت پول‌توجیبی " +
                    "نقدی هدیه بگیره! لغو:11",
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `gold investment pitch from a ride-hailing driver line lands in ads`() {
        val result =
            categorize(
                sender = "9810009500000095",
                body = "فرصت ویژه سرمایه‌گذاری برای کاربران راننده؛ طلای آب‌شده با " +
                    "پایین‌ترین کارمزد، خرید و فروش آنلاین.",
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
    }

    // endregion

    // region 2. service messages with a marketing tail: IMPORTANT + Ads secondary

    @Test
    fun `a real transaction with an ad tail stays important and also surfaces in ads`() {
        val result =
            categorize(
                sender = "MELLI",
                body = "شناسه تاييد برداشت از حساب شما:13847 مبلغ:250,000 ريال " +
                    "شارژ مستقیم کن، گیگ اینترنت هدیه بگیر! لغو11",
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
        assertThat(result.secondaryCategory).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a data-exhaustion warning that offers bundles stays important`() {
        val result =
            categorize(
                sender = "+987071",
                body = "حجم اینترنت شما تمام شد. در صورت نداشتن بسته ترافیکی، " +
                    "سرعت سرویس شما کاهش می‌یابد. برای خرید حجم بیشتر به اپلیکیشن ما سر بزنید.",
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.secondaryCategory).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a highway toll debt with a discount-code tail stays important`() {
        val result =
            categorize(
                sender = "9810009500000095",
                body = "پلاک «ایران12-ب345» با 104000 ریال بدهی آزادراهی؛ تا امشب از " +
                    "کد تخفیف 20 درصدی یکبارمصرف عوارض آزادراهی استفاده کنید.",
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
    }

    // endregion

    // region 3. service notices the ad machinery imitates: never ads

    @Test
    fun `a maintenance notice with the unsubscribe footer is not an ad`() {
        val result =
            categorize(
                sender = "+9820001100",
                body = "کاربر عزیز، به‌منظور عملیات نگه‌داری ضروری، سرور ابری شما در " +
                    "دیتاسنتر بامداد در تاریخ 26 دی بین ساعت 02 تا 04 در دسترس نخواهد بود. لغو11",
            )
        assertThat(result.category).isNotEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a charity payment-channel notice with the footer is not an ad`() {
        val result =
            categorize(
                sender = "+983000600038",
                body = "پرداخت صدقه از طریق درگاه های ذیل: تلفن ثابت 7355، کد دستوری " +
                    "*8877*، شماره کارت 6037991111111111. لغو11",
            )
        assertThat(result.category).isNotEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a bundle usage notice with marketing words is not an ad`() {
        // From a directory/rule-filed operator line (the real corpus case)
        // the notice is IMPORTANT; even from an unknown number the service
        // anchors keep it out of the first-time-sender ad tier.
        val result =
            categorize(
                sender = "MELLI",
                body = "شما 80% از حجم بسته 5 گیگ اینترنت 30 روزه را استفاده کرده اید؛ " +
                    "تاریخ انقضا: 1404/10/30. برای خرید بسته جدید اپلیکیشن را ببینید.",
            )
        assertThat(result.category).isNotEqualTo(Category.PROMOTIONAL)
    }

    // endregion

    // region 4. OTP never becomes an ad, footer or not

    @Test
    fun `a login code with an unsubscribe footer stays otp`() {
        val result =
            categorize(
                sender = "+983000600038",
                body = "کد ورود به پنل شما 2099 لغو11",
            )
        assertThat(result.category).isEqualTo(Category.OTP)
        assertThat(result.extracted["otp_code"]).isEqualTo("2099")
    }

    // endregion

    // region 5. anti-scam advisories quoting lottery wording

    @Test
    fun `a police advisory quoting lottery wording stays important`() {
        val result =
            categorize(
                sender = "POLICEFATA",
                body = "شهروند گرامی؛ تماس های تلفنی و اعلام برنده شدن در قرعه کشی، " +
                    "شگرد کلاهبرداران برای خالی کردن حساب شماست. کد ارسالی را به کسی ندهید.",
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
    }

    // endregion

    // region 6. sender-filed ads keep the real sender identity (Ads pill)

    @Test
    fun `the ads pill query still matches a mixed message by its secondary category`() {
        // Invariant 6 stores the mixed verdict as IMPORTANT + secondary
        // PROMOTIONAL; the Ads pill queries category OR secondaryCategory.
        val result =
            categorize(
                sender = "MELLI",
                body = "شناسه تاييد برداشت از حساب شما:13847 مبلغ:250,000 ريال " +
                    "شارژ مستقیم کن، گیگ اینترنت هدیه بگیر! لغو11",
            )
        assertThat(result.secondaryCategory).isEqualTo(Category.PROMOTIONAL)
    }

    // endregion
}

package app.clearsms.domain.categorizer

import app.clearsms.data.rules.RuleDefinition
import app.clearsms.data.rules.RuleDocument
import app.clearsms.data.rules.RuleEngine
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SubCategory
import app.clearsms.domain.parser.PromoContentDetector
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * The user-reported miss (fa.8): an ADVERTISEMENT sent by a number that has
 * never written before - no bundled rule, no directory entry, no contact -
 * stayed UNKNOWN and landed in the personal inbox. The fa.7 invariant-6
 * pitch threshold (ultra >= 2, or ultra + 2 support, or strong >= 4) is
 * calibrated for a registry sender's long-format ad; a short first-time
 * pitch carries one or two marketing groups and never reached it.
 *
 * The fix files such a body under PROMOTIONAL via the lenient
 * first-time-sender tier. These cases pin the whole chain: a real
 * transaction, a bill, an OTP and a contact's message must not be swept
 * along, and advisory wording keeps its veto. Every value is synthetic;
 * only the message structure is real.
 */
class FirstTimeSenderPromoTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val anchor = LocalDate.of(2026, 11, 25)

    /** The user's first-time number: an ordinary mobile, known to nobody. */
    private val newNumber = "09351234567"
    private val contactNumber = "09121234567"

    private val rules: List<RuleDefinition> by lazy {
        val file =
            listOf(
                File("src/main/assets/default_rules.json"),
                File("app/src/main/assets/default_rules.json"),
            ).firstOrNull { it.exists() }
        checkNotNull(file) { "default_rules.json not found" }
        json.decodeFromString(RuleDocument.serializer(), file.readText()).rules
    }

    private fun categorizer(isContact: (String) -> Boolean = { it == contactNumber }) =
        MessageCategorizer(
            ruleEngine = RuleEngine(),
            senderIdLookup = SenderIdLookup { null },
            contactLookup = isContact,
        )

    private fun categorize(
        sender: String,
        body: String,
        isContact: (String) -> Boolean = { it == contactNumber },
    ) = categorizer(isContact).categorize(sender, body, emptyList(), rules, anchor)

    // region first-time-number advertisements are filed promotional

    @Test
    fun `a two-signal short pitch from a first-time number files under promotional`() {
        val result = categorize(newNumber, "خرید شارژ با 20% تخفیف ویژه فقط امروز")

        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `a single near-certain offer marker suffices from a first-time number`() {
        val result = categorize(newNumber, "جشنواره فروش با کد تخفیف 30 درصدی. تا 24 ساعت")

        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `a first-time bundle upsell from an unlisted aggregator files under promotional`() {
        val result = categorize("1000200", "بسته اینترنت 15 گیگابایت فقط 99000 تومان. فعالسازی")

        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
    }

    // endregion

    // region nothing the tier is not for changes category

    @Test
    fun `plain personal text from a first-time number files under the default tier`() {
        // fa.11: nothing the tier is for means nothing matched anywhere, so
        // the message reaches the default tier - IMPORTANT now, not UNKNOWN.
        val result = categorize(newNumber, "سلام، وقت بخیر. فردا در محل هستم؟")

        assertThat(result.category).isEqualTo(Category.IMPORTANT)
    }

    @Test
    fun `a contact's pitch stays personal`() {
        val result = categorize(contactNumber, "خرید شارژ با 20% تخفیف ویژه فقط امروز")

        assertThat(result.category).isEqualTo(Category.PERSONAL)
    }

    @Test
    fun `advisory wording keeps its veto even with marketing groups`() {
        val result =
            categorize(
                newNumber,
                "هشدار فوری: مراقب پیام‌های ناشناس باشید. هیچ خرید یا تخفیفی از این شماره معتبر نیست.",
            )

        assertThat(result.category).isNotEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `a completed payment from a first-time number is never filed as an ad`() {
        // The transaction parser reads only English, so a Persian payment
        // confirmation cannot reach the TRANSACTION invariant - the
        // first-time-sender tier must still leave it alone, and the default
        // tier (fa.11) files it IMPORTANT, in the working inbox where the
        // user sees it.
        val result =
            categorize(newNumber, "خرید شما به مبلغ 250000 تومان با موفقیت پرداخت شد")

        assertThat(result.category).isNotEqualTo(Category.PROMOTIONAL)
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
    }

    @Test
    fun `a verification code from a first-time number still wins over any pitch`() {
        val result = categorize(newNumber, "کد تایید شما 4821 است. تخفیف ویژه در انتظار شماست")

        assertThat(result.category).isEqualTo(Category.OTP)
    }

    // endregion

    @Test
    fun `the lenient tier agrees with the veto on an empty body`() {
        assertThat(PromoContentDetector().isFirstTimeSenderPitch("")).isFalse()
    }
}

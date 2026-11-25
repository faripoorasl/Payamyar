package app.clearsms.domain.categorizer

import app.clearsms.data.rules.RuleAction
import app.clearsms.data.rules.RuleDefinition
import app.clearsms.data.rules.RuleDocument
import app.clearsms.data.rules.RuleEngine
import app.clearsms.data.rules.RuleMatch
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SubCategory
import app.clearsms.domain.model.SenderInfo
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * The user's fa.9 decision, pinned: EVERY message a contact sends is
 * PERSONAL, regardless of content. The contact lookup moved to the FRONT of
 * the priority chain (before user rules, bundled rules, the directory, the
 * content parsers and the scam heuristics), so a contact's verification
 * code, transaction alert or forwarded pitch can never be re-classified -
 * and the personal popup (the fa.9 heads-up channel) follows from the
 * category. Non-contact behavior is untouched and re-pinned alongside.
 * Every value is synthetic; only the message structure is real.
 */
class ContactPriorityTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val anchor = LocalDate.of(2026, 11, 25)

    private val contact = "09121234567"
    private val stranger = "09359876543"

    private val rules: List<RuleDefinition> by lazy {
        val file =
            listOf(
                File("src/main/assets/default_rules.json"),
                File("app/src/main/assets/default_rules.json"),
            ).firstOrNull { it.exists() }
        checkNotNull(file) { "default_rules.json not found" }
        json.decodeFromString(RuleDocument.serializer(), file.readText()).rules
    }

    /** A directory that knows one sender - to prove contacts outrank it. */
    private val directory = SenderIdLookup { sender ->
        if (sender == "981000") SenderInfo(sender, Category.PROMOTIONAL, null) else null
    }

    private fun categorize(
        sender: String,
        body: String,
        contact: String = this.contact,
    ) = MessageCategorizer(
        ruleEngine = RuleEngine(),
        senderIdLookup = directory,
        contactLookup = { it == contact },
    ).categorize(sender, body, emptyList(), rules, anchor)

    // region a contact's message is personal no matter the content

    @Test
    fun `a contact forwarding an advertisement is personal`() {
        val result = categorize(contact, "خرید شارژ با 20% تخفیف ویژه فقط امروز")

        assertThat(result.category).isEqualTo(Category.PERSONAL)
    }

    @Test
    fun `a contact sending a verification code is personal`() {
        val result = categorize(contact, "کد تایید شما 4821 است")

        assertThat(result.category).isEqualTo(Category.PERSONAL)
    }

    @Test
    fun `a contact sending a payment confirmation is personal`() {
        val result = categorize(contact, "خرید شما به مبلغ 250000 تومان با موفقیت پرداخت شد")

        assertThat(result.category).isEqualTo(Category.PERSONAL)
    }

    @Test
    fun `a contact sending scam bait is personal`() {
        val result = categorize(contact, "برنده قرعه کشی شدید، برای دریافت جایزه کلیک کنید")

        assertThat(result.category).isEqualTo(Category.PERSONAL)
        assertThat(result.subCategory).isNull()
    }

    @Test
    fun `a user rule cannot reclassify a contact`() {
        // The user rule below targets the CONTACT's sender with a promo
        // action - the contact decision still wins, because the contact
        // lookup now runs before the rules.
        val promoRule =
            RuleDefinition(
                id = "contact-promo-pin",
                name = "contact-promo-pin",
                priority = 500,
                match = RuleMatch(senderPattern = contact, bodyPattern = "(?i)."),
                action = RuleAction(category = "promotional"),
            )
        val result =
            MessageCategorizer(
                ruleEngine = RuleEngine(),
                senderIdLookup = directory,
                contactLookup = { it == contact },
            ).categorize(contact, "سلام، حالت چطوره؟", listOf(promoRule), rules, anchor)

        assertThat(result.category).isEqualTo(Category.PERSONAL)
    }

    // endregion

    // region non-contact behavior is untouched

    @Test
    fun `a stranger sending a pitch is still promotional`() {
        val result = categorize(stranger, "خرید شارژ با 20% تخفیف ویژه فقط امروز")

        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `a stranger's verification code is still otp`() {
        val result = categorize(stranger, "کد تایید شما 4821 است")

        assertThat(result.category).isEqualTo(Category.OTP)
    }

    @Test
    fun `a directory sender still follows the directory`() {
        val result = categorize("981000", "سلام")

        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
    }

    // endregion
}

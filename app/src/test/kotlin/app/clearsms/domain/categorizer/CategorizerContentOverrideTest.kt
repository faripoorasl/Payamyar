package app.clearsms.domain.categorizer

import app.clearsms.data.rules.RuleAction
import app.clearsms.data.rules.RuleDefinition
import app.clearsms.data.rules.RuleEngine
import app.clearsms.data.rules.RuleMatch
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SenderInfo
import app.clearsms.domain.model.SubCategory
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * fa.7 invariant 6 - content wins over sender-based marketing. The fa
 * rules and the directory file a sender (operator, bank, aggregator) by
 * WHO sends, so its ads land under IMPORTANT; the body must decide. A
 * PURE pitch demotes to PROMOTIONAL, a MIXED body (bill/transaction plus
 * an ad block) keeps its financial category and gains
 * [CategorizationResult.secondaryCategory] = PROMOTIONAL, and the corpus
 * negatives (FATA advisories, security alerts, plain bills) stay put.
 * All fixtures are synthetic Persian rewrites of real shapes.
 */
class CategorizerContentOverrideTest {
    private fun categorizer(senderIdLookup: SenderIdLookup = SenderIdLookup { null }) =
        MessageCategorizer(
            ruleEngine = RuleEngine(),
            senderIdLookup = senderIdLookup,
            contactLookup = { false },
        )

    private fun importantRule(subCategory: String? = null) =
        RuleDefinition(
            id = "important-rule",
            name = "important-rule",
            priority = 500,
            match = RuleMatch(bodyPattern = "(?i)."),
            action = RuleAction(category = "important", subCategory = subCategory),
        )

    private fun spamRule() =
        RuleDefinition(
            id = "spam-rule",
            name = "spam-rule",
            priority = 500,
            match = RuleMatch(bodyPattern = "(?i)."),
            action = RuleAction(category = "spam"),
        )

    private val pureAd =
        "همراه اول: بسته اینترنت 20 گیگابایت همه‌روزه فقط 120000 تومان! " +
            "تا پایان ماه فعالسازی با تخفیف ویژه. لینک: example.ir/gig20"

    private val billPlusAd =
        "مشترک گرامی، بدهی قبض تلفن شما 480367 ریال است. مهلت پرداخت: 6 دی. " +
            "همین حالا بسته اینترنت 10 گیگابایت را فقط 99000 تومان خریداری کنید: example.ir/d10"

    @Test
    fun `rule-filed important pure ad demotes to promotional`() {
        val result =
            categorizer().categorize(
                sender = "IRMC0012",
                body = pureAd,
                userRules = emptyList(),
                builtinRules = listOf(importantRule(subCategory = "transaction")),
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
        assertThat(result.secondaryCategory).isNull()
        // No phantom transaction may derive from the demoted ad's rule extracts.
        assertThat(result.typed.keys).containsNoneIn(listOf("amount", "type", "merchant", "reference"))
    }

    @Test
    fun `directory-filed important pure ad demotes to promotional`() {
        val directory = SenderIdLookup { SenderInfo("شرکت نمونه", Category.IMPORTANT, null) }
        val result =
            categorizer(directory).categorize(
                sender = "SAMPLC0",
                body = pureAd,
                userRules = emptyList(),
                builtinRules = emptyList(),
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `unknown sender pure ad becomes promotional`() {
        val result =
            categorizer().categorize(
                sender = "9999000011",
                body = pureAd,
                userRules = emptyList(),
                builtinRules = emptyList(),
            )
        assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        assertThat(result.subCategory).isEqualTo(SubCategory.OFFER)
    }

    @Test
    fun `mixed bill plus ad keeps important and gains ads pill`() {
        val result =
            categorizer().categorize(
                sender = "9810009500000095",
                body = billPlusAd,
                userRules = emptyList(),
                builtinRules = listOf(importantRule(subCategory = "bill")),
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.BILL)
        assertThat(result.secondaryCategory).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `mixed body from unknown sender surfaces as important bill with ads pill`() {
        val result =
            categorizer().categorize(
                sender = "9999000011",
                body = billPlusAd,
                userRules = emptyList(),
                builtinRules = emptyList(),
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.secondaryCategory).isEqualTo(Category.PROMOTIONAL)
    }

    @Test
    fun `user spam pin outranks the content override`() {
        val result =
            categorizer().categorize(
                sender = "SPAMMY",
                body = pureAd,
                userRules = listOf(spamRule()),
                builtinRules = emptyList(),
            )
        assertThat(result.category).isEqualTo(Category.SPAM)
    }

    @Test
    fun `fata advisory quoting lottery wording stays government`() {
        val result =
            categorizer().categorize(
                sender = "POLICEFATA",
                body =
                    "شهروند گرامی؛ اعلام برنده شدن در قرعه کشی، شگرد کلاهبرداران برای " +
                        "خالی کردن حساب شماست. اکیدا از قرائت کد ارسالی خودداری کنید.",
                userRules = emptyList(),
                builtinRules = listOf(importantRule(subCategory = "government")),
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.GOVERNMENT)
        assertThat(result.secondaryCategory).isNull()
    }

    @Test
    fun `plain bill reminder through promotional rule still promotes as bill`() {
        // Existing invariant 4 unchanged - and the pure-ad demotion must not
        // swallow a body the reminder parser reads as an obligation.
        val result =
            categorizer().categorize(
                sender = "SORATHESAB",
                body =
                    "بدهی پیشین خط شما تا پایان دی ماه 289798 ریال است. " +
                        "مهلت پرداخت تا 6 دی. شناسه قبض: 4344565693552",
                userRules = emptyList(),
                builtinRules = listOf(importantRule(subCategory = "bill")),
            )
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.BILL)
    }
}

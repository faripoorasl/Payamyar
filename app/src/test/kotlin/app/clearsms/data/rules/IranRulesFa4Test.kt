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
 * Guards for the fa.4 Iran rules (the second pass over the real 14,790-message
 * Persian inbox). Two findings from that pass are pinned here, because both
 * failure modes are invisible in code review and only show up on a real phone:
 *
 * 1. Sender patterns were case-sensitive: `AZKI` never matched a sender that
 *    arrives as `azki`, `MYDIGIKALA` never matched `MyDigiKala`, `POLICEFATA`
 *    never matched `PoliceFata`, and so on. Bundled rules are consulted before
 *    the sender directory, so a case bug silently demotes hundreds of messages
 *    to UNKNOWN.
 * 2. Blu (بلو) writes some amounts glued to the currency word - `250,000ریال`
 *    with no space - and the transaction patterns required exactly one space,
 *    so the most common deposit/withdrawal notices on a real Blu account
 *    missed their own rules.
 *
 * The OTP guard on the body-based government rules is also pinned: a tax
 * payment made from Blu carries `سازمان امور مالیاتی` in its dynamic-password
 * message, and the tax-portal rule must step aside so the code stays OTP.
 */
class IranRulesFa4Test {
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

    // ---- Finding 1: sender patterns must be case-insensitive ----

    @Test
    fun `lowercase brand senders reach their promotional rules`() {
        val cases =
            listOf(
                "azki" to "azki-promo-01",
                "MyDigiKala" to "digikala-promo-01",
                "TechnoLife" to "technolife-promo-01",
                "Doctoreto" to "doctoreto-promo-01",
            )
        for ((sender, expected) in cases) {
            val result = categorize(sender, "🎁 پیشنهاد ویژه برای شما، تا ۷۰٪ تخفیف!")
            assertThat(result.matchedRuleId).isEqualTo(expected)
            assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        }
    }

    @Test
    fun `mixed-case Irancell senders reach the irancell rules`() {
        for (sender in listOf("Irancell", "IrancellPro", "BaIrancell", "IrancellYar", "IrancelleTo", "IrancellJoy")) {
            val result = categorize(sender, "فرصت طلایی ایرانسل! 1 گیگ اینترنت 90 روزه فقط هزار تومان!")
            assertThat(result.matchedRuleId).isEqualTo("irancell-promo-01")
            assertThat(result.category).isEqualTo(Category.PROMOTIONAL)
        }
    }

    @Test
    fun `mixed-case PoliceFata sender keeps its government notice`() {
        val result =
            categorize(
                "PoliceFata",
                "شما برنده شده اید! شهروند گرامی؛ تماس های تلفنی و اعلام برنده شدن در قرعه کشی، شگرد کلاهبرداران برای خالی کردن حساب شماست.",
            )
        assertThat(result.matchedRuleId).isEqualTo("policefata-notice-01")
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.GOVERNMENT)
    }

    // ---- Finding 2: glued amount-currency in Blu templates ----

    @Test
    fun `blu deposit without a space before rial is a transaction`() {
        val result =
            categorize(
                "+989999987641",
                "بلو\nواریز پول فریبرز عزیز، 5,000,000ریال به حساب شما نشست. موجودی: 10,000,000 ریال 12:30 1404.08.27",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-credit-balance-01")
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
        assertThat(result.extracted["amount"]).isEqualTo("5,000,000")
        assertThat(result.extracted["balance"]).isEqualTo("10,000,000")
    }

    @Test
    fun `blu withdrawal without a space before rial is a transaction`() {
        val result =
            categorize(
                "+989999987641",
                "بلو\nبرداشت پول فریبرز عزیز، 250,000ریال از حساب شما پرید. موجودی: 2,000,000 ریال 12:30 1404.08.27",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-debit-balance-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
    }

    @Test
    fun `blu box credit without شما is a transaction`() {
        val result =
            categorize(
                "+989999987641",
                "بلو آن باکس فریبرز عزیز، مبلغ 300,000 ریال از باکس پس انداز به حساب نشست. موجودی حساب: 1,000,000 ریال موجودی باکس پس انداز شما: 5 ریال 12:30 1404.08.27",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-box-credit-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
    }

    // ---- New Blu templates mined from the corpus ----

    @Test
    fun `blu to blu p2p transfer with sheba block is a transaction`() {
        val result =
            categorize(
                "+989122768857",
                "\u200fبلو\nانتقال بلو به بلو حبیب اله تیموریان\nسپرده: IR - ۶۹ ۰۵۶۰ ۶۱۱۸ ۲۸۰۰ ۵۲۹۸ ۲۳۱۲ ۰۱\nمبلغ: ۵۰٬۰۰۰٬۰۰۰ ریال\nتاریخ: ۱۴:۳۵ شنبه، ۱ دی ۱۴۰۳\nواریز به: IR - ۹۳ ۰۵۶۰ ۶۱۱۸ ۲۸۰۰ ۵۱",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-p2p-transfer-01")
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
        assertThat(result.extracted["amount"]).isEqualTo("50,000,000")
    }

    @Test
    fun `blu monthly interest is a credit transaction`() {
        val result =
            categorize(
                "+989999987641",
                "بلو\nسود شما\nفریبرز عزیز، 3,909 ریال بابت سود ماهانه به حساب نشست.\nموجودی: 10,381,375 ریال\n۷:۴۱\n۱۴۰۳.۱۰.۲۱",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-interest-credit-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
        assertThat(result.extracted["amount"]).isEqualTo("3,909")
    }

    @Test
    fun `blu cashback is a credit transaction`() {
        val result =
            categorize(
                "+989999987641",
                "بلو\nبرگشت پول\nفریبرز عزیز ،97,900 ریال معادل 1.2 درصد از خرید امیران (آزادگان) به حساب شما برگشت.\nموجودی: 249,272,997 ریال\n۱۴۰۳.۰۹.۲۵",
            )
        assertThat(result.matchedRuleId).isEqualTo("bloo-cashback-credit-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.TRANSACTION)
    }

    @Test
    fun `blu pol payment and receive are transactions`() {
        // Real Blu bodies carry the template header on its own lines:
        // بلو\nانتقال پل\nفریبرز عزیز، ...
        val debit =
            categorize(
                "+989999987641",
                "بلو\nانتقال پل\nفریبرز عزیز، 20,000,000 ریال از حساب شما پرید.\nموجودی: 500,000 ریال\n12:30\n1404.08.27",
            )
        assertThat(debit.matchedRuleId).isEqualTo("bloo-pol-debit-balance-01")
        assertThat(debit.subCategory).isEqualTo(SubCategory.TRANSACTION)
        val credit =
            categorize(
                "+989999987641",
                "بلو\nدریافت پل\nفریبرز عزیز، 1,000,000 ریال به حساب شما نشست.\nموجودی: 1,500,000 ریال\n12:30\n1404.08.27",
            )
        assertThat(credit.matchedRuleId).isEqualTo("bloo-pol-receive-credit-01")
        assertThat(credit.subCategory).isEqualTo(SubCategory.TRANSACTION)
    }

    @Test
    fun `blu pin change and card lifecycle are bank alerts`() {
        val pin = categorize("+989999987641", "بلو\nدوست عزیز، رمز شما با موفقیت تغییر یافت. 21:26 1403.09.22 https://blubank.com")
        assertThat(pin.matchedRuleId).isEqualTo("bloo-pin-changed-01")
        assertThat(pin.subCategory).isEqualTo(SubCategory.BANK_ALERT)
        val card = categorize("+989999987641", "بلو\nخبر خوش\nفریبرز عزیز، بلوکارت شما با موفقیت فعال شد. 21:26 1403.09.22")
        assertThat(card.matchedRuleId).isEqualTo("bloo-card-lifecycle-01")
        assertThat(card.subCategory).isEqualTo(SubCategory.BANK_ALERT)
    }

    // ---- Government notices on numeric routes ----

    @Test
    fun `mudi tax portal notices are government`() {
        val result =
            categorize(
                "+989367684913",
                "مودی گرامی به شماره/شناسه ملی/فراگیر 1234567890 با سلام و احترام برگ قطعی مالیات بر درامد مشاغل اشخاص حقیقی دارای مشارکت با شماره 1234567890123 در تاریخ 1404/08/27 ابلاغ گردید. سازمان امور مالیاتی کشور",
            )
        assertThat(result.matchedRuleId).isEqualTo("mudi-notice-01")
        assertThat(result.category).isEqualTo(Category.IMPORTANT)
        assertThat(result.subCategory).isEqualTo(SubCategory.GOVERNMENT)
    }

    @Test
    fun `tamin social security notices are government`() {
        val result =
            categorize(
                "+989200001420",
                "*سازمان تامین اجتماعی* بیمه شده محترم، لطفا جهت پرداخت حق بیمه خود به سامانه غیر حضوری سازمان به نشانی Es.tamin.ir مراجعه نمایید.",
            )
        assertThat(result.matchedRuleId).isEqualTo("tamin-notice-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.GOVERNMENT)
    }

    @Test
    fun `police and judiciary public notices on numeric senders are government`() {
        val rahvar =
            categorize(
                "+989868000205",
                "موتور سوار عزیز رعایت قوانین و مقررات رانندگی موجب برقراری ایمنی و سلامت شما و سبب ایجاد آرامش برای دیگران می شود. #کلاه_ایمنی_کلاه_زندگی پلیس راهنمایی و رانندگی تهران بزرگ",
            )
        assertThat(rahvar.matchedRuleId).isEqualTo("justice-prevention-notice-01")
        assertThat(rahvar.subCategory).isEqualTo(SubCategory.GOVERNMENT)
        val blood =
            categorize(
                "+989810001248",
                "اهداكننده گرامي؛به گروه خون شما نياز مبرم داريم/انتقال خون تهران",
            )
        assertThat(blood.matchedRuleId).isEqualTo("blood-bank-notice-01")
        assertThat(blood.subCategory).isEqualTo(SubCategory.GOVERNMENT)
    }

    // ---- The OTP guard: a tax payment OTP must stay OTP ----

    @Test
    fun `a dynamic password for paying tax is otp not government`() {
        val result =
            categorize(
                "+989999987641",
                "بلو بفرمایید رمز پویا خرید سازمان امور مالیاتی کشور مبلغ: 120,000 ریال رمز: 123456 14:22 1404.08.27",
            )
        assertThat(result.matchedRuleId).isNotEqualTo("tax-org-notice-01")
        assertThat(result.matchedRuleId).isNotEqualTo("mudi-notice-01")
        assertThat(result.category).isEqualTo(Category.OTP)
        assertThat(result.subCategory).isEqualTo(SubCategory.OTP)
    }

    // ---- Service / fintech bills ----

    @Test
    fun `snapppay and digipay credit-service bills are bills`() {
        val snapp =
            categorize(
                "+9890000953",
                "کاربر عزیز، سررسید سرویس اعتباری اسنپ‌پی فرا رسیده است. دیدن و پرداخت صورت‌حساب: https://l.snpy.ir/rasw1",
            )
        assertThat(snapp.matchedRuleId).isEqualTo("snapp-pay-bill-01")
        assertThat(snapp.subCategory).isEqualTo(SubCategory.BILL)
        val digipay =
            categorize(
                "+9850003004617",
                "کاربر عزیز لطفا ضمن مشاهده صورت‌حساب سرویس اعتباری دیجی‌پی از طریق لینک زیر نسبت به پرداخت بدهی اقدام کنید: dgpay.ir/vntPFZ",
            )
        assertThat(digipay.matchedRuleId).isEqualTo("digipay-credit-bill-01")
        assertThat(digipay.subCategory).isEqualTo(SubCategory.BILL)
    }

    @Test
    fun `tapsi driver notices categorize correctly`() {
        val income =
            categorize(
                "+989850001630",
                "سفیر عزیز، 350هزار تومان درآمد خالص کسب کردید و سفر های بعدی شما تا پایان امروز بدون کمیسیون خواهد بود",
            )
        assertThat(income.matchedRuleId).isEqualTo("tapsi-driver-income-01")
        assertThat(income.subCategory).isEqualTo(SubCategory.TRANSACTION)
        val login =
            categorize(
                "+989850001630",
                "سفیر عزیز؛ شما با دستگاه جدید وارد حساب تپسی شدید، برای امنیت بیشتر، دستگاه قبلی از حسابتان خارج شد.",
            )
        assertThat(login.matchedRuleId).isEqualTo("tapsi-device-login-01")
        assertThat(login.subCategory).isEqualTo(SubCategory.BANK_ALERT)
    }

    @Test
    fun `saman scam warning is a bank alert`() {
        val result =
            categorize(
                "+989999920001",
                "بانک سامان\nمشتری گرامی\nهشدار: هرگونه تماس تلفنی مستقیم یا از طریق شبکه‌های اجتماعی و اعلام برنده‌شدن برای قرعه‌کشی، خوش‌حسابی یا پشتیبانی دستگاه کارت‌خوان، حتی با ارائه خوش‌حسابی واقعی هم با شما کلاهبرداری خواهد کرد.",
            )
        assertThat(result.matchedRuleId).isEqualTo("saman-scam-warning-01")
        assertThat(result.subCategory).isEqualTo(SubCategory.BANK_ALERT)
    }

    // ---- Personal texts must not be swallowed by the new body rules ----

    @Test
    fun `personal texts mentioning money stay out of government and transactions`() {
        val cases =
            listOf(
                "+989121273455" to "سلام آقای موسوی شمامیتونید.مالیات حقوق ردکنید",
                "+989123213349" to "سلام واریز شد",
                "+989122982216" to "سلام موسوی هستم بابت یادآوری پرداخت خدمات اظهارنامه مزاحم شدم. مبلغ خدمات 500 تومان.ممنون",
            )
        for ((sender, body) in cases) {
            val result = categorize(sender, body)
            assertThat(result.matchedRuleId).isNull()
            assertThat(result.subCategory).isNotEqualTo(SubCategory.GOVERNMENT)
            assertThat(result.subCategory).isNotEqualTo(SubCategory.TRANSACTION)
        }
    }
}

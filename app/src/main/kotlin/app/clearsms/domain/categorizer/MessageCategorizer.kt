package app.clearsms.domain.categorizer

import app.clearsms.data.rules.RuleDefinition
import app.clearsms.data.rules.RuleEngine
import app.clearsms.domain.model.CategorizationResult
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SubCategory
import app.clearsms.domain.parser.FaText
import app.clearsms.domain.parser.GuardId
import app.clearsms.domain.parser.GuardLibrary
import app.clearsms.domain.parser.OtpParser
import app.clearsms.domain.parser.PromoContentDetector
import app.clearsms.domain.parser.PromoVerdict
import app.clearsms.domain.parser.ReminderParser
import app.clearsms.domain.parser.ScamDetector
import app.clearsms.domain.parser.TransactionParser
import java.time.LocalDate

/**
 * Assigns a category to an incoming message using the priority chain:
 *
 * 1. user-defined rules,
 * 2. bundled (builtin) rules,
 * 3. sender ID directory,
 * 4. content-based regex fallback (OTP / transaction / reminder / scam),
 * 5. default tier - IMPORTANT (fa.11; was UNKNOWN).
 *
 * fa.9: the contact decision is FIRST and absolute. Every message a
 * contact sends is PERSONAL regardless of its content - an OTP, a
 * transaction alert or a pitch forwarded by a contact stays personal -
 * so no later stage ever re-classifies it.
 *
 * fa.11 (user request): a message nothing matches - no rule, no directory
 * entry, no contact, no content parser - lands in IMPORTANT rather than
 * UNKNOWN, so the working inbox never silently shelves an unclassified
 * message. The unknown drawers keep their meaning: UNKNOWN remains only
 * where a user rule or the directory EXPLICITLY asks for it. The promo
 * machinery still runs before the fold (invariant 6), so pure pitches and
 * first-time-number ads from unmatched senders still go to PROMOTIONAL and
 * only what survives every detector reaches the default tier.
 */
class MessageCategorizer(
    private val ruleEngine: RuleEngine,
    private val senderIdLookup: SenderIdLookup,
    private val contactLookup: ContactLookup,
    private val otpParser: OtpParser = OtpParser(),
    private val transactionParser: TransactionParser = TransactionParser(),
    private val reminderParser: ReminderParser = ReminderParser(),
    private val scamDetector: ScamDetector = ScamDetector(),
    private val promoDetector: PromoContentDetector = PromoContentDetector(),
) {
    fun categorize(
        sender: String,
        body: String,
        userRules: List<RuleDefinition>,
        builtinRules: List<RuleDefinition>,
        /**
         * Reference date for yearless-date inference - the MESSAGE date
         * wherever the caller has one. Defaults to the current clock only
         * for contexts without a message timestamp (rule-wizard previews).
         */
        anchor: LocalDate = LocalDate.now(),
    ): CategorizationResult {
        // Regex engines only ever see a bounded prefix of the body: a
        // concatenated multipart SMS can be tens of thousands of characters,
        // which turns even mildly backtracking patterns into a denial of
        // service. The full body is still stored and displayed unchanged.
        // Persian/Arabic digits, separators and bidi control marks are
        // normalized once here so every parser and rule regex below sees
        // ASCII digits - see FaText. Latin-script bodies pass through
        // unchanged (normalization is idempotent).
        val evalBody = FaText.normalize(body).take(MAX_EVAL_BODY_LENGTH)
        return normalizeInformational(
            enforceInvariants(sender, evalBody, anchor, rawCategorize(sender, evalBody, userRules, builtinRules, anchor)),
        ).let(::applyDefaultTier)
    }

    /**
     * fa.11 default tier: the content chain's final fallback - a bare
     * UNKNOWN that no rule, directory entry or parser claimed - files as
     * IMPORTANT. Detected shape-wise so an explicit choice is never
     * overridden: a user rule carries its [CategorizationResult.matchedRuleId]
     * and the directory has no UNKNOWN entries, so a leftover bare UNKNOWN
     * after the invariants can only be the final fallback (invariant 6's
     * PURE and first-time pitches have already turned the rest PROMOTIONAL).
     */
    private fun applyDefaultTier(result: CategorizationResult): CategorizationResult =
        if (result.category == Category.UNKNOWN && result.matchedRuleId == null) {
            result.copy(category = Category.IMPORTANT)
        } else {
            result
        }

    /**
     * Final post-condition: no result ever leaves the categorizer as
     * [Category.IMPORTANT] with their sub-category preserved - there is no
     * notices (travel/PNR, appointment tokens, credit-score checks,
     * broker/exchange statements, UPI-mandate lifecycle) are IMPORTANT now,
     * keeping their sub-category so downstream meaning is unchanged. This also
     * normalizes bundled or user rules whose action still says
     * `category: informational` without touching the rule documents, and it
     * runs LAST so the mandate carve-out in [enforceInvariants] keeps blocking
     * the transaction promotion before the fold happens.
     */
    private fun normalizeInformational(result: CategorizationResult): CategorizationResult = result

    private fun rawCategorize(
        sender: String,
        evalBody: String,
        userRules: List<RuleDefinition>,
        builtinRules: List<RuleDefinition>,
        anchor: LocalDate,
    ): CategorizationResult {
        // fa.9: contacts are personal, content aside. Decided before the
        // rules so neither a user rule, the directory, the parsers nor the
        // scam heuristics can reclassify a contact's message - the user's
        // instruction is that everything a contact sends is personal.
        if (contactLookup.isContact(sender)) {
            return CategorizationResult(category = Category.PERSONAL)
        }

        ruleEngine.evaluate(userRules, sender, evalBody, anchor)?.let { return it }
        ruleEngine.evaluate(builtinRules, sender, evalBody, anchor)?.let { return it }

        senderIdLookup.lookup(sender)?.let { info ->
            return CategorizationResult(
                category = info.category,
                subCategory = contentSubCategory(sender, evalBody, anchor),
            )
        }

        contentFallback(sender, evalBody, anchor)?.let { return it }

        return CategorizationResult(category = Category.UNKNOWN)
    }

    /**
     * Post-conditions applied to EVERY categorization result, regardless of
     * which stage of the priority chain produced it:
     *
     * 1. An extractable OTP code always wins over PROMOTIONAL - a directory
     *    entry or brand rule that files the sender as promotional must never
     *    swallow a verification code.
     * 2. An extracted transaction is never PROMOTIONAL: when the message is
     *    tagged [SubCategory.TRANSACTION] or the transaction parser finds a
     *    completed debit/credit, the message is promoted to IMPORTANT.
     * 3. A keyword-ANCHORED OTP beats a transaction categorization: an
     *    authorization request ("413423 is SECRET OTP for txn of INR 1205.23
     *    on ... card ... at ...") quotes an amount, a card and a merchant,
     *    but nothing has moved - the user needs the CODE, not a transaction
     *    row. This mirrors invariant 1 for the transaction path, and also
     *    lifts a directory-matched sender's [SubCategory.OTP] refinement to
     *    the real OTP category so the OTP notification fires. Only
     *    [OtpParser.parseAnchored] counts here: the bare
     *    six-digits-near-a-context-word fallback could mistake a transaction
     *    reference in a debit alert that merely SAYS "OTP"/"PIN" in an
     *    advisory ("spent ... without PIN/OTP") for a code, so it must never
     *    reclassify a real spend. Transaction-ish extracts (amount/type/
     *    merchant) are dropped in the process so no transaction can derive
     *    downstream from the rule's captures.
     * 4. Financial content is never PROMOTIONAL even when no transaction
     *    derives: strong transactional artifacts (the data-driven
     *    `financial_evidence` guard - folio/UTR/SR ids, units allotted, NAV,
     *    instalment/redemption/settlement/refund lifecycle verbs, TDS
     *    summaries, recorded payments, order-number-plus-amount) demote a
     *    promotional result to IMPORTANT, unless the body is a marketing
     *    pitch (the `marketing_pitch` guard vetoes the rescue).
     *    A parseable PAYMENT OBLIGATION is such an artifact too: when
     *    [ReminderParser] reads a due date anchored to a bill / premium /
     *    EMI / statement (the very parse the repository turns into an
     *    Alerts reminder), the message is a BILL and is promoted. Before
     *    this clause an insurer or card issuer whose header the directory
     *    files as promotional (most do - their marketing arm registers the
     *    same header) produced PROMOTIONAL with a BILL sub-category: the
     *    reminder reached Alerts while the message sat under Promotional.
     *    The parser vetoes investment pitches and voucher expiries; the
     *    `sales_offer` guard additionally keeps a dated sales pitch ("Buy
     *    health insurance, offer valid till <date>") promotional.
     * 5. [Category.SPAM] ranks exactly like PROMOTIONAL under invariants 1,
     *    2 and 4: whatever produced it - a bundled bait rule, the heuristic
     *    fallback, or a user's "always sort this sender as Spam" rule - an
     *    extractable OTP code, a parsed transaction, a payment request or
     *    financial evidence lifts the message OUT of Spam. A sender rule is
     *    a sorting preference; it is never allowed to hide a verification
     *    code or a money movement, which is the worst outcome this class
     *    can produce. (The heuristic fallback never reaches Spam with such
     *    a body anyway, because OTP/transaction/reminder are tried first.)
     *
     * Exceptions, deliberately narrow:
     * - SCAM results stay put - a phishing message quoting an "OTP" or a
     *   fake debit must not be promoted into the trusted categories. This is
     *   the FLAG ([SubCategory.SCAM]), which only the heuristic detector or
     *   an explicit `scam` sub-category sets; a plain Spam sender rule does
     *   not carry it, so invariant 5 still applies to it.
     * - UPI-mandate lifecycle notices (created / cancelled) carry an amount
     *   but move no money; they must never be promoted AS a transaction. They
     *   surface as IMPORTANT bank alerts via [normalizeInformational].
     */
    private fun enforceInvariants(
        sender: String,
        evalBody: String,
        anchor: LocalDate,
        result: CategorizationResult,
    ): CategorizationResult {
        if (result.subCategory == SubCategory.SCAM) return result

        // Invariant 3: an anchored OTP beats a transaction categorization
        // (and lifts a directory sender's OTP sub-category to the category).
        if (result.category != Category.OTP &&
            (result.subCategory == SubCategory.TRANSACTION || result.subCategory == SubCategory.OTP)
        ) {
            otpParser.parseAnchored(evalBody)?.let { otp ->
                return result.copy(
                    category = Category.OTP,
                    subCategory = SubCategory.OTP,
                    extracted =
                        result.extracted - TRANSACTION_EXTRACT_KEYS + (EXTRACT_OTP_CODE to otp.code),
                )
            }
        }

        // fa.7 invariant 6: CONTENT wins over sender-based marketing. The
        // priority chain is sender-first (user rules, bundled rules, the
        // directory), and an operator / bank / aggregator legitimately bills,
        // warns and advertises from ONE short code - so its ads arrive
        // sender-filed under IMPORTANT (or UNKNOWN for codes no rule knows).
        // The body decides:
        // - PURE pitch (advertising with no money movement or obligation
        //   detected by the parsers, the financial-evidence guard or the
        //   detector's own obligation vocabulary) demotes to PROMOTIONAL -
        //   the reverse of invariant 4, which this may not abuse: a
        //   demotion requires the body to hold NO financial content at all.
        //   Transaction-ish rule extracts are dropped with it, so a demoted
        //   ad can never derive a phantom transaction row downstream.
        // - MIXED (the user's canonical case: a bill announcement that also
        //   sells an internet bundle) keeps its financial category and gains
        //   secondaryCategory = PROMOTIONAL, so the SAME message also
        //   surfaces under the Ads pill. The pill queries match either
        //   category; bill reminders and transactions still derive.
        // - NONE leaves everything alone: reminders with loyalty phrasing,
        //   FATA advisories quoting lottery wording (the detector's veto)
        //   and security alerts with app links keep their stage category.
        // User "always spam" pins outrank this (SPAM is untouched), and
        // SCAM-flagged results returned earlier.
        if (result.category == Category.IMPORTANT || result.category == Category.UNKNOWN) {
            val hasTx = transactionParser.parse(sender, evalBody) != null
            val hasBill =
                result.subCategory == SubCategory.BILL ||
                    reminderParser.parse(sender, evalBody, anchor) != null
            val hasEvidence = GuardLibrary.matches(GuardId.FINANCIAL_EVIDENCE, evalBody)
            when (promoDetector.verdict(evalBody, hasTx, hasBill, hasEvidence)) {
                PromoVerdict.PURE ->
                    return result.copy(
                        category = Category.PROMOTIONAL,
                        subCategory = SubCategory.OFFER,
                        extracted = result.extracted - TRANSACTION_EXTRACT_KEYS,
                        typed = result.typed - TRANSACTION_EXTRACT_KEYS,
                    )
                PromoVerdict.MIXED ->
                    return result.copy(
                        category = Category.IMPORTANT,
                        subCategory =
                            result.subCategory
                                ?: when {
                                    hasBill -> SubCategory.BILL
                                    hasTx -> SubCategory.TRANSACTION
                                    else -> SubCategory.GENERAL
                                },
                        secondaryCategory = Category.PROMOTIONAL,
                    )
                PromoVerdict.NONE -> {
                    // fa.8 first-time-number tier: UNKNOWN here means no
                    // rule, no directory entry AND no contact matched (the
                    // contact lookup runs in the priority chain before this
                    // point, and PERSONAL never enters invariant 6). For
                    // such a sender even a SHORT pitch is an ad - the
                    // lenient tier files it under PROMOTIONAL so
                    // advertising from a number that has never written
                    // before stops landing in the personal inbox. Same
                    // demotion shape as PURE above; the invariants below
                    // still rescue an OTP / transaction / bill the parsers
                    // may have missed, and the financial-evidence rescue
                    // stays behind its marketing-pitch veto.
                    if (result.category == Category.UNKNOWN && promoDetector.isFirstTimeSenderPitch(evalBody)) {
                        return result.copy(
                            category = Category.PROMOTIONAL,
                            subCategory = SubCategory.OFFER,
                            extracted = result.extracted - TRANSACTION_EXTRACT_KEYS,
                            typed = result.typed - TRANSACTION_EXTRACT_KEYS,
                        )
                    }
                }
            }
        }

        // Invariants 1, 2 and 4 apply to the two junk categories alike:
        // Spam must be no better than Promotional at hiding a real code or
        // a real money movement (invariant 5).
        if (result.category != Category.PROMOTIONAL && result.category != Category.SPAM) return result

        otpParser.parse(evalBody)?.let { otp ->
            return result.copy(
                category = Category.OTP,
                subCategory = SubCategory.OTP,
                extracted = result.extracted + (EXTRACT_OTP_CODE to otp.code),
            )
        }

        // Unified payment-request carve-out (mandate lifecycle + UPI collect
        // requests): an amount that is only being asked for must never be
        // promoted AS a transaction - it surfaces as an IMPORTANT bank alert.
        if (transactionParser.isPaymentRequestNotice(evalBody)) {
            return result.copy(category = Category.IMPORTANT, subCategory = SubCategory.BANK_ALERT)
        }

        val hasTransaction =
            result.subCategory == SubCategory.TRANSACTION ||
                transactionParser.parse(sender, evalBody) != null
        if (hasTransaction) {
            return result.copy(
                category = Category.IMPORTANT,
                subCategory = result.subCategory ?: SubCategory.TRANSACTION,
                // A promoted mixed body (ad sender quoting a real movement)
                // keeps its Ads-pill membership - fa.7.
                secondaryCategory = Category.PROMOTIONAL,
            )
        }

        // Invariant 4, obligation clause: a parseable payment obligation is
        // financial content. The directory path tags it BILL via
        // contentSubCategory but keeps the directory's category; a rule or
        // bare directory result without the tag still parses here. The
        // reminder parser rejects investment pitches, vouchers and settled
        // payments, but a dated SALES offer ("Buy health insurance, offer
        // valid till 31-10") can still satisfy its anchor and type evidence
        // - the `sales_offer` guard keeps such a pitch promotional. The
        // guard only ever forgoes a rescue, never demotes, so a genuine
        // bill that appends an upsell merely stays where it was.
        if ((result.subCategory == SubCategory.BILL || reminderParser.parse(sender, evalBody, anchor) != null) &&
            !GuardLibrary.matches(GuardId.SALES_OFFER, evalBody)
        ) {
            return result.copy(
                category = Category.IMPORTANT,
                subCategory = SubCategory.BILL,
                // Bill + pitch in one body: the Ads pill shows it too - fa.7.
                secondaryCategory = Category.PROMOTIONAL,
            )
        }

        // Invariant 4: financial content is never PROMOTIONAL, even when no
        // transaction derives. Evidence is a body of POSITIVE knowledge in
        // data (the `financial_evidence` guard): transactional artifacts -
        // folio / UTR / SR identifiers, units-allotted and NAV figures,
        // instalment / redemption / settlement / refund lifecycle verbs, TDS
        // period summaries, "payment ... recorded" ledger entries, an order
        // number with its amount - never amounts alone, so a cashback pitch
        // or a loan offer quoting money cannot qualify. A marketing pitch
        // (the `marketing_pitch` guard) vetoes the rescue outright: pitch
        // phrasing that name-drops an artifact stays promotional. A
        // parseable payment obligation was already promoted as a BILL by the
        // obligation clause above, so what reaches here lands as GENERAL
        // financial correspondence.
        if (GuardLibrary.matches(GuardId.FINANCIAL_EVIDENCE, evalBody) &&
            !GuardLibrary.matches(GuardId.MARKETING_PITCH, evalBody)
        ) {
            return result.copy(category = Category.IMPORTANT, subCategory = SubCategory.GENERAL)
        }
        return result
    }

    /** Content-based regex fallback for senders no rule or directory entry knows. */
    private fun contentFallback(
        sender: String,
        body: String,
        anchor: LocalDate,
    ): CategorizationResult? {
        otpParser.parse(body)?.let { otp ->
            return CategorizationResult(
                category = Category.OTP,
                subCategory = SubCategory.OTP,
                extracted = mapOf(EXTRACT_OTP_CODE to otp.code),
            )
        }
        // A collect / payment request or mandate notice quotes an amount but
        // moves no money: an IMPORTANT bank alert, never a transaction. Must
        // run before the transaction branch - "received ... request" would
        // otherwise satisfy the credit heuristics (the parser also vetoes
        // it, so ordering here is belt-and-braces).
        if (transactionParser.isPaymentRequestNotice(body)) {
            return CategorizationResult(category = Category.IMPORTANT, subCategory = SubCategory.BANK_ALERT)
        }
        if (transactionParser.parse(sender, body) != null) {
            return CategorizationResult(category = Category.IMPORTANT, subCategory = SubCategory.TRANSACTION)
        }
        if (reminderParser.parse(sender, body, anchor) != null) {
            return CategorizationResult(category = Category.IMPORTANT, subCategory = SubCategory.BILL)
        }
        // A sender no rule or directory entry knows, with a body the
        // heuristic detector calls a scam: junk, filed under SPAM and
        // FLAGGED, so it gets the Spam pill AND the warning treatment.
        if (scamDetector.isScam(body)) {
            return CategorizationResult(category = Category.SPAM, subCategory = SubCategory.SCAM)
        }
        return null
    }

    /** Sub-category refinement for directory-matched senders. */
    private fun contentSubCategory(
        sender: String,
        body: String,
        anchor: LocalDate,
    ): SubCategory? =
        when {
            otpParser.parse(body) != null -> SubCategory.OTP

            // Payment requests / mandate notices: a bank alert, even for a
            // directory-matched sender like PhonePe.
            transactionParser.isPaymentRequestNotice(body) -> SubCategory.BANK_ALERT

            transactionParser.parse(sender, body) != null -> SubCategory.TRANSACTION

            reminderParser.parse(sender, body, anchor) != null -> SubCategory.BILL

            scamDetector.isScam(body) -> SubCategory.SCAM

            else -> null
        }

    companion object {
        /** Key used for OTP codes in [CategorizationResult.extracted]. */
        const val EXTRACT_OTP_CODE = "otp_code"

        /**
         * Rule-extract keys that describe a money movement. Dropped when an
         * anchored OTP reclassifies a rule-matched "transaction" to OTP, so
         * an authorization request's quoted amount can never derive a
         * transaction row or render as a signed amount downstream.
         */
        private val TRANSACTION_EXTRACT_KEYS = setOf("amount", "type", "merchant", "reference")

        /**
         * Maximum number of characters of a message body that rule regexes
         * and content parsers are evaluated against. 1000 characters is ample
         * for transactional SMS (amount / account / OTP details arrive within
         * the first couple of segments); longer bodies are attacker-controlled
         * or promotional filler, and capping the evaluation input bounds the
         * regex engine's worst case. The full body is always persisted.
         */
        const val MAX_EVAL_BODY_LENGTH = 1000
    }
}

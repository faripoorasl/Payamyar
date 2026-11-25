package app.clearsms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import app.clearsms.di.ApplicationScope
import app.clearsms.diagnostics.Diag
import app.clearsms.diagnostics.DiagField.Companion.count
import app.clearsms.diagnostics.DiagField.Companion.flag
import app.clearsms.diagnostics.DiagField.Companion.sender
import app.clearsms.domain.model.sentTimestampOrNull
import app.clearsms.sms.DefaultSmsAppHelper
import app.clearsms.sms.IncomingSmsPipeline
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * Handles both incoming-SMS broadcast paths:
 *
 * - `SMS_DELIVER` - sent ONLY to the default SMS app; the full-fidelity
 *   path, with a provider write.
 * - `SMS_RECEIVED` - sent to every app holding RECEIVE_SMS; the listener
 *   path that keeps the app working on devices that refuse the default-SMS
 *   role (OEM permission stacks, user choice). While the app IS default
 *   this action is skipped: the platform delivers the same message through
 *   SMS_DELIVER too, and processing both would double-ingest. Shared with
 *   [SmsReceivedListener], the second manifest receiver registered for the
 *   listener action.
 *
 * Multipart messages arrive as several PDUs in one intent; parts are merged
 * per sender before ingestion. Each merged message goes through
 * [IncomingSmsPipeline]: provider write (only as the default app),
 * categorization, notification routing.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {
    @Inject
    lateinit var pipeline: IncomingSmsPipeline

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action
        // Both manifest receivers registered for this class (SMS_DELIVER as
        // the default app, SMS_RECEIVED as the listener) share this
        // onReceive; shouldProcess decides whether this broadcast belongs
        // to the current path.
        if (!shouldProcess(action, DefaultSmsAppHelper.isDefaultSmsApp(context))) return
        val isDeliver = action == Telephony.Sms.Intents.SMS_DELIVER_ACTION
        val receivedAtMs = System.currentTimeMillis()
        val subscriptionId = extractSubscriptionId { key, def -> intent.getIntExtra(key, def) }
        // FIRST, before any decoding or write: a report that shows this line
        // with no matching "ingested" for the same delivery number proves the
        // broadcast reached the app and the process did not live to store it
        // (killed, or the platform's broadcast window ran out). Without it a
        // message lost before the provider write leaves no trace at all.
        // Only the PDU count and the SIM presence travel - never a PDU.
        val delivery = DELIVERIES.incrementAndGet()
        // flag("deliver") = the SMS_DELIVER path when true, the
        // SMS_RECEIVED listener path when false; pairs with the message
        // text above for the mode-machine-readable split. The event is a
        // constant literal per branch (Diag convention): no interpolated
        // or conditional event strings.
        if (isDeliver) {
            Diag.i(
                TAG,
                "deliver received",
                count("delivery", delivery),
                count("pdus", pduCount(intent)),
                flag("sim", subscriptionId != null),
                flag("deliver", isDeliver),
            )
        } else {
            Diag.i(
                TAG,
                "listener received",
                count("delivery", delivery),
                count("pdus", pduCount(intent)),
                flag("sim", subscriptionId != null),
                flag("deliver", isDeliver),
            )
        }
        // Received time is stamped ONCE, here, for every part of this
        // broadcast: it is when this device got the message (provider DATE).
        val parts = extractParts(intent, receivedAtMs = receivedAtMs)
        if (parts.isEmpty()) return

        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                processIsolating(
                    mergeParts(parts),
                    onError = { part, e ->
                        // Structured fields only: the sender passes through the
                        // logger's phone-number drop; the body never reaches it.
                        Diag.e(
                            TAG,
                            "incoming message failed",
                            e,
                            sender(part.sender),
                            count("delivery", delivery),
                            count("parts", parts.size),
                        )
                    },
                ) { merged -> process(merged, subscriptionId, delivery, receivedAtMs) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun process(
        merged: Part,
        subscriptionId: Int?,
        delivery: Long,
        receivedAtMs: Long,
    ) {
        pipeline.ingestAndRoute(
            IncomingSmsPipeline.Message(merged.sender, merged.body, merged.timestampMs, merged.sentAtMs),
            subscriptionId,
            delivery,
            receivedAtMs,
        )
    }

    /**
     * One decoded PDU (or one merged message).
     *
     * @property timestampMs when THIS device received the message - the
     *   row's `timestamp` / provider `DATE`, exactly the split AOSP uses.
     * @property sentAtMs the sender's network (SMSC) timestamp from the PDU
     *   - provider `DATE_SENT` - or null when the network reported none
     *   (a 0 in the PDU). Before GitHub #45 the SMSC time was stored AS the
     *   received time, which made "received" a lie for delayed deliveries
     *   and left the two instants indistinguishable.
     */
    data class Part(
        val sender: String,
        val body: String,
        val timestampMs: Long,
        val sentAtMs: Long? = null,
    )

    companion object {
        private const val TAG = "SmsReceiver"

        /**
         * Process-local sequence pairing a "deliver received"/"listener
         * received" line with its "ingested" / "incoming message failed"
         * outcome. Shared with [SmsReceivedListener] so both receive paths
         * draw from ONE counter - the numbers stay unique across modes.
         * Resets with the process; the timestamps disambiguate across
         * restarts.
         */
        internal val DELIVERIES = AtomicLong()

        /**
         * Which broadcast actions this receiver processes, given the current
         * default-SMS state:
         *
         * - `SMS_DELIVER` always - only the platform sends it, and only to
         *   the default SMS app; the provider write inside the pipeline
         *   self-degrades if the role is revoked between broadcast and
         *   processing.
         * - `SMS_RECEIVED` only while NOT the default SMS app - the platform
         *   broadcasts it app-wide, INCLUDING to the default app, so while
         *   the role is held this action must be ignored to avoid ingesting
         *   the same message twice (SMS_DELIVER carries it too).
         * - anything else - never processed.
         */
        internal fun shouldProcess(
            action: String?,
            isDefaultSmsApp: Boolean,
        ): Boolean =
            action == Telephony.Sms.Intents.SMS_DELIVER_ACTION ||
                (action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION && !isDefaultSmsApp)

        /**
         * How many PDUs the `SMS_DELIVER` intent carries, read as a count
         * only - the bytes themselves are never touched here. -1 when the
         * extra is missing or not an array (a malformed broadcast, which
         * [extractParts] then reports and drops).
         */
        @Suppress("DEPRECATION")
        internal fun pduCount(intent: Intent): Int =
            try {
                (intent.getSerializableExtra("pdus") as? Array<*>)?.size ?: -1
            } catch (_: Exception) {
                -1
            }

        /**
         * The subscription (SIM) the platform stamped on the `SMS_DELIVER`
         * broadcast, or null when absent/invalid. Both the historical
         * `"subscription"` extra and the documented
         * `SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX` key are consulted -
         * OEM stacks differ in which one they populate. Abstracted over a
         * getter lambda so the precedence rules are testable without a
         * broadcast.
         */
        internal fun extractSubscriptionId(getIntExtra: (key: String, default: Int) -> Int): Int? =
            sequenceOf("subscription", "android.telephony.extra.SUBSCRIPTION_INDEX")
                .map { getIntExtra(it, -1) }
                .firstOrNull { it >= 0 }

        /**
         * Decodes the PDUs from an `SMS_DELIVER` intent. Malformed PDUs are a
         * documented source of runtime exceptions from
         * [Telephony.Sms.Intents.getMessagesFromIntent]; since this runs
         * directly in [onReceive], a throw here would crash the process on
         * every redelivery of the same message, so failures are logged and
         * yield an empty list (no-op) instead.
         */
        internal fun extractParts(
            intent: Intent,
            receivedAtMs: Long = System.currentTimeMillis(),
        ): List<Part> {
            val messages =
                try {
                    Telephony.Sms.Intents.getMessagesFromIntent(intent)
                } catch (e: Exception) {
                    Diag.e(TAG, "malformed SMS broadcast dropped", e)
                    null
                }
            return messages.orEmpty().mapNotNull { sms ->
                val sender =
                    try {
                        sms?.displayOriginatingAddress
                    } catch (e: Exception) {
                        Diag.e(TAG, "undecodable SMS PDU skipped", e)
                        null
                    } ?: return@mapNotNull null
                Part(
                    sender = sender,
                    body = sms.displayMessageBody.orEmpty(),
                    timestampMs = receivedAtMs,
                    // SmsMessage.getTimestampMillis() is the SERVICE CENTRE
                    // timestamp - when the network says it was sent, not when
                    // it arrived. 0 = not reported = unknown.
                    sentAtMs = sentTimestampOrNull(sms.timestampMillis),
                )
            }
        }

        /**
         * Runs [process] for each merged message, isolating failures: one
         * message that throws (bad parse, database error, notification
         * failure) is logged via [onError] and must never abort the rest of
         * the batch - or escape and crash the process.
         */
        internal suspend fun processIsolating(
            merged: List<Part>,
            onError: (Part, Exception) -> Unit,
            process: suspend (Part) -> Unit,
        ) {
            for (part in merged) {
                try {
                    process(part)
                } catch (e: Exception) {
                    onError(part, e)
                }
            }
        }

        /**
         * Concatenates multipart segments into whole messages, keeping the
         * earliest received AND earliest known sent timestamp of each group
         * (a group whose parts all lack a sent time stays unknown).
         *
         * The platform does not expose the multipart reference number on
         * [android.telephony.SmsMessage], so segments are grouped by sender -
         * but only CONTIGUOUS runs from the same sender are merged. This keeps
         * genuine multipart messages (delivered as adjacent PDUs in one
         * intent) intact while two distinct messages from the same sender that
         * happen to share a broadcast, separated by another sender's part,
         * stay separate rows. Tradeoff: two back-to-back distinct messages
         * from one sender in a single intent are still merged; that is rare
         * and preferable to splitting real multipart messages.
         */
        fun mergeParts(parts: List<Part>): List<Part> {
            val merged = ArrayList<Part>()
            var run = ArrayList<Part>()
            for (part in parts) {
                if (run.isNotEmpty() && run.first().sender != part.sender) {
                    merged += mergeRun(run)
                    run = ArrayList()
                }
                run += part
            }
            if (run.isNotEmpty()) merged += mergeRun(run)
            return merged
        }

        private fun mergeRun(run: List<Part>): Part =
            Part(
                sender = run.first().sender,
                body = run.joinToString(separator = "") { it.body },
                timestampMs = run.minOf { it.timestampMs },
                sentAtMs = run.mapNotNull { it.sentAtMs }.minOrNull(),
            )
    }
}

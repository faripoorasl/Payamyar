package app.clearsms.receiver

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * Issue #152 ("some messages are never received"): a message the platform
 * delivered to the app but that never reached storage used to leave NO
 * trace, because the receivers' first diagnostic line came after the
 * provider and Room writes. This pins the trace that makes such a loss
 * visible in a shared report:
 *
 * - each receiver logs "deliver received" / "listener received" /
 *   "wap push received" as the FIRST thing after the action check - before
 *   PDU decoding, before `goAsync()`, before any write;
 * - the SMS outcome lines ("ingested", "incoming message failed") carry the
 *   same `delivery` number as their opening line, so a report shows an
 *   opening with no outcome;
 * - "ingested" carries the elapsed milliseconds, the time spent inside the
 *   platform's broadcast window.
 *
 * Source-contract test: the receivers need a platform broadcast to run, so
 * their ORDER is asserted on the source text. Since fa.2 the SMS ingestion
 * itself lives in the shared [app.clearsms.sms.IncomingSmsPipeline] used by
 * both receive paths (SMS_DELIVER as the default app, SMS_RECEIVED as the
 * listener), so the outcome-line contract is asserted against that file,
 * and the failure outcome is asserted against BOTH receiver files.
 */
class ReceiveTraceContractTest {
    private fun source(path: String) = File("src/main/kotlin/app/clearsms", path).readText()

    private fun String.indexOfOrFail(needle: String): Int {
        val at = indexOf(needle)
        assertWithMessage("expected to find: $needle").that(at).isAtLeast(0)
        return at
    }

    @Test
    fun `sms receiver traces the delivery before decoding, goAsync and every write`() {
        val src = source("receiver/SmsReceiver.kt")
        val trace = src.indexOfOrFail("\"deliver received\"")
        assertThat(trace).isLessThan(src.indexOfOrFail("extractParts(intent, receivedAtMs = receivedAtMs)"))
        assertThat(trace).isLessThan(src.indexOfOrFail("goAsync()"))
        // The provider/Room writes moved behind the shared pipeline; the
        // receiver must reach them only AFTER the trace.
        assertThat(trace).isLessThan(src.indexOfOrFail("pipeline.ingestAndRoute("))
        // The routing gate is the only thing allowed before it - it decides
        // between the SMS_DELIVER and SMS_RECEIVED paths and consults the
        // default-SMS state.
        assertThat(
            src.indexOfOrFail("if (!shouldProcess(action, DefaultSmsAppHelper.isDefaultSmsApp(context))) return"),
        ).isLessThan(trace)
        // Content-free by construction: a PDU count and a SIM flag, no PDU.
        val call = src.substring(trace, src.indexOf(')', src.indexOf("flag(\"sim\"", trace)) + 1)
        assertThat(call).contains("count(\"delivery\", delivery)")
        assertThat(call).contains("count(\"pdus\", pduCount(intent))")
        assertThat(call).doesNotContain("body")
    }

    @Test
    fun `sms outcome lines carry the delivery number and the elapsed time`() {
        // "ingested" moved into the shared pipeline (both receive paths use
        // it); its trace-pairing fields live there now.
        val pipe = source("sms/IncomingSmsPipeline.kt")
        val ingested = pipe.indexOfOrFail("\"ingested\",")
        val ingestedCall = pipe.substring(ingested, pipe.indexOf("flag(\"sim\", subscriptionId != null)", ingested))
        assertThat(ingestedCall).contains("count(\"delivery\", delivery)")
        assertThat(ingestedCall).contains("count(\"elapsedMs\", System.currentTimeMillis() - receivedAtMs)")
        // Both receivers log the failure outcome under the same delivery
        // number, so an opening with no outcome stays visible on either path.
        for (receiver in listOf("receiver/SmsReceiver.kt", "receiver/SmsReceivedListener.kt")) {
            val src = source(receiver)
            val failed = src.indexOfOrFail("\"incoming message failed\",\n")
            val failedCall = src.substring(failed, src.indexOf("count(\"parts\", parts.size)", failed))
            assertThat(failedCall).contains("count(\"delivery\", delivery)")
        }
    }

    @Test
    fun `listener receiver traces the delivery before decoding, goAsync and the pipeline`() {
        val src = source("receiver/SmsReceivedListener.kt")
        val trace = src.indexOfOrFail("\"listener received\"")
        assertThat(trace).isLessThan(src.indexOfOrFail("SmsReceiver.extractParts(intent, receivedAtMs = receivedAtMs)"))
        assertThat(trace).isLessThan(src.indexOfOrFail("goAsync()"))
        assertThat(trace).isLessThan(src.indexOfOrFail("pipeline.ingestAndRoute("))
        // The default-SMS skip must run BEFORE the trace: while the role is
        // held this receiver does nothing at all (SMS_DELIVER owns it).
        assertThat(src.indexOfOrFail("if (DefaultSmsAppHelper.isDefaultSmsApp(context)) return")).isLessThan(trace)
        val call = src.substring(trace, src.indexOf(')', src.indexOf("flag(\"sim\"", trace)) + 1)
        assertThat(call).contains("count(\"delivery\", delivery)")
        assertThat(call).doesNotContain("body")
    }

    @Test
    fun `wap push receiver traces the push before the null check, goAsync and the store`() {
        val src = source("receiver/MmsWapPushReceiver.kt")
        val trace = src.indexOfOrFail("\"wap push received\"")
        assertThat(trace).isLessThan(src.indexOfOrFail("if (pdu == null)"))
        assertThat(trace).isLessThan(src.indexOfOrFail("goAsync()"))
        assertThat(trace).isLessThan(src.indexOfOrFail("mmsInbound.onNotification("))
        assertThat(src.indexOfOrFail("if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return")).isLessThan(trace)
        val call = src.substring(trace, src.indexOf(')', src.indexOf("flag(\"hasSubscription\"", trace)) + 1)
        assertThat(call).contains("count(\"pduBytes\", pdu?.size ?: -1)")
    }
}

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
import app.clearsms.sms.DefaultSmsAppHelper
import app.clearsms.sms.IncomingSmsPipeline
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The listener path for incoming SMS when Clear SMS is NOT the default SMS
 * app: the platform broadcasts `SMS_RECEIVED` to every app holding
 * RECEIVE_SMS, so on devices that refuse (or the user never grants) the
 * default-SMS role - OEM permission stacks being the common case - the app
 * still receives, categorizes and notifies every new message. Only the
 * provider write is missing: WRITE_SMS is a default-app-only capability,
 * so listener rows live in Room alone (the pipeline degrades silently).
 *
 * While the app IS the default SMS app this receiver does nothing - the
 * platform delivers the same message to the default app through
 * `SMS_DELIVER` as well, and [SmsReceiver] owns that path; processing both
 * would double-ingest. MMS has no listener equivalent (WAP_PUSH_RECEIVED
 * is not handled), so MMS still requires the default-SMS role.
 */
@AndroidEntryPoint
class SmsReceivedListener : BroadcastReceiver() {
    @Inject
    lateinit var pipeline: IncomingSmsPipeline

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (DefaultSmsAppHelper.isDefaultSmsApp(context)) return
        val receivedAtMs = System.currentTimeMillis()
        val subscriptionId = SmsReceiver.extractSubscriptionId { key, def -> intent.getIntExtra(key, def) }
        // Same trace contract as SmsReceiver: this line pairs with the
        // pipeline's "ingested" via the delivery number; PDU bytes never
        // travel into the log.
        val delivery = SmsReceiver.DELIVERIES.incrementAndGet()
        Diag.i(
            TAG,
            "listener received",
            count("delivery", delivery),
            count("pdus", SmsReceiver.pduCount(intent)),
            flag("sim", subscriptionId != null),
            // false = listener branch (SMS_RECEIVED; the SMS_DELIVER receiver logs true).
            flag("deliver", false),
        )
        val parts = SmsReceiver.extractParts(intent, receivedAtMs = receivedAtMs)
        if (parts.isEmpty()) return

        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                SmsReceiver.processIsolating(
                    SmsReceiver.mergeParts(parts),
                    onError = { part, e ->
                        Diag.e(
                            TAG,
                            "incoming message failed",
                            e,
                            sender(part.sender),
                            count("delivery", delivery),
                            count("parts", parts.size),
                        )
                    },
                ) { merged ->
                    pipeline.ingestAndRoute(
                        IncomingSmsPipeline.Message(merged.sender, merged.body, merged.timestampMs, merged.sentAtMs),
                        subscriptionId,
                        delivery,
                        receivedAtMs,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "SmsReceivedListener"
    }
}

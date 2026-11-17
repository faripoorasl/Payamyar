package app.clearsms.receiver

import android.provider.Telephony
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Which broadcast action gets processed, given the current default-SMS
 * state - the routing that keeps the SMS_DELIVER path (default app) and the
 * SMS_RECEIVED listener path (everyone else) from double-ingesting one
 * message on a device that sends both to the default app.
 */
class SmsReceiverActionRoutingTest {
    private val deliver = Telephony.Sms.Intents.SMS_DELIVER_ACTION
    private val received = Telephony.Sms.Intents.SMS_RECEIVED_ACTION

    @Test
    fun `SMS_DELIVER is processed while the app IS the default SMS app`() {
        assertThat(SmsReceiver.shouldProcess(deliver, isDefaultSmsApp = true)).isTrue()
    }

    @Test
    fun `SMS_DELIVER is still processed without the role - the provider write self-degrades`() {
        // Role revoked between broadcast and processing must not drop the
        // message: the pipeline degrades to a Room-only row instead.
        assertThat(SmsReceiver.shouldProcess(deliver, isDefaultSmsApp = false)).isTrue()
    }

    @Test
    fun `SMS_RECEIVED is ignored while the app IS default - SMS_DELIVER carries the same message`() {
        // The platform broadcasts SMS_RECEIVED app-wide, INCLUDING to the
        // default app; processing it there would double-ingest.
        assertThat(SmsReceiver.shouldProcess(received, isDefaultSmsApp = true)).isFalse()
    }

    @Test
    fun `SMS_RECEIVED is processed while NOT default - the listener path`() {
        assertThat(SmsReceiver.shouldProcess(received, isDefaultSmsApp = false)).isTrue()
    }

    @Test
    fun `any other action is never processed`() {
        assertThat(SmsReceiver.shouldProcess(null, isDefaultSmsApp = false)).isFalse()
        assertThat(SmsReceiver.shouldProcess(null, isDefaultSmsApp = true)).isFalse()
        assertThat(SmsReceiver.shouldProcess("android.provider.Telephony.WAP_PUSH_RECEIVED", isDefaultSmsApp = false))
            .isFalse()
        assertThat(SmsReceiver.shouldProcess("android.intent.action.BOOT_COMPLETED", isDefaultSmsApp = true)).isFalse()
    }
}

package app.clearsms.sms

import app.clearsms.data.db.MessageDao
import app.clearsms.data.repository.MessageRepository
import app.clearsms.diagnostics.Diag
import app.clearsms.diagnostics.DiagField
import app.clearsms.notification.IncomingMessageRouter
import app.clearsms.work.ReminderAlarmScheduler
import javax.inject.Inject

/**
 * The shared ingestion pipeline for one incoming SMS, used by BOTH receive
 * paths:
 *
 * - `SMS_DELIVER` (only the default SMS app gets it) - [app.clearsms.receiver.SmsReceiver]
 * - `SMS_RECEIVED` (every app holding RECEIVE_SMS) - [app.clearsms.receiver.SmsReceivedListener],
 *   the listener path that keeps the app alive on devices that refuse the
 *   default-SMS role (OEM permission stacks, user choice).
 *
 * Each merged message is written to the system SMS provider (silently
 * degraded to a Room-only row when the app is not the default SMS app - see
 * [TelephonyWriter]), run through the categorization pipeline, and routed to
 * the appropriate notification via [IncomingMessageRouter] (shared with the
 * catch-up import so every path notifies identically).
 */
class IncomingSmsPipeline
    @Inject
    constructor(
        private val messageRepository: MessageRepository,
        private val messageDao: MessageDao,
        private val telephonyWriter: TelephonyWriter,
        private val incomingMessageRouter: IncomingMessageRouter,
        private val reminderAlarmScheduler: ReminderAlarmScheduler,
    ) {
        /**
         * One decoded (or merged) incoming message, decoupled from the
         * receiver's broadcast types so both paths can share this pipeline.
         *
         * @property timestampMs when THIS device received the message - the
         *   row's `timestamp` / provider `DATE`.
         * @property sentAtMs the sender's network (SMSC) timestamp, or null
         *   when the network reported none.
         */
        data class Message(
            val sender: String,
            val body: String,
            val timestampMs: Long,
            val sentAtMs: Long? = null,
        )

        /**
         * Stores the message and routes its notification. [delivery] pairs
         * the diagnostics of this ingestion with its "received" trace line.
         */
        suspend fun ingestAndRoute(
            message: Message,
            subscriptionId: Int?,
            delivery: Long,
            receivedAtMs: Long,
        ) {
            // Keep the provider row id: without it a later delete commit cannot
            // remove the provider copy, resurrecting the message in other apps.
            // A failed provider write (null) degrades to a Room-only row - the
            // message MUST stay visible in the app either way.
            val providerUri = telephonyWriter.writeInbox(message.sender, message.body, message.timestampMs, message.sentAtMs)
            val systemSmsId = providerUri?.lastPathSegment?.toLongOrNull()
            // The platform's conversation id for the row - the primary thread
            // anchor (issue #42); null degrades to the sender key.
            val providerThreadId = providerUri?.let(telephonyWriter::threadIdOf)
            val ingest =
                messageRepository.ingestIncoming(
                    message.sender,
                    message.body,
                    message.timestampMs,
                    systemSmsId,
                    dateSentMs = message.sentAtMs,
                    providerThreadId = providerThreadId,
                )
            val entity = ingest.entity
            // Provenance for dual-SIM users: which SIM received the message.
            // Recorded post-ingest (the ingestion contract is subscription-
            // agnostic); a duplicate row keeps the import's NULL - harmless.
            if (subscriptionId != null && !ingest.duplicate) {
                messageDao.setSubscriptionId(entity.id, subscriptionId)
            }
            reminderAlarmScheduler.scheduleForMessage(entity.id)
            // The delivery number pairs this line with its "received" line;
            // elapsedMs is how long the broadcast window was used.
            Diag.i(
                TAG,
                "ingested",
                DiagField.sender(message.sender),
                DiagField.count("delivery", delivery),
                DiagField.count("elapsedMs", System.currentTimeMillis() - receivedAtMs),
                DiagField.id("message", entity.id),
                DiagField.id("thread", entity.threadId),
                DiagField.label("category", entity.category),
                DiagField.label("sub", entity.subCategory),
                DiagField.flag("providerRow", systemSmsId != null),
                DiagField.flag("providerThread", providerThreadId != null),
                DiagField.flag("duplicate", ingest.duplicate),
                DiagField.flag("sim", subscriptionId != null),
            )
            // Duplicate = a concurrent catch-up import committed this provider
            // row first. The import sees the row as post-watermark (it just
            // arrived) and notifies it; notifying here too would double-post.
            if (ingest.duplicate) return
            incomingMessageRouter.route(entity)
        }

        private companion object {
            const val TAG = "IncomingSmsPipeline"
        }
    }

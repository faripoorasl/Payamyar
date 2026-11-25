package app.clearsms.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.clearsms.domain.model.Category
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The mark-all-read input (fa fork, fa.6): [MessageDao.unreadThreadIds]
 * reports every thread that still holds a live, non-archived unread
 * message - and only those. Read threads, archived threads and binned
 * messages stay out; an OLD unread message under a newer read one keeps
 * its thread IN (the badge is a subset of this, and the one-tap action
 * reads "clear every unread thing I have"). After the matching
 * [MessageDao.setReadForThreads] write, the list must be empty.
 */
@RunWith(RobolectricTestRunner::class)
class UnreadThreadIdsDaoTest {
    private lateinit var db: ClearSmsDatabase
    private lateinit var dao: MessageDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room
                .inMemoryDatabaseBuilder(context, ClearSmsDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        dao = db.messageDao()
    }

    @After
    fun tearDown() = db.close()

    private fun message(
        id: Long,
        timestamp: Long,
        threadId: Long = 1L,
        read: Boolean = true,
        archived: Boolean = false,
        deletedAt: Long? = null,
        category: Category = Category.PERSONAL,
    ) = MessageEntity(
        id = id,
        threadId = threadId,
        sender = "sender-$threadId",
        normalizedSender = "sender-$threadId",
        body = "body $id",
        timestamp = timestamp,
        dateSent = null,
        isRead = read,
        isArchived = archived,
        deletedAt = deletedAt,
        category = category,
    )

    @Test
    fun `unread live non-archived threads are reported - and only those`(): Unit =
        runBlocking {
            dao.insertAll(
                listOf(
                    // The plain case: an unread message in a live thread.
                    message(id = 1, timestamp = 1_000L, threadId = 1, read = false),
                    // Fully read thread: never part of mark-all-read.
                    message(id = 2, timestamp = 2_000L, threadId = 2),
                    // OLD unread under a NEWER read one: the representative is
                    // read (no badge), the thread still has an unread message,
                    // so the one-tap action includes it.
                    message(id = 3, timestamp = 3_000L, threadId = 3, read = false),
                    message(id = 4, timestamp = 4_000L, threadId = 3, read = true),
                    // Archived unread: outside the inbox, outside the action.
                    message(id = 5, timestamp = 5_000L, threadId = 4, read = false, archived = true),
                    // Binned unread: a deleted message represents nothing.
                    message(id = 6, timestamp = 6_000L, threadId = 5, read = false, deletedAt = 9_000L),
                ),
            )

            assertThat(dao.unreadThreadIds()).containsExactly(1L, 3L)
        }

    @Test
    fun `after marking the reported threads read the list is empty`(): Unit =
        runBlocking {
            dao.insertAll(
                listOf(
                    message(id = 1, timestamp = 1_000L, threadId = 1, read = false),
                    message(id = 2, timestamp = 2_000L, threadId = 2, read = false),
                    message(id = 3, timestamp = 3_000L, threadId = 3, read = true),
                ),
            )
            assertThat(dao.unreadThreadIds()).containsExactly(1L, 2L)

            // What InboxViewModel.markAllRead does with the ids.
            dao.setReadForThreads(dao.unreadThreadIds(), true)

            assertThat(dao.unreadThreadIds()).isEmpty()
        }
}

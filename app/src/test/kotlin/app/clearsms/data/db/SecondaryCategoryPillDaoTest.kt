package app.clearsms.data.db

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.clearsms.domain.model.Category
import app.clearsms.domain.model.SubCategory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The fa.7 Ads-pill membership: a MIXED body (bill + marketing block) is
 * stored with category = IMPORTANT and secondaryCategory = PROMOTIONAL,
 * and EVERY pill query must treat the secondary category as membership -
 * the same row answers both pills - while pure rows stay where they were.
 */
@RunWith(RobolectricTestRunner::class)
class SecondaryCategoryPillDaoTest {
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
        threadId: Long,
        category: Category,
        secondaryCategory: Category? = null,
        subCategory: SubCategory? = null,
    ) = MessageEntity(
        id = id,
        threadId = threadId,
        sender = "sender-$threadId",
        normalizedSender = "sender-$threadId",
        body = "body $id",
        timestamp = timestamp,
        dateSent = null,
        isRead = false,
        category = category,
        subCategory = subCategory,
        secondaryCategory = secondaryCategory,
    )

    private fun <T : Any> firstPage(source: PagingSource<Int, T>): List<T> =
        runBlocking {
            val result =
                source.load(
                    PagingSource.LoadParams.Refresh(key = null, loadSize = 500, placeholdersEnabled = false),
                )
            (result as PagingSource.LoadResult.Page).data
        }

    @Test
    fun `mixed row answers both the Important and the Ads pill`(): Unit =
        runBlocking {
            dao.insertAll(
                listOf(
                    // MIXED: bill with a marketing block - both pills.
                    message(
                        id = 1,
                        timestamp = 1_000L,
                        threadId = 1,
                        category = Category.IMPORTANT,
                        secondaryCategory = Category.PROMOTIONAL,
                        subCategory = SubCategory.BILL,
                    ),
                    // PURE ad - Ads pill only.
                    message(
                        id = 2,
                        timestamp = 2_000L,
                        threadId = 2,
                        category = Category.PROMOTIONAL,
                        subCategory = SubCategory.OFFER,
                    ),
                    // PURE bill - Important only.
                    message(
                        id = 3,
                        timestamp = 3_000L,
                        threadId = 3,
                        category = Category.IMPORTANT,
                        subCategory = SubCategory.BILL,
                    ),
                ),
            )

            val adsPill = dao.observeInbox(Category.PROMOTIONAL, unreadOnly = false).first()
            assertThat(adsPill.map { it.id }).containsExactly(1L, 2L)

            val importantPill = dao.observeInbox(Category.IMPORTANT, unreadOnly = false).first()
            assertThat(importantPill.map { it.id }).containsExactly(1L, 3L)

            // The paged variant (both sort keys) honours the same membership.
            val pagedAds = firstPage(dao.pagingInbox(Category.PROMOTIONAL, unreadOnly = false))
            assertThat(pagedAds.map { it.message.id }).containsExactly(2L, 1L)
        }

    @Test
    fun `select-all thread ids follow the same membership`(): Unit =
        runBlocking {
            dao.insertAll(
                listOf(
                    message(
                        id = 1,
                        timestamp = 1_000L,
                        threadId = 1,
                        category = Category.IMPORTANT,
                        secondaryCategory = Category.PROMOTIONAL,
                    ),
                    message(
                        id = 2,
                        timestamp = 2_000L,
                        threadId = 2,
                        category = Category.PROMOTIONAL,
                    ),
                    message(
                        id = 3,
                        timestamp = 3_000L,
                        threadId = 3,
                        category = Category.IMPORTANT,
                    ),
                ),
            )

            assertThat(dao.inboxThreadIds(Category.PROMOTIONAL, unreadOnly = false))
                .containsExactly(1L, 2L)
            assertThat(dao.inboxThreadIds(Category.IMPORTANT, unreadOnly = false))
                .containsExactly(1L, 3L)
        }
}

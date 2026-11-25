package app.clearsms.data.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * The restore read budget: [BoundedInputStream] passes a normal backup
 * through untouched and refuses to deliver a single byte past the budget,
 * whatever pattern of reads the parser uses.
 */
class BackupLimitsTest {
    @Test
    fun `a stream under the budget arrives byte for byte`() {
        val bytes = ByteArray(1_000) { ('a' + (it % 26)).code.toByte() }
        val out =
            BoundedInputStream(ByteArrayInputStream(bytes), maxBytes = 10_000).use { bounded ->
                bounded.readBytes()
            }

        assertThat(out).isEqualTo(bytes)
    }

    @Test
    fun `reading past the budget throws and names the budget`() {
        val bounded = BoundedInputStream(ByteArrayInputStream(ByteArray(1_000)), maxBytes = 500)

        // Two 300-byte reads: the first fits, the second crosses the line.
        val first = bounded.read(ByteArray(300), 0, 300)
        assertThat(first).isEqualTo(300)

        val e =
            assertThrows(BackupTooLargeException::class.java) {
                bounded.read(ByteArray(300), 0, 300)
            }
        assertThat(e.maxBytes).isEqualTo(500)
    }

    @Test
    fun `single byte reads accumulate across calls`() {
        val bounded = BoundedInputStream(EndlessBytes(), maxBytes = 64)

        for (i in 0 until 64) assertThat(bounded.read()).isNotEqualTo(-1)

        assertThrows(BackupTooLargeException::class.java) { bounded.read() }
    }

    @Test
    fun `end of stream never counts toward the budget`() {
        val bounded = BoundedInputStream(ByteArrayInputStream(ByteArray(0)), maxBytes = 10)

        assertThat(bounded.read()).isEqualTo(-1)
        assertThat(bounded.read()).isEqualTo(-1)
    }

    /** An InputStream that never ends and never fails: the worst-case pick. */
    private class EndlessBytes : InputStream() {
        override fun read(): Int = '{'.code
    }
}

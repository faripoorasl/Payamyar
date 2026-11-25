package app.clearsms.data.backup

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Caps how many bytes a restore may read from the picked backup file.
 *
 * WHY: both restore paths ([BackupManager.importFrom] and
 * [SettingsBackupManager.importFrom]) hand the whole stream to
 * kotlinx.serialization's `decodeFromStream`, which buffers the document
 * in memory. The file comes from the system picker and the user controls
 * it, so this is not an attack path - but a mis-selected file (a movie
 * renamed to .json, a truncated download, a disk gone bad) would
 * otherwise be read to completion before the parser fails, and a multi-
 * gigabyte pick could exhaust memory mid-restore. The guard is a
 * [FilterInputStream] that throws [BackupTooLargeException] the moment
 * the budget is exceeded; the restore paths already translate every
 * decode failure into a clean "not a valid backup file" message, so the
 * user sees the ordinary restore error instead of an OOM crash.
 */
internal class BackupTooLargeException(
    val maxBytes: Long,
) : IOException("backup file exceeds the $maxBytes byte restore budget")

/**
 * Pass-through stream that refuses to deliver more than [maxBytes] bytes
 * of payload. Small enough that the constants stay honest: the settings
 * document is a few kilobytes, the database backup grows with the message
 * history, so the settings budget is generous at 8 MB and the database
 * budget at 256 MB is roughly an order of magnitude above the largest
 * realistic corpus (a million short messages).
 */
internal class BoundedInputStream(
    input: InputStream,
    private val maxBytes: Long,
) : FilterInputStream(input) {
    private var counted = 0L

    override fun read(): Int {
        // The single-byte form returns the BYTE VALUE (0..255), not a count
        // of bytes delivered - count at most one byte per call.
        val n = super.read()
        if (n >= 0) {
            counted += 1
            if (counted > maxBytes) throw BackupTooLargeException(maxBytes)
        }
        return n
    }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Int = count(super.read(b, off, len))

    private fun count(n: Int): Int {
        if (n > 0) {
            counted += n
            if (counted > maxBytes) throw BackupTooLargeException(maxBytes)
        }
        return n
    }

    companion object {
        const val MAX_DATABASE_BACKUP_BYTES: Long = 256L * 1024 * 1024
        const val MAX_SETTINGS_BACKUP_BYTES: Long = 8L * 1024 * 1024
    }
}

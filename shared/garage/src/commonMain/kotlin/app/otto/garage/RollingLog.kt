package app.otto.garage

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

interface LogParts {
    fun size(part: String): Long

    fun append(part: String, bytes: ByteArray)

    fun read(part: String): ByteArray?

    fun rename(part: String, to: String)

    fun delete(part: String)
}

class RollingLog(private val parts: LogParts, private val maxBytes: Long = MOST_BYTES, private val keep: Int = PARTS_KEPT) {
    private val lock = SynchronizedObject()

    fun append(line: String) = synchronized(lock) {
        val bytes = "$line\n".encodeToByteArray()
        if (parts.size(part(0)) + bytes.size > maxBytes) rollOver()
        parts.append(part(0), bytes)
    }

    fun oldestFirst(write: (ByteArray) -> Unit) = synchronized(lock) {
        (keep - 1 downTo 0).mapNotNull { parts.read(part(it)) }.forEach(write)
    }

    fun clear() = synchronized(lock) {
        (0 until keep).forEach { parts.delete(part(it)) }
    }

    private fun rollOver() {
        parts.delete(part(keep - 1))
        for (index in keep - 2 downTo 0) {
            if (parts.size(part(index)) > 0) parts.rename(part(index), part(index + 1))
        }
    }

    private fun part(index: Int) = if (index == 0) "$NAME.log" else "$NAME.$index.log"

    companion object {
        const val MOST_BYTES = 1_000_000L
        const val PARTS_KEPT = 3
        private const val NAME = "otto-debug"
    }
}

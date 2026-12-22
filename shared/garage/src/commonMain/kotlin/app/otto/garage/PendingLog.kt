package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

class PendingLog(private val now: () -> Instant = Clock.System::now, private val mostLines: Int = MOST_LINES) : DebugLog {
    private val lock = SynchronizedObject()
    private val lines = ArrayDeque<LogLine>()
    private var dropped = 0
    private var collecting = false

    override fun write(topic: LogTopic, message: String) {
        if (topic in LEFT_OUT) return
        synchronized(lock) {
            if (!collecting) return
            if (lines.size >= mostLines) {
                lines.removeFirst()
                dropped++
            }
            lines.addLast(LogLine(now(), topic, uploadable(message)))
        }
    }

    fun collect(on: Boolean) = synchronized(lock) {
        collecting = on
        if (!on) emptied()
    }

    fun clear() = synchronized(lock) { emptied() }

    fun take(id: String): LogBatch? = synchronized(lock) {
        if (lines.isEmpty()) return null
        LogBatch(id, lines.toList(), dropped).also { emptied() }
    }

    fun takeWithCrash(id: String, crash: List<LogLine>): LogBatch? = synchronized(lock) {
        if (!collecting) return null
        val kept = lines.toList().takeLast(mostLines - crash.size)
        LogBatch(id, kept + crash, dropped + lines.size - kept.size).also { emptied() }
    }

    private fun emptied() {
        lines.clear()
        dropped = 0
    }

    companion object {
        const val MOST_LINES = 1_500
        const val LINE_CHARS = 300
    }
}

private val LEFT_OUT = setOf(LogTopic.Voice, LogTopic.Nearby)

private const val VIN_SHOWN = 11

private val VIN = Regex("(?<![A-Z0-9.])(?=[0-9]*[A-HJ-NPR-Z])[A-HJ-NPR-Z0-9]{17}(?![A-Z0-9])", RegexOption.IGNORE_CASE)

internal fun uploadable(message: String): String {
    val masked = VIN.replace(message) { it.value.take(VIN_SHOWN) + "*".repeat(it.value.length - VIN_SHOWN) }.replace("\u0000", "\\0")
    return masked.take(PendingLog.LINE_CHARS).dropLastWhile(Char::isHighSurrogate)
}

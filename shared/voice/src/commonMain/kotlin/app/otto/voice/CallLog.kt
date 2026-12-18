package app.otto.voice

import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

data class LoggedLine(val at: Duration, val line: String)

class CallLog(private val out: VoiceLog, clock: TimeSource = TimeSource.Monotonic) : VoiceLog {
    private val started = clock.markNow()
    private val lock = SynchronizedObject()
    @Volatile private var kept: List<LoggedLine> = emptyList()

    override fun write(message: String) {
        out.write(message)
        record(message)
    }

    fun debugOnly(message: String) = out.write(message)

    fun record(message: String) {
        val at = started.elapsedNow()
        synchronized(lock) { if (kept.size < LINES) kept = kept + LoggedLine(at, message.take(LINE_CHARS)) }
    }

    fun lines(): List<LoggedLine> = kept

    companion object {
        const val LINES = 4_000
        const val LINE_CHARS = 500
    }
}

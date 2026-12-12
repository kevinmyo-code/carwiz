package app.otto.voice.gemini

import app.otto.voice.VoiceLog
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class TurnSocketMark(private val socket: Socket, private val clock: TimeSource, private val log: VoiceLog) {
    enum class Socket(val wire: String) {
        Warm("warm"),
        Fresh("fresh"),
    }

    private var heardAt: TimeMark? = null
    private var setUp = false

    fun heard() {
        heardAt = clock.markNow()
        if (setUp) write(Duration.ZERO)
    }

    fun setUp() {
        setUp = true
        heardAt?.let { write(it.elapsedNow()) }
    }

    private fun write(waited: Duration) = log.write("stt_turn socket=${socket.wire} set_up_wait_ms=${waited.inWholeMilliseconds}")
}

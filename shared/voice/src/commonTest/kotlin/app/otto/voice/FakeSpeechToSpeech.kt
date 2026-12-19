package app.otto.voice

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeSpeechToSpeech(private val clock: TestClock, private vararg val script: Pair<Long, LiveEvent>, private val endsAtMs: Long? = null) : SpeechToSpeech {
    data class Sent(val atMs: Long, val what: String)

    val setups = mutableListOf<LiveSetup>()
    val sent = mutableListOf<Sent>()
    val answers = mutableListOf<Pair<String, ToolReply>>()
    var closes = 0
        private set

    fun said(what: String): List<Long> = sent.filter { it.what == what }.map { it.atMs }

    fun notes(): List<String> = sent.map { it.what }.filter { it.startsWith(NOTE) }.map { it.removePrefix(NOTE) }

    fun asks(): List<String> = sent.map { it.what }.filter { it.startsWith(ASK) }.map { it.removePrefix(ASK) }

    override fun open(setup: LiveSetup): LiveConnection {
        setups += setup
        return Connection()
    }

    private inner class Connection : LiveConnection {
        override val events: Flow<LiveEvent> = flow {
            for ((atMs, event) in script) {
                delay(atMs - clock.nowMs)
                emit(event)
            }
            endsAtMs?.let { delay(it - clock.nowMs) } ?: awaitCancellation()
        }

        override fun userStarted() = send(START)

        override fun heard(window: AudioWindow) = send(AUDIO)

        override fun userFinished() = send(FINISH)

        override fun note(text: String) = send(NOTE + text)

        override fun ask(text: String, photo: Photo?) = send(ASK + text)

        override fun answer(call: LiveEvent.ToolCall, reply: ToolReply) {
            answers += call.id to reply
        }

        override fun close() {
            closes++
        }

        private fun send(what: String) {
            sent += Sent(clock.nowMs, what)
        }
    }

    companion object {
        const val START = "activity_start"
        const val AUDIO = "audio"
        const val FINISH = "activity_end"
        private const val NOTE = "note:"
        private const val ASK = "ask:"
    }
}

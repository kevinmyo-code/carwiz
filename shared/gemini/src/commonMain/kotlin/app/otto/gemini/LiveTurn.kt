package app.otto.gemini

import app.otto.voice.DailyLimitReached
import app.otto.voice.Pcm16
import app.otto.voice.SpeechToTextStep
import app.otto.voice.VoiceLog
import kotlin.concurrent.Volatile
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CompletableDeferred

class LiveTurn(
    sockets: LiveSockets,
    private val mark: TurnSocketMark,
    private val log: VoiceLog,
    private val heardSoFar: (String) -> Unit,
) : LiveListener {
    private val ready = CompletableDeferred<Unit>()
    private val words = CompletableDeferred<String>()
    private val lock = SynchronizedObject()
    private var unsent = ByteArray(0)
    private val finals = StringBuilder()
    private var interim = ""
    private var interimSeen = false
    private var interimsAfterEnd = 0
    private var steps: (SpeechToTextStep) -> Unit = {}
    private var soFar: (String) -> Unit = {}
    private var setUp = false
    private var ending = false

    @Volatile
    var broken = false
        private set

    @Volatile
    var heard = false
        private set

    val failedToOpen: Boolean get() = synchronized(lock) { broken && !setUp }

    @Volatile
    var limitReached: DailyLimitReached? = null
        private set

    private lateinit var socket: LiveSocket

    init {
        synchronized(lock) {
            socket = sockets.open(this)
            send(LiveTranscribeWire.setup())
        }
    }

    suspend fun awaitReady() = ready.await()

    suspend fun awaitSettled() = ready.join()

    fun hear(pcm: ShortArray) = synchronized(lock) {
        if (broken) return@synchronized
        unsent += Pcm16.littleEndian(pcm)
        when {
            !heard -> firstAudio()
            setUp && !ending -> sendAudio(all = false)
        }
    }

    suspend fun finish(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
        synchronized(lock) {
            this.steps = steps
            this.soFar = soFar
            ending = true
            if (setUp && heard) end()
        }
        return try {
            words.await()
        } finally {
            socket.close()
        }
    }

    fun close() = synchronized(lock) {
        broken = true
        socket.close()
    }

    override fun heard(text: String) = synchronized(lock) {
        if (broken) return@synchronized
        when (val message = LiveTranscribeWire.parse(text)) {
            LiveMessage.SetupComplete -> setUpDone()
            is LiveMessage.Words -> took(message)
            is LiveMessage.Refused -> fail(message.reason)
            is LiveMessage.Unreadable -> unreadable(message.kind, text.length)
        }
    }

    override fun closed(code: Int) = synchronized(lock) {
        if (!words.isCompleted) fail(LiveTranscribeWire.closeReason(code))
    }

    override fun refused(failure: Exception) = synchronized(lock) {
        if (!words.isCompleted) fail(failure)
    }

    private fun setUpDone() {
        setUp = true
        mark.setUp()
        if (heard) begin()
        ready.complete(Unit)
    }

    private fun firstAudio() {
        heard = true
        mark.heard()
        if (setUp) begin()
    }

    private fun begin() {
        send(LiveTranscribeWire.activityStart())
        if (ending) end() else sendAudio(all = false)
    }

    private fun end() {
        sendAudio(all = true)
        send(LiveTranscribeWire.activityEnd())
        if (!broken) steps(SpeechToTextStep.EndSent)
    }

    private fun took(message: LiveMessage.Words) {
        if (ending) traced(message)
        message.final?.let {
            finals.append(it)
            interim = ""
        }
        message.interim?.let {
            interim = it
            interimSeen = true
        }
        if (!ending) {
            tidy("$finals$interim").takeIf { it.isNotEmpty() }?.let(heardSoFar)
        } else if (message.complete && (finals.isNotEmpty() || !interimSeen)) {
            val text = tidy(finals.toString())
            if (words.complete(text)) steps(SpeechToTextStep.Final(text.length))
        } else if (message.final != null || message.interim != null) {
            tidy("$finals$interim").takeIf { it.isNotEmpty() }?.let(soFar)
        }
    }

    private fun traced(message: LiveMessage.Words) {
        message.interim?.let { steps(SpeechToTextStep.Interim(++interimsAfterEnd)) }
        message.final?.let { steps(SpeechToTextStep.FinalPiece(it.length)) }
    }

    private fun unreadable(kind: String, chars: Int) {
        log.write("stt_unreadable kind=$kind chars=$chars")
        fail("unreadable_message")
    }

    private fun sendAudio(all: Boolean) {
        val bytes = unsent
        var at = 0
        while (bytes.size - at >= LiveTranscribeWire.SEND_BYTES || (all && at < bytes.size)) {
            val until = minOf(at + LiveTranscribeWire.SEND_BYTES, bytes.size)
            send(LiveTranscribeWire.audio(bytes.copyOfRange(at, until)))
            at = until
        }
        unsent = bytes.copyOfRange(at, bytes.size)
    }

    private fun send(message: String) {
        if (!broken && !socket.send(message)) fail("send_refused")
    }

    private fun fail(reason: String) = fail(GeminiFailed("${GeminiRefusal.SPEECH_TO_TEXT} refused: $reason"))

    private fun fail(failure: Exception) {
        broken = true
        if (failure is DailyLimitReached) limitReached = failure
        ready.completeExceptionally(failure)
        words.completeExceptionally(failure)
        socket.close()
    }

    private companion object {
        val SPACES = Regex("\\s+")

        fun tidy(text: String) = text.replace(SPACES, " ").trim()
    }
}

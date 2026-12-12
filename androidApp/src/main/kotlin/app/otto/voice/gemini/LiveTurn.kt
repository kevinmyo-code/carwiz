package app.otto.voice.gemini

import app.otto.voice.SpeechToTextStep
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CompletableDeferred

class LiveTurn(sockets: LiveSockets, private val mark: TurnSocketMark, private val heardSoFar: (String) -> Unit) : LiveListener {
    private val ready = CompletableDeferred<Unit>()
    private val words = CompletableDeferred<String>()
    private val unsent = ByteArrayOutputStream()
    private val finals = StringBuilder()
    private var interim = ""
    private var interimSeen = false
    private var interimsAfterEnd = 0
    private var steps: (SpeechToTextStep) -> Unit = {}
    private var setUp = false
    private var ending = false

    @Volatile
    var broken = false
        private set

    @Volatile
    var heard = false
        private set

    val failedToOpen: Boolean get() = synchronized(this) { broken && !setUp }

    private val socket: LiveSocket

    init {
        synchronized(this) {
            socket = sockets.open(this)
            send(LiveTranscribeWire.setup())
        }
    }

    suspend fun awaitReady() = ready.await()

    suspend fun awaitSettled() = ready.join()

    fun hear(pcm: ShortArray) = synchronized(this) {
        if (broken) return@synchronized
        unsent.write(littleEndian(pcm))
        when {
            !heard -> firstAudio()
            setUp && !ending -> sendAudio(all = false)
        }
    }

    suspend fun finish(steps: (SpeechToTextStep) -> Unit): String {
        synchronized(this) {
            this.steps = steps
            ending = true
            if (setUp && heard) end()
        }
        return try {
            words.await()
        } finally {
            socket.close()
        }
    }

    fun close() = synchronized(this) {
        broken = true
        socket.close()
    }

    override fun heard(text: String) = synchronized(this) {
        if (broken) return@synchronized
        when (val message = LiveTranscribeWire.parse(text)) {
            null -> Unit
            LiveMessage.SetupComplete -> setUpDone()
            is LiveMessage.Words -> took(message)
            is LiveMessage.Refused -> fail(message.reason)
        }
    }

    override fun closed(code: Int) = synchronized(this) {
        if (!words.isCompleted) fail(LiveTranscribeWire.closeReason(code))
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
        }
    }

    private fun traced(message: LiveMessage.Words) {
        message.interim?.let { steps(SpeechToTextStep.Interim(++interimsAfterEnd)) }
        message.final?.let { steps(SpeechToTextStep.FinalPiece(it.length)) }
    }

    private fun sendAudio(all: Boolean) {
        val bytes = unsent.toByteArray()
        var at = 0
        while (bytes.size - at >= LiveTranscribeWire.SEND_BYTES || (all && at < bytes.size)) {
            val until = minOf(at + LiveTranscribeWire.SEND_BYTES, bytes.size)
            send(LiveTranscribeWire.audio(bytes.copyOfRange(at, until)))
            at = until
        }
        unsent.reset()
        unsent.write(bytes, at, bytes.size - at)
    }

    private fun send(message: String) {
        if (!broken && !socket.send(message)) fail("send_refused")
    }

    private fun fail(reason: String) {
        broken = true
        val failure = GeminiFailed("speech to text refused: $reason")
        ready.completeExceptionally(failure)
        words.completeExceptionally(failure)
        socket.close()
    }

    private companion object {
        val SPACES = Regex("\\s+")

        fun tidy(text: String) = text.replace(SPACES, " ").trim()

        fun littleEndian(pcm: ShortArray): ByteArray {
            val buffer = ByteBuffer.allocate(pcm.size * Short.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            buffer.asShortBuffer().put(pcm)
            return buffer.array()
        }
    }
}

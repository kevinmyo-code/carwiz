package app.otto.cartesia

import app.otto.voice.ExpectedWords
import app.otto.voice.Pcm16
import app.otto.voice.SpeechToTextStep
import app.otto.voice.VoiceLog
import kotlin.concurrent.Volatile
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class InkTurn(
    private val sockets: CartesiaSockets,
    tokens: CartesiaTokens,
    scope: CoroutineScope,
    expected: () -> ExpectedWords,
    private val log: VoiceLog,
    private val heardSoFar: (String) -> Unit,
) : SocketListener {
    private val ready = CompletableDeferred<Unit>()
    private val words = CompletableDeferred<String>()
    private val lock = SynchronizedObject()
    private val unsent = mutableListOf<ByteArray>()
    private val finals = StringBuilder()
    private var interim = ""
    private var interimsAfterEnd = 0
    private var steps: (SpeechToTextStep) -> Unit = {}
    private var soFar: (String) -> Unit = {}
    private var socket: CartesiaSocket? = null
    private var ending = false
    private var finalizing = false
    private var flushesOwed = 0
    private var windowsSinceFlush: Int? = null

    @Volatile
    private var listening: ExpectedWords? = null

    @Volatile
    var broken = false
        private set

    @Volatile
    var heard = false
        private set

    init {
        scope.launch {
            val (token, words) = try {
                tokens.current() to expected()
            } catch (cut: CancellationException) {
                throw cut
            } catch (failure: Exception) {
                synchronized(lock) { fail(failure) }
                return@launch
            }
            listening = words
            synchronized(lock) { if (!broken) connect(token, words) }
        }
    }

    suspend fun awaitReady() = ready.await()

    fun listensFor(words: ExpectedWords) = !ready.isCompleted || listening == words

    suspend fun awaitSettled() = ready.join()

    fun hear(pcm: ShortArray) = synchronized(lock) {
        if (broken) return@synchronized
        heard = true
        windowsSinceFlush = windowsSinceFlush?.inc()
        val bytes = Pcm16.littleEndian(pcm)
        val open = socket
        if (open == null) unsent += bytes else if (!open.sendBytes(bytes)) fail("send_refused")
    }

    fun flush() {
        synchronized(lock) {
            val open = socket
            if (broken || ending || open == null) return
            if (!open.sendText(InkWire.FINALIZE)) return fail("send_refused")
            flushesOwed++
            windowsSinceFlush = 0
            log.write("stt_flush sent")
        }
    }

    fun heardMore() = synchronized(lock) { windowsSinceFlush = null }

    suspend fun finish(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
        synchronized(lock) {
            this.steps = steps
            this.soFar = soFar
            ending = true
            when {
                !flushHeardItAll() -> socket?.let(::finalize)
                flushesOwed == 0 -> endOnTheFlush()
            }
        }
        return try {
            words.await()
        } finally {
            close()
        }
    }

    fun close() = synchronized(lock) {
        broken = true
        socket?.close()
    }

    override fun opened() = synchronized(lock) {
        if (!broken) ready.complete(Unit)
    }

    override fun heard(text: String) = synchronized(lock) {
        if (broken) return@synchronized
        when (val message = InkWire.parse(text)) {
            is InkMessage.Transcript -> took(message)
            InkMessage.FlushDone -> when {
                flushesOwed > 0 -> {
                    flushesOwed--
                    log.write("stt_flush answered")
                    if (ending && !finalizing && flushesOwed == 0) endOnTheFlush()
                }
                ending -> flushed()
            }
            InkMessage.Done -> fail("done_before_final")
            is InkMessage.Refused -> fail(CartesiaFailed("${CartesiaWire.SPEECH_TO_TEXT} refused: ${message.reason}", message.status))
            is InkMessage.Unreadable -> {
                log.write("stt_unreadable kind=${message.kind} chars=${text.length}")
                fail("unreadable_message")
            }
        }
    }

    override fun closed(code: Int) = synchronized(lock) {
        if (!words.isCompleted) fail(CartesiaFailed.closed(CartesiaWire.SPEECH_TO_TEXT, code))
    }

    override fun failed(failure: Exception) = synchronized(lock) {
        if (!words.isCompleted) fail(failure)
    }

    private fun connect(token: String, words: ExpectedWords) {
        val opened = sockets.open(CartesiaWire.speechToTextUrl(token, words), this)
        socket = opened
        unsent.forEach { if (!opened.sendBytes(it)) return fail("send_refused") }
        unsent.clear()
        if (ending) finalize(opened)
    }

    private fun flushHeardItAll() = windowsSinceFlush.let { it != null && it <= WINDOWS_TOO_SHORT_FOR_A_WORD }

    private fun endOnTheFlush() {
        if (finals.isBlank() || interim.isNotEmpty()) socket?.let(::finalize) else flushed()
    }

    private fun finalize(open: CartesiaSocket) {
        finalizing = true
        if (!open.sendText(InkWire.FINALIZE)) return fail("send_refused")
        steps(SpeechToTextStep.EndSent)
    }

    private fun took(message: InkMessage.Transcript) {
        if (ending) {
            steps(if (message.final) SpeechToTextStep.FinalPiece(message.text.length) else SpeechToTextStep.Interim(++interimsAfterEnd))
        }
        if (message.final) {
            finals.append(message.text)
            interim = ""
        } else {
            interim = message.text
        }
        tidy("$finals$interim").takeIf { it.isNotEmpty() }?.let(if (ending) soFar else heardSoFar)
    }

    private fun flushed() {
        val text = tidy(finals.toString())
        if (words.complete(text)) steps(SpeechToTextStep.Final(text.length))
    }

    private fun fail(reason: String) = fail(CartesiaFailed("${CartesiaWire.SPEECH_TO_TEXT} refused: $reason"))

    private fun fail(failure: Exception) {
        val checked = CartesiaAccount.checked(failure)
        broken = true
        ready.completeExceptionally(checked)
        words.completeExceptionally(checked)
        socket?.close()
    }

    companion object {
        const val WINDOWS_TOO_SHORT_FOR_A_WORD = 10
        private val SPACES = Regex("\\s+")

        private fun tidy(text: String) = text.replace(SPACES, " ").trim()
    }
}

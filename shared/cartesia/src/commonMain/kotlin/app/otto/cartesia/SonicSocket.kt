package app.otto.cartesia

import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import kotlin.concurrent.Volatile
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel

class SonicSocket(sockets: CartesiaSockets, token: String, private val log: VoiceLog) : SocketListener {
    private val ready = CompletableDeferred<Unit>()
    private val lock = SynchronizedObject()
    private val contexts = mutableMapOf<String, Channel<SonicMessage>>()
    private var next = 0
    private lateinit var socket: CartesiaSocket

    @Volatile
    var broken = false
        private set

    init {
        synchronized(lock) { socket = sockets.open(CartesiaWire.textToSpeechUrl(token), this) }
    }

    suspend fun awaitReady() = ready.await()

    fun start(sentence: String, tone: Tone, speaker: SonicSpeaker): Pair<String, ReceiveChannel<SonicMessage>> = synchronized(lock) {
        val (context, replies) = open()
        send(context) { SonicWire.generation(context, sentence, tone, speaker) }
        context to replies
    }

    fun open(): Pair<String, ReceiveChannel<SonicMessage>> = synchronized(lock) {
        val context = "otto-${next++}"
        val replies = Channel<SonicMessage>(Channel.UNLIMITED)
        contexts[context] = replies
        context to replies
    }

    fun write(context: String, piece: String, tone: Tone, speaker: SonicSpeaker, more: Boolean, first: Boolean) = synchronized(lock) {
        send(context) { SonicWire.written(context, piece, tone, speaker, more, first) }
    }

    private fun send(context: String, request: () -> String) {
        if (broken || !socket.sendText(request())) {
            contexts.remove(context)
            throw CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} refused: send_refused")
        }
    }

    fun stop(context: String, finished: Boolean) = synchronized(lock) {
        contexts.remove(context)?.close()
        if (!finished && !broken) socket.sendText(SonicWire.cancel(context))
    }

    fun close() = synchronized(lock) {
        broken = true
        socket.close()
    }

    override fun opened() {
        ready.complete(Unit)
    }

    override fun heard(text: String) = synchronized(lock) {
        when (val message = SonicWire.parse(text)) {
            is SonicMessage.Unreadable -> {
                log.write("tts_unreadable kind=${message.kind} chars=${text.length}")
                fail(CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} refused: unreadable_message"))
            }
            is SonicMessage.Refused -> if (message.context == null) fail(CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} refused: ${message.reason}", message.status)) else contexts[message.context]?.trySend(message)
            else -> message.context?.let { contexts[it]?.trySend(message) }
        }
        Unit
    }

    override fun closed(code: Int) = synchronized(lock) { fail(CartesiaFailed.closed(CartesiaWire.TEXT_TO_SPEECH, code)) }

    override fun failed(failure: Exception) = synchronized(lock) { fail(failure) }

    private fun fail(failure: Exception) {
        val checked = CartesiaAccount.checked(failure)
        broken = true
        ready.completeExceptionally(checked)
        contexts.values.forEach { it.close(checked) }
        contexts.clear()
        socket.close()
    }
}

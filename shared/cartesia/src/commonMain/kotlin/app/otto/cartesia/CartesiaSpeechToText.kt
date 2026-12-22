package app.otto.cartesia

import app.otto.voice.AudioWindow
import app.otto.voice.ExpectedWords
import app.otto.voice.SpeechToText
import app.otto.voice.SpeechToTextStep
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class CartesiaSpeechToText(
    private val sockets: CartesiaSockets,
    private val tokens: CartesiaTokens,
    private val scope: CoroutineScope,
    private val log: VoiceLog,
) : SpeechToText {
    private val partials = MutableSharedFlow<String>(extraBufferCapacity = PARTIALS_HELD, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val heardSoFar: Flow<String> = partials.asSharedFlow()
    private val lock = SynchronizedObject()
    private var turn: InkTurn? = null
    private var expected: () -> ExpectedWords = { ExpectedWords.None }

    override fun listenFor(words: () -> ExpectedWords) = synchronized(lock) { expected = words }

    override suspend fun warmUp() {
        synchronized(lock) { usable() ?: open() }.awaitReady()
    }

    override suspend fun awaitSetUp() {
        synchronized(lock) { turn }?.awaitSettled()
    }

    override fun send(window: AudioWindow) = synchronized(lock) { (usable() ?: open()).hear(window.pcm) }

    override fun flushHeard() {
        synchronized(lock) { turn?.takeIf { it.heard } }?.flush()
    }

    override fun heardMore() {
        synchronized(lock) { turn }?.heardMore()
    }

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
        val finishing = synchronized(lock) {
            val heard = turn?.takeIf { it.heard } ?: return ""
            open()
            heard
        }
        return finishing.finish(soFar, steps)
    }

    override fun close() = synchronized(lock) {
        turn?.close()
        turn = null
    }

    private fun usable(): InkTurn? {
        val current = turn ?: return null
        if (current.heard) return current
        if (!current.broken && current.listensFor(expected())) return current
        log.write("stt_warm replaced reason=${if (current.broken) "closed" else "new_words"}")
        current.close()
        return null
    }

    private fun open(): InkTurn = InkTurn(sockets, tokens, scope, expected, log) { partials.tryEmit(it) }.also { turn = it }

    private companion object {
        const val PARTIALS_HELD = 16
    }
}

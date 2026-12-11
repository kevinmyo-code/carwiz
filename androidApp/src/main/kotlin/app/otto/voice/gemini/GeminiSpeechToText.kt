package app.otto.voice.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.SpeechToText
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class GeminiSpeechToText(private val sockets: LiveSockets) : SpeechToText {
    private val partials = MutableSharedFlow<String>(extraBufferCapacity = PARTIALS_HELD, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val heardSoFar: Flow<String> = partials.asSharedFlow()
    private var turn: LiveTurn? = null

    override suspend fun warmUp() {
        val current = synchronized(this) { turn ?: open() }
        if (!current.broken) current.awaitReady()
    }

    override suspend fun awaitSetUp() {
        synchronized(this) { turn }?.awaitSettled()
    }

    override fun send(window: AudioWindow) = synchronized(this) { turn ?: open() }.hear(window.pcm)

    override suspend fun finishTurn(): String {
        val ending = synchronized(this) { turn.also { turn = null } }
        return checkNotNull(ending) { "a turn ended before any audio reached speech to text" }.finish()
    }

    override fun close() = synchronized(this) {
        turn?.close()
        turn = null
    }

    private fun open(): LiveTurn = LiveTurn(sockets) { partials.tryEmit(it) }.also { turn = it }

    private companion object {
        const val PARTIALS_HELD = 16
    }
}

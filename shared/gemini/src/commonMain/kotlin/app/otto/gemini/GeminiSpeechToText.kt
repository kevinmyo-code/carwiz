package app.otto.gemini

import app.otto.gemini.TurnSocketMark.Socket
import app.otto.voice.AudioWindow
import app.otto.voice.SpeechToText
import app.otto.voice.SpeechToTextStep
import app.otto.voice.VoiceLog
import kotlin.time.TimeSource
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class GeminiSpeechToText(
    private val sockets: LiveSockets,
    private val scope: CoroutineScope,
    private val clock: TimeSource,
    private val log: VoiceLog,
) : SpeechToText {
    private val partials = MutableSharedFlow<String>(extraBufferCapacity = PARTIALS_HELD, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val heardSoFar: Flow<String> = partials.asSharedFlow()
    private val lock = SynchronizedObject()
    private var turn: LiveTurn? = null
    private val ending = mutableSetOf<LiveTurn>()
    private var rewarm: Job? = null
    private var failedWarmOpens = 0

    override suspend fun warmUp() {
        val current = synchronized(lock) { usable() ?: open(Socket.Warm) }
        current.limitReached?.let { throw it }
        if (!current.broken) current.awaitReady()
    }

    override suspend fun awaitSetUp() {
        synchronized(lock) { turn }?.awaitSettled()
    }

    override fun send(window: AudioWindow) = synchronized(lock) { (usable() ?: open(Socket.Fresh)).hear(window.pcm) }

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
        val finishing = synchronized(lock) {
            val heard = turn?.takeIf { it.heard } ?: return turn?.limitReached?.let { throw it } ?: ""
            turn = null
            ending += heard
            warmIfRoom()
            heard
        }
        return try {
            finishing.finish(soFar, steps)
        } finally {
            synchronized(lock) {
                ending -= finishing
                warmIfRoom()
            }
        }
    }

    override fun close() = synchronized(lock) {
        rewarm?.cancel()
        turn?.close()
        turn = null
    }

    private fun usable(): LiveTurn? {
        val current = turn ?: return null
        if (current.heard || !current.broken) return current
        log.write("stt_warm replaced reason=closed")
        return null
    }

    private fun warmIfRoom() {
        if (turn == null && ending.size < RELAY_SOCKETS) open(Socket.Warm)
    }

    private fun open(socket: Socket): LiveTurn {
        val opened = LiveTurn(sockets, TurnSocketMark(socket, clock, log), log) { partials.tryEmit(it) }
        turn = opened
        if (socket == Socket.Warm) rewarmLater(opened)
        return opened
    }

    private fun rewarmLater(warm: LiveTurn) {
        rewarm?.cancel()
        val backOff = LiveTranscribeWire.WARM_FOR * ((1 shl failedWarmOpens.coerceAtMost(MOST_BACK_OFF_DOUBLINGS)) - 1)
        rewarm = scope.launch {
            delay(LiveTranscribeWire.WARM_FOR)
            if (warm.failedToOpen) delay(backOff)
            replaceIdle(warm)
        }
    }

    private fun replaceIdle(idle: LiveTurn) = synchronized(lock) {
        if (turn !== idle || idle.heard) return@synchronized
        if (ending.isNotEmpty()) return@synchronized rewarmLater(idle)
        val failed = idle.failedToOpen
        failedWarmOpens = if (failed) failedWarmOpens + 1 else 0
        log.write("stt_warm replaced reason=${if (failed) "failed" else "idle"}")
        idle.close()
        open(Socket.Warm)
    }

    private companion object {
        const val PARTIALS_HELD = 16
        const val RELAY_SOCKETS = 2
        const val MOST_BACK_OFF_DOUBLINGS = 3
    }
}

package app.otto.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.LiveConnection
import app.otto.voice.LiveEvent
import app.otto.voice.LiveSetup
import app.otto.voice.Pcm16
import app.otto.voice.Pcm16Joiner
import app.otto.voice.Photo
import app.otto.voice.ToolReply
import app.otto.voice.VoiceLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

internal class GeminiLiveConnection(private val sockets: LiveSockets, private val setup: LiveSetup, private val log: VoiceLog) : LiveConnection {
    private val lock = SynchronizedObject()
    private val heard = Channel<LiveEvent>(Channel.UNLIMITED)
    override val events: Flow<LiveEvent> = heard.receiveAsFlow()
    private val queued = mutableListOf<String>()
    private var current: Line? = null
    private var handle: String? = null
    private var closed = false

    fun connect() = open(resumeFrom = null)

    override fun userStarted() = send(LiveTranscribeWire.activityStart())

    override fun heard(window: AudioWindow) = send(LiveTranscribeWire.audio(Pcm16.littleEndian(window.pcm)))

    override fun userFinished() = send(LiveTranscribeWire.activityEnd())

    override fun note(text: String) = send(LiveVoiceWire.note(text))

    override fun ask(text: String, photo: Photo?) = send(LiveVoiceWire.ask(text, photo))

    override fun answer(call: LiveEvent.ToolCall, reply: ToolReply) = send(LiveVoiceWire.answer(call, reply))

    override fun close() {
        val open = synchronized(lock) {
            closed = true
            current.also { current = null }
        }
        open?.socket?.close()
        heard.close()
    }

    private fun open(resumeFrom: String?) {
        log.write("live_voice_open model=${LiveVoiceWire.MODEL} resumed=${resumeFrom != null}")
        val line = Line()
        val socket = sockets.open(line)
        val replaced = synchronized(lock) {
            if (closed) return socket.close()
            current.also { current = line.attached(socket) }
        }
        replaced?.socket?.close()
        socket.send(LiveVoiceWire.setup(setup, resumeFrom))
    }

    private fun send(text: String) {
        synchronized(lock) {
            if (closed) return
            val line = current?.takeIf { it.ready }
            if (line == null) queued += text else line.socket?.send(text)
        }
    }

    private fun ready(line: Line) = synchronized(lock) {
        if (line !== current) return@synchronized
        line.ready = true
        queued.forEach { line.socket?.send(it) }
        queued.clear()
    }

    private fun lost(line: Line, failure: Exception) {
        val resume = synchronized(lock) {
            if (closed || line !== current) return
            handle.takeIf { line.ready }
        }
        if (resume == null) return failed(failure)
        log.write("live_voice_reconnect cause=${failure.message}")
        open(resume)
    }

    private fun failed(failure: Exception) {
        log.write("live_voice_failed cause=${failure.message}")
        heard.close(failure)
    }

    private inner class Line : LiveListener {
        private val audio = Pcm16Joiner()
        var socket: LiveSocket? = null
            private set
        var ready = false

        fun attached(opened: LiveSocket): Line = also { socket = opened }

        override fun heard(text: String) {
            val messages = try {
                LiveVoiceWire.parse(text, audio)
            } catch (unreadable: IllegalStateException) {
                return failed(unreadable)
            }
            messages.forEach(::follow)
        }

        override fun closed(code: Int) = lost(this, GeminiFailed("speech to speech closed: ${LiveTranscribeWire.closeReason(code)}", code))

        override fun refused(failure: Exception) = lost(this, failure)

        private fun follow(message: LiveVoiceMessage) {
            when (message) {
                LiveVoiceMessage.SetupComplete -> ready(this)
                is LiveVoiceMessage.Heard -> message.events.forEach { heard.trySend(it) }
                is LiveVoiceMessage.Resumable -> synchronized(lock) { handle = message.handle }
                LiveVoiceMessage.GoAway -> goAway(this)
                is LiveVoiceMessage.Refused -> failed(GeminiFailed("speech to speech refused: ${message.reason}"))
                is LiveVoiceMessage.Unreadable -> log.write("live_voice_unreadable kind=${message.kind}")
            }
        }
    }

    private fun goAway(line: Line) {
        val resume = synchronized(lock) { handle.takeIf { line === current && !closed } } ?: return log.write("live_voice_go_away resumable=false")
        log.write("live_voice_go_away resumable=true")
        open(resume)
    }
}

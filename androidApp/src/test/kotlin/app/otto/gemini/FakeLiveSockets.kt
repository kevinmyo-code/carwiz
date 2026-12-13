package app.otto.gemini

import kotlinx.serialization.json.JsonObject

class FakeLiveSockets : LiveSockets {
    val opened = mutableListOf<FakeLiveSocket>()
    var mostOpenAtOnce = 0
        private set

    override fun open(listener: LiveListener): LiveSocket = FakeLiveSocket(listener).also {
        opened += it
        mostOpenAtOnce = maxOf(mostOpenAtOnce, opened.count { socket -> !socket.closed })
    }
}

class FakeLiveSocket(private val listener: LiveListener) : LiveSocket {
    val sent = mutableListOf<JsonObject>()
    var closed = false
        private set

    override fun send(text: String): Boolean {
        sent += Fixtures.parse(text)
        return true
    }

    override fun close() {
        closed = true
    }

    fun hear(fixture: String) = listener.heard(Fixtures.text("live/$fixture.json"))

    fun hearRaw(text: String) = listener.heard(text)

    fun drop(code: Int) = listener.closed(code)

    fun refuse(failure: Exception) = listener.refused(failure)
}

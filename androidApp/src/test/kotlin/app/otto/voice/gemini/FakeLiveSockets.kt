package app.otto.voice.gemini

import kotlinx.serialization.json.JsonObject

class FakeLiveSockets : LiveSockets {
    val opened = mutableListOf<FakeLiveSocket>()

    override fun open(listener: LiveListener): LiveSocket = FakeLiveSocket(listener).also { opened += it }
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

    fun drop(code: Int) = listener.closed(code)
}

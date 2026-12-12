package app.otto.voice.gemini

interface LiveListener {
    fun heard(text: String)

    fun closed(code: Int)
}

interface LiveSocket {
    fun send(text: String): Boolean

    fun close()
}

fun interface LiveSockets {
    fun open(listener: LiveListener): LiveSocket
}

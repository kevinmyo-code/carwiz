package app.otto.cartesia

class FakeCartesiaSockets : CartesiaSockets {
    class Opened(val url: String, val listener: SocketListener) : CartesiaSocket {
        val texts = mutableListOf<String>()
        val bytes = mutableListOf<ByteArray>()
        var closed = false

        override fun sendText(text: String): Boolean {
            texts += text
            return !closed
        }

        override fun sendBytes(bytes: ByteArray): Boolean {
            this.bytes += bytes
            return !closed
        }

        override fun close() {
            closed = true
        }
    }

    val opened = mutableListOf<Opened>()

    override fun open(url: String, listener: SocketListener): CartesiaSocket = Opened(url, listener).also { opened += it }
}

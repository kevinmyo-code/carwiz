package app.otto.cartesia

interface SocketListener {
    fun opened()

    fun heard(text: String)

    fun closed(code: Int)

    fun failed(failure: Exception)
}

interface CartesiaSocket {
    fun sendText(text: String): Boolean

    fun sendBytes(bytes: ByteArray): Boolean

    fun close()
}

fun interface CartesiaSockets {
    fun open(url: String, listener: SocketListener): CartesiaSocket
}

fun interface CartesiaTokens {
    suspend fun current(): String
}

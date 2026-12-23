package app.otto.voice

interface ModelReplyReader {
    val usage: ModelUsage?

    val serverMs: Int?

    fun take(chunk: ByteArray): List<ModelEvent>

    fun end()
}

package app.otto.voice

fun interface ClipFiles {
    fun read(name: String): ByteArray
}

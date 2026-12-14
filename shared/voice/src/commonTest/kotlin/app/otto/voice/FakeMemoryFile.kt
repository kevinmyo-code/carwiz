package app.otto.voice

class FakeMemoryFile(var text: String? = null, var readFails: Boolean = false, var writeFails: Boolean = false) : MemoryFile {
    override suspend fun read(): String? {
        if (readFails) throw IllegalStateException("disk read failed")
        return text
    }

    override suspend fun write(text: String) {
        if (writeFails) throw IllegalStateException("disk full")
        this.text = text
    }
}

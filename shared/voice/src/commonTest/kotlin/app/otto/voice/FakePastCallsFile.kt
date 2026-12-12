package app.otto.voice

class FakePastCallsFile(var text: String? = null, var readFails: Boolean = false, var writeFails: Boolean = false) : PastCallsFile {
    var writes = 0
        private set

    override suspend fun read(): String? {
        if (readFails) throw IllegalStateException("disk read failed")
        return text
    }

    override suspend fun write(text: String) {
        if (writeFails) throw IllegalStateException("disk full")
        writes++
        this.text = text
    }
}

package app.otto.garage

class MemoryFile(var text: String? = null) : TextFile {
    var writes = 0
    var full = false

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        check(!full) { "the disk is full" }
        writes++
        this.text = text
    }
}

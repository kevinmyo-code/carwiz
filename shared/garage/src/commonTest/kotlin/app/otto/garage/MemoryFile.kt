package app.otto.garage

class MemoryFile(var text: String? = null) : TextFile {
    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

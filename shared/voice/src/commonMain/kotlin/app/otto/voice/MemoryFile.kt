package app.otto.voice

interface MemoryFile {
    suspend fun read(): String?

    suspend fun write(text: String)

    suspend fun delete()
}

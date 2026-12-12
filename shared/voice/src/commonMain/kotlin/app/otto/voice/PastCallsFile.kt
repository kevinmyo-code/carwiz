package app.otto.voice

interface PastCallsFile {
    suspend fun read(): String?

    suspend fun write(text: String)
}

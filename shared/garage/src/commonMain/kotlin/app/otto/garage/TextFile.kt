package app.otto.garage

interface TextFile {
    suspend fun read(): String?

    suspend fun write(text: String)
}

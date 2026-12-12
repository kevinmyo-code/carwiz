package app.otto.voice

fun interface UnreadableCalls {
    suspend fun keep(text: String)
}

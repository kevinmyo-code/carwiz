package app.otto.voice

fun interface Memory {
    suspend fun recall(): Recall
}

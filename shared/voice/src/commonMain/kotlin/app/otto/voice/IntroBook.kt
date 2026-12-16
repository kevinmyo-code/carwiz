package app.otto.voice

interface IntroBook {
    suspend fun due(): Boolean

    suspend fun introduced()
}

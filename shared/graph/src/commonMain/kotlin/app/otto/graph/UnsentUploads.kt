package app.otto.graph

interface UnsentUploads {
    suspend fun <T> held(work: suspend () -> T): T

    suspend fun withhold()
}

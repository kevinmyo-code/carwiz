package app.otto.backend

fun interface InstallRemoval {
    suspend fun remove(token: String)
}

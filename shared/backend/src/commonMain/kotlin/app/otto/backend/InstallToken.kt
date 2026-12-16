package app.otto.backend

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface Registration {
    suspend fun register(): String
}

class InstallToken(private val store: TokenStore, private val registration: Registration) {
    private val registering = Mutex()

    suspend fun value(): String = registering.withLock { store.read() ?: registration.register().also(store::write) }

    suspend fun stored(): String? = registering.withLock { store.read() }

    fun forget() = store.clear()
}

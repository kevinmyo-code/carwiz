package app.otto.backend

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface Registration {
    suspend fun register(): String
}

class InstallToken(private val store: TokenStore, private val registration: Registration) {
    private val registering = Mutex()
    private var held: String? = null

    suspend fun value(): String = registering.withLock {
        known() ?: registration.register().also {
            held = it
            store.write(it)
        }
    }

    suspend fun stored(): String? = registering.withLock { known() }

    suspend fun forget() = registering.withLock { dropped() }

    suspend fun forgetRefused(refused: String) = registering.withLock { if (known() == refused) dropped() }

    private fun known(): String? = store.read() ?: held

    private fun dropped() {
        held = null
        store.clear()
    }
}

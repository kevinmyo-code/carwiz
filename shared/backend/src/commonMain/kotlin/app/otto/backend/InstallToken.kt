package app.otto.backend

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface Registration {
    suspend fun register(): String
}

class InstallToken(private val store: TokenStore, private val registrations: CoroutineScope, private val registration: Registration) {
    private val registering = Mutex()
    private var held: String? = null

    suspend fun value(): String = registering.withLock { known() } ?: registrations.async { registered() }.await()

    suspend fun stored(): String? = registering.withLock { known() }

    suspend fun forget() = registering.withLock { dropped() }

    suspend fun forgetRefused(refused: String) = registering.withLock { if (known() == refused) dropped() }

    private suspend fun registered(): String = registering.withLock {
        known() ?: registration.register().also {
            held = it
            store.write(it)
        }
    }

    private fun known(): String? = held ?: store.read()?.also { held = it }

    private fun dropped() {
        held = null
        store.clear()
    }
}

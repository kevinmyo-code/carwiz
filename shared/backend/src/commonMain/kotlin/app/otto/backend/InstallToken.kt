package app.otto.backend

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface Registration {
    suspend fun register(): String
}

class InstallToken(private val store: TokenStore, private val registrations: CoroutineScope, private val registration: Registration) {
    private val registering = Mutex()
    private var held: String? = null
    private val dropped = MutableStateFlow(0)

    val timesForgotten: StateFlow<Int> = dropped.asStateFlow()

    suspend fun value(): String = registering.withLock { known() } ?: registrations.async { registered() }.await()

    suspend fun stored(): String? = registering.withLock { known() }

    suspend fun forget() = registering.withLock { drop() }

    suspend fun forgetRefused(refused: String) = registering.withLock { if (known() == refused) drop() }

    private suspend fun registered(): String = registering.withLock {
        known() ?: registration.register().also {
            held = it
            store.write(it)
        }
    }

    private fun known(): String? = held ?: store.read()?.also { held = it }

    private fun drop() {
        held = null
        store.clear()
        dropped.update { it + 1 }
    }
}

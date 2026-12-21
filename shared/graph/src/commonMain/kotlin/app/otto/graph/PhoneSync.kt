package app.otto.graph

import app.otto.backend.AccountLink
import app.otto.model.CarId
import app.otto.sync.AccountSync
import app.otto.sync.SyncCipher
import app.otto.sync.SyncServer
import app.otto.sync.SyncState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SyncPorts(val server: SyncServer, val cipher: SyncCipher, val removeCarPhoto: suspend (CarId) -> Unit)

class PhoneSync internal constructor(private val account: AccountLink, private val sync: AccountSync, private val nameDue: Flow<Unit>) {
    val state: StateFlow<SyncState> get() = sync.state

    suspend fun run(): Unit = coroutineScope {
        launch { sync.run() }
        launch { nameDue.conflate().collect { account.refresh() } }
    }

    suspend fun <T> held(work: suspend () -> T): T = sync.held(work)

    suspend fun addToThisAccount() = sync.addToThisAccount()

    suspend fun deleteAccount(): Boolean = account.deleteAccount().also { deleted -> if (deleted) withContext(NonCancellable) { sync.forgetAccount() } }
}

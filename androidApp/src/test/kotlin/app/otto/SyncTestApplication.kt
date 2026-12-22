package app.otto

import app.otto.backend.Account
import app.otto.backend.PrefsAccountStore
import app.otto.backend.SignInProvider
import app.otto.sync.AccountKey
import app.otto.sync.SealedRecord
import app.otto.sync.StoreName
import app.otto.sync.SyncAnswer
import app.otto.sync.SyncPage
import app.otto.sync.SyncServer
import kotlinx.coroutines.CompletableDeferred

open class SyncTestApplication : TestOttoApplication() {
    val server = HeldSyncServer()

    override val syncServer: SyncServer get() = server
}

class SignedInTestApplication : SyncTestApplication() {
    override fun onCreate() {
        PrefsAccountStore(getSharedPreferences(PrefsAccountStore.PREFS, MODE_PRIVATE)).write(Account(SignInProvider.Google, "Kevin").saved())
        super.onCreate()
    }
}

class HeldSyncServer : SyncServer {
    val answer = CompletableDeferred<SyncAnswer<Nothing>>()

    @Volatile
    var asks = 0
        private set

    override suspend fun key(): SyncAnswer<AccountKey> = held()

    override suspend fun pull(store: StoreName, keyId: String, after: Long): SyncAnswer<SyncPage> = held()

    override suspend fun push(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long> = held()

    private suspend fun held(): SyncAnswer<Nothing> {
        asks++
        return answer.await()
    }
}

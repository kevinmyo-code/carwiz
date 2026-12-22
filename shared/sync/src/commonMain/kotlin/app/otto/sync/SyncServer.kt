package app.otto.sync

interface SyncServer {
    suspend fun key(): SyncAnswer<AccountKey>

    suspend fun pull(store: StoreName, keyId: String, after: Long): SyncAnswer<SyncPage>

    suspend fun push(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long>
}

class AccountKey(val account: String, val id: String, val bytes: ByteArray)

class SealedRecord(val id: String, val sealed: ByteArray?)

class SyncPage(val head: Long, val more: Boolean, val records: List<SealedRecord>)

sealed interface SyncAnswer<out T> {
    data class Done<T>(val value: T) : SyncAnswer<T>

    data object Behind : SyncAnswer<Nothing>

    data object StartOver : SyncAnswer<Nothing>

    data object SignedOut : SyncAnswer<Nothing>

    data object Full : SyncAnswer<Nothing>

    data object NotSetUp : SyncAnswer<Nothing>

    data class Failed(val why: String) : SyncAnswer<Nothing>
}

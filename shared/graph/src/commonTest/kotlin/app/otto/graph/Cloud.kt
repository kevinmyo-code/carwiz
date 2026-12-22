package app.otto.graph

import app.otto.backend.AccountServer
import app.otto.backend.NonceAnswer
import app.otto.backend.ProfileAnswer
import app.otto.backend.ProviderToken
import app.otto.backend.SignInAnswer
import app.otto.backend.SignInProvider
import app.otto.sync.AccountKey
import app.otto.sync.SealedRecord
import app.otto.sync.StoreName
import app.otto.sync.SyncAnswer
import app.otto.sync.SyncCipher
import app.otto.sync.SyncPage
import app.otto.sync.SyncServer

internal class Cloud {
    private class Row(val number: Long, val record: SealedRecord)

    private class User(val id: String) {
        var name: String? = null
        val keyId get() = "key of $id"
        val rows = StoreName.entries.associateWith { mutableListOf<Row>() }
    }

    private val users = mutableMapOf<String, User>()
    private var made = 0
    private var installs = 0

    fun held(identity: String): Int = users[identity]?.rows?.values?.sumOf { rows -> rows.count { it.record.sealed != null } } ?: 0

    inner class Install : AccountServer, SyncServer {
        val number = ++installs
        var reached = true
        var losesTheNextPushAnswer = false
        var fullStore: StoreName? = null
        private var signedInAs: User? = null
        private val user: User? get() = signedInAs?.takeIf { it in users.values }

        override suspend fun nonce(): NonceAnswer = NonceAnswer.Issued("nonce")

        override suspend fun signIn(provider: SignInProvider, token: ProviderToken.Issued): SignInAnswer {
            val new = token.idToken !in users
            val user = users.getOrPut(token.idToken) { User("user-${++made}") }
            signedInAs = user
            return SignInAnswer.SignedIn(user.name, new)
        }

        override suspend fun signOut() {
            signedInAs = null
        }

        override suspend fun profile(): ProfileAnswer = user?.let { ProfileAnswer.Kept(it.name) } ?: ProfileAnswer.SignedOut

        override suspend fun rename(name: String) {
            checkNotNull(user).name = name
        }

        override suspend fun deleteAccount() {
            users.values.remove(checkNotNull(user))
        }

        override suspend fun key(): SyncAnswer<AccountKey> = asUser { SyncAnswer.Done(AccountKey(it.id, it.keyId, it.id.encodeToByteArray().copyOf(32))) }

        override suspend fun pull(store: StoreName, keyId: String, after: Long): SyncAnswer<SyncPage> = asHolderOf(keyId) { user ->
            val rows = user.rows.getValue(store)
            SyncAnswer.Done(SyncPage(rows.lastOrNull()?.number ?: after, more = false, rows.filter { it.number > after }.map { it.record }))
        }

        override suspend fun push(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long> = asHolderOf(keyId) { user ->
            if (store == fullStore) return@asHolderOf SyncAnswer.Full
            val rows = user.rows.getValue(store)
            if (after < (rows.lastOrNull()?.number ?: 0)) return@asHolderOf SyncAnswer.Behind
            for (record in records) {
                val next = (rows.lastOrNull()?.number ?: 0) + 1
                rows.removeAll { it.record.id == record.id }
                rows += Row(next, record)
            }
            if (losesTheNextPushAnswer) SyncAnswer.Failed("lost").also { losesTheNextPushAnswer = false } else SyncAnswer.Done(rows.last().number)
        }

        private fun <T> asHolderOf(keyId: String, answer: (User) -> SyncAnswer<T>): SyncAnswer<T> = asUser { if (it.keyId == keyId) answer(it) else SyncAnswer.StartOver }

        private fun <T> asUser(answer: (User) -> SyncAnswer<T>): SyncAnswer<T> = if (reached) user?.let(answer) ?: SyncAnswer.SignedOut else SyncAnswer.Failed("offline")
    }
}

internal object OpenCipher : SyncCipher {
    private const val MARK_BYTES = 28

    override fun seal(key: ByteArray, plain: ByteArray, context: ByteArray): ByteArray = plain + mac(key, context).copyOf(MARK_BYTES)

    override fun open(key: ByteArray, sealed: ByteArray, context: ByteArray): ByteArray? =
        sealed.copyOf(sealed.size - MARK_BYTES).takeIf { seal(key, it, context).contentEquals(sealed) }

    override fun mac(key: ByteArray, data: ByteArray): ByteArray {
        val hash = (key + data).contentHashCode()
        return ByteArray(32) { at -> (hash ushr (Byte.SIZE_BITS * (at % Int.SIZE_BYTES))).toByte() }
    }
}

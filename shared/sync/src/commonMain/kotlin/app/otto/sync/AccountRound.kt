package app.otto.sync

internal class AccountRound(
    private val stores: List<SyncedStore>,
    private val server: SyncServer,
    private val cipher: SyncCipher,
    private val build: String,
    private val log: (String) -> Unit,
) {
    private class Account(val key: AccountKey, val seals: Map<StoreName, RecordSeal>) {
        val lastRefusals = StoreName.entries.associateWith { LastRefusal() }
    }

    private var known: Account? = null

    suspend fun run(): RoundEnd {
        var full = false
        for (store in stores) {
            when (val end = sync(store)) {
                RoundEnd.InStep -> Unit
                RoundEnd.Full -> full = true
                RoundEnd.WrongKey -> return end.also { forgetKey() }
                RoundEnd.AnotherAccount -> return end.also { markSignedOut(exceptFor = known?.key?.account) }
                else -> return end
            }
        }
        return if (full) RoundEnd.Full else RoundEnd.InStep
    }

    fun forgetKey() {
        known = null
    }

    suspend fun markSignedOut(exceptFor: String? = null): Boolean =
        remarkStores("sign_out_not_marked") { marks -> marks.copy(signedOut = true).takeUnless { marks.signedOut || marks.account == exceptFor } }

    suspend fun addToThisAccount(): Boolean {
        val account = known?.key?.account ?: return false
        remarkStores("account_not_changed") { marks -> SyncMarks(account, signedOut = true).takeIf { marks.account != account } }
        return true
    }

    suspend fun accountId(): String? = account { return null }.key.account

    suspend fun forgetAccount(deleted: String?): Boolean {
        forgetKey()
        return remarkStores("deleted_account_not_forgotten") { marks -> SyncMarks.OwnerUnknown.takeIf { marks.namesAccount && (deleted == null || marks.account == deleted) } }
    }

    suspend fun waiting(): Map<String, String?>? {
        val account = known ?: return null
        val waiting = HashMap<String, String?>()
        for (store in stores) {
            val kept = store.read() ?: return null
            val marks = kept.marks
            if (marks != null && marks.account != account.key.account) continue
            val seen = marks?.takeIf { it.keyId == account.key.id }?.seen.orEmpty()
            val unsent = unsent(store, account.seals.getValue(store.name), kept.parts, seen)
            (unsent.changed + unsent.deleted).associateTo(waiting) { "${store.name.wire}/${it.id}" to it.digest }
        }
        return waiting
    }

    suspend fun isAllOnTheAccount(): Boolean = waiting()?.isEmpty() == true && stores.all { it.read()?.marks?.unanswered.isNullOrEmpty() }

    private suspend fun remarkStores(failure: String, change: (SyncMarks) -> SyncMarks?): Boolean {
        val failed = stores.filterNot { it.remarked(change) }
        failed.forEach { log("account sync store=${it.name.wire} outcome=$failure") }
        return failed.isEmpty()
    }

    private suspend fun SyncedStore.remarked(change: (SyncMarks) -> SyncMarks?): Boolean {
        var asIsAlready = false
        val saved = remark { marks -> marks?.let(change).also { asIsAlready = it == null } }
        return saved || asIsAlready
    }

    private suspend fun sync(store: SyncedStore): RoundEnd {
        val account = account { return it }
        val end = round(store, account, refused = null)
        if (end !is RoundEnd.StartOver) return end
        forgetKey()
        val again = account { return it }
        val secondEnd = round(store, again, end.refused.takeIf { again.key.id == account.key.id })
        return if (secondEnd is RoundEnd.StartOver) RoundEnd.Failed("the backend answered start_over twice") else secondEnd
    }

    private suspend fun round(store: SyncedStore, account: Account, refused: SyncMarks?): RoundEnd =
        StoreRound(store, server, account.seals.getValue(store.name), account.key, build, refused, account.lastRefusals.getValue(store.name), log).run()

    private suspend inline fun account(end: (RoundEnd) -> Nothing): Account = known ?: run {
        val key = server.key().orEnd(marks = null) { refusal ->
            log("account sync key outcome=${outcome(refusal)}")
            end(if (refusal is RoundEnd.StartOver) UNEXPECTED_START_OVER else refusal)
        }
        Account(key, StoreName.entries.associateWith { RecordSeal(cipher, key.bytes, it) }).also { known = it }
    }

    private companion object {
        val UNEXPECTED_START_OVER = RoundEnd.Failed("the backend answered start_over to the ask for a key")
    }
}

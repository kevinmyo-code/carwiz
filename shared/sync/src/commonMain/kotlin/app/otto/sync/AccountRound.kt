package app.otto.sync

internal class AccountRound(
    private val stores: List<SyncedStore>,
    private val server: SyncServer,
    private val cipher: SyncCipher,
    private val build: String,
    private val log: (String) -> Unit,
) {
    private class Account(val key: AccountKey, val seals: Map<StoreName, RecordSeal>)

    private var known: Account? = null

    val account: String? get() = known?.key?.account

    suspend fun run(): RoundEnd {
        for (store in stores) {
            val end = sync(store)
            if (end != RoundEnd.InStep) return end
        }
        return RoundEnd.InStep
    }

    fun forgetKey() {
        known = null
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
        StoreRound(store, server, account.seals.getValue(store.name), account.key, build, refused, log).run()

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

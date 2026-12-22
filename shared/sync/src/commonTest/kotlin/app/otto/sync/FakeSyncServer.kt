package app.otto.sync

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.yield
import kotlinx.serialization.json.jsonPrimitive

class FakeSyncServer(private val pageRecords: Int = 200, private val pageBytes: Int = 1_000_000) : SyncServer {
    class Row(val number: Long, val sealed: ByteArray?)

    class Push(val store: StoreName, val records: List<SealedRecord>) {
        val deletes: Int get() = records.count { it.sealed == null }
    }

    private val lines = StoreName.entries.associateWith { LinkedHashMap<String, Row>() }

    var account = "user-1"
    var keyId = "key-1"
    val keyBytes: ByteArray get() = keyId.encodeToByteArray().copyOf(32)
    var wrongKey: ByteArray? = null
    var mostLive = Int.MAX_VALUE
    var refusal: SyncAnswer<Nothing>? = null
    var refusesPushes: SyncAnswer<Nothing>? = null
    var beforeAnswer: suspend (request: String) -> SyncAnswer<Nothing>? = { null }
    var beforePush: suspend () -> Unit = {}
    var delivery: (arrive: () -> SyncAnswer<Long>) -> SyncAnswer<Long> = { arrive -> arrive() }

    var keysAsked = 0
    val pulls = mutableListOf<Pair<StoreName, Long>>()
    val pushes = mutableListOf<Push>()
    val requests: Int get() = keysAsked + pulls.size + pushes.size

    override suspend fun key(): SyncAnswer<AccountKey> {
        keysAsked++
        return answer("key") { refusal ?: SyncAnswer.Done(AccountKey(account, keyId, wrongKey ?: keyBytes)) }
    }

    override suspend fun pull(store: StoreName, keyId: String, after: Long): SyncAnswer<SyncPage> {
        pulls += store to after
        return answer("pull") { refusal ?: startOver(store, keyId, after) ?: SyncAnswer.Done(page(store, after)) }
    }

    override suspend fun push(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long> {
        beforePush()
        assertValid(records)
        pushes += Push(store, records.filterNot { isReceipt(store, it.id, it.sealed) })
        return answer("push") { delivery { arrived(store, keyId, after, records) } }
    }

    private fun arrived(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long> = when {
        refusal != null -> refusal!!
        refusesPushes != null -> refusesPushes!!
        startOver(store, keyId, after) != null -> SyncAnswer.StartOver
        after < newest(store) -> SyncAnswer.Behind
        (live(store).keys - records.map { it.id }.toSet()).size + records.count { it.sealed != null && !isReceipt(store, it.id, it.sealed) } > mostLive -> SyncAnswer.Full
        else -> SyncAnswer.Done(append(store, records))
    }

    fun newest(store: StoreName): Long = rows(store).values.maxOfOrNull { it.number } ?: 0

    fun rows(store: StoreName): Map<String, Row> = lines.getValue(store)

    fun live(store: StoreName): Map<String, ByteArray> = rows(store).mapNotNull { (id, row) -> row.sealed?.takeUnless { isReceipt(store, id, it) }?.let { id to it } }.toMap()

    fun receipts(store: StoreName): Map<PartKey, String> = rows(store).mapNotNull { (id, row) -> receipt(store, id, row.sealed) }.associate { it.key to it.part.jsonPrimitive.content }

    private fun isReceipt(store: StoreName, id: String, sealed: ByteArray?): Boolean = receipt(store, id, sealed) != null

    private fun receipt(store: StoreName, id: String, sealed: ByteArray?): OpenedPart? =
        sealed?.let { RecordSeal(FakeCipher(), keyBytes, store).open(id, it) }?.takeIf { it.key.names.first() == "phone" }

    fun append(store: StoreName, records: List<SealedRecord>): Long {
        records.forEach { lines.getValue(store)[it.id] = Row(newest(store) + 1, it.sealed) }
        return newest(store)
    }

    fun forgetEverything() = lines.values.forEach { it.clear() }

    fun dropNewest(store: StoreName) {
        lines.getValue(store).entries.removeAll { it.value.number == newest(store) }
    }

    private fun startOver(store: StoreName, keyId: String, after: Long): SyncAnswer<Nothing>? =
        SyncAnswer.StartOver.takeIf { keyId != this.keyId || after > newest(store) }

    private fun page(store: StoreName, after: Long): SyncPage {
        val newer = rows(store).entries.filter { it.value.number > after }.sortedBy { it.value.number }
        var bytes = 0
        val page = newer.take(pageRecords).takeWhile { (_, row) -> (bytes <= pageBytes).also { bytes += row.sealed?.size ?: 0 } }
        return SyncPage(page.lastOrNull()?.value?.number ?: after, page.size < newer.size, page.map { (id, row) -> SealedRecord(id, row.sealed) })
    }

    private suspend fun <T> answer(request: String, work: () -> SyncAnswer<T>): SyncAnswer<T> {
        yield()
        val answer = work()
        val lost = beforeAnswer(request)
        yield()
        return lost ?: answer
    }

    private fun assertValid(records: List<SealedRecord>) {
        assertTrue(records.size in 1..200, "a push of ${records.size} records")
        assertEquals(records.size, records.map { it.id }.toSet().size, "a push names a record twice")
        records.forEach { record ->
            assertTrue(RECORD_ID.matches(record.id), "a record id of the wrong form")
            assertTrue((record.sealed?.size ?: 29) in 29..131_072, "a record of ${record.sealed?.size} bytes")
        }
        assertTrue(records.sumOf { it.sealed?.size ?: 0 } <= 1_000_000, "a push over the byte limit")
    }

    private companion object {
        val RECORD_ID = Regex("[A-Za-z0-9_-]{22}")
    }
}

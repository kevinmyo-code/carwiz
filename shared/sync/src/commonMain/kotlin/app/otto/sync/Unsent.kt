package app.otto.sync

internal class UnsentRecord(val id: String, val digest: String?, val plain: ByteArray?) {
    val sealedBytes: Int get() = plain?.let { it.size + RecordSeal.OVERHEAD_BYTES } ?: 0
}

internal class Unsent(val changed: List<UnsentRecord>, val deleted: List<UnsentRecord>, val tooLarge: Int)

internal const val MOST_RECORD_BYTES = 131_072
internal const val MOST_BATCH_RECORDS = 100
internal const val MOST_BATCH_BYTES = 1_000_000

internal fun fitsARecord(plain: ByteArray): Boolean = plain.size + RecordSeal.OVERHEAD_BYTES <= MOST_RECORD_BYTES

internal fun unsent(store: SyncedStore, seal: RecordSeal, parts: Parts, seen: Map<String, String>): Unsent {
    val here = HashSet<String>()
    val changed = store.ownersFirst(parts.keys).mapNotNull { key ->
        val id = seal.id(key).also(here::add)
        val part = parts.getValue(key)
        val mark = seen[id]?.let(::Mark)
        val digest = seal.digest(key, part)
        if (mark?.isHeld == true || mark?.agreed == digest) null else UnsentRecord(id, digest, seal.plain(key, part))
    }
    val (sendable, tooLarge) = changed.partition { it.plain == null || fitsARecord(it.plain) }
    return Unsent(sendable, seen.keys.filter { it !in here }.map { UnsentRecord(it, digest = null, plain = null) }, tooLarge.size)
}

internal fun batches(records: List<UnsentRecord>): List<List<UnsentRecord>> {
    val batches = mutableListOf<MutableList<UnsentRecord>>()
    var bytes = 0
    for (record in records) {
        val last = batches.lastOrNull()
        if (last == null || last.size == MOST_BATCH_RECORDS || bytes + record.sealedBytes > MOST_BATCH_BYTES) {
            batches += mutableListOf(record)
            bytes = record.sealedBytes
        } else {
            last += record
            bytes += record.sealedBytes
        }
    }
    return batches
}

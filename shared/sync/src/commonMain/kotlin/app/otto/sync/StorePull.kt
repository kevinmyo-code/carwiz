package app.otto.sync

import kotlinx.serialization.json.JsonElement

internal sealed interface Pull {
    class Done(val head: Long, val records: Map<String, ByteArray?>) : Pull

    class Stopped(val end: RoundEnd) : Pull
}

internal suspend fun SyncServer.pullAll(store: StoreName, from: SyncMarks, kept: SyncMarks?): Pull {
    val records = LinkedHashMap<String, ByteArray?>()
    var head = from.head
    while (true) {
        val page = pull(store, from.keyId, head).orEnd(kept) { return Pull.Stopped(it) }
        page.records.forEach { records[it.id] = it.sealed }
        if (page.more && page.head <= head) return Pull.Stopped(RoundEnd.Failed("the backend sent a page that does not move on"))
        head = page.head
        if (!page.more) return Pull.Done(head, records)
    }
}

internal fun RecordSeal.openAll(records: Map<String, ByteArray?>): Arrived {
    val live = LinkedHashMap<PartKey, JsonElement>()
    val deleted = HashSet<String>()
    val unreadable = HashSet<String>()
    for ((id, sealed) in records) {
        if (sealed == null) {
            deleted += id
            continue
        }
        val opened = open(id, sealed)
        if (opened == null) unreadable += id else live[opened.key] = opened.part
    }
    return Arrived(live, deleted, unreadable)
}

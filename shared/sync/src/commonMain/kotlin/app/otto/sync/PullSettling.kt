package app.otto.sync

import kotlinx.serialization.json.JsonElement

internal class Arrived(val live: Parts, val deleted: Set<String>, val unreadable: Set<String>)

internal class Settled(val put: Parts, val remove: Set<PartKey>, val seenAfter: (Parts) -> Map<String, String>)

internal class PullSettling(
    private val store: SyncedStore,
    private val seal: RecordSeal,
    private val parts: Parts,
    private val seen: Map<String, String>,
    private val arrived: Arrived,
) {
    private val put = LinkedHashMap<PartKey, JsonElement>()
    private val removed = LinkedHashSet<PartKey>()
    private val marks = seen.mapValuesTo(LinkedHashMap()) { Mark(it.value) }
    private val markedAsRendered = HashSet<String>()

    fun settle(): Settled {
        val keys = store.ownersFirst(parts.keys + arrived.live.keys)
        keys.forEach(::settle)
        marks.keys.removeAll(arrived.deleted - keys.mapTo(HashSet(), seal::id))
        return Settled(put, removed, ::seenAfter)
    }

    private fun settle(key: PartKey) {
        val id = seal.id(key)
        val theirs = arrived.live[key]
        when {
            store.ownerOf(key)?.let { it in removed } == true -> goWithOwner(key, id, theirs)
            id in arrived.deleted -> settleDeleted(key, id)
            id in arrived.unreadable -> hold(id)
            theirs != null -> settleLive(key, id, theirs)
        }
    }

    private fun goWithOwner(key: PartKey, id: String, theirs: JsonElement?) {
        if (key in parts) removed += key
        if (id in arrived.deleted) marks -= id
        if (theirs != null) markForDelete(key, id, theirs)
    }

    private fun settleDeleted(key: PartKey, id: String) {
        if (marks[id]?.agreed != null) removed += key
        marks -= id
    }

    private fun settleLive(key: PartKey, id: String, theirs: JsonElement) {
        val owner = store.ownerOf(key)
        val mine = parts[key]
        when {
            owner != null && !isHere(owner) -> if (seal.id(owner) in seen) markForDelete(key, id, theirs)
            mine != null -> settleBoth(key, id, mine, theirs)
            id !in marks -> take(key, id, theirs)
        }
    }

    private fun settleBoth(key: PartKey, id: String, mine: JsonElement, theirs: JsonElement) {
        val mark = marks[id]
        val myDigest = seal.digest(key, mine)
        val theirDigest = seal.digest(key, theirs)
        if (myDigest == theirDigest) {
            marks[id] = Mark.agreed(theirDigest)
            return
        }
        val unchangedHere = mark?.agreed == myDigest
        val merged = if (mark == null || unchangedHere) store.merge(key, older = mine, newer = theirs) else store.merge(key, older = theirs, newer = mine)
        when {
            merged == null -> hold(id)
            unchangedHere || seal.digest(key, merged) == theirDigest -> take(key, id, theirs)
            else -> {
                put[key] = merged
                marks[id] = Mark.agreed(theirDigest)
            }
        }
    }

    private fun take(key: PartKey, id: String, theirs: JsonElement) {
        put[key] = theirs
        markedAsRendered += id
    }

    private fun hold(id: String) {
        marks[id] = (marks[id] ?: Mark.Offered).held()
    }

    private fun markForDelete(key: PartKey, id: String, theirs: JsonElement) {
        if (id !in marks) marks[id] = Mark.agreed(seal.digest(key, theirs))
    }

    private fun isHere(key: PartKey): Boolean = key in put || (key in parts && key !in removed)

    private fun seenAfter(after: Parts): Map<String, String> {
        val next = LinkedHashMap<String, String>()
        for (key in store.ownersFirst(after.keys)) {
            val id = seal.id(key)
            markOf(key, id, after.getValue(key))?.let { next[id] = it.wire }
        }
        for (id in marks.keys) if (id !in next && id !in markedAsRendered) next[id] = Mark.Offered.wire
        return next
    }

    private fun markOf(key: PartKey, id: String, part: JsonElement): Mark? = when {
        id in markedAsRendered -> Mark.agreed(seal.digest(key, part))
        else -> marks[id] ?: Mark.Offered.takeIf { fitsARecord(seal.plain(key, part)) }
    }
}

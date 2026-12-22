package app.otto.sync

import kotlinx.serialization.json.JsonElement

internal class Arrived(val live: Parts, val deleted: Set<String>, val unreadable: Set<String>, val receipts: Parts = emptyMap()) {
    val isEmpty: Boolean get() = live.isEmpty() && deleted.isEmpty() && unreadable.isEmpty()
}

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
        val agreed = marks[id]?.agreed
        val editedHere = parts[key]?.let { seal.digest(key, it) != agreed } == true
        if (agreed != null && !(editedHere && store.editOutlivesDelete(key))) removed += key
        marks -= id
    }

    private fun settleLive(key: PartKey, id: String, theirs: JsonElement) {
        val owner = store.ownerOf(key)
        val mine = parts[key]
        when {
            owner != null && !isHere(owner) -> if (seal.id(owner) in seen) markForDelete(key, id, theirs)
            mine != null -> settleBoth(key, id, mine, theirs)
            id !in marks -> take(key, id, theirs)
            store.editOutlivesDelete(key) && marks[id]?.agreed != seal.digest(key, theirs) -> take(key, id, theirs)
        }
    }

    private fun settleBoth(key: PartKey, id: String, mine: JsonElement, theirs: JsonElement) {
        val mark = marks[id]
        val myDigest = seal.digest(key, mine)
        val theirDigest = seal.digest(key, theirs)
        if (theirDigest == myDigest || theirDigest == mark?.agreed) {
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
        marks[id] = Mark.held(marks[id])
    }

    private fun markForDelete(key: PartKey, id: String, theirs: JsonElement) {
        if (id !in marks) marks[id] = Mark.agreed(seal.digest(key, theirs))
    }

    private fun isHere(key: PartKey): Boolean = key in put || (key in parts && key !in removed)

    private fun seenAfter(after: Parts): Map<String, String> {
        val next = LinkedHashMap<String, String>()
        for (key in store.ownersFirst(after.keys)) {
            val id = seal.id(key)
            val mark = if (id in markedAsRendered) Mark.agreed(seal.digest(key, after.getValue(key))) else marks[id]
            if (mark != null) next[id] = mark.wire
        }
        for ((id, mark) in marks) if (id !in next && id !in markedAsRendered) next[id] = mark.wire
        return next
    }
}

package app.otto.sync

import kotlin.test.assertEquals

class SimulatedUser(private val phones: List<SimulatedPhone>, private val server: FakeSyncServer) {
    private class Edit(val key: PartKey, val seen: Set<Int>)

    private val edits = mutableListOf<Edit>()
    private val deletedHere = mutableMapOf<Pair<SimulatedPhone, PartKey>, Set<Int>>()
    private val lostWithADelete = mutableSetOf<Int>()
    private val deletedForAll = mutableSetOf<PartKey>()
    private val goneForGood = mutableMapOf<PartKey, SimulatedPhone>()

    fun edits(phone: SimulatedPhone, key: PartKey) {
        goneForGood -= key
        val edit = edits.size
        val replaces = key !in phone.store.parts && (phone.agreedOn(key) || phone.waitsForAnAnswerAbout(key))
        val replaced = if (replaces) deletedHere[phone to key].orEmpty() else emptySet()
        edits += Edit(key, phone.seenIn(key) + replaced + edit)
        phone.store.edit(key, edited(edit, edits.last().seen))
    }

    fun deletes(phone: SimulatedPhone, key: PartKey) {
        val account = server.parts()
        for (gone in phone.store.parts.keys.filter { it == key || phone.store.ownerOf(it) == key }) {
            val elsewhere = account[gone]?.edits().orEmpty() + phones.filter { it !== phone }.flatMap { it.seenIn(gone) }
            deletedHere[phone to gone] = phone.seenIn(gone)
            lostWithADelete += phone.seenIn(gone) - elsewhere
        }
        if (phone.signedIn) {
            deletedForAll += key
            if (!phone.hasJustSignedIn && everyPhoneWillHearOfTheDelete(phone, key)) goneForGood[key] = phone else goneForGood -= key
        }
        phone.store.delete(key)
    }

    fun signsOut(phone: SimulatedPhone) {
        val account = server.parts()
        goneForGood.entries.removeAll { (key, deleter) -> deleter === phone && (key in account || phone.waitsForAnAnswerAbout(key)) }
    }

    fun check(parts: Parts, ownerOf: (PartKey) -> PartKey?): Checked {
        val gone = edits.map { it.key }.toSet().filter { it in goneForGood || ownerOf(it) in goneForGood }
        assertEquals(emptyList(), gone.filter { it in parts }, "deleted parts came back")
        val kept = edits.groupBy { it.key }.filterKeys { key -> key !in deletedForAll && ownerOf(key) !in deletedForAll }
        for ((key, made) in kept) {
            val mustHold = made.flatMap { it.seen }.toSet() - lostWithADelete
            assertEquals(emptySet(), mustHold - parts[key]?.edits().orEmpty(), "edits of $key were lost")
        }
        for ((key, part) in parts) {
            val holds = part.edits()
            val lost = lostWithADelete - holds
            val others = edits.filterIndexed { edit, made -> made.key == key && edit != part.newestEdit() && edit !in lost }.map { it.seen - lost }
            if (key.isMadeOnOnePhone) assertEquals(emptyList(), others.filter { part.newestEdit() in it }, "$key went back to edit ${part.newestEdit()}")
            assertEquals(emptyList(), others.filter { it != holds && it.containsAll(holds) }, "$key is older than another version, it holds $holds")
        }
        return Checked(kept.size, gone.size)
    }

    class Checked(val kept: Int, val gone: Int)

    private fun everyPhoneWillHearOfTheDelete(phone: SimulatedPhone, key: PartKey): Boolean {
        val others = phones.filter { it !== phone && key in it.store.parts }
        val sendsTheDelete = key.isMadeOnOnePhone || phone.agreedOn(key) || (others.isEmpty() && key !in server.parts())
        return sendsTheDelete && others.all { it.agreedOn(key) || (key.isMadeOnOnePhone && it.waitsForAnAnswerAbout(key)) }
    }

    private val PartKey.isMadeOnOnePhone: Boolean get() = names.first() != "trait"
}

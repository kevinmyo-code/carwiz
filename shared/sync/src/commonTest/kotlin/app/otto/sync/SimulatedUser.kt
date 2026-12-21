package app.otto.sync

class SimulatedUser(private val phones: List<SimulatedPhone>, private val accountHolds: (PartKey) -> Boolean) {
    private val added = mutableSetOf<PartKey>()
    private val everDeleted = mutableSetOf<PartKey>()
    private val goneForGood = mutableSetOf<PartKey>()
    private val wordsAdded = mutableMapOf<PartKey, MutableSet<String>>()

    fun adds(phone: SimulatedPhone, key: PartKey, word: String) {
        added += key
        goneForGood -= key
        val before = phone.wordsOf(key)
        wordsAdded.getOrPut(key) { mutableSetOf() } += word
        phone.store.edit(key, words(*(before + word).distinct().sorted().toTypedArray()))
    }

    fun setsNumber(phone: SimulatedPhone, key: PartKey, value: Double) {
        added += key
        goneForGood -= key
        phone.store.edit(key, number(value))
    }

    fun deletes(phone: SimulatedPhone, key: PartKey) {
        everDeleted += key
        if (everyPhoneWillHearOfTheDelete(phone, key)) goneForGood += key else goneForGood -= key
        phone.store.delete(key)
    }

    fun mustBeHere(ownerOf: (PartKey) -> PartKey?): Set<PartKey> = added.filterTo(mutableSetOf()) { it !in everDeleted && ownerOf(it) !in everDeleted }

    fun mustBeGone(ownerOf: (PartKey) -> PartKey?): Set<PartKey> = added.filterTo(mutableSetOf()) { it in goneForGood || ownerOf(it) in goneForGood }

    fun wordsOf(key: PartKey): Set<String>? = wordsAdded[key]

    private fun everyPhoneWillHearOfTheDelete(phone: SimulatedPhone, key: PartKey): Boolean {
        val others = phones.filter { it !== phone && key in it.store.parts }
        val madeOnOnePhone = key.names.first() != "trait"
        val sendsTheDelete = madeOnOnePhone || phone.markOf(key) != null || (others.isEmpty() && !accountHolds(key))
        return sendsTheDelete && others.all { it.markOf(key)?.agreed != null }
    }
}

package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.test.assertNotNull
import kotlinx.serialization.json.JsonElement

class MemoryAccount {
    private val agreed = mutableMapOf<MemoryPhone, Parts>()

    var parts: Parts = emptyMap()
        private set

    suspend fun sync(vararg phones: MemoryPhone) = phones.forEach { sync(it) }

    private suspend fun sync(phone: MemoryPhone) {
        val marks = agreed[phone].orEmpty()
        assertNotNull(phone.synced.update(Arriving(parts) { it in parts || it in marks }) { kept -> settled(phone, marks, kept.parts) })
        parts = phone.parts()
        agreed[phone] = parts
    }

    private fun settled(phone: MemoryPhone, marks: Parts, mine: Parts): PartsChange {
        val wanted = (parts.keys + mine.keys).mapNotNull { key -> settled(phone, key, marks[key], mine[key], parts[key])?.let { key to it } }.toMap()
        return PartsChange(wanted.filter { (key, body) -> mine[key] != body }, mine.keys - wanted.keys) { someMarks }
    }

    private fun settled(phone: MemoryPhone, key: PartKey, mark: JsonElement?, mine: JsonElement?, theirs: JsonElement?): JsonElement? = when {
        theirs == mark -> mine
        theirs == null -> mine.takeIf { mine != mark && phone.synced.editOutlivesDelete(key) }
        mine == null -> theirs.takeIf { mark == null || phone.synced.editOutlivesDelete(key) }
        mine == mark -> theirs
        mark == null -> phone.synced.merge(key, older = mine, newer = theirs)
        else -> phone.synced.merge(key, older = theirs, newer = mine)
    }
}

package app.otto.sync

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

fun text(value: String): JsonElement = JsonObject(mapOf("text" to JsonPrimitive(value)))

fun words(vararg words: String): JsonElement = JsonObject(mapOf("words" to JsonArray(words.map(::JsonPrimitive))))

fun number(value: Double): JsonElement = JsonObject(mapOf("number" to JsonPrimitive(value)))

fun format(version: Int, value: String): JsonElement = JsonObject(mapOf("format" to JsonPrimitive(version), "text" to JsonPrimitive(value)))

fun edited(edit: Int, seen: Set<Int>): JsonElement =
    JsonObject(mapOf("number" to JsonPrimitive(edit.toDouble()), "seen" to JsonArray(seen.map { JsonPrimitive("$it") }.sortedBy { it.content })))

class FakeStore(
    override val name: StoreName = StoreName.Garage,
    private val writesWholeNumbersPlainly: Boolean = false,
    var readsFormat: Int = 1,
) : SyncedStore {
    override val edits = MutableSharedFlow<Unit>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    var kept = KeptParts(emptyMap(), null)
    var saves = 0
    var canRead = true
    var canSave = true
    var throws: Exception? = null
    var ownRules: (Parts) -> Parts = { it }
    var beforeUpdate: suspend () -> Unit = {}
    val arrivals = mutableListOf<Arriving>()

    val parts: Parts get() = kept.parts
    val marks: SyncMarks? get() = kept.marks

    override fun ownerOf(key: PartKey): PartKey? = if (key.names.size > 2) PartKey(key.names.take(2)) else null

    override fun merge(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? {
        if (!reads(older) || !reads(newer)) return null
        val joined = older.lists().mapValues { (name, items) -> JsonArray((items + newer.lists()[name].orEmpty()).distinct().sortedBy { it.jsonPrimitive.content }) }
        return if (joined.isEmpty()) newer else JsonObject((newer as JsonObject) + joined)
    }

    override fun editOutlivesDelete(key: PartKey): Boolean = key.names.first() in setOf("story", "draft")

    override suspend fun read(): KeptParts? {
        throws?.let { throw it }
        return kept.takeIf { canRead }
    }

    override suspend fun update(arriving: Arriving, change: (KeptParts) -> PartsChange?): KeptParts? {
        beforeUpdate()
        yield()
        val asked = change(kept) ?: return null
        if (!canSave) return null
        arrivals += arriving
        val placed = kept.parts - asked.remove + asked.put.filterValues(::reads).mapValues { rendered(it.value) }
        val next = KeptParts(ownRules(placed), asked.marks(placed))
        if (next == kept) return kept
        kept = next
        saves++
        edits.tryEmit(Unit)
        return kept
    }

    override suspend fun remark(change: (SyncMarks?) -> SyncMarks?): Boolean {
        beforeUpdate()
        yield()
        val marks = change(kept.marks) ?: return false
        if (!canSave) return false
        kept = kept.copy(marks = marks)
        saves++
        return true
    }

    fun edit(key: PartKey, part: JsonElement) = change(parts + (key to rendered(part)))

    fun delete(key: PartKey) = change(parts.filterKeys { it != key && ownerOf(it) != key })

    fun keepsOnly(marks: SyncMarks) {
        kept = KeptParts(parts, marks)
    }

    fun erase() {
        kept = KeptParts(emptyMap(), null)
        edits.tryEmit(Unit)
    }

    private fun change(parts: Parts) {
        kept = KeptParts(parts, marks)
        edits.tryEmit(Unit)
    }

    private fun reads(part: JsonElement): Boolean = ((part as? JsonObject)?.get("format")?.jsonPrimitive?.intOrNull ?: 1) <= readsFormat

    private fun JsonElement.lists(): Map<String, JsonArray> = (this as? JsonObject).orEmpty().mapNotNull { (name, value) -> (value as? JsonArray)?.let { name to it } }.toMap()

    private fun rendered(part: JsonElement): JsonElement {
        val number = (part as? JsonObject)?.get("number")?.jsonPrimitive?.doubleOrNull ?: return part
        val plain = writesWholeNumbersPlainly && number % 1.0 == 0.0
        return JsonObject(part.jsonObject + ("number" to if (plain) JsonPrimitive(number.toLong()) else JsonPrimitive(number)))
    }
}

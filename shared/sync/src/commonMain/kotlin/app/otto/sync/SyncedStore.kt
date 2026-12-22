package app.otto.sync

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonElement

enum class StoreName(val wire: String) {
    Garage("garage"),
    Memory("memory"),
}

data class KeptParts(val parts: Parts, val marks: SyncMarks?)

class Arriving(val parts: Parts, val synced: (PartKey) -> Boolean) {
    companion object {
        val Nothing = Arriving(emptyMap()) { false }
    }
}

class PartsChange(val put: Parts, val remove: Set<PartKey>, val marks: (placed: Parts) -> SyncMarks?)

interface SyncedStore {
    val name: StoreName

    val edits: Flow<Unit>

    fun ownerOf(key: PartKey): PartKey?

    fun merge(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement?

    fun editOutlivesDelete(key: PartKey): Boolean

    suspend fun read(): KeptParts?

    suspend fun update(arriving: Arriving, change: (KeptParts) -> PartsChange?): KeptParts?

    suspend fun remark(change: (SyncMarks?) -> SyncMarks?): Boolean
}

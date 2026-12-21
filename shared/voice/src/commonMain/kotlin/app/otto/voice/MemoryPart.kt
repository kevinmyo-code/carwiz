package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.time.Instant

internal sealed interface MemoryPart {
    data class Fact(val memory: Remembered) : MemoryPart

    data class Note(val note: CallNote) : MemoryPart

    data class Trait(val trait: ProfileTrait) : MemoryPart
}

internal enum class MemoryPartKind(val wire: String) {
    Fact("fact"),
    Note("note"),
    Trait("trait"),
}

internal val PartKey.memoryKind: MemoryPartKind? get() = MemoryPartKind.entries.firstOrNull { it.wire == names.firstOrNull() }

internal val MemoryPart.key: PartKey
    get() = when (this) {
        is MemoryPart.Fact -> memory.id.partKey
        is MemoryPart.Note -> noteKey(note.call)
        is MemoryPart.Trait -> trait.answer.slot.partKey
    }

internal val MemoryId.partKey: PartKey get() = partKey(MemoryPartKind.Fact.wire, value)

internal fun noteKey(call: Instant): PartKey = partKey(MemoryPartKind.Note.wire, call.toEpochMilliseconds().toString())

internal val ProfileSlot.partKey: PartKey get() = partKey(MemoryPartKind.Trait.wire, wire)

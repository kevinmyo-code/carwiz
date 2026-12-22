package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.time.Instant

internal sealed interface MemoryPart {
    data class Fact(val memory: Remembered) : MemoryPart

    data class Note(val note: CallNote) : MemoryPart

    data class Trait(val trait: ProfileTrait) : MemoryPart

    data class DeletedCall(val call: Instant) : MemoryPart

    data class ForgottenItem(val item: MemoryItem, val at: Instant) : MemoryPart

    data class ForgotEverything(val at: Instant) : MemoryPart

    data class Brought(val joined: Instant, val calls: Set<Instant>) : MemoryPart
}

internal enum class MemoryPartKind(val wire: String) {
    Fact("fact"),
    Note("note"),
    Trait("trait"),
    DeletedCall("deletedCall"),
    ForgottenItem("forgotten"),
    ForgotEverything("forgotEverything"),
    Brought("brought"),
}

internal val PartKey.memoryKind: MemoryPartKind? get() = memoryKind(names)

private fun memoryKind(names: List<String>): MemoryPartKind? = MemoryPartKind.entries.firstOrNull { it.wire == names.firstOrNull() }

internal val MemoryPart.key: PartKey
    get() = when (this) {
        is MemoryPart.Fact -> memory.id.partKey
        is MemoryPart.Note -> noteKey(note.call)
        is MemoryPart.Trait -> trait.answer.slot.partKey
        is MemoryPart.DeletedCall -> partKey(MemoryPartKind.DeletedCall.wire, call.toEpochMilliseconds().toString())
        is MemoryPart.ForgottenItem -> PartKey(listOf(MemoryPartKind.ForgottenItem.wire) + item.partKey.names)
        is MemoryPart.ForgotEverything -> partKey(MemoryPartKind.ForgotEverything.wire)
        is MemoryPart.Brought -> partKey(MemoryPartKind.Brought.wire, joined.toEpochMilliseconds().toString())
    }

internal val MemoryItem.partKey: PartKey
    get() = when (this) {
        is MemoryItem.Learned -> id.partKey
        is MemoryItem.Note -> noteKey(call)
        is MemoryItem.Profile -> slot.partKey
    }

internal fun memoryItem(names: List<String>): MemoryItem? {
    val name = names.getOrNull(1) ?: return null
    val item = when (memoryKind(names)) {
        MemoryPartKind.Fact -> MemoryItem.Learned(MemoryId(name))
        MemoryPartKind.Note -> callNamed(name)?.let(MemoryItem::Note)
        MemoryPartKind.Trait -> ProfileSlot.entries.firstOrNull { it.wire == name }?.let(MemoryItem::Profile)
        MemoryPartKind.DeletedCall, MemoryPartKind.ForgottenItem, MemoryPartKind.ForgotEverything, MemoryPartKind.Brought, null -> null
    }
    return item?.takeIf { it.partKey.names == names }
}

internal fun callNamed(name: String): Instant? = name.toLongOrNull()?.let(Instant::fromEpochMilliseconds)

internal val MemoryId.partKey: PartKey get() = partKey(MemoryPartKind.Fact.wire, value)

internal fun noteKey(call: Instant): PartKey = partKey(MemoryPartKind.Note.wire, call.toEpochMilliseconds().toString())

internal val ProfileSlot.partKey: PartKey get() = partKey(MemoryPartKind.Trait.wire, wire)

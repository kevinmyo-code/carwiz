package app.otto.voice

import kotlin.time.Instant

class FakeForgetDesk(notes: List<SavedNote> = emptyList(), calls: List<SavedCall> = emptyList()) : ForgetDesk {
    val notes = notes.toMutableList()
    val calls = calls.toMutableList()
    var readable = true
    var saves = true
    var deletes = CallsDeleted.Done
    private val taken = mutableMapOf<MemoryItem, SavedNote>()

    override suspend fun notes(): List<SavedNote>? = notes.toList().takeIf { readable }

    override suspend fun calls(): List<SavedCall>? = calls.toList().takeIf { readable }

    override suspend fun forget(note: MemoryItem): Forgetting {
        if (!saves) return Forgetting.Failed
        val found = notes.firstOrNull { it.item == note } ?: return Forgetting.NothingThere
        notes -= found
        taken[note] = found
        return Forgetting.Forgot(Forgotten.Note(CallNote((note as MemoryItem.Note).call, null, found.words), 0))
    }

    override suspend fun putBack(note: Forgotten): Boolean = notes.add(taken.getValue(note.item))

    override suspend fun forgetEverything(): Boolean = saves.also { if (it) notes.clear() }

    override suspend fun deleteCall(started: Instant): CallsDeleted = deletes.also { calls.removeAll { it.started == started } }

    override suspend fun deleteAllCalls(): CallsDeleted = deletes.also { calls.clear() }
}

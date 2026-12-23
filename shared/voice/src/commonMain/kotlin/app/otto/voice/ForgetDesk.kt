package app.otto.voice

import kotlin.time.Instant

data class SavedNote(val item: MemoryItem, val words: String, val car: String? = null)

data class SavedCall(val started: Instant, val car: String?)

enum class CallsDeleted { Done, NotesKept, NotDeleted, StillDeleting }

interface ForgetDesk {
    suspend fun notes(): List<SavedNote>?

    suspend fun calls(): List<SavedCall>?

    suspend fun forget(note: MemoryItem): Forgetting

    suspend fun putBack(note: Forgotten): Boolean

    suspend fun forgetEverything(): Boolean

    suspend fun deleteCall(started: Instant): CallsDeleted

    suspend fun deleteAllCalls(): CallsDeleted
}

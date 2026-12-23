package app.otto.voice

import kotlin.time.Instant

enum class PastCallDeleted { Done, NotesKept, NotDeleted }

class PastCallDeletion(private val deletes: CallDeletes, private val memory: CallMemory) {
    suspend fun delete(call: Instant): PastCallDeleted = outcome(forgot = memory.deleted(call), deletes.deleteCall(call))

    suspend fun deleteAll(): PastCallDeleted = outcome(forgot = memory.deletedAll(), deletes.deleteAllCalls())

    private fun outcome(forgot: Boolean, deleted: DeleteOutcome): PastCallDeleted = when {
        deleted == DeleteOutcome.NotDeleted -> PastCallDeleted.NotDeleted
        !forgot -> PastCallDeleted.NotesKept
        else -> PastCallDeleted.Done
    }
}

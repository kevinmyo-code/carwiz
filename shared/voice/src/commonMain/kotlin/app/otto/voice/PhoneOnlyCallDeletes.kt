package app.otto.voice

import kotlin.time.Instant

class PhoneOnlyCallDeletes(private val history: CallHistory) : CallDeletes {
    override suspend fun deleteCall(started: Instant): DeleteOutcome = outcome(history.delete(started))

    override suspend fun deleteAllCalls(): DeleteOutcome = outcome(history.deleteAll())

    private fun outcome(deleted: Boolean): DeleteOutcome = if (deleted) DeleteOutcome.Deleted else DeleteOutcome.NotDeleted
}

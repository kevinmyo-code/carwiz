package app.otto.voice

import kotlin.time.Instant

interface CallDeletes {
    suspend fun deleteCall(started: Instant): DeleteOutcome

    suspend fun deleteAllCalls(): DeleteOutcome
}

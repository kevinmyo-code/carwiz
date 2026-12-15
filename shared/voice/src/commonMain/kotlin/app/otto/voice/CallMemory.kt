package app.otto.voice

import kotlin.time.Instant

interface CallMemory {
    val recall: Memory

    fun start()

    suspend fun kept(call: PastCall)

    suspend fun deleted(call: Instant): Boolean

    suspend fun deletedAll(): Boolean

    suspend fun wipe(): Boolean
}

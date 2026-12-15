package app.otto.voice.demo

import app.otto.voice.CallMemory
import app.otto.voice.Memory
import app.otto.voice.PastCall
import kotlin.time.Instant

object NoCallMemory : CallMemory {
    override val recall: Memory = NothingRemembered

    override fun start() = Unit

    override suspend fun kept(call: PastCall) = Unit

    override suspend fun deleted(call: Instant): Boolean = true

    override suspend fun deletedAll(): Boolean = true

    override suspend fun wipe(): Boolean = true
}

package app.otto.voice

import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal class DeletedCallRecord

@Serializable
internal data class ForgottenAtRecord(val atMs: Long) {
    fun at(): Instant = Instant.fromEpochMilliseconds(atMs)
}

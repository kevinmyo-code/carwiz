package app.otto.voice

import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal class DeletedCallRecord

@Serializable
internal data class ForgottenAtRecord(val atMs: Long) {
    fun at(): Instant = Instant.fromEpochMilliseconds(atMs)
}

@Serializable
internal data class BroughtRecord(val callsMs: List<Long>) {
    fun calls(): Set<Instant> = callsMs.map(Instant::fromEpochMilliseconds).toSet()

    companion object {
        fun of(calls: Set<Instant>) = BroughtRecord(calls.map { it.toEpochMilliseconds() }.sorted())
    }
}

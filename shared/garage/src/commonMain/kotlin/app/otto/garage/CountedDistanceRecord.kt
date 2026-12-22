package app.otto.garage

import app.otto.model.CountedDistance
import app.otto.model.DistanceCount
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class CountedDistanceRecord(val count: Int, val at: Long, val since: Long? = null, val driven: Int = 0, val computers: Int = 1) {
    fun counted() = CountedDistance(DistanceCount(count, Instant.fromEpochMilliseconds(at), computers), since?.let(Instant::fromEpochMilliseconds), driven)

    companion object {
        fun of(counted: CountedDistance) =
            CountedDistanceRecord(counted.last.kilometres, counted.last.at.toEpochMilliseconds(), counted.since?.toEpochMilliseconds(), counted.kilometres, counted.last.computers)
    }
}

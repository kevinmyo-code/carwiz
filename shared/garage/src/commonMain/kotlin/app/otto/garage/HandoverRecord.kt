package app.otto.garage

import app.otto.model.CarId
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class HandoverRecord(val from: String, val to: String, val at: Long, val visits: List<VisitRecord>) {
    @Serializable
    data class VisitRecord(val firstScan: Long, val nextOwnScan: Long? = null)

    fun handover() = Handover(
        CarId(from),
        CarId(to),
        Instant.fromEpochMilliseconds(at),
        visits.map { Handover.Visit(Instant.fromEpochMilliseconds(it.firstScan), it.nextOwnScan?.let(Instant::fromEpochMilliseconds)) },
    )

    companion object {
        fun of(handover: Handover) = HandoverRecord(
            handover.from.value,
            handover.to.value,
            handover.at.toEpochMilliseconds(),
            handover.visits.map { VisitRecord(it.firstScan.toEpochMilliseconds(), it.nextOwnScan?.toEpochMilliseconds()) },
        )
    }
}

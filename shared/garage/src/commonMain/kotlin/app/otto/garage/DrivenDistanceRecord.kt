package app.otto.garage

import app.otto.model.DriveSince
import app.otto.model.DrivenDistance
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class DrivenDistanceRecord(val since: Long, val started: Long, val heard: Long, val lastDrive: Double, val earlier: Double = 0.0) {
    fun driven() = DrivenDistance(
        DriveSince(Instant.fromEpochMilliseconds(since), Instant.fromEpochMilliseconds(started), Instant.fromEpochMilliseconds(heard), lastDrive),
        earlier,
    )

    companion object {
        fun of(driven: DrivenDistance) = with(driven.lastDrive) {
            DrivenDistanceRecord(reading.toEpochMilliseconds(), started.toEpochMilliseconds(), heard.toEpochMilliseconds(), kilometres, driven.earlierKilometres)
        }
    }
}

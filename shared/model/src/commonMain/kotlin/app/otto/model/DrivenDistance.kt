package app.otto.model

import kotlin.time.Instant

data class DriveSince(val reading: Instant, val started: Instant, val heard: Instant, val kilometres: Double)

data class DrivenDistance(val lastDrive: DriveSince, val earlierKilometres: Double = 0.0) {
    val kilometres: Double get() = earlierKilometres + lastDrive.kilometres

    internal fun startsAt(reading: OdometerReading): Boolean = lastDrive.reading.isSameMillisecond(reading.at)

    internal fun plus(drive: DriveSince): DrivenDistance = when {
        !lastDrive.reading.isSameMillisecond(drive.reading) -> DrivenDistance(drive)
        lastDrive.started.isSameMillisecond(drive.started) -> copy(lastDrive = drive)
        else -> DrivenDistance(drive, earlierKilometres = kilometres)
    }
}

private fun Instant.isSameMillisecond(other: Instant): Boolean = toEpochMilliseconds() == other.toEpochMilliseconds()

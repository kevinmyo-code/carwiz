package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class DrivenDistanceTest {
    private val monday = Instant.parse("2026-12-07T12:00:00Z")
    private val told = OdometerReading(Miles(200_000), monday, OdometerSource.Told)

    private fun OdometerReadings.drove(kilometres: Double, started: Duration, lasted: Duration = 1.hours) =
        driving(DriveSince(checkNotNull(this.told).at, monday + started, monday + started + lasted, kilometres))

    private fun estimated(miles: Int, after: Duration) = OdometerReading(Miles(miles), monday + after, OdometerSource.Estimated)

    @Test
    fun drivesAddUpOnTheToldMileage() {
        val driven = OdometerReadings.of(told).drove(80.5, 1.days).drove(80.5, 2.days)
        assertEquals(estimated(200_100, 2.days + 1.hours), driven.current)
        assertEquals(EstimateBasis.RecordedDrives, driven.estimated?.basis)
        assertEquals(told, driven.lastRead)
    }

    @Test
    fun aDriveSavedAgainWhileItGoesOnCountsOnce() {
        val driven = OdometerReadings.of(told).drove(80.5, 1.days).drove(40.0, 2.days).drove(80.5, 2.days, 2.hours)
        assertEquals(estimated(200_100, 2.days + 2.hours), driven.current)
    }

    @Test
    fun aDriveAfterTheClockWasSetBackStillCounts() {
        val driven = OdometerReadings.of(told).drove(80.5, 3.days).drove(80.5, 2.days)
        assertEquals(estimated(200_100, 2.days + 1.hours), driven.current)
    }

    @Test
    fun aNewToldMileageStartsTheDrivesAgain() {
        val corrected = OdometerReading(Miles(200_300), monday + 3.days, OdometerSource.Told)
        val driven = OdometerReadings.of(told).drove(80.5, 1.days) + corrected
        assertEquals(corrected, driven.current)
        assertEquals(estimated(200_350, 4.days + 1.hours), driven.drove(80.5, 4.days).current)
    }

    @Test
    fun theDistanceTheCarReportsWinsWhenItIsHigherAndLosesAfterAClear() {
        val both = OdometerReadings.of(told).counting(DistanceCount(1_000, monday)).drove(80.5, 1.days).counting(DistanceCount(1_322, monday + 2.days))
        assertEquals(EstimateBasis.DistanceCount, both.estimated?.basis)
        assertEquals(estimated(200_200, 2.days), both.current)
        val furtherDriven = both.drove(322.0, 3.days)
        assertEquals(EstimateBasis.RecordedDrives, furtherDriven.estimated?.basis)
        assertEquals(estimated(200_250, 3.days + 1.hours), furtherDriven.current)
    }

    @Test
    fun drivesDoNotStopOttoAskingForTheMileageAfterThirtyDays() {
        val driven = OdometerReadings.of(told).drove(80.5, 29.days)
        assertEquals(CriticalGap.StaleOdometer(told), criticalGaps(null, driven, emptyMap(), monday + 31.days).last())
    }

    @Test
    fun aCarThatSharesItsOdometerGetsNoEstimateFromDrives() {
        val shared = OdometerReading(Miles(200_010), monday + 1.hours, OdometerSource.Car)
        val drive = DriveSince(told.at, monday + 1.days, monday + 2.days, 80.5)
        assertNull((OdometerReadings.of(told, shared)).driving(drive).estimate)
        assertNull((OdometerReadings.of(told).driving(drive) + shared).estimate)
    }

    @Test
    fun aDriveWithNoDistanceGivesNoEstimate() {
        assertEquals(told, OdometerReadings.of(told).drove(0.4, 1.days).current)
    }
}

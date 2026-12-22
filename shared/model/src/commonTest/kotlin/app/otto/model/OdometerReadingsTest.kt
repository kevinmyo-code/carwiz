package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class OdometerReadingsTest {
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val toldLastWeek = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told)

    private fun fromCar(miles: Int) = OdometerReading(Miles(miles), now, OdometerSource.Car)

    @Test
    fun aCarReadingThatAgreesWithTheToldOneIsTheCurrentReading() {
        val readings = OdometerReadings.of(toldLastWeek, fromCar(64_300))
        assertEquals(fromCar(64_300), readings.current)
        assertNull(readings.conflict)
    }

    @Test
    fun aNewerToldReadingThatAgreesWithTheCarIsTheCurrentReading() {
        val toldNow = OdometerReading(Miles(64_310), now, OdometerSource.Told)
        val readings = OdometerReadings.of(toldNow, fromCar(64_300).copy(at = now - 1.days))
        assertEquals(toldNow, readings.current)
    }

    @Test
    fun aCarReadingFarBelowTheToldOneKeepsBothFlagsTheConflictAndTrustsTheCar() {
        val readings = OdometerReadings.of(toldLastWeek, fromCar(30_000))
        assertEquals(toldLastWeek, readings.told)
        assertEquals(fromCar(30_000), readings.car)
        assertEquals(OdometerConflict(toldLastWeek, fromCar(30_000), confirmed = false), readings.conflict)
        assertEquals(fromCar(30_000), readings.current)
    }

    @Test
    fun aCarReadingFarAboveWhatTheCarCouldHaveDrivenIsAConflict() {
        val readings = OdometerReadings.of(toldLastWeek, fromCar(103_000))
        assertEquals(OdometerConflict(toldLastWeek, fromCar(103_000), confirmed = false), readings.conflict)
        assertEquals(fromCar(103_000), readings.current)
    }

    @Test
    fun aToldReadingConfirmedAfterTheCarStillConflictsAndTheCarIsStillTrusted() {
        val toldNow = OdometerReading(Miles(80_000), now, OdometerSource.Told)
        val readings = OdometerReadings.of(fromCar(30_000).copy(at = now - 1.days), toldNow)
        assertEquals(OdometerConflict(toldNow, fromCar(30_000).copy(at = now - 1.days), confirmed = true), readings.conflict)
        assertEquals(fromCar(30_000).copy(at = now - 1.days), readings.current)
        assertEquals(toldNow, readings.newest)
    }

    @Test
    fun aNewReadingReplacesOnlyTheReadingFromItsOwnSource() {
        val readings = OdometerReadings.of(toldLastWeek, fromCar(64_300)) + fromCar(64_350)
        assertEquals(toldLastWeek, readings.told)
        assertEquals(fromCar(64_350), readings.car)
    }

    @Test
    fun aConflictTheCarStartedIsNotConfirmed() {
        assertEquals(false, OdometerReadings.of(toldLastWeek, fromCar(30_000)).conflict?.confirmed)
    }

    @Test
    fun aToldReadingThatConflictsWithTheCarConfirmsTheConflict() {
        val toldAfter = OdometerReading(Miles(64_100), now, OdometerSource.Told)
        val readings = OdometerReadings.of(toldLastWeek, fromCar(30_000).copy(at = now - 1.days)) + toldAfter
        assertEquals(true, readings.conflict?.confirmed)
    }

    @Test
    fun aNewCarReadingInLineWithTheLastOneKeepsTheConfirmation() {
        val confirmed = OdometerReadings.of(fromCar(30_000).copy(at = now - 1.days), toldLastWeek.copy(at = now - 1.days + 1.hours))
        assertEquals(true, (confirmed + fromCar(30_040)).conflict?.confirmed)
    }

    @Test
    fun aCarReadingThatJumpsClearsTheConfirmationSoOttoRaisesItAgain() {
        val confirmed = OdometerReadings.of(fromCar(30_000).copy(at = now - 1.days), toldLastWeek.copy(at = now - 1.days + 1.hours))
        assertEquals(false, (confirmed + fromCar(10_000)).conflict?.confirmed)
    }

    @Test
    fun aSavedConfirmationComesBackOnlyWithAConflict() {
        assertEquals(true, OdometerReadings.saved(toldLastWeek, fromCar(30_000), conflictConfirmed = true).conflict?.confirmed)
        assertEquals(false, OdometerReadings.saved(toldLastWeek, fromCar(64_100), conflictConfirmed = true).conflictConfirmed)
    }

    @Test
    fun aSavedConfirmationWaitsForTheToldReading() {
        val early = OdometerReadings.saved(told = null, fromCar(30_000), conflictConfirmed = true)
        assertEquals(null, early.conflict)
        assertEquals(true, OdometerReadings.saved(toldLastWeek, early.car, early.conflictConfirmed).conflict?.confirmed)
        assertEquals(false, OdometerReadings.saved(toldLastWeek, car = null, conflictConfirmed = true).conflictConfirmed)
        assertEquals(OdometerReadings.None, OdometerReadings.saved(told = null, car = null, conflictConfirmed = true))
    }

    @Test
    fun noReadingsHaveNoCurrentReading() {
        assertNull(OdometerReadings.None.current)
        assertNull(OdometerReadings.None.newest)
    }
}

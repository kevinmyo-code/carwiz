package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class CountedDistanceTest {
    private val monday = Instant.parse("2026-12-07T09:00:00Z")
    private val told = OdometerReadings.of(OdometerReading(Miles(50_000), monday, OdometerSource.Told))

    private fun OdometerReadings.counted(kilometres: Int, after: Duration) = counting(DistanceCount(kilometres, monday + after))

    private fun estimated(miles: Int, after: Duration) = OdometerReading(Miles(miles), monday + after, OdometerSource.Estimated)

    @Test
    fun theDistanceTheCarCountsIsAddedToTheToldMileage() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days).counted(1_322, 9.days)
        assertEquals(estimated(50_200, 9.days), driven.current)
        assertEquals(told.told, driven.told)
        assertEquals(told.told, driven.lastRead)
    }

    @Test
    fun aCarThatHasNotMovedKeepsTheToldReading() {
        assertEquals(told.told, told.counted(1_000, 1.hours).counted(1_000, 3.days).current)
    }

    @Test
    fun aClearStartsTheCountAgainAndNeverLowersTheMileage() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days)
        assertEquals(estimated(50_100, 4.days), driven.counted(0, 4.days).current)
        assertEquals(estimated(50_150, 6.days), driven.counted(0, 4.days).counted(80, 6.days).current)
        assertEquals(estimated(50_150, 6.days), driven.counted(80, 6.days).current)
    }

    @Test
    fun aCountTheCarCouldNotHaveDrivenIsLeftOutAndTheNextGoodOneCounts() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days)
        assertEquals(driven, driven.counted(60_000, 4.days))
        assertEquals(estimated(50_200, 5.days), driven.counted(60_000, 4.days).counted(1_322, 5.days).current)
    }

    @Test
    fun aCountTakenBeforeTheTellingStartsItWhenItIsNearer() {
        val before = OdometerReadings.None.counted(1_000, (-2).hours) + OdometerReading(Miles(50_000), monday, OdometerSource.Told)
        assertEquals(estimated(50_100, 60.days), before.counted(1_161, 60.days).current)
    }

    @Test
    fun aCountTakenAfterTheTellingStartsItWhenItIsNearer() {
        val before = OdometerReadings.None.counted(1_000, (-5).days) + OdometerReading(Miles(50_000), monday, OdometerSource.Told)
        val next = before.counted(1_161, 1.hours)
        assertEquals(before.told, next.current)
        assertEquals(estimated(50_100, 2.days), next.counted(1_322, 2.days).current)
    }

    @Test
    fun aTellingTooFarFromAnyCountIsNotTheStartOfAnEstimate() {
        val late = told.counted(1_000, 8.days).counted(1_161, 9.days)
        assertNull(late.estimate)
        assertEquals(told.told, late.current)
    }

    @Test
    fun drivingFromBeforeTheTellingIsNotCountedAgain() {
        val before = OdometerReadings.None.counted(1_000, (-2).days) + OdometerReading(Miles(50_000), monday, OdometerSource.Told)
        assertNull(before.counted(2_609, 5.days).estimate)
    }

    @Test
    fun aCountFromFewerComputersIsLeftOut() {
        fun OdometerReadings.counted(kilometres: Int, after: Duration, computers: Int) = counting(DistanceCount(kilometres, monday + after, computers))
        val driven = told.counted(1_000, 1.hours, computers = 2).counted(800, 2.days, computers = 1)
        assertEquals(told.told, driven.current)
        assertEquals(estimated(50_100, 3.days), driven.counted(1_161, 3.days, computers = 2).current)
        assertNull(told.counted(800, 1.hours, computers = 1).counted(1_000, 2.days, computers = 2).estimate)
    }

    @Test
    fun aNewTellingReplacesTheEstimateAndCountingGoesOnFromIt() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days)
        val again = OdometerReading(Miles(50_090), monday + 3.days + 1.hours, OdometerSource.Told)
        assertEquals(again, (driven + again).current)
        assertEquals(estimated(50_190, 6.days), (driven + again).counted(1_322, 6.days).current)
    }

    @Test
    fun aCorrectedMileageOfTheSameTellingKeepsTheDistance() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days)
        assertEquals(estimated(60_100, 3.days), (driven + told.told!!.copy(miles = Miles(60_000))).current)
    }

    @Test
    fun aCarThatSharesItsOdometerIsNeverEstimated() {
        val fromCar = OdometerReading(Miles(50_120), monday + 4.days, OdometerSource.Car)
        val driven = told.counted(1_000, 1.hours).counted(1_161, 3.days) + fromCar
        assertEquals(fromCar, driven.current)
        assertEquals(fromCar, driven.counted(1_322, 5.days).current)
    }

    @Test
    fun ottoAsksForTheMileageAgainOnlyWhenTheEstimateIsOld() {
        val driven = told.counted(1_000, 1.hours).counted(1_161, 25.days)
        fun gap(after: Duration) = criticalGaps(null, driven, emptyMap(), monday + after).singleOrNull { it.detail == CriticalDetail.Odometer }
        assertNull(gap(40.days))
        assertEquals(CriticalGap.StaleOdometer(estimated(50_100, 25.days)), gap(56.days))
    }

    @Test
    fun aCountThatNeverMovesDoesNotStopOttoFromAskingAgain() {
        val stuck = told.counted(0, 1.hours).counted(0, 31.days)
        assertEquals(CriticalGap.StaleOdometer(told.told!!), criticalGaps(null, stuck, emptyMap(), monday + 31.days).last())
    }
}

package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class OdometerCheckTest {
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val lastWeek = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told)

    @Test
    fun aFirstReadingUpToTheCapIsPlausible() {
        assertEquals(OdometerCheck.Plausible, checkOdometer(Miles(5), last = null, now))
        assertEquals(OdometerCheck.Plausible, checkOdometer(Miles(MOST_MILES_ON_A_FIRST_READING), last = null, now))
    }

    @Test
    fun aFirstReadingAboveTheCapIsHeldBack() {
        assertEquals(OdometerCheck.FirstReadingTooHigh, checkOdometer(Miles(MOST_MILES_ON_A_FIRST_READING + 1), last = null, now))
    }

    @Test
    fun aReadingALittleBelowTheLastIsTakenAsRounding() {
        assertEquals(OdometerCheck.Plausible, checkOdometer(Miles(64_000 - ODOMETER_ROUNDING_SLACK_MILES), lastWeek, now))
    }

    @Test
    fun aReadingFarBelowTheLastIsHeldBack() {
        assertEquals(OdometerCheck.FarBelowLast(lastWeek), checkOdometer(Miles(6_400), lastWeek, now))
        assertEquals(OdometerCheck.FarBelowLast(lastWeek), checkOdometer(Miles(64_000 - ODOMETER_ROUNDING_SLACK_MILES - 1), lastWeek, now))
    }

    @Test
    fun aReadingUpToADaysDrivingForEachDayPassedIsPlausible() {
        assertEquals(OdometerCheck.Plausible, checkOdometer(Miles(64_000 + 7 * MOST_MILES_IN_A_DAY), lastWeek, now))
    }

    @Test
    fun aReadingFurtherAboveTheLastThanTheCarCouldHaveDrivenIsHeldBack() {
        assertEquals(OdometerCheck.TooFarAboveLast(lastWeek), checkOdometer(Miles(640_000), lastWeek, now))
        assertEquals(OdometerCheck.TooFarAboveLast(lastWeek), checkOdometer(Miles(64_000 + 7 * MOST_MILES_IN_A_DAY + 1), lastWeek, now))
    }

    @Test
    fun aReadingTheSameDayAllowsADaysDriving() {
        val thisMorning = OdometerReading(Miles(64_000), now - 2.hours, OdometerSource.Told)
        assertEquals(OdometerCheck.Plausible, checkOdometer(Miles(64_900), thisMorning, now))
        assertEquals(OdometerCheck.TooFarAboveLast(thisMorning), checkOdometer(Miles(65_001), thisMorning, now))
    }
}

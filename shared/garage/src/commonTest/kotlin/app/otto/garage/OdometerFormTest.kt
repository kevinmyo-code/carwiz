package app.otto.garage

import app.otto.model.Miles
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

class OdometerFormTest {
    private val now = at(1_700_000_000)
    private val lastWeek = OdometerReading(Miles(93_342), now - 7.days, OdometerSource.Car)

    private fun read(typed: String, last: OdometerReading? = lastWeek, units: Units = Units.UsCustomary) = readOdometerForm(typed, last, units, now)

    @Test
    fun aBlankFieldIsEmpty() {
        assertEquals(OdometerFormRead.Empty, read("  "))
    }

    @Test
    fun aReadingTypedWithCommasReadsInMiles() {
        assertEquals(OdometerFormRead.Ready(Miles(93_700), OdometerCheck.Plausible), read("93,700"))
    }

    @Test
    fun kilometresTurnIntoMiles() {
        assertEquals(OdometerFormRead.Ready(Miles(62_137), OdometerCheck.Plausible), read("100000", last = null, units = Units.Metric))
    }

    @Test
    fun wordsAndNegativeNumbersAreWrong() {
        assertEquals(OdometerFormRead.Wrong, read("lots"))
        assertEquals(OdometerFormRead.Wrong, read("-4"))
    }

    @Test
    fun moreThanAnyOdometerShowsIsWrongEvenWithAnEarlierReading() {
        assertEquals(OdometerFormRead.Wrong, read("2000000"))
    }

    @Test
    fun aReadingFarBelowTheLastOneCarriesTheCheck() {
        assertEquals(OdometerFormRead.Ready(Miles(9_334), OdometerCheck.FarBelowLast(lastWeek)), read("9334"))
    }

    @Test
    fun aReadingTooFarAboveTheLastOneCarriesTheCheck() {
        assertEquals(OdometerFormRead.Ready(Miles(193_342), OdometerCheck.TooFarAboveLast(lastWeek)), read("193342"))
    }

    @Test
    fun aMileageFarAboveTheLastReadingIsTooHigh() {
        assertEquals(true, mileageTooHigh("990,000", lastWeek, Units.UsCustomary, now))
        assertEquals(false, mileageTooHigh("93,700", lastWeek, Units.UsCustomary, now))
        assertEquals(false, mileageTooHigh("990,000", last = null, Units.UsCustomary, now))
    }
}

package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CriticalGapsTest {
    private val now = Instant.fromEpochSeconds(1_800_000_000)
    private val accord = CarDetails("HONDA", "Accord", 2003, Engine.Combustion(3.0, 6), Fuel.Gasoline)
    private val freshReading = OdometerReading(Miles(120_000), now - 2.days)

    private fun gaps(
        details: CarDetails?,
        odometer: OdometerReading? = freshReading,
        milesNow: Miles? = null,
        notKnown: Map<CriticalDetail, Instant> = emptyMap(),
    ) = criticalGaps(details, odometer, notKnown, now, milesNow)

    private fun missing(vararg details: CriticalDetail) = details.map { CriticalGap.Missing(it) }

    @Test
    fun aFullDecodeWithAFreshReadingNeedsNothing() {
        assertEquals(emptyList(), gaps(accord))
    }

    @Test
    fun noDecodeNeedsEveryCarDetail() {
        assertEquals(
            missing(CriticalDetail.Make, CriticalDetail.Model, CriticalDetail.Year, CriticalDetail.Engine, CriticalDetail.Fuel),
            gaps(null),
        )
    }

    @Test
    fun aPartialDecodeNeedsOnlyTheBlankDetails() {
        val partial = CarDetails("VOLKSWAGEN", model = null, year = 1999, engine = null, fuel = null)
        assertEquals(missing(CriticalDetail.Model, CriticalDetail.Engine, CriticalDetail.Fuel), gaps(partial))
    }

    @Test
    fun anElectricMotorCountsAsTheEngine() {
        val tesla = CarDetails("TESLA", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric)
        assertEquals(emptyList(), gaps(tesla))
    }

    @Test
    fun anOdometerNeverGivenIsMissing() {
        assertEquals(missing(CriticalDetail.Odometer), gaps(accord, odometer = null))
    }

    @Test
    fun aReadingThirtyDaysOldIsStillFresh() {
        assertEquals(emptyList(), gaps(accord, OdometerReading(Miles(120_000), now - 30.days)))
    }

    @Test
    fun aReadingOverThirtyDaysOldIsStale() {
        val old = OdometerReading(Miles(120_000), now - 30.days - 1.seconds)
        assertEquals(listOf(CriticalGap.StaleOdometer(old)), gaps(accord, old))
    }

    @Test
    fun aThousandMilesSinceTheReadingIsStillFresh() {
        assertEquals(emptyList(), gaps(accord, milesNow = Miles(121_000)))
    }

    @Test
    fun overAThousandMilesSinceTheReadingIsStale() {
        assertEquals(listOf(CriticalGap.StaleOdometer(freshReading)), gaps(accord, milesNow = Miles(121_001)))
    }

    @Test
    fun milesDecideOnlyWhenTheCarReportsThem() {
        assertEquals(emptyList(), gaps(accord, milesNow = null))
    }

    @Test
    fun aPartialDecodeAndAStaleReadingAreListedTogether() {
        val old = OdometerReading(Miles(50_000), now - 90.days)
        val noEngine = accord.copy(engine = null)
        assertEquals(missing(CriticalDetail.Engine) + CriticalGap.StaleOdometer(old), gaps(noEngine, old))
    }

    @Test
    fun aDetailTheUserDidNotKnowIsNoGapForThirtyDays() {
        val noEngine = accord.copy(engine = null)
        val notKnown = mapOf(CriticalDetail.Engine to now - 30.days)
        assertEquals(emptyList(), gaps(noEngine, notKnown = notKnown))
        assertEquals(listOf(CriticalDetail.Engine), notKnownDetails(noEngine, freshReading, notKnown, now, milesNow = null))
    }

    @Test
    fun aDetailTheUserDidNotKnowIsAskedAgainAfterThirtyDays() {
        val noEngine = accord.copy(engine = null)
        val notKnown = mapOf(CriticalDetail.Engine to now - 30.days - 1.seconds)
        assertEquals(missing(CriticalDetail.Engine), gaps(noEngine, notKnown = notKnown))
        assertEquals(emptyList(), notKnownDetails(noEngine, freshReading, notKnown, now, milesNow = null))
    }

    @Test
    fun anOdometerTheUserDidNotKnowIsAskedAgainByTheOdometerRule() {
        assertEquals(emptyList(), gaps(accord, odometer = null, notKnown = mapOf(CriticalDetail.Odometer to now - 30.days)))
        assertEquals(missing(CriticalDetail.Odometer), gaps(accord, odometer = null, notKnown = mapOf(CriticalDetail.Odometer to now - 30.days - 1.seconds)))
    }

    @Test
    fun aDetailNoLongerUnknownIsNotListedAsNotKnown() {
        val notKnown = mapOf(CriticalDetail.Engine to now - 1.days)
        assertEquals(emptyList(), notKnownDetails(accord, freshReading, notKnown, now, milesNow = null))
    }
}

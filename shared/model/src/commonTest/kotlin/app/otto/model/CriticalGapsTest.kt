package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CriticalGapsTest {
    private val now = Instant.fromEpochSeconds(1_800_000_000)
    private val accord = CarDetails("HONDA", "Accord", 2003, Engine.Combustion(3.0, 6), Fuel.Gasoline)
    private val freshReading = told(120_000, now - 2.days)

    private fun told(miles: Int, at: Instant) = OdometerReading(Miles(miles), at, OdometerSource.Told)

    private fun fromCar(miles: Int, at: Instant) = OdometerReading(Miles(miles), at, OdometerSource.Car)

    private fun gaps(
        details: CarDetails?,
        odometer: OdometerReading? = freshReading,
        notKnown: Map<CriticalDetail, Instant> = emptyMap(),
    ) = criticalGaps(details, OdometerReadings.of(odometer), notKnown, now)

    private fun gaps(details: CarDetails?, odometers: OdometerReadings) = criticalGaps(details, odometers, emptyMap(), now)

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
        assertEquals(emptyList(), gaps(accord, told(120_000, now - 30.days)))
    }

    @Test
    fun aReadingOverThirtyDaysOldIsStale() {
        val old = told(120_000, now - 30.days - 1.seconds)
        assertEquals(listOf(CriticalGap.StaleOdometer(old)), gaps(accord, old))
    }

    @Test
    fun aFreshReadingFromTheCarMeansOttoNeedNotAsk() {
        val stale = told(100_000, now - 90.days)
        assertEquals(emptyList(), gaps(accord, OdometerReadings.of(stale, fromCar(120_000, now - 1.days))))
    }

    @Test
    fun aReadingFromTheCarOverThirtyDaysOldIsStale() {
        val old = fromCar(120_000, now - 31.days)
        assertEquals(listOf(CriticalGap.StaleOdometer(old)), gaps(accord, OdometerReadings.of(old)))
    }

    @Test
    fun inAConflictAFreshToldReadingMeansOttoNeedNotAskAgain() {
        val conflict = OdometerReadings.of(told(80_000, now - 1.days), fromCar(30_000, now - 40.days))
        assertNotNull(conflict.conflict)
        assertEquals(emptyList(), gaps(accord, conflict))
    }

    @Test
    fun aPartialDecodeAndAStaleReadingAreListedTogether() {
        val old = told(50_000, now - 90.days)
        val noEngine = accord.copy(engine = null)
        assertEquals(missing(CriticalDetail.Engine) + CriticalGap.StaleOdometer(old), gaps(noEngine, old))
    }

    @Test
    fun aDetailTheUserDidNotKnowIsNoGapForThirtyDays() {
        val noEngine = accord.copy(engine = null)
        val notKnown = mapOf(CriticalDetail.Engine to now - 30.days)
        assertEquals(emptyList(), gaps(noEngine, notKnown = notKnown))
        assertEquals(listOf(CriticalDetail.Engine), notKnownDetails(noEngine, OdometerReadings.of(freshReading), notKnown, now))
    }

    @Test
    fun aDetailTheUserDidNotKnowIsAskedAgainAfterThirtyDays() {
        val noEngine = accord.copy(engine = null)
        val notKnown = mapOf(CriticalDetail.Engine to now - 30.days - 1.seconds)
        assertEquals(missing(CriticalDetail.Engine), gaps(noEngine, notKnown = notKnown))
        assertEquals(emptyList(), notKnownDetails(noEngine, OdometerReadings.of(freshReading), notKnown, now))
    }

    @Test
    fun anOdometerTheUserDidNotKnowIsAskedAgainByTheOdometerRule() {
        assertEquals(emptyList(), gaps(accord, odometer = null, notKnown = mapOf(CriticalDetail.Odometer to now - 30.days)))
        assertEquals(missing(CriticalDetail.Odometer), gaps(accord, odometer = null, notKnown = mapOf(CriticalDetail.Odometer to now - 30.days - 1.seconds)))
    }

    @Test
    fun aDetailNoLongerUnknownIsNotListedAsNotKnown() {
        val notKnown = mapOf(CriticalDetail.Engine to now - 1.days)
        assertEquals(emptyList(), notKnownDetails(accord, OdometerReadings.of(freshReading), notKnown, now))
    }
}

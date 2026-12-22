package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class ServiceOdometerTest {
    private val chicago = TimeZone.of("America/Chicago")
    private val now = Instant.parse("2026-12-23T02:30:00Z")
    private val today = LocalDate(2026, 12, 22)
    private val civic = CarId("civic")
    private val parked = Garage().add(civic, "Civic")

    private fun service(miles: Int?, done: DoneWhen = DoneWhen.On(today)) =
        ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), done, miles?.let(::Miles), EntrySource.App)

    private fun Garage.read(miles: Int, at: Instant, source: OdometerSource = OdometerSource.Told) = readOdometer(civic, OdometerReading(Miles(miles), at, source))

    private fun Garage.log(entry: ServiceEntry) = logService(civic, entry, now, chicago)

    private fun Garage.edit(was: ServiceEntry, entry: ServiceEntry) = editService(civic, 0, was, entry, now + 1.hours, chicago)

    private val Garage.odometer get() = car(civic)!!.odometers.current

    private fun told(miles: Int, at: Instant = now) = OdometerReading(Miles(miles), at, OdometerSource.Told)

    @Test
    fun aServiceDoneTodayMovesTheOdometerToItsMileage() {
        assertEquals(told(48_310), parked.read(48_000, now - 1.hours).log(service(48_310)).odometer)
        assertEquals(told(48_310), parked.read(48_000, now - 1.hours, OdometerSource.Car).log(service(48_310)).odometer)
    }

    @Test
    fun aServiceGivesTheOdometerOfACarThatHadNone() {
        assertEquals(told(48_310), parked.log(service(48_310)).odometer)
    }

    @Test
    fun aServiceOfAnEarlierDayIsReadAtTheEndOfThatDay() {
        val yesterday = DoneWhen.On(LocalDate(2026, 12, 21))
        assertEquals(told(48_310, Instant.parse("2026-12-22T06:00:00Z")), parked.read(48_000, now - 5.days).log(service(48_310, yesterday)).odometer)
    }

    @Test
    fun aServiceFromBeforeTheLastReadingLeavesTheOdometerAlone() {
        val read = parked.read(48_000, now - 2.days)
        assertEquals(read.odometer, read.log(service(48_310, DoneWhen.On(LocalDate(2026, 12, 10)))).odometer)
    }

    @Test
    fun aServiceOverAMonthOldSaysNothingAboutTheOdometerToday() {
        assertEquals(null, parked.log(service(30_000, DoneWhen.On(LocalDate(2024, 5, 1)))).odometer)
        assertEquals(null, parked.log(service(30_000, DoneWhen.About(2, now))).odometer)
    }

    @Test
    fun aMileageThatIsNotAheadOrNotPlausibleLeavesTheOdometerAlone() {
        val read = parked.read(48_000, now - 1.days)
        for (miles in listOf(null, 47_900, 48_000, 480_000)) assertEquals(read.odometer, read.log(service(miles)).odometer)
        assertEquals(null, parked.log(service(4_800_000)).odometer)
    }

    @Test
    fun theNextReadingFromTheCarWins() {
        val scanned = parked.log(service(48_310)).read(48_312, now + 1.days, OdometerSource.Car)
        assertEquals(OdometerReading(Miles(48_312), now + 1.days, OdometerSource.Car), scanned.odometer)
    }

    @Test
    fun aCorrectedMileageCorrectsTheOdometerThatItGave() {
        val typo = service(48_910)
        val logged = parked.read(48_000, now - 1.days).log(typo)
        assertEquals(told(48_190), logged.edit(typo, service(48_190)).odometer)
        assertEquals(told(49_100), logged.edit(typo, service(49_100)).odometer)
        assertEquals(told(48_910), logged.edit(typo, service(null)).odometer)
        assertEquals(told(48_910), logged.edit(typo, service(4_800_000)).odometer)
    }

    @Test
    fun aCorrectedMileageLeavesAReadingThatCameFromElsewhere() {
        val filledIn = service(48_000)
        val logged = parked.read(48_000, now - 5.days).log(filledIn)
        assertEquals(told(48_000, now - 5.days), logged.edit(filledIn, service(47_800)).odometer)
        assertEquals(told(48_200, now + 1.hours), logged.edit(filledIn, service(48_200)).odometer)
    }
}

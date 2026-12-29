package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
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

    private fun Garage.edit(was: ServiceEntry, entry: ServiceEntry) = editService(civic, was, entry, now + 1.hours, chicago)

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

    private fun Garage.delete(entry: ServiceEntry) = deleteService(civic, entry, now + 1.hours, chicago)

    private fun daysAgo(days: Int) = DoneWhen.On(LocalDate(2026, 12, 22 - days))

    @Test
    fun deletingTheServiceThatMovedTheOdometerBringsBackTheReadingFromBefore() {
        val typo = service(48_910)
        assertEquals(told(48_000, now - 1.days), parked.read(48_000, now - 1.days).log(typo).delete(typo).odometer)
        assertEquals(null, parked.log(typo).delete(typo).odometer)
        val scanned = parked.read(48_000, now - 1.days, OdometerSource.Car)
        assertEquals(scanned.odometer, scanned.log(typo).delete(typo).odometer)
    }

    @Test
    fun deletingACorrectedServiceStillBringsBackTheReadingFromBefore() {
        val typo = service(48_910)
        val corrected = service(48_190)
        assertEquals(told(48_000, now - 1.days), parked.read(48_000, now - 1.days).log(typo).edit(typo, corrected).delete(corrected).odometer)
    }

    @Test
    fun deletingAServiceFallsBackToTheServicesThatAreLeft() {
        val first = service(48_200, daysAgo(3))
        val second = service(48_400, daysAgo(2))
        val logged = parked.read(48_000, now - 5.days).log(first).log(second)
        assertEquals(Miles(48_200), logged.delete(second).odometer?.miles)
        assertEquals(told(48_000, now - 5.days), logged.delete(second).delete(first).odometer)
        assertEquals(told(48_000, now - 5.days), logged.delete(first).delete(second).odometer)
    }

    @Test
    fun aMistypedMileageIsStillCorrectedOrTakenBackAfterTheDayIsCorrected() {
        val typo = service(52_000)
        val onItsDay = service(52_000, daysAgo(1))
        val edited = parked.read(48_000, now - 5.days).log(typo).edit(typo, onItsDay)
        assertEquals(told(52_000, Instant.parse("2026-12-22T06:00:00Z")), edited.odometer)
        assertEquals(Miles(48_200), edited.edit(onItsDay, service(48_200, daysAgo(1))).odometer?.miles)
        assertEquals(told(48_000, now - 5.days), edited.delete(onItsDay).odometer)
    }

    @Test
    fun aServiceMovedToADayBeforeTheLastReadingGivesTheOdometerBack() {
        val oil = service(48_310)
        val read = parked.read(48_000, now - 2.days)
        assertEquals(read.odometer, read.log(oil).edit(oil, service(48_310, daysAgo(10))).odometer)
    }

    @Test
    fun correctingTheDayAndTheMileageAtOnceKeepsTheReadingFromBefore() {
        val typo = service(52_000)
        val right = service(48_200, daysAgo(1))
        val edited = parked.read(48_000, now - 5.days).log(typo).edit(typo, right)
        assertEquals(Miles(48_200), edited.odometer?.miles)
        assertEquals(told(48_000, now - 5.days), edited.delete(right).odometer)
    }

    @Test
    fun deletingAServiceDoesNotBringUpTheMileageOfAServiceThatWasOldWhenLogged() {
        val typo = service(52_000)
        assertEquals(null, parked.log(service(30_000, DoneWhen.On(LocalDate(2024, 5, 1)))).log(typo).delete(typo).odometer)
    }

    @Test
    fun deletingAServiceBringsBackTheMileageOfAServiceThatHasGrownOldSince() {
        val twoMonthsAgo = now - 60.days
        val first = service(48_000, DoneWhen.On(LocalDate(2026, 10, 23)))
        val logged = parked.logService(civic, first, twoMonthsAgo, chicago)
        val typo = service(52_000)
        assertEquals(Miles(48_000), logged.odometer?.miles)
        assertEquals(logged.odometer, logged.log(typo).delete(typo).odometer)
    }

    @Test
    fun deletingAServiceLeavesAReadingThatCameFromElsewhere() {
        val oil = service(48_310)
        val read = parked.log(oil).read(48_400, now + 1.hours)
        assertEquals(told(48_400, now + 1.hours), read.delete(oil).odometer)
        val filledIn = service(48_000)
        assertEquals(told(48_000), parked.read(48_000, now).log(filledIn).delete(filledIn).odometer)
    }

    @Test
    fun deletingOneOfTwoEqualServicesKeepsTheOdometer() {
        val oil = service(48_310)
        assertEquals(told(48_310), parked.log(oil).log(oil).delete(oil).odometer)
    }

    @Test
    fun aMileageSavedBeforeOttoKeptTheEarlierOneStays() {
        val oil = service(48_310)
        val logged = parked.log(oil)
        val older = logged.copy(cars = logged.cars.map { it.copy(odometers = OdometerReadings.of(it.odometers.told)) })
        assertEquals(told(48_310), older.delete(oil).odometer)
    }

    @Test
    fun theReadingFromBeforeSurvivesTheGarageFileAndSync() {
        val typo = service(48_910)
        val car = parked.read(48_000, now - 1.days).log(typo).car(civic)!!
        assertEquals(car.odometers, CarRecord.of(car).car().odometers)
        val piece = car.pieces().filterIsInstance<CarPiece.OdometerTold>().single()
        assertEquals(piece, (readPart(car.accountId.key(piece), piece.body()) as GaragePart.OfCar).piece)
        assertEquals(car.odometers, parked.car(civic)!!.placing(listOf(piece)).odometers)
    }
}

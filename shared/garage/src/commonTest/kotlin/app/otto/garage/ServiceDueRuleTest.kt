package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class ServiceDueRuleTest {
    private val now = Instant.parse("2026-12-18T00:00:00Z")

    private fun entry(item: ServiceItem, day: LocalDate, miles: Int? = null) = ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(day), miles?.let(::Miles), EntrySource.Call)

    private fun odometer(miles: Int) = OdometerReading(Miles(miles), now, OdometerSource.Told)

    private fun due(vararg entries: ServiceEntry, odometer: OdometerReading? = null, oilEvery: ServiceInterval? = null): Map<ServiceItem, ServiceDue> =
        serviceDue(MaintenanceLog(entries.toList()).withIntervals(listOfNotNull(oilEvery?.let { ServiceItem.OilChange to it }).toMap()), odometer, now).associateBy { it.item }

    private fun every(miles: Int? = null, months: Int? = null) = checkNotNull(ServiceInterval.of(miles?.let(::Miles), months))

    @Test
    fun anItemNeverLoggedHasNoHistory() {
        assertEquals(ServiceItem.entries.map(ServiceDue::NoHistory), serviceDue(MaintenanceLog(), odometer(60_000), now))
    }

    @Test
    fun aDescribedEntryCountsTowardNoDueItem() {
        val oilChangeInWords = ServiceEntry(checkNotNull(ServiceWork.Described.of("Oil change")), DoneWhen.On(LocalDate(2026, 12, 1)), null, EntrySource.App)
        assertEquals(ServiceItem.entries.map(ServiceDue::NoHistory), serviceDue(MaintenanceLog(listOf(oilChangeInWords)), odometer(60_000), now))
    }

    @Test
    fun anOilChangeOlderThanSixMonthsIsOverdueByTheDaysPastIt() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 5, 1), miles = 61_500)
        assertEquals(ServiceDue.Overdue(ServiceItem.OilChange, milesOver = null, daysOver = 48), due(oil, odometer = odometer(62_000))[ServiceItem.OilChange])
    }

    @Test
    fun anOilChangeDrivenPastFiveThousandMilesIsOverdueByTheMilesPastIt() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        assertEquals(ServiceDue.Overdue(ServiceItem.OilChange, milesOver = Miles(200), daysOver = null), due(oil, odometer = odometer(66_700))[ServiceItem.OilChange])
    }

    @Test
    fun withinFiveHundredMilesOrThirtyDaysAServiceIsDueSoon() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 11, 18), miles = 61_500)
        val tires = entry(ServiceItem.TireRotation, LocalDate(2026, 7, 2))
        val due = due(oil, tires, odometer = odometer(66_100))
        assertEquals(ServiceDue.DueSoon(ServiceItem.OilChange, Miles(400), daysLeft = 152), due[ServiceItem.OilChange])
        assertEquals(ServiceDue.DueSoon(ServiceItem.TireRotation, milesLeft = null, daysLeft = 13), due[ServiceItem.TireRotation])
    }

    @Test
    fun brakePadsAreCheckedEveryTwentyFiveThousandMilesOrTwoYears() {
        val pads = entry(ServiceItem.BrakePads, LocalDate(2025, 12, 18), miles = 40_000)
        assertEquals(ServiceDue.NotDue(ServiceItem.BrakePads, Miles(15_000), daysLeft = 365), due(pads, odometer = odometer(50_000))[ServiceItem.BrakePads])
    }

    @Test
    fun theNewestEntryForAnItemDecides() {
        val old = entry(ServiceItem.OilChange, LocalDate(2026, 5, 1), miles = 50_000)
        val fresh = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        assertEquals(ServiceDue.NotDue(ServiceItem.OilChange, Miles(4_500), daysLeft = 121), due(fresh, old, odometer = odometer(62_000))[ServiceItem.OilChange])
    }

    @Test
    fun aMissingMileageOnEitherSideGoesByMonthsOnly() {
        val withMiles = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        val noMiles = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18))
        val monthsOnly = ServiceDue.NotDue(ServiceItem.OilChange, milesLeft = null, daysLeft = 121)
        assertEquals(monthsOnly, due(withMiles, odometer = null)[ServiceItem.OilChange])
        assertEquals(monthsOnly, due(noMiles, odometer = odometer(70_000))[ServiceItem.OilChange])
    }

    @Test
    fun anOdometerBelowTheServiceMileageGoesByMonthsOnly() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        assertEquals(ServiceDue.NotDue(ServiceItem.OilChange, milesLeft = null, daysLeft = 121), due(oil, odometer = odometer(60_000))[ServiceItem.OilChange])
    }

    @Test
    fun aCarGoesByItsCurrentOdometer() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        val civic = CarId("civic")
        val car = Garage().add(civic, "Civic").logService(civic, oil).car(civic)!!.copy(odometers = OdometerReadings.of(odometer(66_700)))
        assertEquals(ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = null), car.serviceDue(now).first { it.item == ServiceItem.OilChange })
    }

    @Test
    fun aCarsOwnIntervalDecidesInPlaceOfTheDefault() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        assertEquals(ServiceDue.Overdue(ServiceItem.OilChange, Miles(500), daysOver = 30), due(oil, odometer = odometer(65_000), oilEvery = every(3_000, months = 1))[ServiceItem.OilChange])
    }

    @Test
    fun aMilesOnlyIntervalHasNoDateBound() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2024, 1, 1), miles = 61_500)
        assertEquals(ServiceDue.DueSoon(ServiceItem.OilChange, Miles(300), daysLeft = null), due(oil, odometer = odometer(71_200), oilEvery = every(miles = 10_000))[ServiceItem.OilChange])
        assertEquals(ServiceDue.NotDue(ServiceItem.OilChange, Miles(8_000), daysLeft = null), due(oil, odometer = odometer(63_500), oilEvery = every(miles = 10_000))[ServiceItem.OilChange])
    }

    @Test
    fun aMonthsOnlyIntervalHasNoMilesBound() {
        val oil = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        assertEquals(ServiceDue.NotDue(ServiceItem.OilChange, milesLeft = null, daysLeft = 121), due(oil, odometer = odometer(90_000), oilEvery = every(months = 6))[ServiceItem.OilChange])
    }

    @Test
    fun aMilesOnlyIntervalWithNoMilesToCountFromIsNotKnown() {
        val withMiles = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18), miles = 61_500)
        val noMiles = entry(ServiceItem.OilChange, LocalDate(2026, 10, 18))
        val milesOnly = every(miles = 10_000)
        assertEquals(ServiceDue.MilesNotKnown(ServiceItem.OilChange), due(withMiles, odometer = null, oilEvery = milesOnly)[ServiceItem.OilChange])
        assertEquals(ServiceDue.MilesNotKnown(ServiceItem.OilChange), due(noMiles, odometer = odometer(70_000), oilEvery = milesOnly)[ServiceItem.OilChange])
    }
}

package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class PartHistoryTest {
    private val now = Instant.parse("2026-12-18T00:00:00Z")
    private val rotation = entry(ServiceWork.Listed(ServiceItem.TireRotation), LocalDate(2026, 5, 1))
    private val newTires = entry(checkNotNull(ServiceWork.Described.of("Two new tires")), LocalDate(2026, 11, 2))
    private val oil = entry(ServiceWork.Listed(ServiceItem.OilChange), LocalDate(2026, 12, 1))

    private fun entry(work: ServiceWork, day: LocalDate) = ServiceEntry(work, DoneWhen.On(day), null, EntrySource.App)

    private fun car(vararg entries: ServiceEntry) = SavedCar(CarId("gti"), "GTI", null, emptyList(), maintenance = MaintenanceLog(entries.toList()))

    @Test
    fun aTireShowsItsOwnDueServicesAndItsEntriesNewestFirst() {
        val tire = car(rotation, oil, newTires).partHistory(CarPart.Tire, now)
        assertEquals(
            listOf(ServiceDue.Overdue(ServiceItem.TireRotation, milesOver = null, daysOver = 48), ServiceDue.NoHistory(ServiceItem.BrakePads)),
            tire.due,
        )
        assertEquals(listOf(newTires, rotation), tire.done)
    }

    @Test
    fun aTireWithNothingLoggedStillListsItsServices() {
        val tire = car(oil).partHistory(CarPart.Tire, now)
        assertEquals(PartHistory(listOf(ServiceDue.NoHistory(ServiceItem.TireRotation), ServiceDue.NoHistory(ServiceItem.BrakePads)), emptyList()), tire)
    }

    @Test
    fun aPartWithNoServiceOfItsOwnHasNothingDue() {
        assertEquals(PartHistory(emptyList(), emptyList()), car(rotation, oil).partHistory(CarPart.Windshield, now))
    }
}

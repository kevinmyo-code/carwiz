package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class ServiceDoneFormTest {
    private val today = LocalDate(2026, 12, 18)
    private val now = Instant.parse("2026-12-18T15:00:00Z")
    private val odometer = OdometerReading(Miles(62_137), now, OdometerSource.Car)

    private fun ticked(item: ServiceItem, odometer: Miles?, units: Units = Units.UsCustomary) =
        LogbookForm.serviceDone(item, today, odometer, units).read(today, units)

    @Test
    fun aTickedServiceReadsAsThatItemDoneTodayAtTheOdometer() {
        assertEquals(
            LogbookFormRead.Ready(ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(today), Miles(62_137), EntrySource.App)),
            ticked(ServiceItem.OilChange, odometer.miles),
        )
    }

    @Test
    fun theMileageStartsAtTheOdometerInThePhonesUnit() {
        val form = LogbookForm.serviceDone(ServiceItem.TireRotation, today, odometer.miles, Units.Metric)
        assertEquals("100000", form.mileage)
        assertEquals(Miles(62_137), (form.read(today, Units.Metric) as LogbookFormRead.Ready).entry.mileage)
    }

    @Test
    fun withNoOdometerTheMileageStartsEmptyAndTheEntryStillReads() {
        assertEquals("", LogbookForm.serviceDone(ServiceItem.BrakePads, today, null, Units.UsCustomary).mileage)
        assertEquals(null, (ticked(ServiceItem.BrakePads, null) as LogbookFormRead.Ready).entry.mileage)
    }

    @Test
    fun aTickedServiceKeepsItsItemWhateverTheUserChangesElsewhere() {
        val form = LogbookForm.serviceDone(ServiceItem.OilChange, today, odometer.miles, Units.UsCustomary).copy(day = LocalDate(2026, 12, 1), mileage = "")
        assertEquals<ServiceWork>(ServiceWork.Listed(ServiceItem.OilChange), (form.read(today, Units.UsCustomary) as LogbookFormRead.Ready).entry.work)
    }

    @Test
    fun loggingATickedServiceResetsThatItemsCountdown() {
        val oldOil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2025, 11, 1)), Miles(50_000), EntrySource.Call)
        val before = MaintenanceLog(listOf(oldOil))
        assertIs<ServiceDue.Overdue>(dueFor(before, ServiceItem.OilChange))
        assertIs<ServiceDue.NoHistory>(dueFor(before, ServiceItem.TireRotation))

        val after = listOf(ServiceItem.OilChange, ServiceItem.TireRotation).fold(before) { log, item ->
            log.logged((ticked(item, odometer.miles) as LogbookFormRead.Ready).entry)
        }

        assertIs<ServiceDue.NotDue>(dueFor(after, ServiceItem.OilChange))
        assertIs<ServiceDue.NotDue>(dueFor(after, ServiceItem.TireRotation))
        assertIs<ServiceDue.NoHistory>(dueFor(after, ServiceItem.BrakePads))
    }

    private fun dueFor(log: MaintenanceLog, item: ServiceItem): ServiceDue = serviceDue(log, odometer, now).single { it.item == item }
}

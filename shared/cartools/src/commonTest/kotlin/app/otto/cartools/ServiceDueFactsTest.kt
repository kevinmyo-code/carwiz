package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class ServiceDueFactsTest {
    private val civic = CarId("civic")
    private val now = Instant.parse("2026-12-18T00:00:00Z")

    private fun facts(done: LocalDate): String {
        val garage = Garage().add(civic, "Civic").logService(civic, ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(done), Miles(61_500), EntrySource.Call), now, TimeZone.UTC)
        return OttoBrief.facts(carSnapshot(garage, now, Units.UsCustomary), AdapterSeen.Never, "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
    }

    @Test
    fun anOverdueOilChangeInTheGarageReachesTheCallFacts() {
        val facts = facts(LocalDate(2026, 5, 1))
        assertTrue("- Service due: oil change, overdue by about 48 days." in facts, facts)
    }

    @Test
    fun aFreshOilChangeAddsNoServiceDueLine() {
        assertFalse("Service due" in facts(LocalDate(2026, 12, 1)))
    }
}

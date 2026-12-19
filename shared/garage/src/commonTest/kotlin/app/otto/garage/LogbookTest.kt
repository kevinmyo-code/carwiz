package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class LogbookTest {
    private val civic = CarId("civic")

    @Test
    fun clearsAndServicesShareOneLogNewestFirst() {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.Call)
        val pads = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2026, 12, 1)), null, EntrySource.Call)
        val clear = CodeClear(at(1_792_000_000), listOf(DtcCode.parse("P0420")!!), ClearEnd.Cleared, null)
        val car = Garage().add(civic, "Civic").logService(civic, oil).logService(civic, pads).cleared(civic, clear).car(civic)!!
        assertEquals(listOf(LogbookRow.Service(pads), LogbookRow.Clear(clear), LogbookRow.Service(oil)), car.logbook())
    }
}

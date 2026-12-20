package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class LogbookTest {
    private val civic = CarId("civic")

    private fun code(text: String) = DtcCode.parse(text)!!

    private fun found(vararg scans: Scan) = SavedCar(civic, "Civic", civicVin, scans.toList()).logbook().filterIsInstance<LogbookRow.CodesFound>()

    @Test
    fun clearsAndServicesShareOneLogNewestFirst() {
        val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.Call)
        val pads = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.On(LocalDate(2026, 12, 1)), null, EntrySource.Call)
        val clear = CodeClear(at(1_792_000_000), listOf(code("P0420")), ClearEnd.Cleared, null)
        val car = Garage().add(civic, "Civic").logService(civic, oil).logService(civic, pads).cleared(civic, clear).car(civic)!!
        assertEquals(listOf(LogbookRow.Service(pads), LogbookRow.Clear(clear), LogbookRow.Service(oil)), car.logbook())
    }

    @Test
    fun theFirstScanWithCodesWritesThemIn() {
        assertEquals(
            listOf(LogbookRow.CodesFound(at(200), listOf(code("P0300")), miles = null)),
            found(scan(100), scan(200, carScan(stored = codes("P0300")))),
        )
    }

    @Test
    fun aScanWritesInOnlyTheCodesThePreviousScanDidNotHave() {
        val rows = found(
            scan(100, carScan(stored = codes("P0300"))),
            scan(200, carScan(stored = codes("P0300"))),
            scan(300, carScan(stored = codes("P0300", "P0420"), pending = codes("P0171"))),
        )
        assertEquals(listOf(listOf(code("P0420"), code("P0171")), listOf(code("P0300"))), rows.map { it.codes })
        assertEquals(listOf(at(300), at(100)), rows.map { it.at })
    }

    @Test
    fun aCodeThatMovesFromPendingToStoredIsNotFoundAgain() {
        assertEquals(1, found(scan(100, carScan(pending = codes("P0420"))), scan(200, carScan(stored = codes("P0420")))).size)
    }

    @Test
    fun aCodeThatWentAwayAndCameBackIsWrittenInAgain() {
        val rows = found(scan(100, carScan(stored = codes("P0300"))), scan(200), scan(300, carScan(stored = codes("P0300"))))
        assertEquals(listOf(at(300), at(100)), rows.map { it.at })
    }

    @Test
    fun aScanThatCouldNotReadTheCodesDoesNotMakeTheNextScanWriteThemInAgain() {
        val failed = carScan(stored = Reading.NotRead.TimedOut)
        assertEquals(listOf(at(100)), found(scan(100, carScan(stored = codes("P0300"))), scan(200, failed), scan(300, carScan(stored = codes("P0300")))).map { it.at })
    }

    @Test
    fun aCodeRowCarriesTheMilesTheCarReportedAtThatScan() {
        val reads = carScan(vin = civicVin, stored = codes("P0420"), odometer = kilometres(160_934.4))
        assertEquals(Miles(100_000), found(scan(100, reads)).single().miles)
    }
}

package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class SharedHistoryTest {
    private val civic = CarId("civic")
    private val details = EntryDetails(Money.ofCents(4_500), DoneBy.of("Jiffy Lube"), EntryNote.of("5W-30, gate code 4412"))
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App, details)
    private val clear = CodeClear(noon("2026-10-14"), listOf(DtcCode.parse("P0420")!!), ClearEnd.Cleared, null)
    private val typed = Garage().add(civic, "Civic", civicVin).logService(civic, oil).cleared(civic, clear).car(civic)!!
    private val scanned = typed.copy(scans = listOf(scanOn("2026-07-14", carScan(stored = codes("P0420"))), scanOn("2026-11-20")))

    private fun SavedCar.shared(share: HistoryShare = HistoryShare()) = sharedHistory(share, healthNow, TimeZone.UTC)

    @Test
    fun aBuyerSeesTheVinTheHealthAndTheWorkButNotTheOwnersDetails() {
        val shared = scanned.shared()
        assertEquals(civicVin, shared.vin?.vin)
        assertNotNull(shared.health)
        assertEquals(EntryDetails(), shared.rows.filterIsInstance<LogbookRow.Service>().single().entry.details)
        assertEquals(setOf(LeftOut.Details), shared.leftOut)
    }

    @Test
    fun theReportNamesWhatTheSellerLeftOut() {
        val shared = scanned.shared(HistoryShare(vin = false, health = false, details = false))
        assertEquals(setOf(LeftOut.Vin, LeftOut.Health, LeftOut.Details), shared.leftOut)
        assertNull(shared.vin)
        assertNull(shared.health)
        assertEquals(listOf(1), listOf(shared.rows.size))
    }

    @Test
    fun nothingIsLeftOutWhenTheCarHasNothingToHide() {
        val bare = Garage().add(civic, "Civic", vin = null).logService(civic, oil.copy(details = EntryDetails())).car(civic)!!
        assertEquals(emptySet(), bare.shared(HistoryShare(vin = false, health = false, details = false)).leftOut)
    }

    @Test
    fun aVinTypedByTheOwnerIsNotCalledReadFromTheCar() {
        assertFalse(scanned.shared().vin!!.readFromCar)
        val read = scanned.copy(scans = listOf(Scan(noon("2026-11-20"), carScan().copy(vin = Reading.Read(civicVin)))))
        assertTrue(read.shared().vin!!.readFromCar)
    }

    @Test
    fun theReportSaysHowFarBackTheScansGo() {
        assertEquals(SavedScans(2, noon("2026-07-14")), scanned.shared().scans)
        assertNull(typed.shared().scans)
    }

    @Test
    fun aCarWithNoScanAndNoEntryHasNothingToShare() {
        assertTrue(Garage().add(civic, "Civic", civicVin).car(civic)!!.shared().isEmpty)
        assertFalse(typed.shared().isEmpty)
    }

    @Test
    fun theEntryCountLeavesOutCodeRows() {
        assertEquals(1, scanned.shared().entries)
    }
}

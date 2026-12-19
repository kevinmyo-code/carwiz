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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class SharedLogbookTest {
    private val civic = CarId("civic")
    private val details = EntryDetails(Money.ofCents(4_500), DoneBy.of("Jiffy Lube"), EntryNote.of("5W-30, gate code 4412"))
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 9, 1)), null, EntrySource.App, details)
    private val clear = CodeClear(at(1_792_000_000), listOf(DtcCode.parse("P0420")!!), ClearEnd.Cleared, null)
    private val car = Garage().add(civic, "Civic", civicVin).logService(civic, oil).cleared(civic, clear).car(civic)!!

    @Test
    fun aBuyerSeesOnlyTheServiceWorkUntilTheSellerShowsMore() {
        val shared = car.sharedLogbook(LogbookShare())
        assertEquals(listOf(LogbookRow.Service(oil.copy(details = EntryDetails()))), shared.rows)
        assertNull(shared.vin)
    }

    @Test
    fun theSellerCanShowTheVinTheDetailsAndTheCodes() {
        val shared = car.sharedLogbook(LogbookShare(vin = true, details = true, codes = true))
        assertEquals(listOf(LogbookRow.Clear(clear), LogbookRow.Service(oil)), shared.rows)
        assertEquals(civicVin, shared.vin)
    }

    @Test
    fun theEntryCountLeavesOutCodeRows() {
        assertEquals(1, car.sharedLogbook(LogbookShare(codes = true)).entries)
    }
}

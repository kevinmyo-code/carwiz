package app.otto.garage

import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.sync.PartKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

private const val WIPERS = """{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123}"""

class EntryCopiesTest {
    private val wipers = wipersAWhileAgo
    private val oil = oilOnADay
    private val wipersKey: PartKey = carKey("bare", "entry", WIPERS)

    private suspend fun phoneWith(vararg entries: ServiceEntry) = SyncedPhone().holds(Garage(listOf(bareCar.copy(maintenance = MaintenanceLog(entries.toList())))))

    private suspend fun SyncedPhone.entries() = garage().car(CarId("bare"))!!.maintenance.entries

    private suspend fun SyncedPhone.takeWipers(copies: String) = take(parts(wipersKey to """{"entry":$WIPERS$copies}"""))

    @Test
    fun missingCopiesGoBehindAndTheOnesHereKeepTheirPlaces() = runTest {
        val phone = phoneWith(oil, wipers, oil)
        repeat(2) { phone.takeWipers(""","copies":3""") }
        assertEquals(listOf(oil, wipers, oil, wipers, wipers), phone.entries())
    }

    @Test
    fun theLastCopiesGoWhenThereAreTooMany() = runTest {
        val phone = phoneWith(wipers, oil, wipers, oil, wipers)
        phone.takeWipers("")
        assertEquals(listOf(wipers, oil, oil), phone.entries())
    }

    @Test
    fun removingThePartRemovesAllCopiesAndNoOtherEntry() = runTest {
        val phone = phoneWith(wipers, oil, wipers, oil)
        phone.take(remove = setOf(wipersKey))
        assertEquals(listOf(oil, oil), phone.entries())
    }

    @Test
    fun oneCopyThatIsWrittenOutIsOneCopy() = runTest {
        val phone = phoneWith(wipers, wipers)
        phone.takeWipers(""","copies":1""")
        assertEquals(listOf(wipers), phone.entries())
        assertEquals("""{"entry":$WIPERS}""", phone.parts()[wipersKey].toString())
    }

    @Test
    fun aLogbookNeverSendsMoreCopiesThanAPhoneTakes() = runTest {
        val full = phoneWith(*Array(105) { wipers })
        val next = SyncedPhone()
        next.take(full.parts())
        assertEquals(100, next.entries().size)
        full.take(next.parts())
        assertEquals(105, full.entries().size)
    }

    @Test
    fun anEntryWithAFieldFromANewerAppIsNotAddedTwice() = runTest {
        val phone = phoneWith(wipers)
        phone.take(parts(wipersKey to """{"entry":{"description":"New wipers","source":"App","monthsAgo":2,"toldAt":1700000000123,"photo":"x"},"colour":"red"}"""))
        assertEquals(listOf(wipers), phone.entries())
    }
}

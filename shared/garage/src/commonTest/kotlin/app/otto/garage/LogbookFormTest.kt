package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class LogbookFormTest {
    private val today = LocalDate(2026, 12, 18)

    private fun read(day: LocalDate = today, work: String = "New belt", mileage: String = "", units: Units = Units.UsCustomary) =
        LogbookForm(day, work, mileage).read(today, units)

    @Test
    fun aFilledFormReadsAsAnEntryTheUserAddedInTheirOwnWords() {
        val belt = checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt"))
        assertEquals(
            LogbookFormRead.Ready(ServiceEntry(belt, DoneWhen.On(LocalDate(2026, 11, 2)), Miles(63_000), EntrySource.App)),
            read(LocalDate(2026, 11, 2), " Replaced the serpentine belt ", "63,000"),
        )
    }

    @Test
    fun theMileageIsOptionalAndTypedInThePhonesUnit() {
        assertEquals(null, (read() as LogbookFormRead.Ready).entry.mileage)
        assertEquals(Miles(62_137), (read(mileage = "100000", units = Units.Metric) as LogbookFormRead.Ready).entry.mileage)
    }

    @Test
    fun noWordsAFutureDayOrAMileageThatIsNoNumberIsWrong() {
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Work)), read(work = "  "))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Day)), read(day = LocalDate(2026, 12, 19)))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Mileage)), read(mileage = "about 60k"))
    }
}

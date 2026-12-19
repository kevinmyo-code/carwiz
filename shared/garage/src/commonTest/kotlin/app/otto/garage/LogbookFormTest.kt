package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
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

    private val oilOnACall = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(2, Instant.fromEpochSeconds(1_800_000_000)), Miles(58_000), EntrySource.Call)
    private val shown = LogbookForm(LocalDate(2026, 10, 1), "Oil change", "93,342")

    private fun edit(form: LogbookForm) = form.edit(oilOnACall, shown, today, Units.Metric)

    @Test
    fun anEditThatChangesNothingKeepsTheEntryAsItWas() {
        assertEquals(LogbookFormRead.Ready(oilOnACall), edit(shown))
    }

    @Test
    fun anEditChangesOnlyTheFieldsTheUserTouchedAndKeepsWhoAddedIt() {
        val edited = (edit(shown.copy(work = "Oil and filter", day = LocalDate(2026, 9, 30))) as LogbookFormRead.Ready).entry
        assertEquals<ServiceWork?>(ServiceWork.Described.of("Oil and filter"), edited.work)
        assertEquals(DoneWhen.On(LocalDate(2026, 9, 30)), edited.done)
        assertEquals(Miles(58_000), edited.mileage)
        assertEquals(EntrySource.Call, edited.source)
    }

    @Test
    fun anEditCanClearTheMileageButNotTheWords() {
        assertEquals(null, (edit(shown.copy(mileage = "")) as LogbookFormRead.Ready).entry.mileage)
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Work, LogbookField.Mileage)), edit(shown.copy(work = " ", mileage = "lots")))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Day)), edit(shown.copy(day = LocalDate(2026, 12, 19))))
    }
}

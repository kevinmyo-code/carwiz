package app.otto.garage

import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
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
        LogbookForm(day, LogbookWork.Written(work), mileage, cost = "", doneBy = "", note = "").read(today, units)

    private fun details(cost: String = "", doneBy: String = "", note: String = "") =
        LogbookForm(today, LogbookWork.Written("New belt"), "", cost, doneBy, note).read(today, Units.UsCustomary)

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

    @Test
    fun theDetailsAreOptionalAndReadIntoTheEntry() {
        assertEquals(EntryDetails(), (read() as LogbookFormRead.Ready).entry.details)
        assertEquals(
            EntryDetails(Money.ofCents(14_850), DoneBy.of("Me"), EntryNote.of("Gates belt")),
            (details(cost = "$148.50", doneBy = " Me ", note = "Gates belt") as LogbookFormRead.Ready).entry.details,
        )
    }

    @Test
    fun aCostThatIsNoAmountOrWordsPastTheirCapAreWrong() {
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Cost)), details(cost = "about 60"))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.DoneBy)), details(doneBy = "a".repeat(DoneBy.MOST_CHARS + 1)))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Note)), details(note = "a".repeat(EntryNote.MOST_CHARS + 1)))
    }

    private val shopDetails = EntryDetails(Money.ofCents(6_199), DoneBy.of("Jiffy Lube"), EntryNote.of("5W-30"))
    private val oilOnACall = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(2, Instant.fromEpochSeconds(1_800_000_000)), Miles(58_000), EntrySource.Call, shopDetails)
    private val shown = LogbookForm(LocalDate(2026, 10, 1), LogbookWork.Written("Oil change"), "93,342", cost = "$62", doneBy = "Jiffy Lube", note = "5W-30")

    private fun edit(form: LogbookForm) = form.edit(oilOnACall, shown, today, Units.Metric)

    @Test
    fun anEditThatChangesNothingKeepsTheEntryAsItWas() {
        assertEquals(LogbookFormRead.Ready(oilOnACall), edit(shown))
    }

    @Test
    fun anEditChangesOnlyTheFieldsTheUserTouchedAndKeepsWhoAddedIt() {
        val edited = (edit(shown.copy(work = LogbookWork.Written("Oil and filter"), day = LocalDate(2026, 9, 30))) as LogbookFormRead.Ready).entry
        assertEquals<ServiceWork?>(ServiceWork.Described.of("Oil and filter"), edited.work)
        assertEquals(DoneWhen.On(LocalDate(2026, 9, 30)), edited.done)
        assertEquals(Miles(58_000), edited.mileage)
        assertEquals(EntrySource.Call, edited.source)
        assertEquals(shopDetails, edited.details)
    }

    @Test
    fun anEditKeepsAnUntouchedCostToTheCentAndReadsOnlyTheDetailsTheUserChanged() {
        val edited = (edit(shown.copy(doneBy = "Me", note = "")) as LogbookFormRead.Ready).entry
        assertEquals(EntryDetails(Money.ofCents(6_199), DoneBy.of("Me"), note = null), edited.details)
        assertEquals(Money.ofCents(7_000), (edit(shown.copy(cost = "70")) as LogbookFormRead.Ready).entry.details.cost)
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Cost)), edit(shown.copy(cost = "a lot")))
    }

    @Test
    fun anEditCanClearTheMileageButNotTheWords() {
        assertEquals(null, (edit(shown.copy(mileage = "")) as LogbookFormRead.Ready).entry.mileage)
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Work, LogbookField.Mileage)), edit(shown.copy(work = LogbookWork.Written(" "), mileage = "lots")))
        assertEquals(LogbookFormRead.Wrong(setOf(LogbookField.Day)), edit(shown.copy(day = LocalDate(2026, 12, 19))))
    }
}

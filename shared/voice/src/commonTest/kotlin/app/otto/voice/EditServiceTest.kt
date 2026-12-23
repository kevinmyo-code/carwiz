package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class EditServiceTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val book = RecordingMaintenance(logged = listOf(oilInSeptember, tiresInNovember))

    private val details = RecordingBook(last = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told))

    private suspend fun edit(vararg arguments: Pair<String, String>, car: CarSnapshot = gtiLogged(oilInSeptember, tiresInNovember), units: Units = Units.UsCustomary) =
        OttoTool.answer(ModelEvent.ToolCall("edit_service", mapOf(*arguments)), toolPorts(car = car, book = details, maintenance = book), units, now, TimeZone.UTC).told

    @Test
    fun aCorrectedMileageChangesOnlyTheMileageOfThatEntry() = runTest {
        val told = edit("entry" to "1", "mileage_miles" to "62000")
        assertEquals(listOf(oilInSeptember.copy(mileage = Miles(62_000)), tiresInNovember), book.entries)
        assertEquals(
            "Changed entry #1 in the maintenance log. It now reads: oil change on 2026-09-01, at 62000 miles. Tell the user what it says now.",
            told,
        )
    }

    @Test
    fun aCorrectedMileageTheCarCouldNotShowIsReadBackAndSavedOnlyOnceConfirmed() = runTest {
        assertEquals(
            "Not saved yet: 620000 miles is more than the car could show, since the odometer read 64000 miles told by the user on 2026-12-06. Read the entry back to the " +
                "user: oil change on 2026-09-01, at 620000 miles. Ask whether it is right. If they confirm it, send it again with confirmed true.",
            edit("entry" to "1", "mileage_miles" to "620000"),
        )
        assertEquals(listOf(oilInSeptember, tiresInNovember), book.entries)
        edit("entry" to "1", "mileage_miles" to "620000", "confirmed" to "true")
        assertEquals(Miles(620_000), book.entries[0].mileage)
    }

    @Test
    fun aCorrectionWithNoMileageIsNotHeldForTheMileageAlreadySaved() = runTest {
        val tooHigh = oilInSeptember.copy(mileage = Miles(620_000))
        val held = RecordingMaintenance(logged = listOf(tooHigh))
        val call = ModelEvent.ToolCall("edit_service", mapOf("entry" to "1", "cost" to "50"))
        OttoTool.answer(call, toolPorts(car = gtiLogged(tooHigh), book = details, maintenance = held), Units.UsCustomary, now, TimeZone.UTC)
        assertEquals(5_000L, held.entries[0].details.cost?.cents)
    }

    @Test
    fun aCorrectedDateAndWorkKeepTheMileageAndWhereTheEntryCameFrom() = runTest {
        edit("entry" to "2", "item" to "other", "work" to "Rotated and balanced the tires", "months_ago" to "1")
        val changed = book.entries[1]
        assertEquals<ServiceWork?>(ServiceWork.Described.of("Rotated and balanced the tires"), changed.work)
        assertEquals(DoneWhen.About(1, now), changed.done)
        assertEquals(tiresInNovember.mileage to tiresInNovember.source, changed.mileage to changed.source)
    }

    @Test
    fun aMetricMileageIsSavedInMiles() = runTest {
        edit("entry" to "1", "mileage_kilometres" to "100000", units = Units.Metric)
        assertEquals(Miles(62_137), book.entries[0].mileage)
    }

    @Test
    fun anEntryNumberNotInTheLogChangesNothingAndSaysWhichNumbersThereAre() = runTest {
        assertEquals(
            "Nothing was changed: the maintenance log has no entry #3. Its entries are numbered #1 to #2 in the car facts.",
            edit("entry" to "3", "done_on" to "2026-10-01"),
        )
        assertEquals("Nothing was changed: this car has no maintenance log entries.", edit("entry" to "1", "done_on" to "2026-10-01", car = CarSnapshot.NoCar))
        assertEquals(listOf(oilInSeptember, tiresInNovember), book.entries)
    }

    @Test
    fun aCallWithNoEntryOrNothingToChangeIsNotUnderstood() = runTest {
        assertEquals(
            "Nothing was changed. Not understood: no entry (send the entry's number from the maintenance log in the car facts).",
            edit("done_on" to "2026-10-01"),
        )
        assertEquals(
            "Nothing was changed. Not understood: nothing to change (send item, done_on, months_ago, mileage_miles, cost, done_by, or note).",
            edit("entry" to "1"),
        )
        assertEquals(
            "Nothing was changed. Not understood: work with no item (send item other with it).",
            edit("entry" to "1", "work" to "New belt"),
        )
        assertEquals(listOf(oilInSeptember, tiresInNovember), book.entries)
    }

    @Test
    fun anEntryThatChangedSinceTheFactsWereReadIsLeftAlone() = runTest {
        val told = edit("entry" to "1", "done_on" to "2026-10-01", car = gtiLogged(tiresInNovember, oilInSeptember))
        assertEquals(
            "Nothing was changed: the maintenance log changed since you read it. Find the entry again in the car facts and send its number now.",
            told,
        )
        assertEquals(listOf(oilInSeptember, tiresInNovember), book.entries)
    }

    @Test
    fun aGuestCarChangesNothing() = runTest {
        val tools = CallCarTools(FakeCarTools(snapshot = gtiLogged(oilInSeptember)), noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails))
        val told = tools.run(ModelEvent.ToolCall("edit_service", mapOf("entry" to "1", "done_on" to "2026-10-01")), KnownIssues(FakeVehicleKnowledge())).told
        assertEquals(CallCarTools.NOT_SAVED, told)
    }
}

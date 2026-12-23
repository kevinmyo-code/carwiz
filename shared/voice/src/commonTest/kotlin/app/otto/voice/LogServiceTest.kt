package app.otto.voice

import app.otto.model.DistanceUnit
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class LogServiceTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val book = RecordingMaintenance()
    private val lastWeek = RecordingBook(last = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told))

    private suspend fun answer(
        vararg arguments: Pair<String, String>,
        into: MaintenanceBook = book,
        details: CarDetailsBook = lastWeek,
        units: Units = Units.UsCustomary,
    ) = OttoTool.answer(ModelEvent.ToolCall("log_service", mapOf(*arguments)), toolPorts(book = details, maintenance = into), units, now, TimeZone.UTC)

    private suspend fun log(vararg arguments: Pair<String, String>, into: MaintenanceBook = book, details: CarDetailsBook = lastWeek, units: Units = Units.UsCustomary) =
        answer(*arguments, into = into, details = details, units = units).told

    @Test
    fun aCleanEntryOrSkipComesBackAsWhatWasSavedInThePhonesUnit() = runTest {
        val logged = answer("item" to "brake_pads", "months_ago" to "2", "mileage_kilometres" to "90000", units = Units.Metric)
        val skipped = answer("item" to "tire_rotation", "not_known" to "true")
        assertEquals(CleanSave.ServiceLogged(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.About(2, now), SaidDistance(90_000, DistanceUnit.Kilometres), LocalDate.parse("2026-12-13")), (logged as ToolAnswer.Saved).save)
        assertEquals(CleanSave.ServiceSkipped(ServiceItem.TireRotation), (skipped as ToolAnswer.Saved).save)
    }

    @Test
    fun anEntryWithAnythingToAskTheUserIsNotClean() = runTest {
        val asks = listOf(
            answer("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "164000"),
            answer("item" to "brake_pads", "done_on" to "2016-03-01"),
            answer("item" to "wipers", "months_ago" to "2"),
            answer("item" to "oil_change"),
            answer("item" to "oil_change", "months_ago" to "1", into = RecordingMaintenance(Logged.NoCar)),
            answer("item" to "oil_change", "not_known" to "true", into = RecordingMaintenance(Logged.NoCar)),
        )
        assertEquals(emptyList(), asks.filterIsInstance<ToolAnswer.Saved>())
    }

    @Test
    fun aClearEntrySavesOnTheFirstCall() = runTest {
        val result = log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "61500")
        val entry = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
        assertEquals(listOf(entry), book.entries)
        assertEquals("Saved to the maintenance log: oil change on 2026-09-01, at 61500 miles.", result)
    }

    @Test
    fun otherWorkIsSavedInTheWordsSent() = runTest {
        val result = answer("item" to "other", "work" to "  Replaced the serpentine belt ", "done_on" to "2026-11-02", "mileage_miles" to "63000")
        val belt = checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt"))
        assertEquals(listOf(ServiceEntry(belt, DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(63_000), EntrySource.Call)), book.entries)
        assertEquals("Saved to the maintenance log: Replaced the serpentine belt on 2026-11-02, at 63000 miles.", result.told)
        assertEquals(CleanSave.ServiceLogged(belt, DoneWhen.On(LocalDate.parse("2026-11-02")), SaidDistance(63_000, DistanceUnit.Miles), LocalDate.parse("2026-12-13")), (result as ToolAnswer.Saved).save)
    }

    @Test
    fun otherWithNoWorkOrNoTimeIsNotUnderstoodAndNothingIsSaved() = runTest {
        assertEquals(
            "Nothing was saved. Not understood: no work (send what was done in a few words when item is other).",
            log("item" to "other", "work" to "  ", "months_ago" to "1"),
        )
        assertEquals(
            "Nothing was saved. Not understood: not_known true with item other (save nothing when the user does not know when other work was done).",
            log("item" to "other", "work" to "New belt", "not_known" to "true"),
        )
        assertEquals(emptyList(), book.entries)
        assertEquals(emptyList(), book.notKnown)
    }

    @Test
    fun aKnownTimeIsLoggedWhenOnlyTheMileageIsNotKnown() = runTest {
        val result = log("item" to "tire_rotation", "months_ago" to "3", "not_known" to "true")
        assertEquals(listOf(ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(3, now), null, EntrySource.Call)), book.entries)
        assertEquals("Saved to the maintenance log: tire rotation about 3 months ago.", result)
    }

    @Test
    fun aRoughTimeIsKeptAsAboutSoManyMonthsAgoWithNoMileage() = runTest {
        val result = log("item" to "tire_rotation", "months_ago" to "3")
        assertEquals(listOf(ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(3, now), null, EntrySource.Call)), book.entries)
        assertEquals("Saved to the maintenance log: tire rotation about 3 months ago.", result)
    }

    @Test
    fun aMileageAboveWhatTheCarCouldShowIsReadBackAndSavedOnlyOnceConfirmed() = runTest {
        val result = log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "164000")
        assertEquals(emptyList(), book.entries)
        assertEquals(
            "Not saved yet: 164000 miles is more than the car could show, since the odometer read 64000 miles told by the user on 2026-12-06. " +
                "Read the entry back to the user: oil change on 2026-09-01, at 164000 miles. Ask whether it is right. " +
                "If they confirm it, send it again with confirmed true.",
            result,
        )
        log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "164000", "confirmed" to "true")
        assertEquals(Miles(164_000), book.entries.single().mileage)
    }

    @Test
    fun aMileageAboveTheReadingTakenAfterTheServiceIsHeldEvenWhenTodayCouldReachIt() = runTest {
        val lastMonth = RecordingBook(last = OdometerReading(Miles(64_000), now - 30.days, OdometerSource.Told))
        val result = log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "70000", details = lastMonth)
        assertEquals(emptyList(), book.entries)
        assertEquals(
            "Not saved yet: 70000 miles is more than the car could show, since the odometer read 64000 miles told by the user on 2026-11-13. " +
                "Read the entry back to the user: oil change on 2026-09-01, at 70000 miles. Ask whether it is right. " +
                "If they confirm it, send it again with confirmed true.",
            result,
        )
    }

    @Test
    fun aDateMoreThanFiveYearsBackIsReadBackAndSavedOnlyOnceConfirmed() = runTest {
        val result = log("item" to "brake_pads", "done_on" to "2016-03-01")
        assertEquals(emptyList(), book.entries)
        assertEquals(
            "Not saved yet: it was done on 2016-03-01, more than 5 years ago. Read the entry back to the user: brake pad replacement on 2016-03-01. " +
                "Ask whether it is right. If they confirm it, send it again with confirmed true.",
            result,
        )
        log("item" to "brake_pads", "done_on" to "2016-03-01", "confirmed" to "true")
        assertEquals(DoneWhen.On(LocalDate.parse("2016-03-01")), book.entries.single().done)
    }

    @Test
    fun aRoughTimeMoreThanFiveYearsBackIsUnsureToo() = runTest {
        val result = log("item" to "tire_rotation", "months_ago" to "72")
        assertEquals(emptyList(), book.entries)
        assertTrue(result.startsWith("Not saved yet: it was done about 72 months ago, more than 5 years ago."), result)
    }

    @Test
    fun aMetricPhoneTakesTheMileageInKilometresAndSavesItInMiles() = runTest {
        val result = log("item" to "brake_pads", "months_ago" to "0", "mileage_kilometres" to "100000", units = Units.Metric)
        assertEquals("Saved to the maintenance log: brake pad replacement this month, at 100000 kilometres.", result)
        assertEquals(Miles(62_137), book.entries.single().mileage)
    }

    @Test
    fun anItemTheUserDoesNotKnowOrSkipsIsNotedAtOnce() = runTest {
        val result = log("item" to "brake_pads", "not_known" to "true")
        assertEquals(listOf(ServiceItem.BrakePads), book.notKnown)
        assertEquals("Noted that the user does not know or skipped the brake pad replacement. Do not ask about it again in this call.", result)
    }

    @Test
    fun aFutureDateOrAnUnknownItemIsNotUnderstoodAndNothingIsSaved() = runTest {
        assertEquals(
            "Nothing was saved. Not understood: done_on \"2027-01-05\" (send a past date as YYYY-MM-DD).",
            log("item" to "oil_change", "done_on" to "2027-01-05"),
        )
        assertEquals(
            "Nothing was saved. Not understood: item \"wipers\" (send one of oil_change, tire_rotation, brake_pads, other).",
            log("item" to "wipers", "months_ago" to "2"),
        )
        assertEquals(
            "Nothing was saved. Not understood: done_on \"last spring\" (send a past date as YYYY-MM-DD).",
            log("item" to "oil_change", "done_on" to "last spring"),
        )
        assertEquals(emptyList(), book.entries)
    }

    @Test
    fun anEntryWithNoTimeAsksForOneInsteadOfSaving() = runTest {
        assertEquals(
            "Nothing was saved: no time was sent. If the user said when, such as today or last month, send it again with " +
                "done_on or months_ago, which is 0 for this month. Ask the user only if they did not say. Send not_known true if they do not know.",
            log("item" to "oil_change", "mileage_miles" to "61500"),
        )
        assertEquals(emptyList(), book.entries)
    }

    @Test
    fun withNoCarInTheGarageTheEntryIsNotSavedAndTheReplySaysWhy() = runTest {
        val result = log("item" to "oil_change", "months_ago" to "1", into = RecordingMaintenance(Logged.NoCar))
        assertEquals("Not saved: the user has no car in the garage yet. Save the car's details first.", result)
    }

    @Test
    fun theInstructionsSaveAServiceAtOnceAndReadBackOnlyWhatTheToolHolds() {
        val instructions = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text
        assertTrue("save it with log_service" in instructions)
        assertTrue("If the tool holds an entry, read it back" in instructions)
    }
}

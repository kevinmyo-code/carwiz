package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class LogServiceTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val book = RecordingMaintenance()

    private suspend fun log(vararg arguments: Pair<String, String>, into: MaintenanceBook = book, units: Units = Units.UsCustomary) =
        OttoTool.answer(ModelEvent.ToolCall("log_service", mapOf(*arguments)), toolPorts(maintenance = into), units, now)

    @Test
    fun anEntryIsReadBackAndNotSavedUntilTheUserConfirmsIt() = runTest {
        val result = log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "61500")
        assertEquals(emptyList(), book.entries)
        assertEquals(
            "Not saved yet. Read the entry back to the user: oil change on 2026-09-01, at 61500 miles. Ask whether it is right. " +
                "If they confirm it, send it again with confirmed true.",
            result,
        )
    }

    @Test
    fun aConfirmedEntryIsSavedAsToldOnTheCall() = runTest {
        val result = log("item" to "oil_change", "done_on" to "2026-09-01", "mileage_miles" to "61500", "confirmed" to "true")
        val entry = ServiceEntry(ServiceItem.OilChange, DoneWhen.On(Instant.parse("2026-09-01T00:00:00Z")), Miles(61_500), EntrySource.Call)
        assertEquals(listOf(entry), book.entries)
        assertEquals("Saved to the maintenance log: oil change on 2026-09-01, at 61500 miles.", result)
    }

    @Test
    fun aRoughTimeIsKeptAsAboutSoManyMonthsAgoWithNoMileage() = runTest {
        val result = log("item" to "tire_rotation", "months_ago" to "3", "confirmed" to "true")
        assertEquals(listOf(ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(3, now), null, EntrySource.Call)), book.entries)
        assertEquals("Saved to the maintenance log: tire rotation about 3 months ago.", result)
    }

    @Test
    fun aMetricPhoneTakesTheMileageInKilometresAndReadsItBackInKilometres() = runTest {
        val result = log("item" to "brake_pads", "months_ago" to "0", "mileage_kilometres" to "100000", units = Units.Metric)
        assertEquals(
            "Not saved yet. Read the entry back to the user: brake pad replacement this month, at 100000 kilometres. Ask whether it is right. " +
                "If they confirm it, send it again with confirmed true.",
            result,
        )
        log("item" to "brake_pads", "months_ago" to "0", "mileage_kilometres" to "100000", "confirmed" to "true", units = Units.Metric)
        assertEquals(Miles(62_137), book.entries.single().mileage)
    }

    @Test
    fun anItemTheUserDoesNotKnowOrSkipsIsNotedAtOnceWithoutAReadBack() = runTest {
        val result = log("item" to "brake_pads", "not_known" to "true")
        assertEquals(listOf(ServiceItem.BrakePads), book.notKnown)
        assertEquals("Noted that the user does not know or skipped the brake pad replacement. Do not ask about it again in this call.", result)
    }

    @Test
    fun aFutureDateOrAnUnknownItemIsNotUnderstoodAndNothingIsSaved() = runTest {
        assertEquals(
            "Nothing was saved. Not understood: done_on \"2027-01-05\" (send a past date as YYYY-MM-DD).",
            log("item" to "oil_change", "done_on" to "2027-01-05", "confirmed" to "true"),
        )
        assertEquals(
            "Nothing was saved. Not understood: item \"wipers\" (send one of oil_change, tire_rotation, brake_pads).",
            log("item" to "wipers", "months_ago" to "2", "confirmed" to "true"),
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
            "Nothing was saved. Send done_on or months_ago, or not_known true if the user does not know.",
            log("item" to "oil_change", "mileage_miles" to "61500", "confirmed" to "true"),
        )
        assertEquals(emptyList(), book.entries)
    }

    @Test
    fun withNoCarInTheGarageTheEntryIsNotSavedAndTheReplySaysWhy() = runTest {
        val result = log("item" to "oil_change", "months_ago" to "1", "confirmed" to "true", into = RecordingMaintenance(Logged.NoCar))
        assertEquals("Not saved: the user has no car in the garage yet. Save the car's details first.", result)
    }

    @Test
    fun theInstructionsSaveAServiceTheUserMentionsAndReadItBackFirst() {
        val instructions = OttoBrief.instructions(Units.UsCustomary)
        assertTrue("save it with log_service" in instructions)
        assertTrue("Read the entry back when the tool asks you to" in instructions)
    }
}

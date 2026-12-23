package app.otto.voice

import app.otto.model.DoneBy
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.Money
import app.otto.model.OdometerReading
import app.otto.model.Miles
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ServiceDetailsTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val joesDetails = EntryDetails(Money.ofCents(8_950), DoneBy.of("Joe's Garage"), EntryNote.of("Used 0W-20"))
    private val oilAtJoes = oilInSeptember.copy(details = joesDetails)
    private val book = RecordingMaintenance(logged = listOf(oilAtJoes))
    private val lastWeek = RecordingBook(last = OdometerReading(Miles(64_000), now - 7.days, OdometerSource.Told))

    private suspend fun answer(tool: OttoTool, vararg arguments: Pair<String, String>) = OttoTool.answer(
        ModelEvent.ToolCall(tool.toolName, mapOf(*arguments)),
        toolPorts(car = gtiLogged(oilAtJoes), book = lastWeek, maintenance = book),
        Units.UsCustomary,
        now,
        TimeZone.UTC,
    )

    @Test
    fun aLoggedServiceKeepsItsCostWhoDidItAndTheNote() = runTest {
        val told = answer(OttoTool.LogService, "item" to "brake_pads", "done_on" to "2026-12-01", "cost" to "240", "done_by" to " Midas ", "note" to "Front only").told
        assertEquals(EntryDetails(Money.ofCents(24_000), DoneBy.of("Midas"), EntryNote.of("Front only")), book.entries.last().details)
        assertEquals("Saved to the maintenance log: brake pad replacement on 2026-12-01, cost 240, done by Midas, note: Front only.", told)
    }

    @Test
    fun aCostIsReadAsTheLogbookSheetReadsIt() = runTest {
        listOf("89.5" to 8_950L, "$1,240.05" to 124_005L, "0" to 0L).forEach { (said, cents) ->
            answer(OttoTool.LogService, "item" to "oil_change", "done_on" to "2026-12-01", "cost" to said)
            assertEquals(cents, book.entries.last().details.cost?.cents, said)
        }
    }

    @Test
    fun aCostThatIsNoAmountSavesNothingAndSaysWhatToSend() = runTest {
        assertEquals(
            "Nothing was saved. Not understood: cost \"about ninety\" (send a plain number, such as 89.50).",
            answer(OttoTool.LogService, "item" to "oil_change", "done_on" to "2026-12-01", "cost" to "about ninety").told,
        )
        assertEquals(listOf(oilAtJoes), book.entries)
    }

    @Test
    fun anEntryHeldForTheUserToConfirmReadsItsDetailsBack() = runTest {
        val told = answer(OttoTool.LogService, "item" to "oil_change", "done_on" to "2016-03-01", "cost" to "40", "done_by" to "me").told
        assertContains(told, "Read the entry back to the user: oil change on 2016-03-01, cost 40, done by me.")
        assertEquals(listOf(oilAtJoes), book.entries)
    }

    @Test
    fun changingOneDetailKeepsTheOthersAndTheRestOfTheEntry() = runTest {
        val changes = listOf(
            ("cost" to "95") to joesDetails.copy(cost = Money.ofCents(9_500)),
            ("done_by" to "Midas") to joesDetails.copy(doneBy = DoneBy.of("Midas")),
            ("note" to "New filter too") to joesDetails.copy(note = EntryNote.of("New filter too")),
        )
        changes.forEach { (said, details) ->
            book.entries[0] = oilAtJoes
            answer(OttoTool.EditService, "entry" to "1", said)
            assertEquals(oilAtJoes.copy(details = details), book.entries.single(), said.first)
        }
    }

    @Test
    fun changingTheMileageKeepsEveryDetail() = runTest {
        val told = answer(OttoTool.EditService, "entry" to "1", "mileage_miles" to "62000").told
        assertEquals(joesDetails, book.entries.single().details)
        assertContains(told, "oil change on 2026-09-01, at 62000 miles, cost 89.50, done by Joe's Garage, note: Used 0W-20.")
    }

    @Test
    fun theCarFactsShowEachDetailOfAnEntry() {
        val facts = OttoBrief.facts(gtiLogged(oilAtJoes, tiresInNovember), AdapterSeen.Never, "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
        assertContains(facts, "#2 tire rotation on 2026-11-20; #1 oil change on 2026-09-01, at 61500 miles, cost 89.50, done by Joe's Garage, note: Used 0W-20.")
    }

    @Test
    fun theSpokenConfirmationSaysWhichDetailsWereSavedToo() = runTest {
        fun spoken(answer: ToolAnswer) = SaveConfirmations(Random(1)).line(listOf((answer as ToolAnswer.Saved).save), TurnWords.Said)
        val oil = arrayOf("item" to "oil_change", "done_on" to "2026-12-01")
        assertContains(spoken(answer(OttoTool.LogService, *oil, "cost" to "40", "done_by" to "Midas", "note" to "Used 0W-20")), "with the cost, who did it, and the note, all logged.")
        assertContains(spoken(answer(OttoTool.LogService, *oil, "cost" to "40", "note" to "Used 0W-20")), "with the cost and the note, all logged.")
        assertContains(spoken(answer(OttoTool.LogService, *oil, "done_by" to "Midas")), "with who did it, all logged.")
    }
}

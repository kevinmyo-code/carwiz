package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.serialization.json.Json

class NextCallAskTest {
    private val monday = Instant.parse("2026-12-14T09:00:00Z")
    private val question = "Did you get that thermostat sorted?"
    private val issue = openIssue("Runs cold", at = monday, id = "i1").copy(nextCallAsk = NextCallAsk(question, monday))
    private val store = MemoryStore(listOf(issue), listOf(CallNote(monday, gtiId, "Check engine light")), mapOf(monday to DistillState.Done))

    private fun asked(store: MemoryStore, now: Instant = monday + 2.days, car: CarId = gtiId) = RecallSlice.of(store, now).cars[car]?.followUp

    private fun gated(change: MemoryChange) = MemoryGate.check(Distilled.Changes("note", listOf(change)), listOf(issue, carFact("Parks outside", id = "c1")), gtiId)

    @Test
    fun theNextCallAsksTheQuestionTheLastCallLeft() {
        assertEquals(question, asked(store))
    }

    @Test
    fun aCallStraightBackOrWeeksLaterDoesNotAsk() {
        assertNull(asked(store, monday + 11.hours))
        assertEquals(question, asked(store, monday + 12.hours))
        assertNull(asked(store, monday + 15.days))
    }

    @Test
    fun aQuestionTheUserPassedOverIsNotAskedAgain() {
        val later = store.copy(notes = store.notes + CallNote(monday + 1.days, gtiId, "Asked about tires"))
        assertNull(asked(later))
    }

    @Test
    fun aCallAboutAnotherCarLeavesTheQuestionStanding() {
        val later = store.copy(notes = store.notes + CallNote(monday + 1.days, CarId("civic"), "Asked about tires"))
        assertEquals(question, asked(later))
    }

    @Test
    fun nothingIsAskedWhileACallIsStillUnreadOrOnceTheIssueIsResolved() {
        assertNull(asked(store.copy(ledger = store.ledger + (monday + 1.days to DistillState.Pending(0)))))
        assertNull(asked(store.copy(memories = listOf(issue.copy(state = IssueState.Resolved(monday))))))
    }

    @Test
    fun deletingTheCallThatLeftTheQuestionTakesItAway() {
        val tuesday = monday + 1.days
        val twice = MemoryHistory.asking(MemoryHistory.reworded(issue, "Still runs cold", tuesday), "Is it still running cold?", tuesday)
        val left = store.copy(memories = listOf(twice)).forgotCall(tuesday).memories.single() as Remembered.OpenIssue
        assertEquals("Runs cold", left.text)
        assertNull(left.nextCallAsk)
    }

    @Test
    fun theQuestionSurvivesTheFileAndAnOlderFileHasNone() {
        val written = Json.encodeToString(MemoryRecord.of(store))
        assertEquals(store, Json.decodeFromString<MemoryRecord>(written).store())
        val older = Json.encodeToString(MemoryRecord.of(store.copy(memories = listOf(issue.copy(nextCallAsk = null)))))
        assertEquals(false, "nextCallAsk" in older)
        assertNull((Json.decodeFromString<MemoryRecord>(older).store().memories.single() as Remembered.OpenIssue).nextCallAsk)
    }

    @Test
    fun aGoodQuestionPassesTheGate() {
        val learn = MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph", "Is it still shaking on the highway?")
        assertEquals(listOf<MemoryChange>(learn), gated(learn).kept)
        assertEquals(emptyList(), gated(learn).refused)
    }

    @Test
    fun aBadQuestionIsDroppedAndTheMemoryKept() {
        val bad = listOf("Hope it went well.", "Did it work? Is it quiet?", "It is fixed. Right?", "${"x".repeat(MemoryGate.MOST_ASK_CHARS)}?", "Is 555 123 4567 still your number?")
        bad.forEach { ask ->
            val gated = gated(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph", ask))
            assertEquals(listOf<MemoryChange>(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph")), gated.kept, ask)
            assertEquals(1, gated.refused.size, ask)
        }
    }

    @Test
    fun aQuestionOnAnythingButAnIssueIsDropped() {
        val replace = MemoryChange.Replace(MemoryId("c1"), "Parks in a garage", "How's the garage?")
        assertEquals(listOf<MemoryChange>(replace.copy(ask = null)), gated(replace).kept)
    }
}

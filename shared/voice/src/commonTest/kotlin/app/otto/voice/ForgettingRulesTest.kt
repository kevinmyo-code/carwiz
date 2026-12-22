package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.Parts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class ForgettingRulesTest {
    private val whatIsKept = setOf("fact", "note", "trait")

    private fun at(time: Instant) = """{"atMs":${time.toEpochMilliseconds()}}"""

    private suspend fun afterItArrives(store: MemoryStore, vararg arriving: Pair<PartKey, String>): MemoryPhone {
        val phone = phoneHolding(store, someMarks)
        assertTrue(phone.take(jsonParts(*arriving)))
        val once = phone.parts()
        assertTrue(phone.take())
        assertEquals(once, phone.parts(), "the rules ran twice")
        val other = MemoryPhone()
        assertTrue(other.take(phoneHolding(store).parts() + jsonParts(*arriving)))
        assertEquals(once, other.parts(), "another phone with the same parts")
        return phone
    }

    private fun Parts.kept() = keys.filter { it.names.first() in whatIsKept }.toSet()

    @Test
    fun afterForgettingEverythingOnlyWhatLaterCallsSaidStays() = runTest {
        val late = CallNote(callAt(THIRD_CALL), gtiId, "Late")
        val phone = afterItArrives(wholeMemory.copy(notes = wholeMemory.notes + late), forgotEverythingKey to at(callAt(SECOND_CALL)))
        assertEquals(setOf(factKey("shake"), noteKeyAt(THIRD_CALL)), phone.parts().kept())
        val shake = phone.store().memories.single() as Remembered.OpenIssue
        assertEquals("Shakes above 70 mph" to setOf(callAt(THIRD_CALL)), shake.text to shake.sources)
        assertEquals("Is it still shaking on the highway?", shake.nextCallAsk?.question)
    }

    @Test
    fun aQuestionLeftByAForgottenCallGoesWithIt() = runTest {
        val asked = shaking.copy(nextCallAsk = NextCallAsk("Does it shake?", callAt(FIRST_CALL)))
        val phone = afterItArrives(memoryOf(asked), forgotEverythingKey to at(callAt(FIRST_CALL)))
        assertEquals(null, (phone.store().memories.single() as Remembered.OpenIssue).nextCallAsk)
    }

    @Test
    fun aCallUpToTheForgettingThatIsNotReadYetIsNeverRead() = runTest {
        val states = listOf(DistillState.Pending(1), DistillState.GaveUp("timeout"), DistillState.Done)
        val ledger = listOf(FIRST_CALL, SECOND_CALL, SECOND_CALL + 1).map(::callAt).zip(states).toMap() + (callAt(THIRD_CALL) to DistillState.Pending(0))
        val phone = phoneHolding(MemoryStore.Empty.copy(ledger = ledger), someMarks)
        phone.take(jsonParts(forgotEverythingKey to at(callAt(SECOND_CALL))))
        val forgotten = DistillState.Skipped(MemoryStore.FORGOTTEN)
        assertEquals(listOf(forgotten, forgotten, DistillState.Done, DistillState.Pending(0)), phone.reopened().store().ledger.values.toList())
        assertEquals(listOf(callAt(THIRD_CALL)), phone.store().pending)
    }

    @Test
    fun aForgottenFactKeepsOnlyWhatLaterCallsSaidOfIt() = runTest {
        val phone = afterItArrives(memoryOf(nightDriver, shaking), forgottenKey(factKey("night")) to at(callAt(SECOND_CALL)), forgottenKey(factKey("shake")) to at(callAt(SECOND_CALL)))
        assertEquals(setOf(factKey("shake")), phone.parts().kept())
        assertEquals(setOf(callAt(THIRD_CALL)), phone.store().memories.single().sources)
    }

    @Test
    fun aForgottenNoteGoesAndAForgottenAnswerGoesUnlessItWasGivenLater() = runTest {
        val phone = afterItArrives(
            wholeMemory.copy(memories = emptyList()),
            forgottenKey(noteKeyAt(FIRST_CALL)) to at(callAt(THIRD_CALL)),
            forgottenKey(traitKey("tools")) to at(callAt(FIRST_CALL)),
            forgottenKey(traitKey("repair_budget")) to at(callAt(FIRST_CALL) - 1.milliseconds),
        )
        assertEquals(everyTrait.keys - ProfileSlot.Tools, phone.store().profile.keys)
        assertEquals(listOf(callAt(SECOND_CALL)), phone.store().notes.map { it.call })
    }

    @Test
    fun forgettingEverythingTakesTheEarlierForgottenItemsWithIt() = runTest {
        val phone = afterItArrives(
            MemoryStore.Empty,
            forgotEverythingKey to at(callAt(SECOND_CALL)),
            forgottenKey(factKey("early")) to at(callAt(SECOND_CALL)),
            forgottenKey(factKey("late")) to at(callAt(THIRD_CALL)),
        )
        assertEquals(setOf(forgotEverythingKey, forgottenKey(factKey("late"))), phone.parts().keys)
    }

    @Test
    fun aTimeAheadOfThisPhonesClockCountsAsNow() = runTest {
        val ahead = at(today + 400.days)
        val emptied = afterItArrives(memoryOf(nightDriver), forgotEverythingKey to ahead)
        assertEquals(mapOf(forgotEverythingKey to at(today)), emptied.texts())
        val forgotten = afterItArrives(memoryOf(nightDriver), forgottenKey(factKey("night")) to ahead)
        assertEquals(mapOf(forgottenKey(factKey("night")) to at(today)), forgotten.texts())
    }

    @Test
    fun whatTheUserSaysAfterAPhoneWithAFastClockForgotEverythingStays() = runTest {
        val account = MemoryAccount()
        val (right, fast) = List(2) { MemoryPhone() }
        fast.now = today + 12.hours
        account.sync(right, fast)
        fast.book.forgetEverything()
        account.sync(fast, right)
        right.now = today + 3.hours
        right.hears(today + 2.hours, MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver"))
        repeat(2) { account.sync(right, fast) }
        assertEquals(List(2) { listOf("Lives in Denver") }, listOf(right, fast).map { phone -> phone.store().memories.map { it.text } })
    }

    @Test
    fun whatTheUserForgotIsItselfForgottenAfterAYear() = runTest {
        val old = today - MemoryAge.KEPT_FOR
        val phone = afterItArrives(MemoryStore.Empty, forgotEverythingKey to at(old), forgottenKey(factKey("night")) to at(old), deletedCallKey(old.toEpochMilliseconds()) to "{}")
        assertEquals(emptyMap(), phone.parts())
    }

    @Test
    fun theUsersForgettingComesBeforeTheClosingOfAnIssue() = runTest {
        val start = today - 120.days
        val mentioned = CallWording(today - 1.days, "Shakes", null, wordsChanged = false, stateChanged = false)
        val issue = openIssue("Shakes", at = start).copy(sources = setOf(start, mentioned.call), wordings = listOf(CallWording(start, "Shakes", null, wordsChanged = true, stateChanged = true), mentioned))
        val phone = afterItArrives(memoryOf(issue), deletedCallKey(mentioned.call.toEpochMilliseconds()) to "{}")
        assertEquals(emptySet(), phone.parts().kept())
    }

    @Test
    fun theUsersForgettingMakesRoomBeforeTheCapCounts() = runTest {
        val facts = (1..MemoryCaps.USER_FACTS + 1).map { userFact("Fact $it", lastWeek + it.hours) }
        val phone = afterItArrives(memoryOf(*facts.toTypedArray()), forgottenKey(factKey("Fact 31")) to at(today))
        assertEquals((1..MemoryCaps.USER_FACTS).map { factKey("Fact $it") }.toSet(), phone.parts().kept())
    }
}

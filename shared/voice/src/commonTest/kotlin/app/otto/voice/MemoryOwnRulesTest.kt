package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.runTest

class MemoryOwnRulesTest {
    private suspend fun MemoryPhone.partsItAskedTheMarksFor(put: Parts): Parts {
        lateinit var asked: Parts
        assertNotNull(synced.update(Arriving.Nothing) { PartsChange(put, emptySet()) { parts -> someMarks.also { asked = parts } } })
        return asked
    }

    @Test
    fun whatADeletedCallTaughtGoesAgainAndTheMarksStillNameIt() = runTest {
        val phone = phoneHolding(MemoryStore.Empty.copy(ledger = mapOf(callAt(FIRST_CALL) to DistillState.Skipped(MemoryStore.CALL_DELETED))))
        val sent = phoneHolding(wholeMemory).parts()
        assertEquals(sent.keys + deletedCallKey(FIRST_CALL), phone.partsItAskedTheMarksFor(sent).keys)
        assertEquals(setOf(factKey("night"), factKey("shake"), factKey("squeal"), factKey("old"), noteKeyAt(SECOND_CALL), deletedCallKey(FIRST_CALL)), phone.parts().keys)
        assertTrue(phone.texts().values.none { FIRST_CALL.toString() in it.replace("\"learnedMs\":$FIRST_CALL", "") }, phone.texts().toString())
        assertEquals(someMarks, phone.reopened().marks())
        assertEquals(phone.parts(), phone.reopened().parts())
    }

    @Test
    fun aCallSkippedForAnotherReasonKeepsWhatItTaughtOnAnotherPhone() = runTest {
        val reasons = listOf(MemoryStore.SWITCHED_OFF, MemoryStore.FORGOTTEN, MemoryStore.CAR_DELETED)
        reasons.forEach { reason ->
            val phone = phoneHolding(MemoryStore.Empty.copy(ledger = mapOf(callAt(FIRST_CALL) to DistillState.Skipped(reason))))
            val sent = phoneHolding(wholeMemory).parts()
            phone.take(sent)
            assertEquals(sent, phone.parts(), reason)
        }
    }

    @Test
    fun aDeletedCallLeavesTheFactsOfOtherCallsAsTheyAre() = runTest {
        val phone = phoneHolding(memoryOf(beforeWordings, ledger = mapOf(callAt(THIRD_CALL) to DistillState.Skipped(MemoryStore.CALL_DELETED))), someMarks)
        phone.take()
        assertEquals(listOf<Remembered>(beforeWordings), phone.store().memories)
        assertEquals(0, phone.file.writes)
    }

    @Test
    fun onlyTheNewestFactsStayAndTheMarksNameTheOthersToo() = runTest {
        fun facts(numbers: IntRange) = numbers.map { userFact("Fact $it", lastWeek + it.hours) }.toTypedArray()
        val phone = phoneHolding(memoryOf(*facts(1..20)), someMarks)
        val sent = phoneHolding(memoryOf(*facts(21..45))).parts()
        assertEquals((1..45).map { factKey("Fact $it") }.toSet(), phone.partsItAskedTheMarksFor(sent).keys)
        assertEquals((16..45).map { factKey("Fact $it") }.toSet(), phone.parts().keys)
    }

    @Test
    fun twoPhonesKeepTheSameFactsWhenManyWereMentionedInOneCall() = runTest {
        val facts = (10..49).map { userFact("Fact $it") }
        val one = phoneHolding(memoryOf(*facts.take(20).toTypedArray()))
        val two = phoneHolding(memoryOf(*facts.drop(20).reversed().toTypedArray()))
        listOf(one, two).forEach { phone -> phone.take(phoneHolding(memoryOf(*facts.toTypedArray())).parts()) }
        assertEquals(MemoryCaps.USER_FACTS, one.parts().size)
        assertEquals(one.parts(), two.parts())
    }

    @Test
    fun anIssueThatIsClosingByAgeDoesNotCountAsOpen() = runTest {
        val quiet = openIssue("Quiet", at = today - 91.days)
        val open = (1..MemoryCaps.OPEN_ISSUES).map { openIssue("Issue $it", at = today - it.days) }
        val phone = phoneHolding(memoryOf(*open.toTypedArray()))
        phone.take(mapOf(MemoryPart.Fact(quiet).key to MemoryPart.Fact(quiet).body()))
        assertEquals(IssueState.Resolved(today - 1.days), assertIs<Remembered.OpenIssue>(phone.store().memories.single { it.id == quiet.id }).state)
        assertEquals(MemoryCaps.OPEN_ISSUES + 1, phone.store().memories.size)
    }

    @Test
    fun whatIsAYearOldWhenItArrivesGoesAndTheMarksNameIt() = runTest {
        val old = lastWeek - 366.days
        val store = MemoryStore(listOf(userFact("Old", old), userFact("New")), listOf(CallNote(old, null, "Old")), emptyMap(), mapOf(ProfileSlot.Tools to ProfileTrait(ProfileChoice.HandTools, old)))
        val sent = phoneHolding(store, now = lastWeek - 300.days).parts()
        val phone = MemoryPhone()
        assertEquals(4, sent.size)
        assertEquals(sent, phone.partsItAskedTheMarksFor(sent))
        assertEquals(setOf(factKey("New")), phone.parts().keys)
    }

    @Test
    fun aSavedFactThatIsAYearOldIsAPartUntilThePhoneHasSeenWhatArrived() = runTest {
        val phone = phoneHolding(memoryOf(userFact("Old", today - 366.days), userFact("New")), someMarks)
        assertEquals(setOf(factKey("Old"), factKey("New")), phone.parts().keys)
        assertEquals(listOf("New"), phone.store().memories.map { it.text })
        assertEquals(setOf(factKey("Old"), factKey("New")), phone.partsItAskedTheMarksFor(emptyMap()).keys)
        assertEquals(setOf(factKey("New")), phone.parts().keys)
    }

    @Test
    fun aFactThatTurnsAYearOldGoesOnTheAccountAndTheOtherPhoneToo() = runTest {
        val account = MemoryAccount()
        val (one, two) = List(2) { MemoryPhone() }
        account.sync(one, two)
        one.hears(today, MemoryChange.Learn(MemoryKind.AboutUser, "Night driver"), profile = listOf(ProfileChoice.HandTools))
        one.hears(today + 2.days, MemoryChange.Learn(MemoryKind.AboutUser, "Has a dog"))
        account.sync(one, two)
        assertEquals(5, two.parts().size)
        one.now = today + MemoryAge.KEPT_FOR + 1.days
        account.sync(one, two)
        assertEquals(setOf(factKey("${(today + 2.days).toEpochMilliseconds()}-0"), noteKeyAt((today + 2.days).toEpochMilliseconds())), account.parts.keys)
        assertEquals(account.parts, two.parts())
    }

    @Test
    fun aCallDeletedOnOnePhoneIsNowhereAfterTheOtherPhoneSentAVersionThatStillHasIt() = runTest {
        val account = MemoryAccount()
        val (one, two) = List(2) { MemoryPhone() }
        one.hears(today, MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes at 60"))
        val shake = one.store().memories.single().id
        account.sync(one, two)
        two.hears(today + 2.hours, MemoryChange.Mentioned(shake))
        one.hears(today + 1.hours, MemoryChange.Replace(shake, "Shakes on Elm Street"))
        account.sync(one, two)
        one.book.forgetCall(today + 1.hours)
        assertTrue("Elm Street" in account.parts.toString())
        repeat(2) { account.sync(one, two) }
        assertEquals("Shakes at 60", two.store().memories.single { it.id == shake }.text)
        assertEquals(setOf(today, today + 2.hours), one.store().memories.single { it.id == shake }.sources)
        listOf(account.parts, one.parts(), two.parts()).map { it - deletedCallKey((today + 1.hours).toEpochMilliseconds()) }.forEach { parts -> assertTrue("Elm Street" !in parts.toString() && (today + 1.hours).toEpochMilliseconds().toString() !in parts.toString(), parts.toString()) }
    }

    @Test
    fun aDeletedCallTheLedgerNeverHeldStillTeachesNothing() = runTest {
        val phone = phoneHolding(memoryOf(nightDriver))
        phone.book.forgetCall(callAt(THIRD_CALL))
        phone.take(phoneHolding(memoryOf(shaking)).parts())
        assertEquals("Shakes above 60 mph", phone.store().memories.last().text)
    }

    @Test
    fun aCallDeletedWhileTheMemoryIsDamagedTeachesNothingOnceTheMemoryHeals() = runTest {
        val phone = MemoryPhone(FakeMemoryFile("{not json"))
        assertTrue(phone.book.forgetCall(callAt(FIRST_CALL)))
        phone.take(phoneHolding(memoryOf(winterTyres)).parts())
        assertEquals(setOf(deletedCallKey(FIRST_CALL)), phone.parts().keys)
    }

    @Test
    fun aFactOneMomentUnderAYearOldStays() = runTest {
        val phone = MemoryPhone()
        phone.take(phoneHolding(memoryOf(userFact("Old", today - MemoryAge.KEPT_FOR + 1.milliseconds))).parts())
        assertEquals(setOf(factKey("Old")), phone.parts().keys)
    }
}

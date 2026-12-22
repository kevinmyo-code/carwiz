package app.otto.voice

import app.otto.sync.PartKey
import app.otto.sync.SyncMarks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class BroughtCallsTest {
    private val signedOut = someMarks.copy(signedOut = true)
    private val allCalls = setOf(FIRST_CALL, SECOND_CALL, THIRD_CALL).map(::callAt).toSet()

    private fun at(time: Instant) = """{"atMs":${time.toEpochMilliseconds()}}"""

    private suspend fun afterJoining(store: MemoryStore, marks: SyncMarks?, vararg arriving: Pair<PartKey, String>, alsoOnTheAccount: Set<PartKey> = emptySet()): MemoryPhone =
        phoneHolding(store, marks).also { assertTrue(it.take(jsonParts(*arriving), alsoOnTheAccount = alsoOnTheAccount)) }

    @Test
    fun aPhoneThatJoinsKeepsWhatItKnowsWhenTheAccountForgotEverythingBefore() = runTest {
        for (marks in listOf(null, signedOut)) {
            val phone = afterJoining(wholeMemory, marks, forgotEverythingKey to at(today))
            assertEquals(phoneHolding(wholeMemory).parts().keys + forgotEverythingKey + broughtKey(today), phone.reopened().parts().keys, "$marks")
            assertEquals(allCalls, phone.store().brought.getValue(today))
        }
    }

    @Test
    fun aPhoneInStepThatHearsOfItKeepsItTooWhicheverOfTheTwoItHeardFirst() = runTest {
        val sent = afterJoining(wholeMemory, null, forgotEverythingKey to at(today)).parts()
        val aware = phoneHolding(MemoryStore.Empty.copy(emptiedAt = today), someMarks).also { it.take(sent) }
        assertEquals(sent, aware.parts())
        val late = phoneHolding(MemoryStore.Empty, someMarks).also { it.take(sent - forgotEverythingKey) }
        late.take(jsonParts(forgotEverythingKey to at(today)))
        assertEquals(sent, late.parts())
    }

    @Test
    fun aPhoneInStepBringsNothing() = runTest {
        val phone = afterJoining(wholeMemory, someMarks, forgotEverythingKey to at(today))
        assertEquals(setOf(forgotEverythingKey), phone.parts().keys)
    }

    @Test
    fun aPhoneThatKnowsNothingBringsNothing() = runTest {
        assertEquals(emptyMap(), afterJoining(MemoryStore.Empty, null).parts())
    }

    @Test
    fun whatTheAccountHeldBeforeIsForgottenWithTheRest() = runTest {
        val learnedAlone = userFact("Learned alone", callAt(THIRD_CALL))
        val phone = afterJoining(memoryOf(nightDriver, learnedAlone), signedOut, forgotEverythingKey to at(today), alsoOnTheAccount = setOf(factKey("night")))
        assertEquals(setOf(forgotEverythingKey, broughtKey(today), factKey("Learned alone")), phone.parts().keys)
    }

    @Test
    fun anAnswerOfThePhoneOutlivesThatTheAccountForgotItsOwn() = runTest {
        val answers = MemoryStore.Empty.copy(profile = everyTrait)
        val phone = afterJoining(answers, null, forgottenKey(traitKey("tools")) to at(today))
        assertEquals(everyTrait, phone.store().profile)
    }

    @Test
    fun aCallThatThePhoneHasNotReadYetIsStillRead() = runTest {
        val ledger = mapOf(callAt(FIRST_CALL) to DistillState.Pending(0), callAt(SECOND_CALL) to DistillState.Done)
        val phone = afterJoining(MemoryStore.Empty.copy(ledger = ledger), null, forgotEverythingKey to at(today))
        assertEquals(listOf(callAt(FIRST_CALL)), phone.store().pending)
        assertEquals(mapOf(today to setOf(callAt(FIRST_CALL))), phone.store().brought)
    }

    @Test
    fun forgettingEverythingAfterwardsForgetsWhatThePhoneBroughtToo() = runTest {
        val account = MemoryAccount()
        val (here, new) = MemoryPhone() to phoneHolding(wholeMemory)
        account.sync(here, new, here)
        assertEquals(allCalls, here.store().brought.values.single())
        here.now = today + 1.hours
        here.book.forgetEverything()
        new.now = here.now
        repeat(2) { account.sync(here, new) }
        assertEquals(List(2) { setOf(forgotEverythingKey) }, listOf(here, new).map { it.parts().keys })
    }

    @Test
    fun forgettingEverythingForgetsWhatAPhoneWithAFastClockBroughtToo() = runTest {
        val account = MemoryAccount()
        val (here, fast) = MemoryPhone() to phoneHolding(wholeMemory, now = today + 2.hours)
        account.sync(here, fast, here)
        assertEquals(setOf(today + 2.hours), here.store().brought.keys)
        here.now = today + 1.minutes
        here.book.forgetEverything()
        here.now = today + 2.minutes
        here.hears(today + 2.minutes)
        repeat(2) { account.sync(here, fast) }
        assertEquals(List(2) { setOf(forgotEverythingKey, noteKeyAt((today + 2.minutes).toEpochMilliseconds())) }, listOf(here, fast).map { it.parts().keys })
    }

    @Test
    fun aBroughtCallThatTheUserDeletesAfterwardsIsGoneEverywhere() = runTest {
        val account = MemoryAccount()
        val (here, new) = MemoryPhone() to phoneHolding(memoryOf(nightDriver, winterTyres))
        here.now = today - 1.milliseconds
        account.sync(here)
        here.book.forgetEverything()
        account.sync(here, new, here)
        new.book.forgetCall(callAt(FIRST_CALL))
        account.sync(new, here)
        for (phone in listOf(here, new)) {
            assertTrue(deletedCallKey(FIRST_CALL) in phone.parts())
            assertTrue(phone.store().memories.none { callAt(FIRST_CALL) in it.sources })
        }
    }

    @Test
    fun theNextAccountDoesNotHearWhatThePhoneBroughtToTheLast() = runTest {
        val phone = afterJoining(memoryOf(nightDriver), null)
        assertTrue(phone.synced.remark { SyncMarks("user-2", signedOut = true) })
        assertEquals(emptyMap(), phone.store().brought)
    }
}

package app.otto.voice

import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MemoryPartJsonTest {
    @Test
    fun aChangeToTheTextOfAPartBreaksPhonesWithAnotherVersion() = runTest {
        val expected = mapOf(
            factKey("night") to """{"id":"night","kind":"user","text":"Drives at night, \"always\"","learnedMs":1796893200000,"sourcesMs":[1796893200000,1796900400000],""" +
                """"wordings":[{"callMs":1796893200000,"text":"Drives at night, \"always\""},""" +
                """{"callMs":1796900400000,"text":"Drives at night, \"always\"","wordsChanged":false,"stateChanged":false}]}""",
            factKey("tyres") to """{"id":"tyres","kind":"car","text":"Runs winter tyres, é","learnedMs":1796893200000,"sourcesMs":[1796893200000],"car":"account-gti",""" +
                """"wordings":[{"callMs":1796893200000,"text":"Runs winter tyres, é"}]}""",
            factKey("shake") to """{"id":"shake","kind":"issue","text":"Shakes above 70 mph","learnedMs":1796893200000,"sourcesMs":[1796893200000,1796979600000],"car":"account-gti",""" +
                """"wordings":[{"callMs":1796893200000,"text":"Shakes above 60 mph"},{"callMs":1796979600000,"text":"Shakes above 70 mph","stateChanged":false}],""" +
                """"nextCallAsk":{"question":"Is it still shaking on the highway?","callMs":1796979600000}}""",
            factKey("squeal") to """{"id":"squeal","kind":"issue","text":"Brakes squeal","learnedMs":1796893200000,"sourcesMs":[1796893200000,1796900400000],"car":"Civic",""" +
                """"resolvedMs":1796900400000,"wordings":[{"callMs":1796893200000,"text":"Brakes squeal"},""" +
                """{"callMs":1796900400000,"text":"Brakes squeal","resolvedMs":1796900400000,"wordsChanged":false}]}""",
            factKey("old") to """{"id":"old","kind":"issue","text":"Leaks oil","learnedMs":1796893200000,"sourcesMs":[1796893200000,1796900400000],"car":"Civic"}""",
            noteKeyAt(FIRST_CALL) to """{"callMs":1796893200000,"car":"account-gti","text":"Asked about a shake"}""",
            noteKeyAt(SECOND_CALL) to """{"callMs":1796900400000,"text":"Asked about nothing"}""",
            traitKey("hands_on") to """{"slot":"hands_on","choice":"does_basics","learnedMs":1796893200000}""",
            traitKey("tools") to """{"slot":"tools","choice":"hand_tools","learnedMs":1796893200000}""",
            traitKey("answer_style") to """{"slot":"answer_style","choice":"short","learnedMs":1796893200000}""",
            traitKey("fix_preference") to """{"slot":"fix_preference","choice":"shop","learnedMs":1796893200000}""",
            traitKey("repair_budget") to """{"slot":"repair_budget","learnedMs":1796893200000,"amount":500}""",
            traitKey("preferred_shop") to """{"slot":"preferred_shop","learnedMs":1796893200000,"name":"Joe's Garage","place":"Springfield"}""",
        )
        assertEquals(expected, phoneHolding(wholeMemory, cars = FakeAccountCars(mapOf(gtiId to "account-gti"))).texts())
    }

    @Test
    fun aShopWithNoPlaceLeavesThePlaceOut() = runTest {
        val shop = PreferredShop("Joe's", place = null)
        val store = MemoryStore.Empty.copy(profile = mapOf(shop.slot to ProfileTrait(shop, callAt(FIRST_CALL))))
        assertEquals(mapOf(traitKey("preferred_shop") to """{"slot":"preferred_shop","learnedMs":1796893200000,"name":"Joe's"}"""), phoneHolding(store).texts())
    }

    @Test
    fun whatTheUserForgotAndWhatAPhoneBroughtNamesOnlyWhatAndWhen() = runTest {
        val store = MemoryStore.Empty.copy(
            ledger = mapOf(callAt(SECOND_CALL) to DistillState.Skipped(MemoryStore.CALL_DELETED)),
            forgotten = mapOf(
                MemoryItem.Learned(MemoryId("night")) to callAt(SECOND_CALL),
                MemoryItem.Note(callAt(FIRST_CALL)) to callAt(THIRD_CALL),
                MemoryItem.Profile(ProfileSlot.RepairBudget) to callAt(THIRD_CALL),
            ),
            emptiedAt = callAt(FIRST_CALL),
            brought = mapOf(callAt(SECOND_CALL) to setOf(callAt(SECOND_CALL), callAt(FIRST_CALL))),
        )
        val expected = mapOf(
            deletedCallKey(SECOND_CALL) to "{}",
            forgottenKey(factKey("night")) to """{"atMs":1796900400000}""",
            forgottenKey(noteKeyAt(FIRST_CALL)) to """{"atMs":1796979600000}""",
            forgottenKey(traitKey("repair_budget")) to """{"atMs":1796979600000}""",
            forgotEverythingKey to """{"atMs":1796893200000}""",
            broughtKey(callAt(SECOND_CALL)) to """{"callsMs":[1796893200000,1796900400000]}""",
        )
        assertEquals(expected, phoneHolding(store).texts())
        assertEquals(expected, phoneHolding(store).reopened().texts())
    }

    @Test
    fun deletedCallsThatForgettingEverythingCoversAreNoParts() = runTest {
        val deleted = DistillState.Skipped(MemoryStore.CALL_DELETED)
        val store = MemoryStore.Empty.copy(ledger = listOf(FIRST_CALL, SECOND_CALL, THIRD_CALL).associate { callAt(it) to deleted }, emptiedAt = callAt(SECOND_CALL))
        assertEquals(setOf(forgotEverythingKey, deletedCallKey(THIRD_CALL)), phoneHolding(store).parts().keys)
    }

    @Test
    fun theRestOfTheLedgerStaysOnThePhone() = runTest {
        val states = listOf(DistillState.Pending(1), DistillState.Done, DistillState.GaveUp("timeout"), DistillState.Skipped(MemoryStore.FORGOTTEN), DistillState.Skipped(MemoryStore.SWITCHED_OFF))
        val phone = phoneHolding(MemoryStore.Empty.copy(ledger = states.mapIndexed { at, state -> callAt(FIRST_CALL + at) to state }.toMap()))
        assertEquals(emptyMap(), phone.texts())
    }

    @Test
    fun noPartHasAnOwner() {
        val synced = MemoryPhone().synced
        listOf(factKey("night"), noteKeyAt(FIRST_CALL), traitKey("tools"), partKey("somethingNew", "a")).forEach { assertEquals(null, synced.ownerOf(it)) }
    }
}

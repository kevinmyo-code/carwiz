package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryProfileTest {
    private val file = FakeMemoryFile()
    private var now = today
    private val book = MemoryBook(file, FakeUnreadableCopy(), { now }, VoiceLog {})

    private fun said(started: Instant) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "I do all my own brakes", 1.seconds)),
    )

    private val monday = said(today - 2.hours)
    private val tuesday = said(today - 1.hours)

    private suspend fun heard(call: PastCall, vararg profile: ProfileAnswer): DistilSave {
        book.track(call)
        return book.distilled(call, Distilled.Changes("Talked about brakes", emptyList(), profile = profile.toList())) { true }
    }

    private suspend fun profile() = book.kept()!!.profile.values.map { it.answer }.toSet()

    @Test
    fun aDistilFillsEachProfileFieldFromItsCall() = runTest {
        heard(monday, ProfileChoice.DoesRepairs, ProfileChoice.Short)
        assertEquals(
            mapOf(
                ProfileSlot.HandsOn to ProfileTrait(ProfileChoice.DoesRepairs, monday.started),
                ProfileSlot.AnswerStyle to ProfileTrait(ProfileChoice.Short, monday.started),
            ),
            book.kept()!!.profile,
        )
    }

    @Test
    fun theNewestCallWinsEachFieldEvenWhenAnOlderCallIsDistilledLast() = runTest {
        book.track(monday)
        heard(tuesday, ProfileChoice.DoesRepairs)
        book.distilled(monday, Distilled.Changes("Talked about oil", emptyList(), profile = listOf(ProfileChoice.DoesBasics, ProfileChoice.HandTools))) { true }
        assertEquals(setOf(ProfileChoice.DoesRepairs, ProfileChoice.HandTools), profile())
    }

    @Test
    fun twoValuesForOneFieldInOneAnswerKeepNeitherAndSaySo() = runTest {
        val saved = heard(monday, ProfileChoice.Short, ProfileChoice.Technical, ProfileChoice.Shop)
        assertEquals(setOf(ProfileChoice.Shop), profile())
        assertTrue((saved as DistilSave.Kept).gated.refused.any { "answer_style" in it }, saved.gated.refused.toString())
    }

    @Test
    fun deletingACallForgetsOnlyTheFieldsItSet() = runTest {
        heard(monday, ProfileChoice.HandTools)
        heard(tuesday, ProfileChoice.Short)
        book.forgetCall(tuesday.started)
        assertEquals(setOf(ProfileChoice.HandTools), profile())
    }

    @Test
    fun deletingEveryCallOrForgettingEverythingOrAWipeClearsTheProfile() = runTest {
        heard(monday, ProfileChoice.HandTools)
        book.forgetAllCalls()
        assertEquals(emptySet(), profile())
        heard(tuesday, ProfileChoice.HandTools)
        book.forgetEverything()
        assertEquals(emptySet(), profile())
        book.wipe()
        assertEquals(MemoryStore.Empty, book.kept())
    }

    @Test
    fun deletingACarKeepsTheProfile() = runTest {
        heard(monday, ProfileChoice.HandTools)
        book.forgetCar(gtiId)
        assertEquals(setOf(ProfileChoice.HandTools), profile())
    }

    @Test
    fun oneFieldCanBeForgottenAndPutBack() = runTest {
        heard(monday, ProfileChoice.HandTools, ProfileChoice.Shop)
        val forgot = book.forget(MemoryItem.Profile(ProfileSlot.Tools)) as Forgetting.Forgot
        assertEquals(setOf(ProfileChoice.Shop), profile())
        assertTrue(book.restore(forgot.undo) { true })
        assertEquals(setOf(ProfileChoice.HandTools, ProfileChoice.Shop), profile())
    }

    @Test
    fun aFieldIsNotPutBackOnceItsCallIsDeleted() = runTest {
        heard(monday, ProfileChoice.HandTools)
        val forgot = book.forget(MemoryItem.Profile(ProfileSlot.Tools)) as Forgetting.Forgot
        book.forgetCall(monday.started)
        book.restore(forgot.undo) { true }
        assertEquals(emptySet(), profile())
    }

    @Test
    fun aFieldExpiresAYearAfterTheCallThatSetIt() = runTest {
        heard(monday, ProfileChoice.HandTools)
        now = monday.started + MemoryAge.KEPT_FOR + 1.days
        val recall = book.recall() as Recall.Known
        assertEquals(emptyList(), recall.profile)
    }

    @Test
    fun theCallRecallsTheProfileInFieldOrder() = runTest {
        heard(monday, ProfileChoice.Shop, ProfileChoice.Mechanic, ProfileChoice.Technical)
        assertEquals(listOf(ProfileChoice.Mechanic, ProfileChoice.Technical, ProfileChoice.Shop), (book.recall() as Recall.Known).profile)
    }

    @Test
    fun theProfileIsRecalledAfterTheAppStartsAgain() = runTest {
        heard(monday, ProfileChoice.FullGarage, joes, RepairBudget(500))
        val again = MemoryBook(file, FakeUnreadableCopy(), { now }, VoiceLog {}).apply { load() }
        assertEquals(listOf(ProfileChoice.FullGarage, RepairBudget(500), joes), (again.recall() as Recall.Known).profile)
    }

    @Test
    fun theNewestCallWinsTheBudgetAndACallThatSaysNoBudgetKeepsTheOldOne() = runTest {
        val wednesday = said(today - 30.minutes)
        book.track(monday)
        heard(tuesday, RepairBudget(800))
        book.distilled(monday, Distilled.Changes("Talked about oil", emptyList(), profile = listOf(RepairBudget(300)))) { true }
        heard(wednesday, joes)
        assertEquals(setOf(RepairBudget(800), joes), profile())
    }

    @Test
    fun theBudgetAndTheShopAreEachForgottenAndPutBackOnTheirOwn() = runTest {
        heard(monday, ProfileChoice.HandTools, RepairBudget(500), joes)
        val forgot = book.forget(MemoryItem.Profile(ProfileSlot.RepairBudget)) as Forgetting.Forgot
        book.forget(MemoryItem.Profile(ProfileSlot.PreferredShop))
        assertEquals(setOf(ProfileChoice.HandTools), profile())
        assertTrue(book.restore(forgot.undo) { true })
        assertEquals(setOf(ProfileChoice.HandTools, RepairBudget(500)), profile())
    }

    @Test
    fun aShopWithAPhoneNumberIsRefusedAndTheRestIsKept() = runTest {
        val saved = heard(monday, PreferredShop("Joe's Garage 555 123 4567", null), RepairBudget(500))
        assertEquals(setOf(RepairBudget(500)), profile())
        assertTrue((saved as DistilSave.Kept).gated.refused.any { "preferred_shop" in it }, saved.gated.refused.toString())
    }

    private companion object {
        val joes = PreferredShop("Joe's Garage", "Springfield")
    }
}

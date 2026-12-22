package app.otto.voice

import app.otto.model.CarId
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class HandMemoryTest {
    private val phone = MemoryPhone()

    private suspend fun MemoryPhone.learns(text: String, car: CarId? = null) = book.learn(text, car) { true }

    private suspend fun MemoryPhone.remembered() = store().memories.map { it.text }

    private suspend fun MemoryPhone.answerIn(slot: ProfileSlot) = store().profile[slot]?.answer

    private suspend fun MemoryPhone.forgets(text: String) = assertIs<Forgetting.Forgot>(book.forget(MemoryItem.Learned(store().memories.single { it.text == text }.id)))

    private suspend fun refusalOf(text: String, car: CarId? = null) = assertIs<HandMemory.Refused>(phone.learns(text, car)).why

    @Test
    fun whatTheUserWritesIsRememberedAboutThemOrTheirCarAfterARestart() = runTest {
        assertEquals(HandMemory.Saved, phone.learns("  Parks on\na steep   hill "))
        assertEquals(HandMemory.Saved, phone.learns("Runs winter tyres", gtiId))
        val (hill, tyres) = phone.reopened().store().memories
        assertEquals("Parks on a steep hill", assertIs<Remembered.AboutUser>(hill).text)
        assertEquals("Runs winter tyres" to gtiId, assertIs<Remembered.AboutCar>(tyres).let { it.text to it.car })
    }

    @Test
    fun ottoRecallsItInTheNextCall() = runTest {
        phone.learns("Runs winter tyres", gtiId)
        val recall = assertIs<Recall.Known>(phone.book.recall())
        assertEquals(listOf("Runs winter tyres"), recall.cars.getValue(gtiId).facts.map { it.text })
    }

    @Test
    fun twoMemoriesWrittenAtTheSameMomentAsACallShareNothingWithIt() = runTest {
        phone.hears(today, MemoryChange.Learn(MemoryKind.AboutCar, "Has a roof rack"))
        phone.learns("Parks on a steep hill")
        phone.learns("Tows a trailer")
        assertEquals(3, phone.store().memories.map { it.id }.toSet().size)
        assertEquals(3, phone.store().memories.flatMap { it.sources }.toSet().size)
        assertTrue(phone.book.forgetCall(today))
        assertEquals(listOf("Parks on a steep hill", "Tows a trailer"), phone.remembered())
    }

    @Test
    fun textThatOttoMayNotKeepIsRefusedWithTheReason() = runTest {
        assertEquals(TextRefusal.Blank, refusalOf("  \n "))
        assertEquals(TextRefusal.TooLong, refusalOf("a".repeat(MemoryGate.MOST_CHARS + 1)))
        assertEquals(TextRefusal.LongNumber, refusalOf("Call me on 5551234567"))
        assertEquals(TextRefusal.Vin, refusalOf("The VIN is WVWZZZ1KZAW123456"))
        assertEquals(TextRefusal.MacAddress, refusalOf("The adapter is AA:BB:CC:DD:EE:FF"))
        assertEquals(emptyList(), phone.remembered())
        assertEquals(0, phone.file.writes)
    }

    @Test
    fun theSameWordsAreADuplicateForOneCarAndNewForAnother() = runTest {
        phone.learns("Runs winter tyres", gtiId)
        assertEquals(TextRefusal.Duplicate, refusalOf("runs  WINTER tyres", gtiId))
        assertEquals(HandMemory.Saved, phone.learns("Runs winter tyres", civicId))
    }

    @Test
    fun aMemoryTheUserForgotCanBeWrittenAgain() = runTest {
        phone.learns("Parks on a steep hill")
        phone.forgets("Parks on a steep hill")
        assertEquals(HandMemory.Saved, phone.learns("Parks on a steep hill"))
        assertEquals(listOf("Parks on a steep hill"), phone.reopened().remembered())
    }

    @Test
    fun aMemoryAboutACarThatIsGoneIsNotKept() = runTest {
        assertEquals(HandMemory.Failed, phone.book.learn("Runs winter tyres", gtiId) { false })
        assertEquals(emptyList(), phone.remembered())
    }

    @Test
    fun aFileThatCannotBeWrittenFailsAndKeepsNothing() = runTest {
        phone.file.writeFails = true
        assertEquals(HandMemory.Failed, phone.learns("Parks on a steep hill"))
        assertEquals(HandMemory.Failed, phone.book.answer(ProfileChoice.HandTools))
        assertEquals(emptyList(), phone.remembered())
        assertEquals(emptyMap(), phone.store().profile)
    }

    @Test
    fun anAnswerReplacesTheOneFromACall() = runTest {
        phone.hears(today - 1.days, profile = listOf(ProfileChoice.CodeReaderOnly))
        assertEquals(HandMemory.Saved, phone.book.answer(ProfileChoice.FullGarage))
        assertEquals(HandMemory.Saved, phone.book.answer(ProfileChoice.JackAndStands))
        assertEquals(ProfileChoice.JackAndStands, phone.reopened().answerIn(ProfileSlot.Tools))
    }

    @Test
    fun anOlderCallReadLaterDoesNotUndoAnAnswerGivenByHand() = runTest {
        phone.book.answer(ProfileChoice.FullGarage)
        phone.hears(today - 1.hours, profile = listOf(ProfileChoice.CodeReaderOnly))
        assertEquals(ProfileChoice.FullGarage, phone.answerIn(ProfileSlot.Tools))
    }

    @Test
    fun aShopIsCheckedAsAnyTextIs() = runTest {
        assertEquals(HandMemory.Refused(TextRefusal.LongNumber), phone.book.answer(PreferredShop("Main Street Garage", "5551234567")))
        assertEquals(HandMemory.Saved, phone.book.answer(PreferredShop("Main Street Garage", null)))
        assertEquals(PreferredShop("Main Street Garage", null), phone.reopened().answerIn(ProfileSlot.PreferredShop))
    }

    @Test
    fun anAnswerGivenRightAfterItsSlotWasForgottenStaysOnEveryPhone() = runTest {
        val synced = phoneHolding(MemoryStore.Empty, someMarks)
        synced.book.answer(ProfileChoice.HandTools)
        synced.book.forget(MemoryItem.Profile(ProfileSlot.Tools))
        assertEquals(HandMemory.Saved, synced.book.answer(ProfileChoice.FullGarage))
        assertStaysOnEveryPhone(synced) { assertEquals(ProfileChoice.FullGarage, it.answerIn(ProfileSlot.Tools)) }
    }

    @Test
    fun whatIsWrittenRightAfterForgettingEverythingStaysOnEveryPhone() = runTest {
        val synced = phoneHolding(memoryOf(userFact("Drives the highway")), someMarks)
        assertTrue(synced.book.forgetEverything())
        synced.learns("Parks on a steep hill")
        synced.book.answer(ProfileChoice.FullGarage)
        assertStaysOnEveryPhone(synced) {
            assertEquals(listOf("Parks on a steep hill"), it.remembered())
            assertEquals(ProfileChoice.FullGarage, it.answerIn(ProfileSlot.Tools))
        }
    }

    @Test
    fun aClockSetBackAfterForgettingDoesNotSwallowWhatIsWrittenNext() = runTest {
        val synced = phoneHolding(memoryOf(userFact("Drives the highway")), someMarks)
        synced.book.answer(ProfileChoice.HandTools)
        synced.book.forgetEverything()
        synced.now = today - 30.minutes
        synced.learns("Parks on a steep hill")
        synced.book.answer(ProfileChoice.FullGarage)
        synced.now = today + 1.days
        assertStaysOnEveryPhone(synced) {
            assertEquals(listOf("Parks on a steep hill"), it.remembered())
            assertEquals(ProfileChoice.FullGarage, it.answerIn(ProfileSlot.Tools))
        }
    }

    @Test
    fun aPhoneThatRemembersNothingSaysItFailed() = runTest {
        assertEquals(HandMemory.Failed, NoCallMemory.learn("Parks on a steep hill", null))
        assertEquals(HandMemory.Failed, NoCallMemory.answer(ProfileChoice.HandTools))
    }

    private suspend fun assertStaysOnEveryPhone(phone: MemoryPhone, check: suspend (MemoryPhone) -> Unit) {
        val other = MemoryPhone(now = phone.now)
        val account = MemoryAccount()
        account.sync(phone, other, phone)
        check(phone.reopened())
        check(other)
    }
}

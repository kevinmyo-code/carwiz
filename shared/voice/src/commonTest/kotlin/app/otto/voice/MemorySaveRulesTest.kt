package app.otto.voice

import app.otto.sync.SyncMarks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class MemorySaveRulesTest {
    private val signedOut = someMarks.copy(signedOut = true)
    private val full = (1..MemoryCaps.USER_FACTS).map { userFact("Fact $it", lastWeek + it.hours) }
    private val old = carFact("Old", at = today - 366.days)

    private fun saved(phone: MemoryPhone): Set<String> = Json.decodeFromString<MemoryRecord>(checkNotNull(phone.file.text)).memories.map { it.text }.toSet()

    private suspend fun afterACall(marks: SyncMarks?): MemoryPhone =
        phoneHolding(memoryOf(old, *full.toTypedArray()), marks).also { it.hears(today, MemoryChange.Learn(MemoryKind.AboutUser, "New")) }

    @Test
    fun aPhoneThatNeverSignedInAgesAndCapsItsMemoryOnEachSaveAndSoDoesASignedOutOne() = runTest {
        listOf(null, signedOut).forEach { marks -> assertEquals(full.drop(1).map { it.text }.toSet() + "New", saved(afterACall(marks)), "$marks") }
    }

    @Test
    fun aPhoneInStepWithAnAccountLeavesThatToTheNextRoundAndShowsTheSame() = runTest {
        val phone = afterACall(someMarks)
        val shown = full.drop(1).map { it.text }.toSet() + "New"
        assertEquals(full.map { it.text }.toSet() + "New" + "Old", saved(phone))
        assertEquals(shown, phone.store().memories.map { it.text }.toSet())
        assertEquals(afterACall(null).book.recall(), phone.book.recall())
        phone.take()
        assertEquals(shown, saved(phone))
    }

    @Test
    fun theDistillerAndTheGateSeeOnlyWhatIsShown() = runTest {
        val phone = phoneHolding(memoryOf(userFact("Lives in Denver", today - 366.days, id = "0")), someMarks)
        val call = aCall(today, question = "Does it still shake above sixty")
        phone.book.track(call)
        val changes = Distilled.Changes("Talked", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver"), MemoryChange.Mentioned(MemoryId("0"))))
        val gated = assertIs<DistilSave.Kept>(phone.book.distilled(call, changes) { true }).gated
        assertEquals(listOf<MemoryChange>(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")), gated.kept)
        assertEquals(listOf("an id that was not sent"), gated.refused)
    }

    @Test
    fun aCallThatStartedBeforeTheMemoryWasEmptiedAndIsSavedAfterTeachesNothing() = runTest {
        val phone = phoneHolding(MemoryStore.Empty, someMarks)
        phone.book.forgetEverything()
        phone.hears(today - 1.hours, MemoryChange.Learn(MemoryKind.AboutUser, "Lost the job"))
        assertEquals(emptyList(), phone.store().memories)
        assertEquals(emptyList(), phone.store().pending)
    }

    @Test
    fun onlyAPhoneInStepWithAnAccountKeepsWhatTheUserForgotForTheOthers() = runTest {
        for ((marks, kept) in listOf(null to false, signedOut to false, someMarks to true)) {
            val phone = phoneHolding(memoryOf(nightDriver, winterTyres), marks)
            phone.book.forget(MemoryItem.Learned(nightDriver.id))
            assertEquals(kept, forgottenKey(factKey("night")) in phone.parts(), "$marks")
            phone.book.forgetEverything()
            assertEquals(kept, forgotEverythingKey in phone.parts(), "$marks")
            assertEquals(kept, checkNotNull(phone.file.text).contains("emptiedMs"), "$marks")
        }
    }

    @Test
    fun undoTakesTheForgettingBack() = runTest {
        val phone = phoneHolding(wholeMemory, someMarks)
        val before = phone.parts()
        val items = listOf(MemoryItem.Learned(nightDriver.id), MemoryItem.Note(callAt(FIRST_CALL)), MemoryItem.Profile(ProfileSlot.Tools))
        val undos = items.map { assertIs<Forgetting.Forgot>(phone.book.forget(it)).undo }
        assertEquals(before.keys - items.map { it.partKey }.toSet() + items.map { forgottenKey(it.partKey) }, phone.parts().keys)
        undos.forEach { assertTrue(phone.book.restore(it) { true }) }
        assertEquals(before, phone.reopened().parts())
    }

    @Test
    fun aNewAccountDoesNotHearWhatTheUserForgotUnderTheLast() = runTest {
        val phone = phoneHolding(memoryOf(nightDriver, winterTyres), someMarks)
        phone.book.forget(MemoryItem.Learned(nightDriver.id))
        phone.book.forgetEverything()
        assertTrue(phone.synced.remark { it?.copy(signedOut = true) })
        assertTrue(forgotEverythingKey in phone.parts())
        assertTrue(phone.synced.remark { SyncMarks("user-2") })
        assertEquals(emptyMap(), phone.reopened().parts())
        assertEquals("user-2", phone.reopened().marks()?.account)
    }

    @Test
    fun aFileFromBeforeThisLoadsAndAMemoryThatForgotNothingSavesAsBefore() = runTest {
        val text = """{"memories":[{"id":"night","kind":"user","text":"Night driver","learnedMs":$FIRST_CALL,"sourcesMs":[$FIRST_CALL]}],"notes":[],"ledger":[{"callMs":$FIRST_CALL,"state":"done"}]}"""
        val phone = MemoryPhone(FakeMemoryFile(text))
        assertTrue(phone.store().forgotten.isEmpty())
        assertNull(phone.store().emptiedAt)
        phone.book.track(aCall(today))
        assertNull(Regex("forgotten|emptied").find(checkNotNull(phone.file.text)))
    }
}

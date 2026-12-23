package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryEditsTest {
    private class Shelf(var forgets: Boolean = true) : CallMemory {
        val kept = MutableStateFlow<MemoryShelf>(MemoryShelf.Loading)
        val forgotten = mutableListOf<MemoryItem>()
        val restored = mutableListOf<Forgotten>()

        override val recall = Memory { Recall.Off }
        override val shelf = kept

        override fun start() = Unit

        override suspend fun kept(call: PastCall) = Unit

        override suspend fun deleted(call: Instant) = true

        override suspend fun deletedAll() = true

        override suspend fun forgetCar(car: CarId) = true

        override suspend fun learn(text: String, car: CarId?) = if (forgets) HandMemory.Saved else HandMemory.Failed

        override suspend fun answer(answer: ProfileAnswer) = if (forgets) HandMemory.Saved else HandMemory.Failed

        override suspend fun forget(item: MemoryItem): Forgetting {
            if (!forgets) return Forgetting.Failed
            forgotten += item
            return Forgetting.Forgot(Forgotten.Note(CallNote((item as MemoryItem.Note).call, null, "Asked about a shake"), 0))
        }

        override suspend fun restore(item: Forgotten) = forgets.also { if (it) restored += item }

        override suspend fun forgetEverything() = forgets

        override suspend fun wipe() = true
    }

    private fun TestScope.editsOf(memory: CallMemory) = MemoryEdits(memory, backgroundScope)

    @Test
    fun theScreenShowsWhatTheStoreHolds() = runTest {
        val memory = Shelf()
        val edits = editsOf(memory)
        memory.kept.value = MemoryShelf.Kept(MemoryStore.Empty)
        runCurrent()
        assertEquals(MemoryShelf.Kept(MemoryStore.Empty), edits.shelf.value)
    }

    @Test
    fun aForgetThatFailsSaysSoAndTheNextOneThatWorksClearsIt() = runTest {
        val memory = Shelf(forgets = false)
        val edits = editsOf(memory)
        edits.forgetEverything()
        runCurrent()
        assertTrue(edits.failed.value)
        memory.forgets = true
        edits.forget(MemoryItem.Note(Instant.parse("2026-12-12T09:00:00Z")))
        runCurrent()
        assertFalse(edits.failed.value)
        assertEquals(1, memory.forgotten.size)
    }

    @Test
    fun aForgottenItemOffersUndoAndUndoPutsItBackOnce() = runTest {
        val memory = Shelf()
        val edits = editsOf(memory)
        edits.forget(MemoryItem.Note(monday))
        runCurrent()
        val shown = assertNotNull(edits.undo.value)
        edits.undo(shown)
        edits.undo(shown)
        runCurrent()
        assertEquals(listOf(shown.forgotten), memory.restored)
        assertNull(edits.undo.value)
    }

    @Test
    fun undoGoesWhenItsTimeIsUpOrWhenEverythingIsForgotten() = runTest {
        val memory = Shelf()
        val edits = editsOf(memory)
        edits.forget(MemoryItem.Note(monday))
        runCurrent()
        edits.undoGone(assertNotNull(edits.undo.value))
        assertNull(edits.undo.value)
        edits.forget(MemoryItem.Note(monday))
        runCurrent()
        edits.forgetEverything()
        assertNull(edits.undo.value)
    }

    @Test
    fun aForgetThatFailsOffersNoUndo() = runTest {
        val edits = editsOf(Shelf(forgets = false))
        edits.forget(MemoryItem.Note(monday))
        runCurrent()
        assertNull(edits.undo.value)
        assertTrue(edits.failed.value)
    }

    @Test
    fun theScreenHearsHowAMemoryWrittenByHandEnded() = runTest {
        val memory = Shelf()
        val edits = editsOf(memory)
        val ends = mutableListOf<HandMemory>()
        edits.learn("Parks on a steep hill", null) { ends += it }
        runCurrent()
        memory.forgets = false
        edits.answer(ProfileChoice.HandTools) { ends += it }
        runCurrent()
        assertEquals(listOf(HandMemory.Saved, HandMemory.Failed), ends)
    }

    private companion object {
        val monday: Instant = Instant.parse("2026-12-12T09:00:00Z")
    }
}

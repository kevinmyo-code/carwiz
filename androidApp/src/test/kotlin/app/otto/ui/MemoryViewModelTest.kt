package app.otto.ui

import app.otto.model.CarId
import app.otto.voice.CallMemory
import app.otto.voice.CallNote
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.Memory
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PastCall
import app.otto.voice.Recall
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryViewModelTest {
    private val main = StandardTestDispatcher()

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

        override suspend fun forget(item: MemoryItem): Forgetting {
            if (!forgets) return Forgetting.Failed
            forgotten += item
            return Forgetting.Forgot(Forgotten.Note(CallNote((item as MemoryItem.Note).call, null, "Asked about a shake"), 0))
        }

        override suspend fun restore(item: Forgotten) = forgets.also { if (it) restored += item }

        override suspend fun forgetEverything() = forgets

        override suspend fun wipe() = true
    }

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun theScreenShowsWhatTheStoreHolds() = runTest(main) {
        val memory = Shelf()
        val viewModel = MemoryViewModel(memory)
        memory.kept.value = MemoryShelf.Kept(MemoryStore.Empty)
        runCurrent()
        assertEquals(MemoryShelf.Kept(MemoryStore.Empty), viewModel.shelf.value)
    }

    @Test
    fun aForgetThatFailsSaysSoAndTheNextOneThatWorksClearsIt() = runTest(main) {
        val memory = Shelf(forgets = false)
        val viewModel = MemoryViewModel(memory)
        viewModel.forgetEverything()
        runCurrent()
        assertTrue(viewModel.failed.value)
        memory.forgets = true
        viewModel.forget(MemoryItem.Note(Instant.parse("2026-12-12T09:00:00Z")))
        runCurrent()
        assertFalse(viewModel.failed.value)
        assertEquals(1, memory.forgotten.size)
    }

    @Test
    fun aForgottenItemOffersUndoAndUndoPutsItBackOnce() = runTest(main) {
        val memory = Shelf()
        val viewModel = MemoryViewModel(memory)
        viewModel.forget(MemoryItem.Note(monday))
        runCurrent()
        val shown = assertNotNull(viewModel.undo.value)
        viewModel.undo(shown)
        viewModel.undo(shown)
        runCurrent()
        assertEquals(listOf(shown.forgotten), memory.restored)
        assertNull(viewModel.undo.value)
    }

    @Test
    fun undoGoesWhenItsTimeIsUpOrWhenEverythingIsForgotten() = runTest(main) {
        val memory = Shelf()
        val viewModel = MemoryViewModel(memory)
        viewModel.forget(MemoryItem.Note(monday))
        runCurrent()
        viewModel.undoGone(assertNotNull(viewModel.undo.value))
        assertNull(viewModel.undo.value)
        viewModel.forget(MemoryItem.Note(monday))
        runCurrent()
        viewModel.forgetEverything()
        assertNull(viewModel.undo.value)
    }

    @Test
    fun aForgetThatFailsOffersNoUndo() = runTest(main) {
        val viewModel = MemoryViewModel(Shelf(forgets = false))
        viewModel.forget(MemoryItem.Note(monday))
        runCurrent()
        assertNull(viewModel.undo.value)
        assertTrue(viewModel.failed.value)
    }

    private companion object {
        val monday: Instant = Instant.parse("2026-12-12T09:00:00Z")
    }
}

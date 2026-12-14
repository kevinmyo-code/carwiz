package app.otto.ui

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import app.otto.voice.DeleteOutcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteUploadsViewModelTest {
    private val main = StandardTestDispatcher()
    private val answers = ArrayDeque<CompletableDeferred<DeleteOutcome>>()
    private var deletes = 0
    private val viewModel = DeleteUploadsViewModel {
        deletes++
        answers.removeFirst().await()
    }

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun askingThenDeletingEndsDeleted() = runTest(main) {
        val answer = CompletableDeferred<DeleteOutcome>().also(answers::add)
        viewModel.ask()
        assertEquals(DeleteUploads.Asking(), viewModel.state.value)
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteUploads.Deleting, viewModel.state.value)
        viewModel.close()
        assertEquals(DeleteUploads.Deleting, viewModel.state.value)
        answer.complete(DeleteOutcome.Deleted)
        runCurrent()
        assertEquals(DeleteUploads.Deleted, viewModel.state.value)
    }

    @Test
    fun aFailedDeleteAsksAgainAndATryAgainDeletesAgain() = runTest(main) {
        answers += CompletableDeferred(DeleteOutcome.NotDeleted)
        answers += CompletableDeferred(DeleteOutcome.Deleted)
        viewModel.ask()
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteUploads.Asking(failed = true), viewModel.state.value)
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteUploads.Deleted, viewModel.state.value)
        assertEquals(2, deletes)
    }

    @Test
    fun aDeleteTheServerDidNotGetYetSaysItHappensWhenOnline() = runTest(main) {
        answers += CompletableDeferred(DeleteOutcome.ServerCopyLater)
        viewModel.ask()
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteUploads.DeletedWhenOnline, viewModel.state.value)
        viewModel.close()
        assertEquals(DeleteUploads.Closed, viewModel.state.value)
    }

    @Test
    fun deletingIsOnlyPossibleAfterAsking() = runTest(main) {
        viewModel.delete()
        runCurrent()
        assertEquals(DeleteUploads.Closed, viewModel.state.value)
        assertEquals(0, deletes)
    }
}

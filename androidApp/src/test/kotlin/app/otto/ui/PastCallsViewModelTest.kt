package app.otto.ui

import app.otto.voice.CallHistory
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.PastCallsFile
import app.otto.voice.ServerAnswer
import app.otto.voice.TrainingCopy
import app.otto.voice.TranscriptUploader
import app.otto.voice.TranscriptUploads
import app.otto.voice.UnreadableCallsCopy
import app.otto.voice.VoiceLog
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PastCallsViewModelTest {
    private class Disk : PastCallsFile, UnreadableCallsCopy {
        var text: String? = null
        var full = false

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            if (full) throw IllegalStateException("disk full")
            this.text = text
        }

        override suspend fun keep(text: String) = Unit

        override suspend fun keptAt(): Instant? = null

        override suspend fun drop() = Unit
    }

    private val main = StandardTestDispatcher()
    private val disk = Disk()
    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val history = CallHistory(disk, disk, { now }, VoiceLog {})
    private val call = pastCall(started = now - 1.hours)
    private var serverAnswer: ServerAnswer = ServerAnswer.Done
    private val serverDeletes = mutableListOf<Instant?>()
    private val server = object : TranscriptUploads {
        override suspend fun upload(call: PastCall) = ServerAnswer.Done

        override suspend fun delete(started: Instant) = serverAnswer.also { serverDeletes += started }

        override suspend fun deleteAll() = serverAnswer.also { serverDeletes += null }
    }
    private val uploader = TranscriptUploader(history, server, MutableStateFlow(false), VoiceLog {})

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModelWithOneCall(kept: PastCall = call): PastCallsViewModel {
        val viewModel = PastCallsViewModel(history, uploader)
        runCurrent()
        history.keep(kept)
        runCurrent()
        viewModel.toastGone(checkNotNull(viewModel.toast.value))
        return viewModel
    }

    @Test
    fun aSavedCallIsAToast() = runTest(main) {
        val viewModel = PastCallsViewModel(history, uploader)
        runCurrent()
        history.keep(call)
        runCurrent()
        assertEquals(PastCallsNotice.Saved, viewModel.toast.value?.notice)
    }

    @Test
    fun aCallThatCannotBeSavedIsAToast() = runTest(main) {
        val viewModel = PastCallsViewModel(history, uploader)
        runCurrent()
        disk.full = true
        history.keep(call)
        runCurrent()
        assertEquals(PastCallsNotice.NotSaved, viewModel.toast.value?.notice)
    }

    @Test
    fun aDeleteThatCannotBeWrittenSaysSoAndKeepsTheCall() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        disk.full = true
        viewModel.delete(call)
        runCurrent()
        assertEquals(PastCallsNotice.CallNotDeleted, viewModel.toast.value?.notice)
        assertEquals(PastCalls.Kept(listOf(call)), viewModel.calls.value)
    }

    @Test
    fun aDeleteAllThatCannotBeWrittenSaysSoAndKeepsTheCalls() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        disk.full = true
        viewModel.deleteAll()
        runCurrent()
        assertEquals(PastCallsNotice.CallsNotDeleted, viewModel.toast.value?.notice)
        assertEquals(PastCalls.Kept(listOf(call)), viewModel.calls.value)
    }

    @Test
    fun aDeleteThatWorksShowsNoToast() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        viewModel.delete(call)
        runCurrent()
        assertNull(viewModel.toast.value)
        assertEquals(PastCalls.Kept(emptyList()), viewModel.calls.value)
    }

    @Test
    fun theSameFailureTwiceIsTwoToasts() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        disk.full = true
        viewModel.delete(call)
        runCurrent()
        val first = checkNotNull(viewModel.toast.value)
        viewModel.delete(call)
        runCurrent()
        assertEquals(first.notice, viewModel.toast.value?.notice)
        assertNotEquals(first, viewModel.toast.value)
    }

    @Test
    fun anOlderToastGoingLeavesTheNewerOne() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        disk.full = true
        viewModel.delete(call)
        runCurrent()
        val older = checkNotNull(viewModel.toast.value)
        viewModel.deleteAll()
        runCurrent()
        viewModel.toastGone(older)
        assertEquals(PastCallsNotice.CallsNotDeleted, viewModel.toast.value?.notice)
    }

    @Test
    fun deletingAnUploadedCallDeletesTheServerCopyAndKeepsTheCallWhenTheServerIsNotReached() = runTest(main) {
        val sent = call.copy(training = TrainingCopy.Sent)
        val viewModel = viewModelWithOneCall(sent)
        serverAnswer = ServerAnswer.Failed("network")
        viewModel.delete(sent)
        runCurrent()
        assertEquals(PastCallsNotice.CallNotDeleted, viewModel.toast.value?.notice)
        assertEquals(PastCalls.Kept(listOf(sent)), viewModel.calls.value)
        serverAnswer = ServerAnswer.Done
        viewModel.deleteAll()
        runCurrent()
        assertEquals(listOf(sent.started, null), serverDeletes)
        assertEquals(PastCalls.Kept(emptyList()), viewModel.calls.value)
    }

    @Test
    fun deletingACallThatWasNeverUploadedLeavesTheServerAlone() = runTest(main) {
        val viewModel = viewModelWithOneCall()
        viewModel.delete(call)
        runCurrent()
        assertEquals(emptyList(), serverDeletes)
    }
}

package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class StoredCallMemoryTest {
    private val file = FakeMemoryFile()
    private val pastCalls = FakePastCallsFile()
    private val log = VoiceLog {}
    private val copy = FakeUnreadableCopy()
    private val book = MemoryBook(file, copy, { today }, log)
    private val history = CallHistory(pastCalls, FakeUnreadableCopy(), { today }, log)
    private val shake = aCall(today - 1.hours).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60 on the highway", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 5.seconds)),
    )
    private val learnsTheShake = CallDistiller { _, _, _, _ -> Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))) }

    private val remembers = MutableStateFlow(true)

    private fun memory(scope: CoroutineScope, distiller: CallDistiller) = StoredCallMemory(book, DistillJob(book, history, distiller, { true }, { false }, log, RecordingDiagnoses()), { true }, remembers, scope, log)

    @Test
    fun aCallKeptWhenItEndsIsDistilledAndRecalledInTheNextCall() = runTest {
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        history.keep(shake)
        memory.kept(shake)
        runCurrent()
        val recall = memory.recall.recall() as Recall.Known
        assertEquals(listOf("Shakes above 60 mph on the highway"), recall.cars.getValue(gtiId).issues.map { it.text })
    }

    @Test
    fun aCallDeletedBeforeItsDistilIsNeverSent() = runTest {
        var asked = 0
        val memory = memory(backgroundScope) { _, _, _, _ -> Distilled.Changes("Note", emptyList()).also { asked++ } }
        book.track(shake)
        assertTrue(memory.deleted(shake.started))
        memory.start()
        runCurrent()
        assertEquals(0, asked)
    }

    @Test
    fun aWipeStopsTheRunningDistilBeforeItDeletesTheFile() = runTest {
        var stopped = false
        val memory = memory(backgroundScope) { _, _, _, _ ->
            try {
                awaitCancellation()
            } finally {
                stopped = true
            }
        }
        history.keep(shake)
        memory.start()
        runCurrent()
        memory.kept(shake)
        runCurrent()
        assertTrue(memory.wipe())
        assertTrue(stopped)
        assertNull(file.text)
        assertEquals(Recall.Known.Nothing, memory.recall.recall())
    }

    @Test
    fun withTheSwitchOffACallIsNeverTrackedOrSentAndNoFileIsWritten() = runTest {
        remembers.value = false
        var asked = 0
        val memory = memory(backgroundScope) { _, _, _, _ -> Distilled.Changes("Note", emptyList()).also { asked++ } }
        memory.start()
        runCurrent()
        history.keep(shake)
        memory.kept(shake)
        runCurrent()
        assertEquals(0, asked)
        assertNull(file.text)
        assertEquals(Recall.Off, memory.recall.recall())
    }

    @Test
    fun turningTheSwitchOffStopsTheRunningDistilAndTheCallIsNeverSentAgain() = runTest {
        var asked = 0
        var stopped = false
        val memory = memory(backgroundScope) { _, _, _, _ ->
            asked++
            try {
                awaitCancellation()
            } finally {
                stopped = true
            }
        }
        history.keep(shake)
        memory.start()
        runCurrent()
        memory.kept(shake)
        runCurrent()
        remembers.value = false
        runCurrent()
        assertTrue(stopped)
        assertEquals(DistillState.Skipped(MemoryStore.SWITCHED_OFF), book.kept()!!.ledger[shake.started])
        remembers.value = true
        runCurrent()
        assertEquals(1, asked)
    }

    @Test
    fun turningTheSwitchOffDiscardsACallWaitingForItsDistilAndKeepsThatOnDisk() = runTest {
        val memory = memory(backgroundScope) { _, _, _, _ -> awaitCancellation() }
        history.keep(shake)
        memory.start()
        runCurrent()
        memory.kept(shake)
        runCurrent()
        remembers.value = false
        runCurrent()
        val reread = MemoryBook(file, FakeUnreadableCopy(), { today }, log).apply { load() }
        assertEquals(DistillState.Skipped(MemoryStore.SWITCHED_OFF), reread.kept()!!.ledger[shake.started])
    }

    @Test
    fun turningTheSwitchOffLeavesADamagedFileAsItIsAndSetsNothingAside() = runTest {
        file.text = "{ not json"
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        remembers.value = false
        runCurrent()
        assertEquals("{ not json", file.text)
        assertNull(copy.text)
    }

    @Test
    fun turningTheSwitchOffReadsAFileThatFailedToLoadAndThenSkipsItsWaitingCalls() = runTest {
        book.track(shake)
        file.readFails = true
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        assertEquals(MemoryShelf.Unreadable, memory.shelf.first())
        file.readFails = false
        remembers.value = false
        runCurrent()
        assertEquals(DistillState.Skipped(MemoryStore.SWITCHED_OFF), book.kept()!!.ledger[shake.started])
    }

    @Test
    fun turningTheSwitchOffWritesNothingWhileTheFileStillCannotBeRead() = runTest {
        book.track(shake)
        val waiting = file.text
        file.readFails = true
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        remembers.value = false
        runCurrent()
        assertEquals(waiting, file.text)
        assertNull(copy.text)
    }

    @Test
    fun turningTheSwitchOffForgetsNothingAndTurningItOnRecallsItAgain() = runTest {
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        history.keep(shake)
        memory.kept(shake)
        runCurrent()
        remembers.value = false
        runCurrent()
        assertEquals(Recall.Off, memory.recall.recall())
        val shown = memory.shelf.first() as MemoryShelf.Kept
        assertEquals(listOf("Shakes above 60 mph on the highway"), shown.store.memories.map { it.text })
        remembers.value = true
        runCurrent()
        assertEquals(listOf("Shakes above 60 mph on the highway"), (memory.recall.recall() as Recall.Known).cars.getValue(gtiId).issues.map { it.text })
    }

    @Test
    fun deletingACallThatWasDistilledForgetsWhatItTaught() = runTest {
        val memory = memory(backgroundScope, learnsTheShake)
        memory.start()
        runCurrent()
        history.keep(shake)
        memory.kept(shake)
        runCurrent()
        assertTrue(memory.deleted(shake.started))
        assertEquals(Recall.Known.Nothing, memory.recall.recall())
    }
}

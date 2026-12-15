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
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class StoredCallMemoryTest {
    private val file = FakeMemoryFile()
    private val pastCalls = FakePastCallsFile()
    private val log = VoiceLog {}
    private val book = MemoryBook(file, { today }, log)
    private val history = CallHistory(pastCalls, FakeUnreadableCallsCopy(), { today }, log)
    private val shake = aCall(today - 1.hours).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, "My car shakes above 60 on the highway", 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 5.seconds)),
    )
    private val learnsTheShake = CallDistiller { _, _ -> Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))) }

    private fun memory(scope: CoroutineScope, distiller: CallDistiller) = StoredCallMemory(book, DistillJob(book, history, distiller, { false }, log), scope, log)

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
        val memory = memory(backgroundScope) { _, _ -> Distilled.Changes("Note", emptyList()).also { asked++ } }
        book.track(shake)
        assertTrue(memory.deleted(shake.started))
        memory.start()
        runCurrent()
        assertEquals(0, asked)
    }

    @Test
    fun aWipeStopsTheRunningDistilBeforeItDeletesTheFile() = runTest {
        var stopped = false
        val memory = memory(backgroundScope) { _, _ ->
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
}

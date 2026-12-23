package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class StoredForgetDeskTest {
    private class Disk : PastCallsFile, UnreadableCopy {
        var text: String? = null

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }

        override suspend fun keep(text: String) = Unit

        override suspend fun keptAt(): Instant? = null

        override suspend fun drop() = Unit
    }

    private val now = Instant.parse("2026-12-12T09:00:00Z")
    private val disk = Disk()
    private val history = CallHistory(disk, disk, { now }, VoiceLog {})
    private val memoryText = object : MemoryFile {
        var text: String? = null

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }

        override suspend fun delete() {
            text = null
        }
    }
    private val book = MemoryBook(memoryText, Disk(), { now }, VoiceLog {})
    private val call = aCall(started = now - 1.hours).copy(lines = listOf(PastLine.Said(TranscriptLine.Who.User, "It rattles when it is cold", 1.minutes)))
    private var serverTakes = 0.minutes
    private val deletes = object : CallDeletes {
        override suspend fun deleteCall(started: Instant): DeleteOutcome = if (history.delete(started)) DeleteOutcome.Deleted.also { delay(serverTakes) } else DeleteOutcome.NotDeleted

        override suspend fun deleteAllCalls(): DeleteOutcome = if (history.deleteAll()) DeleteOutcome.Deleted.also { delay(serverTakes) } else DeleteOutcome.NotDeleted
    }

    private suspend fun TestScope.desk(): StoredForgetDesk {
        val memory = StoredCallMemory(book, DistillJob(book, history, { _, _, _, _ -> error("these tests never distil") }, { true }, { true }, VoiceLog {}, RecordingDiagnoses()), { true }, MutableStateFlow(true), backgroundScope, VoiceLog {})
        book.load()
        history.keep(call)
        book.track(call)
        book.distilled(call, Distilled.Changes("Asked about a rattle.", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Has a dog named Rex"))), { true })
        return StoredForgetDesk(memory, history, PastCallDeletion(deletes, memory), { "GTI" }, backgroundScope)
    }

    @Test
    fun theNotesOnTheMemoryScreenAreListedAndForgotten() = runTest {
        val desk = desk()
        assertEquals(listOf("Has a dog named Rex", "Asked about a rattle."), desk.notes()?.map { it.words })
        val forgot = assertIs<Forgetting.Forgot>(desk.forget(desk.notes()!!.first().item))
        assertEquals(listOf("Asked about a rattle."), desk.notes()?.map { it.words })
        desk.putBack(forgot.undo)
        assertEquals(2, desk.notes()?.size)
        desk.forgetEverything()
        assertEquals(emptyList(), desk.notes())
    }

    @Test
    fun aDeletedCallTakesWhatWasLearnedOnlyFromIt() = runTest {
        val desk = desk()
        assertEquals(listOf(call.started), desk.calls()?.map { it.started })
        assertEquals(CallsDeleted.Done, desk.deleteCall(call.started))
        assertEquals(emptyList(), desk.calls())
        assertEquals(emptyList(), desk.notes())
    }

    @Test
    fun aSlowServerIsToldAsStillDeletingAndTheCallIsGoneFromThePhone() = runTest {
        serverTakes = 5.minutes
        val desk = desk()
        assertEquals(CallsDeleted.StillDeleting, desk.deleteAllCalls())
        assertEquals(emptyList(), desk.calls())
    }

    @Test
    fun anUnreadableStoreIsNeverAnEmptyList() = runTest {
        memoryText.text = "not json"
        disk.text = "not json"
        val memory = StoredCallMemory(book, DistillJob(book, history, { _, _, _, _ -> error("these tests never distil") }, { true }, { true }, VoiceLog {}, RecordingDiagnoses()), { true }, MutableStateFlow(true), backgroundScope, VoiceLog {})
        book.load()
        val desk = StoredForgetDesk(memory, history, PastCallDeletion(deletes, memory), { null }, backgroundScope)
        assertNull(desk.notes())
        assertNull(desk.calls())
    }

    @Test
    fun aCallInWhichTheUserAskedToForgetLeavesNoNotes() = runTest {
        desk()
        val asked = aCall(started = now).copy(tools = listOf(OttoTool.Forget.toolName))
        book.track(asked)
        assertEquals(DistillState.Skipped(MemoryStore.FORGOT_IN_CALL), book.kept()?.ledger?.get(asked.started))
    }

    @Test
    fun theSavedCallDoesNotKeepTheListOfNotes() {
        val answers = ToolAnswerLog().apply { add(1.minutes, OttoTool.Forget.toolName, "1. Has a dog named Rex") }
        assertEquals(listOf(AnsweredTool(1.minutes, OttoTool.Forget.toolName, ToolAnswerLog.FORGET_WITHHELD)), answers.answers())
    }
}

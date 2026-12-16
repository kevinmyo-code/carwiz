package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.test.runTest

class PhoneOnlyCallDeletesTest {
    private val file = FakePastCallsFile()
    private val history = CallHistory(file, FakeUnreadableCopy(), { today }, VoiceLog {})
    private val deletes = PhoneOnlyCallDeletes(history)
    private val first = aCall(today - 2.hours)
    private val second = aCall(today - 1.hours)

    @Test
    fun aDeletedCallLeavesTheOthers() = runTest {
        history.keep(first)
        history.keep(second)
        assertEquals(DeleteOutcome.Deleted, deletes.deleteCall(first.started))
        assertEquals(PastCalls.Kept(listOf(second)), history.calls.value)
    }

    @Test
    fun deleteAllLeavesNoCalls() = runTest {
        history.keep(first)
        history.keep(second)
        assertEquals(DeleteOutcome.Deleted, deletes.deleteAllCalls())
        assertEquals(emptyList(), (history.calls.value as PastCalls.Kept).calls)
    }

    @Test
    fun aDeleteThatCannotBeWrittenKeepsTheCall() = runTest {
        history.keep(first)
        file.writeFails = true
        assertEquals(DeleteOutcome.NotDeleted, deletes.deleteCall(first.started))
        assertEquals(DeleteOutcome.NotDeleted, deletes.deleteAllCalls())
        assertEquals(PastCalls.Kept(listOf(first)), history.calls.value)
    }
}

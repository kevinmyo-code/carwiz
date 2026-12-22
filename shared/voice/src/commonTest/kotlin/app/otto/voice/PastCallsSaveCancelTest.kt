package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class PastCallsSaveCancelTest {
    private class SlowToEnd : PastCallsFile {
        var text: String? = null
        var ends = CompletableDeferred(Unit)

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
            ends.await()
        }
    }

    private val file = SlowToEnd()
    private val deleted = aCall(today - 2.hours)
    private val next = aCall(today - 1.hours)

    private fun history() = CallHistory(file, FakeUnreadableCopy(), { today }, VoiceLog {})

    private suspend fun TestScope.cutDuringTheWrite(work: suspend () -> Unit) {
        file.ends = CompletableDeferred()
        val cut: Job = launch { work() }
        runCurrent()
        cut.cancel()
        file.ends.complete(Unit)
        cut.join()
    }

    private suspend fun callsAfterARestart() = (history().apply { load() }.calls.value as PastCalls.Kept).calls

    @Test
    fun aCallDeletedAsTheAppClosesStaysDeletedAfterTheNextCall() = runTest {
        val history = history()
        history.keep(deleted)
        cutDuringTheWrite { history.delete(deleted.started) }
        history.keep(next)
        assertEquals(listOf(next), callsAfterARestart())
    }

    @Test
    fun allCallsDeletedAsTheAppClosesStayDeletedAfterTheNextCall() = runTest {
        val history = history()
        history.keep(deleted)
        cutDuringTheWrite { history.deleteAll() }
        history.keep(next)
        assertEquals(listOf(next), callsAfterARestart())
    }
}

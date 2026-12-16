package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class MemorySaveCancelTest {
    private class SlowMemoryFile : MemoryFile {
        var text: String? = null
        val writing = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()

        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
            writing.complete(Unit)
            finish.await()
        }

        override suspend fun delete() {
            text = null
        }
    }

    @Test
    fun cancellingTheCallerMidWriteLeavesTheDiskAndTheShelfAgreeing() = runTest {
        val file = SlowMemoryFile()
        val book = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {}).apply { load() }
        val call = aCall(today)
        val saving = launch { book.track(call) }
        runCurrent()
        assertTrue(file.writing.isCompleted)
        saving.cancel()
        file.finish.complete(Unit)
        saving.join()
        val fromDisk = MemoryBook(file, FakeUnreadableCopy(), { today }, VoiceLog {}).apply { load() }
        assertEquals(fromDisk.kept(), book.kept())
        assertTrue(call.started in book.kept()!!.ledger)
    }
}

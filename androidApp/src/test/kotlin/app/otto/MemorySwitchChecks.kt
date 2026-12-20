package app.otto

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.storage.MemoryFolder
import app.otto.voice.AudioMode
import app.otto.voice.Recall
import app.otto.voice.StoredCallMemory
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf

abstract class MemorySwitchChecks {
    protected val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun aCallEnds() {
        app.graph.currentCall.start(AudioMode.ChatOnly)
        idle()
        val call = checkNotNull(app.graph.currentCall.call.value)
        call.type("My car shakes above 60 on the highway")
        idle()
        call.type("It started last week")
        idle()
        app.graph.currentCall.close()
        idle()
    }

    @Test
    fun aNewInstallRemembersBetweenCalls() {
        assertEquals(true, app.savedRemembers.on.value)
    }

    @Test
    fun withTheSwitchOnRecallReadsTheMemoryStore() = runBlocking {
        assertIs<StoredCallMemory>(app.graph.callMemory)
        assertEquals(Recall.Known.Nothing, app.graph.callMemory.recall.recall())
    }

    @Test
    fun withTheSwitchOnACallThatEndsWaitsForItsDistil() = runBlocking {
        aCallEnds()
        assertEquals(1, (app.graph.callMemory.recall.recall() as Recall.Known).unread.size)
    }

    @Test
    fun withTheSwitchOffRecallIsOffAndACallThatEndsWritesNoMemoryFile() = runBlocking {
        app.savedRemembers.choose(false)
        idle()
        aCallEnds()
        assertEquals(Recall.Off, app.graph.callMemory.recall.recall())
        assertFalse(File(app.filesDir, MemoryFolder.NAME).exists())
    }
}

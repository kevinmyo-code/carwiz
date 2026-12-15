package app.otto.release

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.MemoryTestApplication
import app.otto.OttoApplication
import app.otto.storage.MemoryFolder
import app.otto.voice.AudioMode
import app.otto.voice.Recall
import app.otto.voice.demo.NoCallMemory
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = MemoryTestApplication::class)
class ReleaseMemoryTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun aReleaseBuildRemembersNothingUntilStepTwo() = runBlocking {
        assertSame(NoCallMemory, app.callMemory)
        assertEquals(Recall.Off, app.callMemory.recall.recall())
    }

    @Test
    fun aCallThatEndsInAReleaseBuildIsNeverTrackedSoNoStoreIsWritten() = runBlocking {
        app.currentCall.start(AudioMode.ChatOnly)
        idle()
        val call = checkNotNull(app.currentCall.call.value)
        call.type("My car shakes above 60 on the highway")
        idle()
        call.type("It started last week")
        idle()
        app.currentCall.close()
        idle()
        assertFalse(File(app.filesDir, MemoryFolder.NAME).exists())
    }
}

package app.otto

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.gemini.GeminiCallDistiller
import app.otto.gemini.GeminiRoute
import app.otto.voice.AudioMode
import app.otto.voice.MemoryRecall
import app.otto.voice.Recall
import app.otto.voice.StoredCallMemory
import app.otto.voice.VendorWiring
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = MemoryTestApplication::class)
class MemoryWiringTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun aDebugBuildRecallsFromTheMemoryStoreAndNotNothingRemembered() = runBlocking {
        assertIs<StoredCallMemory>(app.callMemory)
        assertIs<MemoryRecall>(app.callMemory.recall)
        assertEquals(Recall.Known.Nothing, app.callMemory.recall.recall())
    }

    @Test
    fun aCallThatEndsIsTrackedAndWaitsForItsDistil() = runBlocking {
        app.currentCall.start(AudioMode.ChatOnly)
        idle()
        val call = checkNotNull(app.currentCall.call.value)
        call.type("My car shakes above 60 on the highway")
        idle()
        call.type("It started last week")
        idle()
        app.currentCall.close()
        idle()
        assertEquals(1, (app.callMemory.recall.recall() as Recall.Known).unread.size)
    }

    @Test
    fun aBuildWithTheBackendDistilsThroughGemini() {
        assertIs<GeminiCallDistiller>(VendorWiring(GeminiRoute.ViaBackend("http://127.0.0.1:9")).callDistiller(app, VoiceLog {}))
    }

    @Test
    fun aBuildWithADirectKeyDistilsThroughGemini() {
        assertIs<GeminiCallDistiller>(VendorWiring(GeminiRoute.Direct("not-a-real-key")).callDistiller(app, VoiceLog {}))
    }

    @Test
    @Config(application = TestOttoApplication::class)
    fun aDemoBuildWithNoGeminiRouteRemembersNothing() = runBlocking {
        assertSame(NoCallMemory, app.callMemory)
        assertEquals(Recall.Off, app.callMemory.recall.recall())
    }
}

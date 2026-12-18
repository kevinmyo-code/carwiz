package app.otto

import androidx.test.core.app.ApplicationProvider
import app.otto.gemini.GeminiCallDistiller
import app.otto.gemini.GeminiRoute
import app.otto.voice.Recall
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = MemoryTestApplication::class)
class MemoryWiringTest : MemorySwitchChecks() {
    @Test
    fun aBuildWithTheBackendDistilsThroughGemini() {
        assertIs<GeminiCallDistiller>(VendorWiring(GeminiRoute.ViaBackend("http://127.0.0.1:9")) { false }.callDistiller(app, VoiceLog {}))
    }

    @Test
    fun aBuildWithADirectKeyDistilsThroughGemini() {
        assertIs<GeminiCallDistiller>(VendorWiring(GeminiRoute.Direct("not-a-real-key")) { false }.callDistiller(app, VoiceLog {}))
    }

    @Test
    @Config(application = TestOttoApplication::class)
    fun aDemoBuildWithNoGeminiRouteRemembersNothing() = runBlocking {
        val demo = ApplicationProvider.getApplicationContext<OttoApplication>()
        assertSame(NoCallMemory, demo.callMemory)
        assertEquals(Recall.Off, demo.callMemory.recall.recall())
    }
}

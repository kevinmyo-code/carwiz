package app.otto

import androidx.test.core.app.ApplicationProvider
import app.otto.bedrock.BedrockCallDistiller
import app.otto.gemini.GeminiRoute
import app.otto.voice.Distilled
import app.otto.voice.PastCall
import app.otto.voice.Recall
import app.otto.voice.VendorWiring
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoCallMemory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = MemoryTestApplication::class)
class MemoryWiringTest : MemorySwitchChecks() {
    @Test
    fun aBuildWithTheBackendDistilsThroughBedrock() {
        assertIs<BedrockCallDistiller>(VendorWiring(GeminiRoute.ViaBackend("http://127.0.0.1:9")).callDistiller(app, VoiceLog {}))
    }

    @Test
    fun aBuildWithADirectGeminiKeyHasNoBedrockKeySoItsCallsWaitToBeDistilled() = runBlocking<Unit> {
        val distiller = VendorWiring(GeminiRoute.Direct("not-a-real-key")).callDistiller(app, VoiceLog {})
        assertIs<Distilled.Retry>(distiller.distill(PastCall(Instant.parse("2026-12-15T09:00:00Z"), null, 1.minutes, emptyList()), emptyList(), emptyList()))
    }

    @Test
    @Config(application = TestOttoApplication::class)
    fun aDemoBuildWithNoGeminiRouteRemembersNothing() = runBlocking {
        val demo = ApplicationProvider.getApplicationContext<OttoApplication>()
        assertSame(NoCallMemory, demo.graph.callMemory)
        assertEquals(Recall.Off, demo.graph.callMemory.recall.recall())
    }
}

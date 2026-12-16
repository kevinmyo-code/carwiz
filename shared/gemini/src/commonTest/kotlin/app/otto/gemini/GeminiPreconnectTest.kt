package app.otto.gemini

import app.otto.voice.Preconnect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GeminiPreconnectTest {
    private val gemini = FakeGeminiStream()

    @Test
    fun anInstallWithATokenWarmsTheGeminiConnection() = runTest {
        assertEquals(Preconnect.Warmed, GeminiPreconnect(gemini) { true }.preconnect())
        assertEquals(1, gemini.warmUps)
    }

    @Test
    fun aWarmUpTheServerAnswersOutsideTwoHundredsIsRefusedWithThatStatus() = runTest {
        gemini.warmUpStatus = 503
        assertEquals(Preconnect.Refused(503), GeminiPreconnect(gemini) { true }.preconnect())
    }

    @Test
    fun anInstallWithNoTokenYetMakesNoCallSoAppOpenRegistersNothing() = runTest {
        assertEquals(Preconnect.Skipped("no_install_token"), GeminiPreconnect(gemini) { false }.preconnect())
        assertEquals(0, gemini.warmUps)
    }
}

package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class OttoCallVoiceTest {
    @Test
    fun vendorsThatCarrySpeechToSpeechRunTheCallOnItAndNeverAskTheCascadeModel() = runTest {
        val voice = FakeSpeechToSpeech(TestClock(testScheduler.timeSource))
        val parts = OttoCallParts(this, AudioMode.Speaker, speechToSpeech = voice)
        val calling = launch { parts.call.run() }
        delay(500)
        parts.call.type("Any codes?")
        delay(500)
        calling.cancelAndJoin()
        assertEquals(1, voice.setups.size)
        assertEquals("Any codes?", voice.asks().last())
        assertTrue(parts.model.asked.isEmpty())
    }

    @Test
    fun vendorsWithoutSpeechToSpeechKeepTheCascade() = runTest {
        val parts = OttoCallParts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(500)
        parts.call.type("Any codes?")
        delay(3_000)
        calling.cancelAndJoin()
        assertEquals(1, parts.model.asked.size)
    }
}

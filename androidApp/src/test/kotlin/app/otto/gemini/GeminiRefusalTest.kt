package app.otto.gemini

import app.otto.voice.DailyLimitReached
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GeminiRefusalTest {
    @Test
    fun aRelaySocketRefusedWith429IsTheDailyLimitWithNoBodyToRead() {
        assertIs<DailyLimitReached>(GeminiRefusal.ofRelaySocket(429))
    }

    @Test
    fun anyOtherRelaySocketRefusalFailsWithItsCategory() {
        assertEquals("speech to text refused: server_error_unavailable", GeminiRefusal.ofRelaySocket(502).message)
    }
}

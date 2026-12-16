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

    @Test
    fun a429NamingTheDailyLimitIsTheDailyLimit() {
        assertIs<DailyLimitReached>(GeminiRefusal.of("model", 429, """{"turns_today": 3, "daily_turn_limit": 3}"""))
    }

    @Test
    fun a429NamingTheAlertCapIsAnAlertLimitFailureThatDoesNotEndTheCall() {
        val refused = assertIs<GeminiFailed>(GeminiRefusal.of("model", 429, """{"alert_turns_today": 30, "daily_alert_turn_limit": 30}"""))
        assertEquals("model refused: alert_turn_limit", refused.message)
    }
}

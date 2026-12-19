package app.otto.voice

import app.otto.gemini.GeminiRoute
import kotlin.test.Test
import kotlin.test.assertEquals

class VoicePickWiringTest {
    private val backend = GeminiRoute.ViaBackend("http://127.0.0.1:9")

    @Test
    fun onlyAPickedGeminiLiveOnTheBackendRouteSpeaksLive() {
        val speaksLive = mapOf(
            Triple("backend", backend, VoicePick.GeminiLive) to true,
            Triple("backend", backend, VoicePick.Cascade) to false,
            Triple("debug key", GeminiRoute.Direct("not-a-real-key"), VoicePick.GeminiLive) to false,
            Triple("demo", null, VoicePick.GeminiLive) to false,
        )
        assertEquals(speaksLive, speaksLive.keys.associateWith { (_, route, pick) -> VendorWiring(route) { pick }.speaksLive })
    }

    @Test
    fun aNewInstallKeepsTheCascade() {
        assertEquals(VoicePick.Cascade, VoicePick.ofKey(null))
    }
}

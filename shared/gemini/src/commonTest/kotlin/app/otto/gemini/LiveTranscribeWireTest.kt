package app.otto.gemini

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LiveTranscribeWireTest {
    @Test
    fun theSetupNamesTheModelTurnsOffServerTurnTakingAndAsksForTheUsersWords() {
        val setup = Fixtures.parse(LiveTranscribeWire.setup()).getValue("setup").jsonObject
        assertEquals("models/gemini-transcribe-live-1", setup.getValue("model").jsonPrimitive.content)
        val detection = setup.getValue("realtimeInputConfig").jsonObject.getValue("automaticActivityDetection").jsonObject
        assertEquals(true, detection.getValue("disabled").jsonPrimitive.boolean)
        val languages = setup.getValue("inputAudioTranscription").jsonObject.getValue("languageCodes").jsonArray
        assertEquals(listOf("en-US"), languages.map { it.jsonPrimitive.content })
    }

    @Test
    fun audioIsBase64LittleEndianPcmAt16Khz() {
        val audio = Fixtures.parse(LiveTranscribeWire.audio(byteArrayOf(2, 1, -1, 127)))
            .getValue("realtimeInput").jsonObject.getValue("audio").jsonObject
        assertEquals("audio/pcm;rate=16000", audio.getValue("mimeType").jsonPrimitive.content)
        assertEquals("AgH/fw==", audio.getValue("data").jsonPrimitive.content)
    }

    @Test
    fun theKeyRidesOnTheSocketAddressEscaped() {
        assertEquals(
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=a%2Bb",
            GeminiRoute.Direct("a+b").liveUrl,
        )
    }

    @Test
    fun anEphemeralTokenRidesOnTheConstrainedMethodAsAnAccessToken() {
        assertEquals(
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContentConstrained?access_token=auth_tokens%2Fabc",
            LiveTranscribeWire.constrainedUrl("auth_tokens/abc"),
        )
    }

    @Test
    fun serverFramesParseIntoWhatTheTurnNeeds() {
        assertEquals(LiveMessage.SetupComplete, parse("setup-complete"))
        assertEquals(LiveMessage.Words(interim = "What does", final = null, complete = false), parse("interim"))
        assertEquals(LiveMessage.Words(interim = null, final = "What does P0301", complete = false), parse("final-first"))
        assertEquals(LiveMessage.Words(interim = null, final = null, complete = true), parse("turn-complete"))
        assertEquals(LiveMessage.Words(interim = null, final = "Is it safe to drive?", complete = true), parse("final-and-complete"))
        assertEquals(LiveMessage.Words(interim = null, final = null, complete = false), parse("usage-only"))
    }

    @Test
    fun aRefusalCarriesACategoryAndNeverTheServersOwnMessage() {
        val refused = parse("error-permission") as LiveMessage.Refused
        assertEquals("server_error_auth", refused.reason)
        assertFalse("callers" in refused.reason)
        assertEquals(LiveMessage.Refused("blocked"), parse("blocked"))
    }

    @Test
    fun aFrameThatIsNotAJsonObjectIsUnreadableByKind() {
        assertEquals(LiveMessage.Unreadable("not_json"), LiveTranscribeWire.parse("not json"))
        assertEquals(LiveMessage.Unreadable("not_object"), LiveTranscribeWire.parse("[1]"))
    }

    @Test
    fun aClosedSocketSaysWhetherTheServerEverAnswered() {
        assertEquals("no_answer", LiveTranscribeWire.closeReason(-1))
        assertEquals("server_error_auth", LiveTranscribeWire.closeReason(403))
        assertEquals("server_error_quota", LiveTranscribeWire.closeReason(429))
        assertEquals("socket_closed_1000", LiveTranscribeWire.closeReason(1000))
    }

    private fun parse(fixture: String) = LiveTranscribeWire.parse(Fixtures.text("live/$fixture.json"))
}

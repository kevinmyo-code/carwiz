package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.LiveEvent
import app.otto.voice.LiveSetup
import app.otto.voice.OttoTool
import app.otto.voice.Pcm16Joiner
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.ToolReply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LiveVoiceWireTest {
    private val call = LiveSetup("Otto's rules.", "Car facts for this call:\n- Car: 2015 GTI.", OttoTool.entries, Units.UsCustomary)

    private fun setupOf(resumeFrom: String? = null): JsonObject = Fixtures.parse(LiveVoiceWire.setup(call, resumeFrom)).getValue("setup").jsonObject

    private fun JsonObject.at(vararg path: String): JsonObject = path.fold(this) { at, name -> at.getValue(name).jsonObject }

    private fun parse(text: String) = LiveVoiceWire.parse(text, Pcm16Joiner())

    @Test
    fun theSetupNamesGeminiLive1AndACharonVoiceThatAnswersInAudio() {
        val setup = setupOf()
        assertEquals("models/gemini-live-1", setup.getValue("model").jsonPrimitive.content)
        val generation = setup.at("generationConfig")
        assertEquals(listOf("AUDIO"), generation.getValue("responseModalities").jsonArray.map { it.jsonPrimitive.content })
        assertEquals("Charon", generation.at("speechConfig", "voiceConfig", "prebuiltVoiceConfig").getValue("voiceName").jsonPrimitive.content)
        assertFalse("thinkingConfig" in generation)
    }

    @Test
    fun theSetupPutsTheStableRulesBeforeTheCallsFacts() {
        val parts = setupOf().at("systemInstruction").getValue("parts").jsonArray.map { it.jsonObject.getValue("text").jsonPrimitive.content }
        assertEquals(listOf(call.brief, call.facts), parts)
    }

    @Test
    fun theSetupLeavesTurnTakingToOttoAndTranscribesBothSides() {
        val setup = setupOf()
        assertTrue(setup.at("realtimeInputConfig", "automaticActivityDetection").getValue("disabled").jsonPrimitive.boolean)
        assertTrue("inputAudioTranscription" in setup)
        assertTrue("outputAudioTranscription" in setup)
    }

    @Test
    fun theSetupCompressesTheContextAndAsksForResumeHandles() {
        val setup = setupOf()
        val compression = setup.at("contextWindowCompression")
        assertEquals("16000", compression.getValue("triggerTokens").jsonPrimitive.content)
        assertEquals("8000", compression.at("slidingWindow").getValue("targetTokens").jsonPrimitive.content)
        assertEquals(JsonObject(emptyMap()), setup.at("sessionResumption"))
        assertEquals("handle-7", setupOf(resumeFrom = "handle-7").at("sessionResumption").getValue("handle").jsonPrimitive.content)
    }

    @Test
    fun everyToolIsDeclaredOnceAndBlocksTheReplyUntilItsAnswer() {
        val declared = setupOf().getValue("tools").jsonArray.single().jsonObject.getValue("functionDeclarations").jsonArray.map { it.jsonObject }
        assertEquals(OttoTool.entries.map { it.toolName }, declared.map { it.getValue("name").jsonPrimitive.content })
        assertTrue(declared.all { it.getValue("behavior").jsonPrimitive.content == "BLOCKING" })
    }

    @Test
    fun aNoteAddsToTheContextWithoutAskingForAReply() {
        val content = Fixtures.parse(LiveVoiceWire.note("Coolant 90 C.")).at("clientContent")
        assertFalse(content.getValue("turnComplete").jsonPrimitive.boolean)
        val turn = content.getValue("turns").jsonArray.single().jsonObject
        assertEquals("user", turn.getValue("role").jsonPrimitive.content)
    }

    @Test
    fun anAskWithAPhotoSendsThePhotoThenTheWordsAndAsksForAReply() {
        val content = Fixtures.parse(LiveVoiceWire.ask("(the user showed this photo)", Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg))).at("clientContent")
        assertTrue(content.getValue("turnComplete").jsonPrimitive.boolean)
        val parts = content.getValue("turns").jsonArray.single().jsonObject.getValue("parts").jsonArray.map { it.jsonObject }
        assertEquals("AQID", parts[0].at("inlineData").getValue("data").jsonPrimitive.content)
        assertEquals("(the user showed this photo)", parts[1].getValue("text").jsonPrimitive.content)
    }

    @Test
    fun aToolAnswerCarriesTheCallIdTheResultAndTheWordsToSay() {
        val asked = LiveEvent.ToolCall("fc-1", "clear_codes", emptyMap())
        val response = Fixtures.parse(LiveVoiceWire.answer(asked, ToolReply("asked", say = "Should I clear them?")))
            .at("toolResponse").getValue("functionResponses").jsonArray.single().jsonObject
        assertEquals("fc-1", response.getValue("id").jsonPrimitive.content)
        assertEquals("clear_codes", response.getValue("name").jsonPrimitive.content)
        assertEquals(mapOf("result" to "asked", "say" to "Should I clear them?"), response.at("response").mapValues { it.value.jsonPrimitive.content })
    }

    @Test
    fun serverContentBecomesTheUsersWordsOttosAudioAndWordsThenTurnDone() {
        val heard = parse(
            """{"serverContent":{"inputTranscription":{"text":"Any codes?"},"modelTurn":{"parts":[{"inlineData":{"mimeType":"audio/pcm;rate=24000","data":"AQACAA=="}}]},"outputTranscription":{"text":"One code."},"turnComplete":true}}""",
        ).single() as LiveVoiceMessage.Heard
        val events = heard.events
        assertEquals(LiveEvent.UserWords("Any codes?"), events[0])
        assertEquals(listOf<Short>(1, 2), (events[1] as LiveEvent.Audio).audio.pcm.toList())
        assertEquals(listOf(LiveEvent.OttoWords("One code."), LiveEvent.TurnDone), events.drop(2))
    }

    @Test
    fun anInterruptionIsHeard() {
        assertEquals(listOf(LiveVoiceMessage.Heard(listOf(LiveEvent.Interrupted))), parse("""{"serverContent":{"interrupted":true}}"""))
    }

    @Test
    fun aToolCallKeepsItsIdNameAndArguments() {
        val heard = parse("""{"toolCall":{"functionCalls":[{"id":"fc-2","name":"save_car_details","args":{"odometer":84000,"make":"VW"}}]}}""")
        assertEquals(listOf(LiveVoiceMessage.Heard(listOf(LiveEvent.ToolCall("fc-2", "save_car_details", mapOf("odometer" to "84000", "make" to "VW"))))), heard)
    }

    @Test
    fun usageCountsThePromptTheCachedPartAndTheReply() {
        val heard = parse("""{"usageMetadata":{"promptTokenCount":5200,"cachedContentTokenCount":4900,"responseTokenCount":120,"totalTokenCount":5320}}""")
        assertEquals(listOf(LiveVoiceMessage.Heard(listOf(LiveEvent.Usage(5_200, 4_900, 120)))), heard)
    }

    @Test
    fun setupGoAwayAndResumeHandlesAreControlMessages() {
        assertEquals(listOf(LiveVoiceMessage.SetupComplete), parse("""{"setupComplete":{}}"""))
        assertEquals(listOf(LiveVoiceMessage.GoAway), parse("""{"goAway":{"timeLeft":"50s"}}"""))
        assertEquals(listOf(LiveVoiceMessage.Resumable("h-1")), parse("""{"sessionResumptionUpdate":{"newHandle":"h-1","resumable":true}}"""))
        assertEquals(emptyList(), parse("""{"sessionResumptionUpdate":{"resumable":false}}"""))
    }

    @Test
    fun anErrorIsARefusal() {
        assertEquals(listOf(LiveVoiceMessage.Refused("server_error_quota")), parse("""{"error":{"code":429}}"""))
    }
}

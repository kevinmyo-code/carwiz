package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.OttoTool
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.PromptStart
import app.otto.voice.ReplyLength
import app.otto.voice.ToolSchema
import app.otto.voice.ToolUse
import app.otto.voicetest.BRIEF
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ConverseRequestTest {
    private val cachePoint = JsonObject(mapOf("cachePoint" to JsonObject(mapOf("type" to JsonPrimitive("default")))))

    private fun messages(body: JsonObject): List<JsonObject> = body.getValue("messages").jsonArray.map { it.jsonObject }

    private fun JsonObject.content(): List<JsonObject> = getValue("content").jsonArray.map { it.jsonObject }

    private fun JsonObject.str(name: String): String = getValue(name).jsonPrimitive.content

    private val toolRound = listOf(
        ModelMessage.UserSaid("How hot is it?"),
        ModelMessage.OttoSaid("Let me look."),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
        ModelMessage.ToolAnswered("summarize_live_data", "Coolant 90 C."),
        ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame."),
    )

    private fun tools(body: JsonObject): List<JsonObject> = body.getValue("toolConfig").jsonObject.getValue("tools").jsonArray.map { it.jsonObject }

    @Test
    fun aToolTheTurnMustCallIsTheOnlyChoice() {
        val request = asked(listOf(ModelMessage.UserSaid("The map froze.")))
        assertEquals(null, ConverseRequest.body(request).getValue("toolConfig").jsonObject["toolChoice"])
        val forced = ConverseRequest.body(request.copy(mustCall = OttoTool.SendFeedback))
        assertEquals("""{"tool":{"name":"send_feedback"}}""", forced.getValue("toolConfig").jsonObject["toolChoice"].toString())
    }

    @Test
    fun theBriefIsTheSystemBlockFollowedByACachePointAndTheReplyIsCapped() {
        val body = ConverseRequest.body(asked(listOf(ModelMessage.UserSaid("Any codes?"))))

        assertEquals(listOf(JsonObject(mapOf("text" to JsonPrimitive(BRIEF))), cachePoint), body.getValue("system").jsonArray.toList())
        assertEquals("800", body.getValue("inferenceConfig").jsonObject.str("maxTokens"))
        assertFalse("model" in body)
    }

    @Test
    fun everyToolIsDeclaredWithTheSharedSchemaAndACachePointClosesTheList() {
        val body = ConverseRequest.body(asked(listOf(ModelMessage.UserSaid("Hi"))))

        val declared = tools(body)
        assertEquals(cachePoint, declared.last())
        val specs = declared.dropLast(1).map { it.getValue("toolSpec").jsonObject }
        assertEquals(OttoTool.entries.map { it.toolName }, specs.map { it.str("name") })
        val details = specs.single { it.str("name") == OttoTool.SaveCarDetails.toolName }
        assertEquals(OttoTool.SaveCarDetails.description, details.str("description"))
        assertEquals<JsonElement?>(ToolSchema.parameters(OttoTool.SaveCarDetails, Units.UsCustomary), details.getValue("inputSchema").jsonObject.getValue("json"))
        val noArguments = specs.single { it.str("name") == OttoTool.ReadFreezeFrame.toolName }
        assertEquals("object", noArguments.getValue("inputSchema").jsonObject.getValue("json").jsonObject.str("type"))
    }

    @Test
    fun thePrimerSharesItsCachedStartWithEveryQuestionAndAsksForOneToken() {
        val question = asked(listOf(ModelMessage.UserSaid("Any codes?")))
        val primer = ConverseRequest.primer(PromptStart(question.brief, question.tools, question.units))
        val body = ConverseRequest.body(question)

        assertEquals(body.getValue("system"), primer.getValue("system"))
        assertEquals(body.getValue("toolConfig"), primer.getValue("toolConfig"))
        assertEquals("1", primer.getValue("inferenceConfig").jsonObject.str("maxTokens"))
        assertEquals(listOf("user"), messages(primer).map { it.str("role") })
    }

    @Test
    fun aRequestThatWithholdsToolsSharesItsCachedStartWithOneThatAllowsThem() {
        val allowed = ConverseRequest.body(asked(toolRound))
        val withheld = ConverseRequest.body(asked(toolRound, toolUse = ToolUse.Withheld))

        assertEquals(allowed.getValue("system"), withheld.getValue("system"))
        assertEquals(allowed.getValue("toolConfig"), withheld.getValue("toolConfig"))
        assertEquals(messages(allowed).dropLast(1), messages(withheld).dropLast(1))
    }

    @Test
    fun aRequestThatDeclaresNoToolsSendsNoToolConfigEvenWhenTheHistoryHoldsAToolCall() {
        val body = ConverseRequest.body(asked(toolRound, toolUse = ToolUse.Undeclared))

        assertFalse("toolConfig" in body)
    }

    @Test
    fun aRequestThatDeclaresNoToolsTellsPastToolRoundsAsText() {
        val sent = messages(ConverseRequest.body(asked(toolRound, toolUse = ToolUse.Undeclared)))

        assertEquals(listOf("text"), sent.flatMap { it.content() }.flatMap { it.keys }.distinct())
    }

    @Test
    fun aRequestWithNoToolsSendsNoToolConfig() {
        val body = ConverseRequest.body(asked(listOf(ModelMessage.UserSaid("Hi")), tools = emptyList()))

        assertFalse("toolConfig" in body)
    }

    @Test
    fun aCachePointClosesTheHistoryBeforeTheLatestUserMessage() {
        val conversation = listOf(ModelMessage.UserSaid("Any codes?"), ModelMessage.OttoSaid("One, P0420."), ModelMessage.UserSaid("Say again?"))
        val sent = messages(ConverseRequest.body(asked(conversation)))

        assertEquals(listOf(JsonObject(mapOf("text" to JsonPrimitive("One, P0420."))), cachePoint), sent[1].content())
        assertEquals(listOf(listOf("text"), listOf("text")), listOf(sent[0], sent[2]).map { m -> m.content().map { it.keys.single() } })
    }

    @Test
    fun aToolRoundGoesBackAsAssistantToolUsesAndOneUserMessageOfResultsMatchedByOrder() {
        val sent = messages(ConverseRequest.body(asked(toolRound)))

        assertEquals(listOf("user", "assistant", "user"), sent.map { it.str("role") })
        val otto = sent[1].content()
        assertEquals("Let me look.", otto[0].str("text"))
        val uses = otto.drop(1).map { it.getValue("toolUse").jsonObject }
        assertEquals(listOf("call_0", "call_1"), uses.map { it.str("toolUseId") })
        assertEquals("summarize_live_data", uses[0].str("name"))
        assertEquals(JsonObject(mapOf("seconds" to JsonPrimitive("30"))), uses[0].getValue("input"))
        assertEquals(JsonObject(emptyMap()), uses[1].getValue("input"))
        assertEquals(listOf("toolResult", "toolResult", "text"), sent[2].content().map { it.keys.single() })
        assertEquals(ReplyLength.Told.note, sent[2].content().last().str("text"))
        val results = sent[2].content().dropLast(1).map { it.getValue("toolResult").jsonObject }
        assertEquals(listOf("call_0", "call_1"), results.map { it.str("toolUseId") })
        assertEquals(JsonObject(mapOf("result" to JsonPrimitive("Coolant 90 C."))), results[0].getValue("content").jsonArray.single().jsonObject.getValue("json"))
        val note = ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame.").note
        assertEquals(
            JsonObject(mapOf("result" to JsonPrimitive("No freeze frame."), "note" to JsonPrimitive(note))),
            results[1].getValue("content").jsonArray.single().jsonObject.getValue("json"),
        )
    }

    @Test
    fun aPhotoGoesAsAnImageBlockBetweenTheTexts() {
        val photo = Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg)
        val sent = messages(ConverseRequest.body(asked(listOf(ModelMessage.UserShowed(photo)))))

        val blocks = sent[0].content()
        assertEquals(listOf("text", "image", "text"), blocks.map { it.keys.single() })
        val image = blocks[1].getValue("image").jsonObject
        assertEquals("jpeg", image.str("format"))
        assertEquals("AQID", image.getValue("source").jsonObject.str("bytes"))
    }
}

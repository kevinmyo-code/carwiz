package app.otto.bedrock

import app.otto.model.Units
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.OttoTool
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.ToolSchema
import app.otto.voice.UserCue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ChatRequestTest {
    private fun messages(body: JsonObject): List<JsonObject> = body.getValue("messages").jsonArray.map { it.jsonObject }

    private fun JsonObject.str(name: String): String = getValue(name).jsonPrimitive.content

    @Test
    fun theRequestStreamsGemmaWithTheBriefAsTheSystemMessageAndTheReplyCap() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Any codes?"))))

        assertEquals("google.gemma-4-31b", body.str("model"))
        assertEquals("true", body.str("stream"))
        assertEquals("800", body.str("max_tokens"))
        assertEquals("true", body.getValue("stream_options").jsonObject.str("include_usage"))
        assertEquals(mapOf("role" to "system", "content" to BRIEF), messages(body).first().mapValues { it.value.jsonPrimitive.content })
    }

    @Test
    fun theFactsTheQuestionAndTheLiveValuesShareOneUserMessage() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Any codes?"))))

        val user = messages(body)[1]
        assertEquals("user", user.str("role"))
        assertEquals("$FACTS\n\nAny codes?\n\n$LIVE", user.str("content"))
        assertEquals(2, messages(body).size)
    }

    @Test
    fun theLiveValuesAndTheCueRideOnTheLatestUserMessageOnly() {
        val conversation = listOf(ModelMessage.UserSaid("Any codes?"), ModelMessage.OttoSaid("One, P0420."), ModelMessage.UserSaid("Say again?"))
        val body = ChatRequest.body(asked(conversation, cue = UserCue.Repeat))

        val roles = messages(body).map { it.str("role") }
        assertEquals(listOf("system", "user", "assistant", "user"), roles)
        assertEquals("$FACTS\n\nAny codes?", messages(body)[1].str("content"))
        assertEquals("Say again?\n\n$LIVE\n\n${UserCue.Repeat.line}", messages(body)[3].str("content"))
    }

    @Test
    fun everyToolIsDeclaredWithTheSharedSchemaAndToolsAreAllowedByDefault() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Hi"))))

        val tools = body.getValue("tools").jsonArray.map { it.jsonObject.getValue("function").jsonObject }
        assertEquals(OttoTool.entries.map { it.toolName }, tools.map { it.str("name") })
        val details = tools.single { it.str("name") == OttoTool.SaveCarDetails.toolName }
        assertEquals<JsonElement?>(ToolSchema.parameters(OttoTool.SaveCarDetails, Units.UsCustomary), details.getValue("parameters"))
        val noArguments = tools.single { it.str("name") == OttoTool.ReadFreezeFrame.toolName }
        assertEquals("object", noArguments.getValue("parameters").jsonObject.str("type"))
        assertEquals("auto", body.str("tool_choice"))
    }

    @Test
    fun aRequestThatAllowsNoToolsStillDeclaresThemButChoosesNone() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Hi")), toolsAllowed = false))

        assertEquals("none", body.str("tool_choice"))
        assertEquals(OttoTool.entries.size, body.getValue("tools").jsonArray.size)
    }

    @Test
    fun onlyTheToolsTheRequestCarriesAreDeclared() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Hi")), tools = listOf(OttoTool.ReadFreezeFrame)))

        assertEquals(listOf(OttoTool.ReadFreezeFrame.toolName), body.getValue("tools").jsonArray.map { it.jsonObject.getValue("function").jsonObject.str("name") })
    }

    @Test
    fun aRequestWithNoToolsDeclaresNoneAndSetsNoChoice() {
        val body = ChatRequest.body(asked(listOf(ModelMessage.UserSaid("Hi")), tools = emptyList()))

        assertFalse("tools" in body)
        assertFalse("tool_choice" in body)
    }

    @Test
    fun aToolRoundGoesBackAsAssistantToolCallsAndToolResultsMatchedByOrder() {
        val conversation = listOf(
            ModelMessage.UserSaid("How hot is it?"),
            ModelMessage.OttoSaid("Let me look."),
            ModelMessage.ToolCalled(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))),
            ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
            ModelMessage.ToolAnswered("summarize_live_data", "Coolant 90 C."),
            ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame."),
        )
        val sent = messages(ChatRequest.body(asked(conversation)))

        val otto = sent[2]
        assertEquals("Let me look.", otto.str("content"))
        val calls = otto.getValue("tool_calls").jsonArray.map { it.jsonObject }
        assertEquals(listOf("call_0", "call_1"), calls.map { it.str("id") })
        val first = calls[0].getValue("function").jsonObject
        assertEquals("summarize_live_data", first.str("name"))
        assertEquals("""{"seconds":"30"}""", first.str("arguments"))
        assertEquals(listOf("tool", "tool"), sent.drop(3).map { it.str("role") })
        assertEquals(listOf("call_0", "call_1"), sent.drop(3).map { it.str("tool_call_id") })
        assertEquals("""{"result":"Coolant 90 C."}""", sent[3].str("content"))
        val note = ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame.").note
        assertEquals(JsonObject(mapOf("result" to JsonPrimitive("No freeze frame."), "note" to JsonPrimitive(note))).toString(), sent[4].str("content"))
    }

    @Test
    fun aPhotoGoesAsAnImagePartBesideTheText() {
        val photo = Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg)
        val sent = messages(ChatRequest.body(asked(listOf(ModelMessage.UserShowed(photo)))))

        val parts = sent[1].getValue("content") as JsonArray
        assertEquals(listOf("text", "image_url", "text"), parts.map { it.jsonObject.str("type") })
        assertEquals("data:image/jpeg;base64,AQID", parts[1].jsonObject.getValue("image_url").jsonObject.str("url"))
    }
}

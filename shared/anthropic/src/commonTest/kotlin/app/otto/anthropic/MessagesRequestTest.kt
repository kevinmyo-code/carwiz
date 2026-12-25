package app.otto.anthropic

import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.PromptStart
import app.otto.voice.ReplyLength
import app.otto.voice.ToolSchema
import app.otto.voice.ToolUse
import app.otto.voice.VoiceLog
import app.otto.voicetest.BRIEF
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MessagesRequestTest {
    private val link = FakeModelLink(ReplyEvents.oneRead(ReplyEvents.words("Hi"), ReplyEvents.ending("end_turn"), ReplyEvents.STOP))
    private val model = AnthropicLanguageModel(link, { "sk-ant-oat-abc" }, TestTimeSource(), VoiceLog {})

    private val hi = listOf(ModelMessage.UserSaid("Hi"))
    private val told = ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame.", told = "No freeze frame.")
    private val toolRound = listOf(
        ModelMessage.UserSaid("How hot is it?"),
        ModelMessage.OttoSaid("Let me look."),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))),
        ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", emptyMap())),
        ModelMessage.ToolAnswered("summarize_live_data", "Coolant 90 C."),
        told,
    )

    private suspend fun sentFor(request: ModelRequest): JsonObject {
        model.stream(request).toList()
        return sent()
    }

    private fun sent(): JsonObject = json(link.asked.last().body)

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private fun JsonObject.list(name: String): List<JsonObject> = getValue(name).jsonArray.map { it.jsonObject }

    private fun JsonObject.str(name: String): String = getValue(name).jsonPrimitive.content

    private val ephemeral = json("""{"type":"ephemeral"}""")

    @Test
    fun aToolTheTurnMustCallIsTheOnlyChoice() {
        val request = asked(listOf(ModelMessage.UserSaid("The map froze.")))
        assertEquals(null, MessagesRequest.body(request)["tool_choice"])
        val forced = MessagesRequest.body(request.copy(mustCall = OttoTool.SendFeedback))
        assertEquals("""{"type":"tool","name":"send_feedback"}""", forced["tool_choice"].toString())
    }

    @Test
    fun aTurnPostsToTheMessagesRouteWithTheTokenAsBearerAndTheApiVersion() = runTest {
        model.stream(asked(hi)).toList()

        val sent = link.asked.single()
        assertEquals("https://api.anthropic.com/v1/messages", sent.url)
        assertEquals(mapOf("Authorization" to "Bearer sk-ant-oat-abc", "anthropic-version" to "2026-10-21", "Content-Type" to "application/json", "Accept-Encoding" to "identity"), sent.headers)
    }

    @Test
    fun theBodyAsksHaikuToStreamAShortReplyWithoutThinking() = runTest {
        val body = sentFor(asked(hi))

        assertEquals(setOf("model", "max_tokens", "system", "tools", "messages", "stream", "thinking", "output_config"), body.keys)
        assertEquals(listOf("claude-haiku-5-5", "800", "true"), listOf("model", "max_tokens", "stream").map { body.str(it) })
        assertEquals<JsonElement?>(json("""{"type":"disabled"}"""), body["thinking"])
        assertEquals<JsonElement?>(json("""{"effort":"low"}"""), body["output_config"])
    }

    @Test
    fun theLinesForHaikuFollowTheBriefAndTheCacheHoldsBoth() = runTest {
        val (brief, lines) = sentFor(asked(hi)).list("system")

        assertEquals(json("""{"type":"text","text":"$BRIEF"}"""), brief)
        assertEquals(setOf("type", "text", "cache_control"), lines.keys)
        assertTrue(lines.str("text").startsWith("Every word you write is read out to the person on the phone, so write only the tone tag"))
        assertTrue(lines.str("text").endsWith("Say that a log or a note holds something only when the car facts show it."))
        assertEquals<JsonElement?>(ephemeral, lines["cache_control"])
    }

    @Test
    fun everyToolIsDeclaredWithTheSharedSchemaAndOnlyTheLastOneHoldsTheCachePoint() = runTest {
        val request = asked(hi)
        val tools = sentFor(request).list("tools")

        assertEquals(OttoTool.entries.map { it.toolName to it.description }, tools.map { it.str("name") to it.str("description") })
        assertEquals<List<JsonElement?>>(OttoTool.entries.map { ToolSchema.parameters(it, request.units) }, tools.map { it["input_schema"] })
        assertEquals(List(tools.size - 1) { null } + ephemeral, tools.map { it["cache_control"] })
    }

    @Test
    fun thePrimerSharesItsCachedStartWithEveryQuestionAndAsksForOneToken() = runTest {
        val question = asked(hi)
        val body = sentFor(question)

        model.prime(PromptStart(question.brief, question.tools, question.units))

        val primer = sent()
        assertEquals(body - "messages" - "max_tokens", primer - "messages" - "max_tokens")
        assertEquals("1", primer.str("max_tokens"))
        assertEquals(listOf(json("""{"role":"user","content":[{"type":"text","text":"Hi"}]}""")), primer.list("messages"))
    }

    @Test
    fun aRequestThatDeclaresNoToolsHasNoToolsKeyAndTellsPastToolRoundsAsText() = runTest {
        for (request in listOf(asked(toolRound, toolUse = ToolUse.Undeclared), asked(toolRound, tools = emptyList()))) {
            val body = sentFor(request)

            assertFalse("tools" in body)
            assertEquals(listOf("text"), body.list("messages").flatMap { it.list("content") }.map { it.str("type") }.distinct())
        }
    }

    @Test
    fun theBlockBeforeTheLatestUserMessageHoldsTheCachePoint() = runTest {
        val messages = sentFor(asked(listOf(ModelMessage.UserSaid("Any codes?"), ModelMessage.OttoSaid("One, P0420."), ModelMessage.UserSaid("Say again?")))).list("messages")

        assertEquals(listOf("user", "assistant", "user"), messages.map { it.str("role") })
        assertEquals(listOf(json("""{"type":"text","text":"One, P0420.","cache_control":{"type":"ephemeral"}}""")), messages[1].list("content"))
        assertTrue((messages[0].list("content") + messages[2].list("content")).none { "cache_control" in it })
    }

    @Test
    fun aToolRoundGoesBackAsToolUsesAndOneUserMessageOfResultsMatchedByOrder() = runTest {
        val messages = sentFor(asked(toolRound)).list("messages")

        assertEquals(listOf("user", "assistant", "user"), messages.map { it.str("role") })
        assertEquals(
            listOf(
                json("""{"type":"text","text":"Let me look."}"""),
                json("""{"type":"tool_use","id":"call_0","name":"summarize_live_data","input":{"seconds":"30"}}"""),
                json("""{"type":"tool_use","id":"call_1","name":"read_freeze_frame","input":{}}"""),
            ),
            messages[1].list("content"),
        )
        val (first, second, length) = messages[2].list("content")
        assertEquals(listOf("tool_result" to "call_0", "tool_result" to "call_1"), listOf(first, second).map { it.str("type") to it.str("tool_use_id") })
        assertEquals(json("""{"result":"Coolant 90 C."}"""), json(first.str("content")))
        assertEquals(mapOf("result" to "No freeze frame.", "note" to told.note), json(second.str("content")).mapValues { it.value.jsonPrimitive.content })
        assertEquals(ReplyLength.Told.note, length.str("text"))
    }

    @Test
    fun aPhotoGoesAsABase64ImageBetweenTheTexts() = runTest {
        val blocks = sentFor(asked(listOf(ModelMessage.UserShowed(Photo(byteArrayOf(1, 2, 3), PhotoType.Jpeg))))).list("messages").single().list("content")

        assertEquals(listOf("text", "image", "text"), blocks.map { it.str("type") })
        assertEquals(json("""{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":"AQID"}}"""), blocks[1])
    }
}

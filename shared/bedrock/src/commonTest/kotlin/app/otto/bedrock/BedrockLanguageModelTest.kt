package app.otto.bedrock

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelMessage
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class BedrockLanguageModelTest {
    private val key = BedrockKey("bedrock-api-key-abc", "us-east-2")
    private val logged = mutableListOf<String>()
    private val reply = """
        data: {"choices":[{"delta":{"content":"Hi."},"finish_reason":"stop"}]}
        data: {"choices":[],"usage":{"prompt_tokens":10,"completion_tokens":2}}
        data: [DONE]
    """.trimIndent()

    private fun model(chat: ChatStream) = BedrockLanguageModel(chat, { key }, TestTimeSource(), VoiceLog { logged += it })

    @Test
    fun aTurnPostsToTheMantleChatRouteOfTheKeysRegionWithTheKeyAsBearer() = runTest {
        val chat = FakeChatStream(reply)

        val events = model(chat).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertEquals(listOf(ModelEvent.Text("Hi."), ModelEvent.Finished(ModelFinish.Stop)), events)
        val sent = chat.asked.single()
        assertEquals("https://bedrock-mantle.us-east-2.api.aws/openai/v1/chat/completions", sent.url)
        assertEquals("Bearer bedrock-api-key-abc", sent.headers["Authorization"])
        assertEquals("text/event-stream", sent.headers["Accept"])
    }

    @Test
    fun warmingUpPreconnectsToTheRegionsHost() = runTest {
        val chat = FakeChatStream(reply)

        model(chat).warmUp()

        assertEquals(listOf("https://bedrock-mantle.us-east-2.api.aws/"), chat.preconnected)
    }

    @Test
    fun eachCallLogsItsStatusAndTokens() = runTest {
        model(FakeChatStream(reply)).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertEquals("bedrock_call model=google.gemma-4-31b status=ok first_chunk_ms=0 total_ms=0 prompt_tokens=10 cached_tokens=0 output_tokens=2", logged.single())
    }

    @Test
    fun aRefusedCallFailsWithItsStatusAndLogsIt() = runTest {
        val chat = FakeChatStream(reply).apply { refusal = ChatRefused(403, """{"message":"not authorized"}""") }

        val refused = assertFailsWith<ChatRefused> { model(chat).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList() }

        assertEquals("bedrock answered 403: {\"message\":\"not authorized\"}", refused.message)
        assertTrue(logged.single().contains("status=403 first_chunk_ms=none"))
    }
}

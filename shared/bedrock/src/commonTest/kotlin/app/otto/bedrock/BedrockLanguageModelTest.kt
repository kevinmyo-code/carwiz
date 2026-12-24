package app.otto.bedrock

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.BodyPacking
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelMessage
import app.otto.voice.PromptStart
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class BedrockLanguageModelTest {
    private val key = BedrockKey("bedrock-api-key-abc", "us-east-2")
    private val logged = mutableListOf<String>()
    private val clock = TestTimeSource()
    private val said = listOf(
        EventFrames.event("messageStart", """{"role":"assistant"}"""),
        EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"One code, "}}"""),
        EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"P0420."}}"""),
        EventFrames.event("contentBlockStop", """{"contentBlockIndex":0}"""),
        EventFrames.event("messageStop", """{"stopReason":"end_turn"}"""),
        EventFrames.event("metadata", """{"usage":{"inputTokens":40,"outputTokens":9,"totalTokens":5949,"cacheReadInputTokens":5800,"cacheWriteInputTokens":100},"metrics":{"latencyMs":300}}"""),
    )

    private fun model(link: ModelLink) = BedrockLanguageModel(link, { key }, clock, VoiceLog { logged += it })

    private suspend fun events(vararg frames: ByteArray): List<ModelEvent> =
        model(FakeModelLink(listOf(frames.fold(ByteArray(0)) { all, frame -> all + frame }))).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

    @Test
    fun aTurnPostsToTheConverseStreamRouteOfTheKeysRegionWithTheKeyAsBearer() = runTest {
        val link = FakeModelLink(said)

        val events = model(link).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertEquals(listOf(ModelEvent.Text("One code, "), ModelEvent.Text("P0420."), ModelEvent.Finished(ModelFinish.Stop)), events)
        val sent = link.asked.single()
        assertEquals("https://bedrock-runtime.us-east-2.amazonaws.com/model/us.anthropic.claude-haiku-4-5-20251001-v1:0/converse-stream", sent.url)
        assertEquals(mapOf("Authorization" to "Bearer bedrock-api-key-abc", "Content-Type" to "application/json"), sent.headers)
    }

    @Test
    fun turnsAndPrimesAreSentPlainBecauseBedrockDoesNotReadGzip() = runTest {
        val link = FakeModelLink(said)
        val question = asked(listOf(ModelMessage.UserSaid("Hi")))

        model(link).prime(PromptStart.of(question))
        model(link).stream(question).toList()

        assertEquals(listOf(BodyPacking.Plain, BodyPacking.Plain), link.asked.map { it.packing })
    }

    @Test
    fun warmingUpPreconnectsToTheRegionsRuntimeHost() = runTest {
        val link = FakeModelLink(said)

        model(link).warmUp()

        assertEquals(listOf("https://bedrock-runtime.us-east-2.amazonaws.com/"), link.preconnected)
    }

    @Test
    fun warmingUpAsksForTheRegionAndNeverForAKey() = runTest {
        val link = FakeModelLink(said)
        val keys = object : BedrockKeys {
            override suspend fun current(): BedrockKey = error("a warm-up must not mint a key")

            override suspend fun region(): String = "us-west-2"
        }

        BedrockLanguageModel(link, keys, TestTimeSource(), VoiceLog {}).warmUp()

        assertEquals(listOf("https://bedrock-runtime.us-west-2.amazonaws.com/"), link.preconnected)
    }

    @Test
    fun primingSendsTheStartOfThePromptAndLogsItOnItsOwnLineSoItNeverCountsAsAReply() = runTest {
        val link = FakeModelLink(
            listOf(
                EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"H"}}"""),
                EventFrames.event("messageStop", """{"stopReason":"max_tokens"}"""),
                EventFrames.event("metadata", """{"usage":{"inputTokens":8,"outputTokens":1,"totalTokens":6878,"cacheReadInputTokens":0,"cacheWriteInputTokens":6869},"metrics":{"latencyMs":700}}"""),
            ),
        )
        val start = asked(emptyList()).let { PromptStart(it.brief, it.tools, it.units) }

        model(link).prime(start)

        assertEquals(ConverseRequest.primer(start).toString(), link.asked.single().body)
        assertEquals(
            "bedrock_prime model=us.anthropic.claude-haiku-4-5-20251001-v1:0 status=ok first_chunk_ms=0 first_text_ms=0 total_ms=0 server_ms=700 prompt_tokens=6877 cached_tokens=0 cache_write_tokens=6869 output_tokens=1",
            logged.single(),
        )
    }

    @Test
    fun eachCallLogsItsStatusItsTimesAndItsTokensWithTheCacheReadsAndWrites() = runTest {
        model(FakeModelLink(said) { clock += 100.milliseconds }).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertEquals(
            "bedrock_call model=us.anthropic.claude-haiku-4-5-20251001-v1:0 status=ok first_chunk_ms=100 first_text_ms=200 total_ms=600 server_ms=300 prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=9",
            logged.single(),
        )
    }

    @Test
    fun aToolCallsInputArrivesInPiecesAndBecomesTextArguments() = runTest {
        val events = events(
            EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"Let me look."}}"""),
            EventFrames.event("contentBlockStart", """{"contentBlockIndex":1,"start":{"toolUse":{"toolUseId":"tooluse_a","name":"summarize_live_data"}}}"""),
            EventFrames.event("contentBlockDelta", """{"contentBlockIndex":1,"delta":{"toolUse":{"input":"{\"sec"}}}"""),
            EventFrames.event("contentBlockDelta", """{"contentBlockIndex":1,"delta":{"toolUse":{"input":"onds\": 30, \"fresh\": true, \"skip\": null}"}}}"""),
            EventFrames.event("contentBlockStop", """{"contentBlockIndex":1}"""),
            EventFrames.event("contentBlockStart", """{"contentBlockIndex":2,"start":{"toolUse":{"toolUseId":"tooluse_b","name":"read_freeze_frame"}}}"""),
            EventFrames.event("contentBlockStop", """{"contentBlockIndex":2}"""),
            EventFrames.event("messageStop", """{"stopReason":"tool_use"}"""),
        )

        assertEquals(
            listOf(
                ModelEvent.Text("Let me look."),
                ModelEvent.ToolCallStarted,
                ModelEvent.ToolCallStarted,
                ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30", "fresh" to "true")),
                ModelEvent.ToolCall("read_freeze_frame", emptyMap()),
                ModelEvent.Finished(ModelFinish.Stop),
            ),
            events,
        )
    }

    @Test
    fun aToolCallIsToldAsSoonAsTheModelStartsItAndATextBlockIsNot() = runTest {
        val callStillBeingWritten = FakeModelLink(
            listOf(
                EventFrames.event("contentBlockStart", """{"contentBlockIndex":0,"start":{}}"""),
                EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"Let me look."}}"""),
                EventFrames.event("contentBlockStart", """{"contentBlockIndex":1,"start":{"toolUse":{"toolUseId":"tooluse_a","name":"summarize_live_data"}}}"""),
            ),
        )

        val events = model(callStillBeingWritten).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).take(2).toList()

        assertEquals(listOf(ModelEvent.Text("Let me look."), ModelEvent.ToolCallStarted), events)
    }

    @Test
    fun aToolCallWithUnreadableInputIsDroppedAsMalformed() = runTest {
        val events = events(
            EventFrames.event("contentBlockStart", """{"contentBlockIndex":0,"start":{"toolUse":{"toolUseId":"t","name":"log_service"}}}"""),
            EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"toolUse":{"input":"{\"what\": "}}}"""),
            EventFrames.event("messageStop", """{"stopReason":"tool_use"}"""),
        )

        assertEquals(listOf(ModelEvent.ToolCallStarted, ModelEvent.Finished(ModelFinish.MalformedToolCall)), events)
    }

    @Test
    fun stopReasonsMapToOttosFinishes() = runTest {
        val finishes = listOf("max_tokens", "guardrail_intervened", "content_filtered", "something_new").map {
            events(EventFrames.event("messageStop", """{"stopReason":"$it"}""")).single()
        }

        assertEquals(listOf(ModelFinish.MaxTokens, ModelFinish.Blocked, ModelFinish.Blocked, ModelFinish.Other).map(ModelEvent::Finished), finishes)
    }

    @Test
    fun anExceptionEventFailsLoudlyAndIsLogged() = runTest {
        val failed = assertFailsWith<BedrockFailed> {
            events(EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"Hi"}}"""), EventFrames.exception("throttlingException", "Too many tokens"))
        }

        assertEquals("""model refused: throttlingException: {"message":"Too many tokens"}""", failed.message)
        assertTrue(logged.single().contains("status=failed first_chunk_ms=0"))
    }

    @Test
    fun wordsThatArriveInTheSameReadAsAnExceptionAreStillSaid() = runTest {
        val heard = mutableListOf<ModelEvent>()
        val oneRead = EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"Hi"}}""") + EventFrames.exception("throttlingException", "Too many tokens")

        assertFailsWith<BedrockFailed> { model(FakeModelLink(listOf(oneRead))).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).collect { heard += it } }

        assertEquals(listOf<ModelEvent>(ModelEvent.Text("Hi")), heard)
    }

    @Test
    fun theFirstChunkIsTimedWhenItsWholeFrameHasArrived() = runTest {
        val bytes = said.reduce(ByteArray::plus)
        val reads = listOf(bytes.copyOfRange(0, 20), bytes.copyOfRange(20, bytes.size))

        model(FakeModelLink(reads) { clock += 100.milliseconds }).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertTrue(logged.single().contains("status=ok first_chunk_ms=200 first_text_ms=200 total_ms=200"), logged.single())
    }

    @Test
    fun aStreamThatEndsBeforeMessageStopFails() = runTest {
        val failed = assertFailsWith<BedrockFailed> { events(EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"Hi"}}""")) }

        assertEquals("the model's stream ended before messageStop", failed.message)
    }

    @Test
    fun aRefusedCallFailsWithItsStatusAndLogsIt() = runTest {
        val link = FakeModelLink(said).apply { failure = ModelLinkRefused(500, """{"message":"internal error"}""") }

        val refused = assertFailsWith<ModelLinkRefused> { model(link).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList() }

        assertEquals("the model's server answered 500: {\"message\":\"internal error\"}", refused.message)
        assertTrue(logged.single().contains("status=500 first_chunk_ms=none first_text_ms=none total_ms=0 server_ms=none"))
    }

    @Test
    fun aCallTheKeyMayNotMakeFailsAsAnAccountStopAndLogsItsStatus() = runTest {
        val link = FakeModelLink(said).apply { failure = ModelLinkRefused(403, """{"message":"not authorized"}""") }

        val refused = assertFailsWith<AccountRefused> { model(link).stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList() }

        assertEquals(AccountStop.BedrockAccess, refused.stop)
        assertTrue(logged.single().contains("status=403 first_chunk_ms=none"))
    }

    @Test
    fun aDailyTokenLimitInTheStreamFailsAsAnAccountStop() = runTest {
        val refused = assertFailsWith<AccountRefused> { events(EventFrames.exception("throttlingException", "Too many tokens per day, please wait before trying again.")) }

        assertEquals(AccountStop.BedrockQuota, refused.stop)
    }
}

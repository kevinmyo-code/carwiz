package app.otto.bedrock

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.SseEvents
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChatReplyTest {
    private fun read(vararg lines: String): Pair<List<ModelEvent>, ChatReply> {
        val reply = ChatReply()
        val events = lines.mapNotNull(SseEvents::event).flatMap(reply::take) + reply.end()
        return events to reply
    }

    @Test
    fun textDeltasStreamAndTheFinishReasonEndsTheReply() {
        val (events, _) = read(
            """data: {"choices":[{"index":0,"delta":{"role":"assistant","content":""}}]}""",
            """data: {"choices":[{"index":0,"delta":{"content":"One code, "}}]}""",
            """data: {"choices":[{"index":0,"delta":{"content":"P0420."},"finish_reason":"stop"}]}""",
            "data: [DONE]",
        )

        assertEquals(listOf(ModelEvent.Text("One code, "), ModelEvent.Text("P0420."), ModelEvent.Finished(ModelFinish.Stop)), events)
    }

    @Test
    fun toolCallPiecesAreJoinedByIndexAndTheirArgumentsBecomeText() {
        val (events, _) = read(
            """data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"a","type":"function","function":{"name":"summarize_live_data","arguments":"{\"sec"}}]}}]}""",
            """data: {"choices":[{"delta":{"tool_calls":[{"index":1,"id":"b","type":"function","function":{"name":"read_freeze_frame","arguments":""}}]}}]}""",
            """data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"onds\": 30, \"fresh\": true, \"skip\": null}"}}]}}]}""",
            """data: {"choices":[{"delta":{},"finish_reason":"tool_calls"}]}""",
        )

        assertEquals(
            listOf(
                ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30", "fresh" to "true")),
                ModelEvent.ToolCall("read_freeze_frame", emptyMap()),
                ModelEvent.Finished(ModelFinish.Stop),
            ),
            events,
        )
    }

    @Test
    fun aToolCallWithUnreadableArgumentsIsDroppedAsMalformed() {
        val (events, _) = read(
            """data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"name":"log_service","arguments":"{\"what\": "}}]},"finish_reason":"tool_calls"}]}""",
        )

        assertEquals(listOf(ModelEvent.Finished(ModelFinish.MalformedToolCall)), events)
    }

    @Test
    fun aStreamThatEndsWithoutAFinishStillHandsOverItsToolCalls() {
        val (events, _) = read("""data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"name":"find_obd_port","arguments":"{}"}}]}}]}""")

        assertEquals(listOf(ModelEvent.ToolCall("find_obd_port", emptyMap())), events)
    }

    @Test
    fun finishReasonsMapToOttosFinishes() {
        assertEquals(ModelEvent.Finished(ModelFinish.MaxTokens), read("""data: {"choices":[{"delta":{},"finish_reason":"length"}]}""").first.single())
        assertEquals(ModelEvent.Finished(ModelFinish.Blocked), read("""data: {"choices":[{"delta":{},"finish_reason":"content_filter"}]}""").first.single())
        assertEquals(ModelEvent.Finished(ModelFinish.Other), read("""data: {"choices":[{"delta":{},"finish_reason":"something_new"}]}""").first.single())
    }

    @Test
    fun theUsageChunkIsKeptForTheLog() {
        val (_, reply) = read("""data: {"choices":[],"usage":{"prompt_tokens":1200,"completion_tokens":40,"prompt_tokens_details":{"cached_tokens":1024}}}""")

        assertEquals("prompt_tokens=1200 cached_tokens=1024 output_tokens=40", ChatUsage.fields(reply.usage))
        assertEquals("prompt_tokens=none cached_tokens=none output_tokens=none", ChatUsage.fields(null))
    }

    @Test
    fun anErrorChunkFailsLoudly() {
        val failed = assertFailsWith<BedrockFailed> { read("""data: {"error":{"message":"model is overloaded","code":"503"}}""") }

        assertEquals("model refused: model is overloaded", failed.message)
    }
}

package app.otto.anthropic

import app.otto.anthropic.ReplyEvents.START
import app.otto.anthropic.ReplyEvents.STOP
import app.otto.anthropic.ReplyEvents.callInput
import app.otto.anthropic.ReplyEvents.callStarted
import app.otto.anthropic.ReplyEvents.ending
import app.otto.anthropic.ReplyEvents.oneRead
import app.otto.anthropic.ReplyEvents.wire
import app.otto.anthropic.ReplyEvents.words
import app.otto.voice.BodyPacking
import app.otto.voice.ModelAway
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelMessage
import app.otto.voice.PromptStart
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AnthropicLanguageModelTest {
    private class LostConnection : Exception("the connection was lost")

    private val logged = mutableListOf<String>()
    private val clock = TestTimeSource()
    private val question = asked(listOf(ModelMessage.UserSaid("Hi")))
    private val said = listOf(START, words("One code, "), words("P0420."), ending("end_turn"), STOP)
    private val saidEvents = listOf(ModelEvent.Text("One code, "), ModelEvent.Text("P0420."), ModelEvent.Finished(ModelFinish.Stop))

    private fun model(link: FakeModelLink, tokens: AnthropicTokens = AnthropicTokens { "token" }) = AnthropicLanguageModel(link, tokens, clock, VoiceLog { logged += it })

    private fun hostThat(answers: suspend () -> Unit) = FakeModelLink(emptyList()).apply { beforePreconnect = answers }

    private suspend fun breaksWhenStopped(): Nothing = try {
        awaitCancellation()
    } catch (stopped: CancellationException) {
        throw LostConnection()
    }

    private suspend fun heard(reads: List<ByteArray>): List<ModelEvent> = model(FakeModelLink(reads)).stream(question).toList()

    private suspend fun heard(vararg events: String): List<ModelEvent> = heard(oneRead(*events))

    @Test
    fun wordsAreToldAsTheyComeAndTheReplyIsFinishedAtItsStop() = runTest {
        assertEquals(saidEvents, heard(*said.toTypedArray()))
    }

    @Test
    fun callsAndPrimesGoOutInGzipAndAskForTheReplyUncompressed() = runTest {
        val link = FakeModelLink(oneRead(*said.toTypedArray()))

        model(link).prime(PromptStart.of(question))
        model(link).stream(question).toList()

        assertEquals(List(2) { BodyPacking.Gzip to "identity" }, link.asked.map { it.packing to it.headers["Accept-Encoding"] })
    }

    @Test
    fun aReadMayEndAnywhereAlsoInsideACharacterOrALineEnd() = runTest {
        for (lineEnd in listOf("\n", "\r\n")) {
            val bytes = listOf(START, words("Il fait 90 °C, 🚗 ça va."), ending("end_turn"), STOP).map { wire(it, lineEnd) }.reduce(ByteArray::plus)

            for (size in listOf(1, 2, 3, 7, bytes.size)) {
                val reads = bytes.toList().chunked(size) { it.toByteArray() }

                assertEquals(listOf(ModelEvent.Text("Il fait 90 °C, 🚗 ça va."), ModelEvent.Finished(ModelFinish.Stop)), heard(reads), "reads of $size bytes")
            }
        }
    }

    @Test
    fun eventsAndBlocksThatOttoDoesNotUseAreIgnored() = runTest {
        val unused = listOf(
            """{"type":"ping"}""",
            """{"type":"something_new","index":0}""",
            """{"type":"content_block_start","index":0,"content_block":{"type":"text","text":""}}""",
            """{"type":"content_block_start","index":1,"content_block":{"type":"thinking","thinking":""}}""",
            """{"type":"content_block_delta","index":1,"delta":{"type":"thinking_delta","thinking":"Hm."}}""",
            """{"type":"content_block_stop","index":1}""",
        )
        val comment = ": keep-alive\n\n".encodeToByteArray()

        assertEquals(saidEvents, heard(listOf(comment) + oneRead(*unused.toTypedArray()) + oneRead(*said.toTypedArray())))
    }

    @Test
    fun toolCallsArriveInPiecesAndBecomeTextArguments() = runTest {
        val events = heard(
            words("Let me look."),
            callStarted("summarize_live_data", block = 1),
            callInput("", block = 1),
            callInput("""{\"sec""", block = 1),
            callInput("""onds\": 30, \"fresh\": true, \"skip\": null}""", block = 1),
            callStarted("read_freeze_frame", block = 2),
            ending("tool_use"),
            STOP,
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
    fun aToolCallWithUnreadableInputIsDroppedAsMalformed() = runTest {
        val events = heard(callStarted("log_service", block = 0), callInput("""{\"what\": """, block = 0), ending("tool_use"), STOP)

        assertEquals(listOf(ModelEvent.ToolCallStarted, ModelEvent.Finished(ModelFinish.MalformedToolCall)), events)
    }

    @Test
    fun aToolCallIsToldAsSoonAsTheModelStartsIt() = runTest {
        val stillWriting = FakeModelLink(oneRead(words("Let me look."), callStarted("summarize_live_data", block = 1)))

        assertEquals(listOf(ModelEvent.Text("Let me look."), ModelEvent.ToolCallStarted), model(stillWriting).stream(question).take(2).toList())
    }

    @Test
    fun stopReasonsMapToOttosFinishes() = runTest {
        val finishes = listOf("end_turn", "tool_use", "stop_sequence", "max_tokens", "refusal", "something_new").map { heard(words("Hi"), ending(it), STOP).last() }

        assertEquals(
            listOf(ModelFinish.Stop, ModelFinish.Stop, ModelFinish.Stop, ModelFinish.MaxTokens, ModelFinish.Blocked, ModelFinish.Other).map(ModelEvent::Finished),
            finishes,
        )
    }

    @Test
    fun aFinishedReplyLogsItsTimesAndItsTokensWithTheCacheReadsAndWrites() = runTest {
        val link = FakeModelLink(said.map(::wire)) { clock += 100.milliseconds }

        model(link).stream(question).toList()

        assertEquals(
            "anthropic_call model=claude-haiku-5-5 status=ok first_chunk_ms=100 first_text_ms=200 total_ms=500 server_ms=none prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=9",
            logged.single(),
        )
    }

    @Test
    fun primingLogsOnItsOwnLineSoItNeverCountsAsAReply() = runTest {
        model(FakeModelLink(oneRead(START, words("H"), ending("max_tokens", outputTokens = 1), STOP))).prime(PromptStart.of(question))

        assertEquals(
            "anthropic_prime model=claude-haiku-5-5 status=ok first_chunk_ms=0 first_text_ms=0 total_ms=0 server_ms=none prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=1",
            logged.single(),
        )
    }

    @Test
    fun aRequestThatAnthropicTurnsDownLogsItsStatusAndNoTokens() = runTest {
        val link = FakeModelLink(emptyList()).apply { failure = ModelLinkRefused(429, """{"error":{"type":"rate_limit_error","message":"Slow down"}}""") }

        assertFails { model(link).stream(question).toList() }

        assertEquals(
            "anthropic_call model=claude-haiku-5-5 status=429 first_chunk_ms=none first_text_ms=none total_ms=0 server_ms=none prompt_tokens=none cached_tokens=none cache_write_tokens=none output_tokens=none",
            logged.single(),
        )
    }

    @Test
    fun aReplyThatTheCallCutsLogsTheTokensToldSoFar() = runTest {
        model(FakeModelLink(oneRead(*said.toTypedArray()))).stream(question).take(1).toList()

        assertEquals(
            "anthropic_call model=claude-haiku-5-5 status=cut first_chunk_ms=0 first_text_ms=0 total_ms=0 server_ms=none prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=1",
            logged.single(),
        )
    }

    @Test
    fun aReplyThatFailsLogsNothingThatAnthropicSaid() = runTest {
        assertFails { heard(START, words("Hi"), ReplyEvents.error("overloaded_error", "We are busy")) }

        assertEquals(
            "anthropic_call model=claude-haiku-5-5 status=failed first_chunk_ms=0 first_text_ms=0 total_ms=0 server_ms=none prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=1",
            logged.single(),
        )
    }

    @Test
    fun aWarmUpGivesUpOnAHostThatStaysSilentForThreeSecondsAndCallsItSlowForTheCall() = runTest {
        var cut = 0
        val silent = hostThat {
            try {
                awaitCancellation()
            } finally {
                cut++
            }
        }

        val away = assertFailsWith<ModelAway> { model(silent).warmUp() }

        assertEquals("slow" to ModelAway.Until.TheCall, away.why to away.until)
        assertEquals(3_000L, currentTime)
        assertEquals(1, cut)
    }

    @Test
    fun aSlowTokenTakesNothingFromTheTimeThatTheHostGets() = runTest {
        val slowTokens = AnthropicTokens {
            delay(5.seconds)
            "token"
        }
        val justInTime = hostThat { delay(3.seconds - 1.milliseconds) }

        model(justInTime, slowTokens).warmUp()
        assertEquals(listOf(AnthropicRoute.HOST), justInTime.preconnected)
        assertEquals(7_999L, currentTime)

        assertEquals("slow", assertFailsWith<ModelAway> { model(hostThat { awaitCancellation() }, slowTokens).warmUp() }.why)
        assertEquals(7_999L + 8_000L, currentTime)
    }

    @Test
    fun aSilentHostThatBreaksWhenItIsCutOffStillCountsAsSlow() = runTest {
        val away = assertFailsWith<ModelAway> { model(hostThat { breaksWhenStopped() }).warmUp() }

        assertEquals("slow" to ModelAway.Until.TheCall, away.why to away.until)
        assertEquals(3_000L, currentTime)
    }

    @Test
    fun aCallerThatStopsTheWarmUpGetsItsOwnCancellation() = runTest {
        for (silent in listOf(hostThat { awaitCancellation() }, hostThat { breaksWhenStopped() })) {
            var reached: Throwable? = null
            val warming = launch {
                try {
                    model(silent).warmUp()
                } catch (stopped: Throwable) {
                    reached = stopped
                    throw stopped
                }
            }
            advanceTimeBy(1.seconds)
            warming.cancel(CancellationException("the user hung up"))
            warming.join()

            assertEquals("the user hung up", assertFailsWith<CancellationException> { throw checkNotNull(reached) }.message)
        }
        assertEquals(2_000L, currentTime)
    }
}

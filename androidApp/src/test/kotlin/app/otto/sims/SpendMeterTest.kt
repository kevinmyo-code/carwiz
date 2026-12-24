package app.otto.sims

import app.otto.voice.BodyPacking
import app.otto.voice.ModelLinkRefused
import app.otto.voicetest.FakeModelLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SpendMeterTest {
    private val haikuBody = """{"model":"claude-haiku-5-5","max_tokens":800}"""
    private val look = PricedRequest("a deeper look", NanoUsd.ofUsd(0.03))
    private val reply = listOf(
        """event: message_start""" + "\n" + """data: {"type":"message_start","message":{"usage":{"input_tokens":1000,"cache_creation_input_tokens":2000,"cache_read_input_tokens":4000,"output_tokens":1}}}""",
        """data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"It's 38 °C."}}""",
        """data: {"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"output_tokens":100}}""",
        """data: {"type":"message_stop"}""",
    ).joinToString("") { it + "\n\n" }.encodeToByteArray()

    private fun meter(capUsd: Double = 1.0) = SpendMeter(NanoUsd.ofUsd(capUsd))

    private fun metered(link: FakeModelLink, meter: SpendMeter) = MeteredModelLink(link, TalkBudget(meter)).chunks("https://example.com", emptyMap(), haikuBody, BodyPacking.Plain)

    @Test
    fun aHaikuReplyIsPricedFromItsStreamHoweverTheBytesAreSplit() = runTest {
        for (size in listOf(1, 7, reply.size)) {
            val chunks = reply.toList().chunked(size).map { it.toByteArray() }
            val meter = meter()
            val passed = metered(FakeModelLink(chunks), meter).toList()
            assertEquals(reply.decodeToString(), passed.reduce(ByteArray::plus).decodeToString())
            assertEquals(NanoUsd(1000 * 100L + 2000 * 125L + 4000 * 10L + 100 * 500L), meter.spent, "chunks of $size bytes")
        }
    }

    @Test
    fun aReplyCutOffBeforeItsUsageCountsAsTheWorstCase() = runTest {
        val meter = meter()
        metered(FakeModelLink(listOf(reply.copyOf(200), reply.copyOfRange(200, reply.size))), meter).first()
        assertEquals(PricedRequest.of(haikuBody).worst, meter.spent)
    }

    @Test
    fun aRequestThatAnthropicTurnsDownCostsNothing() = runTest {
        val meter = meter()
        val link = FakeModelLink(emptyList()).apply { failure = ModelLinkRefused(529, "overloaded") }
        assertFailsWith<ModelLinkRefused> { metered(link, meter).toList() }
        assertEquals(NanoUsd.NONE, meter.spent)
    }

    @Test
    fun aRequestThatCouldPassTheCapIsNeverSent() = runTest {
        val meter = SpendMeter(look.worst - NanoUsd(1))
        val budget = TalkBudget(meter)
        var sent = false
        assertFailsWith<SpendCapReached> { budget.spending(look) { sent = true } }
        assertFalse(sent)
        assertNotNull(budget.refusal)
    }

    @Test
    fun aRequestWaitsForTheMoneyThatAnotherHoldsAndIsSentOnceItIsBack() = runTest {
        val meter = SpendMeter(look.worst + look.worst - NanoUsd(1))
        val answered = CompletableDeferred<Unit>()
        var secondSent = false
        launch { TalkBudget(meter).spending(look) { answered.await(); it.cost = NanoUsd.NONE } }
        launch { TalkBudget(meter).spending(look) { secondSent = true } }
        runCurrent()
        assertFalse(secondSent)
        answered.complete(Unit)
        runCurrent()
        assertTrue(secondSent)
    }

    @Test
    fun aTalkThatGivesUpWaitingForMoneyIsStoppedByTheCap() = runTest {
        val meter = SpendMeter(look.worst)
        val patient = TalkBudget(meter)
        val waiting = TalkBudget(meter)
        val first = launch { patient.spending(look) { CompletableDeferred<Unit>().await() } }
        runCurrent()
        val second = launch { waiting.spending(look) { } }
        runCurrent()
        second.cancel()
        first.cancel()
        runCurrent()
        assertNotNull(waiting.refusal)
        assertNull(patient.refusal)
    }

    @Test
    fun manyTalksAtOnceNeverPassTheCap() = runBlocking {
        val meter = SpendMeter(NanoUsd(look.worst.nanos * 7 + 1))
        val sent = (1..60).map { async(Dispatchers.Default) { runCatching { TalkBudget(meter).spending(look) { } }.isSuccess } }.awaitAll()
        assertEquals(7, sent.count { it })
        assertEquals(NanoUsd(look.worst.nanos * 7), meter.spent)
    }

    @Test
    fun aModelWithNoPriceIsRefused() {
        assertFailsWith<IllegalArgumentException> { PricedRequest.of("""{"model":"claude-unknown","max_tokens":1}""") }
    }
}

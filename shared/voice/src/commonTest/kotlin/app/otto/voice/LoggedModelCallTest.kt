package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class LoggedModelCallTest {
    private val clock = TestTimeSource()
    private val logged = mutableListOf<String>()
    private val call = LoggedModelCall("model_call", "haiku", clock, VoiceLog { logged += it })

    private class SpokenChunks(private val endFailure: Exception? = null) : ModelReplyReader {
        override var usage: ModelUsage? = null
            private set
        override var serverMs: Int? = null
            private set

        override fun take(chunk: ByteArray): List<ModelEvent> = when (val said = chunk.decodeToString()) {
            "start" -> emptyList()
            "usage" -> {
                usage = ModelUsage(prompt = 5940, cached = 5800, cacheWrite = 100, output = 9)
                serverMs = 300
                emptyList()
            }
            else -> listOf(ModelEvent.Text(said))
        }

        override fun end() {
            endFailure?.let { throw it }
        }
    }

    private fun chunks(vararg said: String, failure: Exception? = null): Flow<ByteArray> = flow {
        said.forEach {
            clock += 100.milliseconds
            emit(it.encodeToByteArray())
        }
        failure?.let { throw it }
    }

    @Test
    fun aReplyLogsItsTimesFromJustBeforeTheRequestAndItsTokens() = runTest {
        val events = call.events(SpokenChunks()) {
            clock += 50.milliseconds
            chunks("start", "Hi.", "usage")
        }.toList()

        assertEquals(listOf<ModelEvent>(ModelEvent.Text("Hi.")), events)
        assertEquals(
            listOf("model_call model=haiku status=ok first_chunk_ms=150 first_text_ms=250 total_ms=350 server_ms=300 prompt_tokens=5940 cached_tokens=5800 cache_write_tokens=100 output_tokens=9"),
            logged,
        )
    }

    @Test
    fun aRefusedRequestLogsItsStatusAndFailsAsItIs() = runTest {
        val refusal = ModelLinkRefused(529, "overloaded")

        val failed = assertFailsWith<ModelLinkRefused> { call.events(SpokenChunks()) { chunks(failure = refusal) }.toList() }

        assertEquals("the model's server answered 529: overloaded", failed.message)
        assertEquals(listOf("model_call model=haiku status=529 first_chunk_ms=none first_text_ms=none total_ms=0 server_ms=none $NO_TOKENS"), logged)
    }

    @Test
    fun aBrokenConnectionLogsAFailureWithTheTimesItReached() = runTest {
        assertFailsWith<IllegalStateException> { call.events(SpokenChunks()) { chunks("Hi.", failure = IllegalStateException("connection reset")) }.toList() }

        assertEquals(listOf("model_call model=haiku status=failed first_chunk_ms=100 first_text_ms=100 total_ms=100 server_ms=none $NO_TOKENS"), logged)
    }

    @Test
    fun aReplyThatEndsEarlyLogsAFailure() = runTest {
        assertFailsWith<IllegalStateException> { call.events(SpokenChunks(endFailure = IllegalStateException("no stop"))) { chunks("start") }.toList() }

        assertEquals(listOf("model_call model=haiku status=failed first_chunk_ms=100 first_text_ms=none total_ms=100 server_ms=none $NO_TOKENS"), logged)
    }

    @Test
    fun aReplyThatNobodyWaitsForLogsThatItWasCut() = runTest {
        call.events(SpokenChunks()) { chunks("Hi.", "More.") }.first()

        assertEquals(listOf("model_call model=haiku status=cut first_chunk_ms=100 first_text_ms=100 total_ms=100 server_ms=none $NO_TOKENS"), logged)
    }

    private companion object {
        const val NO_TOKENS = "prompt_tokens=none cached_tokens=none cache_write_tokens=none output_tokens=none"
    }
}

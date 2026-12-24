package app.otto.sims

import app.otto.voice.BodyPacking
import app.otto.voice.ModelLink
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class HaikuStream(vararg replies: String) : ModelLink {
    private val left = ConcurrentLinkedQueue(replies.toList())
    val tokens = ConcurrentLinkedQueue<String>()

    override suspend fun preconnect(url: String) = Unit

    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> {
        tokens += headers.getValue("Authorization").removePrefix("Bearer ")
        return flowOf(checkNotNull(left.poll()) { "Haiku was asked once too often" }.encodeToByteArray())
    }

    companion object {
        private const val START = """{"type":"message_start","message":{"usage":{"input_tokens":1000,"output_tokens":1}}}"""

        fun says(words: String) = events(START, """{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"$words"}}""", stop("end_turn"))

        fun looksDeeper(question: String) = events(
            START,
            """{"type":"content_block_start","index":0,"content_block":{"type":"tool_use","id":"t1","name":"consult","input":{}}}""",
            """{"type":"content_block_delta","index":0,"delta":{"type":"input_json_delta","partial_json":"{\"question\":\"$question\"}"}}""",
            """{"type":"content_block_stop","index":0}""",
            stop("tool_use"),
        )

        private fun stop(why: String) = """{"type":"message_delta","delta":{"stop_reason":"$why"},"usage":{"output_tokens":100}}"""

        private fun events(vararg events: String) = (events.toList() + """{"type":"message_stop"}""").joinToString("") { "data: $it\n\n" }
    }
}

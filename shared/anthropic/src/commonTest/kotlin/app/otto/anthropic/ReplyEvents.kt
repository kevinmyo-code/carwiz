package app.otto.anthropic

object ReplyEvents {
    const val START =
        """{"type":"message_start","message":{"id":"msg_1","role":"assistant","content":[],"usage":{"input_tokens":40,"cache_read_input_tokens":5800,"cache_creation_input_tokens":100,"output_tokens":1}}}"""
    const val STOP = """{"type":"message_stop"}"""

    fun words(text: String, block: Int = 0) = """{"type":"content_block_delta","index":$block,"delta":{"type":"text_delta","text":"$text"}}"""

    fun callStarted(name: String, block: Int) = """{"type":"content_block_start","index":$block,"content_block":{"type":"tool_use","id":"toolu_$block","name":"$name","input":{}}}"""

    fun callInput(escapedPiece: String, block: Int) = """{"type":"content_block_delta","index":$block,"delta":{"type":"input_json_delta","partial_json":"$escapedPiece"}}"""

    fun ending(reason: String, outputTokens: Int = 9) = """{"type":"message_delta","delta":{"stop_reason":"$reason","stop_sequence":null},"usage":{"output_tokens":$outputTokens}}"""

    fun error(type: String, message: String = "Overloaded") = """{"type":"error","error":{"type":"$type","message":"$message"}}"""

    fun wire(data: String, lineEnd: String = "\n"): ByteArray = "event: any${lineEnd}data: $data$lineEnd$lineEnd".encodeToByteArray()

    fun oneRead(vararg events: String): List<ByteArray> = listOf(events.map(::wire).reduce(ByteArray::plus))
}
